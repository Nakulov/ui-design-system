from collections.abc import Callable

import pytest

from generation.samples import generate, is_generated, required_samples
from registry.contracts import ROOT, Contract, Registry

FOLDER = ROOT / "contracts/foundation/size"
SIZE = {
    "name": "Size",
    "type": "object",
    "properties": [
        {"name": "label", "$ref": "foundation/size/definitions/Label", "required": True},
        {"name": "share", "$ref": "foundation/size/definitions/Percent", "required": False},
    ],
}
PERCENT = {"name": "Percent", "type": "integer", "min": 0, "max": 100}


def sample(mode: str, label: dict) -> object:
    size = Contract(FOLDER / "Size.json", SIZE)
    helpers = [Contract(FOLDER / f"definitions/{data['name']}.json", data) for data in (label, PERCENT)]
    return generate(Registry([size, *helpers]), size, mode)


@pytest.mark.parametrize(
    ("label", "expected"),
    [
        ({"name": "Label", "type": "string", "sample": "Купить"}, "Купить"),
        ({"name": "Label", "type": "string"}, "label"),
    ],
)
def test_named_type_sample(label: dict, expected: str) -> None:
    assert sample("min", label) == {"label": expected}
    assert sample("max", label) == {"label": expected, "share": 1}


IMAGE = {
    "name": "Image",
    "type": "object",
    "extends": "core/component/Component",
    "overrides": [
        {"name": "appearance", "variants": ["control"]},
        {"name": "gap", "default": 2},
        {"name": "shape", "variants": ["square"]},
    ],
}


def test_overrides_in_component_sample(component_registry: Callable[[dict], Registry]) -> None:
    registry = component_registry(IMAGE)
    image = registry.by_id["components/image/Image"]

    assert generate(registry, image, "min") == {"Image": {"appearance": "control"}}
    assert generate(registry, image, "max") == {"Image": {"appearance": "control", "gap": 1, "shape": {"square": 1}}}


SHAPES = {
    "name": "Component",
    "type": "base",
    "properties": [
        {"name": "marks", "type": "array", "items": {"$ref": "core/component/definitions/Shape"}, "required": False}
    ],
}
SHAPE = {
    "name": "Shape",
    "type": "oneOf",
    "oneOf": [{"name": "round", "type": "integer"}, {"name": "square", "type": "integer"}],
}


@pytest.mark.parametrize(("variants", "expected"), [(["square"], {"marks": [{"square": 1}]}), ([], {})])
def test_array_variants_in_component_sample(variants: list[str], expected: dict) -> None:
    folder = ROOT / "contracts/core/component"
    image = {
        "name": "Image",
        "type": "object",
        "extends": "core/component/Component",
        "overrides": [{"name": "marks", "variants": variants}],
    }
    registry = Registry(
        [
            Contract(folder / "Component.json", SHAPES),
            Contract(folder / "definitions/Shape.json", SHAPE),
            Contract(ROOT / "contracts/components/image/Image.json", image),
        ]
    )

    assert generate(registry, registry.by_id["components/image/Image"], "max") == {"Image": expected}


CARD = {
    "name": "Size",
    "type": "object",
    "properties": [{"name": "color", "$ref": "foundation/color/ColorRole", "required": True}],
}
COLOR_ROLE = {"name": "ColorRole", "type": "role", "valueType": "color"}


@pytest.mark.parametrize(
    ("role", "expected"), [(COLOR_ROLE, "primary"), (COLOR_ROLE | {"sample": "outline"}, "outline")]
)
def test_role_sample(role: dict, expected: str) -> None:
    card = Contract(FOLDER / "Size.json", CARD)
    colors = Contract(ROOT / "contracts/foundation/color/ColorRole.json", role)
    registry = Registry([card, colors], {"foundation/color/ColorRole": ["primary", "outline"]})

    assert generate(registry, card, "min") == {"color": expected}
    assert generate(registry, card, "max") == {"color": expected}


def test_required_samples_named_by_main_contract() -> None:
    size = Contract(FOLDER / "Size.json", SIZE)

    assert required_samples(size) == {"min": "SizeSampleMin.json", "max": "SizeSampleMax.json"}


def test_no_required_samples_of_helper_and_enum() -> None:
    helper = Contract(FOLDER / "definitions/Percent.json", PERCENT)
    enum = Contract(FOLDER / "Size.json", {"name": "Size", "type": "enum", "values": []})

    assert required_samples(helper) == {}
    assert required_samples(enum) == {}


@pytest.mark.parametrize("name", ["SizeSampleMin", "SizeSampleMax"])
def test_generated_sample(name: str) -> None:
    assert is_generated(FOLDER / f"samples/{name}.json")


@pytest.mark.parametrize("name", ["SizeLargeSample", "min"])
def test_named_sample_not_generated(name: str) -> None:
    assert not is_generated(FOLDER / f"samples/{name}.json")
