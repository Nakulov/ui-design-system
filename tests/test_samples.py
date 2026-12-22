from collections.abc import Callable

import pytest

from generation.samples import generate
from registry.contracts import ROOT, Contract, Registry

FOLDER = ROOT / "contracts/foundation/size"
SIZE = {
    "name": "Size",
    "type": "object",
    "properties": [
        {"name": "label", "$ref": "Label", "required": True},
        {"name": "share", "$ref": "Percent", "required": False},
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


BADGE = {
    "name": "Badge",
    "type": "object",
    "extends": "core/component/Component",
    "overrides": [
        {"name": "appearance", "variants": ["control"]},
        {"name": "gap", "default": 2},
        {"name": "shape", "variants": ["square"]},
    ],
}


def test_overrides_in_component_sample(component_registry: Callable[[dict], Registry]) -> None:
    registry = component_registry(BADGE)
    badge = registry.by_id["components/badge/Badge"]

    assert generate(registry, badge, "min") == {"Badge": {"appearance": "control"}}
    assert generate(registry, badge, "max") == {"Badge": {"appearance": "control", "gap": 1, "shape": {"square": 1}}}


CARD = {
    "name": "Size",
    "type": "object",
    "properties": [{"name": "color", "$ref": "foundation/colorRole/ColorRole", "required": True}],
}
COLOR_ROLE = {"name": "ColorRole", "type": "role", "valueType": "color"}


@pytest.mark.parametrize(
    ("role", "expected"), [(COLOR_ROLE, "primary"), (COLOR_ROLE | {"sample": "outline"}, "outline")]
)
def test_role_sample(role: dict, expected: str) -> None:
    card = Contract(FOLDER / "Size.json", CARD)
    colors = Contract(ROOT / "contracts/foundation/colorRole/ColorRole.json", role)
    registry = Registry([card, colors], {"foundation/colorRole/ColorRole": ["primary", "outline"]})

    assert generate(registry, card, "min") == {"color": expected}
    assert generate(registry, card, "max") == {"color": expected}
