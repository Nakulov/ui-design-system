import json
import subprocess
import sys
from pathlib import Path

import pytest

import bundle
from validation.problem import Problem
from validation.repo import Repo

EMPTY = {
    key: {}
    for key in (
        "contracts",
        "values",
        "figma",
        "samples",
        "screens",
        "presets",
        "icons",
        "texts",
        "documentation",
        "manifests",
    )
}


@pytest.fixture
def bundle_root(tmp_path: Path, monkeypatch: pytest.MonkeyPatch) -> Path:
    """Корень пустого репозитория, который проходит проверку."""
    checked = subprocess.CompletedProcess([], 0, stdout="Ошибок нет\n")
    monkeypatch.setattr(sys, "argv", ["bundle.py"])
    monkeypatch.setattr(bundle, "ROOT", tmp_path)
    monkeypatch.setattr(bundle, "validate", lambda: checked)
    monkeypatch.setattr(bundle, "load", lambda _root: (Repo(), []))
    monkeypatch.setattr(bundle, "source", lambda _root, branch: {"branch": branch})
    monkeypatch.setattr(bundle, "collect", lambda _repo, source: EMPTY | {"source": source})
    return tmp_path


def test_bundle_written(bundle_root: Path, monkeypatch: pytest.MonkeyPatch, capsys: pytest.CaptureFixture[str]) -> None:
    monkeypatch.setattr(sys, "argv", ["bundle.py", "--branch", "dev"])

    assert bundle.main() == 0

    text = (bundle_root / "build/bundle.json").read_text(encoding="utf-8")
    assert text == json.dumps(EMPTY | {"source": {"branch": "dev"}}, ensure_ascii=False, indent=2) + "\n"
    assert capsys.readouterr().out == (
        "Набор собран: build/bundle.json (contracts: 0, values: 0, figma: 0, samples: 0, screens: 0, presets: 0, "
        "icons: 0, texts: 0, documentation: 0, manifests: 0)\n"
    )


def test_steps_receive_each_other_results(bundle_root: Path, monkeypatch: pytest.MonkeyPatch) -> None:
    repo = Repo()
    calls: dict[str, object] = {}

    def load(root: Path) -> tuple[Repo, list[Problem]]:
        calls["load"] = root
        return repo, []

    def source(root: Path, branch: str | None) -> dict[str, str | None]:
        calls["source"] = (root, branch)
        return {"branch": branch}

    def collect(given: Repo, origin: dict[str, str | None]) -> dict[str, object]:
        calls["collect repo"] = given
        calls["collect source"] = origin
        return EMPTY | {"source": origin}

    def dangling(given: dict[str, object]) -> list[str]:
        calls["dangling"] = given
        return []

    for function in (load, source, collect, dangling):
        monkeypatch.setattr(bundle, function.__name__, function)
    monkeypatch.setattr(sys, "argv", ["bundle.py", "--branch", "dev"])

    assert bundle.main() == 0

    assert calls["load"] == bundle_root
    assert calls["source"] == (bundle_root, "dev")
    assert calls["collect repo"] is repo
    assert calls["collect source"] == {"branch": "dev"}
    assert calls["dangling"] == EMPTY | {"source": {"branch": "dev"}}


def test_bundle_written_outside_repository(
    bundle_root: Path, monkeypatch: pytest.MonkeyPatch, capsys: pytest.CaptureFixture[str]
) -> None:
    out = bundle_root.parent / f"{bundle_root.name}-out" / "bundle.json"
    monkeypatch.setattr(sys, "argv", ["bundle.py", "--out", str(out)])

    assert bundle.main() == 0
    assert out.is_file()
    assert capsys.readouterr().out.startswith(f"Набор собран: {out} (")


@pytest.mark.parametrize(
    ("failed", "output"),
    [
        (
            {"validate": subprocess.CompletedProcess([], 1, stdout="a.json: нет поля\nОшибок: 1\n")},
            "a.json: нет поля\nОшибок: 1\nНабор не собран: репозиторий не проходит проверку\n",
        ),
        (
            {"load": (Repo(), [Problem(Path("a.json"), "некорректный JSON")])},
            "a.json: некорректный JSON\nНабор не собран: репозиторий не проходит проверку\n",
        ),
        (
            {"dangling": ["figma: lost — нет контракта"]},
            "figma: lost — нет контракта\nНабор не собран: ссылки не разрешились\n",
        ),
    ],
)
def test_bundle_refused(
    failed: dict[str, object],
    output: str,
    bundle_root: Path,
    monkeypatch: pytest.MonkeyPatch,
    capsys: pytest.CaptureFixture[str],
) -> None:
    for name, result in failed.items():
        monkeypatch.setattr(bundle, name, lambda *_args, result=result: result)

    assert bundle.main() == 1
    assert capsys.readouterr().out == output
    assert not (bundle_root / "build").exists()


def test_validate_runs_script(monkeypatch: pytest.MonkeyPatch) -> None:
    commands = []
    monkeypatch.setattr(subprocess, "run", lambda command, **_options: commands.append(command))

    bundle.validate()

    assert commands == [[sys.executable, str(bundle.ROOT / "tools/validate.py")]]
