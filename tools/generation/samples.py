"""Образцы: генерация min и max, формат файлов, блоки в README.

Правила — docs/project/contracts/files.md, «Образцы» и «README сущности».

Образец вставляется в README блоком ```json сразу после пометки <!-- sample: samples/<файл>.json -->.
"""

import json
import re
from collections.abc import Mapping
from pathlib import PurePosixPath

from registry.contracts import NAMED, has_default, takes_no_items

# Величины-заглушки примитивных типов без подсказки sample; name — имя ближайшего свойства или варианта
# (docs/project/contracts/files.md, «Образцы»).
PLACEHOLDERS = {
    "string": lambda name: name,
    "boolean": lambda name: True,  # noqa: ARG005
    "integer": lambda name: 1,  # noqa: ARG005
    "float": lambda name: 1,  # noqa: ARG005
    "color": lambda name: "#000000",  # noqa: ARG005
    "payload": lambda name: {"action": name},
}


def dumps(value):  # noqa: ANN001, ANN201
    """Канонический формат файла образца."""
    return json.dumps(value, indent=2, ensure_ascii=False) + "\n"


def required_samples(contract):  # noqa: ANN001, ANN201
    """Образцы, которые генерируются для публичного контракта: min и max у object (у base их нет по типу)."""
    if contract.kind == "public" and contract.type == "object":
        return ("min", "max")
    return ()


def generate(registry, contract, mode):  # noqa: ANN001, ANN201, C901
    """Образец min или max публичного контракта; компонент — объектом с ключом-именем.

    Подсказка sample свойства, варианта или типа подставляется как есть вместо выбора значения.
    """

    def value(kind, name, hint=None, allowed=None):  # noqa: ANN001, ANN202, C901, PLR0911, PLR0912
        if hint is not None:
            return hint
        if kind is None:
            return None  # ссылка не разрешилась: об этом сообщает проверка ссылок
        if isinstance(kind, str):
            return PLACEHOLDERS[kind](name)
        if kind.type == "base":
            # Ссылка на базовую модель — сама реализация в min, если образец — её реализация
            # (docs/project/contracts/files.md, «Образцы»).
            return {root.name: generate(registry, root, "min")[root.name]} if registry.base(root) is kind else None
        if "sample" in kind.data:
            return kind.data["sample"]
        if kind.type in NAMED:
            return PLACEHOLDERS[kind.type](name)
        if kind.type == "object":
            result = {}
            for owner, prop in registry.declared_properties(kind):
                if mode == "min" and (not prop["required"] or has_default(prop)):
                    continue
                if "sample" in prop:
                    result[prop["name"]] = prop["sample"]
                elif prop.get("type") == "array":
                    if takes_no_items(prop):
                        # Уточнение без вариантов: элементов нет, а пустой массив не используется
                        # (docs/project/contracts/format.md, «Запись значений», правило 5).
                        continue
                    items = prop["items"]
                    item = registry.resolve(owner, items["$ref"]) if "$ref" in items else items["type"]
                    result[prop["name"]] = [value(item, prop["name"], allowed=prop.get("variants"))]
                else:
                    target = registry.resolve(owner, prop["$ref"]) if "$ref" in prop else prop["type"]
                    # Уточнение overrides сужает варианты поля базовой модели
                    # (docs/project/contracts/format.md, «Компоненты и базовая модель»).
                    result[prop["name"]] = value(target, prop["name"], allowed=prop.get("variants"))
            return result
        variants = [v for v in registry.variants(kind) if allowed is None or v.name in allowed]
        plain = [v for v in variants if not v.has_data]
        objects = [v for v in variants if v.has_data and not isinstance(v.target, str) and v.target.type == "object"]
        if mode == "min":
            variant = (plain or variants)[0]
        else:
            variant = (objects or [v for v in variants if v.has_data] or variants)[0]
        return (
            variant.name
            if not variant.has_data
            else {variant.name: value(variant.target, variant.name, variant.element.get("sample"))}
        )

    root = contract
    data = value(contract, contract.name)
    return {contract.name: data} if "extends" in contract.data else data


MARKER = re.compile(r"<!-- sample: (samples/[A-Za-z0-9]+\.json) -->")
LINK = re.compile(r"\]\((samples/[^)]+)\)")
GENERATED = ("min", "max")


def render(text: str, samples: Mapping[str, str]) -> tuple[str, list[str]]:  # noqa: C901, PLR0912
    """Заполняет блоки README из образцов.

    Args:
        text: Текст README.
        samples: Путь образца от каталога сущности (`samples/<имя>.json`) → текст файла.

    Returns:
        Текст README с заполненными блоками и ошибки разметки.
    """
    lines = text.split("\n")
    result, problems, i = [], [], 0
    while i < len(lines):
        line = lines[i]
        result.append(line)
        marker = MARKER.fullmatch(line.strip())
        if line.strip() == "```json":
            problems.append(
                f"строка {i + 1}: блок ```json без пометки <!-- sample: … --> "
                "(docs/project/contracts/files.md, «README сущности»)"
            )
        elif marker:
            sample = marker.group(1)
            if PurePosixPath(sample).stem in GENERATED:
                problems.append(
                    f"строка {i + 1}: {marker.group(1)} показывается ссылкой, а не блоком "
                    "(docs/project/contracts/files.md, «README сущности»)"
                )
                if i + 1 < len(lines) and lines[i + 1].strip() == "```json":
                    result.append(lines[i + 1])
                    i += 1
            elif i + 1 >= len(lines) or lines[i + 1].strip() != "```json":
                problems.append(f"строка {i + 1}: после пометки нет блока ```json")
            elif sample not in samples:
                problems.append(f"строка {i + 1}: нет файла {marker.group(1)}")
                result.append(lines[i + 1])
                i += 1
            else:
                end = next((j for j in range(i + 2, len(lines)) if lines[j].strip() == "```"), None)
                if end is None:
                    problems.append(f"строка {i + 2}: блок ```json не закрыт")
                else:
                    result += ["```json", *samples[sample].rstrip("\n").split("\n"), "```"]
                    i = end
        i += 1
    for number, line in enumerate(lines, 1):
        for target in LINK.findall(line):
            if target not in samples:
                problems.append(f"строка {number}: ссылка на несуществующий образец {target}")  # noqa: PERF401
    return "\n".join(result), problems
