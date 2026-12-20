#!/usr/bin/env python3
"""Проверка контрактов, файлов значений и данных Figma.

Запуск: python3 tools/validate.py
Выход 1, если найдены ошибки. Зависимости: pip install -r tools/requirements.txt.
"""  # noqa: EXE001

import argparse
import difflib
import json
import re
import sys

try:
    import jsonschema  # noqa: F401 проверка, что зависимости установлены
    import markdown_it  # noqa: F401 проверка, что зависимости установлены
except ImportError as e:
    sys.exit(f"Нет пакета {e.name}: python3 -m pip install -r tools/requirements.txt")

from contracts import (
    COMPONENT,
    CONTRACTS,
    DEMOS,
    HOLE_KINDS,
    LOWER_CAMEL,
    PREVIEW,
    ROOT,
    THEMES,
    fill,
    is_element,
)
from samples import dumps, required_samples
from validation.check_contracts import check_contracts, check_reference_cycles, check_refs
from validation.check_figma import check_figma_components, check_figma_foundation, check_unrepresentable
from validation.check_layout import check_contract_folders, check_entities, check_ide_schemas, check_theme_names
from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
from validation.check_releases import check_checklist, check_release_versions
from validation.check_samples import check_sample_blocks, check_samples, check_screens
from validation.check_values import check_themes, check_values
from validation.load import load

# Все проверки tools/validation/: проверку, забытую здесь, находит tests/test_validate.py.
CHECKS = (
    check_contract_folders,
    check_entities,
    check_theme_names,
    check_ide_schemas,
    check_refs,
    check_reference_cycles,
    check_contracts,
    check_release_versions,
    check_checklist,
    check_values,
    check_themes,
    check_samples,
    check_sample_blocks,
    check_screens,
    check_preset_files,
    check_presets,
    check_preset_cycles,
    check_unrepresentable,
    check_figma_foundation,
    check_figma_components,
)

DIFF_LINES = 40  # строк диффа на файл в сообщении об устаревшем файле

errors = {}


def error(path, message):  # noqa: ANN001, ANN201, D103
    errors.setdefault(f"{path.relative_to(ROOT)}: {message}")


# Образцы (docs/project/contracts/files.md, «Образцы», «README сущности»).


def mismatch(path, actual, expected, message):  # noqa: ANN001, ANN201
    """Ошибка расхождения файла с ожидаемым текстом и дифф, ограниченный DIFF_LINES строками."""
    name = path.relative_to(ROOT)
    diff = list(
        difflib.unified_diff(
            actual.splitlines(), expected.splitlines(), f"{name} (в ветке)", f"{name} (ожидается)", lineterm=""
        )
    )
    if len(diff) > DIFF_LINES:
        diff = diff[:DIFF_LINES] + [f"… ещё {len(diff) - DIFF_LINES} строк"]  # noqa: RUF005
    error(path, "\n".join([message, *diff]))


def duplicates(names):  # noqa: ANN001, ANN201, D103
    return sorted({name for name in names if names.count(name) > 1})


def check_elements(registry, elements):  # noqa: ANN001, ANN201, C901
    """Элементы оформления документации: шаблон-модель с дырками.

    Формат — docs/project/figma/documentation.md, «Библиотека оформления».
    """
    kind = registry.by_id.get(COMPONENT)
    for path, data in elements.items():
        if not LOWER_CAMEL.fullmatch(path.stem):
            error(path, "имя элемента не в lowerCamelCase")
        if not isinstance(data, dict) or set(data) != {"holes", "model"} or not isinstance(data["holes"], dict):
            error(
                path,
                "ожидается объект с полями holes и model "
                "(docs/project/figma/documentation.md, «Библиотека оформления»)",
            )
            continue
        if path.parent.name == DEMOS and data["holes"]:
            error(
                path,
                "у демонстрации нет дырок: holes пустой (docs/project/figma/documentation.md, «Библиотека оформления»)",
            )
        if path.read_text() != dumps(data):
            mismatch(
                path, path.read_text(), dumps(data), "формат не канонический: отступ 2, каждое поле на своей строке"
            )
        samples = {}
        for name, hole in data["holes"].items():
            if not isinstance(hole, dict) or hole.get("kind") not in HOLE_KINDS or "sample" not in hole:
                error(path, f"дырка «{name}»: kind из {', '.join(sorted(HOLE_KINDS))} и sample")
                continue
            expected = {"text": str, "spans": list, "component": dict, "items": list}[hole["kind"]]
            if not isinstance(hole["sample"], expected):
                error(path, f"дырка «{name}»: sample не подходит к kind {hole['kind']}")
                continue
            samples[name] = hole["sample"]
        used = set(re.findall(r'"\$([A-Za-z0-9]+)"', json.dumps(data["model"], ensure_ascii=False)))
        for name in sorted(used - data["holes"].keys()):
            error(path, f"дырка «${name}» не объявлена в holes")
        for name in sorted(data["holes"].keys() - used):
            error(path, f"дырка «{name}» не используется в model")
        if used - samples.keys():
            continue
        for problem in registry.model_errors(fill(data["model"], samples), kind, "модель"):
            error(path, f"с подставленными sample: {problem}")


def check_previews(registry, values, elements):  # noqa: ANN001, ANN201
    """Превью величин: шаблон у каждой публичной foundation-сущности с файлом значений.

    Формат — docs/project/figma/documentation.md, «Библиотека оформления».
    """
    expected = {}
    for contract in registry:
        if (
            contract.kind == "public"
            and contract.layer == "foundation"
            and THEMES / "default" / f"{contract.name}.values.json" in values
        ):
            expected[contract.entity / PREVIEW] = contract
    for path, contract in sorted(expected.items()):
        if path not in elements:
            error(
                contract.path,
                f"нет превью величин {path.relative_to(ROOT)} "
                "(docs/project/figma/documentation.md, «Библиотека оформления»)",
            )
    for path in sorted(p for p in elements if p.name == PREVIEW):
        if path not in expected:
            error(path, "превью без публичной foundation-сущности с файлом значений")
        elif set(elements[path].get("holes", {})) != {"value"}:
            error(path, "у превью одна дырка value — имя варианта")


# Манифесты документации (docs/project/figma/manifest.md).

MANIFEST_SECTIONS = {
    "overview",
    "properties",
    "variants",
    "states",
    "layoutBehavior",
    "usage",
    "platformSupport",
}
DEMO_SECTIONS = {"variants", "states", "layoutBehavior"}
COMPONENT_SECTIONS = {"overview", "properties", "variants", "usage", "platformSupport"}
SAMPLE_SECTIONS = {"overview", "variants"}


def manifest_owners(registry):  # noqa: ANN001, ANN201
    """Сущности, у которых обязателен манифест: публичные компоненты и core, видимые в Figma.

    Источник — docs/project/figma/manifest.md, «Структура».
    """
    return {
        contract.entity / "docs.json": contract
        for contract in registry
        if contract.kind == "public"
        and contract.layer in ("components", "core")
        and contract.data.get("releaseVersions", {}).get("figma") != "willNotBeReleased"
    }


def sample_file(registry, owner, name):  # noqa: ANN001, ANN201
    """Файл образца по ссылке sample: `<имя>` своего компонента или `<Контракт>#<имя>`.

    Источник — docs/project/figma/manifest.md, «Примеры компонентов».
    """
    if not isinstance(name, str):
        return None
    contract, _, name = name.rpartition("#")
    if contract:
        owner = next(
            (c for c in registry if c.kind == "public" and c.layer == "components" and c.name == contract), None
        )
    if owner is None or name in required_samples(owner):
        return None
    file = owner.path.parent / "samples" / f"{name}.json"
    return file if file.is_file() else None


def check_manifests(registry, manifests, elements):  # noqa: ANN001, ANN201, C901, PLR0912, PLR0915
    """Манифесты: секции, примеры и наличие у каждой сущности, видимой в Figma.

    Источник — docs/project/figma/manifest.md, «Структура», «Секции по видам сущностей», «Примеры».
    """
    expected = manifest_owners(registry)
    for path, contract in sorted(expected.items()):
        if path not in manifests:
            error(
                contract.path,
                f"нет манифеста документации {path.name} (docs/project/figma/manifest.md, «Структура»)",
            )
    used = set()
    for path, data in sorted(manifests.items()):
        if path not in expected:
            error(
                path,
                "манифест есть только у публичных компонентов и сущностей core, видимых в Figma "
                "(docs/project/figma/manifest.md, «Структура»)",
            )
            continue
        if path.read_text() != dumps(data):
            mismatch(
                path, path.read_text(), dumps(data), "формат не канонический: отступ 2, каждое поле на своей строке"
            )
        if not isinstance(data, dict) or set(data) != {"$ref", "sections"} or not isinstance(data["sections"], list):
            error(
                path,
                "ожидается объект с полями $ref и sections (docs/project/figma/manifest.md, «Поля верхнего уровня»)",
            )
            continue
        owner = expected[path]
        if data["$ref"] != owner.name:
            error(path, f"$ref «{data['$ref']}»: ожидается «{owner.name}» — контракт рядом с манифестом")
        component = owner.layer == "components"
        types = COMPONENT_SECTIONS if component else MANIFEST_SECTIONS
        with_examples = SAMPLE_SECTIONS if component else DEMO_SECTIONS
        source, other = ("sample", "demo") if component else ("demo", "sample")
        ids = []
        for i, section in enumerate(data["sections"]):
            at = f"sections[{i}]"
            if not isinstance(section, dict) or section.get("type") not in types:
                error(
                    path,
                    f"{at}: type из {', '.join(sorted(types))} "
                    "(docs/project/figma/manifest.md, «Секции по видам сущностей»)",
                )
                continue
            kind = section["type"]
            allowed = (
                {"id", "type"}
                | (set() if kind == "overview" else {"title"})
                | ({"examples"} if kind in with_examples else set())
            )
            for extra in sorted(section.keys() - allowed):
                error(
                    path,
                    f"{at}: поле «{extra}» не допускается в секции {kind} "
                    "(docs/project/figma/manifest.md, «Секции по видам сущностей»)",
                )
            if not isinstance(section.get("id"), str) or not LOWER_CAMEL.fullmatch(section["id"]):
                error(path, f"{at}: id в lowerCamelCase (docs/project/figma/manifest.md, «Именование»)")
            else:
                ids.append(section["id"])
            if kind != "overview" and not isinstance(section.get("title"), str):
                error(path, f"{at}: нет title")
            if kind not in with_examples:
                continue
            examples = section.get("examples")
            if not isinstance(examples, list) or not examples:
                error(path, f"{at}: нет примеров examples")
                continue
            if kind == "overview" and len(examples) != 1:
                error(
                    path,
                    f"{at}: в Overview компонента ровно один основной пример "
                    "(docs/project/figma/manifest.md, «Секции по видам сущностей»)",
                )
            example_ids = []
            for j, example in enumerate(examples):
                where = f"{at}.examples[{j}]"
                if not isinstance(example, dict):
                    error(path, f"{where}: ожидается объект")
                    continue
                if other in example:
                    error(
                        path,
                        f"{where}: {other} не допускается у {'компонента' if component else 'core'}, "
                        f"пример — {source} (docs/project/figma/manifest.md, «Примеры»)",
                    )
                for extra in sorted(example.keys() - {"id", source, other, "caption"}):
                    error(
                        path,
                        f"{where}: поле «{extra}» не допускается (docs/project/figma/manifest.md, «Примеры»)",
                    )
                if not isinstance(example.get("id"), str) or not LOWER_CAMEL.fullmatch(example["id"]):
                    error(path, f"{where}: id в lowerCamelCase (docs/project/figma/manifest.md, «Именование»)")
                else:
                    example_ids.append(example["id"])
                if "caption" in example and not isinstance(example["caption"], str):
                    error(path, f"{where}: caption — строка")
                if component:
                    if sample_file(registry, owner, example.get("sample")) is None:
                        error(
                            path,
                            f"{where}: sample «{example.get('sample')}» — нет образца компонента; "
                            "min и max не используются (docs/project/figma/manifest.md, «Примеры компонентов»)",
                        )
                    continue
                demo = owner.entity / DEMOS / f"{example.get('demo')}.json"
                if not isinstance(example.get("demo"), str) or demo not in elements:
                    error(
                        path,
                        f"{where}: demo «{example.get('demo')}» — нет файла в {DEMOS}/ сущности "
                        "(docs/project/figma/manifest.md, «Демонстрации»)",
                    )
                else:
                    used.add(demo)
            for name in duplicates(example_ids):
                error(path, f"{at}: id примера «{name}» повторяется")
        for name in duplicates(ids):
            error(path, f"id секции «{name}» повторяется")
        kinds = [s.get("type") for s in data["sections"] if isinstance(s, dict)]
        if kinds.count("platformSupport") != 1 or kinds[-1] != "platformSupport":
            error(
                path,
                "секция platformSupport обязательна, одна и последняя "
                "(docs/project/figma/manifest.md, «Секции по видам сущностей»)",
            )
    for path in sorted(p for p in elements if p.parent.name == DEMOS and p not in used):
        error(path, "демонстрация не используется ни одним манифестом")


def main():  # noqa: ANN201, D103
    argparse.ArgumentParser(description=__doc__.splitlines()[0]).parse_args()

    repo, problems = load(ROOT)
    problems += [problem for check in CHECKS for problem in check(repo)]
    errors.update(dict.fromkeys(str(problem) for problem in problems))

    # Ещё не перенесённые проверки: пути абсолютные, ошибки — в errors.
    registry = repo.registry
    found = {ROOT / path: data for path, data in repo.json.items()}
    values = {ROOT / path: data for path, data in repo.values.items()}
    services = {path: data for path, data in found.items() if path.is_relative_to(CONTRACTS)}
    elements = {path: data for path, data in found.items() if is_element(path)}
    manifests = {path: data for path, data in services.items() if path.name == "docs.json"}
    check_elements(registry, elements)
    check_previews(registry, values, elements)
    check_manifests(registry, manifests, elements)

    for line in errors:
        print(line)
    print(f"Ошибок: {len(errors)}" if errors else "Ошибок нет")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
