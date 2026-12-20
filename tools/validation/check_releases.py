"""Проверки готовности к релизу: статусы платформ в контрактах, пункты чеклиста."""

import itertools
from collections.abc import Iterator
from dataclasses import dataclass

from contracts import CHECKLIST, ROOT, Contract, Registry
from validation.problem import Problem
from validation.repo import Json, Repo, contract_path

PLATFORMS = {"android", "ios", "figma"}
STATUS_RANK = {"released": 0, "notReleased": 1, "willNotBeReleased": 2}
CHECKLIST_FILE = CHECKLIST.relative_to(ROOT)

Version = tuple[int, ...]
Statuses = dict[str, tuple[str, Version | None]]


@dataclass(frozen=True)
class _Level:
    """Вложенный уровень контракта: свойство, значение или вариант."""

    name: str
    node: dict[str, Json]
    ref: str | None = None
    inline: bool = False


def check_release_versions(repo: Repo) -> Iterator[Problem]:
    """Проверяет `releaseVersions`: где указываются и не доступнее ли вложенный уровень родителя.

    Правила — docs/project/contracts/release.md, «Поддержка платформ» и «Наследование статусов».

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки статусов и версий.
    """
    seen: set[tuple] = set()
    for contract in repo.registry:
        yield from _placement_problems(contract)
        if contract.kind == "public" and "releaseVersions" in contract.data:
            statuses, _ = _inherit({}, contract.data["releaseVersions"])
            yield from _level_problems(repo.registry, contract, statuses, None, seen)


def check_checklist(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что чеклист готовности есть и номера его пунктов возрастают.

    Формат — docs/project/figma/checklist.md, «Данные чеклиста».

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки чеклиста.
    """
    if CHECKLIST_FILE not in repo.files:
        yield Problem(
            CHECKLIST_FILE.parent,
            "нет releaseChecklist.json: пункты чеклиста готовности "
            "(docs/project/figma/checklist.md, «Данные чеклиста»)",
        )
    if repo.checklist is None:
        return
    numbers = [item["number"] for item in repo.checklist["items"]]
    for i, (previous, number) in enumerate(itertools.pairwise(numbers), start=1):
        if number <= previous:
            yield Problem(
                CHECKLIST_FILE, f"$.items[{i}].number: {number} после {previous} — номера по возрастанию, без повторов"
            )


def _placement_problems(contract: Contract) -> Iterator[Problem]:
    path, own = contract_path(contract), contract.data.get("releaseVersions")
    if contract.kind == "public" and set(own or {}) != PLATFORMS:
        yield Problem(path, "публичный контракт указывает releaseVersions для android, ios и figma")
    elif contract.kind == "helper" and own:
        yield Problem(path, "вспомогательное определение не указывает releaseVersions на уровне контракта")
    elif contract.kind == "internal" and _mentions_versions(contract.data):
        yield Problem(
            path,
            "внутренний контракт не указывает releaseVersions (docs/project/contracts/files.md, «Структура каталогов»)",
        )


def _mentions_versions(node: Json) -> bool:
    if isinstance(node, dict):
        return "releaseVersions" in node or any(_mentions_versions(value) for value in node.values())
    return isinstance(node, list) and any(_mentions_versions(value) for value in node)


def _level_problems(
    registry: Registry, contract: Contract, statuses: Statuses, via: str | None, seen: set[tuple]
) -> Iterator[Problem]:
    """Сверяет уровни контракта с родителем; по ссылкам идёт до публичного контракта."""
    key = (contract.path, tuple(sorted(statuses.items())))
    if key in seen:
        return
    seen.add(key)
    source = f", ссылка {via}" if via else ""
    for level in _levels(contract):
        own, reasons = _inherit(statuses, level.node.get("releaseVersions"))
        for reason in reasons:
            yield Problem(contract_path(contract), f"«{level.name}»: {reason}{source}")
        target = registry.resolve(contract, level.ref)
        if target and (level.inline or target.kind == "helper"):
            yield from _level_problems(registry, target, own, f"{contract.name}.{level.name}", seen)


def _levels(contract: Contract) -> Iterator[_Level]:
    for prop in contract.data.get("properties", []):
        yield _Level(prop["name"], prop, prop.get("$ref") or prop.get("items", {}).get("$ref"))
    for value in contract.data.get("values", []):
        yield _Level(value["name"], value)
    for element in contract.data.get("oneOf", []):
        ref = element.get("$ref")
        yield _Level(element.get("name") or ref, element, ref, inline=element.get("inline", False))


def _inherit(parent: Statuses, release_versions: dict[str, Json] | None) -> tuple[Statuses, list[str]]:
    """Возвращает действующие статусы вложенного уровня и нарушения ограничений родителя."""
    result, reasons = dict(parent), []
    for platform, value in (release_versions or {}).items():
        status, version = _parse_status(value)
        parent_status, parent_version = parent.get(platform, (None, None))
        if parent_status and STATUS_RANK[status] < STATUS_RANK[parent_status]:
            reasons.append(f"{platform}: {status} доступнее родителя ({parent_status})")
        if version and parent_version and version < parent_version:
            reasons.append(f"{platform}: версия {value['version']} меньше версии родителя")
        result[platform] = (status, version or parent_version)
    return result, reasons


def _parse_status(value: str | dict[str, str]) -> tuple[str, Version | None]:
    if isinstance(value, str):
        return value, None
    version = value.get("version")
    return value["status"], tuple(int(part) for part in version.split(".")) if version else None
