"""Чтение репозитория: единственное место валидатора, которое обращается к диску."""

import json
from collections.abc import Iterable, Iterator
from pathlib import Path

from jsonschema import Draft202012Validator
from jsonschema.exceptions import ValidationError, best_match

from generation import idea
from generation.samples import dumps
from registry.contracts import (
    CHECKLIST_FILE,
    ROOT,
    Contract,
    Registry,
    is_contract,
    is_element,
    is_preset,
    is_skipped,
    theme_roles,
)
from validation.problem import Problem
from validation.repo import Json, Repo

CONTRACT_SCHEMA = Path("schemas/contract.schema.json")
CHECKLIST_SCHEMA = Path("schemas/releaseChecklist.schema.json")
PRESET_SCHEMA = Path("schemas/preset.schema.json")
VALUES_SCHEMA = Path("schemas/values.schema.json")
FIGMA_SCHEMA = Path("schemas/figma.schema.json")
ELEMENT_SCHEMA = Path("schemas/element.schema.json")
DOCS_SCHEMA = Path("schemas/docs.schema.json")
IDE_SCHEMAS = idea.PATH.relative_to(ROOT)  # скрытый каталог: в Repo.files его нет


def load(root: Path) -> tuple[Repo, list[Problem]]:
    """Читает репозиторий.

    Args:
        root: Корень репозитория.

    Returns:
        Содержимое и ошибки чтения: битый файл есть в `Repo.files`, но не в содержимом.
    """
    files = frozenset(_files(root, root))
    problems: list[Problem] = []
    data: dict[Path, Json] = {}
    for path in sorted(path for path in files if path.suffix == ".json"):
        try:
            text = (root / path).read_text(encoding="utf-8")
            data[path] = json.loads(text)
        except ValueError as e:
            problems.append(Problem(path, f"некорректный JSON: {e}"))
            continue
        problems += _layout_problems(path, text, data[path])

    contracts = {path: value for path, value in data.items() if is_contract(ROOT / path)}
    valid_contracts = _valid(contracts, CONTRACT_SCHEMA, data, problems)
    checklist = {path: value for path, value in data.items() if path == CHECKLIST_FILE}
    presets = {path: value for path, value in data.items() if is_preset(ROOT / path)}
    values = {path: value for path, value in data.items() if path.name.endswith(".values.json")}
    figma = {path: value for path, value in data.items() if path.name == "figma.json" and path.parts[0] == "contracts"}
    elements = {path: value for path, value in data.items() if is_element(ROOT / path)}
    manifests = {
        path: value for path, value in data.items() if path.name == "docs.json" and path.parts[0] == "contracts"
    }
    valid_checklist = _valid(checklist, CHECKLIST_SCHEMA, data, problems).get(CHECKLIST_FILE)
    valid_presets = _valid(presets, PRESET_SCHEMA, data, problems)
    valid_values = _valid(values, VALUES_SCHEMA, data, problems)
    contracts_found = [Contract(ROOT / path, value) for path, value in valid_contracts.items()]
    repo = Repo(
        files=files,
        json=data,
        registry=Registry(contracts_found, theme_roles(valid_values)),
        checklist=valid_checklist,
        presets=valid_presets,
        values=valid_values,
        figma=_valid(figma, FIGMA_SCHEMA, data, problems),
        elements=_valid(elements, ELEMENT_SCHEMA, data, problems),
        manifests=_valid(manifests, DOCS_SCHEMA, data, problems),
        svg=_texts(root, (path for path in files if path.suffix == ".svg"), problems),
        readmes=_texts(root, (path for path in files if path.name == "README.md"), problems),
        ide_schemas=(root / IDE_SCHEMAS).read_text(encoding="utf-8") if (root / IDE_SCHEMAS).is_file() else "",
    )
    return repo, problems


def structure_problems(path: Path, value: Json, schema: Json) -> Iterator[Problem]:
    """Сверяет содержимое файла со схемой.

    Args:
        path: Путь к файлу от корня репозитория.
        value: Содержимое файла.
        schema: Схема JSON.

    Yields:
        Ошибки структуры по порядку мест в файле.
    """
    found = Draft202012Validator(schema).iter_errors(value)
    for error in sorted(found, key=lambda e: [str(part) for part in e.path]):
        cause = best_match(error.context) if error.context else error
        place = "/".join(str(part) for part in cause.absolute_path) or "корень"
        yield Problem(path, f"{place}: {_reason(cause)}")


def _files(folder: Path, root: Path) -> Iterator[Path]:
    for item in folder.iterdir():
        path = item.relative_to(root)
        if is_skipped(ROOT / path):
            continue
        if item.is_dir():
            yield from _files(item, root)
        else:
            yield path


def _texts(root: Path, paths: Iterable[Path], problems: list[Problem]) -> dict[Path, str]:
    texts = {}
    for path in sorted(paths):
        try:
            texts[path] = (root / path).read_text(encoding="utf-8")
        except UnicodeDecodeError as e:
            problems.append(Problem(path, f"файл не в UTF-8: {e}"))
    return texts


def _layout_problems(path: Path, text: str, value: Json) -> Iterator[Problem]:
    expected = dumps(value)
    if text == expected:
        return
    actual_lines, expected_lines = text.splitlines(keepends=True), expected.splitlines(keepends=True)
    pairs = enumerate(zip(actual_lines, expected_lines, strict=False), start=1)
    line = next((number for number, (actual, wanted) in pairs if actual != wanted), len(expected_lines) + 1)
    yield Problem(
        path,
        'раскладка не по JSON-FMT-1 — json.dumps(data, ensure_ascii=False, indent=2) + "\\n"',
        line=min(line, len(actual_lines)),
    )


def _valid(
    values: dict[Path, Json], schema_path: Path, data: dict[Path, Json], problems: list[Problem]
) -> dict[Path, Json]:
    if schema_path not in data:
        problems.append(Problem(schema_path, "нет схемы или она не разобралась: файлы по ней не проверены"))
        return {}
    valid = {}
    for path, value in values.items():
        found = list(structure_problems(path, value, data[schema_path]))
        problems += found
        if not found:
            valid[path] = value
    return valid


def _reason(error: ValidationError) -> str:
    if error.validator == "not" and "required" in error.validator_value:
        return f"поле «{error.validator_value['required'][0]}» здесь не допускается"
    return error.message
