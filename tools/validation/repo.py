"""Содержимое репозитория, которое читают проверки."""

from dataclasses import dataclass, field
from pathlib import Path

from registry.contracts import ROOT, Contract, Registry

Json = dict[str, "Json"] | list["Json"] | str | int | float | bool | None


@dataclass(frozen=True)
class Repo:
    """Прочитанный репозиторий; пути — от его корня.

    Attributes:
        files: Все файлы, в том числе битые: по ним проверяется, что файл есть.
        json: Содержимое файлов JSON, которые разобрались.
        registry: Контракты с верной структурой.
        checklist: Чеклист готовности; None — файла нет или он битый.
        presets: Описания пресетов с верной структурой.
        values: Файлы значений с верной структурой.
        figma: Файлы figma.json с верной структурой.
        elements: Шаблоны-модели документации с верной структурой.
        manifests: Файлы docs.json с верной структурой.
        svg: Текст рисунков SVG.
        readmes: Текст файлов README.md.
        ide_schemas: Текст .idea/jsonSchemas.xml; пустой, если файла нет.
    """

    files: frozenset[Path] = frozenset()
    json: dict[Path, Json] = field(default_factory=dict)
    registry: Registry = field(default_factory=lambda: Registry([]))
    checklist: Json = None
    presets: dict[Path, Json] = field(default_factory=dict)
    values: dict[Path, Json] = field(default_factory=dict)
    figma: dict[Path, Json] = field(default_factory=dict)
    elements: dict[Path, Json] = field(default_factory=dict)
    manifests: dict[Path, Json] = field(default_factory=dict)
    svg: dict[Path, str] = field(default_factory=dict)
    readmes: dict[Path, str] = field(default_factory=dict)
    ide_schemas: str = ""


def contract_path(contract: Contract) -> Path:
    """Возвращает путь контракта от корня репозитория.

    Args:
        contract: Контракт из `Repo.registry`.

    Returns:
        Путь, по которому контракт лежит в `Repo.files`.
    """
    return contract.path.relative_to(ROOT)
