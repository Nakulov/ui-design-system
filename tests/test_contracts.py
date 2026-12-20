import json

import pytest

from registry.contracts import COMPONENT, CONTRACTS, ROOT, Contract, Registry, load_registry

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


def test_not_less_than_compares_defaults() -> None:
    low, base = prop("low", type="integer", default=4), prop("base", type="integer", default=2)
    high = prop("high", type="integer", notLessThan="low", defaultsTo="base")

    assert errors({}, low, base, high) == ["size.high: 2 — меньше «low» (4)"]
    assert errors({"high": 3}, low, base, high) == ["size.high: 3 — меньше «low» (4)"]
    assert errors({"base": 4}, low, base, high) == []


def test_text_field_lines() -> None:
    registry = load_registry()
    model = json.loads((CONTRACTS / "components/textField/samples/min.json").read_text(encoding="utf-8"))
    model["TextField"]["lines"] = {"multi": {"min": 5, "max": {"count": 3}}}

    assert list(registry.model_errors(model, registry.by_id[COMPONENT], "model")) == [
        "model.TextField.lines.multi.max: 3 — меньше «min» (5)"
    ]
