#!/usr/bin/env python3
"""Проверка контрактов, файлов значений и данных Figma.

Запуск: python3 tools/validate.py
Выход 1, если найдены ошибки. Зависимости: pip install -r tools/requirements.txt.
"""  # noqa: EXE001

import argparse
import sys
from pathlib import Path

try:
    import jsonschema  # noqa: F401 проверка, что зависимости установлены
    import markdown_it  # noqa: F401 проверка, что зависимости установлены
except ImportError as e:
    sys.exit(f"Нет пакета {e.name}: python3 -m pip install -r tools/requirements.txt")

from registry.contracts import ROOT
from validation.check_contracts import (
    check_contract_names,
    check_contracts,
    check_reference_cycles,
    check_refs,
    check_variant_descriptions,
)
from validation.check_documentation import check_elements, check_manifests, check_previews, check_unused_demos
from validation.check_figma import check_figma_components, check_figma_foundation, check_unrepresentable
from validation.check_layout import check_contract_folders, check_entities, check_ide_schemas, check_theme_names
from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
from validation.check_readmes import check_readmes
from validation.check_releases import check_checklist, check_release_versions
from validation.check_samples import check_samples, check_screens
from validation.check_values import check_themes, check_values
from validation.load import load

# Все проверки tools/validation/: проверку, забытую здесь, находит tests/test_validate.py.
CHECKS = (
    check_contract_folders,
    check_entities,
    check_readmes,
    check_theme_names,
    check_ide_schemas,
    check_refs,
    check_reference_cycles,
    check_contracts,
    check_contract_names,
    check_variant_descriptions,
    check_release_versions,
    check_checklist,
    check_values,
    check_themes,
    check_samples,
    check_screens,
    check_preset_files,
    check_presets,
    check_preset_cycles,
    check_unrepresentable,
    check_figma_foundation,
    check_figma_components,
    check_elements,
    check_previews,
    check_manifests,
    check_unused_demos,
)


def report(root: Path) -> list[str]:
    """Проверяет репозиторий.

    Args:
        root: Корень репозитория.

    Returns:
        Строки ошибок без повторов: сначала ошибки чтения, затем проверок.
    """
    repo, problems = load(root)
    problems += [problem for check in CHECKS for problem in check(repo)]
    return list(dict.fromkeys(str(problem) for problem in problems))


def main() -> int:
    """Печатает ошибки репозитория.

    Returns:
        Код выхода: 1, если ошибки есть.
    """
    argparse.ArgumentParser(description=(__doc__ or "").splitlines()[0]).parse_args()
    lines = report(ROOT)
    for line in lines:
        print(line)
    print(f"Ошибок: {len(lines)}" if lines else "Ошибок нет")
    return 1 if lines else 0


if __name__ == "__main__":
    sys.exit(main())
