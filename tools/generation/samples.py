"""Образцы: генерация min и max, формат файлов (docs/project/contracts/files.md, «Образцы»)."""

import json
from pathlib import Path

from registry.contracts import NAMED, Contract, has_default, takes_no_items

# Окончание имени сгенерированного образца по режиму генерации (docs/project/contracts/layout.md, CTR-LAYOUT-3).
GENERATED = {"min": "SampleMin", "max": "SampleMax"}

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


def required_samples(contract: Contract) -> dict[str, str]:
    """Возвращает сгенерированные образцы публичного контракта.

    У object — min и max, у base их нет по типу. Имя файла — имя главного контракта и окончание режима
    (docs/project/contracts/layout.md, CTR-LAYOUT-3).

    Args:
        contract: Контракт реестра.

    Returns:
        Режим генерации → имя файла в samples/, например {"min": "BadgeSampleMin.json"}; пусто, если образцы
        не генерируются.
    """
    if contract.kind == "public" and contract.type == "object":
        return {mode: f"{contract.name}{ending}.json" for mode, ending in GENERATED.items()}
    return {}


def is_generated(path: Path) -> bool:
    """Проверяет, сгенерирован ли образец: имя кончается на SampleMin или SampleMax.

    Окончание однозначно: имя именованного образца кончается на Sample (docs/project/contracts/layout.md,
    CTR-LAYOUT-3).

    Args:
        path: Путь файла образца.

    Returns:
        True, если образец пишет sync.py.
    """
    return path.stem.endswith(tuple(GENERATED.values()))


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
