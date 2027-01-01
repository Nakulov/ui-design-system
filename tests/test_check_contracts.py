from pathlib import Path

import pytest

from registry.contracts import ROOT, Contract, Registry
from validation.check_contracts import (
    check_contract_names,
    check_contracts,
    check_reference_cycles,
    check_refs,
    check_variant_descriptions,
)
from validation.repo import Repo

IMAGE = "contracts/components/image/Image.json"
SOURCE = "contracts/components/image/definitions/ImageSource.json"
SIZE = "contracts/foundation/size/Size.json"
COMPONENT = (
    "contracts/core/component/Component.json",
    {"type": "base", "properties": [{"name": "appearance", "$ref": "core/appearance/Appearance", "required": True}]},
)
APPEARANCE = (
    "contracts/core/appearance/Appearance.json",
    {"type": "enum", "values": [{"name": "plain"}, {"name": "selectable"}]},
)
PROPERTIES = "(docs/project/contracts/format.md, «Свойства»)"
COMPONENTS = "(docs/project/contracts/format.md, «Компоненты и базовая модель»)"
BOUNDS = "(docs/project/contracts/format.md, «Границы чисел»)"
SCALES = "(docs/project/contracts/format.md, «Перечисления»)"
COMPOSITION = "(docs/project/contracts/format.md, «Композиция типов»)"
SCALE = "contracts/foundation/size/definitions/SizeScale.json"
SIZE_CUSTOM = "contracts/foundation/size/definitions/SizeCustom.json"
STYLE = (
    "contracts/foundation/size/definitions/SizeStyle.json",
    {"type": "object", "properties": [{"name": "blur", "type": "float", "min": 0, "required": True}]},
)
PERCENT = ("contracts/foundation/size/definitions/Percent.json", {"type": "integer", "min": 0, "max": 100})
LABEL = ("contracts/foundation/size/definitions/Label.json", {"type": "string"})


def repo(*contracts: tuple[str, dict], roles: dict[str, list[str]] | None = None) -> Repo:
    data = {Path(path): {"name": Path(path).stem, **value} for path, value in contracts}
    registry = Registry([Contract(ROOT / path, value) for path, value in data.items()], roles)
    return Repo(files=frozenset(data), json=data, registry=registry)


def report(*contracts: tuple[str, dict], roles: dict[str, list[str]] | None = None) -> list[str]:
    return [problem.message for problem in check_contracts(repo(*contracts, roles=roles))]


def size(*properties: dict, **changes: object) -> tuple[str, dict]:
    return SIZE, {"type": "object", "properties": list(properties)} | changes


def prop(name: str, *, required: bool = True, **kind: object) -> dict:
    return {"name": name, "required": required, **kind}


def appearance(*variants: str) -> list[dict]:
    return [{"name": "appearance", "variants": list(variants)}]


def image(*properties: dict, **changes: object) -> tuple[str, dict]:
    data = {"type": "object", "extends": "core/component/Component", "overrides": appearance("plain")}
    return IMAGE, data | {"properties": list(properties)} | changes


def test_valid_contracts() -> None:
    source = (
        SOURCE,
        {"type": "oneOf", "oneOf": [{"name": "url", "type": "string", "sample": "a"}], "sample": {"url": "b"}},
    )
    selected = prop("selected", type="boolean", default=False)
    contracts = (
        COMPONENT,
        APPEARANCE,
        source,
        image(
            prop("source", **{"$ref": "components/image/definitions/ImageSource"}),
            selected,
            overrides=appearance("selectable"),
        ),
    )

    assert report(*contracts) == []
    assert list(check_refs(repo(*contracts))) == []


def test_name_and_unused_helper() -> None:
    assert report((SOURCE, {"name": "Source", "type": "enum", "values": []})) == [
        "name «Source» не совпадает с именем файла",
        "внутренний тип, на который никто не ссылается",
    ]


def test_nested_helper_referenced() -> None:
    step = ("contracts/foundation/size/definitions/steps/Step.json", {"type": "string"})

    assert report(size(prop("step", **{"$ref": "foundation/size/definitions/steps/Step"})), step) == []


@pytest.mark.parametrize(
    "other", ["contracts/components/text/definitions/Size.json", "contracts/foundation/size/definitions/Size.json"]
)
def test_contract_name_repeated(other: str) -> None:
    where = "(docs/project/contracts/files.md, «Структура каталогов»)"

    assert [str(problem) for problem in check_contract_names(repo(size(), (other, {"type": "object"})))] == [
        f"{SIZE}: имя «Size» уже есть: {other} {where}",
        f"{other}: имя «Size» уже есть: {SIZE} {where}",
    ]


def test_contract_name_same_as_in_theme() -> None:
    assert list(check_contract_names(repo(size(), ("themes/default/Size.json", {"type": "object"})))) == []


REF_FORMAT = (
    "идентификатор — путь файла от contracts/ или от корня репозитория без .json "
    "(docs/project/contracts/format.md, «Ссылки на другие контракты»)"
)


def test_ref_format_and_target() -> None:
    nested = {"oneOf": [{"$ref": "size"}, {"$ref": "foundation/size/Lost"}]}

    assert [str(problem) for problem in check_refs(repo((SIZE, nested)))] == [
        f"{SIZE}: $ref «size»: {REF_FORMAT}",
        f"{SIZE}: $ref «foundation/size/Lost»: контракт не найден",
    ]


@pytest.mark.parametrize(
    "ref",
    [
        "Size",
        "components/Text",
        "/components/text/Text",
        "components/text/Text.json",
        "../text/Text",
        "components/text/Definitions/TextColor",
    ],
)
def test_ref_format_rejected(ref: str) -> None:
    assert [str(problem) for problem in check_refs(repo((SIZE, {"oneOf": [{"$ref": ref}]})))] == [
        f"{SIZE}: $ref «{ref}»: {REF_FORMAT}"
    ]


def test_ref_file_path_format() -> None:
    refs = {"oneOf": [{"$ref": "foundation/size/definitions/Label"}]}

    assert [str(problem) for problem in check_refs(repo((SIZE, refs), LABEL))] == []


def test_ref_from_repo_root() -> None:
    palette = ("themes/default/ColorPalette.json", {"type": "enum", "values": [{"name": "blue"}]})
    refs = {"oneOf": [{"$ref": "themes/default/ColorPalette"}]}

    assert [str(problem) for problem in check_refs(repo((SIZE, refs), palette))] == []


def test_ref_exact_path() -> None:
    step = ("contracts/foundation/size/definitions/steps/Step.json", {"type": "string"})
    refs = {
        "oneOf": [
            {"$ref": "foundation/size/definitions/steps/Step"},
            {"$ref": "foundation/size/definitions/Label"},
            {"$ref": "foundation/size/Label"},
        ]
    }

    assert [str(problem) for problem in check_refs(repo((SIZE, refs), step, LABEL))] == [
        f"{SIZE}: $ref «foundation/size/Label»: контракт не найден",
    ]


def test_refs_of_models_not_checked() -> None:
    model = {Path("screens/home.json"): {"$ref": "Lost"}, Path("schemas/a.schema.json"): {"$ref": "#/$defs/a"}}

    assert list(check_refs(Repo(json=model))) == []


def test_cycle_without_base() -> None:
    contracts = repo(size(prop("child", type="array", items={"$ref": "foundation/size/Size"})))

    assert [str(problem) for problem in check_reference_cycles(contracts)] == [
        (
            f"{SIZE}: цикл ссылок без базовой модели: foundation/size/Size → foundation/size/Size "
            "(docs/project/contracts/format.md, «Ссылки на другие контракты»)"
        )
    ]


def test_cycle_through_base() -> None:
    base = (COMPONENT[0], {"type": "base", "properties": [prop("child", **{"$ref": "foundation/size/Size"})]})

    assert list(check_reference_cycles(repo(base, size(prop("owner", **{"$ref": "core/component/Component"}))))) == []


def test_unique_variants_only_for_one_of() -> None:
    assert report(size(prop("tags", type="array", items={"type": "string"}, uniqueVariants=True))) == [
        "«tags»: uniqueVariants только у массива элементов oneOf (docs/project/contracts/format.md, «Массивы»)"
    ]


@pytest.mark.parametrize(
    ("other", "message"),
    [
        (prop("c", type="string"), f"«a»: defaultsTo — соседнее свойство этого объекта {PROPERTIES}"),
        (
            prop("b", required=False, type="string"),
            f"«a»: defaultsTo ссылается только на обязательное свойство {PROPERTIES}",
        ),
        (
            prop("b", type="integer"),
            "«a»: тип не совпадает с типом «b» (defaultsTo, docs/project/contracts/format.md, «Свойства»)",
        ),
    ],
)
def test_defaults_to(other: dict, message: str) -> None:
    assert report(size(prop("a", type="string", defaultsTo="b"), other)) == [message]


def test_defaults_to_chain() -> None:
    first, second = prop("a", type="string", defaultsTo="b"), prop("b", type="string", defaultsTo="c")

    assert report(size(first, second, prop("c", type="string"))) == [
        f"«a»: defaultsTo ссылается на «b» с defaultsTo — цепочек нет {PROPERTIES}"
    ]


def test_default_not_allowed() -> None:
    assert report(
        COMPONENT,
        size(prop("a", type="payload", default={}), prop("b", default={}, **{"$ref": "core/component/Component"})),
    ) == [f"«{name}»: default не указывается у array, ссылки на base и payload {PROPERTIES}" for name in ("a", "b")]


def test_default_of_wrong_type() -> None:
    assert report(size(prop("a", type="integer", default="s"))) == ["«a».default: 's' — не integer"]


def test_property_repeated() -> None:
    assert report(size(prop("a", type="string"), prop("a", type="string"))) == [
        "свойство «a» встречается больше одного раза (с учётом свойств базовой модели)"
    ]


def test_inline_only_for_enum() -> None:
    source = (SOURCE, {"type": "object", "properties": []})
    one_of = (SIZE, {"type": "oneOf", "oneOf": [{"$ref": "components/image/definitions/ImageSource", "inline": True}]})

    assert report(source, one_of) == [
        (
            "«components/image/definitions/ImageSource»: inline ссылается только на enum "
            "(docs/project/contracts/format.md, «Композиция типов»)"
        )
    ]


def test_variant_repeated() -> None:
    assert report((SIZE, {"type": "enum", "values": [{"name": "m"}, {"name": "m"}]})) == [
        "вариант «m» после разворачивания встречается больше одного раза"
    ]


def test_hints_of_wrong_type() -> None:
    one_of = (SIZE, {"type": "oneOf", "oneOf": [{"name": "fixed", "type": "integer", "sample": "s"}]})

    assert report(size(prop("a", type="string", sample=1), sample={})) == [
        "sample: нет обязательного поля «a»",
        "«a».sample: 1 — не string",
    ]
    assert report(one_of) == ["«fixed».sample: 's' — не integer"]


def test_component_without_extends() -> None:
    assert report((IMAGE, {"type": "object", "properties": []})) == [
        f"публичный контракт components/ указывает extends {COMPONENTS}"
    ]


def test_extends_outside_components() -> None:
    assert report(COMPONENT, APPEARANCE, size(extends="core/component/Component", overrides=appearance("plain"))) == [
        f"extends допустим только у публичных контрактов components/ {COMPONENTS}"
    ]


def test_extends_not_base() -> None:
    assert report(image(extends="core/appearance/Appearance"), APPEARANCE) == [
        f"extends ссылается только на контракт типа base {COMPONENTS}"
    ]


@pytest.mark.parametrize(
    ("overrides", "messages"),
    [
        (appearance("glass"), ["overrides «appearance»: «glass» — не вариант Appearance"]),
        (
            [*appearance("plain"), {"name": "size", "default": 1}],
            [f"overrides: «size» — не поле базовой модели Component {COMPONENTS}"],
        ),
        (appearance("plain") * 2, [f"overrides: поле «appearance» уточняется больше одного раза {COMPONENTS}"]),
        (
            [*appearance("plain"), {"name": "id", "variants": ["a"]}],
            [f"overrides «id»: variants только у поля типа enum или oneOf {COMPONENTS}"],
        ),
        (
            [*appearance("plain"), {"name": "id", "default": "a"}],
            [f"overrides «id»: default только у обязательного поля {PROPERTIES}"],
        ),
        (
            [{"name": "appearance", "variants": ["plain"], "default": "selectable"}],
            ["«appearance».default: «selectable» вне variants (plain)"],
        ),
        ([{"name": "appearance", "variants": ["plain"], "default": "plain"}], []),
        ([*appearance("plain"), {"name": "gap", "default": "x"}], ["«gap».default: 'x' — не integer"]),
        ([*appearance("plain"), {"name": "gap", "default": 0}], ["«gap».default: 0 — меньше 1"]),
        ([*appearance("plain"), {"name": "marks", "variants": ["plain"]}], []),
        ([*appearance("plain"), {"name": "marks", "variants": []}], []),
        (
            [*appearance("plain"), {"name": "marks", "variants": ["glass"]}],
            ["overrides «marks»: «glass» — не вариант Appearance"],
        ),
        (
            [{"name": "appearance", "variants": []}],
            [
                f"overrides «appearance»: пустой variants только у массива {COMPONENTS}",
                "при варианте selectable нужно обязательное свойство selected типа boolean",
            ],
        ),
    ],
)
def test_overrides(overrides: list[dict], messages: list[str]) -> None:
    path, base = COMPONENT
    extra = [
        prop("id", required=False, type="string"),
        prop("gap", required=True, type="integer", min=1),
        prop("marks", required=False, type="array", items={"$ref": "core/appearance/Appearance"}),
    ]
    with_id = (path, base | {"properties": [*base["properties"], *extra]})

    assert report(with_id, APPEARANCE, image(overrides=overrides)) == messages


EVENT = (
    "contracts/core/event/Event.json",
    {
        "type": "oneOf",
        "open": True,
        "oneOf": [
            {"$ref": "core/event/definitions/EventData", "name": "click"},
            {"$ref": "core/event/definitions/EventData", "name": "swipe"},
        ],
    },
)
EVENT_DATA = (
    "contracts/core/event/definitions/EventData.json",
    {"type": "object", "properties": [prop("payload", type="payload")]},
)
LEVEL = ("contracts/core/event/definitions/Level.json", {"type": "enum", "values": [{"name": "low"}]})


def with_events() -> tuple[str, dict]:
    path, base = COMPONENT
    events = prop("events", required=False, type="array", items={"$ref": "core/event/Event"}, uniqueVariants=True)
    return path, base | {"properties": [*base["properties"], events]}


@pytest.mark.parametrize(
    ("overrides", "messages"),
    [
        (
            appearance("plain"),
            [f"overrides: поле «events» не уточнено — перечисли варианты Event или [] {COMPONENTS}"],
        ),
        ([*appearance("plain"), {"name": "events", "variants": []}], []),
        ([*appearance("plain"), {"name": "events", "variants": ["click"]}], []),
        (
            [*appearance("plain"), {"name": "events", "variants": ["click"], "results": {"click": {"type": "string"}}}],
            [],
        ),
        (
            [*appearance("plain"), {"name": "events", "variants": ["click"], "results": {"swipe": {"type": "string"}}}],
            [f"overrides «events»: results «swipe» — не из variants {COMPONENTS}"],
        ),
        (
            [
                {"name": "appearance", "variants": ["plain"], "results": {"plain": {"type": "string"}}},
                {"name": "events", "variants": []},
            ],
            [f"overrides «appearance»: results только у поля открытого oneOf {COMPONENTS}"],
        ),
    ],
)
def test_open_field_overrides(overrides: list[dict], messages: list[str]) -> None:
    assert report(with_events(), APPEARANCE, EVENT, EVENT_DATA, image(overrides=overrides)) == messages


@pytest.mark.parametrize(
    ("elements", "helpers"),
    [
        (
            [
                {"$ref": "core/event/definitions/EventData", "name": "click"},
                {"$ref": "core/event/definitions/Level", "name": "swipe"},
            ],
            (EVENT_DATA, LEVEL),
        ),
        (
            [
                {"$ref": "core/event/definitions/Level", "name": "click"},
                {"$ref": "core/event/definitions/Level", "name": "swipe"},
            ],
            (LEVEL,),
        ),
        (
            [
                {"$ref": "core/event/definitions/EventData", "name": "click"},
                {"name": "swipe", "type": "string", "sample": "a"},
            ],
            (EVENT_DATA,),
        ),
        (
            [
                {"$ref": "core/event/definitions/EventData", "name": "click"},
                {"$ref": "core/event/definitions/Level", "inline": True},
            ],
            (EVENT_DATA, LEVEL),
        ),
    ],
)
def test_open_one_of_shape(elements: list[dict], helpers: tuple[tuple[str, dict], ...]) -> None:
    path, data = EVENT

    assert report((path, data | {"oneOf": elements}), *helpers) == [
        f"открытый oneOf: элементы ссылаются на один объект, без type и inline {COMPOSITION}"
    ]


CUSTOM_OBJECT = (SIZE_CUSTOM, {"type": "object", "properties": []})
SCALE_ENUM = (SCALE, {"type": "enum", "values": [{"name": "s"}]})


def descriptions(*elements: dict, others: tuple[tuple[str, dict], ...] = ()) -> list[str]:
    main = (SIZE, {"type": "oneOf", "oneOf": list(elements)})
    return [str(problem) for problem in check_variant_descriptions(repo(main, *others))]


@pytest.mark.parametrize(
    ("elements", "others"),
    [
        ([{"name": "fixed", "type": "integer", "description": "Число"}], ()),
        ([{"$ref": "foundation/size/definitions/Percent", "name": "share", "description": "Доля"}], (PERCENT,)),
        (
            [
                {"$ref": "foundation/size/definitions/SizeCustom", "name": "low", "description": "Снизу"},
                {"$ref": "foundation/size/definitions/SizeCustom", "name": "high", "description": "Сверху"},
            ],
            (CUSTOM_OBJECT,),
        ),
        ([{"$ref": "components/image/Image", "name": "image", "description": "Картинка"}], (image(),)),
        (
            [
                {"$ref": "foundation/size/definitions/SizeCustom", "name": "custom"},
                {"$ref": "foundation/size/definitions/SizeScale", "inline": True},
            ],
            (CUSTOM_OBJECT, SCALE_ENUM),
        ),
        ([{"$ref": "foundation/size/definitions/Missing", "name": "lost", "description": "Нет контракта"}], ()),
    ],
)
def test_variant_description_valid(elements: list[dict], others: tuple[tuple[str, dict], ...]) -> None:
    assert descriptions(*elements, others=others) == []


@pytest.mark.parametrize(
    ("element", "other", "message"),
    [
        (
            {"$ref": "foundation/size/definitions/SizeCustom", "name": "custom", "description": "Вне шкалы"},
            CUSTOM_OBJECT,
            "«custom»: description не указывается — вариант описывает SizeCustom",
        ),
        (
            {"$ref": "foundation/size/definitions/SizeScale", "inline": True, "description": "Шкала"},
            SCALE_ENUM,
            "«foundation/size/definitions/SizeScale»: description не указывается — вариант описывает SizeScale",
        ),
    ],
)
def test_variant_description_extra(element: dict, other: tuple[str, dict], message: str) -> None:
    assert descriptions(element, others=(other,)) == [f"{SIZE}: {message} {COMPOSITION}"]


@pytest.mark.parametrize(
    ("elements", "others", "names"),
    [
        ([{"name": "fixed", "type": "integer"}], (), ["fixed"]),
        ([{"$ref": "foundation/size/definitions/Percent"}], (PERCENT,), ["foundation/size/definitions/Percent"]),
        (
            [
                {"$ref": "foundation/size/definitions/SizeCustom", "name": "low"},
                {"$ref": "foundation/size/definitions/SizeCustom", "name": "high"},
            ],
            (CUSTOM_OBJECT,),
            ["low", "high"],
        ),
        ([{"$ref": "components/image/Image", "name": "image"}], (image(),), ["image"]),
    ],
)
def test_variant_description_missing(
    elements: list[dict], others: tuple[tuple[str, dict], ...], names: list[str]
) -> None:
    assert descriptions(*elements, others=others) == [
        f"{SIZE}: «{name}»: нет description — вариант ничем не описан {COMPOSITION}" for name in names
    ]


def test_selectable_needs_selected() -> None:
    message = "при варианте selectable нужно обязательное свойство selected типа boolean"
    path, data = image()
    without_overrides = (path, {key: value for key, value in data.items() if key != "overrides"})

    assert report(COMPONENT, APPEARANCE, image(overrides=appearance("selectable"))) == [message]
    assert report(COMPONENT, APPEARANCE, without_overrides) == [message]


def test_default_and_sample_out_of_bounds() -> None:
    one_of = (SIZE, {"type": "oneOf", "oneOf": [{"name": "fixed", "type": "integer", "min": 1, "sample": 0}]})

    assert report(size(prop("a", type="integer", min=1, default=0, sample=-1))) == [
        "«a».default: 0 — меньше 1",
        "«a».sample: -1 — меньше 1",
    ]
    assert report(one_of) == ["«fixed».sample: 0 — меньше 1"]


@pytest.mark.parametrize(
    ("kind", "message"),
    [
        ({"type": "integer", "min": 5, "max": 1}, "min 5 больше max 1"),
        ({"type": "float", "exclusiveMin": 1, "max": 1}, "exclusiveMin 1 не меньше max 1"),
        ({"type": "integer", "min": 0.5}, "граница 0.5 — не integer"),
    ],
)
def test_bounds(kind: dict, message: str) -> None:
    one_of = (SIZE, {"type": "oneOf", "oneOf": [{"name": "a", **kind}]})

    assert report(size(prop("a", **kind))) == [f"«a»: {message} {BOUNDS}"]
    assert report(one_of) == [f"«a»: {message} {BOUNDS}"]


@pytest.mark.parametrize(
    "kind",
    [
        {"type": "integer", "min": 3, "max": 3},
        {"type": "float", "exclusiveMin": 0.5, "max": 1},
    ],
)
def test_bounds_valid(kind: dict) -> None:
    one_of = (SIZE, {"type": "oneOf", "oneOf": [{"name": "a", **kind}]})

    assert report(size(prop("a", **kind))) == []
    assert report(one_of) == []


@pytest.mark.parametrize(
    ("kind", "message"),
    [
        ({"type": "integer", "min": 5, "max": 1}, "min 5 больше max 1"),
        ({"type": "float", "exclusiveMin": 1, "max": 1}, "exclusiveMin 1 не меньше max 1"),
        ({"type": "integer", "min": 0.5}, "граница 0.5 — не integer"),
        ({"type": "integer", "exclusiveMin": 0.5}, "граница 0.5 — не integer"),
        ({"type": "integer", "max": 1.5}, "граница 1.5 — не integer"),
        ({"type": "float", "min": 5, "max": 1}, "min 5 больше max 1"),
    ],
)
def test_bounds_of_named_type(kind: dict, message: str) -> None:
    assert report((SIZE, kind)) == [f"«Size»: {message} {BOUNDS}"]


@pytest.mark.parametrize(
    "kind",
    [
        {"type": "float", "min": 0.5, "max": 1.5},
        {"type": "float", "exclusiveMin": 0.5},
        {"type": "integer", "exclusiveMin": 0, "max": 3},
    ],
)
def test_bounds_of_named_type_valid(kind: dict) -> None:
    assert report((SIZE, kind)) == []


def test_named_type_valid() -> None:
    assert (
        report(
            size(
                prop("a", **{"$ref": "foundation/size/definitions/Percent"}),
                prop("b", **{"$ref": "foundation/size/definitions/Label"}),
            ),
            PERCENT,
            LABEL,
        )
        == []
    )


def test_default_and_sample_out_of_named_bounds() -> None:
    share = prop("a", default=101, sample=-1, **{"$ref": "foundation/size/definitions/Percent"})

    assert report(size(share), PERCENT) == [
        "«a».default: 101 — больше 100 (Percent)",
        "«a».sample: -1 — меньше 0 (Percent)",
    ]
    assert report(
        size(prop("a", **{"$ref": "foundation/size/definitions/Percent"})), (PERCENT[0], PERCENT[1] | {"sample": 200})
    ) == ["sample: 200 — больше 100 (Percent)"]


def test_named_type_not_same_as_primitive() -> None:
    other = prop("b", defaultsTo="a", **{"$ref": "foundation/size/definitions/Label"})

    assert report(size(prop("a", type="string"), other), LABEL) == [
        "«b»: тип не совпадает с типом «a» (defaultsTo, docs/project/contracts/format.md, «Свойства»)"
    ]


def test_not_less_than_named_number() -> None:
    low, high = (
        prop("low", **{"$ref": "foundation/size/definitions/Percent"}),
        prop("a", notLessThan="low", **{"$ref": "foundation/size/definitions/Percent"}),
    )

    assert report(size(low, high), PERCENT) == []


def test_not_less_than_named_string() -> None:
    label = prop("label", **{"$ref": "foundation/size/definitions/Label"})
    target = f"«a»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}"
    kind = f"«b»: notLessThan только у числа или oneOf с числовым вариантом {BOUNDS}"

    assert report(
        size(label, prop("a", notLessThan="label", **{"$ref": "foundation/size/definitions/Percent"})), PERCENT, LABEL
    ) == [target]
    assert report(
        size(
            prop("low", type="integer"), prop("b", notLessThan="low", **{"$ref": "foundation/size/definitions/Label"})
        ),
        LABEL,
    ) == [kind]


@pytest.mark.parametrize("low", [prop("b", type="integer"), prop("low", type="string")])
def test_not_less_than_target(low: dict) -> None:
    assert report(size(low, prop("a", type="integer", notLessThan="low"))) == [
        f"«a»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}"
    ]


def test_not_less_than_itself() -> None:
    assert report(size(prop("a", type="integer", notLessThan="a"))) == [
        f"«a»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}"
    ]


def test_not_less_than_without_number() -> None:
    message = f"notLessThan только у числа или oneOf с числовым вариантом {BOUNDS}"
    numbers = [{"name": name, "type": "integer"} for name in ("count", "share")]
    names = [{"name": name, "type": "string"} for name in ("path", "url")]
    contract = image(
        prop("low", type="integer"),
        prop("a", type="string", notLessThan="low"),
        prop("b", notLessThan="low", **{"$ref": "components/image/definitions/ImageSource"}),
    )

    assert report(COMPONENT, APPEARANCE, (SOURCE, {"type": "oneOf", "oneOf": numbers}), contract) == [f"«a»: {message}"]
    assert report(COMPONENT, APPEARANCE, (SOURCE, {"type": "oneOf", "oneOf": names}), contract) == [
        f"«a»: {message}",
        f"«b»: {message}",
    ]


SIZE_REF = {"$ref": "foundation/size/Size"}


def between_scales(scale_type: object, value: object, custom: dict | None = None) -> list[str]:
    elements = [{"$ref": "foundation/size/definitions/SizeScale", "inline": True}]
    others = []
    if custom is not None:
        elements.append({"$ref": "foundation/size/definitions/SizeCustom", "name": "custom"})
        others.append((SIZE_CUSTOM, custom))
    main = (SIZE, {"type": "oneOf", "oneOf": elements})
    scale = (SCALE, {"type": "enum", "valueType": scale_type, "values": [{"name": "s", "value": value}]})
    contract = image(prop("low", **SIZE_REF), prop("high", notLessThan="low", **SIZE_REF))
    return report(COMPONENT, APPEARANCE, main, scale, contract, *others)


NUMBER_CUSTOM = {"type": "object", "properties": [prop("value", type="integer")]}


CARRIER = "вариант шкалы с величинами — объект с одним свойством value типа valueType"
INLINE = "inline у шкалы с величинами — перечисление с тем же valueType"
OTHER = "contracts/foundation/size/definitions/SizeOther.json"
VALUE_STRING = {"type": "object", "properties": [prop("value", type="string")]}


def shared_value(kind: object, value: object, *elements: dict, others: tuple[tuple[str, dict], ...] = ()) -> list[str]:
    main = (
        SIZE,
        {"type": "oneOf", "oneOf": [{"$ref": "foundation/size/definitions/SizeScale", "inline": True}, *elements]},
    )
    scale = (SCALE, {"type": "enum", "valueType": kind, "values": [{"name": "s", "value": value}]})
    return report(main, scale, *others)


CUSTOM = {"$ref": "foundation/size/definitions/SizeCustom", "name": "custom"}


def test_shared_value() -> None:
    assert shared_value("integer", 8, CUSTOM, others=((SIZE_CUSTOM, NUMBER_CUSTOM),)) == []


def test_shared_value_of_object() -> None:
    custom = {"type": "object", "properties": [prop("value", **{"$ref": "foundation/size/definitions/SizeStyle"})]}
    kind = {"$ref": "foundation/size/definitions/SizeStyle"}
    assert shared_value(kind, {"blur": 1}, CUSTOM, others=((SIZE_CUSTOM, custom), STYLE)) == []


@pytest.mark.parametrize(
    "custom",
    [
        VALUE_STRING,
        {"type": "object", "properties": [prop("amount", type="integer")]},
        {"type": "object", "properties": [prop("value", type="integer"), prop("extra", type="integer")]},
        {"type": "enum", "values": [{"name": "a"}]},
        {"type": "object", "properties": [prop("value", required=False, type="integer")]},
    ],
)
def test_shared_value_without_carrier(custom: dict) -> None:
    assert shared_value("integer", 8, CUSTOM, others=((SIZE_CUSTOM, custom),)) == [f"«custom»: {CARRIER} {COMPOSITION}"]


def test_shared_value_unresolved_element() -> None:
    assert shared_value("integer", 8, {"$ref": "foundation/size/definitions/SizeMissing", "name": "custom"}) == []


def test_shared_value_primitive_element() -> None:
    assert shared_value("integer", 8, {"name": "fixed", "type": "integer"}) == [f"«fixed»: {CARRIER} {COMPOSITION}"]


@pytest.mark.parametrize(
    ("other", "expected"),
    [
        ({"type": "enum", "valueType": "integer", "values": [{"name": "t", "value": 4}]}, []),
        (
            {"type": "enum", "valueType": "float", "values": [{"name": "t", "value": 1.5}]},
            [f"«foundation/size/definitions/SizeOther»: {INLINE} {COMPOSITION}"],
        ),
        (
            {"type": "enum", "values": [{"name": "t"}]},
            [f"«foundation/size/definitions/SizeOther»: {INLINE} {COMPOSITION}"],
        ),
    ],
)
def test_shared_value_other_inline(other: dict, expected: list[str]) -> None:
    assert (
        shared_value(
            "integer", 8, {"$ref": "foundation/size/definitions/SizeOther", "inline": True}, others=((OTHER, other),)
        )
        == expected
    )


@pytest.mark.parametrize(
    ("scale_type", "value", "custom"),
    [
        ("integer", 8, NUMBER_CUSTOM),
        ("float", 1.5, {"type": "object", "properties": [prop("value", type="float")]}),
    ],
)
def test_not_less_than_between_scales(scale_type: object, value: object, custom: dict) -> None:
    assert between_scales(scale_type, value, custom) == []


@pytest.mark.parametrize(
    ("scale_type", "value", "custom"),
    [("string", "s", NUMBER_CUSTOM), ("integer", 8, VALUE_STRING)],
)
def test_not_less_than_between_scales_with_other_value(scale_type: object, value: object, custom: dict) -> None:
    assert between_scales(scale_type, value, custom) == [f"«custom»: {CARRIER} {COMPOSITION}"]


@pytest.mark.parametrize("custom", [None, VALUE_STRING])
def test_not_less_than_between_scales_without_number(custom: dict | None) -> None:
    assert between_scales("string", "s", custom) == [
        f"«high»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}",
        f"«high»: notLessThan только у числа или oneOf с числовым вариантом {BOUNDS}",
    ]


def test_not_less_than_between_scales_without_value() -> None:
    custom = {"type": "object", "properties": [prop("amount", type="integer")]}
    assert between_scales("string", "s", custom) == [
        f"«custom»: {CARRIER} {COMPOSITION}",
        f"«high»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}",
        f"«high»: notLessThan только у числа или oneOf с числовым вариантом {BOUNDS}",
    ]


def scale(
    kind: object, values: list[object], *others: tuple[str, dict], roles: dict[str, list[str]] | None = None
) -> list[str]:
    items = [{"name": f"v{number}", "value": value} for number, value in enumerate(values)]
    main = (SIZE, {"type": "oneOf", "oneOf": [{"$ref": "foundation/size/definitions/SizeScale", "inline": True}]})
    return report(main, (SCALE, {"type": "enum", "valueType": kind, "values": items}), *others, roles=roles)


def test_scale_values_of_value_type() -> None:
    assert scale("integer", [12, "x", 1.5]) == ["«v1».value: 'x' — не integer", "«v2».value: 1.5 — не integer"]
    assert scale({"$ref": "foundation/size/definitions/SizeStyle"}, [{"blur": 2}, {"blur": -1}, {}], STYLE) == [
        "«v1».value.blur: -1 — меньше 0",
        "«v2».value: нет обязательного поля «blur»",
    ]


def test_scale_value_type_not_object() -> None:
    assert scale({"$ref": "foundation/size/definitions/Percent"}, [1], PERCENT) == [
        f"valueType ссылается на Percent типа integer, а не object {SCALES}"
    ]


def test_scale_color_only_custom() -> None:
    folder = "contracts/foundation/color"
    role = (
        f"{folder}/ColorRole.json",
        {"type": "role", "valueType": {"$ref": "foundation/color/definitions/ThemedColor"}, "custom": True},
    )
    pair = (
        f"{folder}/definitions/ThemedColor.json",
        {"type": "object", "properties": [prop("light", type="color"), prop("dark", type="color")]},
    )
    shadow = (
        "contracts/foundation/size/definitions/SizeStyle.json",
        {"type": "object", "properties": [prop("color", **{"$ref": "foundation/color/ColorRole"})]},
    )
    custom = {"color": {"custom": {"light": "#000000", "dark": "#FFFFFF"}}}

    names = {"foundation/color/ColorRole": ["shadow"]}

    assert scale(
        {"$ref": "foundation/size/definitions/SizeStyle"},
        [custom, {"color": "shadow"}],
        shadow,
        role,
        pair,
        roles=names,
    ) == [f"«v1».value.color: роль цвета в величине закрытой шкалы не допускается — только custom {SCALES}"]


ROLES = "(docs/project/contracts/format.md, «Открытые шкалы»)"
COLOR_ROLE = ("contracts/foundation/color/ColorRole.json", {"type": "role", "valueType": "color"})
COLOR_REF = {"$ref": "foundation/color/ColorRole"}


def test_role_default_not_allowed() -> None:
    assert report(size(prop("color", default="primary", **COLOR_REF)), COLOR_ROLE) == [
        f"«color»: default не указывается у ссылки на открытую шкалу: имена ролей задаёт продукт {ROLES}"
    ]


def test_role_value_type_not_object() -> None:
    role = (COLOR_ROLE[0], {"type": "role", "valueType": {"$ref": "foundation/color/definitions/Percent"}})
    percent = ("contracts/foundation/color/definitions/Percent.json", PERCENT[1])

    assert report(role, percent) == [f"valueType ссылается на Percent типа integer, а не object {SCALES}"]


def test_role_not_inline() -> None:
    assert report((SIZE, {"type": "oneOf", "oneOf": [COLOR_REF | {"inline": True}]}), COLOR_ROLE) == [
        (
            "«foundation/color/ColorRole»: inline ссылается только на enum "
            "(docs/project/contracts/format.md, «Композиция типов»)"
        )
    ]


def test_role_sample_by_theme_names() -> None:
    role = (COLOR_ROLE[0], COLOR_ROLE[1] | {"sample": "outlne"})

    assert report(role, roles={"foundation/color/ColorRole": ["outline"]}) == [
        "sample: роли «outlne» нет в themes/default/ColorRole.values.json"
    ]
