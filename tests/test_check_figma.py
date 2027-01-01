from pathlib import Path

import pytest

from registry.contracts import ROOT, Contract, Registry, load_registry
from validation.check_figma import (
    UNREPRESENTABLE,
    check_figma_components,
    check_figma_foundation,
    check_unrepresentable,
)
from validation.repo import Repo

FOLDER = Path("contracts/components/image")
FIGMA = FOLDER / "figma.json"
SIZE = Path("contracts/foundation/size/Size.json")
SIZE_FIGMA = SIZE.with_name("figma.json")
SIZE_VALUES = Path("themes/default/Size.values.json")
FOUNDATION = "(docs/project/figma/figma-json.md, «Файл foundation-сущности»)"
COMPONENT = "(docs/project/figma/figma-json.md, «Файл Figma-компонента»)"
OVERRIDES = "(docs/project/figma/figma-json.md, «Переопределения свойств»)"
HIDDEN = {"figma": "willNotBeReleased"}
FRAME_FOLDER = Path("contracts/components/container")
FRAME_FIGMA = FRAME_FOLDER / "figma.json"
DEFINITIONS = "components/image/definitions"


def prop(name: str, *, required: bool = True, **kind: object) -> dict:
    return {"name": name, "required": required, **kind}


def ref(name: str, target: str, *, required: bool = True, **kind: object) -> dict:
    return prop(name, required=required, **{"$ref": target}, **kind)


def contract(path: str | Path, **data: object) -> Contract:
    return Contract(ROOT / path, {"name": Path(path).stem, **data})


def helper(name: str, **data: object) -> Contract:
    return contract(FOLDER / f"definitions/{name}.json", **data)


HELPERS = [
    helper("Scale", type="enum", values=[{"name": "fit"}, {"name": "crop"}]),
    helper(
        "Source",
        type="oneOf",
        oneOf=[{"name": "url", "type": "string"}, {"name": "icon", "$ref": f"{DEFINITIONS}/Scale"}],
    ),
    helper(
        "Fill",
        type="oneOf",
        oneOf=[{"name": "none", "$ref": f"{DEFINITIONS}/Scale", "inline": True}, {"$ref": f"{DEFINITIONS}/Frame"}],
    ),
    helper("Frame", type="object", properties=[prop("width", type="integer")]),
    helper("Code", type="string"),
    helper("Percent", type="integer", min=0, max=100),
    helper("Ratio", type="float", min=0, max=1),
    contract("contracts/core/event/Event.json", type="object", properties=[]),
    contract("contracts/components/text/Text.json", type="object", extends="Base", releaseVersions=HIDDEN),
]


def component(project: dict | None, *properties: dict, name: str = "Image", samples: dict | None = None) -> list[str]:
    main = contract(FOLDER / f"{name}.json", type="object", extends="Base", properties=list(properties))
    json = {FOLDER / f"samples/{key}.json": {name: model} for key, model in (samples or {"icon": {}}).items()}
    figma = {} if project is None else {FIGMA: {"$ref": f"components/image/{name}"} | project}
    repo = Repo(files=frozenset({*json, *figma}), json=json, figma=figma, registry=Registry([main, *HELPERS]))
    return [str(problem) for problem in check_figma_components(repo)]


def path(name: str) -> str:
    return (FOLDER / f"samples/{name}.json").as_posix()


def foundation(project: dict | None, kind: object = "integer") -> list[str]:
    figma = {} if project is None else {SIZE_FIGMA: {"$ref": "foundation/size/Size"} | project}
    registry = Registry([contract(SIZE, type="enum", values=[]), *HELPERS])
    repo = Repo(files=frozenset(figma), figma=figma, registry=registry, values={SIZE_VALUES: {"valueType": kind}})
    return [str(problem) for problem in check_figma_foundation(repo)]


def test_unrepresentable_property() -> None:
    events = [ref("click", "core/event/Event"), ref("focus", "core/event/Event", releaseVersions=HIDDEN)]
    registry = Registry([*HELPERS, contract(FOLDER / "Image.json", type="object", properties=events)])

    assert [str(problem) for problem in check_unrepresentable(Repo(registry=registry))] == [
        f"{FOLDER}/Image.json: свойство «click» не отображается в Figma: нужен figma: willNotBeReleased"
    ]


def test_valid_foundation() -> None:
    assert foundation({"scopes": ["GAP"]}) == []


def test_foundation_file_only_for_primitive_values() -> None:
    assert foundation({"scopes": ["GAP"]}, {"$ref": "foundation/size/definitions/SizeStyle"}) == [
        f"{SIZE_FIGMA}: файл нужен только сущности с примитивным valueType {FOUNDATION}"
    ]
    assert foundation(None) == [f"{SIZE}: нет figma.json: scopes переменных {FOUNDATION}"]


def test_foundation_fields() -> None:
    assert foundation({"$ref": "foundation/spacing/Spacing", "scopes": ["ALL_FILLS"]}) == [
        f"{SIZE_FIGMA}: $ref «foundation/spacing/Spacing», ожидается «foundation/size/Size»",
        f"{SIZE_FIGMA}: scope «ALL_FILLS» недопустим для величин integer {FOUNDATION}",
    ]
    assert foundation({"sample": "icon"}) == [f"{SIZE_FIGMA}: нет поля scopes {FOUNDATION}"]


def test_foundation_values_in_contract() -> None:
    scale = contract(SIZE, type="enum", valueType="integer", values=[{"name": "m", "value": 12}])
    figma = {SIZE_FIGMA: {"$ref": "foundation/size/Size", "scopes": ["GAP"]}}
    with_file = Repo(files=frozenset(figma), figma=figma, registry=Registry([scale, *HELPERS]))
    without_file = Repo(registry=Registry([scale, *HELPERS]))

    assert [str(problem) for problem in check_figma_foundation(with_file)] == []
    assert [str(problem) for problem in check_figma_foundation(without_file)] == [
        f"{SIZE}: нет figma.json: scopes переменных {FOUNDATION}"
    ]


def test_foundation_values_in_contract_object_type() -> None:
    scale = contract(
        SIZE,
        type="enum",
        valueType={"$ref": "foundation/size/definitions/Frame"},
        values=[{"name": "m", "value": {"width": 12}}],
    )
    figma = {SIZE_FIGMA: {"$ref": "foundation/size/Size", "scopes": ["GAP"]}}
    repo = Repo(files=frozenset(figma), figma=figma, registry=Registry([scale, *HELPERS]))

    assert [str(problem) for problem in check_figma_foundation(repo)] == [
        f"{SIZE_FIGMA}: файл нужен только сущности с примитивным valueType {FOUNDATION}"
    ]


def test_valid_component() -> None:
    properties = [
        ref("source", f"{DEFINITIONS}/Source"),
        ref("scale", f"{DEFINITIONS}/Scale", required=False),
        ref("frame", f"{DEFINITIONS}/Frame"),
        ref("label", "components/text/Text"),
        prop("enabled", type="boolean"),
        prop("width", type="integer", releaseVersions=HIDDEN),
    ]
    overrides = {
        "source": {"as": "text"},
        "frame": {"as": "layer", "properties": {"width": {"as": "override"}}},
        "enabled": {"as": "state"},
    }
    project = {"variants": {"scale": {"fit": path("fit"), "none": path("icon")}}, "properties": overrides}

    assert component(project, *properties, samples={"icon": {}, "fit": {"scale": "fit"}}) == []


def test_named_string_shown_as_text() -> None:
    project = {"sample": path("icon"), "properties": {"code": {"as": "override"}}}

    assert component({"sample": path("icon")}, ref("code", f"{DEFINITIONS}/Code")) == []
    assert component(project, ref("code", f"{DEFINITIONS}/Code")) == [
        (
            f"{FIGMA}: properties.code: as «override» недопустимо, допустимо: нет "
            "(docs/project/figma/mapping.md, «Отображение свойств»)"
        )
    ]


@pytest.mark.parametrize("name", [f"{DEFINITIONS}/Percent", f"{DEFINITIONS}/Ratio"])
def test_named_number_shown_as_number(name: str) -> None:
    allowed = {"sample": path("icon"), "properties": {"value": {"as": "override"}}}
    wrong = {"sample": path("icon"), "properties": {"value": {"as": "text"}}}

    assert component({"sample": path("icon")}, ref("value", name)) == [
        (
            f"{FIGMA}: properties: свойство «value» не отображается в Figma: "
            "нужно переопределение или figma: willNotBeReleased "
            "(docs/project/figma/mapping.md, «Правила отображения»)"
        )
    ]
    assert component(allowed, ref("value", name)) == []
    assert component(wrong, ref("value", name)) == [
        (
            f"{FIGMA}: properties.value: as «text» недопустимо, допустимо: override, variant "
            "(docs/project/figma/mapping.md, «Отображение свойств»)"
        )
    ]


def test_component_without_file() -> None:
    assert component(None) == [f"{FOLDER}/Image.json: нет figma.json: образец Figma-компонента {COMPONENT}"]


def test_file_left_out_by_load_is_not_missing() -> None:
    main = contract(FOLDER / "Image.json", type="object", extends="Base")

    assert list(check_figma_components(Repo(files=frozenset({FIGMA}), registry=Registry([main])))) == []


def test_frame_with_file() -> None:
    main = contract(FRAME_FOLDER / "Container.json", type="object", extends="Base")
    repo = Repo(files=frozenset({FRAME_FIGMA}), registry=Registry([main]))

    assert [str(problem) for problem in check_figma_components(repo)] == [
        (
            f"{FRAME_FIGMA}: компонент-фрейм без Figma-компонента: figma.json не нужен "
            "(docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»)"
        )
    ]


def test_frame_without_file() -> None:
    main = contract(FRAME_FOLDER / "Container.json", type="object", extends="Base")

    assert list(check_figma_components(Repo(registry=Registry([main])))) == []


def test_component_fields() -> None:
    assert component({"$ref": "components/text/Text", "iconSample": path("lost")}) == [
        f"{FIGMA}: $ref «components/text/Text», ожидается «components/image/Image»",
        f"{FIGMA}: задаётся ровно одно из полей sample и variants {COMPONENT}",
        f"{FIGMA}: iconSample — только у Text (docs/project/figma/render.md, «Текст с символами»)",
        f"{FIGMA}: iconSample: нет сэмпла {path('lost')}",
    ]


def test_sample_of_other_component() -> None:
    other = "contracts/components/text/samples/TextLabelSample.json"

    assert component({"sample": other}) == [
        (
            f"{FIGMA}: sample: «{other}» — не сэмпл Image: "
            f"ожидается путь {FOLDER.as_posix()}/samples/<имя>.json (docs/project/figma/figma-json.md, «Сэмплы»)"
        )
    ]


def test_reserved_property_name() -> None:
    assert component({"sample": path("icon")}, prop("state", type="string")) == [
        (
            f"{FOLDER}/Image.json: свойство «state»: имя зарезервировано для variant Figma "
            "(docs/project/figma/mapping.md, «Состояния оформления»)"
        )
    ]


def test_variants() -> None:
    scale = ref("scale", f"{DEFINITIONS}/Scale")

    assert component({"variants": {"lost": {"a": path("icon")}}}) == [f"{FIGMA}: variants: «lost» — не свойство Image"]
    assert component(
        {"variants": {"scale": {"none": path("icon"), "crop": path("lost"), "fit": path("icon")}}}, scale
    ) == [
        f"{FIGMA}: variants.scale: «none» — не значение свойства (fit, crop)",
        f"{FIGMA}: variants.scale.crop: нет сэмпла {path('lost')}",
        f"{FIGMA}: variants.scale.fit: у сэмпла {path('icon')} значение «none»",
    ]


def test_variant_of_other_component() -> None:
    other = Path("contracts/components/text/samples/TextLabelSample.json")
    main = contract(
        FOLDER / "Image.json", type="object", extends="Base", properties=[ref("scale", f"{DEFINITIONS}/Scale")]
    )
    json = {other: {"Text": {}}}
    figma = {FIGMA: {"$ref": "components/image/Image", "variants": {"scale": {"fit": other.as_posix()}}}}
    repo = Repo(files=frozenset({*json, *figma}), json=json, figma=figma, registry=Registry([main, *HELPERS]))

    assert [str(problem) for problem in check_figma_components(repo)] == [
        (
            f"{FIGMA}: variants.scale.fit: «{other.as_posix()}» — не сэмпл Image: "
            f"ожидается путь {FOLDER.as_posix()}/samples/<имя>.json (docs/project/figma/figma-json.md, «Сэмплы»)"
        )
    ]


def test_variant_with_data() -> None:
    project = {"variants": {"source": {"url": path("icon")}}}

    assert component(project, ref("source", f"{DEFINITIONS}/Source"), samples={"icon": {"source": {"url": "a"}}}) == []


def test_filled() -> None:
    value, project = ref("value", f"{DEFINITIONS}/Source"), {"properties": {"value": {"as": "text"}}}
    samples = {"empty": {"value": {"url": ""}}, "full": {"value": {"url": "a"}}}

    assert component({"variants": {"filled": {"false": path("full")}}}) == [
        f"{FIGMA}: variants.filled: только у компонента со свойством value — oneOf с вариантом string"
    ]
    valid = {"variants": {"filled": {"false": path("empty"), "true": path("full")}}}
    assert component(project | valid, value, samples=samples) == []
    wrong = {"variants": {"filled": {"false": path("full"), "some": path("full")}}}
    assert component(project | wrong, value, samples=samples) == [
        f"{FIGMA}: variants.filled.false: у сэмпла {path('full')} значение «true»",
        f"{FIGMA}: variants.filled: «some» — не значение свойства (false, true)",
    ]


def test_override_of_foreign_property_and_variant() -> None:
    project = {
        "variants": {"scale": {"none": path("icon")}},
        "properties": {"lost": {"as": "text"}, "scale": {"as": "mode"}},
    }

    assert component(project, ref("scale", f"{DEFINITIONS}/Scale", required=False)) == [
        f"{FIGMA}: properties: «lost» — не собственное свойство Image",
        f"{FIGMA}: properties: «scale» уже задан в variants {OVERRIDES}",
    ]


@pytest.mark.parametrize(
    ("kind", "allowed"),
    [
        ({"type": "string"}, "нет"),
        ({"type": "float"}, "override, variant"),
        ({"type": "payload"}, "нет"),
        ({"$ref": "components/text/Text"}, "layer"),
        ({"$ref": f"{DEFINITIONS}/Fill"}, "override"),
    ],
)
def test_override_kind_not_allowed(kind: dict, allowed: str) -> None:
    project = {"sample": path("icon"), "properties": {"a": {"as": "state"}}}

    assert component(project, prop("a", **kind)) == [
        (
            f"{FIGMA}: properties.a: as «state» недопустимо, допустимо: {allowed} "
            "(docs/project/figma/mapping.md, «Отображение свойств»)"
        )
    ]


def test_nested_overrides_only_for_layer_of_object() -> None:
    project = {"sample": path("icon"), "properties": {"label": {"as": "layer", "properties": {}}}}

    assert component(project, ref("label", "components/text/Text")) == [
        f"{FIGMA}: properties.label: вложенные properties — только у as: layer объекта, не компонента {OVERRIDES}"
    ]


def test_property_without_mapping() -> None:
    project = {"sample": path("icon"), "properties": {"frame": {"as": "layer", "properties": {}}}}

    assert component(project, ref("frame", f"{DEFINITIONS}/Frame")) == [
        (
            f"{FIGMA}: properties.frame.properties: свойство «width» не отображается в Figma: нужно переопределение "
            "или figma: willNotBeReleased (docs/project/figma/mapping.md, «Правила отображения»)"
        )
    ]


@pytest.mark.parametrize("ident", sorted(UNREPRESENTABLE))
def test_unrepresentable_exists(ident: str) -> None:
    assert ident in load_registry().by_id
