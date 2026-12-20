#!/usr/bin/env python3
"""Сборка набора данных плагина Figma (docs/project/architecture/bundle.md).

Запуск: python3 tools/bundle.py [--out <файл>] [--branch <ветка>]
Сначала выполняются проверки tools/validate.py; при ошибках набор не собирается.
По умолчанию набор записывается в build/bundle.json. --branch задаёт ветку источника при detached HEAD (CI).
Выход 1 при ошибках.
"""  # noqa: EXE001

import argparse
import json
import subprocess
import sys
from pathlib import Path

from bundling.collect import collect
from bundling.dangling import dangling
from bundling.source import source
from registry.contracts import ROOT
from validation.load import load

COUNTED = (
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
NOT_VALID = "Набор не собран: репозиторий не проходит проверку"


def validate() -> subprocess.CompletedProcess[str]:
    """Запускает tools/validate.py отдельным процессом.

    Returns:
        Код выхода и отчёт проверки.
    """
    command = [sys.executable, str(ROOT / "tools" / "validate.py")]
    return subprocess.run(command, capture_output=True, text=True, check=False)


def main() -> int:
    """Собирает набор и записывает его в файл.

    Returns:
        Код выхода: 1, если набор не собран.
    """
    parser = argparse.ArgumentParser(description=(__doc__ or "").splitlines()[0])
    parser.add_argument("--out", type=Path, default=ROOT / "build" / "bundle.json", help="файл набора")
    parser.add_argument("--branch", help="ветка источника, если HEAD отсоединён (CI)")
    args = parser.parse_args()

    check = validate()
    if check.returncode != 0:
        print(check.stdout, end="")
        print(NOT_VALID)
        return 1
    repo, problems = load(ROOT)
    if problems:
        print(*problems, NOT_VALID, sep="\n")
        return 1
    bundle = collect(repo, source(ROOT, args.branch))
    lost = list(dangling(bundle))
    if lost:
        print(*lost, "Набор не собран: ссылки не разрешились", sep="\n")
        return 1

    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(bundle, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    shown = args.out.relative_to(ROOT) if args.out.is_relative_to(ROOT) else args.out
    print(f"Набор собран: {shown} ({', '.join(f'{key}: {len(bundle[key])}' for key in COUNTED)})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
