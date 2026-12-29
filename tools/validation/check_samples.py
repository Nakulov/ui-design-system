"""Проверки образцов и демо-экранов (docs/project/contracts/files.md, «Образцы»)."""

from collections.abc import Iterator
from pathlib import Path

from generation.samples import dumps, generate, required_samples
from registry.contracts import COMPONENT, LOWER_CAMEL, ROOT, SCREENS, Contract, Registry, has_default, takes_no_items
from validation.problem import Problem
from validation.repo import Json, Repo, contract_path
from validation.stale import stale

SCREENS_DIR = SCREENS.relative_to(ROOT)


def check_samples(repo: Repo) -> Iterator[Problem]:
    """Проверяет образцы публичных контрактов: min и max совпадают с генератором, значения верны.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки образцов.
    """
    for contract in repo.registry:
        if contract.kind != "public":
            continue
        folder = contract_path(contract).parent / "samples"
        generated = required_samples(contract)
        modes = {name: mode for mode, name in generated.items()}
        for mode, name in generated.items():
            yield from _generated_problems(repo, contract, folder / name, mode)
        for path in _samples(repo, folder):
            if path in repo.json:
                for message in _value_messages(repo.registry, contract, modes.get(path.name), repo.json[path]):
                    yield Problem(path, message)


def check_screens(repo: Repo) -> Iterator[Problem]:
    """Проверяет демо-экраны: модель с корнем-компонентом (docs/project/architecture/bundle.md, «Демо-экраны»).

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки экранов.
    """
    roots = {c.name for c in repo.registry if c.kind == "public" and c.layer == "components"}
    for path in sorted(path for path in repo.files if path.is_relative_to(SCREENS_DIR)):
        if path.parent != SCREENS_DIR or path.suffix != ".json":
            yield Problem(path, "в screens/ только файлы <имя>.json")
            continue
        if not LOWER_CAMEL.fullmatch(path.stem):
            yield Problem(path, "имя экрана не в lowerCamelCase")
        if path not in repo.json:
            continue
        value = repo.json[path]
        if not (isinstance(value, dict) and len(value) == 1 and next(iter(value)) in roots):
            yield Problem(path, f"экран записывается объектом с одним ключом — компонентом: {', '.join(sorted(roots))}")
        elif COMPONENT in repo.registry.by_id:
            for message in repo.registry.model_errors(value, repo.registry.by_id[COMPONENT], "модель"):
                yield Problem(path, message)


def _samples(repo: Repo, folder: Path) -> list[Path]:
    return sorted(path for path in repo.files if path.parent == folder and path.suffix == ".json")


def _generated_problems(repo: Repo, contract: Contract, path: Path, mode: str) -> Iterator[Problem]:
    if path not in repo.files:
        yield Problem(path, "нет образца: python3 tools/sync.py")
    elif path in repo.json:
        actual, expected = dumps(repo.json[path]), dumps(generate(repo.registry, contract, mode))
        if actual != expected:
            yield stale(path, actual, expected, "образец устарел: python3 tools/sync.py")


def _value_messages(registry: Registry, contract: Contract, mode: str | None, value: Json) -> Iterator[str]:
    kind = registry.base(contract) or contract
    if kind is not contract and not (isinstance(value, dict) and list(value) == [contract.name]):
        yield f"образец компонента записывается объектом с ключом «{contract.name}»"
        return
    yield from registry.model_errors(value, kind, "модель")
    for owner, node, at in registry.objects(value, kind, "модель"):
        properties = registry.properties(owner)
        optional = [p["name"] for p in properties if (not p["required"] or has_default(p)) and p["name"] in node]
        missing = [p["name"] for p in properties if p["name"] not in node and not takes_no_items(p)]
        if mode == "min" and optional:
            yield f"{at}: в min только обязательные свойства без default и defaultsTo, лишние: {', '.join(optional)}"
        if mode == "max" and missing:
            yield f"{at}: в max все свойства, нет: {', '.join(missing)}"
