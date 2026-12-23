"""Проверки образцов, их показа в README и демо-экранов (docs/project/contracts/files.md, «Образцы»)."""

from collections.abc import Iterator
from pathlib import Path

from generation.samples import dumps, generate, render, required_samples
from registry.contracts import COMPONENT, LOWER_CAMEL, ROOT, SCREENS, Contract, Registry, has_default, takes_no_items
from validation.check_readmes import is_old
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
        for name in required_samples(contract):
            yield from _generated_problems(repo, contract, folder / f"{name}.json")
        for path in _samples(repo, folder):
            if not LOWER_CAMEL.fullmatch(path.stem):
                yield Problem(path, "имя образца не в lowerCamelCase")
            if path in repo.json:
                for message in _value_messages(repo.registry, contract, path.stem, repo.json[path]):
                    yield Problem(path, message)


def check_sample_blocks(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что README ссылается на min и max, а блоки образцов совпадают с файлами.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки разметки и устаревшие README.
    """
    for contract in repo.registry:
        readme = contract_path(contract).with_name("README.md")
        if contract.kind != "public" or not is_old(repo.readmes.get(readme, "")):
            continue
        text = repo.readmes[readme]
        for name in required_samples(contract):
            if f"](samples/{name}.json)" not in text:
                yield Problem(
                    readme, f"нет ссылки на samples/{name}.json (docs/project/contracts/files.md, «README сущности»)"
                )
        paths = _samples(repo, readme.parent / "samples")
        if any(path not in repo.json for path in paths):  # о битом образце сообщает загрузка
            continue
        expected, problems = render(text, {f"samples/{path.name}": dumps(repo.json[path]) for path in paths})
        for problem in problems:
            yield Problem(readme, problem)
        if not problems and text != expected:
            yield stale(readme, text, expected, "блок образца не совпадает с файлом: python3 tools/sync.py")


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


def _generated_problems(repo: Repo, contract: Contract, path: Path) -> Iterator[Problem]:
    if path not in repo.files:
        yield Problem(path, "нет образца: python3 tools/sync.py")
    elif path in repo.json:
        actual, expected = dumps(repo.json[path]), dumps(generate(repo.registry, contract, path.stem))
        if actual != expected:
            yield stale(path, actual, expected, "образец устарел: python3 tools/sync.py")


def _value_messages(registry: Registry, contract: Contract, name: str, value: Json) -> Iterator[str]:
    kind = registry.base(contract) or contract
    if kind is not contract and not (isinstance(value, dict) and list(value) == [contract.name]):
        yield f"образец компонента записывается объектом с ключом «{contract.name}»"
        return
    yield from registry.model_errors(value, kind, "модель")
    for owner, node, at in registry.objects(value, kind, "модель"):
        properties = registry.properties(owner)
        optional = [p["name"] for p in properties if (not p["required"] or has_default(p)) and p["name"] in node]
        missing = [p["name"] for p in properties if p["name"] not in node and not takes_no_items(p)]
        if name == "min" and optional:
            yield f"{at}: в min только обязательные свойства без default и defaultsTo, лишние: {', '.join(optional)}"
        if name == "max" and missing:
            yield f"{at}: в max все свойства, нет: {', '.join(missing)}"
