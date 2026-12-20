import pytest

from registry.contracts import ROOT, Contract, Registry

SIZE = "foundation/size/Size"
AUTO = {"$ref": "Mode", "inline": True}


def errors(value: object, *properties: dict) -> list[str]:
    rows = {"name": "Rows", "type": "oneOf", "oneOf": [{"name": "count", "type": "integer", "min": 1}, AUTO]}
    size = {"name": "Size", "type": "object", "properties": list(properties)}
    mode = {"name": "Mode", "type": "enum", "values": [{"name": "unlimited"}]}
    contracts = [
        Contract(ROOT / "contracts/foundation/size" / path, data)
        for path, data in (("Size.json", size), ("definitions/Rows.json", rows), ("definitions/Mode.json", mode))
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
