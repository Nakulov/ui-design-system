import pytest

from bundling.dangling import dangling
from validation.repo import Json

SIZE = "foundation/size/Size"
PALETTE = "themes/default/Palette"
BADGE = "components/badge/Badge"


def values(item: Json, kind: Json = "integer") -> dict[str, Json]:
    return {"valueType": kind, "modes": [{"name": "light", "values": {"m": item}}]}


def manifest(**example: str) -> dict[str, Json]:
    return {BADGE: {"sections": [{"id": "overview"}, {"id": "usage", "examples": [example]}]}}


def report(**changes: Json) -> list[str]:
    bundle = {
        "contracts": {SIZE: {}, PALETTE: {}, BADGE: {"properties": [{"name": "size", "$ref": SIZE}]}},
        "values": {SIZE: values({"alias": f"{PALETTE}#m"}), PALETTE: values(1)},
        "figma": {BADGE: {}},
        "manifests": manifest(demo="demo") | manifest(sample=f"{BADGE}#min"),
        "documentation": {"demo": {}},
        "samples": {f"{BADGE}#min": {}},
    }
    return list(dangling(bundle | changes))


def test_every_reference_found() -> None:
    assert report() == []
    assert report(manifests=manifest(demo="demo")) == []


@pytest.mark.parametrize(
    ("changes", "message"),
    [
        ({"figma": {"lost": {}}}, "figma: lost — нет контракта"),
        ({"manifests": manifest(demo="lost")}, f"manifests: {BADGE} — демонстрация «lost» не найдена"),
        ({"manifests": manifest(sample="lost")}, f"manifests: {BADGE} — образец «lost» не найден"),
        ({"values": {"lost": values(1)}}, "values: lost — нет контракта"),
        ({"values": {SIZE: values(1, {"$ref": "lost"})}}, f"{SIZE}: $ref «lost» не найден"),
        (
            {"values": {SIZE: values({"alias": "lost#m"})}},
            f"{SIZE}, режим «light», «m»: алиас «lost#m» не найден",
        ),
        (
            {"values": {SIZE: values({"alias": f"{PALETTE}#xl"}), PALETTE: values(1)}},
            f"{SIZE}, режим «light», «m»: алиас «{PALETTE}#xl» не найден",
        ),
    ],
)
def test_missing_target(changes: dict[str, Json], message: str) -> None:
    assert report(**changes) == [message]


def test_missing_contracts() -> None:
    badge = {"extends": "base", "properties": [{"$ref": "lost"}]}

    assert report(contracts={SIZE: {}, PALETTE: {}, BADGE: badge}) == [
        f"{BADGE}: extends «base» не найден",
        f"{BADGE}: $ref «lost» не найден",
    ]
