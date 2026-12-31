from pathlib import Path

import pytest

from generation import idea
from registry.contracts import ROOT, Contract, Registry
from validation.check_layout import check_contract_folders, check_entities, check_ide_schemas, check_theme_names
from validation.repo import Repo

ENTITY = "contracts/foundation/size"
WHERE = "(docs/project/contracts/files.md, «Структура каталогов»)"
README_WHERE = "(docs/project/contracts/files.md, «README сущности»)"
LAYOUT_WHERE = "(docs/project/contracts/layout.md, CTR-LAYOUT-4)"


def files(*paths: str) -> Repo:
    return Repo(files=frozenset(Path(path) for path in paths))


def folders(path: str) -> list[str]:
    return [str(problem) for problem in check_contract_folders(files(path))]


def test_valid_folders() -> None:
    names = (
        "Size.json",
        "docs/README.md",
        "figma.json",
        "definitions/SizeScale.json",
        "definitions/scale/step/SizeScaleStep.json",
        "samples/min.json",
        "demos/all.json",
    )
    repo = files(*(f"{ENTITY}/{name}" for name in names))

    assert list(check_contract_folders(repo)) == []


@pytest.mark.parametrize(
    ("path", "expected"),
    [
        ("contracts/a.md", f"contracts/a.md: в contracts/ только каталоги слоёв {WHERE}"),
        ("contracts/core/a.md", f"contracts/core/a.md: в каталоге слоя только каталоги сущностей {WHERE}"),
        (
            "contracts/themes/size/Size.json",
            "contracts/themes: слой themes не допускается: идентификаторы совпали бы с внутренними контрактами тем "
            + WHERE,
        ),
        (
            f"{ENTITY}/definitions/size.json",
            f"{ENTITY}/definitions/size.json: в definitions/ только файлы <Имя>.json {WHERE}",
        ),
        (
            f"{ENTITY}/definitions/scale/notes.md",
            f"{ENTITY}/definitions/scale/notes.md: в definitions/ только файлы <Имя>.json {WHERE}",
        ),
        (
            f"{ENTITY}/definitions/Old/A.json",
            f"{ENTITY}/definitions/Old: имя каталога в definitions/ не в lowerCamelCase {LAYOUT_WHERE}",
        ),
        (
            f"{ENTITY}/definitions/scale/Step/A.json",
            f"{ENTITY}/definitions/scale/Step: имя каталога в definitions/ не в lowerCamelCase {LAYOUT_WHERE}",
        ),
        (f"{ENTITY}/samples/a.txt", f"{ENTITY}/samples/a.txt: в samples/ только файлы <имя>.json {WHERE}"),
        (f"{ENTITY}/demos/old/a.json", f"{ENTITY}/demos/old: в demos/ только файлы <имя>.json {WHERE}"),
    ],
)
def test_foreign_path(path: str, expected: str) -> None:
    assert folders(path) == [expected]


@pytest.mark.parametrize("name", ["notes.md", "old/a.json", "README.md", "size.json", "Size.values.json"])
def test_foreign_item_of_entity(name: str) -> None:
    assert folders(f"{ENTITY}/{name}") == [
        (
            f"{ENTITY}/{Path(name).parts[0]}: посторонний файл сущности, допустимы: <Имя>.json, docs.json, "
            f"figma.json, preview.json, definitions/, demos/, docs/, samples/ {WHERE}"
        )
    ]


def test_entity_name_contract_and_readme() -> None:
    assert [
        str(problem) for problem in check_entities(files("contracts/core/Text_Field/figma.json", "contracts/core/a.md"))
    ] == [
        "contracts/core/Text_Field: имя каталога сущности не в lowerCamelCase",
        f"contracts/core/Text_Field: нет главного контракта: в корне нет <Имя>.json {WHERE}",
        f"contracts/core/Text_Field: нет docs/README.md {README_WHERE}",
    ]


def test_main_contract_named_not_by_folder() -> None:
    repo = files("contracts/foundation/color/ColorRole.json", "contracts/foundation/color/docs/README.md")

    assert list(check_contract_folders(repo)) == []
    assert list(check_entities(repo)) == []


def test_more_than_one_contract_in_root() -> None:
    repo = files(f"{ENTITY}/Size.json", f"{ENTITY}/SizeScale.json", f"{ENTITY}/docs/README.md")

    assert [str(problem) for problem in check_entities(repo)] == [
        f"{ENTITY}: в корне больше одного контракта: Size.json, SizeScale.json {WHERE}"
    ]


def test_theme_name() -> None:
    repo = files("themes/default/Size.values.json", "themes/Dark/Size.values.json", "themes/README.md")

    assert [str(problem) for problem in check_theme_names(repo)] == [
        "themes/Dark: имя темы не в lowerCamelCase (docs/project/contracts/values.md, «Темы»)"
    ]


def test_ide_schemas() -> None:
    registry = Registry([Contract(ROOT / ENTITY / "Size.json", {"name": "Size"})])

    assert list(check_ide_schemas(Repo(registry=registry, ide_schemas=idea.json_schemas(registry)))) == []
    assert str(next(check_ide_schemas(Repo(registry=registry)))).startswith(
        ".idea/jsonSchemas.xml: сопоставление схем в IDE устарело: python3 tools/sync.py\n"
    )
