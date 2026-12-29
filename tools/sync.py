#!/usr/bin/env python3
"""Обновление производных файлов: образцы min и max, сопоставление схем в IDE.

Запуск: python3 tools/sync.py
Запускается после изменения контрактов или образцов; валидатор проверяет, что всё актуально
(docs/project/contracts/files.md, «Образцы»).
"""  # noqa: EXE001

from generation import idea
from generation.samples import dumps, generate, required_samples
from registry.contracts import ROOT, load_registry


def write(path, text):  # noqa: ANN001, ANN201, D103
    if not path.is_file() or path.read_text() != text:
        path.parent.mkdir(exist_ok=True)
        path.write_text(text)
        print(f"обновлён {path.relative_to(ROOT)}")


def main():  # noqa: ANN201, D103
    registry = load_registry()
    for contract in registry:
        for mode, name in required_samples(contract).items():
            write(contract.path.parent / "samples" / name, dumps(generate(registry, contract, mode)))
    write(idea.PATH, idea.json_schemas(registry))


if __name__ == "__main__":
    main()
