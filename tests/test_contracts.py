import json
from collections.abc import Callable
from pathlib import Path

import pytest

from registry.contracts import (
    COMPONENT,
    CONTRACTS,
    ROOT,
    STATE_TREES,
    Contract,
    Registry,
    expand,
    file_id,
    id_path,
    load_registry,
    ref_id,
    theme_roles,
)

SIZE = "foundation/size/Size"
AUTO = {"$ref": "Mode", "inline": True}
LABEL = {"name": "Label", "type": "string", "sample": "Купить"}
PERCENT = {"name": "Percent", "type": "integer", "min": 0, "max": 100}
POSITIVE = {"name": "Positive", "type": "float", "exclusiveMin": 0}


def errors(value: object, *properties: dict) -> list[str]:
    rows = {"name": "Rows", "type": "oneOf", "oneOf": [{"name": "count", "type": "integer", "min": 1}, AUTO]}
    size = {"name": "Size", "type": "object", "properties": list(properties)}
    mode = {"name": "Mode", "type": "enum", "values": [{"name": "unlimited"}]}
    share = {"name": "Share", "type": "oneOf", "oneOf": [{"$ref": "Percent"}, AUTO]}
    scale = {"name": "Scale", "type": "enum", "valueType": "integer"}
    scale["values"] = [{"name": "none"}, {"name": "s", "value": 8}, {"name": "l", "value": 16}]
    step = {
        "name": "Step",
        "type": "oneOf",
        "oneOf": [{"$ref": "Scale", "inline": True}, {"$ref": "Custom", "name": "custom"}],
    }
    custom = {
        "name": "Custom",
        "type": "object",
        "properties": [{"name": "value", "type": "integer", "required": True}],
    }
    files = {
        "Scale": scale,
        "Step": step,
        "Custom": custom,
        "Size": size,
        "Rows": rows,
        "Mode": mode,
        "Label": LABEL,
        "Percent": PERCENT,
        "Share": share,
        "Positive": POSITIVE,
    }
    contracts = [
        Contract(ROOT / "contracts/foundation/size" / ("" if name == "Size" else "definitions") / f"{name}.json", data)
        for name, data in files.items()
    ]
    registry = Registry(contracts)
    return list(registry.value_errors(value, registry.by_id[SIZE], "size"))


def prop(name: str, *, required: bool = False, **kind: object) -> dict:
    return {"name": name, "required": required, **kind}


@pytest.mark.parametrize(
    ("bounds", "value", "messages"),
    [
        ({"min": 1}, 0.5, ["size.a: 0.5 — меньше 1"]),
        ({"min": 1}, 1, []),
        ({"min": 1}, 1.5, []),
        ({"exclusiveMin": 0}, -1, ["size.a: -1 — должно быть больше 0"]),
        ({"exclusiveMin": 0}, 0, ["size.a: 0 — должно быть больше 0"]),
        ({"exclusiveMin": 0}, 0.1, []),
        ({"max": 1}, 1.5, ["size.a: 1.5 — больше 1"]),
        ({"max": 1}, 1, []),
        ({"max": 1}, 0.5, []),
    ],
)
def test_bound_of_property(bounds: dict, value: float, messages: list[str]) -> None:
    assert errors({"a": value}, prop("a", type="float", **bounds)) == messages


@pytest.mark.parametrize(("value", "messages"), [(0, ["size.a.count: 0 — меньше 1"]), (1, []), (2, [])])
def test_bound_of_variant(value: int, messages: list[str]) -> None:
    assert errors({"a": {"count": value}}, prop("a", **{"$ref": "Rows"})) == messages


def test_wrong_type_reported_once() -> None:
    low, high = prop("low", type="integer", min=1), prop("high", type="integer", min=1, notLessThan="low")

    assert errors({"low": "s", "high": True}, low, high) == [
        "size.low: 's' — не integer",
        "size.high: True — не integer",
    ]


@pytest.mark.parametrize(
    ("value", "messages"),
    [
        ({"low": 5, "high": {"count": 3}}, ["size.high: 3 — меньше «low» (5)"]),
        ({"low": 3, "high": {"count": 3}}, []),
        ({"low": 3, "high": {"count": 5}}, []),
        ({"low": 5, "high": "unlimited"}, []),
        ({"low": 5}, []),
        ({"high": {"count": 1}}, []),
        ({"low": 5, "high": {"nope": 1}}, ["size.high: «nope» — не вариант с данными Rows"]),
        ({"low": 5, "high": {"count": "x"}}, ["size.high.count: 'x' — не integer"]),
        (
            {"low": 5, "high": {"count": 3, "unlimited": True}},
            ["size.high: ожидается имя варианта Rows или объект с одним ключом"],
        ),
    ],
)
def test_not_less_than(value: dict, messages: list[str]) -> None:
    high = prop("high", notLessThan="low", **{"$ref": "Rows"})

    assert errors(value, prop("low", type="integer"), high) == messages


@pytest.mark.parametrize(
    ("value", "messages"),
    [
        ({"low": "l", "high": "s"}, ["size.high: 8 — меньше «low» (16)"]),
        ({"low": "s", "high": "l"}, []),
        ({"low": "l", "high": {"custom": {"value": 8}}}, ["size.high: 8 — меньше «low» (16)"]),
        ({"low": {"custom": {"value": 8}}, "high": "l"}, []),
        ({"low": "l", "high": "none"}, []),
    ],
)
def test_not_less_than_between_scales(value: dict, messages: list[str]) -> None:
    low, high = prop("low", **{"$ref": "Step"}), prop("high", notLessThan="low", **{"$ref": "Step"})

    assert errors(value, low, high) == messages


def test_expand() -> None:
    label = Contract(ROOT / "contracts/foundation/size/definitions/Label.json", LABEL)
    percent = Contract(ROOT / "contracts/foundation/size/definitions/Percent.json", PERCENT)
    frame = Contract(ROOT / "contracts/foundation/size/definitions/Frame.json", {"name": "Frame", "type": "object"})
    bounds = {"min": 1}

    assert expand(label, bounds) == ("string", LABEL, "Label")
    assert expand(percent, bounds) == ("integer", PERCENT, "Percent")
    assert expand("integer", bounds) == ("integer", bounds, None)
    assert expand(frame, bounds) == (frame, bounds, None)
    assert expand(None, bounds) == (None, bounds, None)


@pytest.mark.parametrize(("value", "messages"), [("Купить", []), (5, ["size.a: 5 — не string"])])
def test_named_string(value: object, messages: list[str]) -> None:
    assert errors({"a": value}, prop("a", **{"$ref": "Label"})) == messages


@pytest.mark.parametrize(
    ("value", "messages"),
    [
        (50, []),
        (0, []),
        (100, []),
        (-1, ["size.a: -1 — меньше 0 (Percent)"]),
        (101, ["size.a: 101 — больше 100 (Percent)"]),
        (1.5, ["size.a: 1.5 — не integer"]),
    ],
)
def test_named_number_bounds(value: object, messages: list[str]) -> None:
    assert errors({"a": value}, prop("a", **{"$ref": "Percent"})) == messages


@pytest.mark.parametrize(
    ("value", "messages"),
    [
        (0.1, []),
        (0, ["size.a: 0 — должно быть больше 0 (Positive)"]),
        (-1, ["size.a: -1 — должно быть больше 0 (Positive)"]),
    ],
)
def test_named_number_exclusive_min(value: object, messages: list[str]) -> None:
    assert errors({"a": value}, prop("a", **{"$ref": "Positive"})) == messages


def test_named_type_in_array_and_variant() -> None:
    items = prop("a", type="array", items={"$ref": "Percent"})

    assert errors({"a": [50, 101]}, items) == ["size.a[1]: 101 — больше 100 (Percent)"]
    assert errors({"a": {"percent": 101}}, prop("a", **{"$ref": "Share"})) == [
        "size.a.percent: 101 — больше 100 (Percent)"
    ]


@pytest.mark.parametrize(
    ("ref", "high", "messages"),
    [
        ("Percent", 40, ["size.high: 40 — меньше «low» (50)"]),
        ("Percent", 60, []),
        ("Share", {"percent": 40}, ["size.high: 40 — меньше «low» (50)"]),
        ("Share", {"percent": 60}, []),
    ],
)
def test_not_less_than_named_number(ref: str, high: object, messages: list[str]) -> None:
    low = prop("low", **{"$ref": "Percent"})

    assert errors({"low": 50, "high": high}, low, prop("high", notLessThan="low", **{"$ref": ref})) == messages


def test_not_less_than_compares_defaults() -> None:
    low, base = prop("low", type="integer", default=4), prop("base", type="integer", default=2)
    high = prop("high", type="integer", notLessThan="low", defaultsTo="base")

    assert errors({}, low, base, high) == ["size.high: 2 — меньше «low» (4)"]
    assert errors({"high": 3}, low, base, high) == ["size.high: 3 — меньше «low» (4)"]
    assert errors({"base": 4}, low, base, high) == []


def test_text_field_lines() -> None:
    registry = load_registry()
    model = json.loads((CONTRACTS / "components/textField/samples/TextFieldSampleMin.json").read_text(encoding="utf-8"))
    model["TextField"]["lines"] = {"multi": {"min": 5, "max": {"count": 3}}}

    assert list(registry.model_errors(model, registry.by_id[COMPONENT], "model")) == [
        "model.TextField.lines.multi.max: 3 — меньше «min» (5)"
    ]


BADGE = {
    "name": "Badge",
    "type": "object",
    "extends": "core/component/Component",
    "overrides": [
        {"name": "appearance", "variants": ["plain"]},
        {"name": "gap", "default": 2},
        {"name": "shape", "variants": ["round"]},
    ],
}


@pytest.mark.parametrize(
    ("value", "messages"),
    [
        ({"appearance": "plain", "shape": {"round": 1}}, []),
        ({"appearance": "control"}, ["badge.appearance: «control» вне variants (plain)"]),
        ({"appearance": "plain", "shape": {"square": 1}}, ["badge.shape: «square» вне variants (round)"]),
        ({"appearance": "plain", "gap": "x"}, ["badge.gap: 'x' — не integer"]),
        ({"appearance": "glass"}, ["badge.appearance: «glass» — не вариант без данных Look"]),
        ({}, ["badge: нет обязательного поля «appearance»"]),
    ],
)
def test_overrides_narrow_base_fields(
    component_registry: Callable[[dict], Registry], value: dict, messages: list[str]
) -> None:
    registry = component_registry(BADGE)

    assert list(registry.value_errors(value, registry.by_id["components/badge/Badge"], "badge")) == messages


MARKS_BASE = {
    "name": "Component",
    "type": "base",
    "properties": [{"name": "marks", "type": "array", "items": {"$ref": "Look"}, "required": False}],
}
MARKS_LOOK = {"name": "Look", "type": "enum", "values": [{"name": "plain"}, {"name": "control"}]}


def marked(variants: list[str]) -> Registry:
    folder = ROOT / "contracts/core/component"
    badge = {
        "name": "Badge",
        "type": "object",
        "extends": "core/component/Component",
        "overrides": [{"name": "marks", "variants": variants}],
    }
    return Registry(
        [
            Contract(folder / "Component.json", MARKS_BASE),
            Contract(folder / "definitions/Look.json", MARKS_LOOK),
            Contract(ROOT / "contracts/components/badge/Badge.json", badge),
        ]
    )


@pytest.mark.parametrize(
    ("variants", "value", "messages"),
    [
        (["plain"], {"marks": ["plain"]}, []),
        (["plain"], {"marks": ["control"]}, ["badge.marks[0]: «control» вне variants (plain)"]),
        (["plain"], {"marks": ["plain", "control"]}, ["badge.marks[1]: «control» вне variants (plain)"]),
        (["plain"], {"marks": ["glass"]}, ["badge.marks[0]: «glass» — не вариант без данных Look"]),
        ([], {"marks": ["plain"]}, ["badge.marks[0]: «plain» вне variants ()"]),
        ([], {}, []),
    ],
)
def test_overrides_narrow_array_items(variants: list[str], value: dict, messages: list[str]) -> None:
    registry = marked(variants)

    assert list(registry.value_errors(value, registry.by_id["components/badge/Badge"], "badge")) == messages


SCALE = {"name": "SizeScale", "type": "enum", "valueType": "integer", "values": [{"name": "m", "value": 12}]}
INLINE = {"name": "Size", "type": "oneOf", "oneOf": [{"$ref": "SizeScale", "inline": True}]}


def scales(*contracts: dict) -> Registry:
    folder = ROOT / "contracts/foundation/size"
    return Registry(
        [
            Contract(folder / ("" if data["name"] == "Size" else "definitions") / f"{data['name']}.json", data)
            for data in contracts
        ]
    )


def test_scale_of_one_of_and_enum() -> None:
    registry = scales(INLINE, SCALE)
    scale = registry.by_id["foundation/size/definitions/SizeScale"]

    assert registry.scale(registry.by_id[SIZE]) is scale
    assert registry.scale(scale) is scale


@pytest.mark.parametrize(
    "contracts",
    [
        (INLINE, {"name": "SizeScale", "type": "enum", "values": [{"name": "m"}]}),
        ({"name": "Size", "type": "object", "properties": []},),
        ({"name": "Size", "type": "enum", "values": [{"name": "m"}]},),
    ],
)
def test_no_scale(contracts: tuple[dict, ...]) -> None:
    registry = scales(*contracts)

    assert registry.scale(registry.by_id[SIZE]) is None


def test_value_type() -> None:
    style = {"name": "SizeStyle", "type": "object", "properties": []}
    registry = scales(SCALE | {"valueType": {"$ref": "SizeStyle"}}, style)
    scale = registry.by_id["foundation/size/definitions/SizeScale"]

    primitive = scales(SCALE)
    broken = scales(SCALE | {"valueType": {"$ref": "Nope"}})

    assert primitive.value_type(primitive.by_id["foundation/size/definitions/SizeScale"]) == "integer"
    assert registry.value_type(scale) is registry.by_id["foundation/size/definitions/SizeStyle"]
    assert broken.value_type(broken.by_id["foundation/size/definitions/SizeScale"]) is None


@pytest.mark.parametrize(
    ("path", "expected"),
    [
        ("contracts/foundation/color/ColorRole.json", "public"),
        ("contracts/foundation/color/definitions/ThemedColor.json", "helper"),
        ("themes/default/ColorPalette.json", "internal"),
    ],
)
def test_kind(path: str, expected: str) -> None:
    assert Contract(ROOT / path, {"name": Path(path).stem}).kind == expected


@pytest.mark.parametrize(
    ("path", "expected"),
    [
        ("contracts/components/text/definitions/TextColor.json", "components/text/definitions/TextColor"),
        ("contracts/core/layout/demos/pinned.json", "core/layout/demos/pinned"),
        ("themes/default/ColorPalette.json", "themes/default/ColorPalette"),
    ],
)
def test_file_id(path: str, expected: str) -> None:
    assert file_id(ROOT / path) == expected


REF_FILES = frozenset(
    {
        Path("contracts/components/text/Text.json"),
        Path("contracts/components/text/definitions/TextColor.json"),
        Path("contracts/components/text/definitions/rich/TextRichColor.json"),
        Path("contracts/components/text/samples/TextSampleMax.json"),
        Path("contracts/components/text/docs/README.md"),
    }
)
TEXT_FILE = ROOT / "contracts/components/text/Text.json"


@pytest.mark.parametrize(
    ("file", "ref", "expected"),
    [
        (ROOT / "contracts/components/text/definitions/TextColor.json", "Text", "components/text/Text"),
        (TEXT_FILE, "TextColor", "components/text/definitions/TextColor"),
        (TEXT_FILE, "TextRichColor", "components/text/definitions/rich/TextRichColor"),
        (TEXT_FILE, "TextSampleMax", "components/text/TextSampleMax"),
        (TEXT_FILE, "Lost", "components/text/Lost"),
        (TEXT_FILE, "core/event/Event", "core/event/Event"),
        (ROOT / "themes/default/Icon.values.json", "IconValue", "themes/default/IconValue"),
    ],
)
def test_ref_id(file: Path, ref: str, expected: str) -> None:
    assert ref_id(file, ref, REF_FILES) == expected


ID_FILES = frozenset(
    {
        Path("contracts/components/text/Text.json"),
        Path("contracts/components/text/definitions/TextColor.json"),
        Path("themes/default/ColorPalette.json"),
    }
)


@pytest.mark.parametrize(
    ("ident", "expected"),
    [
        ("components/text/Text", Path("contracts/components/text/Text.json")),
        ("components/text/definitions/TextColor", Path("contracts/components/text/definitions/TextColor.json")),
        ("themes/default/ColorPalette", Path("themes/default/ColorPalette.json")),
        ("components/text/TextColor", None),
    ],
)
def test_id_path(ident: str, expected: Path | None) -> None:
    assert id_path(ident, ID_FILES) == expected


COLOR_FOLDER = ROOT / "contracts/foundation/color"
THEMED = {
    "name": "ThemedColor",
    "type": "object",
    "properties": [
        {"name": "light", "type": "color", "required": True},
        {"name": "dark", "type": "color", "required": True},
    ],
}


def color_roles(*, custom: bool = True) -> Registry:
    role = {"name": "ColorRole", "type": "role", "valueType": {"$ref": "ThemedColor"}}
    return Registry(
        [
            Contract(COLOR_FOLDER / "ColorRole.json", role | ({"custom": True} if custom else {})),
            Contract(COLOR_FOLDER / "definitions/ThemedColor.json", THEMED),
        ],
        {"foundation/color/ColorRole": ["primary", "outline"]},
    )


def role_errors(value: object, *, custom: bool = True) -> list[str]:
    registry = color_roles(custom=custom)
    return list(registry.value_errors(value, registry.by_id["foundation/color/ColorRole"], "color"))


def test_role_value() -> None:
    assert role_errors("outline") == []
    assert role_errors({"custom": {"light": "#000000", "dark": "#FFFFFF"}}) == []


@pytest.mark.parametrize(
    ("value", "custom", "message"),
    [
        ("outlne", True, "color: роли «outlne» нет в themes/default/ColorRole.values.json"),
        ({"custom": {"light": "#000000", "dark": "#FFFFFF"}}, False, "color: у ColorRole нет custom"),
        ({"custom": {"light": "#000000"}}, True, "color.custom: нет обязательного поля «dark»"),
        (1, True, "color: ожидается имя роли ColorRole или объект с одним ключом custom"),
        ({"primary": {}}, True, "color: ожидается имя роли ColorRole или объект с одним ключом custom"),
    ],
)
def test_role_value_errors(value: object, custom: bool, message: str) -> None:  # noqa: FBT001 параметр parametrize
    assert role_errors(value, custom=custom) == [message]


def test_role_variants() -> None:
    registry = color_roles()
    variants = registry.variants(registry.by_id["foundation/color/ColorRole"])

    assert [(variant.name, variant.has_data) for variant in variants] == [
        ("primary", False),
        ("outline", False),
        ("custom", True),
    ]
    assert variants[-1].target is registry.by_id["foundation/color/definitions/ThemedColor"]


def test_theme_roles_from_default_theme() -> None:
    def colors(*names: str) -> dict:
        light = {"name": "light", "values": dict.fromkeys(names, "#000000")}
        return {"$ref": "foundation/color/ColorRole", "valueType": "color", "modes": [light]}

    files = {
        Path("themes/default/ColorRole.values.json"): colors("primary", "outline"),
        Path("themes/dark/ColorRole.values.json"): colors("other"),
    }

    assert theme_roles(files) == {"foundation/color/ColorRole": ["primary", "outline"]}


def test_role_typo_in_real_contracts() -> None:
    registry = load_registry()
    colors = registry.by_id["foundation/color/ColorRole"]

    assert list(registry.value_errors("primary", colors, "sample")) == []
    assert list(registry.value_errors("outlne", colors, "sample")) == [
        "sample: роли «outlne» нет в themes/default/ColorRole.values.json"
    ]


@pytest.mark.parametrize("ident", sorted(STATE_TREES))
def test_state_tree_exists(ident: str) -> None:
    assert ident in load_registry().by_id
