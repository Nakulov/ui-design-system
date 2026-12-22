from pathlib import Path

import pytest

from registry.contracts import ROOT, Contract, Registry
from validation.check_values import check_themes, check_values
from validation.repo import Repo

SIZE = Path("themes/default/Size.values.json")
DARK_SIZE = Path("themes/dark/Size.values.json")
PALETTE = Path("themes/default/Palette.values.json")
ICON = Path("themes/default/Icon.values.json")
SVG = Path("themes/default/icons/check.svg")
VALUES_DOC = "docs/project/contracts/values.md"


def enum(path: str, *names: str) -> Contract:
    data = {"name": Path(path).stem, "type": "enum", "values": [{"name": name} for name in names]}
    return Contract(ROOT / path, data)


REGISTRY = Registry(
    [
        enum("contracts/foundation/size/Size.json", "m"),
        enum("contracts/foundation/size/definitions/SizeScale.json", "m"),
        enum("themes/default/Palette.json", "blue", "green"),
        enum("contracts/foundation/icon/Icon.json", "check"),
        Contract(
            ROOT / "contracts/foundation/icon/definitions/IconValue.json",
            {
                "name": "IconValue",
                "type": "object",
                "properties": [{"name": "source", "type": "string", "required": True}],
            },
        ),
    ]
)


def values(ref: str, modes: dict[str, dict], kind: object = "integer") -> dict:
    return {"$ref": ref, "valueType": kind, "modes": [{"name": name, "values": v} for name, v in modes.items()]}


def size(value: object = 24, **changes: object) -> dict:
    return values("foundation/size/Size", {"light": {"m": value}}) | changes


def palette(blue: object, green: object = 2, **changes: object) -> dict:
    return values("Palette", {"light": {"blue": blue, "green": green}}) | changes


def alias(value: str) -> dict:
    return {"$ref": "themes/default/Palette", "value": value}


def report(files: dict[Path, dict], svg: str | None = None) -> list[str]:
    drawings = {} if svg is None else {SVG: svg}
    repo = Repo(files=frozenset(files.keys() | drawings.keys()), registry=REGISTRY, values=files, svg=drawings)
    return [str(problem) for problem in check_values(repo)]


def icon_report(svg: str | None) -> list[str]:
    data = values(
        "foundation/icon/Icon",
        {"light": {"check": {"source": "icons/check.svg"}}},
        {"$ref": "foundation/icon/IconValue"},
    )
    return [line.removeprefix(f"{ICON}: режим «light»: «check»: ") for line in report({ICON: data}, svg)]


def test_valid_values() -> None:
    assert report({SIZE: size(alias("blue")), PALETTE: palette(alias("green"))}) == []
    assert icon_report('<svg viewBox="0 0 24 24"><path fill="#000" style="stroke: none"/></svg>') == []


def test_unknown_contract_reported_by_refs() -> None:
    assert report({SIZE: values("foundation/lost/Lost", {"light": {}})}) == []


def test_location() -> None:
    folder = f"файл значений Size располагается в каталоге темы ({VALUES_DOC}, «Файл значений»)"

    assert report({Path("themes/Size.values.json"): size()}) == [f"themes/Size.values.json: {folder}"]
    assert report({Path("themes/default/Other.values.json"): size()}) == [f"themes/default/Other.values.json: {folder}"]


def test_internal_values_next_to_contract() -> None:
    path = Path("themes/dark/Palette.values.json")

    assert report({path: palette(1) | {"$ref": "themes/default/Palette"}}) == [
        (
            f"{path}: файл значений Palette располагается в каталоге темы рядом с контрактом "
            f"({VALUES_DOC}, «Файл значений»)"
        )
    ]


def test_helper_has_no_values() -> None:
    path = Path("themes/default/SizeScale.values.json")

    assert report({path: size() | {"$ref": "foundation/size/SizeScale"}}) == [
        f"{path}: $ref на вспомогательное определение SizeScale, а не на публичный или внутренний контракт"
    ]


def test_value_type_is_object() -> None:
    assert report({SIZE: size(valueType={"$ref": "foundation/icon/Icon"})}) == [
        f"{SIZE}: valueType ссылается на Icon типа enum, а не object"
    ]


def test_modes() -> None:
    data = size()
    data["modes"] = [{"name": "light", "values": {}}, {"name": "light", "values": {"m": 1, "xl": 2}}]

    assert report({SIZE: data}) == [
        f"{SIZE}: режим «light» встречается больше одного раза",
        f"{SIZE}: режим «light»: нет величин вариантов m",
        f"{SIZE}: режим «light»: не варианты без данных Size: xl",
    ]


def test_value_of_wrong_type() -> None:
    assert report({SIZE: size("big")}) == [f"{SIZE}: режим «light»: m: 'big' — не integer"]


@pytest.mark.parametrize(
    ("colors", "message"),
    [
        ({}, f"нет файла значений {PALETTE}"),
        ({PALETTE: palette("#000000", "#FFFFFF", valueType="color")}, "valueType цели алиаса ({where}) отличается"),
        ({PALETTE: palette(1) | {"modes": [{"name": "light", "values": {}}]}}, "нет варианта «blue» в {where}"),
        ({PALETTE: palette(alias("green"), alias("blue"))}, "циклическая ссылка алиасов через {where}"),
    ],
)
def test_alias(colors: dict[Path, dict], message: str) -> None:
    expected = f"{SIZE}: режим «light»: «m»: " + message.replace("{where}", f"{PALETTE}, режим «light»")

    assert expected in report({SIZE: size(alias("blue"))} | colors)


def test_alias_to_unknown_contract_reported_by_refs() -> None:
    assert report({SIZE: size({"$ref": "foundation/lost/Lost", "value": "m"})}) == []


def test_alias_without_mode_uses_first() -> None:
    dark = size(alias("blue"))
    dark["modes"][0]["name"] = "dark"

    assert report({DARK_SIZE: dark, PALETTE: palette(1)}) == []


def test_alias_falls_back_to_default_theme() -> None:
    data = palette({"$ref": "foundation/size/Size", "value": "m"})

    assert report({PALETTE: data, SIZE: size()}) == []


def test_resource_missing() -> None:
    assert icon_report(None) == ["нет файла icons/check.svg"]


def test_icon_drawing() -> None:
    svg = (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 16"><image/><linearGradient/>'
        '<path fill="red" style="stroke:blue"/></svg>'
    )

    assert icon_report(svg) == [
        f"icons/check.svg: {message}"
        for message in (
            "viewBox «0 0 24 16» не квадратный",
            "растровая вставка <image>",
            "заливка <linearGradient>: рисунок символа одноцветный",
            "несколько цветов: blue, red",
        )
    ]


def test_broken_svg() -> None:
    assert icon_report("<svg>") == ["icons/check.svg: некорректный SVG: no element found: line 1, column 5"]


def test_default_theme_has_all_foundation_values() -> None:
    problems = check_themes(Repo(registry=REGISTRY, values={ICON: values("foundation/icon/Icon", {})}))

    assert [str(problem) for problem in problems] == [
        f"contracts/foundation/size/Size.json: нет файла значений в теме default ({VALUES_DOC}, «Темы»)"
    ]


def test_theme_has_modes_of_default() -> None:
    default = values("foundation/size/Size", {"light": {}, "dark": {}})
    found = {SIZE: default, DARK_SIZE: size(), Path("themes/dark/New.values.json"): size()}

    assert [str(problem) for problem in check_themes(Repo(values=found))] == [
        f"{DARK_SIZE}: нет режимов темы default: dark ({VALUES_DOC}, «Темы»)"
    ]


SPACING = Path("themes/default/Spacing.values.json")
SCALE_REGISTRY = Registry(
    [
        Contract(
            ROOT / "contracts/foundation/spacing/Spacing.json",
            {"name": "Spacing", "type": "enum", "valueType": "integer", "values": [{"name": "m", "value": 12}]},
        )
    ]
)


INLINE_REGISTRY = Registry(
    [
        Contract(
            ROOT / "contracts/foundation/spacing/Spacing.json",
            {"name": "Spacing", "type": "oneOf", "oneOf": [{"$ref": "SpacingScale", "inline": True}]},
        ),
        Contract(
            ROOT / "contracts/foundation/spacing/definitions/SpacingScale.json",
            {"name": "SpacingScale", "type": "enum", "valueType": "integer", "values": [{"name": "m", "value": 12}]},
        ),
    ]
)


@pytest.mark.parametrize(
    ("registry", "path"),
    [
        (SCALE_REGISTRY, SPACING),
        (SCALE_REGISTRY, Path("themes/dark/Spacing.values.json")),
        (INLINE_REGISTRY, SPACING),
    ],
)
def test_scale_values_not_in_theme(registry: Registry, path: Path) -> None:
    found = {path: values("foundation/spacing/Spacing", {"default": {"m": 12}})}
    repo = Repo(files=frozenset(found), registry=registry, values=found)

    assert [str(problem) for problem in check_values(repo)] == [
        f"{path}: величины Spacing записаны в контракте (valueType): файл значений не нужен ({VALUES_DOC}, «Темы»)"
    ]
    assert list(check_themes(Repo(registry=registry))) == []
