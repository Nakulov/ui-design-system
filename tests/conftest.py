"""Общее для тестов: путь импорта скриптов и пустой репозиторий на диске."""

import shutil
import sys
from collections.abc import Callable
from pathlib import Path

import pytest

PROJECT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(PROJECT / "tools"))

from registry.contracts import ROOT, Contract, Registry  # noqa: E402 импорт возможен только после добавления tools/ в sys.path

BASE = {
    "name": "Component",
    "type": "base",
    "properties": [
        {"name": "appearance", "$ref": "core/component/definitions/Look", "required": True},
        {"name": "gap", "type": "integer", "required": True},
        {"name": "shape", "$ref": "core/component/definitions/Shape", "required": False},
    ],
}
LOOK = {"name": "Look", "type": "enum", "values": [{"name": "plain"}, {"name": "control"}]}
SHAPE = {
    "name": "Shape",
    "type": "oneOf",
    "oneOf": [{"name": "round", "type": "integer"}, {"name": "square", "type": "integer"}],
}


@pytest.fixture
def component_registry() -> Callable[[dict], Registry]:
    """Сборка реестра с базой Component, её внутренними типами и компонентом Image."""

    def build(image: dict) -> Registry:
        folder = ROOT / "contracts/core/component"
        return Registry(
            [
                Contract(folder / "Component.json", BASE),
                Contract(folder / "definitions/Look.json", LOOK),
                Contract(folder / "definitions/Shape.json", SHAPE),
                Contract(ROOT / "contracts/components/image/Image.json", image),
            ]
        )

    return build


@pytest.fixture
def root(tmp_path: Path) -> Path:
    """Репозиторий, в котором есть только схемы."""
    shutil.copytree(PROJECT / "schemas", tmp_path / "schemas")
    return tmp_path
