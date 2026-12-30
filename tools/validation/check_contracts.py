"""Проверки контрактов: ссылки, типы свойств, варианты, компоненты (docs/project/contracts/format.md)."""

import re
from collections import Counter
from collections.abc import Iterator
from pathlib import Path

from registry.contracts import (
    APPEARANCE,
    NUMBERS,
    PRIMITIVES,
    ROOT,
    Contract,
    Registry,
    id_path,
    is_element,
    is_preset,
    is_sample,
    is_screen,
    ref_id,
)
from validation.problem import Problem
from validation.repeats import cycles, duplicates
from validation.repo import Json, Repo, contract_path

# Ссылка: имя контракта в своей сущности или теме либо идентификатор — путь файла от contracts/ без `.json`
# (docs/project/contracts/format.md, «Ссылки на другие контракты»).
REF = re.compile(r"([a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/([a-z][A-Za-z0-9]*/)*)?[A-Z][A-Za-z0-9]*")
BOUNDS = "(docs/project/contracts/format.md, «Границы чисел»)"
SCALES = "(docs/project/contracts/format.md, «Перечисления»)"
ROLES = "(docs/project/contracts/format.md, «Открытые шкалы»)"
COMPOSITION = "(docs/project/contracts/format.md, «Композиция типов»)"
COMPONENTS = "(docs/project/contracts/format.md, «Компоненты и базовая модель»)"


def check_refs(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что ссылки `$ref` и `extends` записаны верно и ведут на существующий контракт.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки ссылок.
    """
    for path, key, ref in _refs(repo):
        if not REF.fullmatch(ref):
            yield Problem(
                path,
                f"{key} «{ref}»: имя контракта или идентификатор — путь файла от contracts/ без .json "
                "(docs/project/contracts/format.md, «Ссылки на другие контракты»)",
            )
        elif id_path(ref_id(ROOT / path, ref, repo.files), repo.files) is None:
            yield Problem(path, f"{key} «{ref}»: контракт не найден")


def check_reference_cycles(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что цикл ссылок контрактов проходит через базовую модель; `extends` ссылкой не считается.

    Args:
        repo: Содержимое репозитория.

    Yields:
        По ошибке на цикл без базовой модели.
    """
    graph = {}
    for contract in repo.registry:
        if contract.type != "base":
            refs = [prop.get("$ref") or prop.get("items", {}).get("$ref") for prop in _properties(contract)]
            refs += [element.get("$ref") for element in contract.data.get("oneOf", [])]
            targets = [repo.registry.resolve(contract, ref) for ref in refs]
            graph[contract.id] = {target.id for target in targets if target and target.type != "base"}
    for cycle in cycles(graph):
        yield Problem(
            contract_path(repo.registry.by_id[cycle[0]]),
            f"цикл ссылок без базовой модели: {' → '.join(cycle)} "
            "(docs/project/contracts/format.md, «Ссылки на другие контракты»)",
        )


def check_contracts(repo: Repo) -> Iterator[Problem]:
    """Проверяет каждый контракт: имя, использование, свойства, варианты, подсказки `sample` и правила компонента.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки контрактов.
    """
    referenced = {ref_id(ROOT / path, ref, repo.files) for path, _, ref in _refs(repo) if REF.fullmatch(ref)}
    for contract in repo.registry:
        if contract.name != contract.path.stem:
            yield Problem(contract_path(contract), f"name «{contract.name}» не совпадает с именем файла")
        if contract.kind == "helper" and contract.id not in referenced:
            yield Problem(contract_path(contract), "вспомогательное определение, на которое никто не ссылается")
        for message in (
            *_bound_messages(contract.data),
            *_scale_messages(repo.registry, contract),
            *_property_messages(repo.registry, contract),
            *_variant_messages(repo.registry, contract),
            *_open_messages(repo.registry, contract),
            *_shared_value_messages(repo.registry, contract),
            *_hint_messages(repo.registry, contract),
            *_component_messages(repo.registry, contract),
        ):
            yield Problem(contract_path(contract), message)


def check_contract_names(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что имена контрактов уникальны во всём contracts/: имя контракта — имя класса.

    Args:
        repo: Содержимое репозитория.

    Yields:
        По ошибке на каждый контракт с повторяющимся именем.
    """
    contracts = [contract for contract in repo.registry if contract.entity is not None]
    for name in duplicates(contract.name for contract in contracts):
        paths = [contract_path(contract) for contract in contracts if contract.name == name]
        for path in paths:
            others = ", ".join(other.as_posix() for other in paths if other != path)
            yield Problem(
                path, f"имя «{name}» уже есть: {others} (docs/project/contracts/files.md, «Структура каталогов»)"
            )


def check_variant_descriptions(repo: Repo) -> Iterator[Problem]:
    """Проверяет `description` элементов `oneOf`: есть, если вариант не описан своим объектом или перечислением.

    Args:
        repo: Содержимое репозитория.

    Yields:
        По ошибке на элемент с лишним `description` или без нужного.
    """
    registry = repo.registry
    elements = [(contract, element) for contract in registry for element in contract.data.get("oneOf", [])]
    targets = [registry.resolve(contract, element.get("$ref")) for contract, element in elements]
    uses = Counter(target.id for target in targets if target is not None)
    for (contract, element), target in zip(elements, targets, strict=True):
        if "$ref" in element and target is None:
            continue
        described = target is not None and (
            element.get("inline") or (target.type == "object" and target.kind == "helper" and uses[target.id] == 1)
        )
        name = element.get("name") or element["$ref"]
        if described and "description" in element:
            yield Problem(
                contract_path(contract),
                f"«{name}»: description не указывается — вариант описывает {target.name} {COMPOSITION}",
            )
        if not described and "description" not in element:
            yield Problem(contract_path(contract), f"«{name}»: нет description — вариант ничем не описан {COMPOSITION}")


def _refs(repo: Repo) -> Iterator[tuple[Path, str, str]]:
    for path, data in repo.json.items():
        file = ROOT / path
        if path.name.endswith(".schema.json") or any(
            skipped(file) for skipped in (is_sample, is_screen, is_element, is_preset)
        ):
            continue
        for node in _walk(data):
            for key in ("$ref", "extends"):
                if isinstance(node.get(key), str):
                    yield path, key, node[key]


def _walk(node: Json) -> Iterator[dict[str, Json]]:
    if isinstance(node, dict):
        yield node
        for value in node.values():
            yield from _walk(value)
    elif isinstance(node, list):
        for value in node:
            yield from _walk(value)


def _properties(contract: Contract) -> list[dict[str, Json]]:
    return contract.data.get("properties", [])


def _property_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    for prop in _properties(contract):
        if prop.get("uniqueVariants"):
            target = registry.resolve(contract, prop["items"].get("$ref"))
            if target is None or target.type != "oneOf":
                yield (
                    f"«{prop['name']}»: uniqueVariants только у массива элементов oneOf "
                    "(docs/project/contracts/format.md, «Массивы»)"
                )
        if "defaultsTo" in prop:
            yield from _defaults_to_messages(registry, contract, prop)
        if "default" in prop:
            yield from _default_messages(registry, contract, prop)
        yield from _bound_messages(prop)
        if "notLessThan" in prop:
            yield from _not_less_than_messages(registry, contract, prop)
    for name in duplicates(prop["name"] for prop in registry.properties(contract)):
        yield f"свойство «{name}» встречается больше одного раза (с учётом свойств базовой модели)"


def _defaults_to_messages(registry: Registry, contract: Contract, prop: dict[str, Json]) -> Iterator[str]:
    where = "(docs/project/contracts/format.md, «Свойства»)"
    other = next((item for item in _properties(contract) if item["name"] == prop["defaultsTo"]), None)
    if other is None or other is prop:
        yield f"«{prop['name']}»: defaultsTo — соседнее свойство этого объекта {where}"
    elif not other["required"]:
        yield f"«{prop['name']}»: defaultsTo ссылается только на обязательное свойство {where}"
    elif "defaultsTo" in other:
        yield f"«{prop['name']}»: defaultsTo ссылается на «{other['name']}» с defaultsTo — цепочек нет {where}"
    elif _kind(registry, contract, prop) != _kind(registry, contract, other):
        yield (
            f"«{prop['name']}»: тип не совпадает с типом «{other['name']}» "
            "(defaultsTo, docs/project/contracts/format.md, «Свойства»)"
        )


def _kind(registry: Registry, contract: Contract, prop: dict[str, Json]) -> tuple:
    return prop.get("type"), prop.get("items"), registry.resolve(contract, prop.get("$ref"))


def _default_messages(registry: Registry, contract: Contract, prop: dict[str, Json]) -> Iterator[str]:
    target = registry.resolve(contract, prop.get("$ref"))
    if prop.get("type") in ("array", "payload") or (target is not None and target.type == "base"):
        yield (
            f"«{prop['name']}»: default не указывается у array, ссылки на base и payload "
            "(docs/project/contracts/format.md, «Свойства»)"
        )
    elif target is not None and target.type == "role":
        yield f"«{prop['name']}»: default не указывается у ссылки на открытую шкалу: имена ролей задаёт продукт {ROLES}"
    else:
        yield from registry.property_value_errors(contract, prop, prop["default"], f"«{prop['name']}».default")


def _bound_messages(item: dict[str, Json]) -> Iterator[str]:
    """Границы свойства, элемента `oneOf` или именованного типа записаны по его типу, нижняя — не больше верхней."""
    bounds = {key: item[key] for key in ("min", "exclusiveMin", "max") if key in item}
    if item.get("type") == "integer":
        for bound in bounds.values():
            if not PRIMITIVES["integer"](bound):
                yield f"«{item['name']}»: граница {bound} — не integer {BOUNDS}"
    if "max" not in bounds:
        return
    if "min" in bounds and bounds["min"] > bounds["max"]:
        yield f"«{item['name']}»: min {bounds['min']} больше max {bounds['max']} {BOUNDS}"
    if "exclusiveMin" in bounds and bounds["exclusiveMin"] >= bounds["max"]:
        yield f"«{item['name']}»: exclusiveMin {bounds['exclusiveMin']} не меньше max {bounds['max']} {BOUNDS}"


def _scale_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    """`valueType` шкалы — примитив или object; величины значений закрытой шкалы записаны по нему."""
    if "valueType" not in contract.data:
        return
    kind = registry.value_type(contract)
    if kind is None:
        return
    if isinstance(kind, Contract) and kind.type != "object":
        yield f"valueType ссылается на {kind.name} типа {kind.type}, а не object {SCALES}"
        return
    for item in contract.data.get("values", []):
        errors = list(registry.checked_errors(item["value"], kind, {}, f"«{item['name']}».value"))
        yield from errors or _role_messages(registry, kind, item)


def _role_messages(registry: Registry, kind: str | Contract, item: dict[str, Json]) -> Iterator[str]:
    """Цвет в величине шкалы — пара `custom`: стиль эффекта Figma строится по цвету, а не по переменной роли."""
    for name in sorted(registry.color_fields(kind)):
        if isinstance(item["value"].get(name), str):
            yield (
                f"«{item['name']}».value.{name}: роль цвета в величине закрытой шкалы не допускается — "
                f"только custom {SCALES}"
            )


def _not_less_than_messages(registry: Registry, contract: Contract, prop: dict[str, Json]) -> Iterator[str]:
    other = next((item for item in _properties(contract) if item["name"] == prop["notLessThan"]), None)
    if other is None or other is prop or not _has_number(registry, contract, other):
        yield f"«{prop['name']}»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}"
    if not _has_number(registry, contract, prop):
        yield f"«{prop['name']}»: notLessThan только у числа или oneOf с числовым вариантом {BOUNDS}"


def _has_number(registry: Registry, contract: Contract, prop: dict[str, Json]) -> bool:
    """Свойство — число или `oneOf` с вариантом, который несёт число (format.md, «Границы чисел»)."""
    kind = registry.primitive(contract, prop)
    if isinstance(kind, Contract):
        return kind.type == "oneOf" and any(registry.carries_number(variant) for variant in registry.variants(kind))
    return kind in NUMBERS


def _variant_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    for element in contract.data.get("oneOf", []):
        target = registry.resolve(contract, element.get("$ref"))
        if element.get("inline") and target and target.type != "enum":
            yield f"«{element['$ref']}»: inline ссылается только на enum {COMPOSITION}"
        yield from _bound_messages(element)
    for name in duplicates(variant.name for variant in registry.variants(contract)):
        yield f"вариант «{name}» после разворачивания встречается больше одного раза"


def _open_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    """Открытый `oneOf`: элементы — один объект, без `type` и `inline` (format.md, «Композиция типов», правило 8)."""
    if not contract.data.get("open"):
        return
    elements = contract.data["oneOf"]
    targets = [registry.resolve(contract, element.get("$ref")) for element in elements]
    first = targets[0]
    shaped = all("$ref" in element and not element.get("inline") for element in elements)
    if not shaped or first is None or first.type != "object" or any(target is not first for target in targets):
        yield f"открытый oneOf: элементы ссылаются на один объект, без type и inline {COMPOSITION}"


def _shared_value_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    """Шкала с величинами в `oneOf`: каждый вариант несёт `value` её типа (format.md, «Композиция типов», правило 7)."""
    scale = registry.scale(contract) if contract.type == "oneOf" else None
    kind = registry.value_type(scale) if scale is not None else None
    if kind is None:
        return
    for element in contract.data["oneOf"]:
        target = registry.resolve(contract, element.get("$ref"))
        if element.get("inline"):
            if target is not None and target.type == "enum" and _scale_kind(registry, target) != kind:
                yield (
                    f"«{element['$ref']}»: inline у шкалы с величинами — перечисление с тем же valueType {COMPOSITION}"
                )
        elif not ("$ref" in element and target is None) and not _carries_value(registry, target, kind):
            name = element.get("name") or element["$ref"]
            yield f"«{name}»: вариант шкалы с величинами — объект с одним свойством value типа valueType {COMPOSITION}"


def _scale_kind(registry: Registry, scale: Contract) -> str | Contract | None:
    return registry.value_type(scale) if "valueType" in scale.data else None


def _carries_value(registry: Registry, target: Contract | None, kind: str | Contract) -> bool:
    if target is None or target.type != "object":
        return False
    props = registry.properties(target)
    if len(props) != 1 or props[0]["name"] != "value" or not props[0].get("required"):
        return False
    prop = props[0]
    return (registry.resolve(target, prop["$ref"]) if "$ref" in prop else prop.get("type")) == kind


def _hint_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    """Подсказки `sample` — допустимые значения своего типа (docs/project/contracts/files.md, «Образцы»)."""
    if "sample" in contract.data:
        yield from registry.value_errors(contract.data["sample"], contract, "sample")
    for prop in _properties(contract):
        if "sample" in prop:
            yield from registry.property_value_errors(contract, prop, prop["sample"], f"«{prop['name']}».sample")
    for element in contract.data.get("oneOf", []):
        if "sample" in element:
            at = f"«{element['name']}».sample"
            yield from registry.checked_errors(element["sample"], element["type"], element, at)


def _component_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    where = COMPONENTS
    is_component = contract.kind == "public" and contract.layer == "components"
    if "extends" not in contract.data:
        if is_component:
            yield f"публичный контракт components/ указывает extends {where}"
        return
    if not is_component:
        yield f"extends допустим только у публичных контрактов components/ {where}"
    base = registry.base(contract)
    if base is None:
        yield f"extends ссылается только на контракт типа base {where}"
        return
    yield from _override_messages(registry, contract, base)
    yield from _open_field_messages(registry, contract, base)
    if "selectable" in _appearance_variants(registry, contract):
        selected = next((prop for prop in _properties(contract) if prop["name"] == "selected"), None)
        if not selected or selected.get("type") != "boolean" or not selected["required"]:
            yield "при варианте selectable нужно обязательное свойство selected типа boolean"


def _override_messages(registry: Registry, contract: Contract, base: Contract) -> Iterator[str]:
    """Уточнения `overrides` называют поля базовой модели, их `variants` и `default` допустимы для типа поля."""
    where = COMPONENTS
    overrides = contract.data.get("overrides", [])
    for name in duplicates(item["name"] for item in overrides):
        yield f"overrides: поле «{name}» уточняется больше одного раза {where}"
    inherited = {prop["name"]: prop for owner, prop in registry.declared_properties(contract) if owner is base}
    for item in overrides:
        prop = inherited.get(item["name"])
        if prop is None:
            yield f"overrides: «{item['name']}» — не поле базовой модели {base.name} {where}"
            continue
        if "variants" in item:
            yield from _narrowed_variant_messages(registry, base, prop, where)
        if "results" in item:
            yield from _result_messages(registry, base, prop, item, where)
        if "default" in item:
            if not prop["required"]:
                yield (
                    f"overrides «{prop['name']}»: default только у обязательного поля "
                    "(docs/project/contracts/format.md, «Свойства»)"
                )
            else:
                yield from _default_messages(registry, base, prop)


def _open_field_messages(registry: Registry, contract: Contract, base: Contract) -> Iterator[str]:
    """Поле базовой модели с открытым `oneOf` каждый компонент уточняет `variants`."""
    narrowed = {item["name"] for item in contract.data.get("overrides", []) if "variants" in item}
    for prop in base.data["properties"]:
        target = _field_target(registry, base, prop)
        if target is not None and target.data.get("open") and prop["name"] not in narrowed:
            yield (
                f"overrides: поле «{prop['name']}» не уточнено — перечисли варианты {target.name} или [] {COMPONENTS}"
            )


def _narrowed_variant_messages(registry: Registry, base: Contract, prop: dict[str, Json], where: str) -> Iterator[str]:
    """`variants` — у поля `enum` или `oneOf` либо массива их элементов, из вариантов типа; пустой — у массива."""
    target = _field_target(registry, base, prop)
    if target is None or target.type not in ("enum", "oneOf"):
        yield f"overrides «{prop['name']}»: variants только у поля типа enum или oneOf {where}"
        return
    if not prop["variants"] and prop.get("type") != "array":
        yield f"overrides «{prop['name']}»: пустой variants только у массива {where}"
    known = {variant.name for variant in registry.variants(target)}
    for name in prop["variants"]:
        if name not in known:
            yield f"overrides «{prop['name']}»: «{name}» — не вариант {target.name}"


def _result_messages(
    registry: Registry, base: Contract, prop: dict[str, Json], item: dict[str, Json], where: str
) -> Iterator[str]:
    """`results` — у поля открытого `oneOf`, ключи — из `variants` уточнения."""
    target = _field_target(registry, base, prop)
    if target is None or not target.data.get("open"):
        yield f"overrides «{prop['name']}»: results только у поля открытого oneOf {where}"
        return
    for name in item["results"]:
        if name not in item.get("variants", []):
            yield f"overrides «{prop['name']}»: results «{name}» — не из variants {where}"


def _field_target(registry: Registry, owner: Contract, prop: dict[str, Json]) -> Contract | None:
    """Контракт поля, у массива — его элементов (docs/project/contracts/format.md, «Массивы»)."""
    ref = prop["items"].get("$ref") if prop.get("type") == "array" else prop.get("$ref")
    return registry.resolve(owner, ref)


def _appearance_variants(registry: Registry, contract: Contract) -> list[str]:
    """Варианты оформления компонента: `variants` уточнения `appearance`, без уточнения — все варианты Appearance."""
    field = next((prop for _, prop in registry.declared_properties(contract) if prop["name"] == "appearance"), {})
    appearance = registry.by_id.get(APPEARANCE)
    return field.get("variants") or ([variant.name for variant in registry.variants(appearance)] if appearance else [])
