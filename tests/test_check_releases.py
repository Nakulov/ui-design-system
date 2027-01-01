from pathlib import Path

import pytest

from registry.contracts import ROOT, Contract, Registry
from validation.check_releases import check_checklist, check_release_versions
from validation.repo import Repo

CHECKLIST = Path("figma/releaseChecklist.json")
ALL = {"android": "notReleased", "ios": "notReleased", "figma": "notReleased"}
IMAGE = "contracts/components/image/Image.json"
SOURCE = "contracts/components/image/definitions/ImageSource.json"


def versions(*contracts: tuple[str, dict]) -> list[str]:
    registry = Registry([Contract(ROOT / path, {"name": Path(path).stem, **data}) for path, data in contracts])
    return [str(problem) for problem in check_release_versions(Repo(registry=registry))]


def checklist(*numbers: int) -> list[str]:
    data = {"items": [{"number": number} for number in numbers]}
    return [str(problem) for problem in check_checklist(Repo(files=frozenset({CHECKLIST}), checklist=data))]


def test_statuses_not_wider_than_parent() -> None:
    size = {"name": "size", "type": "integer", "releaseVersions": {"figma": "willNotBeReleased"}}

    assert versions((IMAGE, {"type": "object", "releaseVersions": ALL, "properties": [size]})) == []


def test_public_contract_names_all_platforms() -> None:
    assert versions((IMAGE, {"type": "enum", "releaseVersions": {"ios": "notReleased"}})) == [
        f"{IMAGE}: публичный контракт указывает releaseVersions для android, ios и figma"
    ]


def test_helper_without_own_statuses() -> None:
    assert versions((SOURCE, {"type": "enum", "releaseVersions": ALL})) == [
        f"{SOURCE}: внутренний тип не указывает releaseVersions на уровне контракта"
    ]


def test_internal_contract_without_statuses_at_any_level() -> None:
    data = {"type": "enum", "values": [{"name": "a", "releaseVersions": ALL}]}

    assert versions(("themes/default/FontFace.json", data)) == [
        (
            "themes/default/FontFace.json: внутренний контракт не указывает releaseVersions "
            "(docs/project/contracts/files.md, «Структура каталогов»)"
        )
    ]


@pytest.mark.parametrize(
    ("parent", "own", "reason"),
    [
        ("notReleased", {"status": "released", "version": "1.0.0"}, "released доступнее родителя (notReleased)"),
        (
            {"status": "released", "version": "1.10.0"},
            {"status": "released", "version": "1.9.0"},
            "версия 1.9.0 меньше версии родителя",
        ),
    ],
)
def test_value_wider_than_parent(parent: str | dict, own: dict, reason: str) -> None:
    value = {"name": "a", "releaseVersions": {"ios": own}}

    assert versions((IMAGE, {"type": "enum", "releaseVersions": ALL | {"ios": parent}, "values": [value]})) == [
        f"{IMAGE}: «a»: ios: {reason}"
    ]


def test_helper_compared_with_property_that_refers_to_it() -> None:
    released = {"ios": {"status": "released", "version": "1.0.0"}}
    source = {"name": "source", "$ref": "components/image/definitions/ImageSource"}
    remote = {"name": "remote", "type": "string", "releaseVersions": released}

    assert versions(
        (IMAGE, {"type": "object", "releaseVersions": ALL, "properties": [source]}),
        (SOURCE, {"type": "oneOf", "oneOf": [remote]}),
    ) == [f"{SOURCE}: «remote»: ios: released доступнее родителя (notReleased), ссылка Image.source"]


def test_recursive_reference_visited_once() -> None:
    child = {"name": "child", "type": "array", "items": {"$ref": "components/image/definitions/ImageSource"}}

    assert (
        versions(
            (IMAGE, {"type": "object", "releaseVersions": ALL, "properties": [child]}),
            (SOURCE, {"type": "object", "properties": [child]}),
        )
        == []
    )


def test_checklist_numbers_ascend() -> None:
    assert checklist(1, 2, 5) == []


@pytest.mark.parametrize("number", [2, 1])
def test_checklist_number_repeated_or_lower(number: int) -> None:
    assert checklist(2, number) == [
        f"{CHECKLIST}: $.items[1].number: {number} после 2 — номера по возрастанию, без повторов"
    ]


def test_checklist_missing() -> None:
    assert [str(problem) for problem in check_checklist(Repo())] == [
        (
            "figma: нет releaseChecklist.json: пункты чеклиста готовности "
            "(docs/project/figma/checklist.md, «Данные чеклиста»)"
        )
    ]


def test_broken_checklist_is_not_missing() -> None:
    assert list(check_checklist(Repo(files=frozenset({CHECKLIST})))) == []
