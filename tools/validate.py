#!/usr/bin/env python3
"""Проверка контрактов, файлов значений и данных Figma.

Запуск: python3 tools/validate.py [--base <git ref>]
С --base дополнительно проверяется, что изменённый API контрактов сущности записан в её журнал изменений.
Выход 1, если найдены ошибки. Зависимости: pip install -r tools/requirements.txt.
"""  # noqa: EXE001

import argparse
import difflib
import itertools
import json
import re
import subprocess
import sys
from pathlib import Path
from xml.etree import ElementTree  # noqa: ICN001

try:
    from jsonschema import Draft202012Validator
    from jsonschema.exceptions import best_match
except ImportError:
    sys.exit("Нет пакета jsonschema: python3 -m pip install -r tools/requirements.txt")

import idea
import presets as preset_generator
from contracts import (
    APPEARANCE,
    CHECKLIST,
    COMPONENT,
    CONTRACTS,
    DEFINITIONS,
    DEMOS,
    HOLE_KINDS,
    PRESETS,
    PRESSABLE,
    PREVIEW,
    ROOT,
    SCREENS,
    SERVICE_DIRS,
    SERVICE_FILES,
    THEMES,
    Contract,
    Registry,
    fill,
    has_default,
    id_path,
    is_contract,
    is_element,
    is_preset,
    is_sample,
    is_screen,
    is_skipped,
    pascal,
    ref_id,
)
from samples import dumps, generate, render, required_samples

# Мета-схемы структуры файлов (schemas/).
CONTRACT_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/contract.schema.json").read_text()))
VALUES_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/values.schema.json").read_text()))
CHANGELOG_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/changelog.schema.json").read_text()))
PRESET_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/preset.schema.json").read_text()))
CHECKLIST_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/releaseChecklist.schema.json").read_text()))

# Компоненты, которые в Figma рисуются фреймом: без Figma-компонента и figma.json
# (docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
FRAMES = {"components/container/Container", "components/pressable/Pressable", "components/scrollList/ScrollList"}
# Контекст control (docs/project/figma/mapping.md, «Состояния оформления»).
CONTROL_STATES = ["default", "pressed", "disabled"]

# Символы: рисунки в теме проверяются как одноцветные SVG (foundation Icon, README).
ICON = "foundation/icon/Icon"
SVG_PAINTS = ("fill", "stroke", "stop-color", "color")
SVG_NO_PAINT = {"none", "currentcolor", "inherit", "transparent"}

# Типы, которые Figma не отображает (docs/project/figma/mapping.md, «Правила отображения»).
FIGMA_UNREPRESENTABLE = {"core/event/Event", "core/event/EventData"}
# Variant пустоты value (docs/project/figma/mapping.md, «Состояния оформления»).
FILLED = "filled"
FIGMA_RESERVED = {"state", FILLED}  # имена variant Figma, не свойств компонента (там же)

# Области применения переменных Figma по типу переменной (docs/project/figma/figma-json.md, «Файл foundation-сущности»).
FIGMA_SCOPES = {
    "COLOR": {"ALL_FILLS", "FRAME_FILL", "SHAPE_FILL", "TEXT_FILL", "STROKE_COLOR", "EFFECT_COLOR"},
    "FLOAT": {
        "CORNER_RADIUS",
        "WIDTH_HEIGHT",
        "GAP",
        "STROKE_FLOAT",
        "EFFECT_FLOAT",
        "OPACITY",
        "FONT_WEIGHT",
        "FONT_SIZE",
        "LINE_HEIGHT",
        "LETTER_SPACING",
        "PARAGRAPH_SPACING",
        "PARAGRAPH_INDENT",
    },
    "STRING": {"TEXT_CONTENT", "FONT_FAMILY", "FONT_STYLE"},
    "BOOLEAN": set(),
}
FIGMA_VARIABLE_TYPE = {"color": "COLOR", "integer": "FLOAT", "float": "FLOAT", "string": "STRING", "boolean": "BOOLEAN"}
FIGMA_FOUNDATION_FIELDS = {"$ref", "scopes", "publish"}
FIGMA_COMPONENT_FIELDS = {"$ref", "sample", "variants", "iconSample", "properties"}

PLATFORMS = ("android", "ios", "figma")
STATUS_RANK = {"released": 0, "notReleased": 1, "willNotBeReleased": 2}
README_SECTIONS = [
    "Назначение",
    "Состав",
    "Варианты",
    "Рекомендации по использованию",
    "Ограничения и открытые вопросы",
]
LOWER_CAMEL = re.compile(r"[a-z][A-Za-z0-9]*")
PASCAL = re.compile(r"[A-Z][A-Za-z0-9]*")
# Ссылка: имя контракта в своей сущности или теме либо идентификатор
# (docs/project/contracts/format.md, «Ссылки на другие контракты»).
REF = re.compile(r"([a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/)?[A-Z][A-Za-z0-9]*")
# Подмножество Markdown раздела «Рекомендации по использованию» (docs/project/contracts/files.md, «README сущности»):
# запрещённые конструкции.
USAGE_SECTION = "Рекомендации по использованию"
USAGE_FORBIDDEN = [
    (re.compile(r"^\s*\|"), "таблица"),
    (re.compile(r"^\s*(```|~~~)"), "блок кода"),
    (re.compile(r"^\s*#"), "подзаголовок"),
    (re.compile(r"^\s*>"), "цитата"),
    (re.compile(r"!\["), "картинка"),
    (re.compile(r"</?[A-Za-z!]"), "HTML"),
]
# Поля контракта, изменение которых не меняет API и не требует записи в журнал
# (docs/project/contracts/release.md, «Журнал изменений»).
NOT_API = {"description", "sample", "releaseVersions"}
DIFF_LINES = 40  # строк диффа на файл в сообщении об устаревшем файле

errors = {}


def error(path, message):  # noqa: ANN001, ANN201, D103
    errors.setdefault(f"{path.relative_to(ROOT)}: {message}")


def git(*args):  # noqa: ANN002, ANN201, D103
    return subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True, check=True).stdout


def json_files():  # noqa: ANN201, D103
    for path in sorted(ROOT.rglob("*.json")):
        if not is_skipped(path):
            yield path


def check_structure(path, data, validator):  # noqa: ANN001, ANN201
    """Структура по мета-схеме; True, если ошибок нет."""
    found = sorted(validator.iter_errors(data), key=lambda e: [str(part) for part in e.path])
    for e in found:
        e = best_match(e.context) if e.context else e  # noqa: PLW2901
        location = "/".join(str(part) for part in e.absolute_path) or "корень"
        forbidden = e.validator_value.get("required") if e.validator == "not" else None
        error(path, f"{location}: " + (f"поле «{forbidden[0]}» здесь не допускается" if forbidden else e.message))
    return not found


def check_json_layout(path: Path, text: str, data: object) -> None:
    """Сверяет раскладку файла с JSON-FMT-1 и называет первую расходящуюся строку.

    Args:
        path: Путь к JSON-файлу.
        text: Текст файла.
        data: Разобранный JSON этого текста.
    """
    expected = dumps(data)
    if text == expected:
        return
    actual_lines, expected_lines = text.splitlines(keepends=True), expected.splitlines(keepends=True)
    pairs = enumerate(zip(actual_lines, expected_lines, strict=False), start=1)
    line = next((number for number, (actual, wanted) in pairs if actual != wanted), len(expected_lines) + 1)
    line = min(line, len(actual_lines)) or 1
    errors.setdefault(
        f"{path.relative_to(ROOT)}:{line}: раскладка не по JSON-FMT-1 — "
        'json.dumps(data, ensure_ascii=False, indent=2) + "\\n"',
    )


def walk(node):  # noqa: ANN001, ANN201, D103
    if isinstance(node, dict):
        yield node
        for value in node.values():
            yield from walk(value)
    elif isinstance(node, list):
        for value in node:
            yield from walk(value)


def refs(path, data):  # noqa: ANN001, ANN201
    """Идентификаторы всех ссылок файла: $ref, extends."""
    for node in walk(data):
        for key in ("$ref", "extends"):
            ref = node.get(key)
            if isinstance(ref, str) and REF.fullmatch(ref):
                yield ref_id(path, ref)


def check_refs(path, data):  # noqa: ANN001, ANN201, D103
    for node in walk(data):
        for key in ("$ref", "extends"):
            ref = node.get(key)
            if isinstance(ref, str):
                if not REF.fullmatch(ref):
                    error(
                        path,
                        f"{key} «{ref}»: имя контракта или идентификатор <слой>/<сущность>/<Имя> "
                        "(docs/project/contracts/format.md, «Ссылки на другие контракты»)",
                    )
                elif id_path(ref_id(path, ref)) is None:
                    error(path, f"{key} «{ref}»: контракт не найден")


# Организация файлов (docs/project/contracts/format.md, «Именование»; docs/project/contracts/files.md).


def entities():  # noqa: ANN201
    """Каталоги сущностей: contracts/<слой>/<сущность>."""
    for layer in sorted(p for p in CONTRACTS.iterdir() if p.is_dir()):
        yield from sorted(p for p in layer.iterdir() if p.is_dir())


def visible(path):  # noqa: ANN001, ANN201, D103
    return not path.name.startswith(".")


def check_layout():  # noqa: ANN201, C901, PLR0912
    """Раскладка contracts/ (docs/project/contracts/files.md, «Структура каталогов»)."""
    where = "(docs/project/contracts/files.md, «Структура каталогов»)"
    for path in sorted(filter(visible, CONTRACTS.iterdir())):
        if not path.is_dir():
            error(path, f"в contracts/ только каталоги слоёв {where}")
        elif path.name == "themes":
            error(
                path,
                f"слой themes не допускается: идентификаторы совпали бы с внутренними контрактами тем {where}",
            )
        else:
            for item in sorted(p for p in filter(visible, path.iterdir()) if not p.is_dir()):
                error(item, f"в каталоге слоя только каталоги сущностей {where}")
    for entity in entities():
        main = f"{pascal(entity.name)}.json"
        allowed = ", ".join([main, *sorted(SERVICE_FILES), *(f"{d}/" for d in sorted(SERVICE_DIRS))])
        for item in sorted(filter(visible, entity.iterdir())):
            if item.name not in (SERVICE_DIRS if item.is_dir() else SERVICE_FILES | {main}):
                error(item, f"посторонний файл сущности, допустимы: {allowed} {where}")
        definitions = entity / DEFINITIONS
        for item in sorted(filter(visible, definitions.iterdir())) if definitions.is_dir() else []:
            if item.is_dir() or item.suffix != ".json" or not PASCAL.fullmatch(item.stem):
                error(item, f"в {DEFINITIONS}/ только файлы <Имя>.json, без вложенных каталогов {where}")
            elif item.name == main:
                error(item, f"имя совпадает с главным контрактом {main} {where}")
        for folder in ("samples", DEMOS):
            for item in sorted(filter(visible, (entity / folder).iterdir())) if (entity / folder).is_dir() else []:
                if item.is_dir() or item.suffix != ".json":
                    error(item, f"в {folder}/ только файлы <имя>.json {where}")


def check_files(registry, referenced):  # noqa: ANN001, ANN201, C901, D103
    check_layout()
    for contract in registry:
        if contract.name != contract.path.stem:
            error(contract.path, f"name «{contract.name}» не совпадает с именем файла")
        if contract.kind == "helper" and contract.id not in referenced:
            error(contract.path, "вспомогательное определение, на которое никто не ссылается")
    for entity in entities():
        if not LOWER_CAMEL.fullmatch(entity.name):
            error(entity, "имя каталога сущности не в lowerCamelCase")
        if not (entity / f"{pascal(entity.name)}.json").is_file():
            error(
                entity,
                f"нет главного контракта {pascal(entity.name)}.json "
                "(docs/project/contracts/files.md, «Структура каталогов»)",
            )
        readme = entity / "README.md"
        if not readme.is_file():
            error(entity, "нет README.md (docs/project/contracts/files.md, «README сущности»)")
            continue
        sections = re.findall(r"^## (.+?)\s*$", readme.read_text(), re.MULTILINE)
        if sections != README_SECTIONS:
            error(
                readme,
                f"разделы {sections}, ожидаются {README_SECTIONS} (docs/project/contracts/files.md, «README сущности»)",
            )
        check_usage(readme)
    for theme in sorted(p for p in THEMES.iterdir() if p.is_dir()):
        if not LOWER_CAMEL.fullmatch(theme.name):
            error(theme, "имя темы не в lowerCamelCase (docs/project/contracts/values.md, «Темы»)")


# Образцы (docs/project/contracts/files.md, «Образцы», «README сущности»).


def check_usage(readme):  # noqa: ANN001, ANN201
    """Раздел «Рекомендации по использованию» — подмножество Markdown для документации Figma.

    Правила — docs/project/contracts/files.md, «README сущности».
    """
    match = re.search(rf"^## {USAGE_SECTION}\s*$(.*?)(?=^## |\Z)", readme.read_text(), re.MULTILINE | re.DOTALL)
    if match:
        check_subset(
            readme, match.group(1), readme.read_text()[: match.start(1)].count("\n") + 1, f"разделе «{USAGE_SECTION}»"
        )


def check_overview():  # noqa: ANN201
    """Описание системы `docs/overview.md`: разделы `##` и подмножество Markdown.

    Правила — docs/project/figma/documentation.md, «Описание системы и порядок страниц».
    """
    path = ROOT / "docs" / "overview.md"
    if not path.is_file():
        error(ROOT / "docs", "нет overview.md: описание системы для документации Figma")
        return
    text = path.read_text()
    if not text.startswith("## "):
        error(path, "файл начинается с раздела «## …»")
    for match in re.finditer(r"^## [^\n]+\n(.*?)(?=^## |\Z)", text, re.MULTILINE | re.DOTALL):
        check_subset(path, match.group(1), text[: match.start(1)].count("\n") + 1, "описании системы")


def check_checklist() -> None:
    """Чеклист готовности: структура по схеме, каноническая раскладка, номера пунктов по возрастанию без повторов."""
    if not CHECKLIST.is_file():
        error(
            CHECKLIST.parent,
            "нет releaseChecklist.json: пункты чеклиста готовности "
            "(docs/project/figma/checklist.md, «Данные чеклиста»)",
        )
        return
    text = CHECKLIST.read_text()
    data = json.loads(text)
    if not check_structure(CHECKLIST, data, CHECKLIST_SCHEMA):
        return
    if text != dumps(data):
        mismatch(CHECKLIST, text, dumps(data), "формат чеклиста не канонический: отступ 2, каждое поле на своей строке")
    order = [item["number"] for item in data["items"]]
    for i, (previous, number) in enumerate(itertools.pairwise(order), start=1):
        if number <= previous:
            error(CHECKLIST, f"$.items[{i}].number: {number} после {previous} — номера по возрастанию, без повторов")


def check_subset(path, section, first, where):  # noqa: ANN001, ANN201
    """Строки раздела — только абзацы, списки, код в строке, жирный и ссылки.

    Правила — docs/project/contracts/files.md, «README сущности».
    """
    for offset, line in enumerate(section.split("\n")):
        # Код в строке выводится как есть: разметка внутри него не считается.
        text = re.sub(r"`[^`]*`", "", line) if not re.match(r"^\s*(```|~~~)", line) else line
        for pattern, name in USAGE_FORBIDDEN:
            if pattern.search(text):
                error(
                    path,
                    f"строка {first + offset}: {name} в {where} — только абзацы, списки, код в строке, жирный "
                    f"и ссылки (docs/project/contracts/files.md, «README сущности»)",
                )
                break


def mismatch(path, actual, expected, message):  # noqa: ANN001, ANN201
    """Ошибка расхождения файла с ожидаемым текстом и дифф, ограниченный DIFF_LINES строками."""
    name = path.relative_to(ROOT)
    diff = list(
        difflib.unified_diff(
            actual.splitlines(), expected.splitlines(), f"{name} (в ветке)", f"{name} (ожидается)", lineterm=""
        )
    )
    if len(diff) > DIFF_LINES:
        diff = diff[:DIFF_LINES] + [f"… ещё {len(diff) - DIFF_LINES} строк"]  # noqa: RUF005
    error(path, "\n".join([message, *diff]))


def check_samples(registry):  # noqa: ANN001, ANN201, C901, D103, PLR0912
    for contract in registry:
        if contract.kind != "public":
            continue
        directory = contract.path.parent / "samples"
        samples = {p.stem: p for p in sorted(directory.glob("*.json"))} if directory.is_dir() else {}
        for name in required_samples(contract):
            path = directory / f"{name}.json"
            expected = dumps(generate(registry, contract, name))
            if not path.is_file():
                error(path, "нет образца: python3 tools/sync.py")
            elif path.read_text() != expected:
                mismatch(path, path.read_text(), expected, "образец устарел: python3 tools/sync.py")
        kind = registry.base(contract) or contract
        for name, path in samples.items():
            if not LOWER_CAMEL.fullmatch(name):
                error(path, "имя образца не в lowerCamelCase")
            try:
                value = json.loads(path.read_text())
            except json.JSONDecodeError as e:
                error(path, f"некорректный JSON: {e}")
                continue
            if kind is not contract and not (isinstance(value, dict) and list(value) == [contract.name]):
                error(path, f"образец компонента записывается объектом с ключом «{contract.name}»")
                continue
            if path.read_text() != dumps(value):
                mismatch(
                    path,
                    path.read_text(),
                    dumps(value),
                    "формат образца не канонический: отступ 2, каждое поле на своей строке",
                )
            for problem in registry.model_errors(value, kind, "модель"):
                error(path, problem)
            for owner, node, at in registry.objects(value, kind, "модель"):
                names = [p["name"] for p in registry.properties(owner)]
                if name == "min":
                    optional = [
                        p["name"]
                        for p in registry.properties(owner)
                        if (not p["required"] or has_default(p)) and p["name"] in node
                    ]
                    if optional:
                        error(
                            path,
                            f"{at}: в min только обязательные свойства без default и defaultsTo, "
                            f"лишние: {', '.join(optional)}",
                        )
                elif name == "max" and set(names) - set(node):
                    missing = [n for n in names if n not in node]
                    error(path, f"{at}: в max все свойства, нет: {', '.join(missing)}")
        readme = contract.path.parent / "README.md"
        if readme.is_file():
            for name in required_samples(contract):
                if f"](samples/{name}.json)" not in readme.read_text():
                    error(
                        readme,
                        f"нет ссылки на samples/{name}.json (docs/project/contracts/files.md, «README сущности»)",
                    )
            text, problems = render(readme)
            for problem in problems:
                error(readme, problem)
            if not problems and text != readme.read_text():
                mismatch(readme, readme.read_text(), text, "блок образца не совпадает с файлом: python3 tools/sync.py")


def check_screens(registry):  # noqa: ANN001, ANN201
    """Демо-экраны: модель в формате образцов с корнем-компонентом слоя components.

    Формат — docs/project/architecture/bundle.md, «Демо-экраны».
    """
    if not SCREENS.is_dir():
        return
    roots = {c.name for c in registry if c.kind == "public" and c.layer == "components"}
    for path in sorted(filter(visible, SCREENS.iterdir())):
        if path.is_dir() or path.suffix != ".json":
            error(path, "в screens/ только файлы <имя>.json")
            continue
        if not LOWER_CAMEL.fullmatch(path.stem):
            error(path, "имя экрана не в lowerCamelCase")
        try:
            value = json.loads(path.read_text())
        except json.JSONDecodeError as e:
            error(path, f"некорректный JSON: {e}")
            continue
        if not (isinstance(value, dict) and len(value) == 1 and next(iter(value)) in roots):
            error(path, f"экран записывается объектом с одним ключом — компонентом: {', '.join(sorted(roots))}")
            continue
        if path.read_text() != dumps(value):
            mismatch(
                path,
                path.read_text(),
                dumps(value),
                "формат экрана не канонический: отступ 2, каждое поле на своей строке",
            )
        for problem in registry.model_errors(value, registry.by_id[COMPONENT], "модель"):
            error(path, problem)


# Пресеты (docs/project/figma/presets.md).

# Узел вложенного пресета (docs/project/figma/presets.md, «Описание пресета»).
PRESET_FIELDS = {"ref", "axes", "id", "layout"}


def preset_id(path):  # noqa: ANN001, ANN201, D103
    return path.relative_to(ROOT).with_suffix("").as_posix()


def model_nodes(node, components, at):  # noqa: ANN001, ANN201
    """Узлы модели варианта: (имя компонента или «preset», данные, путь); внутрь вложенного пресета не спускается."""
    if isinstance(node, list):
        for i, item in enumerate(node):
            yield from model_nodes(item, components, f"{at}[{i}]")
    elif isinstance(node, dict):
        if len(node) == 1 and next(iter(node)) in components | {"preset"}:
            name, data = next(iter(node.items()))
            yield name, data, f"{at}.{name}"
            if name == "preset":
                return
        for key, value in node.items():
            yield from model_nodes(value, components, f"{at}.{key}")


def numbers(node, at):  # noqa: ANN001, ANN201
    """Числа в модели — величины вместо имён (docs/project/figma/presets.md, «Правила пресета»)."""
    if isinstance(node, bool):
        return
    if isinstance(node, (int, float)):
        yield at
    elif isinstance(node, list):
        for i, item in enumerate(node):
            yield from numbers(item, f"{at}[{i}]")
    elif isinstance(node, dict):
        for key, value in node.items():
            yield from numbers(value, f"{at}.{key}")


def stand_in(registry, node, presets):  # noqa: ANN001, ANN201
    """Модель с узлами вложенных пресетов, заменёнными на min-образец их корня с id и layout узла: модель вложенного
    пресета проверяется в его файле.
    """  # noqa: D205
    if isinstance(node, list):
        return [stand_in(registry, item, presets) for item in node]
    if not isinstance(node, dict):
        return node
    if list(node) == ["preset"] and isinstance(node["preset"], dict):
        data = node["preset"]
        target = presets.get(data.get("ref"))
        root = registry.by_id.get(target["root"]) if target else None
        if root is None:
            return {
                "Container": generate(registry, registry.by_id["components/container/Container"], "min")["Container"]
            }
        model = generate(registry, root, "min")
        body = model[root.name]
        body.pop("id", None)
        body.update({key: data[key] for key in ("id", "layout") if key in data})
        return model
    return {key: stand_in(registry, value, presets) for key, value in node.items()}


def check_presets(registry, presets):  # noqa: ANN001, ANN201, C901, PLR0912, PLR0915
    """Описания пресетов: имена, ссылки, оси, модели вариантов, места со swap, циклы (docs/project/figma/presets.md)."""
    components = registry.components()
    ids = {c.id: c for c in components.values()}
    for path in sorted(PRESETS.rglob("*")) if PRESETS.is_dir() else []:
        if visible(path) and (path.parent != PRESETS or path.is_dir() or path.suffix != ".json"):
            error(
                path,
                "в figma/presets/ только файлы <Имя>.json, без вложенных каталогов "
                "(docs/project/figma/presets.md, «Описание пресета»)",
            )
    for path, expected in preset_generator.generate().items():
        if not path.exists():
            error(path, "нет описания с генератором: запусти python3 tools/presets.py")
        elif path.read_text() != expected:
            mismatch(
                path,
                path.read_text(),
                expected,
                "описание не совпадает с выводом tools/presets.py: правь генератор и запусти его "
                "(docs/project/figma/presets.md, «Описание пресета»)",
            )
    graph = {}
    for path, data in presets.items():
        key = preset_id(path)
        graph[key] = set()
        if data["name"] != path.stem:
            error(path, f"name «{data['name']}» не совпадает с именем файла")
        text = path.read_text()
        if text != dumps(data):
            mismatch(path, text, dumps(data), "формат описания не канонический: отступ 2, каждое поле на своей строке")
        root = ids.get(data["root"])
        if root is None:
            error(path, f"root «{data['root']}»: нет такого компонента")
        axes = data["axes"]
        layout = data.get("layout")
        used = [a for v in (layout or {}).values() for a in ([v] if isinstance(v, str) else v)]
        for axis in sorted(set(used) - set(axes)):
            error(path, f"layout: нет оси «{axis}»")
        for axis in sorted({a for a in used if used.count(a) > 1}):
            error(path, f"layout: ось «{axis}» указана больше одного раза")
        if layout is not None:
            for axis in [a for a in axes if a not in used]:
                error(
                    path,
                    f"layout: нет места для оси «{axis}» — в заданном layout все оси "
                    f"(docs/project/figma/presets.md, «Сборка плагином»)",
                )
        state = axes.get("state")
        if state is not None:
            if data["root"] != PRESSABLE:
                error(
                    path,
                    "axes.state: ось state — только у пресета с корнем Pressable "
                    "(docs/project/figma/presets.md, «Описание пресета»)",
                )
            for value in [v for v in state if v not in CONTROL_STATES]:
                error(
                    path,
                    f"axes.state: «{value}» — не состояние контекста control "
                    "(docs/project/figma/mapping.md, «Состояния оформления»)",
                )
            if "default" not in state:
                error(path, "axes.state: нет значения default (docs/project/figma/presets.md, «Описание пресета»)")
            known = [v for v in state if v in CONTROL_STATES]
            if known != sorted(known, key=CONTROL_STATES.index):
                error(
                    path,
                    f"axes.state: порядок значений — {', '.join(CONTROL_STATES)} "
                    f"(docs/project/figma/mapping.md, «Состояния оформления»)",
                )
        seen = set()
        places = {}  # id места → [(имя узла, ссылка, путь)]
        for i, variant in enumerate(data["variants"]):
            at = f"variants[{i}]"
            values = variant["axes"]
            for axis in sorted(set(values) - set(axes)):
                error(path, f"{at}.axes: нет оси «{axis}»")
            for axis in [a for a in axes if a not in values]:
                error(path, f"{at}.axes: не задана ось «{axis}»")
            for axis, value in values.items():
                if axis in axes and value not in axes[axis]:
                    error(path, f"{at}.axes.{axis}: «{value}» нет среди значений оси")
            combination = tuple(values.get(a) for a in axes)
            if combination in seen:
                error(path, f"{at}.axes: сочетание уже есть в другом варианте")
            seen.add(combination)
            model = variant["model"]
            if root is not None and list(model) != [root.name]:
                error(path, f"{at}.model: корень — компонент root «{root.name}»")
            if state is not None and isinstance(model.get("Pressable"), dict) and "enabled" in model["Pressable"]:
                error(
                    path,
                    f"{at}.model.Pressable.enabled: состояние задаёт ось state, enabled не задаётся "
                    f"(docs/project/figma/presets.md, «Описание пресета»)",
                )
            for number in numbers(model, f"{at}.model"):
                error(
                    path, f"{number}: число — величина вместо имени (docs/project/figma/presets.md, «Правила пресета»)"
                )
            for name, node, node_at in model_nodes(model, set(components), f"{at}.model"):
                if not isinstance(node, dict):
                    continue
                if name == "preset":
                    for extra in sorted(set(node) - PRESET_FIELDS):
                        error(path, f"{node_at}: поле «{extra}» не допускается")
                    ref = node.get("ref")
                    if not isinstance(ref, str) or ref not in presets_by_id(presets):
                        error(path, f"{node_at}.ref «{ref}»: нет такого пресета")
                        ref = None
                    else:
                        graph[key].add(ref)
                        target = presets_by_id(presets)[ref]
                        chosen = node.get("axes")
                        if not any(v["axes"] == chosen for v in target["variants"]):
                            error(path, f"{node_at}.axes: нет такого варианта в {ref}")
                else:
                    ref = components[name].id
                if isinstance(node.get("id"), str):
                    places.setdefault(node["id"], []).append((name, ref, node_at))
            for problem in registry.model_errors(
                stand_in(registry, model, presets_by_id(presets)), registry.by_id[COMPONENT], f"{at}.model"
            ):
                error(path, problem)
        examples = [tuple(sorted(e.items())) for e in data.get("examples", [])]
        for i, example in enumerate(examples):
            if example in examples[:i]:
                error(path, f"examples[{i}]: пример уже есть")
            elif not any(tuple(sorted(v["axes"].items())) == example for v in data["variants"]):
                error(
                    path,
                    f"examples[{i}]: нет такого варианта пресета (docs/project/figma/presets.md, «Описание пресета»)",
                )
        for place, allowed in data.get("swaps", {}).items():
            graph[key].update(r for r in allowed if r.startswith("figma/presets/"))
            for ref in allowed:
                if ref.startswith("figma/presets/"):
                    if ref not in presets_by_id(presets):
                        error(path, f"swaps.{place}: «{ref}» — нет такого пресета")
                elif ref not in ids or ref in FRAMES:
                    error(path, f"swaps.{place}: «{ref}» — не компонент с Figma-компонентом")
            if place not in places:
                error(path, f"swaps.{place}: нет места с таким id ни в одном варианте")
            for name, ref, node_at in places.get(place, []):
                if ref in FRAMES:
                    error(path, f"{node_at}: место со swap — экземпляр, а не {name}")
                elif ref is not None and ref not in allowed:
                    error(path, f"{node_at}: {ref} нет в swaps.{place}")
    for cycle in cycles(graph):
        error(PRESETS, f"цикл ссылок между пресетами: {' → '.join(cycle)}")


def presets_by_id(presets):  # noqa: ANN001, ANN201, D103
    return {preset_id(path): data for path, data in presets.items()}


def cycles(graph):  # noqa: ANN001, ANN201
    """Циклы ссылок, каждый — один раз, начиная с меньшего идентификатора."""
    found = set()

    def visit(node, stack):  # noqa: ANN001, ANN202
        if node in stack:
            cycle = stack[stack.index(node) :]
            start = cycle.index(min(cycle))
            found.add(tuple(cycle[start:] + cycle[:start]))
            return
        for target in sorted(graph.get(node, ())):
            visit(target, stack + [node])  # noqa: RUF005

    for node in sorted(graph):
        visit(node, [])
    return [list(c) + [c[0]] for c in sorted(found)]  # noqa: RUF005


def check_idea(registry):  # noqa: ANN001, ANN201
    """Сопоставление схем в IDE перечисляет все контракты."""
    expected = idea.json_schemas(registry)
    actual = idea.PATH.read_text() if idea.PATH.is_file() else ""
    if actual != expected:
        mismatch(idea.PATH, actual, expected, "сопоставление схем в IDE устарело: python3 tools/sync.py")


# Поддержка платформ (docs/project/contracts/release.md, «Поддержка платформ»).


def parse_status(value):  # noqa: ANN001, ANN201, D103
    if isinstance(value, str):
        return value, None
    version = value.get("version")
    return value["status"], tuple(int(part) for part in version.split(".")) if version else None


def inherit(parent, release_versions):  # noqa: ANN001, ANN201
    """Действующие статусы вложенного уровня и нарушения ограничений.

    Правила — docs/project/contracts/release.md, «Наследование статусов».
    """
    result, problems = dict(parent), []
    for platform, value in (release_versions or {}).items():
        status, version = parse_status(value)
        parent_status, parent_version = parent.get(platform, (None, None))
        if parent_status and STATUS_RANK[status] < STATUS_RANK[parent_status]:
            problems.append(f"{platform}: {status} доступнее родителя ({parent_status})")
        if version and parent_version and version < parent_version:
            problems.append(f"{platform}: версия {value['version']} меньше версии родителя")
        result[platform] = (status, version or parent_version)
    return result, problems


def check_release_versions(registry):  # noqa: ANN001, ANN201, C901, D103
    for contract in registry:
        own = contract.data.get("releaseVersions")
        if contract.kind == "public" and set(own or {}) != set(PLATFORMS):
            error(contract.path, "публичный контракт указывает releaseVersions для android, ios и figma")
        elif contract.kind == "helper" and own:
            error(contract.path, "вспомогательное определение не указывает releaseVersions на уровне контракта")
        elif contract.kind == "internal" and any("releaseVersions" in node for node in walk(contract.data)):
            error(
                contract.path,
                "внутренний контракт не указывает releaseVersions "
                "(docs/project/contracts/files.md, «Структура каталогов»)",
            )

    seen = set()

    def visit(contract, statuses, via):  # noqa: ANN001, ANN202
        """Уровни контракта относительно родителя; по ссылкам — до публичного контракта («Наследование статусов»)."""
        key = (contract.path, tuple(sorted(statuses.items())))
        if key in seen:
            return
        seen.add(key)

        def level(name, node):  # noqa: ANN001, ANN202
            result, problems = inherit(statuses, node.get("releaseVersions"))
            for problem in problems:
                error(contract.path, f"«{name}»: {problem}" + (f", ссылка {via}" if via else ""))
            return result

        def follow(ref, result, name, inline=False):  # noqa: ANN001, ANN202, FBT002
            target = registry.resolve(contract, ref)
            if target and (inline or target.kind == "helper"):
                visit(target, result, f"{contract.name}.{name}")

        for prop in contract.data.get("properties", []):
            ref = prop.get("$ref") or prop.get("items", {}).get("$ref")
            follow(ref, level(prop["name"], prop), prop["name"])
        for value in contract.data.get("values", []):
            level(value["name"], value)
        for element in contract.data.get("oneOf", []):
            name = element.get("name") or element.get("$ref")
            follow(element.get("$ref"), level(name, element), name, element.get("inline", False))

    for contract in registry:
        if contract.kind == "public" and "releaseVersions" in contract.data:
            visit(contract, inherit({}, contract.data["releaseVersions"])[0], None)


def check_figma_unrepresentable(registry, contract):  # noqa: ANN001, ANN201, D103
    for prop in contract.data.get("properties", []):
        target = registry.resolve(contract, prop.get("$ref") or prop.get("items", {}).get("$ref"))
        if target and target.id in FIGMA_UNREPRESENTABLE:
            status = prop.get("releaseVersions", {}).get("figma")
            if status != "willNotBeReleased":
                error(
                    contract.path, f"свойство «{prop['name']}» не отображается в Figma: нужен figma: willNotBeReleased"
                )


# Типы по ссылкам, варианты, компоненты (docs/project/contracts/format.md, «Свойства», «Композиция типов»).


def check_sample_hints(registry, contract):  # noqa: ANN001, ANN201
    """Подсказки sample — допустимые значения своего типа (docs/project/contracts/files.md, «Образцы»)."""
    if "sample" in contract.data:
        for problem in registry.value_errors(contract.data["sample"], contract, "sample"):
            error(contract.path, problem)
    for prop in contract.data.get("properties", []):
        if "sample" in prop:
            for problem in registry.property_value_errors(contract, prop, prop["sample"], f"«{prop['name']}».sample"):
                error(contract.path, problem)
    for element in contract.data.get("oneOf", []):
        if "sample" in element:
            for problem in registry.value_errors(element["sample"], element["type"], f"«{element['name']}».sample"):
                error(contract.path, problem)


def duplicates(names):  # noqa: ANN001, ANN201, D103
    return sorted({name for name in names if names.count(name) > 1})


def check_types(registry, contract):  # noqa: ANN001, ANN201, C901, D103, PLR0912
    for prop in contract.data.get("properties", []):
        if prop.get("uniqueVariants"):
            target = registry.resolve(contract, prop["items"].get("$ref"))
            if target is None or target.type != "oneOf":
                error(
                    contract.path,
                    f"«{prop['name']}»: uniqueVariants только у массива элементов oneOf "
                    "(docs/project/contracts/format.md, «Массивы»)",
                )
        if "defaultsTo" in prop:
            other = next((p for p in contract.data["properties"] if p["name"] == prop["defaultsTo"]), None)
            if other is None or other is prop:
                error(
                    contract.path,
                    f"«{prop['name']}»: defaultsTo — соседнее свойство этого объекта "
                    "(docs/project/contracts/format.md, «Свойства»)",
                )
            elif not other["required"]:
                error(
                    contract.path,
                    f"«{prop['name']}»: defaultsTo ссылается только на обязательное свойство "
                    "(docs/project/contracts/format.md, «Свойства»)",
                )
            elif "defaultsTo" in other:
                error(
                    contract.path,
                    f"«{prop['name']}»: defaultsTo ссылается на «{other['name']}» с defaultsTo — цепочек нет "
                    "(docs/project/contracts/format.md, «Свойства»)",
                )
            elif {k: prop.get(k) for k in ("type", "items")} != {
                k: other.get(k) for k in ("type", "items")
            } or registry.resolve(contract, prop.get("$ref")) is not registry.resolve(contract, other.get("$ref")):
                error(
                    contract.path,
                    f"«{prop['name']}»: тип не совпадает с типом «{other['name']}» "
                    "(defaultsTo, docs/project/contracts/format.md, «Свойства»)",
                )
        if "default" in prop:
            target = registry.resolve(contract, prop.get("$ref"))
            if prop.get("type") in ("array", "payload") or (target is not None and target.type == "base"):
                error(
                    contract.path,
                    f"«{prop['name']}»: default не указывается у array, ссылки на base и payload "
                    "(docs/project/contracts/format.md, «Свойства»)",
                )
            else:
                for problem in registry.property_value_errors(
                    contract, prop, prop["default"], f"«{prop['name']}».default"
                ):
                    error(contract.path, problem)
    for element in contract.data.get("oneOf", []):
        target = registry.resolve(contract, element.get("$ref"))
        if element.get("inline") and target and target.type != "enum":
            error(
                contract.path,
                f"«{element['$ref']}»: inline ссылается только на enum "
                "(docs/project/contracts/format.md, «Композиция типов»)",
            )
    for name in duplicates([v.name for v in registry.variants(contract)]):
        error(contract.path, f"вариант «{name}» после разворачивания встречается больше одного раза")
    for name in duplicates([p["name"] for p in registry.properties(contract)]):
        error(contract.path, f"свойство «{name}» встречается больше одного раза (с учётом свойств базовой модели)")


def check_reference_cycles(registry):  # noqa: ANN001, ANN201
    """Цикл ссылок контрактов (`$ref` свойств, `items`, элементы `oneOf`) проходит через контракт типа base
    (docs/project/contracts/format.md, «Ссылки на другие контракты»): цикл в графе без базовых моделей — ошибка;
    `extends` ребром не считается.
    """  # noqa: D205
    graph = {}
    for contract in registry:
        if contract.type == "base":
            continue
        refs = [p.get("$ref") or p.get("items", {}).get("$ref") for p in contract.data.get("properties", [])]
        refs += [e.get("$ref") for e in contract.data.get("oneOf", [])]
        targets = {registry.resolve(contract, ref) for ref in refs}
        graph[contract.id] = {t.id for t in targets if t is not None and t.type != "base"}
    for cycle in cycles(graph):
        error(
            registry.by_id[cycle[0]].path,
            f"цикл ссылок без базовой модели: {' → '.join(cycle)} "
            "(docs/project/contracts/format.md, «Ссылки на другие контракты»)",
        )


def check_component(registry, contract):  # noqa: ANN001, ANN201, D103
    is_component = contract.kind == "public" and contract.layer == "components"
    if is_component and "extends" not in contract.data:
        error(
            contract.path,
            "публичный контракт components/ указывает extends и appearanceContext "
            "(docs/project/contracts/format.md, «Компоненты и базовая модель»)",
        )
    if not is_component and "extends" in contract.data:
        error(
            contract.path,
            "extends допустим только у публичных контрактов components/ "
            "(docs/project/contracts/format.md, «Компоненты и базовая модель»)",
        )
    if "extends" not in contract.data:
        return
    if registry.base(contract) is None:
        error(
            contract.path,
            "extends ссылается только на контракт типа base "
            "(docs/project/contracts/format.md, «Компоненты и базовая модель»)",
        )
    appearance = registry.by_id.get(APPEARANCE)
    allowed = {v.name for v in registry.variants(appearance)} if appearance else set()
    for name in contract.data["appearanceContext"]:
        if name not in allowed:
            error(contract.path, f"appearanceContext: «{name}» — не вариант Appearance")
    if "selectable" in contract.data["appearanceContext"]:
        selected = next((p for p in contract.data.get("properties", []) if p["name"] == "selected"), None)
        if not selected or selected.get("type") != "boolean" or not selected["required"]:
            error(contract.path, "при контексте selectable нужно обязательное свойство selected типа boolean")


# Файлы значений и темы (docs/project/contracts/values.md).


def value_type(path, data, registry):  # noqa: ANN001, ANN201
    """Тип величин файла: примитивный тип или Contract; None, если ссылка не разрешилась."""
    kind = data["valueType"]
    return kind if isinstance(kind, str) else registry.by_id.get(ref_id(path, kind["$ref"]))


def values_file(theme_file, target):  # noqa: ANN001, ANN201
    """Файл значений контракта target для алиаса из theme_file (docs/project/contracts/values.md, «Алиасы» и «Темы»)."""
    if target.kind == "internal":
        return target.path.with_name(f"{target.name}.values.json")
    candidate = theme_file.parent / f"{target.name}.values.json"
    return candidate if candidate.is_file() else THEMES / "default" / candidate.name


def check_values(registry, values, path, data):  # noqa: ANN001, ANN201, C901, D103, PLR0912
    target = registry.by_id.get(ref_id(path, data["$ref"]))
    if target is None:
        return
    if target.kind == "helper":
        error(path, f"$ref на вспомогательное определение {target.name}, а не на публичный или внутренний контракт")
    expected = (target.path.parent if target.kind == "internal" else path.parent) / f"{target.name}.values.json"
    if path != expected or (target.kind == "public" and path.parent.parent != THEMES):
        error(
            path,
            f"файл значений {target.name} располагается в каталоге темы"
            f"{' рядом с контрактом' if target.kind == 'internal' else ''} "
            "(docs/project/contracts/values.md, «Файл значений»)",
        )

    kind = value_type(path, data, registry)
    if isinstance(kind, Contract) and kind.type != "object":
        error(path, f"valueType ссылается на {kind.name} типа {kind.type}, а не object")
        return

    keys = {v.name for v in registry.variants(target) if not v.has_data}
    for name in duplicates([mode["name"] for mode in data["modes"]]):
        error(path, f"режим «{name}» встречается больше одного раза")
    for mode in data["modes"]:
        present = set(mode["values"])
        if keys - present:
            error(path, f"режим «{mode['name']}»: нет величин вариантов {', '.join(sorted(keys - present))}")
        if present - keys:
            extra = ", ".join(sorted(present - keys))
            error(path, f"режим «{mode['name']}»: не варианты без данных {target.name}: {extra}")
        for key, value in mode["values"].items():
            at = f"режим «{mode['name']}»: «{key}»"
            if isinstance(value, dict) and "$ref" in value:
                check_alias(registry, values, path, mode["name"], value, at)
            elif kind is not None:
                for problem in registry.value_errors(value, kind, key):
                    error(path, f"режим «{mode['name']}»: {problem}")
                if isinstance(value, dict) and isinstance(value.get("source"), str):
                    check_resource(path, value["source"], target.id == ICON, at)


def check_resource(path, source, is_icon, at):  # noqa: ANN001, ANN201
    """Файл ресурса темы существует (docs/project/contracts/values.md, «Темы»); рисунок символа — одноцветный SVG."""
    file = path.parent / source
    if not file.is_file():
        error(path, f"{at}: нет файла {source}")
    elif is_icon:
        for problem in svg_problems(file):
            error(path, f"{at}: {source}: {problem}")


def svg_problems(file):  # noqa: ANN001, ANN201, D103
    try:
        root = ElementTree.parse(file).getroot()  # noqa: S314
    except ElementTree.ParseError as e:
        return [f"некорректный SVG: {e}"]
    problems, colors = [], set()
    box = (root.get("viewBox") or "").replace(",", " ").split()
    if len(box) != 4 or box[2] != box[3]:  # noqa: PLR2004
        problems.append(f"viewBox «{root.get('viewBox')}» не квадратный")
    for node in root.iter():
        tag = node.tag.rsplit("}", 1)[-1]
        if tag == "image":
            problems.append("растровая вставка <image>")
        if tag in ("linearGradient", "radialGradient", "pattern"):
            problems.append(f"заливка <{tag}>: рисунок символа одноцветный")
        style = dict(part.split(":", 1) for part in (node.get("style") or "").split(";") if ":" in part)
        style = {key.strip(): value.strip() for key, value in style.items()}
        for paint in SVG_PAINTS:
            value = (node.get(paint) or style.get(paint) or "").strip().lower()
            if value and value not in SVG_NO_PAINT:
                colors.add(value)
    if len(colors) > 1:
        problems.append(f"несколько цветов: {', '.join(sorted(colors))}")
    return list(dict.fromkeys(problems))


def check_alias(registry, values, path, mode_name, alias, at):  # noqa: ANN001, ANN201, PLR0913, PLR0917
    """Алиас разрешается, без циклов, с тем же valueType (docs/project/contracts/values.md, «Алиасы»)."""
    origin, kind, seen = path, value_type(path, values[path], registry), set()
    while True:
        target = registry.by_id.get(ref_id(path, alias["$ref"]))
        if target is None:
            return
        path = values_file(path, target)
        if path not in values:
            error(origin, f"{at}: нет файла значений {path.relative_to(ROOT)}")
            return
        data = values[path]
        mode = next((m for m in data["modes"] if m["name"] == mode_name), data["modes"][0])
        where = f"{path.relative_to(ROOT)}, режим «{mode['name']}»"
        if (path, mode["name"], alias["value"]) in seen:
            error(origin, f"{at}: циклическая ссылка алиасов через {where}")
            return
        seen.add((path, mode["name"], alias["value"]))
        if value_type(path, data, registry) != kind:
            error(origin, f"{at}: valueType цели алиаса ({where}) отличается")
            return
        if alias["value"] not in mode["values"]:
            error(origin, f"{at}: нет варианта «{alias['value']}» в {where}")
            return
        alias = mode["values"][alias["value"]]
        if not (isinstance(alias, dict) and "$ref" in alias):
            return


def check_themes(registry, values):  # noqa: ANN001, ANN201, D103
    default = THEMES / "default"
    for contract in registry:
        if contract.kind == "public" and contract.layer == "foundation":  # noqa: SIM102
            if default / f"{contract.name}.values.json" not in values:
                error(contract.path, "нет файла значений в теме default (docs/project/contracts/values.md, «Темы»)")
    for path, data in values.items():
        if path.parent.parent != THEMES or path.parent == default:
            continue
        base = values.get(default / path.name)
        names = {mode["name"] for mode in data["modes"]}
        missing = [mode["name"] for mode in base["modes"] if mode["name"] not in names] if base else []
        if missing:
            error(path, f"нет режимов темы default: {', '.join(missing)} (docs/project/contracts/values.md, «Темы»)")


def check_figma_foundation(registry, values, figma):  # noqa: ANN001, ANN201, C901, PLR0912
    """figma.json foundation-сущностей с примитивным valueType.

    Формат — docs/project/figma/figma-json.md, «Файл foundation-сущности».
    """
    default = THEMES / "default"
    for contract in registry:
        if contract.kind != "public" or contract.layer != "foundation":
            continue
        data = values.get(default / f"{contract.name}.values.json")
        path = contract.entity / "figma.json"
        primitive = data is not None and isinstance(data["valueType"], str)
        if not primitive:
            if path in figma:
                error(
                    path,
                    "файл нужен только сущности с примитивным valueType "
                    "(docs/project/figma/figma-json.md, «Файл foundation-сущности»)",
                )
            continue
        if path not in figma:
            error(
                contract.path,
                f"нет {path.name}: scopes переменных (docs/project/figma/figma-json.md, «Файл foundation-сущности»)",
            )
            continue
        project = figma[path]
        if not isinstance(project, dict):
            error(path, "ожидается объект")
            continue
        for extra in sorted(project.keys() - FIGMA_FOUNDATION_FIELDS):
            error(path, f"поле «{extra}» не определено (docs/project/figma/figma-json.md, «Файл foundation-сущности»)")
        if project.get("$ref") != contract.name:
            error(path, f"$ref «{project.get('$ref')}», ожидается «{contract.name}»")
        kind = FIGMA_VARIABLE_TYPE[data["valueType"]]
        scopes = project.get("scopes")
        if not (isinstance(scopes, list) and scopes and all(isinstance(scope, str) for scope in scopes)):
            error(path, "scopes — непустой список строк")
        else:
            for scope in duplicates(scopes):
                error(path, f"scope «{scope}» встречается больше одного раза")
            for scope in scopes:
                if scope not in FIGMA_SCOPES[kind]:
                    error(path, f"scope «{scope}» недопустим для переменных {kind}")
        if "publish" in project and not isinstance(project["publish"], bool):
            error(path, "publish — boolean")


def figma_mapping(registry, owner, prop):  # noqa: ANN001, ANN201, C901, PLR0911
    """Свойство Figma по умолчанию и допустимые переопределения.

    Правила — docs/project/figma/mapping.md, «Отображение свойств».
    """
    kind = prop.get("type")
    if kind == "boolean":
        return "boolean", {"variant", "override", "state"}
    if kind == "string":
        return "text", set()
    if kind in ("integer", "float"):
        return None, {"variant", "override"}
    target = registry.resolve(owner, prop.get("$ref"))
    if target is None:
        return None, set()
    if "extends" in target.data:
        return "instanceSwap", {"layer"}
    if target.type == "enum":
        return "variant", {"mode", "override"}
    if target.type in ("object", "base"):
        return None, {"override", "layer", "render"}
    if target.type != "oneOf":
        return None, set()
    variants = registry.variants(target)
    if any(v.target == "string" for v in variants):
        return None, {"text"}
    if all(not v.has_data for v in variants):
        return "variant", {"mode", "override"}
    return None, {"override"}


def check_filled(registry, path, contract, own, samples, sample):  # noqa: ANN001, ANN201, ARG001, PLR0913, PLR0917
    """Variant filled: образцы с пустым и непустым value.

    Правила — docs/project/figma/mapping.md, «Состояния оформления».
    """
    owner, prop = own.get("value", (None, {}))
    target = registry.resolve(owner, prop.get("$ref")) if owner else None
    if target is None or not any(v.target == "string" for v in registry.variants(target)):
        error(path, f"variants.{FILLED}: только у компонента со свойством value — oneOf с вариантом string")
        return
    if not isinstance(samples, dict) or not samples:
        error(path, f"variants.{FILLED}: непустой объект «значение → образец»")
        return
    for value, sample_name in samples.items():
        if value not in ("false", "true"):
            error(path, f"variants.{FILLED}: «{value}» — не значение (false, true)")
            continue
        model = sample(sample_name, f"variants.{FILLED}.{value}")
        if model is None:
            continue
        text = model.get("value", prop.get("default"))
        filled = isinstance(text, dict) and any(isinstance(v, str) and v for v in text.values())
        if str(filled).lower() != value:
            error(path, f"variants.{FILLED}.{value}: у образца {sample_name} value {'не ' if not filled else ''}пустое")


def check_figma_components(registry, figma):  # noqa: ANN001, ANN201, C901, PLR0912, PLR0915
    """figma.json компонентов: образцы и переопределения свойств (docs/project/figma/figma-json.md)."""
    for contract in registry:
        if contract.kind != "public" or "extends" not in contract.data or contract.id in FRAMES:
            continue
        if contract.data.get("releaseVersions", {}).get("figma") == "willNotBeReleased":
            continue
        path = contract.entity / "figma.json"
        project = figma.get(path)
        if not isinstance(project, dict):
            error(
                contract.path,
                f"нет {path.name}: образец Figma-компонента "
                "(docs/project/figma/figma-json.md, «Файл Figma-компонента»)",
            )
            continue
        for extra in sorted(project.keys() - FIGMA_COMPONENT_FIELDS):
            error(path, f"поле «{extra}» не определено (docs/project/figma/figma-json.md, «Файл Figma-компонента»)")
        if project.get("$ref") != contract.name:
            error(path, f"$ref «{project.get('$ref')}», ожидается «{contract.name}»")
        if ("sample" in project) == ("variants" in project):
            error(
                path,
                "задаётся ровно одно из полей sample и variants "
                "(docs/project/figma/figma-json.md, «Файл Figma-компонента»)",
            )
        if "iconSample" in project and contract.name != "Text":
            error(path, "iconSample — только у Text (docs/project/figma/render.md, «Текст с символами»)")
        own = {
            prop["name"]: (owner, prop) for owner, prop in registry.declared_properties(contract) if owner is contract
        }

        def sample(name, at):  # noqa: ANN001, ANN202
            """Модель образца или None; корень — этот компонент без индикаторов.

            Образцы — docs/project/figma/figma-json.md, «Образцы».
            """
            file = contract.path.parent / "samples" / f"{name}.json" if isinstance(name, str) else None  # noqa: B023
            if file is None or not file.is_file():
                error(path, f"{at}: нет образца samples/{name}.json")  # noqa: B023
                return None
            model = json.loads(file.read_text()).get(contract.name, {})  # noqa: B023
            if "indicators" in model:
                error(
                    path,  # noqa: B023
                    f"{at}: образец {name} с индикаторами: они в Figma-компоненты не входят "
                    f"(docs/project/figma/figma-json.md, «Образцы»)",
                )
            return model

        for key in ("sample", "iconSample"):
            if key in project:
                sample(project[key], key)
        variants = project.get("variants", {})
        if not isinstance(variants, dict) or len(variants) > 1:
            error(path, "variants — объект с одним свойством (docs/project/figma/figma-json.md, «Образцы»)")
            variants = {}
        for name, samples in variants.items():
            if name == FILLED:
                check_filled(registry, path, contract, own, samples, sample)
                continue
            if name not in own:
                error(path, f"variants: «{name}» — не свойство {contract.name}")
                continue
            owner, prop = own[name]
            target = registry.resolve(owner, prop.get("$ref"))
            allowed = [v.name for v in registry.variants(target)] if target else []
            if not prop["required"]:
                allowed.append("none")
            if not isinstance(samples, dict) or not samples:
                error(path, f"variants.{name}: непустой объект «значение → образец»")
                continue
            for value, sample_name in samples.items():
                if value not in allowed:
                    error(path, f"variants.{name}: «{value}» — не значение свойства ({', '.join(allowed)})")
                    continue
                model = sample(sample_name, f"variants.{name}.{value}")
                if model is None:
                    continue
                actual = model.get(name, prop.get("default", "none"))
                actual = list(actual)[0] if isinstance(actual, dict) else actual  # noqa: RUF015
                if actual != value:
                    error(path, f"variants.{name}.{value}: у образца {sample_name} значение «{actual}»")
        properties = project.get("properties", {})
        for name in sorted(own.keys() & FIGMA_RESERVED):
            error(
                contract.path,
                f"свойство «{name}»: имя зарезервировано для variant Figma "
                "(docs/project/figma/mapping.md, «Состояния оформления»)",
            )
        check_figma_properties(registry, path, contract.name, own, properties, variants, "properties")


def check_figma_properties(registry, path, owner_name, own, properties, variants, at):  # noqa: ANN001, ANN201, C901, PLR0913, PLR0917
    """Переопределения свойств figma.json, в том числе у as: layer.

    Правила — docs/project/figma/figma-json.md, «Переопределения свойств».
    """
    if not isinstance(properties, dict):
        error(path, f"{at}: объект «свойство → переопределение»")
        return
    for name, override in properties.items():
        if name not in own:
            error(path, f"{at}: «{name}» — не собственное свойство {owner_name}")
            continue
        if name in variants:
            error(
                path,
                f"{at}: «{name}» уже задан в variants (docs/project/figma/figma-json.md, «Переопределения свойств»)",
            )
        owner, prop = own[name]
        _, allowed = figma_mapping(registry, owner, prop)
        kind = override.get("as") if isinstance(override, dict) else override
        if kind not in allowed:
            error(
                path,
                f"{at}.{name}: as «{kind}» недопустимо, допустимо: {', '.join(sorted(allowed)) or 'нет'} "
                f"(docs/project/figma/mapping.md, «Отображение свойств»)",
            )
            continue
        for extra in sorted(override.keys() - {"as", "values", "properties"}):
            error(
                path,
                f"{at}.{name}: поле «{extra}» не определено "
                "(docs/project/figma/figma-json.md, «Переопределения свойств»)",
            )
        if "properties" not in override:
            continue
        target = registry.resolve(owner, prop.get("$ref"))
        if kind != "layer" or target is None or "extends" in target.data:
            error(
                path,
                f"{at}.{name}: вложенные properties — только у as: layer объекта, не компонента "
                f"(docs/project/figma/figma-json.md, «Переопределения свойств»)",
            )
            continue
        nested = {p["name"]: (target, p) for p in target.data["properties"]}
        check_figma_properties(
            registry, path, target.name, nested, override["properties"], {}, f"{at}.{name}.properties"
        )
    for name, (owner, prop) in own.items():
        default, _ = figma_mapping(registry, owner, prop)
        hidden = prop.get("releaseVersions", {}).get("figma") == "willNotBeReleased"
        if default is None and not hidden and name not in properties and name not in variants:
            error(
                path,
                f"{at}: свойство «{name}» не отображается в Figma: нужно переопределение или "
                f"figma: willNotBeReleased (docs/project/figma/mapping.md, «Правила отображения»)",
            )


def check_elements(registry, elements):  # noqa: ANN001, ANN201, C901
    """Элементы оформления документации: шаблон-модель с дырками.

    Формат — docs/project/figma/documentation.md, «Библиотека оформления».
    """
    kind = registry.by_id.get(COMPONENT)
    for path, data in elements.items():
        if not LOWER_CAMEL.fullmatch(path.stem):
            error(path, "имя элемента не в lowerCamelCase")
        if not isinstance(data, dict) or set(data) != {"holes", "model"} or not isinstance(data["holes"], dict):
            error(
                path,
                "ожидается объект с полями holes и model "
                "(docs/project/figma/documentation.md, «Библиотека оформления»)",
            )
            continue
        if path.parent.name == DEMOS and data["holes"]:
            error(
                path,
                "у демонстрации нет дырок: holes пустой (docs/project/figma/documentation.md, «Библиотека оформления»)",
            )
        if path.read_text() != dumps(data):
            mismatch(
                path, path.read_text(), dumps(data), "формат не канонический: отступ 2, каждое поле на своей строке"
            )
        samples = {}
        for name, hole in data["holes"].items():
            if not isinstance(hole, dict) or hole.get("kind") not in HOLE_KINDS or "sample" not in hole:
                error(path, f"дырка «{name}»: kind из {', '.join(sorted(HOLE_KINDS))} и sample")
                continue
            expected = {"text": str, "spans": list, "component": dict, "items": list}[hole["kind"]]
            if not isinstance(hole["sample"], expected):
                error(path, f"дырка «{name}»: sample не подходит к kind {hole['kind']}")
                continue
            samples[name] = hole["sample"]
        used = set(re.findall(r'"\$([A-Za-z0-9]+)"', json.dumps(data["model"], ensure_ascii=False)))
        for name in sorted(used - data["holes"].keys()):
            error(path, f"дырка «${name}» не объявлена в holes")
        for name in sorted(data["holes"].keys() - used):
            error(path, f"дырка «{name}» не используется в model")
        if used - samples.keys():
            continue
        for problem in registry.model_errors(fill(data["model"], samples), kind, "модель"):
            error(path, f"с подставленными sample: {problem}")


def check_previews(registry, values, elements):  # noqa: ANN001, ANN201
    """Превью величин: шаблон у каждой публичной foundation-сущности с файлом значений.

    Формат — docs/project/figma/documentation.md, «Библиотека оформления».
    """
    expected = {}
    for contract in registry:
        if (
            contract.kind == "public"
            and contract.layer == "foundation"
            and THEMES / "default" / f"{contract.name}.values.json" in values
        ):
            expected[contract.entity / PREVIEW] = contract
    for path, contract in sorted(expected.items()):
        if path not in elements:
            error(
                contract.path,
                f"нет превью величин {path.relative_to(ROOT)} "
                "(docs/project/figma/documentation.md, «Библиотека оформления»)",
            )
    for path in sorted(p for p in elements if p.name == PREVIEW):
        if path not in expected:
            error(path, "превью без публичной foundation-сущности с файлом значений")
        elif set(elements[path].get("holes", {})) != {"value"}:
            error(path, "у превью одна дырка value — имя варианта")


# Манифесты документации (docs/project/figma/manifest.md).

MANIFEST_SECTIONS = {
    "overview",
    "properties",
    "variants",
    "states",
    "layoutBehavior",
    "usage",
    "platformSupport",
    "history",
}
DEMO_SECTIONS = {"variants", "states", "layoutBehavior"}
COMPONENT_SECTIONS = {"overview", "properties", "variants", "usage", "platformSupport", "history"}
SAMPLE_SECTIONS = {"overview", "variants"}


def manifest_owners(registry):  # noqa: ANN001, ANN201
    """Сущности, у которых обязателен манифест: публичные компоненты и core, видимые в Figma.

    Источник — docs/project/figma/manifest.md, «Структура».
    """
    return {
        contract.entity / "docs.json": contract
        for contract in registry
        if contract.kind == "public"
        and contract.layer in ("components", "core")
        and contract.data.get("releaseVersions", {}).get("figma") != "willNotBeReleased"
    }


def sample_file(registry, owner, name):  # noqa: ANN001, ANN201
    """Файл образца по ссылке sample: `<имя>` своего компонента или `<Контракт>#<имя>`.

    Источник — docs/project/figma/manifest.md, «Примеры компонентов».
    """
    if not isinstance(name, str):
        return None
    contract, _, name = name.rpartition("#")
    if contract:
        owner = next(
            (c for c in registry if c.kind == "public" and c.layer == "components" and c.name == contract), None
        )
    if owner is None or name in required_samples(owner):
        return None
    file = owner.path.parent / "samples" / f"{name}.json"
    return file if file.is_file() else None


def check_manifests(registry, manifests, elements):  # noqa: ANN001, ANN201, C901, PLR0912, PLR0915
    """Манифесты: секции, примеры и наличие у каждой сущности, видимой в Figma.

    Источник — docs/project/figma/manifest.md, «Структура», «Секции по видам сущностей», «Примеры».
    """
    expected = manifest_owners(registry)
    for path, contract in sorted(expected.items()):
        if path not in manifests:
            error(
                contract.path,
                f"нет манифеста документации {path.name} (docs/project/figma/manifest.md, «Структура»)",
            )
    used = set()
    for path, data in sorted(manifests.items()):
        if path not in expected:
            error(
                path,
                "манифест есть только у публичных компонентов и сущностей core, видимых в Figma "
                "(docs/project/figma/manifest.md, «Структура»)",
            )
            continue
        if path.read_text() != dumps(data):
            mismatch(
                path, path.read_text(), dumps(data), "формат не канонический: отступ 2, каждое поле на своей строке"
            )
        if not isinstance(data, dict) or set(data) != {"$ref", "sections"} or not isinstance(data["sections"], list):
            error(
                path,
                "ожидается объект с полями $ref и sections (docs/project/figma/manifest.md, «Поля верхнего уровня»)",
            )
            continue
        owner = expected[path]
        if data["$ref"] != owner.name:
            error(path, f"$ref «{data['$ref']}»: ожидается «{owner.name}» — контракт рядом с манифестом")
        component = owner.layer == "components"
        types = COMPONENT_SECTIONS if component else MANIFEST_SECTIONS
        with_examples = SAMPLE_SECTIONS if component else DEMO_SECTIONS
        source, other = ("sample", "demo") if component else ("demo", "sample")
        ids = []
        for i, section in enumerate(data["sections"]):
            at = f"sections[{i}]"
            if not isinstance(section, dict) or section.get("type") not in types:
                error(
                    path,
                    f"{at}: type из {', '.join(sorted(types))} "
                    "(docs/project/figma/manifest.md, «Секции по видам сущностей»)",
                )
                continue
            kind = section["type"]
            allowed = (
                {"id", "type"}
                | (set() if kind == "overview" else {"title"})
                | ({"examples"} if kind in with_examples else set())
            )
            for extra in sorted(section.keys() - allowed):
                error(
                    path,
                    f"{at}: поле «{extra}» не допускается в секции {kind} "
                    "(docs/project/figma/manifest.md, «Секции по видам сущностей»)",
                )
            if not isinstance(section.get("id"), str) or not LOWER_CAMEL.fullmatch(section["id"]):
                error(path, f"{at}: id в lowerCamelCase (docs/project/figma/manifest.md, «Именование»)")
            else:
                ids.append(section["id"])
            if kind != "overview" and not isinstance(section.get("title"), str):
                error(path, f"{at}: нет title")
            if kind not in with_examples:
                continue
            examples = section.get("examples")
            if not isinstance(examples, list) or not examples:
                error(path, f"{at}: нет примеров examples")
                continue
            if kind == "overview" and len(examples) != 1:
                error(
                    path,
                    f"{at}: в Overview компонента ровно один основной пример "
                    "(docs/project/figma/manifest.md, «Секции по видам сущностей»)",
                )
            example_ids = []
            for j, example in enumerate(examples):
                where = f"{at}.examples[{j}]"
                if not isinstance(example, dict):
                    error(path, f"{where}: ожидается объект")
                    continue
                if other in example:
                    error(
                        path,
                        f"{where}: {other} не допускается у {'компонента' if component else 'core'}, "
                        f"пример — {source} (docs/project/figma/manifest.md, «Примеры»)",
                    )
                for extra in sorted(example.keys() - {"id", source, other, "caption"}):
                    error(
                        path,
                        f"{where}: поле «{extra}» не допускается (docs/project/figma/manifest.md, «Примеры»)",
                    )
                if not isinstance(example.get("id"), str) or not LOWER_CAMEL.fullmatch(example["id"]):
                    error(path, f"{where}: id в lowerCamelCase (docs/project/figma/manifest.md, «Именование»)")
                else:
                    example_ids.append(example["id"])
                if "caption" in example and not isinstance(example["caption"], str):
                    error(path, f"{where}: caption — строка")
                if component:
                    if sample_file(registry, owner, example.get("sample")) is None:
                        error(
                            path,
                            f"{where}: sample «{example.get('sample')}» — нет образца компонента; "
                            "min и max не используются (docs/project/figma/manifest.md, «Примеры компонентов»)",
                        )
                    continue
                demo = owner.entity / DEMOS / f"{example.get('demo')}.json"
                if not isinstance(example.get("demo"), str) or demo not in elements:
                    error(
                        path,
                        f"{where}: demo «{example.get('demo')}» — нет файла в {DEMOS}/ сущности "
                        "(docs/project/figma/manifest.md, «Демонстрации»)",
                    )
                else:
                    used.add(demo)
            for name in duplicates(example_ids):
                error(path, f"{at}: id примера «{name}» повторяется")
        for name in duplicates(ids):
            error(path, f"id секции «{name}» повторяется")
        kinds = [s.get("type") for s in data["sections"] if isinstance(s, dict)]
        if kinds.count("history") != 1 or kinds[-1] != "history":
            error(
                path,
                "секция history обязательна, одна и последняя "
                "(docs/project/figma/manifest.md, «Секции по видам сущностей»)",
            )
        if kinds.count("platformSupport") != 1 or kinds[-2:] != ["platformSupport", "history"]:
            error(
                path,
                "секция platformSupport обязательна, одна и стоит перед history "
                "(docs/project/figma/manifest.md, «Секции по видам сущностей»)",
            )
    for path in sorted(p for p in elements if p.parent.name == DEMOS and p not in used):
        error(path, "демонстрация не используется ни одним манифестом")


# Журнал изменений (docs/project/contracts/release.md, «Журнал изменений»).


def changelog_targets(registry, public):  # noqa: ANN001, ANN201
    """Пути target сущности: свойства, варианты и значения через точку от публичного контракта по ссылкам внутри
    каталога.
    """  # noqa: D205
    entity, result = public.entity, set()

    def visit(contract, prefix, seen):  # noqa: ANN001, ANN202
        if contract is None or contract.entity != entity or contract in seen:
            return
        seen = seen | {contract}
        for prop in contract.data.get("properties", []):
            result.add(prefix + prop["name"])
            ref = prop.get("$ref") or prop.get("items", {}).get("$ref")
            visit(registry.resolve(contract, ref), f"{prefix}{prop['name']}.", seen)
        for variant in registry.variants(contract):
            result.add(prefix + variant.name)
            if isinstance(variant.target, Contract):
                visit(variant.target, f"{prefix}{variant.name}.", seen)

    visit(public, "", frozenset())
    return result


def covers(outer, inner):  # noqa: ANN001, ANN201
    """Запись о target outer относится и к inner: та же цель, предок или сущность целиком."""
    return outer is None or inner == outer or inner.startswith(outer + ".")


def states(entry):  # noqa: ANN001, ANN201
    """Пути, состояние которых задаёт запись: (путь, есть ли он в контрактах); changed состояние не задаёт."""
    kind, target = entry["kind"], entry.get("target")
    if kind == "added":
        return [(target, True)]
    if kind == "removed":
        return [(target, False)]
    if kind == "renamed":
        return [(target, True), (entry["from"], False)]
    return []


def check_changelogs(registry, changelogs):  # noqa: ANN001, ANN201, C901, D103
    for entity in entities():
        name = pascal(entity.name)
        path = entity / "changelog.json"
        if not path.is_file():
            error(entity, f"нет журнала изменений {path.name} (docs/project/contracts/release.md, «Журнал изменений»)")
            continue
        data = changelogs.get(path)
        if data is None:
            continue
        if data["$ref"] != name:
            error(path, f"$ref «{data['$ref']}», ожидается публичный контракт каталога «{name}»")
        entries = data["entries"]
        for newer, older in zip(entries, entries[1:]):  # noqa: B905, RUF007
            if newer["date"] < older["date"]:
                error(path, f"дата {older['date']} после {newer['date']}: записи идут от новых к старым")
        public = registry.by_entity.get(entity)
        if public is None:
            continue
        targets = changelog_targets(registry, public)
        for i, entry in enumerate(entries):
            # Состояние цели определяет самая новая запись о её добавлении, удалении или переименовании.
            newer = [p for e in entries[:i] for p, _ in states(e)]
            for target, exists in states(entry) or [(entry.get("target"), True)]:
                if target is None or any(covers(p, target) for p in newer):
                    continue
                field = "from" if exists is False and entry["kind"] == "renamed" else "target"
                if not exists and target in targets:
                    error(path, f"{field} «{target}» удалён, но есть в контрактах каталога")
                elif exists and target not in targets:
                    error(path, f"{field} «{target}» нет в контрактах каталога")


def api(node):  # noqa: ANN001, ANN201
    """Контракт без полей, не влияющих на API (docs/project/contracts/release.md, «Журнал изменений»)."""
    if isinstance(node, dict):
        return {key: api(value) for key, value in node.items() if key not in NOT_API}
    if isinstance(node, list):
        return [api(value) for value in node]
    return node


def check_changelog_entries(base):  # noqa: ANN001, ANN201
    """Изменённый API контрактов каталога записан в журнал новой записью с issue; перенос формата — исключение."""
    fork = git("merge-base", base, "HEAD").strip()

    def parse(text):  # noqa: ANN001, ANN202
        try:
            return json.loads(text)
        except json.JSONDecodeError:
            return None  # о некорректном JSON сообщает основная проверка

    def old(path):  # noqa: ANN001, ANN202
        result = subprocess.run(["git", "show", f"{fork}:{path}"], cwd=ROOT, capture_output=True, text=True)  # noqa: PLW1510
        return parse(result.stdout) if result.returncode == 0 else None

    schema_format = json.loads((ROOT / "spec-versions.json").read_text())["schemaFormat"]
    if (old("spec-versions.json") or {}).get("schemaFormat") != schema_format:
        return
    old_files = [ROOT / f for f in git("ls-tree", "-r", "--name-only", fork, "--", CONTRACTS.name).split()]

    def entity_contracts(entity, files):  # noqa: ANN001, ANN202
        """Файлы контрактов сущности: главный в корне и вспомогательные в definitions/."""
        return [f for f in files if f.parent in (entity, entity / DEFINITIONS) and is_contract(f)]

    for entity in entities():
        path = entity / "changelog.json"
        current = [*entity.glob("*.json"), *entity.glob(f"{DEFINITIONS}/*.json")]
        now = {p.name: api(parse(p.read_text())) for p in entity_contracts(entity, current)}
        before = {p.name: api(old(p.relative_to(ROOT).as_posix())) for p in entity_contracts(entity, old_files)}
        if now == before or not path.is_file():
            continue
        entries = (parse(path.read_text()) or {}).get("entries")
        if not isinstance(entries, list):
            continue
        old_entries = (old(path.relative_to(ROOT).as_posix()) or {}).get("entries", [])
        if not any(isinstance(e, dict) and "issue" in e for e in entries if e not in old_entries):
            error(
                path,
                "контракты каталога изменили API, а новой записи с issue в журнале нет "
                "(docs/project/contracts/release.md, «Журнал изменений»)",
            )


def main():  # noqa: ANN201, C901, D103, PLR0912, PLR0915
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--base", help="git ref, с которым сравниваются контракты")
    args = parser.parse_args()

    contracts, values, figma, elements, manifests, changelogs, presets, referenced = [], {}, {}, {}, {}, {}, {}, set()
    for path in json_files():
        text = path.read_text(encoding="utf-8")
        try:
            data = json.loads(text)
        except json.JSONDecodeError as e:
            error(path, f"некорректный JSON: {e}")
            continue
        check_json_layout(path, text, data)
        if path.name.endswith(".schema.json") or is_sample(path) or is_screen(path):
            continue
        if is_element(path):
            elements[path] = data
            continue
        if is_preset(path):
            if check_structure(path, data, PRESET_SCHEMA):
                presets[path] = data
            continue
        check_refs(path, data)
        referenced.update(refs(path, data))
        service = path.is_relative_to(CONTRACTS) and path.name in SERVICE_FILES
        if service and path.name == "figma.json":
            figma[path] = data
        elif service and path.name == "docs.json":
            manifests[path] = data
        elif service and path.name == "changelog.json":
            if check_structure(path, data, CHANGELOG_SCHEMA):
                changelogs[path] = data
        elif path.name.endswith(".values.json"):
            if check_structure(path, data, VALUES_SCHEMA):
                values[path] = data
        elif is_contract(path) and check_structure(path, data, CONTRACT_SCHEMA):
            contracts.append(Contract(path, data))

    # Смысловые проверки — только для файлов с корректной структурой.
    registry = Registry(contracts)
    check_files(registry, referenced)
    check_release_versions(registry)
    check_reference_cycles(registry)
    for contract in registry:
        check_figma_unrepresentable(registry, contract)
        check_types(registry, contract)
        check_sample_hints(registry, contract)
        check_component(registry, contract)
    for path, data in values.items():
        check_values(registry, values, path, data)
    check_themes(registry, values)
    check_figma_foundation(registry, values, figma)
    check_figma_components(registry, figma)
    check_elements(registry, elements)
    check_previews(registry, values, elements)
    check_manifests(registry, manifests, elements)
    check_overview()
    check_checklist()
    check_samples(registry)
    check_screens(registry)
    check_presets(registry, presets)
    check_idea(registry)
    check_changelogs(registry, changelogs)

    if args.base:
        check_changelog_entries(args.base)

    for line in errors:
        print(line)
    print(f"Ошибок: {len(errors)}" if errors else "Ошибок нет")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
