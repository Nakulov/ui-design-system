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


BASE = {
    "name": "Component",
    "type": "base",
    "properties": [
        {"name": "appearance", "$ref": "Look", "required": True},
        {"name": "gap", "type": "integer", "required": True},
    ],
}
LOOK = {"name": "Look", "type": "enum", "values": [{"name": "plain"}, {"name": "control"}]}
BADGE = {
    "name": "Badge",
    "type": "object",
    "extends": "core/component/Component",
    "overrides": [{"name": "appearance", "variants": ["control"]}, {"name": "gap", "default": 2}],
}


def test_overrides_in_component_sample() -> None:
    folder = ROOT / "contracts/core/component"
    registry = Registry(
        [
            Contract(folder / "Component.json", BASE),
            Contract(folder / "definitions/Look.json", LOOK),
            Contract(ROOT / "contracts/components/badge/Badge.json", BADGE),
        ]
    )
    badge = registry.by_id["components/badge/Badge"]

    assert generate(registry, badge, "min") == {"Badge": {"appearance": "control"}}
    assert generate(registry, badge, "max") == {"Badge": {"appearance": "control", "gap": 1}}
