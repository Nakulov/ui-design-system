import importlib
from pathlib import Path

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
