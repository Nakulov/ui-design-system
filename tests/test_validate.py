import importlib
import sys
from pathlib import Path

import pytest

import validate

VALIDATION = Path(validate.__file__).parent / "validation"


def test_every_check_is_registered() -> None:
    modules = [importlib.import_module(f"validation.{path.stem}") for path in VALIDATION.glob("check_*.py")]
    checks = {
        value
        for module in modules
        for name, value in vars(module).items()
        if name.startswith("check_") and value.__module__ == module.__name__
    }

    assert checks == set(validate.CHECKS)
    assert len(validate.CHECKS) == len(checks)


def test_load_and_check_problems_in_one_report(root: Path) -> None:
    (root / "figma").mkdir()
    (root / "figma/releaseChecklist.json").write_text("{", encoding="utf-8")

    lines = validate.report(root)

    assert lines[0].startswith("figma/releaseChecklist.json: некорректный JSON")
    assert "figma/presets/Button.json: нет описания с генератором: запусти python3 tools/presets.py" in lines


@pytest.mark.parametrize(
    ("lines", "code", "output"), [([], 0, "Ошибок нет\n"), (["a.json: нет поля"], 1, "a.json: нет поля\nОшибок: 1\n")]
)
def test_exit_code(
    lines: list[str], code: int, output: str, monkeypatch: pytest.MonkeyPatch, capsys: pytest.CaptureFixture[str]
) -> None:
    monkeypatch.setattr(sys, "argv", ["validate.py"])
    monkeypatch.setattr(validate, "report", lambda _root: lines)

    assert validate.main() == code
    assert capsys.readouterr().out == output
