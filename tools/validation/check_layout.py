"""Проверки раскладки: каталоги contracts/ и themes/, наличие README, схемы в IDE."""

import re
from collections.abc import Iterator
from pathlib import Path

from generation import idea
from registry.contracts import DEFINITIONS, DEMOS, ENTITY_README, LOWER_CAMEL, ROOT, SERVICE_DIRS, SERVICE_FILES, pascal
from validation.problem import Problem
from validation.repo import Repo
from validation.stale import stale

WHERE = "(docs/project/contracts/files.md, «Структура каталогов»)"
README_WHERE = "(docs/project/contracts/files.md, «README сущности»)"
PASCAL = re.compile(r"[A-Z][A-Za-z0-9]*")
LAYER_DEPTH, ENTITY_DEPTH, ITEM_DEPTH = 2, 3, 4  # частей в пути contracts/<слой>/<сущность>/<файл>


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
        if entity / ENTITY_README not in repo.files:
            yield Problem(entity, f"нет {ENTITY_README.as_posix()} {README_WHERE}")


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
    folder = path.parent.name
    is_json = path in repo.files and path.suffix == ".json"
    if folder == DEFINITIONS:
        if not is_json or not PASCAL.fullmatch(path.stem):
            yield Problem(path, f"в {DEFINITIONS}/ только файлы <Имя>.json, без вложенных каталогов {WHERE}")
    elif folder in ("samples", DEMOS) and not is_json:
        yield Problem(path, f"в {folder}/ только файлы <имя>.json {WHERE}")
