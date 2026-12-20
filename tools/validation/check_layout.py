"""Проверки раскладки: каталоги contracts/ и themes/, README сущностей, схемы в IDE."""

import itertools
import re
from collections.abc import Iterator
from pathlib import Path

from markdown_it import MarkdownIt
from markdown_it.token import Token

import idea
from contracts import DEFINITIONS, DEMOS, ROOT, SERVICE_DIRS, SERVICE_FILES, pascal
from validation.problem import Problem
from validation.repo import Repo
from validation.stale import stale

WHERE = "(docs/project/contracts/files.md, «Структура каталогов»)"
README_WHERE = "(docs/project/contracts/files.md, «README сущности»)"
USAGE_SECTION = "Рекомендации по использованию"
README_SECTIONS = ["Назначение", "Состав", "Варианты", USAGE_SECTION, "Ограничения и открытые вопросы"]
# Разметка, которой нет в подмножестве Markdown раздела «Рекомендации по использованию»: токен markdown-it → название.
USAGE_FORBIDDEN = {
    "table_open": "таблица",
    "fence": "блок кода",
    "code_block": "блок кода",
    "heading_open": "подзаголовок",
    "blockquote_open": "цитата",
    "image": "картинка",
    "html_block": "HTML",
    "html_inline": "HTML",
}
LOWER_CAMEL = re.compile(r"[a-z][A-Za-z0-9]*")
PASCAL = re.compile(r"[A-Z][A-Za-z0-9]*")
LAYER_DEPTH, ENTITY_DEPTH, ITEM_DEPTH = 2, 3, 4  # частей в пути contracts/<слой>/<сущность>/<файл>
MARKDOWN = MarkdownIt("commonmark").enable("table")


def check_contract_folders(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что в contracts/ лежат только слои, сущности и файлы сущностей.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Посторонние файлы и каталоги.
    """
    for path in _folders(repo, "contracts", LAYER_DEPTH):
        if path in repo.files:
            yield Problem(path, f"в contracts/ только каталоги слоёв {WHERE}")
        elif path.name == "themes":
            yield Problem(
                path, f"слой themes не допускается: идентификаторы совпали бы с внутренними контрактами тем {WHERE}"
            )
    for path in _folders(repo, "contracts", ENTITY_DEPTH):
        if path in repo.files:
            yield Problem(path, f"в каталоге слоя только каталоги сущностей {WHERE}")
    for path in _folders(repo, "contracts", ITEM_DEPTH):
        main = f"{pascal(path.parent.name)}.json"
        if path.name not in (SERVICE_FILES | {main} if path in repo.files else SERVICE_DIRS):
            allowed = ", ".join([main, *sorted(SERVICE_FILES), *(f"{name}/" for name in sorted(SERVICE_DIRS))])
            yield Problem(path, f"посторонний файл сущности, допустимы: {allowed} {WHERE}")
    for path in _folders(repo, "contracts", ITEM_DEPTH + 1):
        yield from _service_folder_problems(repo, path)


def check_entities(repo: Repo) -> Iterator[Problem]:
    """Проверяет каждую сущность: имя каталога, главный контракт и README.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки сущностей.
    """
    for entity in _folders(repo, "contracts", ENTITY_DEPTH):
        if entity in repo.files:
            continue
        if not LOWER_CAMEL.fullmatch(entity.name):
            yield Problem(entity, "имя каталога сущности не в lowerCamelCase")
        main = f"{pascal(entity.name)}.json"
        if entity / main not in repo.files:
            yield Problem(entity, f"нет главного контракта {main} {WHERE}")
        readme = entity / "README.md"
        if readme not in repo.files:
            yield Problem(entity, f"нет README.md {README_WHERE}")
        elif readme in repo.readmes:
            yield from _readme_problems(readme, MARKDOWN.parse(repo.readmes[readme]))


def check_theme_names(repo: Repo) -> Iterator[Problem]:
    """Проверяет имена каталогов тем.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Темы с именем не в lowerCamelCase.
    """
    for theme in _folders(repo, "themes", LAYER_DEPTH):
        if theme not in repo.files and not LOWER_CAMEL.fullmatch(theme.name):
            yield Problem(theme, "имя темы не в lowerCamelCase (docs/project/contracts/values.md, «Темы»)")


def check_ide_schemas(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что сопоставление схем в IDE перечисляет все контракты.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибку, если файл устарел.
    """
    expected = idea.json_schemas(repo.registry)
    if repo.ide_schemas != expected:
        yield stale(
            idea.PATH.relative_to(ROOT),
            repo.ide_schemas,
            expected,
            "сопоставление схем в IDE устарело: python3 tools/sync.py",
        )


def _folders(repo: Repo, top: str, depth: int) -> list[Path]:
    """Возвращает файлы и каталоги на глубине depth от корня репозитория внутри top."""
    return sorted(
        {Path(*path.parts[:depth]) for path in repo.files if path.parts[0] == top and len(path.parts) >= depth}
    )


def _service_folder_problems(repo: Repo, path: Path) -> Iterator[Problem]:
    folder, entity = path.parent.name, path.parent.parent.name
    is_json = path in repo.files and path.suffix == ".json"
    if folder == DEFINITIONS:
        if not is_json or not PASCAL.fullmatch(path.stem):
            yield Problem(path, f"в {DEFINITIONS}/ только файлы <Имя>.json, без вложенных каталогов {WHERE}")
        elif path.stem == pascal(entity):
            yield Problem(path, f"имя совпадает с главным контрактом {path.name} {WHERE}")
    elif folder in ("samples", DEMOS) and not is_json:
        yield Problem(path, f"в {folder}/ только файлы <имя>.json {WHERE}")


def _readme_problems(path: Path, tokens: list[Token]) -> Iterator[Problem]:
    titles = {i: tokens[i + 1].content for i, token in enumerate(tokens) if token.tag == "h2" and token.nesting == 1}
    if list(titles.values()) != README_SECTIONS:
        yield Problem(path, f"разделы {list(titles.values())}, ожидаются {README_SECTIONS} {README_WHERE}")
    starts = [*titles, len(tokens)]
    for start, end in itertools.pairwise(starts):
        if titles[start] == USAGE_SECTION:
            yield from _usage_problems(path, tokens[start + 3 : end])  # 3 — токены самого заголовка


def _usage_problems(path: Path, tokens: list[Token]) -> Iterator[Problem]:
    """Находит в разделе разметку, которую плагин не переводит в модели."""
    for token in tokens:
        line = token.map[0] + 1 if token.map else 0
        for part in (token, *(token.children or ())):
            if part.type in ("softbreak", "hardbreak"):
                line += 1
            elif part.type in USAGE_FORBIDDEN:
                yield Problem(
                    path,
                    f"{USAGE_FORBIDDEN[part.type]} в разделе «{USAGE_SECTION}» — только абзацы, списки, "
                    f"код в строке, жирный и ссылки {README_WHERE}",
                    line=line,
                )
