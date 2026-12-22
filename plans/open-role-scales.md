# Открытые шкалы ролей

**Цель:** `ColorRole`, `TypographyRole` и `Icon` становятся открытыми шкалами — имена и величины ролей задаёт продукт, не меняя дизайн-систему.
**Архитектура:** новый вид контракта `"type": "role"` с `valueType`, как у закрытой шкалы; ролей в контракте нет — их задаёт тема. Реестр получает имена ролей из темы `default` и отдаёт их как варианты без данных (плюс `custom` при `"custom": true`), поэтому образцы, отображение в Figma, режимы цвета в наборе работают без правок. Валидатор проверяет запись ролей, запрет `default` и связь `valueType` файла темы с контрактом.
**Стек:** Python 3 (`tools/`, pytest, ruff), JSON Schema 2020-12, JSON-контракты, Markdown.

---

## Ограничения
- Не трогать: `figma-plugin/src/` — плагин читает роли из `bundle.values`, а не из `oneOf` (`documentation.ts:89,290-296`, `foundation.ts:101,115`, `defaults.ts:85-96` пропускает незнакомый вид как есть): правки не нужны; `bundleFormat` поднимается по `docs/project/architecture/bundle.md`, «Совместимость», п. 3.
- Генератор Kotlin, разбор и регистрация ролей в продукте — не здесь: #364 и #356; генерация ролей продукта — #355.

## Обзор
- Что реализуется: вид контракта `role` (мета-схема, реестр, проверки, документы) и перевод трёх шкал на него.
- Какую проблему решает, что даёт: продукт заводит свои цвета, стили текста и иконки в своей теме; дизайн-система не перечисляет роли.
- Как встраивается: `Registry.variants(role)` — роли темы `default` и `custom`; всё, что читает варианты (`generation/samples.py:77`, `check_figma.py:318`, `collect.py:109`, `check_values.py:103`), работает без правок.
- Критерии цели:
  - три шкалы описаны контрактом `role`; `ColorRoleScale`, `TypographyRoleScale`, `IconScale` удалены; `ColorRoleCustom` → `ThemedColor`;
  - `validate.py` ловит опечатку в имени роли (`sample`, образцы, демо);
  - `bundle.values` для `ColorRole` совпадает с прежним;
  - в Figma — страницы трёх шкал, переменные цвета в обоих режимах, тень с `custom`.

## Контекст
- Задействованные файлы:
  - `tools/registry/contracts.py` — реестр: `variants` (365), `value_type` (402), `value_errors` (433), `load_registry` (134)
  - `tools/validation/load.py:43-70` — чтение репозитория, сборка `Registry`
  - `tools/validation/check_contracts.py:188-226` — `default`, величины шкалы
  - `tools/validation/check_values.py:31-58` — файлы значений
  - `tools/bundling/collect.py:107-110` — режимы цвета из `custom` у `ColorRole` (без правок)
  - `schemas/contract.schema.json` — мета-схема контракта
  - `contracts/foundation/{colorRole,typographyRole,icon}/` — три шкалы
  - `docs/project/contracts/format.md`, `values.md`, `docs/project/figma/mapping.md`
- Паттерны: проверка — генератор сообщений `Iterator[str]`/`Problem`, ссылка на правило в скобках (`SCALES`, `BOUNDS`); тесты строят свои `Registry` (`tests/test_check_values.py:22`, `tests/test_contracts.py:15`).
- Зависимости: `jsonschema` (уже в `tools/requirements.txt`).

## Структура файлов

PR 1 — формат знает открытую шкалу:
- Изменить: `schemas/contract.schema.json:15-28,49-51,133-140,358-359,384-386` — `type: role`, поле `custom`, правила полей `role`
- Изменить: `tools/registry/contracts.py` — имена ролей из темы, варианты и запись значений `role`; вход: `theme_roles(values: Mapping[Path, Any]) -> dict[str, list[str]]`, `Registry(contracts, roles=None)`
- Изменить: `tools/validation/load.py:43-70` — реестр с ролями темы `default`
- Изменить: `tools/validation/check_contracts.py:188-226` — `default` у ссылки на `role`, `valueType` у `role` без `values`
- Изменить: `tools/validation/check_values.py:31-58` — имя `custom` занято, связь `valueType` файла с контрактом
- Изменить: `tests/test_contracts.py` — варианты и запись значений `role`, `theme_roles`
- Изменить: `tests/test_load.py` — схема `role`, роли из темы при чтении
- Изменить: `tests/test_check_contracts.py` — `default`, `valueType`, `inline`, `sample` у `role`
- Изменить: `tests/test_check_values.py` — файл значений `role`, тема без файла
- Изменить: `tests/test_samples.py` — образец со ссылкой на `role`
- Изменить: `tests/test_collect.py:161-188` — режимы цвета тени при `ColorRole` типа `role`
- Изменить: `docs/project/contracts/format.md` — вид `role`, запись значений, типы в коде
- Изменить: `docs/project/contracts/values.md` — файл значений открытой шкалы
- Изменить: `docs/project/contracts/files.md:99,113` — образцы и подсказка `sample` у `role`
- Изменить: `.coveragerc:7` — порог, если замер вырос

PR 2 — шкалы стали открытыми:
- Изменить: `contracts/foundation/colorRole/ColorRole.json` — `role` c `custom`
- Создать: `contracts/foundation/colorRole/definitions/ThemedColor.json` — цвет для светлого и тёмного режима (из `ColorRoleCustom`)
- Удалить: `contracts/foundation/colorRole/definitions/ColorRoleScale.json`, `ColorRoleCustom.json`
- Изменить: `contracts/foundation/typographyRole/TypographyRole.json` — `role`
- Удалить: `contracts/foundation/typographyRole/definitions/TypographyRoleScale.json`
- Изменить: `contracts/foundation/icon/Icon.json` — `role`
- Удалить: `contracts/foundation/icon/definitions/IconScale.json`
- Изменить: `contracts/foundation/{colorRole,typographyRole,icon}/README.md` — состав, смысл ролей в «Варианты», модель Kotlin
- Изменить: `tests/test_contracts.py` — опечатка в имени роли на настоящих файлах
- Изменить: `.idea/jsonSchemas.xml` — порождённый `sync.py`: `ThemedColor.json` вместо четырёх удалённых шкал
- Изменить: `spec-versions.json` — `bundleFormat` 0.18 → 0.19
- Изменить: `docs/project/figma/mapping.md:49` — переменные открытой шкалы — роли темы

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — `"type": "role"` + `valueType` (журнал #363, 2026-12-22).
- Решения:
  - имена ролей реестр берёт из ключей первого режима файлов темы `default` (`theme_roles`) — валидатор, `sync.py` и `validate_model.py` видят одни роли;
  - роли — варианты без данных в `Registry.variants`, `custom` — вариант с данными типа `valueType` — генератор образцов, `check_figma._mapping`, `collect._color_modes` и `_mode_messages` работают без правок;
  - запись роли проверяет отдельная ветка `value_errors` с сообщениями груминга;
  - правило «файл значений для шкалы с `valueType` — ошибка» уже касается только `enum`: `Registry.scale` возвращает лишь `enum` и `oneOf` с `inline` — код не меняется, меняется текст `values.md`;
  - описания ролей — в колонку «Смысл» таблицы «Варианты» README (решено при плане, 2026-12-22);
  - статус выпуска — только у контракта: статусы `eye`, `search`, `send` и `custom` (`figma: notReleased`) уходят вместе со шкалами (решено при плане, 2026-12-22);
  - `bundleFormat` поднимается: в наборе новый вид контракта (решено при плане; в вопросе было «0.17», текущая версия — 0.18, поэтому 0.19);
  - плагин не меняется — изменено при плане: груминг ждал правок `documentation.ts:216,266` и `defaults.ts:94-103`, но страницы foundation строятся по `bundle.values`, а `defaults.ts` оставляет значение незнакомого вида как есть;
  - два PR вместо одного — изменено при плане: ≈ 28 файлов при лимите 20; PR 1 не ломает репозиторий — контрактов `role` в нём ещё нет.
- Как вписывается в систему: тема → `collect.py` → `bundle.values` → плагин без изменений; режимы цвета — из `ThemedColor`.
- Обратная совместимость: не нужна — запись значений в JSON не меняется, Kotlin-кода ещё нет.
- Запасной: `ColorRole` как `oneOf` из открытой роли и `custom` — переходим, если `custom` внутри `role` не уложится в реестр.
- Отклонено:
  - `role` + `properties` — объекты величин растворяются в роли, ссылки тем меняются, у открытых и закрытых шкал разные описания величины;
  - не проверять имена ролей — опечатка в образце проходит;
  - убрать `custom` из `ColorRole` — меняет решение #362;
  - тема `ColorRole` в один режим с `{ light, dark }` — алиасы на палитру переезжают внутрь объекта;
  - описания ролей полем в файле темы — меняет формат файла значений ради текста, который Figma не показывает.

## Технические детали
- Структуры данных: `Registry.roles: dict[str, list[str]]` — идентификатор контракта → роли темы `default` в порядке файла; `ROLE_CUSTOM = "custom"`.
- Форматы: контракт `role` — `name`, `type`, `description`, `valueType` обязательны; `custom` (`true`), `sample`, `releaseVersions` — необязательны. Значение — строка с именем роли или `{ "custom": <величина по valueType> }`.
- Поток обработки: `load.py` проверяет файлы значений по схеме → `theme_roles` → `Registry(..., roles)` → проверки. `load_registry` читает `themes/default/*.values.json` сам.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: формат знает открытую шкалу
  - [x] Задача 1: мета-схема принимает `role`
  - [x] Задача 2: реестр знает роли темы
  - [x] Задача 3: валидатор читает роли из темы
  - [x] Задача 4: проверки контракта со ссылкой на `role`
  - [x] Задача 5: проверки файла значений `role`
  - [x] Задача 6: документы формата и значений
  - [ ] Приёмка
- PR 2: шкалы стали открытыми
  - [ ] Задача 7: три шкалы — `role`
  - [ ] Задача 8: README трёх шкал
  - [ ] Задача 9: версия набора и отображение в Figma
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Проверка в Figma в открытом PR 2, до слияния (`docs/project/figma/check.md`): «Построить foundation» и «Построить документацию» из `build/bundle.json` ветки; страницы `ColorRole`, `TypographyRole`, `Icon` — все роли с величинами; коллекция `ColorRole` — режимы `light` и `dark`, переключение меняет цвета на странице `Samples`; стиль эффекта тени с `custom` — цвет есть.

## PR 1: формат знает открытую шкалу
**Объём:** `schemas/contract.schema.json`, `tools/registry/contracts.py`, `tools/validation/{load,check_contracts,check_values}.py`, 6 файлов тестов, `docs/project/contracts/{format,values,files}.md`, `.coveragerc`; ≈ 15 файлов

### Задача 1: мета-схема принимает `role`
- Изменить: `schemas/contract.schema.json` — `type: role`, поле `custom`, правила полей
- Изменить: `tests/test_load.py` — схема `role`; `tests/test_load.py:178` — список видов в сообщении

Новый код (вид контракта, которого не было): тест — затем схема.

- [x] 1. Тест: в конец `tests/test_load.py`
```python
ROLE = {"name": "Size", "type": "role", "description": "Размер"}
ROLE_PROPERTY = {"name": "m", "type": "integer", "required": True, "description": "Средний"}


@pytest.mark.parametrize(
    ("data", "messages"),
    [
        ({"valueType": "integer"}, []),
        ({"valueType": {"$ref": "SizeStyle"}, "custom": True, "sample": "m"}, []),
        ({}, ["корень: 'valueType' is a required property"]),
        (
            {"valueType": "integer", "values": [{"name": "m", "description": "Средний"}]},
            ["корень: поле «values» здесь не допускается"],
        ),
        (
            {"valueType": "integer", "oneOf": [{"name": "a", "type": "integer"}]},
            ["корень: поле «oneOf» здесь не допускается"],
        ),
        ({"valueType": "integer", "properties": [ROLE_PROPERTY]}, ["корень: поле «properties» здесь не допускается"]),
        ({"valueType": "integer", "custom": False}, ["custom: True was expected"]),
    ],
)
def test_role_checked_by_schema(root: Path, data: dict, messages: list[str]) -> None:
    write(root, SIZE, dumps(ROLE | data))

    assert report(root) == [f"{SIZE}: {message}" for message in messages]


def test_custom_only_for_role(root: Path) -> None:
    write(root, SIZE, dumps(ENUM | {"custom": True}))

    assert report(root) == [f"{SIZE}: корень: поле «custom» здесь не допускается"]
```
- [x] 2. Минимальный код: `schemas/contract.schema.json`
  - строка 22, в `type.anyOf[0].enum` после `"oneOf"` — `"role"`:
```json
          "enum": [
            "object",
            "base",
            "enum",
            "oneOf",
            "role"
          ]
```
  - после свойства `valueType` (строки 49-51) — свойство `custom`:
```json
    "valueType": {
      "$ref": "#/$defs/valueType"
    },
    "custom": {
      "description": "Произвольная величина вне ролей открытой шкалы: значение { \"custom\": <величина по valueType> } (docs/project/contracts/format.md, «Открытые шкалы»).",
      "const": true
    },
```
  - строки 133-140, внешний `else` блока `enum`: `valueType` разрешён ещё у `role`:
```json
      "else": {
        "if": {
          "properties": {
            "type": {
              "const": "role"
            }
          }
        },
        "else": {
          "not": {
            "required": [
              "valueType"
            ]
          }
        }
      }
    },
```
  - в конец `allOf` (после блока `oneOf`, перед `],` строки 359) — блок `role`:
```json
    },
    {
      "if": {
        "properties": {
          "type": {
            "const": "role"
          }
        }
      },
      "then": {
        "required": [
          "valueType"
        ],
        "allOf": [
          {
            "not": {
              "required": [
                "properties"
              ]
            }
          },
          {
            "not": {
              "required": [
                "values"
              ]
            }
          },
          {
            "not": {
              "required": [
                "oneOf"
              ]
            }
          },
          {
            "not": {
              "required": [
                "extends"
              ]
            }
          },
          {
            "not": {
              "required": [
                "overrides"
              ]
            }
          }
        ]
      },
      "else": {
        "not": {
          "required": [
            "custom"
          ]
        }
      }
    }
  ],
```
  - `$defs.valueType.description` (строка 385): «Тип величин шкалы: примитив или ссылка на контракт типа object (docs/project/contracts/format.md, «Перечисления», «Открытые шкалы»); тип контракта по ссылке проверяет tools/validate.py.»
  - `tests/test_load.py:178` — новый вид в сообщении jsonschema:
```python
        ({"type": "boolean"}, ["type: 'boolean' is not one of ['object', 'base', 'enum', 'oneOf', 'role']"]),
```
- [x] 3. Запустить `pytest tests/test_load.py --no-cov` — `N passed`. Сообщение jsonschema отличается от ожидаемого (другой текст `required`/`const`) — разобраться, это ошибка плана: поправить ожидание в тесте и записать в план.
- [x] 4. Запустить `ruff format`, затем `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — код выхода 0.
- [x] 5. Коммит — тест и схема вместе: «Мета-схема принимает открытую шкалу role».

### Задача 2: реестр знает роли темы
- Изменить: `tools/registry/contracts.py` — `ROLE_CUSTOM`, `theme_roles`, `Registry.roles`, `role_variants`, `role_errors`, `load_registry`
- Изменить: `tests/test_contracts.py` — варианты и запись `role`
- Изменить: `tests/test_samples.py` — образец со ссылкой на `role`
- Изменить: `tests/test_collect.py:161-188` — режимы цвета при `ColorRole` типа `role`

Новый код: `Registry(..., roles)` и `theme_roles` без кода не существуют.

- [x] 1. Тесты:
  - `tests/test_contracts.py`: импорт — `from pathlib import Path` и `theme_roles` в строку `from registry.contracts import …`; в конец файла:
```python
ROLES = ROOT / "contracts/foundation/colorRole"
THEMED = {
    "name": "ThemedColor",
    "type": "object",
    "properties": [
        {"name": "light", "type": "color", "required": True},
        {"name": "dark", "type": "color", "required": True},
    ],
}


def color_roles(*, custom: bool = True) -> Registry:
    role = {"name": "ColorRole", "type": "role", "valueType": {"$ref": "ThemedColor"}}
    return Registry(
        [
            Contract(ROLES / "ColorRole.json", role | ({"custom": True} if custom else {})),
            Contract(ROLES / "definitions/ThemedColor.json", THEMED),
        ],
        {"foundation/colorRole/ColorRole": ["primary", "outline"]},
    )


def role_errors(value: object, *, custom: bool = True) -> list[str]:
    registry = color_roles(custom=custom)
    return list(registry.value_errors(value, registry.by_id["foundation/colorRole/ColorRole"], "color"))


def test_role_value() -> None:
    assert role_errors("outline") == []
    assert role_errors({"custom": {"light": "#000000", "dark": "#FFFFFF"}}) == []


@pytest.mark.parametrize(
    ("value", "custom", "message"),
    [
        ("outlne", True, "color: роли «outlne» нет в themes/default/ColorRole.values.json"),
        ({"custom": {"light": "#000000", "dark": "#FFFFFF"}}, False, "color: у ColorRole нет custom"),
        ({"custom": {"light": "#000000"}}, True, "color.custom: нет обязательного поля «dark»"),
        (1, True, "color: ожидается имя роли ColorRole или объект с одним ключом custom"),
        ({"primary": {}}, True, "color: ожидается имя роли ColorRole или объект с одним ключом custom"),
    ],
)
def test_role_value_errors(value: object, custom: bool, message: str) -> None:  # noqa: FBT001 параметр parametrize
    assert role_errors(value, custom=custom) == [message]


def test_role_variants() -> None:
    registry = color_roles()
    variants = registry.variants(registry.by_id["foundation/colorRole/ColorRole"])

    assert [(variant.name, variant.has_data) for variant in variants] == [
        ("primary", False),
        ("outline", False),
        ("custom", True),
    ]
    assert variants[-1].target is registry.by_id["foundation/colorRole/ThemedColor"]


def test_theme_roles_from_default_theme() -> None:
    def colors(*names: str) -> dict:
        light = {"name": "light", "values": dict.fromkeys(names, "#000000")}
        return {"$ref": "foundation/colorRole/ColorRole", "valueType": "color", "modes": [light]}

    files = {
        Path("themes/default/ColorRole.values.json"): colors("primary", "outline"),
        Path("themes/dark/ColorRole.values.json"): colors("other"),
    }

    assert theme_roles(files) == {"foundation/colorRole/ColorRole": ["primary", "outline"]}
```
  - `tests/test_samples.py` — в конец:
```python
CARD = {
    "name": "Size",
    "type": "object",
    "properties": [{"name": "color", "$ref": "foundation/colorRole/ColorRole", "required": True}],
}
COLOR_ROLE = {"name": "ColorRole", "type": "role", "valueType": "color"}


@pytest.mark.parametrize(
    ("role", "expected"), [(COLOR_ROLE, "primary"), (COLOR_ROLE | {"sample": "outline"}, "outline")]
)
def test_role_sample(role: dict, expected: str) -> None:
    card = Contract(FOLDER / "Size.json", CARD)
    colors = Contract(ROOT / "contracts/foundation/colorRole/ColorRole.json", role)
    registry = Registry([card, colors], {"foundation/colorRole/ColorRole": ["primary", "outline"]})

    assert generate(registry, card, "min") == {"color": expected}
    assert generate(registry, card, "max") == {"color": expected}
```
  - `tests/test_collect.py:161-188` — `SHADOWS`: `ColorRole` — открытая шкала, пара — `ThemedColor`; `test_scale_colors_by_mode` не меняется:
```python
SHADOWS = Registry(
    [
        foundation("colorRole/ColorRole.json", type="role", valueType={"$ref": "ThemedColor"}, custom=True),
        foundation(
            "colorRole/definitions/ThemedColor.json",
            type="object",
            properties=[{"name": "light", "type": "color"}, {"name": "dark", "type": "color"}],
        ),
        foundation("elevation/Elevation.json", type="oneOf", oneOf=[{"$ref": "ElevationScale", "inline": True}]),
        foundation(
            "elevation/definitions/ElevationScale.json",
            type="enum",
            valueType={"$ref": "ElevationStyle"},
            values=[{"name": "s", "value": SHADOW}],
        ),
        foundation(
            "elevation/definitions/ElevationStyle.json",
            type="object",
            properties=[{"name": "blur", "type": "float"}, {"name": "color", "$ref": "foundation/colorRole/ColorRole"}],
        ),
    ],
    {"foundation/colorRole/ColorRole": ["shadow"]},
)
```
- [x] 2. Минимальный код: `tools/registry/contracts.py`
  - импорт: `from collections.abc import Collection, Iterator, Mapping`
  - после `COLOR_ROLE = …` (строка 38):
```python
# Занятое имя роли открытой шкалы: вариант вне ролей (docs/project/contracts/format.md, «Открытые шкалы»).
ROLE_CUSTOM = "custom"
```
  - `load_registry` (строки 134-137) целиком:
```python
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
```
  - после `ref_id` (строка 155) — новая функция:
```python
def theme_roles(values: Mapping[Path, Any]) -> dict[str, list[str]]:
    """Имена ролей открытых шкал: ключи первого режима файлов значений темы default.

    Открытые шкалы — docs/project/contracts/format.md, «Открытые шкалы».

    Args:
        values: Файлы значений с верной структурой; пути от корня репозитория.

    Returns:
        Идентификатор контракта → имена ролей в порядке файла.
    """
    return {
        ref_id(ROOT / path, data["$ref"]): list(data["modes"][0]["values"])
        for path, data in values.items()
        if path.parent == DEFAULT_THEME
    }
```
  - `Registry.__init__` (строки 318-321):
```python
class Registry:  # noqa: D101
    def __init__(self, contracts, roles: Mapping[str, list[str]] | None = None):  # noqa: ANN001, ANN204, D107
        self.by_path = {c.path: c for c in contracts}
        self.by_id = {c.id: c for c in sorted(contracts, key=lambda c: c.kind == "public")}  # при совпадении — главный
        self.by_entity = {c.entity: c for c in contracts if c.kind == "public"}
        self.roles = dict(roles or {})  # роли открытых шкал по идентификатору контракта (theme_roles)
```
  - `variants` (строки 365-369): после ветки `enum`:
```python
        if contract.type == "role":
            return self.role_variants(contract)
```
  - после `variants` — новый метод:
```python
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
```
  - `value_type` (строки 402-412) — докстринг: «Тип величин шкалы: закрытой (`enum`, docs/project/contracts/format.md, «Перечисления») или открытой (`role`, «Открытые шкалы»).», `Args: scale: Перечисление с `valueType` или контракт типа `role`.»; код без изменений.
  - `value_errors` (строки 478-491): перед `else:` — ветка `role`:
```python
        elif kind.type == "role":
            yield from self.role_errors(value, kind, at)
```
  - после `value_errors` — новый метод:
```python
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
```
- [x] 3. Запустить `pytest tests/test_contracts.py tests/test_samples.py tests/test_collect.py --no-cov` — `N passed`.
- [x] 4. Запустить `ruff format`, затем `ruff format --check`, `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — код выхода 0.
- [x] 5. Коммит — тесты и реестр вместе: «Реестр знает роли открытой шкалы из темы default».

### Задача 3: валидатор читает роли из темы
- Изменить: `tools/validation/load.py:43-70` — реестр с `theme_roles(values)`
- Изменить: `tests/test_load.py` — роли при чтении

Изменение поведения: тест компилируется на старом коде (у `Registry` нет `roles` до задачи 2, но задача 2 уже влита).

- [x] 1. Падающий тест: в конец `tests/test_load.py`
```python
def test_role_names_from_default_theme(root: Path) -> None:
    sizes = {"$ref": "foundation/size/Size", "valueType": "integer", "modes": [{"name": "default", "values": {"m": 1}}]}
    write(root, Path("themes/default/Size.values.json"), dumps(sizes))

    assert load(root)[0].registry.roles == {"foundation/size/Size": ["m"]}
```
- [x] 2. Запустить `pytest tests/test_load.py --no-cov` — падает: `assert {} == {'foundation/size/Size': ['m']}`.
- [x] 3. Минимальный код: `tools/validation/load.py`
  - импорт: `from registry.contracts import CHECKLIST_FILE, ROOT, Contract, Registry, is_contract, is_element, is_preset, is_skipped, theme_roles` (перенос строки — как сделает `ruff format`)
  - строки 57-70 (вызов `Repo(...)`; словари `checklist` … `manifests` в строках 46-56 не трогаются): файлы, которые нужны реестру, проверяются до его сборки, порядок ошибок прежний:
```python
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
```
- [x] 4. Запустить `pytest tests/test_load.py --no-cov` — `N passed`.
- [x] 5. Запустить `ruff format`, затем `ruff format --check`, `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — код выхода 0.
- [x] 6. Коммит: «Валидатор берёт роли открытых шкал из темы default».

### Задача 4: проверки контракта со ссылкой на `role`
- Изменить: `tools/validation/check_contracts.py:188-226`
- Изменить: `tests/test_check_contracts.py`

Изменение поведения: `default` у ссылки на `role` сейчас проверяется как значение; `_scale_messages` у `role` падает на `contract.data["values"]`.

- [x] 1. Падающие тесты: в конец `tests/test_check_contracts.py`
```python
ROLES = "(docs/project/contracts/format.md, «Открытые шкалы»)"
COLOR_ROLE = ("contracts/foundation/colorRole/ColorRole.json", {"type": "role", "valueType": "color"})
COLOR_REF = {"$ref": "foundation/colorRole/ColorRole"}


def test_role_default_not_allowed() -> None:
    assert report(size(prop("color", default="primary", **COLOR_REF)), COLOR_ROLE) == [
        f"«color»: default не указывается у ссылки на открытую шкалу: имена ролей задаёт продукт {ROLES}"
    ]


def test_role_value_type_not_object() -> None:
    role = (COLOR_ROLE[0], {"type": "role", "valueType": {"$ref": "Percent"}})
    percent = ("contracts/foundation/colorRole/definitions/Percent.json", PERCENT[1])

    assert report(role, percent) == [f"valueType ссылается на Percent типа integer, а не object {SCALES}"]


def test_role_not_inline() -> None:
    assert report((SIZE, {"type": "oneOf", "oneOf": [COLOR_REF | {"inline": True}]}), COLOR_ROLE) == [
        (
            "«foundation/colorRole/ColorRole»: inline ссылается только на enum "
            "(docs/project/contracts/format.md, «Композиция типов»)"
        )
    ]


def test_role_sample_by_theme_names() -> None:
    data = {Path(COLOR_ROLE[0]): {"name": "ColorRole", **COLOR_ROLE[1], "sample": "outlne"}}
    registry = Registry(
        [Contract(ROOT / path, value) for path, value in data.items()],
        {"foundation/colorRole/ColorRole": ["outline"]},
    )

    assert [
        problem.message for problem in check_contracts(Repo(files=frozenset(data), json=data, registry=registry))
    ] == ["sample: роли «outlne» нет в themes/default/ColorRole.values.json"]
```
- [x] 2. Запустить `pytest tests/test_check_contracts.py --no-cov` — падают `test_role_default_not_allowed`, `test_role_not_inline`, `test_role_sample_by_theme_names`: `KeyError: 'values'` в `_scale_messages` (`check_contracts.py:224`) — у `role` есть `valueType`, но нет `values`. `test_role_value_type_not_object` проходит сразу: `_scale_messages` выходит на строке 223 до цикла.
- [x] 3. Минимальный код, шаг 1: `_scale_messages` (строки 214-226) — докстринг «`valueType` шкалы — примитив или object; величины значений закрытой шкалы записаны по нему.»; цикл — `for item in contract.data.get("values", []):` (у `role` значений нет).
- [x] 4. Запустить `pytest tests/test_check_contracts.py --no-cov` — падает только `test_role_default_not_allowed` на проверке: `assert ['«color».default: роли «primary» нет в themes/default/ColorRole.values.json'] == ['«color»: default не указывается у ссылки на открытую шкалу: …']`.
- [x] 5. Минимальный код, шаг 2: `tools/validation/check_contracts.py`
  - после `SCALES = …` (строка 29): `ROLES = "(docs/project/contracts/format.md, «Открытые шкалы»)"`
  - `_default_messages` (строки 188-196):
```python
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
```
- [x] 6. Запустить `pytest tests/test_check_contracts.py --no-cov` — `N passed`.
- [x] 7. Запустить `ruff format`, затем `ruff format --check`, `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — код выхода 0.
- [x] 8. Коммит: «Ссылка на открытую шкалу без default, valueType role проверяется».

### Задача 5: проверки файла значений `role`
- Изменить: `tools/validation/check_values.py:8,31-58` — `_role_messages`, `_role_type_messages`
- Изменить: `tests/test_check_values.py`

Изменение поведения: для файла `role` сейчас нет проверок `custom` и связи типов.

- [x] 1. Падающие тесты: в конец `tests/test_check_values.py`
```python
COLORS = Path("themes/default/ColorRole.values.json")
TYPES = Path("themes/default/Type.values.json")
ROLE_FILES = "(docs/project/contracts/values.md, «Открытая шкала»)"
LIGHT_DARK = {"light": {"primary": "#000000"}, "dark": {"primary": "#FFFFFF"}}


def role_registry(colors: tuple[str, ...] = ("primary",)) -> Registry:
    folder = ROOT / "contracts/foundation/colorRole"
    themed = {
        "name": "ThemedColor",
        "type": "object",
        "properties": [
            {"name": "light", "type": "color", "required": True},
            {"name": "dark", "type": "color", "required": True},
        ],
    }
    return Registry(
        [
            Contract(
                folder / "ColorRole.json", {"name": "ColorRole", "type": "role", "valueType": {"$ref": "ThemedColor"}}
            ),
            Contract(folder / "definitions/ThemedColor.json", themed),
            Contract(
                ROOT / "contracts/foundation/type/Type.json", {"name": "Type", "type": "role", "valueType": "integer"}
            ),
        ],
        {"foundation/colorRole/ColorRole": list(colors), "foundation/type/Type": ["body"]},
    )


def role_report(files: dict[Path, dict], registry: Registry | None = None) -> list[str]:
    repo = Repo(files=frozenset(files), registry=registry or role_registry(), values=files)
    return [str(problem) for problem in check_values(repo)]


def colors(modes: dict[str, dict], kind: object = "color") -> dict:
    return values("foundation/colorRole/ColorRole", modes, kind)


def types(modes: dict[str, dict], kind: object = "integer") -> dict:
    return values("foundation/type/Type", modes, kind)


def test_role_values_valid() -> None:
    assert role_report({COLORS: colors(LIGHT_DARK), TYPES: types({"default": {"body": 14}})}) == []


def test_role_custom_name_taken() -> None:
    modes = {name: mode | {"custom": "#000000"} for name, mode in LIGHT_DARK.items()}

    assert role_report({COLORS: colors(modes)}, role_registry(("primary", "custom"))) == [
        f"{COLORS}: режим «light»: имя custom занято {ROLE_FILES}",
        f"{COLORS}: режим «dark»: имя custom занято {ROLE_FILES}",
    ]


def test_role_one_mode_type_differs() -> None:
    assert role_report({TYPES: types({"default": {"body": 1.5}}, "float")}) == [
        f"{TYPES}: valueType файла отличается от valueType Type {ROLE_FILES}"
    ]


def test_role_modes_need_object() -> None:
    assert role_report({TYPES: types({"a": {"body": 1}, "b": {"body": 2}})}) == [
        f"{TYPES}: режимов несколько: valueType Type — не объект со свойствами-режимами {ROLE_FILES}"
    ]


def test_role_modes_differ_from_properties() -> None:
    modes = {"light": {"primary": "#000000"}, "dim": {"primary": "#FFFFFF"}}

    assert role_report({COLORS: colors(modes)}) == [
        f"{COLORS}: режимы light, dim не совпадают со свойствами ThemedColor: light, dark {ROLE_FILES}"
    ]


def test_role_mode_property_type_differs() -> None:
    modes = {"light": {"primary": 1}, "dark": {"primary": 2}}

    assert role_report({COLORS: colors(modes, "integer")}) == [
        f"{COLORS}: режим «light»: тип свойства ThemedColor.light отличается от valueType файла {ROLE_FILES}",
        f"{COLORS}: режим «dark»: тип свойства ThemedColor.dark отличается от valueType файла {ROLE_FILES}",
    ]


def test_role_needs_default_theme_file() -> None:
    problems = [str(problem) for problem in check_themes(Repo(registry=role_registry()))]

    assert problems == [
        f"contracts/foundation/colorRole/ColorRole.json: нет файла значений в теме default ({VALUES_DOC}, «Темы»)",
        f"contracts/foundation/type/Type.json: нет файла значений в теме default ({VALUES_DOC}, «Темы»)",
    ]
```
- [x] 2. Запустить `pytest tests/test_check_values.py --no-cov` — падают `test_role_custom_name_taken`, `test_role_one_mode_type_differs`, `test_role_modes_need_object`, `test_role_modes_differ_from_properties`, `test_role_mode_property_type_differs`: `assert [] == [...]`. `test_role_values_valid` и `test_role_needs_default_theme_file` проходят сразу.
- [x] 3. Минимальный код: `tools/validation/check_values.py`
  - импорт (строка 8): `from registry.contracts import DEFAULT_THEME, ICON, ROLE_CUSTOM, ROOT, THEMES, Contract, ref_id`
  - после `SVG_GRADIENTS = …` (строка 16): `ROLE_FILES = "(docs/project/contracts/values.md, «Открытая шкала»)"`
  - в `check_values` (строка 57) — проверки `role` последними:
```python
        for message in (
            *_mode_messages(repo, target, data),
            *_value_messages(repo, path, target),
            *_role_messages(repo, path, target, data),
        ):
            yield Problem(path, message)
```
  - после `_value_messages` (строка 127) — две функции:
```python
def _role_messages(repo: Repo, path: Path, target: Contract, data: dict[str, Json]) -> Iterator[str]:
    """Файл значений открытой шкалы: имя `custom` занято, `valueType` связан с контрактом."""
    if target.type != "role":
        return
    for mode in data["modes"]:
        if ROLE_CUSTOM in mode["values"]:
            yield f"режим «{mode['name']}»: имя {ROLE_CUSTOM} занято {ROLE_FILES}"
    own, expected = _value_type(repo, path), repo.registry.value_type(target)
    if own is not None and expected is not None:
        yield from _role_type_messages(repo, target, [mode["name"] for mode in data["modes"]], own, expected)


def _role_type_messages(
    repo: Repo, target: Contract, modes: list[str], own: str | Contract, expected: str | Contract
) -> Iterator[str]:
    """Сверяет `valueType` файла с `valueType` контракта открытой шкалы.

    Один режим — типы равны; несколько — `valueType` контракта — объект, свойства которого названы режимами и имеют
    тип файла (docs/project/contracts/values.md, «Открытая шкала»).
    """
    if len(modes) == 1:
        if own != expected:
            yield f"valueType файла отличается от valueType {target.name} {ROLE_FILES}"
        return
    if not isinstance(expected, Contract) or expected.type != "object":
        yield f"режимов несколько: valueType {target.name} — не объект со свойствами-режимами {ROLE_FILES}"
        return
    props = {
        prop["name"]: repo.registry.resolve(owner, prop.get("$ref")) or prop.get("type")
        for owner, prop in repo.registry.declared_properties(expected)
    }
    if set(props) != set(modes):
        yield f"режимы {', '.join(modes)} не совпадают со свойствами {expected.name}: {', '.join(props)} {ROLE_FILES}"
    for name, kind in props.items():
        if name in modes and kind != own:
            yield f"режим «{name}»: тип свойства {expected.name}.{name} отличается от valueType файла {ROLE_FILES}"
```
- [x] 4. Запустить `pytest tests/test_check_values.py --no-cov` — `N passed`.
- [x] 5. Запустить `ruff format`, затем `ruff format --check`, `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — код выхода 0.
- [x] 6. Коммит: «Файл значений открытой шкалы связан с её valueType».

### Задача 6: документы формата и значений
- Изменить: `docs/project/contracts/format.md` — вид `role`
- Изменить: `docs/project/contracts/values.md` — файл значений открытой шкалы, порядок ролей
- Изменить: `docs/project/contracts/files.md:99,113` — образцы и `sample` у `role`

Тест: не применим — текст правил; проверки языка не применимы.

- [x] 1. `docs/project/contracts/format.md`:
  - принцип 8 (строка 15): «8. Контракт описывает тип сущности. Величины значений записывает только закрытая шкала — перечисление, величины которого задаёт дизайн-система ([Перечисления](#перечисления)); величины открытой шкалы ([Открытые шкалы](#открытые-шкалы)) и остальные величины задаются темами ([Значения](values.md)).»
  - таблица полей: строка `valueType` (30) — «Тип величин шкалы (для `enum` — [Перечисления](#перечисления), для `role` — [Открытые шкалы](#открытые-шкалы)).»; после неё строка `custom` — «Разрешает величину вне ролей (для `role`, [Открытые шкалы](#открытые-шкалы)).»; строка `sample` (35) — «(для `enum`, `oneOf`, `role` и именованного типа, …)»
  - таблица применимости (40-46): строка `| \`role\` | нет | нет | нет | да | нет |` после `oneOf`
  - строки 48-51: «Поле `valueType` допустимо только у `enum` и `role`, поле `custom` — только у `role`.» и «Поле `values` обязательно для `enum`, поле `oneOf` — для `oneOf`, поле `valueType` — для `role`.»
  - «Составные типы» (89-95): строка `| \`role\` | Открытая шкала: роли и их величины задаёт продукт ([Открытые шкалы](#открытые-шкалы)). |` после `oneOf`
  - перед «### Запись значений» (строка 177) — раздел:
````markdown
### Открытые шкалы

Открытая шкала — контракт типа `role`: имена значений (роли) и их величины задаёт продукт, а не дизайн-система.
Продукт заводит свои цвета, стили текста и символы, не меняя дизайн-систему. Контракт описывает только тип величины
роли полем `valueType` — как у закрытой шкалы ([Перечисления](#перечисления)); ролей в контракте нет.

```json
{
  "name": "TypographyRole",
  "type": "role",
  "description": "Семантическая роль текста",
  "valueType": { "$ref": "TypographyStyle" },
  "sample": "bodyMedium"
}
```

1. Поля — `name`, `type`, `description` и `valueType` (обязательны), `custom`, `sample` и `releaseVersions`. Полей
   `values`, `oneOf` и `properties` нет.
2. `valueType` — примитивный тип или `{ "$ref": "..." }` на контракт типа `object`.
3. На открытую шкалу ссылаются `$ref` свойства, `items` массива и элемент `oneOf` без `inline`, например
   `AppearanceFill.solid` — `{ "solid": "primary" }`.
4. Роли и их величины задают темы ([Открытая шкала](values.md#открытая-шкала)). Роли демонстрационного продукта —
   ключи файла значений темы `default`: по ним валидатор проверяет имена ролей в подсказках `sample`, образцах,
   демонстрациях, демо-экранах и пресетах.
5. Имена ролей — `lowerCamelCase`; имя `custom` занято.
6. `"custom": true` разрешает величину вне ролей: значение `{ "custom": <величина по valueType> }`. Пример — пара
   цветов `ThemedColor` у `ColorRole`.
7. `default` у свойства со ссылкой на открытую шкалу не указывается: имена ролей задаёт продукт, и роли из `default`
   у него может не быть.
8. Статус выпуска — только у контракта: у ролей и у `custom` своих `releaseVersions` нет.
````
  - таблица «Запись значений» (после строки `enum`, 189): `| Открытая шкала (\`role\`) | Строка с именем роли; при \`"custom": true\` — ещё объект с одним ключом \`custom\` и величиной по \`valueType\`. | \`"primary"\`, \`{ "custom": { "light": "#0000001F", "dark": "#00000052" } }\` |`
  - «Типы в коде», после абзаца о границах именованного типа (строка 564):
````markdown
Открытая шкала становится интерфейсом, который реализует продукт: роль несёт имя и величину.

| Платформа | В коде                                                                                                                   |
|-----------|--------------------------------------------------------------------------------------------------------------------------|
| Kotlin    | `interface ColorRole { val name: String; val value: ThemedColor }`; при `custom` — вложенный `data class Custom(override val value: ThemedColor) : ColorRole` с `name = "custom"` |

Роли продукт реализует как удобно — `enum`, `object`, класс: интерфейс вид реализации не задаёт. В JSON роль
записывается своим `name`. Для разбора продукт регистрирует роли списком; незнакомое имя, повтор имени и роль с именем
`custom` при регистрации — ошибки разбора. Генератор и разбор — #364 и #356.
````
  - «Именование» (строка 571): «Свойство, значение enum, вариант, роль»
- [x] 2. `docs/project/contracts/values.md`:
  - «Правила величин», пункт 1 — в конец: «У открытой шкалы ключи — роли ([Открытая шкала](#открытая-шкала)).»
  - «Правила величин», пункт 2 — в начало: «У закрытого набора вариантов (`enum`, `oneOf`)» … дальше прежний текст; в конец: «У открытой шкалы — роли продукта.»
  - после «Правила величин», перед «## Алиасы» — раздел:
```markdown
## Открытая шкала

Файл значений открытой шкалы ([Открытые шкалы](format.md#открытые-шкалы)) задаёт её роли: ключи файла темы
`default` — роли демонстрационного продукта, по ним валидатор проверяет имена ролей в контрактах, образцах и демо.

1. Файл в теме `default` обязателен ([Темы](#темы)); файлы других тем содержат те же роли.
2. Ключа `custom` нет: имя занято.
3. `valueType` файла связан с `valueType` контракта:
   - один режим — `valueType` файла равен `valueType` контракта (`TypographyRole`: оба — `TypographyStyle`);
   - режимов несколько — `valueType` контракта — объект, свойства которого названы режимами файла, и тип каждого
     свойства равен `valueType` файла (`ColorRole`: режимы `light` и `dark`, файл — `color`, контракт — `ThemedColor`
     со свойствами `light` и `dark` типа `color`).

   Так алиасы на палитру и режимы переменных Figma остаются в файле, а величина роли в коде — значение `valueType`
   контракта.
```
  - «Правила величин», пункт 6 — в конец: «У открытой шкалы порядок ролей задаёт порядок ключей первого режима файла темы `default`: по нему генератор выбирает роль образца без подсказки `sample`.»
  - «Темы», пункт 2 — в конец: «Файла значений нет только у закрытой шкалы — перечисления с `valueType`; у открытой шкалы файл в теме `default` обязателен ([Открытая шкала](#открытая-шкала)).»
- [x] 3. `docs/project/contracts/files.md`, «Образцы», пункт 4:
  - строка 99: «`oneOf`, `enum` и `role`: в `min` — первый вариант без данных, …» (у `role` варианты — роли темы `default` в порядке файла, затем `custom`);
  - строка 113: «ставится у контракта типа `enum`, `oneOf`, `role` или у именованного типа …».
- [x] 4. Запустить `python3 tools/validate.py` — код выхода 0 (ссылки в документах проверяет `check_documentation`, если касается; иначе — без ошибок).
- [x] 5. Коммит: «Формат описывает открытую шкалу role».

### Приёмка
- [ ] Запустить `python3 tools/sync.py` — `git status --porcelain` пуст после него (образцы не изменились).
- [ ] Запустить `pytest` — `N passed`, порог покрытия пройден; `TOTAL` в отчёте, округлённый вниз, больше `fail_under = 94` в `.coveragerc` — поднять `fail_under` до него и закоммитить «Порог покрытия поднят».
- [ ] Запустить `ruff format --check && ruff check && pytest -q && python3 tools/validate.py` — код выхода 0
- [ ] Что даёт этот PR — проверено: контракт `role` проходит схему и валидатор (тесты задач 1-5), настоящие шкалы не изменились.
- [ ] Крайние случаи обработаны: `custom` без `"custom": true`, режимы и свойства расходятся, ключ `custom` в теме, `inline` и `default` на `role`.

## PR 2: шкалы стали открытыми
**Объём:** три контракта, `ThemedColor.json`, три README, `tests/test_contracts.py`, `.idea/jsonSchemas.xml`, `spec-versions.json`, `docs/project/figma/mapping.md`; ≈ 11 файлов, 4 удалённых

### Задача 7: три шкалы — `role`
- Изменить: `contracts/foundation/colorRole/ColorRole.json`, `typographyRole/TypographyRole.json`, `icon/Icon.json`
- Создать: `contracts/foundation/colorRole/definitions/ThemedColor.json`
- Удалить: `colorRole/definitions/ColorRoleScale.json`, `ColorRoleCustom.json`, `typographyRole/definitions/TypographyRoleScale.json`, `icon/definitions/IconScale.json` — описания ролей уже перенесены в таблицы задачи 8 этого плана
- Изменить: `tests/test_contracts.py` — опечатка в роли на настоящих файлах
- Изменить: `.idea/jsonSchemas.xml` — порождён `sync.py` в шаге 5

Изменение поведения: на прежнем `oneOf` опечатка даёт другое сообщение.

- [ ] 1. Перед правкой: `python3 tools/bundle.py`, затем `cp build/bundle.json build/bundle-before.json` — эталон `bundle.values`.
- [ ] 2. Падающий тест: в конец `tests/test_contracts.py`
```python
def test_role_typo_in_real_contracts() -> None:
    registry = load_registry()
    colors = registry.by_id["foundation/colorRole/ColorRole"]

    assert list(registry.value_errors("outlne", colors, "sample")) == [
        "sample: роли «outlne» нет в themes/default/ColorRole.values.json"
    ]
```
- [ ] 3. Запустить `pytest tests/test_contracts.py --no-cov` — падает: `assert ['sample: «outlne» — не вариант без данных ColorRole'] == ['sample: роли «outlne» нет в themes/default/ColorRole.values.json']`.
- [ ] 4. Минимальный код:
  - `contracts/foundation/colorRole/definitions/ThemedColor.json`:
```json
{
  "name": "ThemedColor",
  "type": "object",
  "description": "Цвет для светлого и тёмного режима: величина роли цвета и произвольный цвет вне ролей",
  "properties": [
    {
      "name": "light",
      "type": "color",
      "required": true,
      "description": "Цвет в светлом режиме"
    },
    {
      "name": "dark",
      "type": "color",
      "required": true,
      "description": "Цвет в тёмном режиме"
    }
  ]
}
```
  - `contracts/foundation/colorRole/ColorRole.json`:
```json
{
  "name": "ColorRole",
  "type": "role",
  "description": "Семантическая роль цвета: назначение цвета в интерфейсе, а не конкретный цвет. Роли и их цвета задаёт продукт в своей теме; цвет роли меняется в зависимости от режима (светлый, тёмный)",
  "valueType": {
    "$ref": "ThemedColor"
  },
  "custom": true,
  "sample": "primary",
  "releaseVersions": {
    "figma": "released",
    "android": "notReleased",
    "ios": "notReleased"
  }
}
```
  - `contracts/foundation/typographyRole/TypographyRole.json`:
```json
{
  "name": "TypographyRole",
  "type": "role",
  "description": "Семантическая роль текста: назначение стиля текста в интерфейсе. Роли и параметры стиля (шрифт, размер, межстрочный интервал) задаёт продукт в своей теме",
  "valueType": {
    "$ref": "TypographyStyle"
  },
  "sample": "bodyMedium",
  "releaseVersions": {
    "figma": "released",
    "android": "notReleased",
    "ios": "notReleased"
  }
}
```
  - `contracts/foundation/icon/Icon.json`:
```json
{
  "name": "Icon",
  "type": "role",
  "description": "Символ — одноцветный векторный рисунок. Имена символов и рисунки задаёт продукт в своей теме. Цвет задаёт место использования, размер — собственный размер рисунка или раскладка",
  "valueType": {
    "$ref": "IconValue"
  },
  "releaseVersions": {
    "figma": "released",
    "android": "notReleased",
    "ios": "notReleased"
  }
}
```
  - удалить четыре файла шкал: `git rm contracts/foundation/colorRole/definitions/ColorRoleScale.json contracts/foundation/colorRole/definitions/ColorRoleCustom.json contracts/foundation/typographyRole/definitions/TypographyRoleScale.json contracts/foundation/icon/definitions/IconScale.json`.
- [ ] 5. Запустить `python3 tools/sync.py` (после правки) — `git status --porcelain` из порождённых показывает только `.idea/jsonSchemas.xml` (`ThemedColor.json` добавлен, четыре шкалы убраны); изменённые `samples/` или README-блоки — разобраться: генератор берёт первую роль темы, у `Icon` это `image`, как раньше.
- [ ] 6. Запустить `pytest tests/test_contracts.py --no-cov` — `N passed`; затем `pytest` — `N passed`, порог покрытия пройден.
- [ ] 7. Запустить `python3 tools/validate.py` — код выхода 0; `python3 tools/bundle.py`, затем `python3 -c "import json,sys; a,b=(json.load(open(p))['values'] for p in sys.argv[1:]); sys.exit(a != b)" build/bundle-before.json build/bundle.json` — код выхода 0 (`bundle.values`, в том числе `ColorRole`, не изменились).
- [ ] 8. Запустить `ruff format --check`, `ruff check` — `All checks passed!`.
- [ ] 9. Коммит — тест, контракты, удаления и `.idea/jsonSchemas.xml` вместе: «ColorRole, TypographyRole и Icon — открытые шкалы».

### Задача 8: README трёх шкал
- Изменить: `contracts/foundation/colorRole/README.md`, `typographyRole/README.md`, `icon/README.md`

Тест: не применим — текст; проверка формата README — `validate.py` (`check_layout`).

- [ ] 1. `contracts/foundation/colorRole/README.md`:
  - «Назначение», после первого абзаца: «`ColorRole` — открытая шкала ([Открытые шкалы](../../../docs/project/contracts/format.md#открытые-шкалы)): роли и их цвета задаёт продукт в своей теме. Роли ниже — роли демонстрационного продукта темы `default`.»
  - «Состав»: строка `ColorRole.json` — «Публичный контракт: открытая шкала ролей цвета.»; строку `definitions/ColorRoleScale.json` удалить; строку `definitions/ColorRoleCustom.json` заменить на `| \`definitions/ThemedColor.json\` | Вспомогательный объект: цвет для светлого и тёмного режима — величина роли и \`custom\`. |`
  - «Варианты», таблица — с колонкой «Смысл» (описания — из удаляемого `ColorRoleScale.json`, дословно):
```markdown
| Роль                    | Смысл                                                         | light       | dark        |
|-------------------------|---------------------------------------------------------------|-------------|-------------|
| `primary`               | Основной акцентный цвет: главные действия и активные элементы | `#C9A227`   | `#E5B74F`   |
| `onPrimary`             | Текст и иконки поверх primary                                 | `#16140F`   | `#16140F`   |
| `primaryContainer`      | Приглушённый фон акцентных элементов                          | `#FCECC8`   | `#4E3C0A`   |
| `onPrimaryContainer`    | Текст и иконки поверх primaryContainer                        | `#4E3C0A`   | `#FCECC8`   |
| `secondary`             | Второстепенный акцентный цвет                                 | `#7A3E57`   | `#C97FA3`   |
| `onSecondary`           | Текст и иконки поверх secondary                               | `#FFFFFF`   | `#2C121E`   |
| `secondaryContainer`    | Приглушённый фон второстепенных акцентных элементов           | `#EFCFDB`   | `#471F32`   |
| `onSecondaryContainer`  | Текст и иконки поверх secondaryContainer                      | `#2C121E`   | `#F7E9EF`   |
| `tertiary`              | Дополнительный акцентный цвет для выделения и контраста       | `#9A6B1B`   | `#FFD28A`   |
| `onTertiary`            | Текст и иконки поверх tertiary                                | `#FFFFFF`   | `#2B1B05`   |
| `tertiaryContainer`     | Приглушённый фон дополнительных акцентных элементов           | `#FFE7C2`   | `#3A2510`   |
| `onTertiaryContainer`   | Текст и иконки поверх tertiaryContainer                       | `#2B1B05`   | `#FFE7C2`   |
| `error`                 | Ошибки и деструктивные действия                               | `#B3261E`   | `#F2B8B5`   |
| `onError`               | Текст и иконки поверх error                                   | `#FFFFFF`   | `#601410`   |
| `errorContainer`        | Приглушённый фон сообщений об ошибке                          | `#F9DEDC`   | `#8C1D18`   |
| `onErrorContainer`      | Текст и иконки поверх errorContainer                          | `#410E0B`   | `#F9DEDC`   |
| `success`               | Успешное выполнение и положительный статус                    | `#3F6F3A`   | `#A8D99A`   |
| `onSuccess`             | Текст и иконки поверх success                                 | `#FFFFFF`   | `#10210D`   |
| `successContainer`      | Приглушённый фон сообщений об успехе                          | `#DCEFD4`   | `#243D1F`   |
| `onSuccessContainer`    | Текст и иконки поверх successContainer                        | `#183013`   | `#DCEFD4`   |
| `warning`               | Предупреждения и статусы, требующие внимания                  | `#9A6A00`   | `#FFD36A`   |
| `onWarning`             | Текст и иконки поверх warning                                 | `#FFFFFF`   | `#3F2A00`   |
| `warningContainer`      | Приглушённый фон предупреждений                               | `#FFE6AD`   | `#3F2A00`   |
| `onWarningContainer`    | Текст и иконки поверх warningContainer                        | `#3F2A00`   | `#FFE6AD`   |
| `info`                  | Информационные сообщения и нейтральные статусы                | `#3F5F8F`   | `#AFC8FF`   |
| `onInfo`                | Текст и иконки поверх info                                    | `#FFFFFF`   | `#1D2D4D`   |
| `infoContainer`         | Приглушённый фон информационных сообщений                     | `#DCE7FF`   | `#1D2D4D`   |
| `onInfoContainer`       | Текст и иконки поверх infoContainer                           | `#1D2D4D`   | `#DCE7FF`   |
| `background`            | Фон экрана                                                    | `#FBF9F4`   | `#11110F`   |
| `surface`               | Базовая поверхность: карточки, листы, панели                  | `#FFFFFF`   | `#181714`   |
| `surface1`              | Поверхность первого уровня, контрастнее surface               | `#F3EFE6`   | `#22201C`   |
| `surface2`              | Поверхность второго уровня                                    | `#E7E1D4`   | `#2C2A25`   |
| `surface3`              | Поверхность третьего уровня, наиболее контрастная             | `#D6CDBA`   | `#3A3731`   |
| `inverseSurface`        | Инверсная поверхность: снекбары, подсказки                    | `#181714`   | `#181714`   |
| `inverseOnSurface`      | Текст и иконки поверх inverseSurface                          | `#F3EFE6`   | `#F3EFE6`   |
| `onSurface`             | Основной текст и иконки поверх поверхностей и фона            | `#16140F`   | `#F3EFE6`   |
| `onSurfaceVariant`      | Второстепенный текст и иконки                                 | `#6F6657`   | `#D6CDBA`   |
| `onSurfaceMuted`        | Приглушённый текст и иконки: подсказки, неактивные элементы   | `#9C907A`   | `#A29A8E`   |
| `outline`               | Обводки и разделители                                         | `#D6CDBA`   | `#3A3731`   |
| `outlineStrong`         | Контрастные обводки: границы полей ввода                      | `#BFB49D`   | `#555149`   |
| `scrim`                 | Затемнение под модальными элементами                          | `#000000`   | `#000000`   |
| `overlayPressed`        | Полупрозрачное наложение для состояния нажатия                | `#1E2B4414` | `#E1E1F817` |
| `overlayNeutral`        | Нейтральное полупрозрачное наложение                          | `#090C2547` | `#E4E4FB47` |
| `overlayNeutralPressed` | Нейтральное полупрозрачное наложение в состоянии нажатия      | `#04041578` | `#EEEEFE75` |
```
  - модель Kotlin и абзац после неё — заменить на:
````markdown
Ожидаемая модель на Kotlin:

```kotlin
interface ColorRole {
    val name: String
    val value: ThemedColor

    data class Custom(override val value: ThemedColor) : ColorRole {
        override val name: String get() = "custom"
    }
}

data class ThemedColor(val light: Color, val dark: Color)
```

Цвет входит в роль: продукт реализует `ColorRole` своими ролями и регистрирует их для разбора
([Типы в коде](../../../docs/project/contracts/format.md#типы-в-коде)). Алиасы на палитру генератор ролей продукта
заменяет итоговыми цветами.
````
- [ ] 2. `contracts/foundation/typographyRole/README.md`:
  - «Назначение», после первого абзаца: «`TypographyRole` — открытая шкала ([Открытые шкалы](../../../docs/project/contracts/format.md#открытые-шкалы)): роли и параметры стиля задаёт продукт в своей теме. Роли ниже — роли демонстрационного продукта темы `default`.»
  - «Состав»: строка `TypographyRole.json` — «Публичный контракт: открытая шкала ролей текста.»; строку `definitions/TypographyRoleScale.json` удалить; строка `TypographyStyle.json` — «Вспомогательный объект: параметры стиля текста — величина роли.»
  - «Варианты», таблица — с колонкой «Смысл» (из удаляемого `TypographyRoleScale.json`):
```markdown
| Роль                   | Смысл                                                   | Размер / интервал | Вес | Межбуквенный |
|------------------------|---------------------------------------------------------|-------------------|-----|--------------|
| `displayLarge`         | Крупный дисплейный текст: ключевые числа, заставки      | 36 / 40           | 700 | —            |
| `displayMedium`        | Средний дисплейный текст                                | 32 / 36           | 500 | —            |
| `displaySmall`         | Малый дисплейный текст                                  | 28 / 32           | 500 | —            |
| `headlineLarge`        | Крупный заголовок экрана                                | 28 / 32           | 500 | —            |
| `headlineMedium`       | Средний заголовок                                       | 24 / 28           | 700 | —            |
| `headlineSmall`        | Малый заголовок                                         | 18 / 24           | 700 | —            |
| `titleLarge`           | Крупный заголовок блока: карточки, диалоги              | 16 / 20           | 700 | —            |
| `titleMedium`          | Средний заголовок блока                                 | 14 / 18           | 700 | —            |
| `titleSmall`           | Малый заголовок блока                                   | 12 / 16           | 700 | 0.2          |
| `bodyLarge`            | Крупный основной текст                                  | 16 / 24           | 400 | —            |
| `bodyMedium`           | Основной текст                                          | 14 / 20           | 400 | —            |
| `bodyMediumEmphasized` | Основной текст с выделением                             | 14 / 20           | 500 | —            |
| `bodySmall`            | Мелкий основной текст                                   | 12 / 16           | 400 | —            |
| `labelLarge`           | Крупная подпись элементов управления: кнопки, вкладки   | 16 / 20           | 500 | —            |
| `labelMedium`          | Средняя подпись элементов управления                    | 14 / 18           | 500 | —            |
| `labelSmall`           | Малая подпись элементов управления                      | 12 / 16           | 500 | 0.2          |
| `caption`              | Вспомогательный мелкий текст: пояснения, метки          | 10 / 14           | 500 | 0.2          |
| `code`                 | Моноширинный текст: код, идентификаторы, номера заказов | 13 / 20           | 400 | —            |
```
  - модель Kotlin — заменить блок на:
```kotlin
interface TypographyRole {
    val name: String
    val value: TypographyStyle
}
```
- [ ] 3. `contracts/foundation/icon/README.md`:
  - «Назначение», абзац «Устройство такое же, как у `Spacing` и `TypographyRole`: …» — заменить на: «`Icon` — открытая шкала, как `ColorRole` и `TypographyRole` ([Открытые шкалы](../../../docs/project/contracts/format.md#открытые-шкалы)): имена символов и рисунки задаёт продукт в своей теме. Тема `default` содержит служебные символы, без которых не работают компоненты дизайн-системы.»
  - «Состав»: строка `Icon.json` — «Публичный контракт: открытая шкала символов.»; строку `definitions/IconScale.json` удалить; строка `IconValue.json` — «Вспомогательный объект: рисунок символа — величина роли: файл SVG и отражение при письме справа налево.»
  - «Варианты» — таблица уже со смыслом, не меняется.
  - модель Kotlin — заменить блок на:
```kotlin
interface Icon {
    val name: String
    val value: IconValue
}
```
  - строку «Рисунок не входит в тип: генераторы строят ресурсы платформ из файлов темы.» — заменить на «Рисунок — величина роли (`IconValue`): генераторы строят ресурсы платформ из файлов темы.»
  - «Ограничения и открытые вопросы», пункт 1 — заменить на: «1. Тема `default` содержит только служебные символы; новые добавляются вместе с компонентами, которым они нужны. Символы продукта задаются в теме продукта.»
- [ ] 4. Запустить `python3 tools/sync.py` (после правки) и `python3 tools/validate.py` — код выхода 0.
- [ ] 5. Коммит: «README шкал описывают роли демонстрационного продукта».

### Задача 9: версия набора и отображение в Figma
- Изменить: `spec-versions.json` — `"bundleFormat": "0.19"`
- Изменить: `docs/project/figma/mapping.md:49`

Тест: не применим — версия и текст; проверка — сборка плагина.

- [ ] 1. `spec-versions.json`:
```json
{
  "bundleFormat": "0.19"
}
```
- [ ] 2. `docs/project/figma/mapping.md`, «Foundation-сущности», пункт 2, первое предложение: «2. Переменные создаются для вариантов с величинами; у открытой шкалы ([Открытые шкалы](../contracts/format.md#открытые-шкалы)) — для ролей темы `default`.»
- [ ] 3. Запустить `python3 tools/validate.py` — код выхода 0; `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0.
- [ ] 4. Коммит: «Версия набора 0.19: в наборе контракты role».

### Приёмка
- [ ] Запустить `python3 tools/sync.py` и `python3 tools/presets.py` — `git status --porcelain` пуст.
- [ ] Запустить `ruff format --check && ruff check && pytest -q && python3 tools/validate.py && npm --prefix figma-plugin run typecheck && npm --prefix figma-plugin run build` — код выхода 0
- [ ] Что даёт этот PR — проверено: `grep -rn "ColorRoleScale\|ColorRoleCustom\|TypographyRoleScale\|IconScale" contracts schemas tools docs/project figma themes screens` — пусто.
- [ ] Крайние случаи обработаны: тень `custom` (`ElevationScale`) проходит валидатор, `bundle.values` совпал с эталоном (задача 7, шаг 7).
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам; проверка в Figma — в «После завершения».
- [ ] Документация: README трёх шкал, `format.md`, `values.md`, `mapping.md` — обновлены; `build/bundle-before.json` удалён.

## Открыто
- нет

## После завершения
- Ручная проверка в Figma в открытом PR 2, до слияния (`docs/project/figma/check.md`): собрать набор и плагин из ветки, «Построить foundation», «Отрисовать образцы», «Построить документацию»; ожидаемо — страницы `ColorRole`, `TypographyRole`, `Icon` с прежними ролями и величинами, коллекция `ColorRole` с режимами `light` и `dark`, тень с `custom` в стиле эффекта, образцы без предупреждений о ролях.
