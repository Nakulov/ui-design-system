"""Проверки документации Figma: шаблоны-модели и манифесты (docs/project/figma/manifest.md)."""

import json
import re
from collections.abc import Iterator
from pathlib import Path

from generation.samples import is_generated
from registry.contracts import COMPONENT, DEFAULT_THEME, DEMOS, LOWER_CAMEL, PREVIEW, ROOT, Contract, fill
from validation.problem import Problem
from validation.repeats import duplicates
from validation.repo import Json, Repo, contract_path

HOLE = re.compile(r'"\$([A-Za-z0-9]+)"')
WHERE_LIBRARY = "(docs/project/figma/documentation.md, «Библиотека оформления»)"
WHERE_SECTIONS = "(docs/project/figma/manifest.md, «Секции по видам сущностей»)"
# Секции по слою сущности: тип → есть ли в секции примеры.
SECTIONS = {
    "components": {"overview": True, "properties": False, "variants": True, "usage": False, "platformSupport": False},
    "core": {
        "overview": False,
        "properties": False,
        "variants": True,
        "states": True,
        "layoutBehavior": True,
        "usage": False,
        "platformSupport": False,
    },
}


def check_elements(repo: Repo) -> Iterator[Problem]:
    """Проверяет шаблоны-модели: дырки объявлены и используются, модель с подставленными `sample` верна.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки шаблонов.
    """
    for path, element in repo.elements.items():
        holes = element["holes"]
        if not LOWER_CAMEL.fullmatch(path.stem):
            yield Problem(path, "имя элемента не в lowerCamelCase")
        if path.parent.name == DEMOS and holes:
            yield Problem(path, f"у демонстрации нет дырок: holes пустой {WHERE_LIBRARY}")
        used = set(HOLE.findall(json.dumps(element["model"], ensure_ascii=False)))
        for name in sorted(used - holes.keys()):
            yield Problem(path, f"дырка «${name}» не объявлена в holes")
        for name in sorted(holes.keys() - used):
            yield Problem(path, f"дырка «{name}» не используется в model")
        if used <= holes.keys() and COMPONENT in repo.registry.by_id:
            model = fill(element["model"], {name: hole["sample"] for name, hole in holes.items()})
            for message in repo.registry.model_errors(model, repo.registry.by_id[COMPONENT], "модель"):
                yield Problem(path, f"с подставленными sample: {message}")


def check_previews(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что превью есть у каждой публичной foundation-сущности с величинами и только у неё.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки превью.
    """
    expected = {
        contract_path(contract).with_name(PREVIEW): contract
        for contract in repo.registry
        if contract.kind == "public"
        and contract.layer == "foundation"
        and (DEFAULT_THEME / f"{contract.name}.values.json" in repo.values or repo.registry.scale(contract) is not None)
    }
    for path, contract in sorted(expected.items()):
        if path not in repo.files:
            yield Problem(contract_path(contract), f"нет превью величин {path.as_posix()} {WHERE_LIBRARY}")
    for path, element in repo.elements.items():
        if path.name != PREVIEW:
            continue
        if path not in expected:
            yield Problem(path, "превью без публичной foundation-сущности с файлом значений")
        elif set(element["holes"]) != {"value"}:
            yield Problem(path, "у превью одна дырка value — имя варианта")


def check_manifests(repo: Repo) -> Iterator[Problem]:
    """Проверяет манифесты: есть у каждой сущности, видимой в Figma, секции и примеры по виду сущности.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки манифестов.
    """
    owners = {
        contract_path(contract).with_name("docs.json"): contract
        for contract in repo.registry
        if contract.kind == "public"
        and contract.layer in SECTIONS
        and contract.data.get("releaseVersions", {}).get("figma") != "willNotBeReleased"
    }
    for path, contract in sorted(owners.items()):
        if path not in repo.files:
            yield Problem(
                contract_path(contract),
                f"нет манифеста документации {path.name} (docs/project/figma/manifest.md, «Структура»)",
            )
    for path, manifest in repo.manifests.items():
        if path in owners:
            for message in _manifest_messages(repo, owners[path], manifest):
                yield Problem(path, message)
        else:
            yield Problem(
                path,
                "манифест есть только у публичных компонентов и сущностей core, видимых в Figma "
                "(docs/project/figma/manifest.md, «Структура»)",
            )


def check_unused_demos(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что каждую демонстрацию показывает манифест её сущности.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Неиспользуемые демонстрации.
    """
    used = {
        path.parent / DEMOS / f"{example.get('demo')}.json"
        for path, manifest in repo.manifests.items()
        for section in manifest["sections"]
        for example in section.get("examples", [])
    }
    for path in repo.elements:
        manifest = path.parent.with_name("docs.json")
        broken = manifest in repo.files and manifest not in repo.manifests  # о битом манифесте сообщает загрузка
        if path.parent.name == DEMOS and path not in used and not broken:
            yield Problem(path, "демонстрация не используется ни одним манифестом")


def _manifest_messages(repo: Repo, owner: Contract, manifest: dict[str, Json]) -> Iterator[str]:
    sections = manifest["sections"]
    if manifest["$ref"] != owner.name:
        yield f"$ref «{manifest['$ref']}»: ожидается «{owner.name}» — контракт рядом с манифестом"
    for i, section in enumerate(sections):
        yield from _section_messages(repo, owner, section, f"sections[{i}]")
    for name in duplicates(section["id"] for section in sections):
        yield f"id секции «{name}» повторяется"
    types = [section["type"] for section in sections]
    if types.count("platformSupport") != 1 or types[-1] != "platformSupport":
        yield f"секция platformSupport обязательна, одна и последняя {WHERE_SECTIONS}"


def _section_messages(repo: Repo, owner: Contract, section: dict[str, Json], at: str) -> Iterator[str]:
    kind, allowed = section["type"], SECTIONS[owner.layer]
    if kind not in allowed:
        yield f"{at}: type из {', '.join(sorted(allowed))} {WHERE_SECTIONS}"
        return
    if kind == "overview" and "title" in section:
        yield f"{at}: поле «title» не допускается в секции overview {WHERE_SECTIONS}"
    if kind != "overview" and "title" not in section:
        yield f"{at}: нет title"
    examples = section.get("examples", [])
    if not allowed[kind]:
        if examples:
            yield f"{at}: поле «examples» не допускается в секции {kind} {WHERE_SECTIONS}"
        return
    if not examples:
        yield f"{at}: нет примеров examples"
    if kind == "overview" and len(examples) > 1:
        yield f"{at}: в Overview компонента ровно один основной пример {WHERE_SECTIONS}"
    for j, example in enumerate(examples):
        yield from _example_messages(repo, owner, example, f"{at}.examples[{j}]")
    for name in duplicates(example["id"] for example in examples):
        yield f"{at}: id примера «{name}» повторяется"


def _example_messages(repo: Repo, owner: Contract, example: dict[str, str], at: str) -> Iterator[str]:
    is_component = owner.layer == "components"
    source, other = ("sample", "demo") if is_component else ("demo", "sample")
    if other in example:
        yield (
            f"{at}: {other} не допускается у {'компонента' if is_component else 'core'}, пример — {source} "
            "(docs/project/figma/manifest.md, «Примеры»)"
        )
    name = example.get(source, "")
    if is_component and (problem := _sample_problem(repo, name)):
        yield f"{at}: sample «{name}» — {problem} (docs/project/figma/manifest.md, «Примеры компонентов»)"
    if not is_component and contract_path(owner).parent / DEMOS / f"{name}.json" not in repo.files:
        yield (f"{at}: demo «{name}» — нет файла в {DEMOS}/ сущности (docs/project/figma/manifest.md, «Демонстрации»)")


def _sample_problem(repo: Repo, reference: str) -> str | None:
    """Проверяет ссылку на образец: путь от корня к образцу компонента, не сгенерированному.

    Args:
        repo: Содержимое репозитория.
        reference: Значение sample примера.

    Returns:
        Текст ошибки или None, если ссылка верна.
    """
    path = Path(reference)
    owner = repo.registry.by_entity.get(ROOT / path.parent.parent)
    if path.parent.name != "samples" or owner is None or owner.layer != "components":
        return "не образец компонента: ожидается путь contracts/components/<сущность>/samples/<имя>.json"
    if path not in repo.files:
        return "нет файла"
    if is_generated(path):
        return "сгенерированный образец в документации не используется"
    return None
