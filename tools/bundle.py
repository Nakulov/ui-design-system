#!/usr/bin/env python3
"""Сборка набора данных плагина Figma (docs/project/architecture/bundle.md).

Запуск: python3 tools/bundle.py [--out <файл>] [--branch <ветка>]
Сначала выполняются проверки tools/validate.py; при ошибках набор не собирается.
По умолчанию набор записывается в build/bundle.json. --branch задаёт ветку источника при detached HEAD (CI).
Выход 1 при ошибках.
"""  # noqa: EXE001

import argparse
import json
import re
import subprocess
import sys
from pathlib import Path

from contracts import (
    CHECKLIST,
    CONTRACTS,
    DEMOS,
    ELEMENTS,
    PRESETS,
    PREVIEW,
    ROOT,
    SCREENS,
    THEMES,
    element_id,
    load_registry,
    ref_id,
)

THEME = "default"
ICON = "foundation/icon/Icon"
SECTION_RE = re.compile(r"^## (.+)$", re.MULTILINE)


def rewrite_refs(node, file):  # noqa: ANN001, ANN201
    """Копия узла контракта: $ref и extends — идентификаторы целевых контрактов (bundle.md, «Контракты»)."""
    if isinstance(node, list):
        return [rewrite_refs(item, file) for item in node]
    if not isinstance(node, dict):
        return node
    result = {}
    for key, value in node.items():
        if key in ("$ref", "extends") and isinstance(value, str):
            result[key] = ref_id(file, value)
        else:
            result[key] = rewrite_refs(value, file)
    return result


def value(node, file, theme_dir):  # noqa: ANN001, ANN201
    """Величина файла значений: алиас — ссылкой, пути ресурсов — от корня репозитория (bundle.md, «Значения»)."""
    if isinstance(node, dict) and "$ref" in node and "value" in node:
        return {"alias": f"{ref_id(file, node['$ref'])}#{node['value']}"}
    if isinstance(node, dict):
        return {
            key: ((theme_dir / item).relative_to(ROOT).as_posix() if key == "source" else item)
            for key, item in node.items()
        }
    return node


def collect_values(theme_dir):  # noqa: ANN001, ANN201, D103
    result = {}
    for file in sorted(theme_dir.glob("*.values.json")):
        data = json.loads(file.read_text())
        kind = data["valueType"]
        result[ref_id(file, data["$ref"])] = {
            "valueType": kind if isinstance(kind, str) else {"$ref": ref_id(file, kind["$ref"])},
            "modes": [
                {"name": mode["name"], "values": {k: value(v, file, theme_dir) for k, v in mode["values"].items()}}
                for mode in data["modes"]
            ],
        }
    return result


def collect_figma():  # noqa: ANN201
    """Файлы figma.json по идентификатору контракта, без $ref (bundle.md, «Отображение в Figma»)."""
    result = {}
    for file in sorted(CONTRACTS.glob("*/*/figma.json")):
        data = json.loads(file.read_text())
        result[ref_id(file, data["$ref"])] = rewrite_refs({k: v for k, v in data.items() if k != "$ref"}, file)
    return result


def collect_changelogs():  # noqa: ANN201
    """Журналы изменений по идентификатору публичного контракта, без $ref (bundle.md, «Журналы изменений»)."""
    result = {}
    for file in sorted(CONTRACTS.glob("*/*/changelog.json")):
        data = json.loads(file.read_text())
        result[ref_id(file, data["$ref"])] = {k: v for k, v in data.items() if k != "$ref"}
    return result


def collect_samples(registry):  # noqa: ANN001, ANN201, D103
    result = {}
    for file in sorted(CONTRACTS.glob("*/*/samples/*.json")):
        owner = registry.by_entity.get(file.parent.parent)
        if owner is not None:
            result[f"{owner.id}#{file.stem}"] = json.loads(file.read_text())
    return result


def collect_screens():  # noqa: ANN201
    """Демо-экраны по имени файла без .json (bundle.md, «Демо-экраны»)."""
    return {file.stem: json.loads(file.read_text()) for file in sorted(SCREENS.glob("*.json"))}


def collect_presets():  # noqa: ANN201
    """Описания пресетов по идентификатору figma/presets/<Имя> (bundle.md, «Пресеты»)."""
    return {f"figma/presets/{file.stem}": json.loads(file.read_text()) for file in sorted(PRESETS.glob("*.json"))}


def collect_icons(values, theme_dir):  # noqa: ANN001, ANN201, ARG001, D103
    result = {}
    for name, item in values[ICON]["modes"][0]["values"].items():
        result[f"{ICON}#{name}"] = {"svg": (ROOT / item["source"]).read_text(), "mirrored": item["mirrored"]}
    return result


def sections(readme):  # noqa: ANN001, ANN201
    """Разделы второго уровня: заголовок → текст в исходном Markdown без заголовка (bundle.md, «Тексты»)."""
    text = readme.read_text()
    found = list(SECTION_RE.finditer(text))
    return {
        m.group(1).strip(): text[m.end() : found[i + 1].start() if i + 1 < len(found) else len(text)].strip()
        for i, m in enumerate(found)
    }


def collect_texts(registry):  # noqa: ANN001, ANN201, D103
    result = {}
    for readme in sorted(CONTRACTS.glob("*/*/README.md")):
        owner = registry.by_entity.get(readme.parent)
        if owner is not None:
            result[owner.id] = sections(readme)
    result["docs/overview"] = sections(ROOT / "docs" / "overview.md")
    return result


def collect_documentation():  # noqa: ANN201
    """Элементы оформления документации, превью величин и демонстрации по пути без .json.

    Формат — bundle.md, «Элементы оформления документации».
    """
    files = sorted(
        [*ELEMENTS.glob("*.json"), *CONTRACTS.glob(f"*/*/{PREVIEW}"), *CONTRACTS.glob(f"*/*/{DEMOS}/*.json")]
    )
    return {element_id(file): json.loads(file.read_text()) for file in files}


def example_source(registry, owner, example):  # noqa: ANN001, ANN201
    """Demo — идентификатор демонстрации, sample — ключ образца в samples (bundle.md, «Манифесты документации»)."""
    if "demo" in example:
        return {**example, "demo": element_id(owner.entity / DEMOS / f"{example['demo']}.json")}
    contract, _, name = example["sample"].rpartition("#")
    if contract:
        owner = next(c for c in registry if c.kind == "public" and c.layer == "components" and c.name == contract)
    return {**example, "sample": f"{owner.id}#{name}"}


def collect_manifests(registry):  # noqa: ANN001, ANN201
    """Манифесты документации по идентификатору контракта; примеры — идентификаторами.

    Формат — bundle.md, «Манифесты документации».
    """
    result = {}
    for file in sorted(CONTRACTS.glob("*/*/docs.json")):
        data = json.loads(file.read_text())
        owner = registry.by_id[ref_id(file, data["$ref"])]
        result[owner.id] = {
            "sections": [
                {**section, "examples": [example_source(registry, owner, example) for example in section["examples"]]}
                if "examples" in section
                else section
                for section in data["sections"]
            ]
        }
    return result


def git(*args):  # noqa: ANN002, ANN201
    """Вывод команды git в корне репозитория или None, если git или репозитория нет."""
    try:
        result = subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True)  # noqa: PLW1510
    except FileNotFoundError:
        return None
    return result.stdout.strip() if result.returncode == 0 else None


def collect_source(branch):  # noqa: ANN001, ANN201
    """Состояние репозитория, из которого собран набор (bundle.md, «Источник»)."""
    commit = git("rev-parse", "HEAD")
    if commit is None:
        return {"commit": None, "committedAt": None, "branch": None, "dirty": False}
    if branch is None:
        current = git("rev-parse", "--abbrev-ref", "HEAD")
        branch = current if current and current != "HEAD" else None
    return {
        "commit": commit,
        "committedAt": git("show", "-s", "--format=%cI", "HEAD"),
        "branch": branch,
        "dirty": bool(git("status", "--porcelain")),
    }


def dangling(bundle):  # noqa: ANN001, ANN201, C901, PLR0912
    """Ссылки набора на отсутствующие сущности (bundle.md, «Сборка»)."""
    contracts, values = bundle["contracts"], bundle["values"]

    def walk(node, at):  # noqa: ANN001, ANN202
        if isinstance(node, dict):
            for key, item in node.items():
                if key in ("$ref", "extends") and isinstance(item, str) and item not in contracts:
                    yield f"{at}: {key} «{item}» не найден"
                else:
                    yield from walk(item, at)
        elif isinstance(node, list):
            for item in node:
                yield from walk(item, at)

    for key, contract in contracts.items():
        yield from walk(contract, key)
    for key in bundle["figma"]:
        if key not in contracts:
            yield f"figma: {key} — нет контракта"
    for key, manifest in bundle["manifests"].items():
        for section in manifest["sections"]:
            for example in section.get("examples", []):
                if "demo" in example and example["demo"] not in bundle["documentation"]:
                    yield f"manifests: {key} — демонстрация «{example['demo']}» не найдена"
                if "sample" in example and example["sample"] not in bundle["samples"]:
                    yield f"manifests: {key} — образец «{example['sample']}» не найден"
    for key, data in values.items():
        if key not in contracts:
            yield f"values: {key} — нет контракта"
        yield from walk(data["valueType"], key)
        for mode in data["modes"]:
            for name, item in mode["values"].items():
                if isinstance(item, dict) and "alias" in item:
                    target, variant = item["alias"].split("#", 1)
                    names = {n for m in values.get(target, {}).get("modes", []) for n in m["values"]}
                    if variant not in names:
                        yield f"{key}, режим «{mode['name']}», «{name}»: алиас «{item['alias']}» не найден"


def main():  # noqa: ANN201, D103
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--out", default=str(ROOT / "build" / "bundle.json"), help="файл набора")
    parser.add_argument("--branch", help="ветка источника, если HEAD отсоединён (CI)")
    args = parser.parse_args()

    check = subprocess.run([sys.executable, str(ROOT / "tools" / "validate.py")], capture_output=True, text=True)  # noqa: PLW1510
    if check.returncode != 0:
        print(check.stdout, end="")
        print("Набор не собран: репозиторий не проходит проверку")
        return 1

    registry = load_registry()
    theme_dir = THEMES / THEME
    values = collect_values(theme_dir)
    bundle = {
        "specVersions": json.loads((ROOT / "spec-versions.json").read_text()),
        "source": collect_source(args.branch),
        "theme": THEME,
        "contracts": {c.id: rewrite_refs(c.data, c.path) for c in sorted(registry, key=lambda c: c.id)},
        "values": values,
        "figma": collect_figma(),
        "samples": collect_samples(registry),
        "screens": collect_screens(),
        "presets": collect_presets(),
        "icons": collect_icons(values, theme_dir),
        "texts": collect_texts(registry),
        "documentation": collect_documentation(),
        "manifests": collect_manifests(registry),
        "changelogs": collect_changelogs(),
        "checklist": json.loads(CHECKLIST.read_text()),
    }
    problems = list(dangling(bundle))
    for problem in problems:
        print(problem)
    if problems:
        print("Набор не собран: ссылки не разрешились")
        return 1

    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(bundle, ensure_ascii=False, indent=2) + "\n")
    counts = ", ".join(
        f"{key}: {len(bundle[key])}"
        for key in (
            "contracts",
            "values",
            "figma",
            "samples",
            "screens",
            "presets",
            "icons",
            "texts",
            "documentation",
            "manifests",
            "changelogs",
        )
    )
    print(f"Набор собран: {out.relative_to(ROOT) if out.is_relative_to(ROOT) else out} ({counts})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
