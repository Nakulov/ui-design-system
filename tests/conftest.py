"""Общее для тестов: путь импорта скриптов и пустой репозиторий на диске."""

import shutil
import sys
from pathlib import Path

import pytest

PROJECT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(PROJECT / "tools"))


@pytest.fixture
def root(tmp_path: Path) -> Path:
    """Репозиторий, в котором есть только схемы."""
    shutil.copytree(PROJECT / "schemas", tmp_path / "schemas")
    return tmp_path
