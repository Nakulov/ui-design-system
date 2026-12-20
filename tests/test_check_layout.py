from pathlib import Path

import pytest

from generation import idea
from registry.contracts import ROOT, Contract, Registry
from validation.check_layout import (
    README_SECTIONS,
    check_contract_folders,
    check_entities,
    check_ide_schemas,
    check_theme_names,
)
from validation.repo import Repo

ENTITY = "contracts/foundation/size"
README = Path(ENTITY, "README.md")
WHERE = "(docs/project/contracts/files.md, «Структура каталогов»)"
README_WHERE = "(docs/project/contracts/files.md, «README сущности»)"


def files(*paths: str) -> Repo:
    return Repo(files=frozenset(Path(path) for path in paths))


def folders(path: str) -> list[str]:
    return [str(problem) for problem in check_contract_folders(files(path))]


def readme(usage: str, sections: list[str] = README_SECTIONS) -> list[str]:
    text = "# Size\n\n" + "".join(
        f"## {title}\n\n{usage if i == 3 else 'Текст'}\n\n" for i, title in enumerate(sections)
    )
    repo = Repo(files=frozenset({Path(ENTITY, "Size.json"), README}), readmes={README: text})
    return [str(problem) for problem in check_entities(repo)]


def test_valid_folders() -> None:
    names = ("Size.json", "README.md", "figma.json", "definitions/SizeScale.json", "samples/min.json", "demos/all.json")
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
            f"{ENTITY}/definitions/size.json: в definitions/ только файлы <Имя>.json, без вложенных каталогов {WHERE}",
        ),
        (
            f"{ENTITY}/definitions/old/A.json",
            f"{ENTITY}/definitions/old: в definitions/ только файлы <Имя>.json, без вложенных каталогов {WHERE}",
        ),
        (
            f"{ENTITY}/definitions/Size.json",
            f"{ENTITY}/definitions/Size.json: имя совпадает с главным контрактом Size.json {WHERE}",
        ),
        (f"{ENTITY}/samples/a.txt", f"{ENTITY}/samples/a.txt: в samples/ только файлы <имя>.json {WHERE}"),
        (f"{ENTITY}/demos/old/a.json", f"{ENTITY}/demos/old: в demos/ только файлы <имя>.json {WHERE}"),
    ],
)
def test_foreign_path(path: str, expected: str) -> None:
    assert folders(path) == [expected]


@pytest.mark.parametrize("name", ["notes.md", "old/a.json"])
def test_foreign_item_of_entity(name: str) -> None:
    assert folders(f"{ENTITY}/{name}") == [
        (
            f"{ENTITY}/{Path(name).parts[0]}: посторонний файл сущности, допустимы: Size.json, README.md, docs.json, "
            f"figma.json, preview.json, definitions/, demos/, samples/ {WHERE}"
        )
    ]


def test_entity_name_contract_and_readme() -> None:
    assert [
        str(problem) for problem in check_entities(files("contracts/core/Text_Field/figma.json", "contracts/core/a.md"))
    ] == [
        "contracts/core/Text_Field: имя каталога сущности не в lowerCamelCase",
        f"contracts/core/Text_Field: нет главного контракта Text_Field.json {WHERE}",
        f"contracts/core/Text_Field: нет README.md {README_WHERE}",
    ]


def test_readme_sections() -> None:
    assert readme("", ["Назначение", "Примеры"]) == [
        f"{README}: разделы ['Назначение', 'Примеры'], ожидаются {README_SECTIONS} {README_WHERE}"
    ]


def test_heading_inside_code_block_is_not_section() -> None:
    sections = ["Назначение\n\n```md\n## Лишний\n```", *README_SECTIONS[1:]]

    assert readme("Текст", sections) == []


def test_usage_allowed_markdown() -> None:
    assert readme("Абзац с `<b>` и **жирным**.\n\n- пункт [ссылка](a.md)\n  1. вложенный") == []


@pytest.mark.parametrize(
    ("usage", "line", "name"),
    [
        ("| a |\n|---|\n| b |", 17, "таблица"),
        ("```\na\n```", 17, "блок кода"),
        ("    отступ", 17, "блок кода"),
        ("### Ещё", 17, "подзаголовок"),
        ("- > цитата", 17, "цитата"),
        ("Строка\nвторая ![a](a.png)", 18, "картинка"),
        ("<div></div>", 17, "HTML"),
        ("Строка с <b>тегом", 17, "HTML"),
    ],
)
def test_usage_forbidden_markdown(usage: str, line: int, name: str) -> None:
    assert readme(usage) == [
        (
            f"{README}:{line}: {name} в разделе «Рекомендации по использованию» — только абзацы, списки, "
            f"код в строке, жирный и ссылки {README_WHERE}"
        )
    ]


def test_unreadable_readme_not_checked() -> None:
    assert list(check_entities(files(f"{ENTITY}/Size.json", f"{ENTITY}/README.md"))) == []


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
