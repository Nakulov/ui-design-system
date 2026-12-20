"""Источник набора из Git (docs/project/architecture/bundle.md, «Источник»)."""

import subprocess
from pathlib import Path


def source(root: Path, branch: str | None) -> dict[str, str | bool | None]:
    """Описывает состояние репозитория, из которого собран набор.

    Args:
        root: Корень репозитория.
        branch: Ветка источника; None — определяется по `HEAD`.

    Returns:
        Поле `source` набора; вне репозитория Git коммит и ветка — None.
    """
    commit = _git(root, "rev-parse", "HEAD")
    if commit is None:
        return {"commit": None, "committedAt": None, "branch": None, "dirty": False}
    if branch is None:
        current = _git(root, "rev-parse", "--abbrev-ref", "HEAD")
        branch = None if current == "HEAD" else current
    return {
        "commit": commit,
        "committedAt": _git(root, "show", "-s", "--format=%cI", "HEAD"),
        "branch": branch,
        "dirty": bool(_git(root, "status", "--porcelain")),
    }


def _git(root: Path, *args: str) -> str | None:
    """Выполняет команду git в папке; None — нет git или команда завершилась ошибкой."""
    try:
        result = subprocess.run(["git", *args], cwd=root, capture_output=True, text=True, check=False)
    except FileNotFoundError:
        return None
    return result.stdout.strip() if result.returncode == 0 else None
