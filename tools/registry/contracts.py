"""Загрузка контрактов, разворачивание вариантов и проверка записи значений.

Формат: docs/project/contracts/format.md, разделы «Запись значений», «Свойства», «Компоненты и базовая модель»,
«Ссылки на другие контракты», «Композиция типов»; раскладка файлов — docs/project/contracts/files.md.
"""

import json
import re
from collections import Counter
from collections.abc import Collection, Iterator, Mapping
from dataclasses import dataclass
from functools import cache
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[2]
CONTRACTS = ROOT / "contracts"
THEMES = ROOT / "themes"
DEFAULT_THEME = (THEMES / "default").relative_to(ROOT)  # тема по умолчанию от корня репозитория
ELEMENTS = (
    ROOT / "figma" / "documentation" / "elements"
)  # элементы оформления документации (docs/project/figma/documentation.md, «Библиотека оформления»)
CHECKLIST = (
    ROOT / "figma" / "releaseChecklist.json"
)  # пункты чеклиста готовности к релизу (docs/project/figma/checklist.md, «Данные чеклиста»)
CHECKLIST_FILE = CHECKLIST.relative_to(ROOT)  # тот же путь от корня репозитория
PRESETS = ROOT / "figma" / "presets"  # описания: figma/presets/<Имя>.json (docs/project/figma/presets.md)
SCREENS = (
    ROOT / "screens"
)  # демо-экраны: screens/<имя>.json в формате образцов (docs/project/architecture/bundle.md, «Демо-экраны»)
DEFINITIONS = "definitions"  # вспомогательные определения (docs/project/contracts/files.md, «Структура каталогов»)
PREVIEW = "preview.json"  # превью величин foundation (docs/project/figma/documentation.md, «Библиотека оформления»)
DEMOS = "demos"  # демонстрации core: demos/<имя>.json (docs/project/figma/documentation.md, «Библиотека оформления»)
DOCS = "docs"  # документация сущности (docs/project/contracts/files.md, «README сущности»)
ENTITY_README = Path(DOCS, "README.md")  # README от каталога сущности
# служебные файлы сущности (docs/project/contracts/files.md, «Структура каталогов»)
SERVICE_FILES = {"figma.json", "docs.json", PREVIEW}
SERVICE_DIRS = {DEFINITIONS, "samples", DEMOS, DOCS}
COMPONENT = "core/component/Component"
# Роль цвета: в величине закрытой шкалы — только custom (docs/project/contracts/format.md, «Перечисления»).
COLOR_ROLE = "foundation/color/ColorRole"
# Занятое имя роли открытой шкалы: вариант вне ролей (docs/project/contracts/format.md, «Открытые шкалы»).
ROLE_CUSTOM = "custom"
APPEARANCE = "core/appearance/Appearance"
PRESSABLE = "components/pressable/Pressable"
CONTAINER = "components/container/Container"
# Символы: рисунки в теме проверяются как одноцветные SVG (tools/validation/check_values.py).
ICON = "foundation/icon/Icon"
TEXT_FIELD = "components/textField/TextField"
# Компоненты, которые в Figma рисуются фреймом: без Figma-компонента и figma.json
# (docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
FRAMES = {CONTAINER, PRESSABLE, "components/scrollList/ScrollList"}
# Объекты деревьев состояний: деревья одного объекта — состояния одного элемента
# (contracts/components/pressable/definitions/PressableStates.json,
# contracts/components/textField/definitions/TextFieldStates.json).
STATE_TREES = {"components/pressable/PressableStates", "components/textField/TextFieldStates"}
SKIPPED = {"build", "figma-plugin", "kotlin"}  # верхние каталоги без контрактов
LOWER_CAMEL = re.compile(r"[a-z][A-Za-z0-9]*")

PRIMITIVES = {
    "string": lambda v: isinstance(v, str),
    "boolean": lambda v: isinstance(v, bool),
    "integer": lambda v: isinstance(v, int) and not isinstance(v, bool),
    "float": lambda v: isinstance(v, (int, float)) and not isinstance(v, bool),
    "color": lambda v: isinstance(v, str) and re.fullmatch(r"#[0-9A-F]{6}([0-9A-F]{2})?", v) is not None,
    "payload": lambda v: v is not None,
}

# Типы, у которых бывают границы (docs/project/contracts/format.md, «Границы чисел»).
NUMBERS = ("integer", "float")
# Примитивы именованного типа (docs/project/contracts/format.md, «Именованные типы»).
NAMED = ("string", "integer", "float")


def is_contract(path):  # noqa: ANN001, ANN201
    """Контракт — <Имя>.json вне samples/, demos/, screens/ и figma/presets/, не служебный файл сущности
    (docs/project/contracts/files.md, «Структура каталогов», «Образцы», «Данные плагина Figma»).
    """  # noqa: D205
    return (
        len(path.suffixes) == 1
        and path not in (ROOT / "spec-versions.json", CHECKLIST)
        and not is_sample(path)
        and not is_screen(path)
        and not is_preset(path)
        and not is_element(path)
        and not (path.is_relative_to(CONTRACTS) and path.name in SERVICE_FILES)
    )


def is_sample(path):  # noqa: ANN001, ANN201, D103
    return path.parent.name == "samples"


def is_screen(path):  # noqa: ANN001, ANN201, D103
    return path.parent == SCREENS


def is_preset(path):  # noqa: ANN001, ANN201, D103
    return path.is_relative_to(PRESETS)


def is_element(path):  # noqa: ANN001, ANN201
    """Шаблон-модель документации: элемент оформления, превью величин или демонстрация."""
    return path.parent == ELEMENTS or (
        path.is_relative_to(CONTRACTS) and (path.name == PREVIEW or path.parent.name == DEMOS)
    )


def file_id(path: Path) -> str:
    """Идентификатор файла: путь без .json от contracts/, вне contracts/ — от корня репозитория.

    Ключи шаблонов-моделей документации — docs/project/architecture/bundle.md, «Элементы оформления документации».

    Args:
        path: Абсолютный путь файла.

    Returns:
        Путь без `.json` в записи через `/`.
    """
    base = CONTRACTS if path.is_relative_to(CONTRACTS) else ROOT
    return path.relative_to(base).with_suffix("").as_posix()


HOLE_KINDS = {"text", "spans", "component", "items"}


def fill(node, values):  # noqa: ANN001, ANN201
    """Модель элемента с подставленными дырками `$имя`; дырка `items` в массиве разворачивается в его элементы."""
    if isinstance(node, str) and node.startswith("$") and node[1:] in values:
        return values[node[1:]]
    if isinstance(node, list):
        result = []
        for item in node:
            filled = fill(item, values)
            spread = isinstance(item, str) and item.startswith("$") and isinstance(filled, list)
            result.extend(filled) if spread else result.append(filled)
        return result
    if isinstance(node, dict):
        return {key: fill(item, values) for key, item in node.items()}
    return node


def is_skipped(path):  # noqa: ANN001, ANN201
    """Не файлы репозитория контрактов: скрытые каталоги, производный build/, плагин и kotlin/ со своими JSON."""
    parts = path.relative_to(ROOT).parts
    return any(part.startswith(".") for part in parts) or parts[0] in SKIPPED


def load_registry():  # noqa: ANN201
    """Контракты репозитория без проверки структуры и роли открытых шкал из темы default.

    Для инструментов, работающих с проверенным репозиторием.
    """
    paths = [p for p in sorted(ROOT.rglob("*.json")) if is_contract(p) and not is_skipped(p)]
    themes = {
        path.relative_to(ROOT): json.loads(path.read_text())
        for path in sorted((ROOT / DEFAULT_THEME).glob("*.values.json"))
    }
    return Registry([Contract(p, json.loads(p.read_text())) for p in paths], theme_roles(themes))


def scope(path):  # noqa: ANN001, ANN201
    """Область имён: `<слой>/<сущность>` в contracts/, иначе от корня.

    Ссылки — docs/project/contracts/format.md, «Ссылки на другие контракты».
    """
    if path.is_relative_to(CONTRACTS):
        return "/".join(path.relative_to(CONTRACTS).parts[:2])
    return path.parent.relative_to(ROOT).as_posix()


def ref_id(file: Path, ref: str, files: frozenset[Path]) -> str:
    """Идентификатор по ссылке: с `/` — сама ссылка, имя без `/` — контракт своей сущности на любой глубине.

    Ссылки — docs/project/contracts/format.md, «Ссылки на другие контракты».

    Args:
        file: Файл со ссылкой, абсолютный путь.
        ref: Значение `$ref` или `extends`.
        files: Файлы репозитория, пути от его корня.

    Returns:
        Идентификатор найденного контракта; не найден — `<сущность>/<имя>`, вне contracts/ — `<папка>/<имя>`.
    """
    if "/" in ref:
        return ref
    area = scope(file)
    found = _contracts_by_name(files).get((area, ref)) if file.is_relative_to(CONTRACTS) else None
    return f"{area}/{ref}" if found is None else f"{scope(ROOT / found)}/{found.stem}"


@cache
def _contracts_by_name(files: frozenset[Path]) -> dict[tuple[str, str], Path]:
    """Контракты contracts/ по паре «сущность, имя» на любой глубине каталога сущности.

    Имена контрактов уникальны во всём contracts/ (check_contract_names), поэтому пара однозначна.
    """
    return {
        (scope(ROOT / path), path.stem): path
        for path in files
        if path.parts[0] == "contracts" and path.suffix == ".json" and is_contract(ROOT / path)
    }


def theme_roles(values: Mapping[Path, Any]) -> dict[str, list[str]]:
    """Имена ролей открытых шкал: ключи первого режима файлов значений темы default.

    Открытые шкалы — docs/project/contracts/format.md, «Открытые шкалы».

    Args:
        values: Файлы значений с верной структурой; пути от корня репозитория.

    Returns:
        Идентификатор контракта → имена ролей в порядке файла.
    """
    return {
        # тема: поиск по contracts/ не нужен
        ref_id(ROOT / path, data["$ref"], frozenset()): list(data["modes"][0]["values"])
        for path, data in values.items()
        if path.parent == DEFAULT_THEME
    }


def id_path(ident: str, files: Collection[Path]) -> Path | None:
    """Находит файл контракта: в корне сущности, в её definitions/ или вне contracts/.

    Args:
        ident: Идентификатор `<слой>/<сущность>/<Имя>`.
        files: Файлы репозитория, пути от его корня.

    Returns:
        Путь от корня репозитория или None, если файла нет.
    """
    folder, _, name = ident.rpartition("/")
    candidates = (
        Path("contracts", folder, f"{name}.json"),
        Path("contracts", folder, DEFINITIONS, f"{name}.json"),
        Path(folder, f"{name}.json"),
    )
    return next((path for path in candidates if path in files and is_contract(ROOT / path)), None)


def has_default(prop):  # noqa: ANN001, ANN201
    """Обязательное свойство со значением по умолчанию: в данных его можно не передавать.

    Свойства — docs/project/contracts/format.md, «Свойства».
    """
    return "default" in prop or "defaultsTo" in prop


def takes_no_items(prop: dict[str, Any]) -> bool:
    """Поле-массив, которому уточнение компонента не оставило вариантов: в данных его нет.

    Пустой массив не используется (docs/project/contracts/format.md, «Запись значений», правило 5; «Компоненты и
    базовая модель»).

    Args:
        prop: Свойство после `narrowed`.

    Returns:
        True, если у массива `variants` уточнения пустой.
    """
    return prop.get("type") == "array" and prop.get("variants") == []


def narrowed(prop: dict[str, Any], override: dict[str, Any] | None) -> dict[str, Any]:
    """Свойство базовой модели с уточнением компонента.

    Уточнение сужает тип поля, но не заменяет его (docs/project/contracts/format.md, «Компоненты и базовая модель»).

    Args:
        prop: Свойство базовой модели.
        override: Элемент `overrides` компонента с тем же именем или None.

    Returns:
        Копия свойства с `variants` и `default` уточнения; без уточнения — само свойство.
    """
    if override is None:
        return prop
    return prop | {key: override[key] for key in ("variants", "default") if key in override}


def variant_errors(value: object, variants: list[str], at: str) -> Iterator[str]:
    """Сверяет вариант значения с `variants` уточнения.

    Компоненты — docs/project/contracts/format.md, «Компоненты и базовая модель».

    Args:
        value: Верно записанное значение `enum` или `oneOf`: имя варианта или объект с одним ключом; у массива —
            его элемент.
        variants: Варианты, которые поле принимает в компоненте.
        at: Путь к значению.

    Yields:
        Ошибку, если вариант не из `variants`.
    """
    name = next(iter(value)) if isinstance(value, dict) else value
    if name not in variants:
        yield f"{at}: «{name}» вне variants ({', '.join(variants)})"


def bound_errors(value: object, bounds: dict[str, Any], at: str, name: str | None = None) -> Iterator[str]:
    """Сверяет число с границами (docs/project/contracts/format.md, «Границы чисел»).

    Args:
        value: Число; у описания без границ — любое значение.
        bounds: Описание свойства, элемента `oneOf` или именованного типа, где записаны границы.
        at: Путь к значению.
        name: Имя именованного типа, если границы записаны в нём; None — границы места.

    Yields:
        По ошибке на нарушенную границу; у границы именованного типа — с его именем.
    """
    where = f" ({name})" if name else ""
    if "min" in bounds and value < bounds["min"]:
        yield f"{at}: {value} — меньше {bounds['min']}{where}"
    if "exclusiveMin" in bounds and value <= bounds["exclusiveMin"]:
        yield f"{at}: {value} — должно быть больше {bounds['exclusiveMin']}{where}"
    if "max" in bounds and value > bounds["max"]:
        yield f"{at}: {value} — больше {bounds['max']}{where}"


@dataclass(eq=False)
class Contract:  # noqa: D101
    path: Path
    data: dict

    @property
    def id(self):  # noqa: ANN201
        """`<слой>/<сущность>/<Имя>` без корня и definitions/; вне contracts/ — путь от корня.

        Идентификация объектов: docs/project/figma/update.md, «Идентификация объектов».
        """
        return f"{scope(self.path)}/{self.path.stem}"

    @property
    def name(self):  # noqa: ANN201, D102
        return self.data["name"]

    @property
    def type(self):  # noqa: ANN201, D102
        return self.data["type"]

    @property
    def entity(self):  # noqa: ANN201
        """Каталог сущности или None у внутреннего контракта."""
        return CONTRACTS.joinpath(*scope(self.path).split("/")) if self.path.is_relative_to(CONTRACTS) else None

    @property
    def layer(self):  # noqa: ANN201, D102
        return scope(self.path).split("/")[0] if self.entity else None

    @property
    def kind(self):  # noqa: ANN201
        """public, helper или internal — по месту файла.

        public — контракт в корне каталога сущности, helper — в definitions/, internal — вне contracts/
        (docs/project/contracts/files.md, «Структура каталогов»).
        """
        if self.entity is None:
            return "internal"
        return "public" if self.path.parent == self.entity else "helper"


@dataclass(eq=False)
class Variant:
    """Вариант: target — Contract или примитивный тип, у варианта без данных None.

    Композиция типов — docs/project/contracts/format.md, «Композиция типов».
    """

    name: str
    element: dict
    target: object

    @property
    def has_data(self):  # noqa: ANN201, D102
        return self.target is not None


def expand(
    kind: str | Contract | None, bounds: dict[str, Any]
) -> tuple[str | Contract | None, dict[str, Any], str | None]:
    """Раскрывает именованный тип над примитивом (docs/project/contracts/format.md, «Именованные типы»).

    Args:
        kind: Примитивный тип, контракт или None — ссылка не разрешилась.
        bounds: Описание свойства или элемента `oneOf`, где записаны границы места.

    Returns:
        У именованного типа — его примитив, описание его контракта с границами и его имя;
        у другого типа — kind и bounds без изменений и None.
    """
    if isinstance(kind, Contract) and kind.type in NAMED:
        return kind.type, kind.data, kind.name
    return kind, bounds, None


class Registry:  # noqa: D101
    def __init__(self, contracts, roles: Mapping[str, list[str]] | None = None):  # noqa: ANN001, ANN204, D107
        self.by_path = {c.path: c for c in contracts}
        self.by_id = {c.id: c for c in sorted(contracts, key=lambda c: c.kind == "public")}  # при совпадении — главный
        self.by_entity = {c.entity: c for c in contracts if c.kind == "public"}
        self.files = frozenset(c.path.relative_to(ROOT) for c in contracts)  # пути контрактов для ref_id
        self.roles = dict(roles or {})  # роли открытых шкал по идентификатору контракта (theme_roles)

    def __iter__(self):  # noqa: ANN204, D105
        return iter(self.by_path.values())

    def resolve(self, contract, ref):  # noqa: ANN001, ANN201, D102
        return self.by_id.get(ref_id(contract.path, ref, self.files)) if isinstance(ref, str) else None

    def properties(self, contract):  # noqa: ANN001, ANN201
        """Свойства объекта; у компонента — сначала свойства Component.

        Компоненты — docs/project/contracts/format.md, «Компоненты и базовая модель».
        """
        return [prop for _, prop in self.declared_properties(contract)]

    def declared_properties(self, contract):  # noqa: ANN001, ANN201
        """Пары (контракт, где объявлено свойство; свойство): ссылки свойства разрешаются от его контракта.

        Свойство базовой модели — с уточнением `overrides` компонента (`narrowed`).
        """
        base = self.base(contract)
        overrides = {item["name"]: item for item in contract.data.get("overrides", [])}
        inherited = (
            [(base, narrowed(prop, overrides.get(prop["name"]))) for prop in base.data["properties"]] if base else []
        )
        return [*inherited, *((contract, prop) for prop in contract.data.get("properties", []))]

    def color_fields(self, kind: str | Contract | None) -> set[str]:
        """Имена свойств объекта со ссылкой на `ColorRole`.

        Args:
            kind: Тип величины шкалы.

        Returns:
            Имена свойств; пусто, если тип — не объект.
        """
        if not isinstance(kind, Contract) or kind.type != "object":
            return set()
        return {
            prop["name"]
            for owner, prop in self.declared_properties(kind)
            if (target := self.resolve(owner, prop.get("$ref"))) is not None and target.id == COLOR_ROLE
        }

    def variants(self, contract):  # noqa: ANN001, ANN201, D102
        if contract.type == "enum":
            return [Variant(v["name"], v, None) for v in contract.data["values"]]
        if contract.type == "role":
            return self.role_variants(contract)
        if contract.type != "oneOf":
            return []
        result = []
        for element in contract.data["oneOf"]:
            if "type" in element:
                result.append(Variant(element["name"], element, element["type"]))
                continue
            target = self.resolve(contract, element["$ref"])
            if target is None:
                continue
            if element.get("inline"):
                result += [Variant(v["name"], v, None) for v in target.data.get("values", [])]
            else:
                name = element.get("name") or target.name[:1].lower() + target.name[1:]
                result.append(Variant(name, element, target))
        return result

    def role_variants(self, role: Contract) -> list[Variant]:
        """Варианты открытой шкалы (docs/project/contracts/format.md, «Открытые шкалы»).

        Args:
            role: Контракт типа `role`.

        Returns:
            Роли темы default без данных в порядке файла; при `"custom": true` — ещё вариант `custom` с величиной
            по `valueType`.
        """
        result = [Variant(name, {"name": name}, None) for name in self.roles.get(role.id, [])]
        if role.data.get("custom"):
            result.append(Variant(ROLE_CUSTOM, {"name": ROLE_CUSTOM}, self.value_type(role)))
        return result

    def scale(self, contract: Contract) -> Contract | None:
        """Перечисление закрытой шкалы с величинами в контракте (docs/project/contracts/format.md, «Перечисления»).

        Args:
            contract: Контракт.

        Returns:
            Перечисление с `valueType`: сам контракт или перечисление, развёрнутое в нём через `inline`;
            None — величин в контракте нет.
        """
        if contract.type == "enum":
            return contract if "valueType" in contract.data else None
        if contract.type != "oneOf":
            return None
        inlined = (self.resolve(contract, item["$ref"]) for item in contract.data["oneOf"] if item.get("inline"))
        return next((target for target in inlined if target is not None and "valueType" in target.data), None)

    def value_type(self, scale: Contract) -> str | Contract | None:
        """Тип величин шкалы.

        Шкала — закрытая (`enum`, docs/project/contracts/format.md, «Перечисления») или открытая (`role`,
        «Открытые шкалы»).

        Args:
            scale: Перечисление с `valueType` или контракт типа `role`.

        Returns:
            Примитивный тип, контракт по ссылке или None — ссылка не разрешилась.
        """
        kind = scale.data["valueType"]
        return kind if isinstance(kind, str) else self.resolve(scale, kind["$ref"])

    def base(self, contract):  # noqa: ANN001, ANN201
        """Базовая модель по `extends`: контракт типа base, иначе None.

        Компоненты — docs/project/contracts/format.md, «Компоненты и базовая модель».
        """
        target = self.resolve(contract, contract.data.get("extends"))
        return target if target is not None and target.type == "base" else None

    def implementations(self, base):  # noqa: ANN001, ANN201
        """Реализации базовой модели по имени: контракты с `extends`.

        Компоненты — docs/project/contracts/format.md, «Компоненты и базовая модель».
        """
        return {c.name: c for c in self if self.base(c) is base}

    def components(self):  # noqa: ANN201
        """Реализации всех базовых моделей по имени; сейчас базовая модель одна — Component, и это компоненты."""
        return {c.name: c for c in self if self.base(c) is not None}

    def value_errors(self, value, kind, at):  # noqa: ANN001, ANN201, C901, PLR0912
        """Ошибки записи значения типа kind — примитивного типа или контракта.

        Запись значений — docs/project/contracts/format.md, «Запись значений».
        """
        if value is None:
            yield f"{at}: null не используется"
            return
        if isinstance(kind, Contract) and kind.type in NAMED:
            yield from self.checked_errors(value, kind, {}, at)
            return
        if isinstance(kind, str):
            if not PRIMITIVES[kind](value):
                yield f"{at}: {value!r} — не {kind}"
            return
        if kind.type == "base":
            implementations = self.implementations(kind)
            if not (isinstance(value, dict) and len(value) == 1 and next(iter(value)) in implementations):
                yield f"{at}: ожидается объект с одним ключом — именем реализации {kind.name}"
                return
            name, data = next(iter(value.items()))
            yield from self.value_errors(data, implementations[name], f"{at}.{name}")
        elif kind.type == "object":
            if not isinstance(value, dict):
                yield f"{at}: ожидается объект {kind.name}"
                return
            properties = self.declared_properties(kind)
            for extra in value.keys() - {p["name"] for _, p in properties}:
                yield f"{at}: поле «{extra}» не определено в {kind.name}"
            for owner, prop in properties:
                if prop["name"] in value:
                    yield from self.property_value_errors(owner, prop, value[prop["name"]], f"{at}.{prop['name']}")
                elif prop["required"] and not has_default(prop):
                    yield f"{at}: нет обязательного поля «{prop['name']}»"
            for owner, prop in properties:
                other = prop.get("defaultsTo")
                target = self.resolve(owner, prop.get("$ref"))
                if prop["name"] in value and other in value and target is not None and target.type == "base":
                    mine, theirs = (
                        next(iter(v)) if isinstance(v, dict) and len(v) == 1 else None
                        for v in (value[prop["name"]], value[other])
                    )
                    if mine and theirs and mine != theirs:
                        yield f"{at}.{prop['name']}: {mine}, а у «{other}» — {theirs}: реализация та же (defaultsTo)"
            yield from self.order_errors(properties, value, at)
        elif kind.type == "role":
            yield from self.role_errors(value, kind, at)
        else:
            variants = {v.name: v for v in self.variants(kind)}
            if isinstance(value, str):
                if value not in variants or variants[value].has_data:
                    yield f"{at}: «{value}» — не вариант без данных {kind.name}"
            elif isinstance(value, dict) and len(value) == 1:
                name, data = next(iter(value.items()))
                if name not in variants or not variants[name].has_data:
                    yield f"{at}: «{name}» — не вариант с данными {kind.name}"
                else:
                    variant = variants[name]
                    yield from self.checked_errors(data, variant.target, variant.element, f"{at}.{name}")
            else:
                yield f"{at}: ожидается имя варианта {kind.name} или объект с одним ключом"

    def role_errors(self, value: object, kind: Contract, at: str) -> Iterator[str]:
        """Проверяет запись значения открытой шкалы (docs/project/contracts/format.md, «Запись значений»).

        Args:
            value: Имя роли или `{ "custom": <величина> }`.
            kind: Контракт типа `role`.
            at: Путь к значению.

        Yields:
            Ошибку имени роли, `custom` или записи величины `custom`.
        """
        if isinstance(value, str):
            if value not in self.roles.get(kind.id, []):
                yield f"{at}: роли «{value}» нет в {(DEFAULT_THEME / f'{kind.name}.values.json').as_posix()}"
        elif isinstance(value, dict) and list(value) == [ROLE_CUSTOM]:
            target = self.value_type(kind)
            if not kind.data.get("custom"):
                yield f"{at}: у {kind.name} нет {ROLE_CUSTOM}"
            elif target is not None:
                yield from self.checked_errors(value[ROLE_CUSTOM], target, {}, f"{at}.{ROLE_CUSTOM}")
        else:
            yield f"{at}: ожидается имя роли {kind.name} или объект с одним ключом {ROLE_CUSTOM}"

    def checked_errors(self, value: object, kind: str | Contract, bounds: dict[str, Any], at: str) -> Iterator[str]:
        """Проверяет запись значения, а у верно записанного — и границы.

        Args:
            value: Значение.
            kind: Примитивный тип или контракт; именованный тип проверяется как его примитив с его границами.
            bounds: Описание свойства или элемента `oneOf`, где записаны границы.
            at: Путь к значению.

        Yields:
            Ошибки записи; их нет — нарушенные границы.
        """
        kind, bounds, name = expand(kind, bounds)
        errors = list(self.value_errors(value, kind, at))
        yield from errors or bound_errors(value, bounds, at, name)

    def order_errors(
        self, properties: list[tuple[Contract, dict[str, Any]]], value: dict[str, Any], at: str
    ) -> Iterator[str]:
        """Сверяет свойства объекта с `notLessThan` (docs/project/contracts/format.md, «Границы чисел»).

        Args:
            properties: Пары (контракт, где объявлено свойство; свойство).
            value: Объект.
            at: Путь к объекту.

        Yields:
            По ошибке на число меньше числа соседнего свойства.
        """
        filled = {prop["name"]: prop["default"] for _, prop in properties if "default" in prop} | value
        filled |= {
            prop["name"]: filled[prop["defaultsTo"]]
            for _, prop in properties
            if prop["name"] not in filled and prop.get("defaultsTo") in filled
        }
        numbers = {prop["name"]: self.number(owner, prop, filled.get(prop["name"])) for owner, prop in properties}
        for _, prop in properties:
            number, least = numbers[prop["name"]], numbers.get(prop.get("notLessThan"))
            if number is not None and least is not None and number < least:
                yield f"{at}.{prop['name']}: {number} — меньше «{prop['notLessThan']}» ({least})"

    def number(self, owner: Contract, prop: dict[str, Any], value: object) -> float | None:
        """Находит число в значении свойства.

        Args:
            owner: Контракт, где объявлено свойство.
            prop: Свойство.
            value: Значение свойства; None — значения нет.

        Returns:
            Само число, число именованного типа или число варианта `oneOf` (`variant_number`);
            None — числа нет или тип неверный.
        """
        kind = self.primitive(owner, prop)
        if not isinstance(kind, Contract):
            return value if kind in NUMBERS and PRIMITIVES[kind](value) else None
        has_data = isinstance(value, dict) and len(value) == 1
        name = next(iter(value)) if has_data else value
        variant = next((v for v in self.variants(kind) if v.name == name and v.has_data == has_data), None)
        return None if variant is None else self.variant_number(variant, value[name] if has_data else None)

    def carries_number(self, variant: Variant) -> bool:
        """Несёт ли вариант число для `notLessThan` (docs/project/contracts/format.md, «Границы чисел»).

        Args:
            variant: Вариант `oneOf`.

        Returns:
            True у значения закрытой шкалы с числовой величиной `value`, у числа, у именованного типа над числом
            и у объекта со свойством `value` типа `integer` или `float`.
        """
        if not variant.has_data:
            return PRIMITIVES["float"](variant.element.get("value"))
        if isinstance(variant.target, Contract) and variant.target.type == "object":
            return any(
                prop["name"] == "value" and self.primitive(owner, prop) in NUMBERS
                for owner, prop in self.declared_properties(variant.target)
            )
        return expand(variant.target, variant.element)[0] in NUMBERS

    def variant_number(self, variant: Variant, data: object) -> float | None:
        """Число варианта `oneOf` для `notLessThan` (docs/project/contracts/format.md, «Границы чисел»).

        Args:
            variant: Вариант.
            data: Данные варианта; у варианта без данных — None.

        Returns:
            Величина `value` значения шкалы, данные-число или поле `value` объекта; None — числа нет или тип неверный.
        """
        if not self.carries_number(variant):
            return None
        if not variant.has_data:
            return variant.element["value"]
        number = data.get("value") if isinstance(data, dict) else data
        return number if PRIMITIVES["float"](number) else None

    def primitive(self, owner: Contract, prop: dict[str, Any]) -> str | Contract | None:
        """Тип свойства; именованный тип раскрыт в примитив (docs/project/contracts/format.md, «Именованные типы»).

        Args:
            owner: Контракт, где объявлено свойство.
            prop: Свойство или элемент `oneOf`.

        Returns:
            Примитивный тип, контракт без раскрытия или None — ссылка не разрешилась.
        """
        return expand(self.resolve(owner, prop.get("$ref")) or prop.get("type"), prop)[0]

    def property_value_errors(self, owner, prop, value, at):  # noqa: ANN001, ANN201, D102
        if prop.get("type") != "array":
            kind = self.resolve(owner, prop["$ref"]) if "$ref" in prop else prop["type"]
            if kind is not None:
                errors = list(self.checked_errors(value, kind, prop, at))
                yield from errors
                if not errors and "variants" in prop:
                    yield from variant_errors(value, prop["variants"], at)
            return
        if not isinstance(value, list) or not value:
            yield f"{at}: ожидается непустой массив"
            return
        items = prop["items"]
        kind = self.resolve(owner, items["$ref"]) if "$ref" in items else items["type"]
        if kind is None:
            return
        for i, item in enumerate(value):
            errors = list(self.value_errors(item, kind, f"{at}[{i}]"))
            yield from errors
            if not errors and "variants" in prop:
                yield from variant_errors(item, prop["variants"], f"{at}[{i}]")
        if prop.get("uniqueVariants"):
            names = [next(iter(item)) if isinstance(item, dict) else item for item in value]
            for name in {n for n in names if names.count(n) > 1}:
                yield f"{at}: вариант «{name}» встречается больше одного раза"

    def model_errors(self, value, kind, at):  # noqa: ANN001, ANN201
        """Ошибки модели: запись значений (docs/project/contracts/format.md, «Запись значений») и правила дерева
        (contracts/core/component/docs/README.md, «Поле `id`»;
        contracts/components/pressable/definitions/PressableStates.json).
        """  # noqa: D205
        yield from self.value_errors(value, kind, at)
        yield from self.tree_errors(value, kind, at)

    def tree_errors(self, value, kind, at):  # noqa: ANN001, ANN201, C901
        """Правила дерева модели, заданные словами (contracts/core/component/docs/README.md, «Поле `id`»;
        contracts/components/pressable/definitions/PressableStates.json,
        contracts/components/textField/definitions/TextFieldStates.json): `id` уникален в
        дереве, где деревья одного объекта состояний (`PressableStates`, `TextFieldStates`) учитываются по максимуму;
        корень дерева состояния `Pressable` — только `plain`; правила `TextField`.
        """  # noqa: D205
        components, problems, autofocus = self.components(), [], []

        def ids(name, data, at):  # noqa: ANN001, ANN202
            """Число повторов каждого id в поддереве компонента."""
            contract = components[name]
            if contract.id == TEXT_FIELD:
                problems.extend(self.text_field_errors(data, at))
                if data.get("autofocus") is True:
                    autofocus.append(at)
            counts = Counter([data["id"]] if isinstance(data.get("id"), str) else [])
            for child, child_data, child_at in self.nested(data, contract, at, skip_root=True):
                counts += ids(child, child_data, child_at)
            for states, kind_of_states, trees_at in self.state_trees(data, contract, at):
                merged = Counter()
                types = {
                    prop["name"]: self.resolve(kind_of_states, prop.get("$ref"))
                    for prop in kind_of_states.data["properties"]
                }
                for key, tree in states.items():
                    for child, child_data, child_at in self.nested(tree, types.get(key), f"{trees_at}.{key}"):
                        appearance = child_data.get("appearance")
                        if contract.id == PRESSABLE and isinstance(appearance, dict) and list(appearance) != ["plain"]:
                            problems.append(f"{child_at}.appearance: корень дерева состояния — только plain")
                        merged |= ids(child, child_data, child_at)
                counts += merged
            return counts

        total = Counter()
        for name, data, node_at in self.nested(value, kind, at):
            total += ids(name, data, node_at)
        yield from problems
        if len(autofocus) > 1:
            yield f"{at}: autofocus = true у нескольких TextField: {', '.join(autofocus)} (contracts/components/textField/TextField.json)"  # noqa: E501
        for duplicate in sorted(n for n, count in total.items() if count > 1):
            yield (
                f"{at}: id «{duplicate}» встречается больше одного раза "
                "(contracts/core/component/docs/README.md, «Поле `id`»)"
            )

    def state_trees(self, value, kind, at):  # noqa: ANN001, ANN201
        """Объекты деревьев состояний в значении компонента, без захода во вложенные компоненты: (деревья, контракт
        объекта состояний, путь).
        """  # noqa: D205
        if isinstance(kind, str) or kind is None or not isinstance(value, dict) or kind.type != "object":
            return
        if kind.id in STATE_TREES:
            yield value, kind, at
            return
        for owner, prop in self.declared_properties(kind):
            target = self.resolve(owner, prop.get("$ref"))
            if prop["name"] in value and target is not None and target.type == "object" and self.base(target) is None:
                yield from self.state_trees(value[prop["name"]], target, f"{at}.{prop['name']}")

    def text_field_errors(self, data, at):  # noqa: ANN001, ANN201
        """Правила TextField, которые описания контракта и README задают словами (contracts/components/textField/)."""
        lines = data.get("lines")
        multi = lines.get("multi") if isinstance(lines, dict) else None
        if isinstance(multi, dict):
            if data.get("secure") is True:
                yield f"{at}.secure: скрытый ввод только в однострочном поле"
            keyboard = data.get("keyboard")
            if isinstance(keyboard, dict) and keyboard.get("returnKey", "default") != "default":
                yield f"{at}.keyboard.returnKey: в многострочном поле только default (Return переносит строку)"
        content = data.get("placeholder", {}).get("content") if isinstance(data.get("placeholder"), dict) else None
        spans = content.get("rich", {}).get("spans", []) if isinstance(content, dict) else []
        for i, span in enumerate(spans if isinstance(spans, list) else []):
            if isinstance(span, dict) and isinstance(span.get("text"), dict) and "click" in span["text"]:
                yield f"{at}.placeholder.content.rich.spans[{i}].text.click: нажатий во фрагментах подсказки поля нет"
        button = data.get("clearButton", {}).get("button") if isinstance(data.get("clearButton"), dict) else None
        for key in ("enabled", "events"):
            if isinstance(button, dict) and key in button:
                yield f"{at}.clearButton.button.{key}: задаёт поле, в модели не указывается"

    def nested(self, value, kind, at, skip_root=False):  # noqa: ANN001, ANN201, C901, FBT002, PLR0912
        """Компоненты, вложенные в значение типа kind, без захода внутрь них и в деревья состояний: (имя, данные,
        путь). Значение ссылки на контракт компонента — сам компонент, без обёртки
        (docs/project/contracts/format.md, «Запись значений»); skip_root — обойти свойства такого значения,
        а не вернуть его.
        """  # noqa: D205
        if isinstance(kind, str) or kind is None or value is None:
            return
        if self.base(kind) is not None and not skip_root:
            if isinstance(value, dict):
                yield kind.name, value, at
        elif kind.id in STATE_TREES:
            return
        elif kind.type == "base":
            if isinstance(value, dict) and len(value) == 1 and next(iter(value)) in self.implementations(kind):
                name, data = next(iter(value.items()))
                if isinstance(data, dict):
                    yield name, data, f"{at}.{name}"
        elif kind.type == "object":
            if not isinstance(value, dict):
                return
            for owner, prop in self.declared_properties(kind):
                if prop["name"] not in value:
                    continue
                child, child_at = value[prop["name"]], f"{at}.{prop['name']}"
                target = self.resolve(owner, prop.get("$ref") or prop.get("items", {}).get("$ref"))
                if prop.get("type") == "array" and isinstance(child, list):
                    for i, item in enumerate(child):
                        yield from self.nested(item, target, f"{child_at}[{i}]")
                else:
                    yield from self.nested(child, target, child_at)
        elif isinstance(value, dict) and len(value) == 1:
            name, data = next(iter(value.items()))
            variant = next((v for v in self.variants(kind) if v.name == name), None)
            if variant and variant.has_data:
                yield from self.nested(data, variant.target, f"{at}.{name}")

    def objects(self, value, kind, at, inside_component=False):  # noqa: ANN001, ANN201, C901, FBT002
        """Объекты значения вместе с контрактами для правил min и max: вложенные компоненты и значения, совпадающие
        с подсказкой sample типа или свойства, не обходятся
        (docs/project/contracts/files.md, «Структура каталогов», «Образцы»).
        """  # noqa: D205
        if isinstance(kind, str) or kind is None or value is None or value == kind.data.get("sample"):
            return
        if kind.type == "base":
            if inside_component or not (isinstance(value, dict) and len(value) == 1):
                return
            name, data = next(iter(value.items()))
            yield from self.objects(data, self.implementations(kind).get(name), f"{at}.{name}", True)  # noqa: FBT003
        elif kind.type == "object":
            if not isinstance(value, dict):
                return
            yield kind, value, at
            for owner, prop in self.declared_properties(kind):
                if prop["name"] not in value or value[prop["name"]] == prop.get("sample"):
                    continue
                child, child_at = value[prop["name"]], f"{at}.{prop['name']}"
                ref = prop.get("$ref") or prop.get("items", {}).get("$ref")
                target = self.resolve(owner, ref)
                if prop.get("type") == "array" and isinstance(child, list):
                    for i, item in enumerate(child):
                        yield from self.objects(item, target, f"{child_at}[{i}]", inside_component)
                else:
                    yield from self.objects(child, target, child_at, inside_component)
        elif isinstance(value, dict) and len(value) == 1:
            name, data = next(iter(value.items()))
            variant = next((v for v in self.variants(kind) if v.name == name), None)
            if variant and variant.has_data:
                yield from self.objects(data, variant.target, f"{at}.{name}", inside_component)
