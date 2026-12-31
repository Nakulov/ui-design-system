#!/usr/bin/env python3
"""Проверка модели по контрактам (docs/project/contracts/format.md, «Запись значений»).

Запуск: python3 tools/validate_model.py <файл> [--contract <идентификатор контракта>]
По умолчанию корень модели — компонент: объект с одним ключом — именем компонента.
Идентификатор контракта — путь файла от contracts/ без .json, например core/layout/Layout.
Выход 1, если найдены ошибки.
"""  # noqa: EXE001

import argparse
import json
import sys

from registry.contracts import COMPONENT, load_registry


def main():  # noqa: ANN201, D103
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("file", help="JSON-файл модели")
    parser.add_argument("--contract", default=COMPONENT, help=f"контракт корня модели (по умолчанию {COMPONENT})")
    args = parser.parse_args()

    registry = load_registry()
    contract = registry.by_id.get(args.contract)
    if contract is None:
        sys.exit(f"нет контракта {args.contract}")
    try:
        with open(args.file) as f:  # noqa: PTH123
            value = json.load(f)
    except (OSError, json.JSONDecodeError) as e:
        sys.exit(f"{args.file}: {e}")

    problems = list(registry.model_errors(value, contract, "модель"))
    for problem in problems:
        print(problem)
    print(f"Ошибок: {len(problems)}" if problems else "Ошибок нет")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
