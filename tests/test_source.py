import os
import subprocess
from pathlib import Path

import pytest

from bundling.source import source

COMMITTED_AT = "2026-12-20T12:00:00+03:00"


def git(root: Path, *args: str) -> str:
    identity = {f"GIT_{role}_{key}": "test" for role in ("AUTHOR", "COMMITTER") for key in ("NAME", "EMAIL")}
    env = os.environ | identity | {"GIT_CONFIG_GLOBAL": os.devnull, "GIT_COMMITTER_DATE": COMMITTED_AT}
    result = subprocess.run(["git", *args], cwd=root, env=env, capture_output=True, text=True, check=True)
    return result.stdout.strip()


@pytest.fixture(autouse=True)
def isolated_git_config(monkeypatch: pytest.MonkeyPatch) -> None:
    """Глобальный конфиг пользователя не влияет на git, который вызывает `source()`."""
    monkeypatch.setenv("GIT_CONFIG_GLOBAL", os.devnull)
    monkeypatch.setenv("GIT_CONFIG_SYSTEM", os.devnull)


@pytest.fixture
def repository(tmp_path: Path) -> Path:
    git(tmp_path, "init", "--initial-branch", "task")
    git(tmp_path, "commit", "--allow-empty", "--message", "Начало")
    return tmp_path


def test_clean_repository(repository: Path) -> None:
    assert source(repository, None) == {
        "commit": git(repository, "rev-parse", "HEAD"),
        "committedAt": COMMITTED_AT,
        "branch": "task",
        "dirty": False,
    }


def test_uncommitted_changes(repository: Path) -> None:
    (repository / "new.txt").touch()

    assert source(repository, None)["dirty"] is True


@pytest.mark.parametrize("branch", [None, "dev"])
def test_detached_head(repository: Path, branch: str | None) -> None:
    git(repository, "checkout", "--detach")

    assert source(repository, branch)["branch"] == branch


def test_given_branch_wins_over_head(repository: Path) -> None:
    assert source(repository, "dev")["branch"] == "dev"


def test_folder_without_repository(tmp_path: Path) -> None:
    assert source(tmp_path, "dev") == {"commit": None, "committedAt": None, "branch": None, "dirty": False}


def test_git_not_installed(repository: Path, tmp_path: Path, monkeypatch: pytest.MonkeyPatch) -> None:
    monkeypatch.setenv("PATH", str(tmp_path))

    assert source(repository, None)["commit"] is None
