#!/usr/bin/env python3
"""Обновление производных файлов: образцы min и max, блоки образцов в README, сопоставление схем в IDE.

Запуск: python3 tools/sync.py
Запускается после изменения контрактов или образцов; валидатор проверяет, что всё актуально
(docs/project/contracts/files.md, «Образцы», «README сущности»).
"""  # noqa: EXE001

import sys

from generation import idea
from generation.samples import dumps, generate, render, required_samples
from registry.contracts import CONTRACTS, ROOT, load_registry


def write(path, text):  # noqa: ANN001, ANN201, D103
    if not path.is_file() or path.read_text() != text:
        path.parent.mkdir(exist_ok=True)
        path.write_text(text)
        print(f"обновлён {path.relative_to(ROOT)}")


def main():  # noqa: ANN201, D103
    registry = load_registry()
    for contract in registry:
        for mode in required_samples(contract):
            write(contract.path.parent / "samples" / f"{mode}.json", dumps(generate(registry, contract, mode)))
    write(idea.PATH, idea.json_schemas(registry))

    failed = False
    for readme in sorted(CONTRACTS.glob("*/*/README.md")):
        samples = {f"samples/{path.name}": path.read_text() for path in readme.parent.glob("samples/*.json")}
        text, problems = render(readme.read_text(), samples)
        for problem in problems:
            print(f"{readme.relative_to(ROOT)}: {problem}")
        failed |= bool(problems)
        if not problems:
            write(readme, text)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
