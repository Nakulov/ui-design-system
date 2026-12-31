"""Проверки файлов значений и тем (docs/project/contracts/values.md)."""

from collections.abc import Iterator
from dataclasses import dataclass
from pathlib import Path
from xml.etree import ElementTree as ET

from registry.contracts import DEFAULT_THEME, ICON, ROLE_CUSTOM, ROOT, THEMES, Contract, ref_id
from validation.problem import Problem
from validation.repeats import duplicates
from validation.repo import Json, Repo, contract_path

THEMES_DIR = THEMES.relative_to(ROOT)
SVG_PAINTS = ("fill", "stroke", "stop-color", "color")
SVG_NO_PAINT = {"none", "currentcolor", "inherit", "transparent"}
SVG_GRADIENTS = {"linearGradient", "radialGradient", "pattern"}
ROLE_FILES = "(docs/project/contracts/values.md, «Открытая шкала»)"


@dataclass(frozen=True)
class _Place:
    """Величина в файле значений."""

    path: Path
    mode: str
    key: str

    def __str__(self) -> str:
        return f"режим «{self.mode}»: «{self.key}»"


def check_values(repo: Repo) -> Iterator[Problem]:
    """Проверяет файлы значений: расположение, режимы, величины вариантов, алиасы и файлы ресурсов.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки файлов значений.
    """
    for path, data in repo.values.items():
        target = repo.registry.by_id.get(ref_id(ROOT / path, data["$ref"], repo.registry.files))
        if target is None:
            continue
        if repo.registry.scale(target) is not None:
            yield Problem(
                path,
                f"величины {target.name} записаны в контракте (valueType): файл значений не нужен "
                "(docs/project/contracts/values.md, «Темы»)",
            )
            continue
        for message in _location_messages(path, target):
            yield Problem(path, message)
        kind = _value_type(repo, path)
        if isinstance(kind, Contract) and kind.type != "object":
            yield Problem(path, f"valueType ссылается на {kind.name} типа {kind.type}, а не object")
            continue
        for message in (
            *_mode_messages(repo, target, data),
            *_value_messages(repo, path, target),
            *_role_messages(repo, path, target, data),
        ):
            yield Problem(path, message)


def check_themes(repo: Repo) -> Iterator[Problem]:
    """Проверяет темы: в default есть величины foundation без величин в контракте, в остальных — все режимы default.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки тем.
    """
    for contract in repo.registry:
        is_foundation = contract.kind == "public" and contract.layer == "foundation"
        in_contract = repo.registry.scale(contract) is not None
        if is_foundation and not in_contract and DEFAULT_THEME / f"{contract.name}.values.json" not in repo.values:
            yield Problem(
                contract_path(contract), "нет файла значений в теме default (docs/project/contracts/values.md, «Темы»)"
            )
    for path, data in repo.values.items():
        base = repo.values.get(DEFAULT_THEME / path.name)
        if path.parent.parent != THEMES_DIR or base is None:
            continue
        names = {mode["name"] for mode in data["modes"]}
        missing = [mode["name"] for mode in base["modes"] if mode["name"] not in names]
        if missing:
            yield Problem(
                path, f"нет режимов темы default: {', '.join(missing)} (docs/project/contracts/values.md, «Темы»)"
            )


def _location_messages(path: Path, target: Contract) -> Iterator[str]:
    if target.kind == "helper":
        yield f"$ref на внутренний тип {target.name} из definitions/, а не на публичный или внутренний контракт"
    internal = target.kind == "internal"
    folder = contract_path(target).parent if internal else path.parent
    outside = target.kind == "public" and path.parent.parent != THEMES_DIR
    if path != folder / f"{target.name}.values.json" or outside:
        yield (
            f"файл значений {target.name} располагается в каталоге темы{' рядом с контрактом' if internal else ''} "
            "(docs/project/contracts/values.md, «Файл значений»)"
        )


def _mode_messages(repo: Repo, target: Contract, data: dict[str, Json]) -> Iterator[str]:
    keys = {variant.name for variant in repo.registry.variants(target) if not variant.has_data}
    for name in duplicates(mode["name"] for mode in data["modes"]):
        yield f"режим «{name}» встречается больше одного раза"
    for mode in data["modes"]:
        present = mode["values"].keys()
        if keys - present:
            yield f"режим «{mode['name']}»: нет величин вариантов {', '.join(sorted(keys - present))}"
        if present - keys:
            extra = ", ".join(sorted(present - keys))
            yield f"режим «{mode['name']}»: не варианты без данных {target.name}: {extra}"


def _value_messages(repo: Repo, path: Path, target: Contract) -> Iterator[str]:
    kind = _value_type(repo, path)
    for mode in repo.values[path]["modes"]:
        for key, value in mode["values"].items():
            place = _Place(path, mode["name"], key)
            if isinstance(value, dict) and "$ref" in value:
                yield from _alias_messages(repo, place, value)
            elif kind is not None:
                for message in repo.registry.value_errors(value, kind, key):
                    yield f"режим «{mode['name']}»: {message}"
                if isinstance(value, dict) and isinstance(value.get("source"), str):
                    yield from _resource_messages(repo, place, value["source"], is_icon=target.id == ICON)


def _role_messages(repo: Repo, path: Path, target: Contract, data: dict[str, Json]) -> Iterator[str]:
    """Файл значений открытой шкалы: имя `custom` занято, `valueType` связан с контрактом."""
    if target.type != "role":
        return
    for mode in data["modes"]:
        if ROLE_CUSTOM in mode["values"]:
            yield f"режим «{mode['name']}»: имя {ROLE_CUSTOM} занято {ROLE_FILES}"
    own, expected = _value_type(repo, path), repo.registry.value_type(target)
    if own is not None and expected is not None:
        yield from _role_type_messages(repo, target, [mode["name"] for mode in data["modes"]], own, expected)


def _role_type_messages(
    repo: Repo, target: Contract, modes: list[str], own: str | Contract, expected: str | Contract
) -> Iterator[str]:
    """Сверяет `valueType` файла с `valueType` контракта открытой шкалы.

    Один режим — типы равны; несколько — `valueType` контракта — объект, свойства которого названы режимами и имеют
    тип файла (docs/project/contracts/values.md, «Открытая шкала»).
    """
    if len(modes) == 1:
        if own != expected:
            yield f"valueType файла отличается от valueType {target.name} {ROLE_FILES}"
        return
    if not isinstance(expected, Contract) or expected.type != "object":
        yield f"режимов несколько: valueType {target.name} — не объект со свойствами-режимами {ROLE_FILES}"
        return
    props = {
        prop["name"]: repo.registry.resolve(owner, prop.get("$ref")) or prop.get("type")
        for owner, prop in repo.registry.declared_properties(expected)
    }
    if set(props) != set(modes):
        yield f"режимы {', '.join(modes)} не совпадают со свойствами {expected.name}: {', '.join(props)} {ROLE_FILES}"
    for name, kind in props.items():
        if name in modes and kind != own:
            yield f"режим «{name}»: тип свойства {expected.name}.{name} отличается от valueType файла {ROLE_FILES}"


def _alias_messages(repo: Repo, place: _Place, alias: dict[str, str]) -> Iterator[str]:
    """Идёт по алиасам до величины: цель есть, тип тот же, цикла нет (docs/project/contracts/values.md, «Алиасы»)."""
    path, kind, seen = place.path, _value_type(repo, place.path), set()
    while isinstance(alias, dict) and "$ref" in alias:
        target = repo.registry.by_id.get(ref_id(ROOT / path, alias["$ref"], repo.registry.files))
        if target is None:
            return
        path = _values_file(repo, path, target)
        if path not in repo.values:
            yield f"{place}: нет файла значений {path.as_posix()}"
            return
        modes = repo.values[path]["modes"]
        mode = next((mode for mode in modes if mode["name"] == place.mode), modes[0])
        where = f"{path.as_posix()}, режим «{mode['name']}»"
        step = (path, mode["name"], alias["value"])
        problem = None
        if step in seen:
            problem = f"циклическая ссылка алиасов через {where}"
        elif _value_type(repo, path) != kind:
            problem = f"valueType цели алиаса ({where}) отличается"
        elif alias["value"] not in mode["values"]:
            problem = f"нет варианта «{alias['value']}» в {where}"
        if problem:
            yield f"{place}: {problem}"
            return
        seen.add(step)
        alias = mode["values"][alias["value"]]


def _resource_messages(repo: Repo, place: _Place, source: str, *, is_icon: bool) -> Iterator[str]:
    file = place.path.parent / source
    if file not in repo.files:
        yield f"{place}: нет файла {source}"
    elif is_icon and file in repo.svg:
        for problem in _svg_messages(repo.svg[file]):
            yield f"{place}: {source}: {problem}"


def _svg_messages(text: str) -> Iterator[str]:
    try:
        root = ET.fromstring(text)  # noqa: S314 рисунки темы лежат в репозитории, чужих нет
    except ET.ParseError as e:
        yield f"некорректный SVG: {e}"
        return
    box = (root.get("viewBox") or "").replace(",", " ").split()
    if len(box) != len(("x", "y", "width", "height")) or box[2] != box[3]:
        yield f"viewBox «{root.get('viewBox')}» не квадратный"
    tags = {node.tag.rsplit("}", 1)[-1] for node in root.iter()}
    if "image" in tags:
        yield "растровая вставка <image>"
    for tag in sorted(tags & SVG_GRADIENTS):
        yield f"заливка <{tag}>: рисунок символа одноцветный"
    colors = {color for node in root.iter() for color in _colors(node)}
    if len(colors) > 1:
        yield f"несколько цветов: {', '.join(sorted(colors))}"


def _colors(node: ET.Element) -> Iterator[str]:
    pairs = (part.split(":", 1) for part in (node.get("style") or "").split(";") if ":" in part)
    style = {key.strip(): value for key, value in pairs}
    for paint in SVG_PAINTS:
        color = (node.get(paint) or style.get(paint) or "").strip().lower()
        if color and color not in SVG_NO_PAINT:
            yield color


def _value_type(repo: Repo, path: Path) -> str | Contract | None:
    """Возвращает тип величин файла: примитивный тип или контракт; None — ссылка не разрешилась."""
    kind = repo.values[path]["valueType"]
    return (
        kind
        if isinstance(kind, str)
        else repo.registry.by_id.get(ref_id(ROOT / path, kind["$ref"], repo.registry.files))
    )


def _values_file(repo: Repo, theme_file: Path, target: Contract) -> Path:
    name = f"{target.name}.values.json"
    if target.kind == "internal":
        return contract_path(target).with_name(name)
    own = theme_file.parent / name
    return own if own in repo.files else DEFAULT_THEME / name
