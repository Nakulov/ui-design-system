#!/usr/bin/env python3
"""Запись описаний пресетов figma/presets/<Имя>.json (docs/project/figma/presets.md, «Описание пресета»).

Запуск: python3 tools/presets.py
Описания строит генератор tools/generation/presets.py.
"""  # noqa: EXE001 запускается как python3 tools/presets.py

import sys

from generation.presets import generate
from registry.contracts import PRESETS


def main() -> int:
    """Записывает описания, которые отличаются от вывода генератора.

    Returns:
        Код выхода: всегда 0.
    """
    PRESETS.mkdir(parents=True, exist_ok=True)
    for path, text in generate().items():
        if not path.exists() or path.read_text() != text:
            path.write_text(text)
            print(f"Записано: {path.relative_to(PRESETS.parent.parent)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
