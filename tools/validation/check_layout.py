"""Проверки раскладки: каталоги contracts/ и themes/, наличие README, схемы в IDE."""

import re
from collections.abc import Iterator
from pathlib import Path

from generation import idea
from registry.contracts import DEFINITIONS, DEMOS, ENTITY_README, LOWER_CAMEL, ROOT, SERVICE_DIRS, SERVICE_FILES
from validation.problem import Problem
from validation.repo import Repo
from validation.stale import stale

WHERE = "(docs/project/contracts/files.md, «Структура каталогов»)"
README_WHERE = "(docs/project/contracts/files.md, «README сущности»)"
LAYOUT_WHERE = "(docs/project/contracts/layout.md, CTR-LAYOUT-4)"
PASCAL = re.compile(r"[A-Z][A-Za-z0-9]*")
CONTRACT = "<Имя>.json"  # контракт в корне сущности: имя в PascalCase, не обязательно по каталогу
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
        if not _is_entity_item(repo, path):
            allowed = ", ".join([CONTRACT, *sorted(SERVICE_FILES), *(f"{name}/" for name in sorted(SERVICE_DIRS))])
            yield Problem(path, f"посторонний файл сущности, допустимы: {allowed} {WHERE}")
    for path in _folders(repo, "contracts", ITEM_DEPTH + 1):
        yield from _service_folder_problems(repo, path)
    yield from _definitions_problems(repo)


def check_entities(repo: Repo) -> Iterator[Problem]:
    """Проверяет каждую сущность: имя каталога, единственный контракт в корне и README.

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
        contracts = _root_contracts(repo, entity)
        if not contracts:
            yield Problem(entity, f"нет главного контракта: в корне нет {CONTRACT} {WHERE}")
        elif len(contracts) > 1:
            yield Problem(entity, f"в корне больше одного контракта: {', '.join(contracts)} {WHERE}")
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


def _is_entity_item(repo: Repo, path: Path) -> bool:
    """Проверяет, что файл или каталог в корне сущности допустим: контракт, служебный файл или каталог."""
    if path in repo.files:
        return _is_contract_name(path) or path.name in SERVICE_FILES
    return path.name in SERVICE_DIRS


def _is_contract_name(path: Path) -> bool:
    """Проверяет, что имя файла — имя контракта: <Имя>.json в PascalCase."""
    return path.suffix == ".json" and PASCAL.fullmatch(path.stem) is not None


def _root_contracts(repo: Repo, entity: Path) -> list[str]:
    """Возвращает имена контрактов в корне каталога сущности по алфавиту."""
    return sorted(path.name for path in repo.files if path.parent == entity and _is_contract_name(path))


def _service_folder_problems(repo: Repo, path: Path) -> Iterator[Problem]:
    folder = path.parent.name
    is_json = path in repo.files and path.suffix == ".json"
    if folder in ("samples", DEMOS) and not is_json:
        yield Problem(path, f"в {folder}/ только файлы <имя>.json {WHERE}")


def _definitions_problems(repo: Repo) -> Iterator[Problem]:
    """Проверяет definitions/ на любой глубине: файлы — <Имя>.json, каталоги — в lowerCamelCase."""
    inside = sorted(
        path
        for path in repo.files
        if path.parts[0] == "contracts" and len(path.parts) > ITEM_DEPTH and path.parts[ITEM_DEPTH - 1] == DEFINITIONS
    )
    folders = sorted({parent for path in inside for parent in path.parents if len(parent.parts) > ITEM_DEPTH})
    for folder in folders:
        if LOWER_CAMEL.fullmatch(folder.name) is None:
            yield Problem(folder, f"имя каталога в {DEFINITIONS}/ не в lowerCamelCase {LAYOUT_WHERE}")
    for path in inside:
        if not _is_contract_name(path):
            yield Problem(path, f"в {DEFINITIONS}/ только файлы <Имя>.json {WHERE}")
