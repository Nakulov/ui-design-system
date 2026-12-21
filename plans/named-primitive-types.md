# Именованные типы над примитивами в контрактах

**Цель:** в формате контрактов появляется именованный тип над `string`, `integer` или `float`, и `Component.id` получает тип `ComponentId`.
**Архитектура:** именованный тип — отдельный контракт с примитивным `type` (`"type": "string"`, `description`, `sample`, у чисел — границы). Мета-схема принимает такой контракт, инструменты раскрывают его в примитив в одном месте — функции `expand` в `tools/registry/contracts.py`. `Component.id` ссылается на новый `core/component/definitions/ComponentId.json` через `$ref`; запись значений в JSON не меняется.
**Стек:** Python 3.11, `jsonschema` (Draft 2020-12), pytest, ruff; JSON-контракты.

---

## Ограничения
- Не трогать: `figma-plugin/` — плагин читает `type` контракта как `string` (`figma-plugin/src/bundle.ts:20`), таблица документации строится только для контрактов с манифестом; у `ComponentId` его нет.
- Не трогать: `contracts/components/image/definitions/ImageOrigin.json` — адрес уже отличён вариантом `oneOf` (решение груминга).
- Не менять запись значений в JSON: модели и образцы пишутся как прежде; меняются только `max.json`, которые переписывает `sync.py`.
- `bundleFormat` в `spec-versions.json` не повышается: формат набора не меняется — контракт переносится целиком, плагин тип не разбирает (`docs/project/architecture/bundle.md`, «Совместимость», п. 3).
- Новый контракт — без `releaseVersions`: вспомогательное определение наследует статус от ссылающегося свойства (`docs/project/contracts/release.md`, «Наследование статусов», п. 5); статус `released` не ставим (CTR-FILE-2).
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: новый вид контракта — именованный тип над примитивом; первый такой тип — `ComponentId`.
- Какую проблему решает, что даёт: `Component.id` — просто `string`, в коде его легко перепутать с любой другой строкой. Генератор (#364) выпустит `@JvmInline value class ComponentId(val value: String)`, и компилятор поймает путаницу.
- Как встраивается: контракт с `"type": "string"` лежит в `definitions/` сущности, на него ссылаются `$ref` свойства, `items` массива или элемента `oneOf`. Везде, где важен примитив — запись значения, границы, заглушка образца, отображение в Figma, — инструменты раскрывают его через `expand`.
- Критерии цели:
  - мета-схема принимает контракт с `type` `string`, `integer`, `float` и отвергает у него чужие поля и границы у `string`;
  - значение, `default` и `sample` свойства со ссылкой на именованный тип проверяются по его примитиву и его границам; нарушенная граница называет тип;
  - `validate.py` проверяет границы самого контракта, `notLessThan` принимает именованный числовой тип;
  - генератор образцов берёт `sample` типа, без него — заглушку примитива;
  - `check_figma` отображает свойство с именованным `string` как `text`;
  - `format.md` описывает именованные типы;
  - `Component.id` ссылается на `ComponentId`; `sync.py` переписывает `max.json` 7 компонентов (`"id": "id"` → `"checkout.payButton"`);
  - `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `pytest` — зелёные.

## Контекст
- Задействованные файлы:
  - `schemas/contract.schema.json` — мета-схема контракта: `type` (:15), `allOf` по видам (:81), `$defs/numberBounds` (:585);
  - `tools/registry/contracts.py` — `bound_errors` (:185), `value_errors` (:322), `checked_errors` (:385), `number` (:425);
  - `tools/validation/check_contracts.py` — `check_contracts` (:75), `_bound_messages` (:196), `_not_less_than_messages` (:211);
  - `tools/generation/samples.py` — `generate.value` (:45);
  - `tools/validation/check_figma.py` — `_mapping` (:297);
  - `docs/project/contracts/format.md` — справочник формата;
  - `contracts/core/component/Component.json:13`, `contracts/core/component/README.md` — поле `id`.
- Паттерны: тесты реестра — помощник `errors()` на выдуманных контрактах (`tests/test_contracts.py:11`); тесты проверок — `report()`/`size()`/`prop()` (`tests/test_check_contracts.py:22-37`); тесты мета-схемы — `write()`/`report(root)` на копии `schemas/` (`tests/test_load.py:16-22`, `tests/conftest.py:14`).
- Не затронуты (проверено): `nested`, `objects`, `state_trees` (`contracts.py:515-617`) — у именованного типа значение не `dict`, обход не идёт; `check_values.py:47` — `valueType` со ссылкой на именованный тип уже даёт ошибку «… типа string, а не object»; `_kind` у `defaultsTo` (`check_contracts.py:181`) — `$ref: Label` и `type: string` уже разные типы.
- Зависимости: `jsonschema` (уже в `tools/requirements.txt`).

## Структура файлов
- Изменить: `schemas/contract.schema.json:15` — `type` контракта принимает примитив именованного типа; `min`/`exclusiveMin`/`max` у контракта; правила вида
- Изменить: `tests/test_load.py:173` — случаи мета-схемы для именованного типа
- Изменить: `tools/registry/contracts.py:62` — `NAMED`, `expand`; `bound_errors` с именем типа; `value_errors`, `checked_errors`, `number` раскрывают именованный тип; вход: `expand(kind: str | Contract | None, bounds: dict[str, Any]) -> tuple[str | Contract | None, dict[str, Any], str | None]`
- Изменить: `tests/test_contracts.py:5` — `expand`, значение, границы, массив, вариант, `notLessThan` с именованным типом
- Изменить: `tools/validation/check_contracts.py:91` — границы самого контракта; `notLessThan` с именованным числовым типом; `_primitive`
- Изменить: `tests/test_check_contracts.py:19` — сообщения о границах типа, `default`/`sample` вне границ типа, `defaultsTo`, `notLessThan`
- Изменить: `tools/generation/samples.py:56` — заглушка именованного типа без `sample`
- Создать: `tests/test_samples.py` — образец со ссылкой на именованный тип
- Изменить: `tools/validation/check_figma.py:297` — `_mapping` раскрывает именованный тип
- Изменить: `tests/test_check_figma.py:39` — именованный `string` отображается как `text`
- Изменить: `docs/project/figma/mapping.md:218` — строка «`$ref` на именованный тип» в таблице «Отображение свойств»
- Изменить: `docs/project/contracts/format.md` — раздел «Именованные типы» и ссылки на него
- Изменить: `docs/project/contracts/files.md:103` — заглушка и подсказка `sample` именованного типа в «Образцах»
- Создать: `contracts/core/component/definitions/ComponentId.json` — именованный тип идентификатора компонента
- Изменить: `contracts/core/component/Component.json:13` — `id` ссылается на `ComponentId`
- Изменить: `contracts/core/component/README.md:13` — «Состав», «Варианты», модель на Kotlin
- Изменить (порождённые `sync.py`): `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/samples/max.json`, `.idea/jsonSchemas.xml`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: отдельный контракт с примитивным `type` (решение груминга): тип объявлен один раз, на него действуют правила ссылок, уникальности имён, `sample` и статусов. Та же форма, что у свойства и элемента `oneOf` с `type`.
- Решения:
  - примитивы — `string`, `integer`, `float`; без `boolean` (смысл выражает `enum`), `color` (у цвета уже свой тип в коде), `payload` (интерфейс приложения) — груминг;
  - границы числового типа — у его контракта, теми же полями, что у свойства; у свойства со ссылкой своих границ нет уже по схеме (`numberBounds` требует `type`) — груминг;
  - раскрытие — одна функция `expand(kind, bounds)`: у именованного типа отдаёт его примитив, его описание как границы и его имя, у другого типа — то, что пришло. Изменено при плане: функция модуля `registry/contracts.py`, а не метод `Registry` — `self` ей не нужен;
  - `value_errors` с контрактом именованного типа передаёт его в `checked_errors` — так значение элемента массива `items.$ref` тоже проверяется по границам типа без отдельной ветки;
  - нарушенная граница типа называет его: `size.a: 101 — больше 100 (Percent)` — граница стоит не у свойства, по пути её не найти;
  - описание `ComponentId` — смысл типа; описание `Component.id` остаётся у свойства: поле `description` у свойства обязательно (`contract.schema.json:290`), роль поля и смысл типа — разные тексты.
- Как вписывается в систему: инструменты видят именованный тип как контракт (`resolve`, ссылки, циклы, имена, статусы) и как примитив там, где нужен примитив.
- Обратная совместимость: не нужна — модели ещё не опубликованы (`Component.json`: `android`, `ios` — `notReleased`), запись JSON прежняя.
- Запасной: поле `typeName` у свойства — переходим, если контракт с примитивным `type` сломает чтение набора в плагине (не ожидается: `bundle.ts:20` — `type: string`).
- Отклонено:
  - поле `typeName` у свойства — копии типа расходятся, уникальность имени проверяется отдельно, имя класса не из имени контракта;
  - вид `raw` с одним свойством — имя поля не появляется в JSON, `required` без смысла, `sample` и `description` в двух местах (CTR-MODEL-5);
  - вид `named` с полем `of` — второе написание примитива рядом с `type`;
  - ветка «именованный тип» в каждом из мест — копии правила, забытое место молча отклоняет значение;
  - только `string` — искусственное исключение в формате;
  - именованный тип для `ImageOrigin.url` — вариант `oneOf` уже отличает адрес, вторая обёртка без новой защиты.

## Технические детали
- Структуры данных: контракт `{ "name", "type": "string" | "integer" | "float", "description", "sample"?, "min"?, "exclusiveMin"?, "max"?, "releaseVersions"? }`.
- Параметры и форматы: сообщение о нарушенной границе типа — `<путь>: <значение> — меньше|больше <граница> (<Имя типа>)`, `… — должно быть больше <граница> (<Имя типа>)`.
- Поток обработки: путь данных прежний — запись JSON не меняется; новый контракт попадает в набор целиком.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: формат знает именованный тип над примитивом
  - [x] Задача 1: Мета-схема принимает именованный тип
  - [x] Задача 2: Реестр раскрывает именованный тип
  - [x] Задача 3: Проверка контрактов видит границы и числа именованного типа
  - [x] Задача 4: Образцы со ссылкой на именованный тип
  - [x] Задача 5: Именованный `string` в Figma — как `string`
  - [x] Задача 6: Справочник формата описывает именованные типы
  - [x] Приёмка
- PR 2: `Component.id` получает тип `ComponentId`
  - [ ] Задача 7: Контракт `ComponentId` и ссылка из `Component.id`
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Генератор Kotlin (#364) выпускает `ComponentId` как `@JvmInline value class` — проверяется в задаче генератора.

## PR 1: формат знает именованный тип над примитивом
**Объём:** `schemas/contract.schema.json`, `tools/registry/contracts.py`, `tools/validation/check_contracts.py`, `tools/generation/samples.py`, `tools/validation/check_figma.py`, `docs/project/contracts/format.md`, `docs/project/contracts/files.md`, `docs/project/figma/mapping.md`, тесты `tests/test_load.py`, `tests/test_contracts.py`, `tests/test_check_contracts.py`, `tests/test_samples.py`, `tests/test_check_figma.py`; ≈ 13 файлов

### Задача 1: Мета-схема принимает именованный тип
- Изменить: `schemas/contract.schema.json:15` — `type` контракта, поля границ, правила вида
- Изменить: `tests/test_load.py:173` — случаи именованного типа

Изменение поведения: тест компилируется на старой схеме.

- [x] 1. Падающий тест: в `tests/test_load.py` перед `@pytest.mark.parametrize(` теста `test_not_less_than_checked_by_schema` (строка 173) вставить:
  ```python
  @pytest.mark.parametrize(
      ("data", "messages"),
      [
          ({"type": "string", "sample": "checkout.payButton"}, []),
          ({"type": "integer", "min": 0, "max": 100}, []),
          ({"type": "boolean"}, ["type: 'boolean' is not one of ['object', 'base', 'enum', 'oneOf']"]),
          ({"type": "string", "min": 1}, ["type: 'string' is not one of ['integer', 'float']"]),
          ({"type": "float", "min": 0, "exclusiveMin": 0}, ["корень: поле «min» здесь не допускается"]),
          ({"type": "string", "values": [ENUM["values"][0]]}, ["корень: поле «values» здесь не допускается"]),
          ({"type": "enum", "values": ENUM["values"], "max": 1}, ["type: 'enum' is not one of ['integer', 'float']"]),
      ],
  )
  def test_named_type_checked_by_schema(root: Path, data: dict, messages: list[str]) -> None:
      write(root, SIZE, dumps({"name": "Size", "description": "Размер", **data}))

      assert report(root) == [f"{SIZE}: {message}" for message in messages]


  ```
- [x] 2. Запустить `pytest tests/test_load.py --no-cov` — падают случаи `data0`, `data1`, `data3`–`data6` (`data2` с `boolean` проходит и на старой схеме): например, `assert ["contracts/foundation/size/Size.json: type: 'string' is not one of ['object', 'base', 'enum', 'oneOf']"] == []` — старая схема не знает `type: string` и полей границ у контракта
- [x] 3. Минимальный код: в `schemas/contract.schema.json`
  - `properties.type` (строки 15–22) заменить на:
    ```json
        "type": {
          "anyOf": [
            {
              "enum": [
                "object",
                "base",
                "enum",
                "oneOf"
              ]
            },
            {
              "$ref": "#/$defs/namedType"
            }
          ]
        },
    ```
  - после `properties.properties` (блок с `"$ref": "#/$defs/property"`, строки 26–32) вставить:
    ```json
        "min": {
          "$ref": "#/$defs/min"
        },
        "exclusiveMin": {
          "$ref": "#/$defs/exclusiveMin"
        },
        "max": {
          "$ref": "#/$defs/max"
        },
    ```
  - первыми элементами корневого `"allOf": [` (строка 81) вставить:
    ```json
        {
          "$ref": "#/$defs/numberBounds"
        },
        {
          "if": {
            "properties": {
              "type": {
                "$ref": "#/$defs/namedType"
              }
            }
          },
          "then": {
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
                    "appearanceContext"
                  ]
                }
              }
            ]
          }
        },
    ```
  - в `$defs` после `primitiveType` (строки 266–275) вставить:
    ```json
        "namedType": {
          "description": "Примитив именованного типа: контракт с таким type — тип над примитивом со своим именем, границами и подсказкой sample (docs/project/contracts/format.md, «Именованные типы»).",
          "enum": [
            "string",
            "integer",
            "float"
          ]
        },
    ```
  Корневой `numberBounds` требует `type` `integer` или `float` при любой границе — так границы запрещены и у `object`, `base`, `enum`, `oneOf`, `string`.
- [x] 4. Запустить `pytest tests/test_load.py --no-cov` — `N passed`
- [x] 5. Запустить `python3 tools/validate.py` — `Ошибок нет` (наши контракты по новой схеме проходят); `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 6. Коммит — тест и схема вместе: «Мета-схема принимает именованный тип над примитивом»

### Задача 2: Реестр раскрывает именованный тип
- Изменить: `tools/registry/contracts.py:62` — `NAMED`; `bound_errors` (:185); `expand` после класса `Variant` (:257); `value_errors` (:322); `checked_errors` (:385); `number` (:425)
- Изменить: `tests/test_contracts.py:5` — импорт `expand`, помощник `errors()`, новые тесты

Новый код: тест импортирует `expand`, без кода не компилируется.

- [x] 1. Тест: в `tests/test_contracts.py`
  - строки 5–20 (импорт, `SIZE`, `AUTO`, `errors()`) заменить на:
    ```python
    from registry.contracts import COMPONENT, CONTRACTS, ROOT, Contract, Registry, expand, load_registry

    SIZE = "foundation/size/Size"
    AUTO = {"$ref": "Mode", "inline": True}
    LABEL = {"name": "Label", "type": "string", "sample": "Купить"}
    PERCENT = {"name": "Percent", "type": "integer", "min": 0, "max": 100}


    def errors(value: object, *properties: dict) -> list[str]:
        rows = {"name": "Rows", "type": "oneOf", "oneOf": [{"name": "count", "type": "integer", "min": 1}, AUTO]}
        size = {"name": "Size", "type": "object", "properties": list(properties)}
        mode = {"name": "Mode", "type": "enum", "values": [{"name": "unlimited"}]}
        share = {"name": "Share", "type": "oneOf", "oneOf": [{"$ref": "Percent"}, AUTO]}
        files = {"Size": size, "Rows": rows, "Mode": mode, "Label": LABEL, "Percent": PERCENT, "Share": share}
        contracts = [
            Contract(ROOT / "contracts/foundation/size" / ("" if name == "Size" else "definitions") / f"{name}.json", data)
            for name, data in files.items()
        ]
        registry = Registry(contracts)
        return list(registry.value_errors(value, registry.by_id[SIZE], "size"))
    ```
  - перед `def test_not_less_than_compares_defaults()` вставить:
    ```python
    def test_expand() -> None:
        label = Contract(ROOT / "contracts/foundation/size/definitions/Label.json", LABEL)
        percent = Contract(ROOT / "contracts/foundation/size/definitions/Percent.json", PERCENT)
        frame = Contract(ROOT / "contracts/foundation/size/definitions/Frame.json", {"name": "Frame", "type": "object"})
        bounds = {"min": 1}

        assert expand(label, bounds) == ("string", LABEL, "Label")
        assert expand(percent, bounds) == ("integer", PERCENT, "Percent")
        assert expand("integer", bounds) == ("integer", bounds, None)
        assert expand(frame, bounds) == (frame, bounds, None)
        assert expand(None, bounds) == (None, bounds, None)


    @pytest.mark.parametrize(("value", "messages"), [("Купить", []), (5, ["size.a: 5 — не string"])])
    def test_named_string(value: object, messages: list[str]) -> None:
        assert errors({"a": value}, prop("a", **{"$ref": "Label"})) == messages


    @pytest.mark.parametrize(
        ("value", "messages"),
        [
            (50, []),
            (-1, ["size.a: -1 — меньше 0 (Percent)"]),
            (101, ["size.a: 101 — больше 100 (Percent)"]),
            (1.5, ["size.a: 1.5 — не integer"]),
        ],
    )
    def test_named_number_bounds(value: object, messages: list[str]) -> None:
        assert errors({"a": value}, prop("a", **{"$ref": "Percent"})) == messages


    def test_named_type_in_array_and_variant() -> None:
        items = prop("a", type="array", items={"$ref": "Percent"})

        assert errors({"a": [50, 101]}, items) == ["size.a[1]: 101 — больше 100 (Percent)"]
        assert errors({"a": {"percent": 101}}, prop("a", **{"$ref": "Share"})) == [
            "size.a.percent: 101 — больше 100 (Percent)"
        ]


    @pytest.mark.parametrize(
        ("ref", "high", "messages"),
        [
            ("Percent", 40, ["size.high: 40 — меньше «low» (50)"]),
            ("Percent", 60, []),
            ("Share", {"percent": 40}, ["size.high: 40 — меньше «low» (50)"]),
            ("Share", {"percent": 60}, []),
        ],
    )
    def test_not_less_than_named_number(ref: str, high: object, messages: list[str]) -> None:
        low = prop("low", **{"$ref": "Percent"})

        assert errors({"low": 50, "high": high}, low, prop("high", notLessThan="low", **{"$ref": ref})) == messages


    ```
- [x] 2. Минимальный код в `tools/registry/contracts.py`:
  - после `NUMBERS = ("integer", "float")` (строка 62):
    ```python
    # Примитивы именованного типа (docs/project/contracts/format.md, «Именованные типы»).
    NAMED = ("string", "integer", "float")
    ```
  - `bound_errors` (строки 185–202) целиком:
    ```python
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
    ```
  - после класса `Variant` (за `return self.target is not None`, строка 255), перед `class Registry`:
    ```python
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
    ```
  - в `value_errors` между `return` после «null не используется» и `if isinstance(kind, str):` (строки 328–329):
    ```python
            if isinstance(kind, Contract) and kind.type in NAMED:
                yield from self.checked_errors(value, kind, {}, at)
                return
    ```
  - в `checked_errors` (строки 385–398): строку `kind: Примитивный тип или контракт.` заменить на `kind: Примитивный тип или контракт; именованный тип проверяется как его примитив с его границами.`, тело — на:
    ```python
            kind, bounds, name = expand(kind, bounds)
            errors = list(self.value_errors(value, kind, at))
            yield from errors or bound_errors(value, bounds, at, name)
    ```
  - в `number` (строки 425–441): строку `Returns` заменить на `Само число, число именованного типа или число варианта `oneOf`; None — числа нет или тип неверный.`, тело — на:
    ```python
            kind = self.resolve(owner, prop.get("$ref")) or prop.get("type")
            if isinstance(kind, Contract) and isinstance(value, dict) and len(value) == 1:
                name, value = next(iter(value.items()))
                kind = next((variant.target for variant in self.variants(kind) if variant.name == name), None)
            kind, _, _ = expand(kind, prop)
            return value if kind in NUMBERS and PRIMITIVES[kind](value) else None
    ```
- [x] 3. Запустить `pytest tests/test_contracts.py --no-cov` — `N passed`
- [x] 4. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 5. Коммит — тест и код вместе: «Реестр раскрывает именованный тип в примитив с его границами»

### Задача 3: Проверка контрактов видит границы и числа именованного типа
- Изменить: `tools/validation/check_contracts.py:13` — импорт `expand`; `check_contracts` (:91) — границы самого контракта; `_bound_messages` (:197) — докстринг; `_not_less_than_messages` (:211); новая `_primitive`
- Изменить: `tests/test_check_contracts.py:19` — константы `PERCENT`, `LABEL`; новые тесты

Изменение поведения. Тесты `test_default_and_sample_out_of_named_bounds` и `test_named_type_not_same_as_primitive` проходят уже после задачи 2 — фиксируют поведение через `check_contracts`; падают `test_bounds_of_named_type` и `test_not_less_than_named_number`.

- [x] 1. Падающий тест: в `tests/test_check_contracts.py`
  - после `BOUNDS = …` (строка 19):
    ```python
    PERCENT = ("contracts/foundation/size/definitions/Percent.json", {"type": "integer", "min": 0, "max": 100})
    LABEL = ("contracts/foundation/size/definitions/Label.json", {"type": "string"})
    ```
  - перед `@pytest.mark.parametrize("low", [prop("b", type="integer"), prop("low", type="string")])` (тест `test_not_less_than_target`):
    ```python
    @pytest.mark.parametrize(
        ("kind", "message"),
        [
            ({"type": "integer", "min": 5, "max": 1}, "min 5 больше max 1"),
            ({"type": "float", "exclusiveMin": 1, "max": 1}, "exclusiveMin 1 не меньше max 1"),
            ({"type": "integer", "min": 0.5}, "граница 0.5 — не integer"),
        ],
    )
    def test_bounds_of_named_type(kind: dict, message: str) -> None:
        assert report((SIZE, kind)) == [f"«Size»: {message} {BOUNDS}"]


    def test_named_type_valid() -> None:
        assert report(size(prop("a", **{"$ref": "Percent"}), prop("b", **{"$ref": "Label"})), PERCENT, LABEL) == []


    def test_default_and_sample_out_of_named_bounds() -> None:
        share = prop("a", default=101, sample=-1, **{"$ref": "Percent"})

        assert report(size(share), PERCENT) == [
            "«a».default: 101 — больше 100 (Percent)",
            "«a».sample: -1 — меньше 0 (Percent)",
        ]
        assert report(size(prop("a", **{"$ref": "Percent"})), (PERCENT[0], PERCENT[1] | {"sample": 200})) == [
            "sample: 200 — больше 100 (Percent)"
        ]


    def test_named_type_not_same_as_primitive() -> None:
        other = prop("b", defaultsTo="a", **{"$ref": "Label"})

        assert report(size(prop("a", type="string"), other), LABEL) == [
            "«b»: тип не совпадает с типом «a» (defaultsTo, docs/project/contracts/format.md, «Свойства»)"
        ]


    def test_not_less_than_named_number() -> None:
        low, high = prop("low", **{"$ref": "Percent"}), prop("a", notLessThan="low", **{"$ref": "Percent"})

        assert report(size(low, high), PERCENT) == []


    ```
- [x] 2. Запустить `pytest tests/test_check_contracts.py --no-cov` — падает: `test_bounds_of_named_type` — `assert [] == ['«Size»: min 5 больше max 1 (docs/project/contracts/format.md, «Границы чисел»)']`; `test_not_less_than_named_number` — `assert ['«a»: notLessThan — соседнее числовое свойство этого объекта …', '«a»: notLessThan только у числа или oneOf с одним числовым вариантом …'] == []`
- [x] 3. Минимальный код в `tools/validation/check_contracts.py`:
  - в импорт `from registry.contracts import (…)` после `Registry,` добавить строку `expand,`
  - в `check_contracts` первой строкой кортежа `for message in (` (строка 91):
    ```python
                *_bound_messages(contract.data),
    ```
  - докстринг `_bound_messages`: `"""Границы свойства, элемента `oneOf` или именованного типа записаны по его типу, нижняя — не больше верхней."""`
  - `_not_less_than_messages` (строки 211–218) целиком и новая функция после неё:
    ```python
    def _not_less_than_messages(registry: Registry, contract: Contract, prop: dict[str, Json]) -> Iterator[str]:
        other = next((item for item in _properties(contract) if item["name"] == prop["notLessThan"]), None)
        if other is None or other is prop or _primitive(registry, contract, other) not in NUMBERS:
            yield f"«{prop['name']}»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}"
        target = registry.resolve(contract, prop.get("$ref"))
        variants = registry.variants(target) if target else []
        numbers = [variant for variant in variants if expand(variant.target, {})[0] in NUMBERS]
        if _primitive(registry, contract, prop) not in NUMBERS and len(numbers) != 1:
            yield f"«{prop['name']}»: notLessThan только у числа или oneOf с одним числовым вариантом {BOUNDS}"


    def _primitive(registry: Registry, contract: Contract, item: dict[str, Json]) -> str | Contract | None:
        """Тип свойства; именованный тип раскрыт в примитив (docs/project/contracts/format.md, «Именованные типы»)."""
        return expand(registry.resolve(contract, item.get("$ref")) or item.get("type"), item)[0]
    ```
- [x] 4. Запустить `pytest tests/test_check_contracts.py --no-cov` — `N passed`
- [x] 5. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `python3 tools/validate.py` — `Ошибок нет`
- [x] 6. Коммит — тест и код вместе: «Проверка контрактов видит границы и числа именованного типа»

### Задача 4: Образцы со ссылкой на именованный тип
- Изменить: `tools/generation/samples.py:13` — импорт `NAMED`; `:56` — заглушка именованного типа
- Создать: `tests/test_samples.py` — образец `min` и `max` со ссылкой на именованный тип

Изменение поведения: `generate` есть, тест компилируется.

- [x] 1. Падающий тест: создать `tests/test_samples.py`:
  ```python
  import pytest

  from generation.samples import generate
  from registry.contracts import ROOT, Contract, Registry

  FOLDER = ROOT / "contracts/foundation/size"
  SIZE = {
      "name": "Size",
      "type": "object",
      "properties": [
          {"name": "label", "$ref": "Label", "required": True},
          {"name": "share", "$ref": "Percent", "required": False},
      ],
  }
  PERCENT = {"name": "Percent", "type": "integer", "min": 0, "max": 100}


  def sample(mode: str, label: dict) -> object:
      size = Contract(FOLDER / "Size.json", SIZE)
      helpers = [Contract(FOLDER / f"definitions/{data['name']}.json", data) for data in (label, PERCENT)]
      return generate(Registry([size, *helpers]), size, mode)


  @pytest.mark.parametrize(
      ("label", "expected"),
      [
          ({"name": "Label", "type": "string", "sample": "Купить"}, "Купить"),
          ({"name": "Label", "type": "string"}, "label"),
      ],
  )
  def test_named_type_sample(label: dict, expected: str) -> None:
      assert sample("min", label) == {"label": expected}
      assert sample("max", label) == {"label": expected, "share": 1}
  ```
- [x] 2. Запустить `pytest tests/test_samples.py --no-cov` — падает: `IndexError: list index out of range` в `samples.py` (`(plain or variants)[0]`) — именованный тип без `sample` уходит в ветку `oneOf`, вариантов нет. Первый случай с `sample` у `Label` падает на том же `Percent` в `max`
- [x] 3. Минимальный код в `tools/generation/samples.py`:
  - импорт: `from registry.contracts import NAMED, has_default`
  - в `value` после `if "sample" in kind.data: return kind.data["sample"]` (строки 56–57):
    ```python
            if kind.type in NAMED:
                return PLACEHOLDERS[kind.type](name)
    ```
- [x] 4. Запустить `pytest tests/test_samples.py --no-cov` — `2 passed`
- [x] 5. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 6. Коммит — тест и код вместе: «Образцы подставляют sample или заглушку именованного типа»

### Задача 5: Именованный `string` в Figma — как `string`
- Изменить: `tools/validation/check_figma.py:7` — импорт `expand`; `_mapping` (:297)
- Изменить: `tests/test_check_figma.py:39` — помощник `Code`, тест
- Изменить: `docs/project/figma/mapping.md:218` — строка таблицы «Отображение свойств»

Изменение поведения.

- [x] 1. Падающий тест: в `tests/test_check_figma.py`
  - в список `HELPERS` после `helper("Frame", …),` (строка 39):
    ```python
        helper("Code", type="string"),
    ```
  - перед `def test_component_without_file()`:
    ```python
    def test_named_string_shown_as_text() -> None:
        project = {"sample": "icon", "properties": {"code": {"as": "override"}}}

        assert component({"sample": "icon"}, ref("code", "Code")) == []
        assert component(project, ref("code", "Code")) == [
            (
                f"{FIGMA}: properties.code: as «override» недопустимо, допустимо: нет "
                "(docs/project/figma/mapping.md, «Отображение свойств»)"
            )
        ]


    ```
- [x] 2. Запустить `pytest tests/test_check_figma.py --no-cov` — падает второе утверждение `test_named_string_shown_as_text`: `assert [] == ['contracts/components/image/figma.json: properties.code: as «override» недопустимо, допустимо: нет …']`. На старом `_mapping` ссылка на контракт `string` уходит в последнюю ветку (`check_figma.py:311`) и даёт `("variant", {"mode", "override"})`: `override` допустим, а первое утверждение проходит.
- [x] 3. Минимальный код в `tools/validation/check_figma.py`:
  - импорт: `from registry.contracts import FRAMES, ROOT, THEMES, Contract, Registry, expand`
  - начало `_mapping` (докстринг и строки 299–303 до `if "extends" in target.data:`) заменить на:
    ```python
        """Возвращает вид свойства Figma по умолчанию и допустимые переопределения (mapping.md, «Отображение свойств»).

        Именованный тип отображается как его примитив (docs/project/contracts/format.md, «Именованные типы»).
        """
        target, _, _ = expand(registry.resolve(owner, prop.get("$ref")) or prop.get("type"), prop)
        if not isinstance(target, Contract):
            return PRIMITIVES.get(target, (None, set()))
    ```
  Поведение прежних случаев сохраняется: `array`, `color`, `payload` и неразрешённая ссылка дают `(None, set())`, как раньше.
- [x] 4. Документация: в `docs/project/figma/mapping.md`, таблица «Отображение свойств» (строки 206–218), после строки `$ref` на `base` (строка 218) вставить:
  ```markdown
  | `$ref` на именованный тип                             | как его примитив            | как у его примитива             |
  ```
  и под таблицей, перед `### Правила отображения`, абзац:
  ```markdown
  Именованный тип ([Именованные типы](../contracts/format.md#именованные-типы)) отображается как его примитив: `$ref` на
  `ComponentId` (`string`) — text, на именованный `integer` или `float` — не отображается, переопределение — variant
  или override.
  ```
- [x] 5. Запустить `pytest tests/test_check_figma.py --no-cov` — `N passed`
- [x] 6. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 7. Коммит — тест, код и `mapping.md` вместе: «Именованный string отображается в Figma как text»

### Задача 6: Справочник формата описывает именованные типы
- Изменить: `docs/project/contracts/format.md` — «Структура контракта» (:23–46), «Составные типы» (после :97), «Запись значений» (:139–153), «Границы чисел» (:261–273), «Композиция типов» п. 4 (:440–445), «Типы в коде» (после :494)
- Изменить: `docs/project/contracts/files.md:103` — «Образцы», п. 4: заглушка и `sample` именованного типа

Тест: не применим — текст справочника; правило «изменение структурных правил меняет мета-схему в том же PR» (`format.md`, принцип 9) выполнено задачей 1. Вставленные строки таблиц выравниваются по ширине колонок соседних строк.

- [x] 1. Таблица полей «Структура контракта» (строки 23–34) — заменить на:
  ```markdown
  | Поле                         | Назначение                                                                                                                   |
  |------------------------------|------------------------------------------------------------------------------------------------------------------------------|
  | `name`                       | Имя сущности, определяемой контрактом.                                                                                       |
  | `type`                       | Тип описываемой сущности.                                                                                                    |
  | `description`                | Текстовое описание сущности.                                                                                                 |
  | `properties`                 | Определяет свойства сущности (для `object` и `base`).                                                                        |
  | `values`                     | Определяет значения перечисления (для `enum`).                                                                               |
  | `oneOf`                      | Определяет альтернативные варианты (для `oneOf`).                                                                            |
  | `min`, `exclusiveMin`, `max` | Границы числа (для именованного типа над `integer` и `float`, [Границы чисел](#границы-чисел)).                              |
  | `extends`                    | Ссылка на базовую модель — контракт типа `base` (для `object`, [Компоненты и базовая модель](#компоненты-и-базовая-модель)). |
  | `appearanceContext`          | Контекст оформления компонента ([Компоненты и базовая модель](#компоненты-и-базовая-модель)).                                |
  | `sample`                     | Подсказка генератору образцов (для `enum`, `oneOf` и именованного типа, [Образцы](files.md#образцы)).                        |
  | `releaseVersions`            | Описывает доступность и версии реализации на целевых платформах.                                                             |
  ```
- [x] 2. Таблица применимости (строки 38–43) — заменить на:
  ```markdown
  | `type`                       | `properties` | `values` | `oneOf` | `sample` | `extends`, `appearanceContext`                                   |
  |------------------------------|--------------|----------|---------|----------|------------------------------------------------------------------|
  | `object`                     | да           | нет      | нет     | нет      | да ([Компоненты и базовая модель](#компоненты-и-базовая-модель)) |
  | `base`                       | да           | нет      | нет     | нет      | нет                                                              |
  | `enum`                       | нет          | да       | нет     | да       | нет                                                              |
  | `oneOf`                      | нет          | нет      | да      | да       | нет                                                              |
  | `string`, `integer`, `float` | нет          | нет      | нет     | да       | нет                                                              |

  Контракт с примитивным `type` — именованный тип ([Именованные типы](#именованные-типы)). Поля `min`, `exclusiveMin` и
  `max` допустимы только у именованного типа над `integer` и `float`.
  ```
- [x] 3. После абзаца «Тип `base` описывает базовую модель …» (заканчивается строкой 97 «… [Компоненты и базовая модель](#компоненты-и-базовая-модель).»), перед `### Независимость от платформ`, вставить:
  ````markdown
  ### Именованные типы

  Именованный тип — контракт, `type` которого — примитив `string`, `integer` или `float`. Он даёт примитиву имя, чтобы в
  коде платформ значение нельзя было перепутать с другим значением того же примитива: идентификатор компонента — с
  текстом подписи.

  ```json
  {
    "name": "ComponentId",
    "type": "string",
    "description": "Идентификатор компонента: стабильная осмысленная строка, а не случайная",
    "sample": "checkout.payButton"
  }
  ```

  1. Поля — `name`, `type`, `description`, `sample` и `releaseVersions`; у `integer` и `float` — ещё `min`,
     `exclusiveMin` и `max` ([Границы чисел](#границы-чисел)). Других полей нет.
  2. На именованный тип ссылаются, как на любой контракт: `$ref` свойства, `items` массива, элемент `oneOf`. Имя — по
     правилам контрактов: уникально во всём `contracts/` ([Структура каталогов](files.md#структура-каталогов)).
  3. Там, где важен примитив, — запись значения, границы, заглушка образца, отображение в Figma — именованный тип ведёт
     себя как свой примитив. Границы и подсказка `sample` берутся у его контракта; у свойства со ссылкой на него своих
     границ нет.
  4. Свойство со ссылкой на именованный тип и свойство с его примитивом — разные типы: `defaultsTo` между ними не
     указывается ([Свойства](#свойства)).
  5. Именованных типов над `boolean`, `color` и `payload` нет: смысл логического значения выражает `enum` с именами
     значений, у цвета уже свой тип в коде платформ, а `payload` — интерфейс, который реализует приложение.
  ````
- [x] 4. Таблица «Запись значений»: после строки `payload` (строка 149) вставить строку:
  ```markdown
  | Именованный тип                               | Как его примитив, без обёртки.                                                         | `"checkout.payButton"`         |
  ```
- [x] 5. «Границы чисел»: в таблице (строки 263–265) значение колонки «Где указывается» у `min`, `exclusiveMin`, `max` — `Свойство, элемент `oneOf` и именованный тип.`; правило 1 (строка 273) — заменить на:
  ```markdown
  1. `min`, `exclusiveMin` и `max` указываются только вместе с `"type": "integer"` или `"type": "float"` — у свойства,
     элемента `oneOf` или именованного типа ([Именованные типы](#именованные-типы)). `min` и `exclusiveMin` вместе не
     указываются.
  ```
- [x] 6. «Композиция типов», правило 4 (строки 440–445): `контракт другого типа (`enum`, `oneOf`, `base`)` → `контракт другого типа (`enum`, `oneOf`, `base`, именованный тип)`; в конец правила после «`data class Fixed(val value: Size)`.» дописать: `Вариант со ссылкой на `ComponentId` — `data class Owner(val value: ComponentId)`.`
- [x] 7. «Типы в коде»: после абзаца «Второй вариант у объекта меняет тип полей …» (строки 493–494) вставить:
  ```markdown
  Именованный тип становится обёрткой над значением примитива с полем `value`:

  | Платформа | В коде                                                   | В JSON                                                               |
  |-----------|----------------------------------------------------------|----------------------------------------------------------------------|
  | Kotlin    | `@JvmInline value class ComponentId(val value: String)`  | Значение примитива без обёртки: `value class` с `@Serializable`.     |
  | Swift     | `struct ComponentId: Hashable { let value: String }`     | Значение примитива без обёртки: разбор через `singleValueContainer`. |

  Границы именованного типа становятся `require` в конструкторе обёртки ([Границы чисел](#границы-чисел)).
  ```
- [x] 8. `docs/project/contracts/files.md`, «Образцы», п. 4:
  - строку заглушек (строки 103–104) заменить на:
    ```markdown
       - примитивные типы — заглушки: `string` — имя свойства или варианта, `integer` и `float` — `1`, `boolean` — `true`,
         `color` — `#000000`, `payload` — `{ "action": <имя свойства> }`; именованный тип без подсказки `sample` — заглушка
         его примитива ([Именованные типы](format.md#именованные-типы));
    ```
  - во втором абзаце (строки 110–111) `ставится у контракта типа `enum` или `oneOf` (действует везде, где тип используется)` → `ставится у контракта типа `enum`, `oneOf` или у именованного типа (действует везде, где тип используется)`
- [x] 9. Проверка: в `format.md` нет битых якорей — `grep -n "#именованные-типы" docs/project/contracts/format.md docs/project/contracts/files.md docs/project/figma/mapping.md` находит ссылки, заголовок `### Именованные типы` в `format.md` есть ровно один
- [x] 10. Коммит: «Справочник формата описывает именованные типы»

### Приёмка
- [x] Запустить `ruff format --check` — `N files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `pytest` — `N passed`, `Required test coverage of 93.0% reached`
- [x] Порог покрытия: `Total coverage` из вывода `pytest` ≥ 94 — поднять `fail_under` в `.coveragerc` до замера с округлением вниз и закоммитить «Порог покрытия поднят до замера»; меньше 94 — не трогать (правила проекта, «Тесты Python»; до плана — 93.32 %) — замер 93.41 %, порог не тронут
- [x] Что даёт этот PR — проверено: формат знает именованный тип, в `contracts/` его пока никто не использует, наши контракты не изменились
- [x] Крайние случаи обработаны: граница у `string`, чужие поля, `boolean` — схема; значение не того примитива, граница типа в массиве и варианте, `default`/`sample` вне границ типа, `defaultsTo` с примитивом, `notLessThan` — тесты задач 2–3

## PR 2: `Component.id` получает тип `ComponentId`
**Объём:** `contracts/core/component/definitions/ComponentId.json`, `contracts/core/component/Component.json`, `contracts/core/component/README.md`, порождённые `sync.py`: 7 × `samples/max.json`, `.idea/jsonSchemas.xml`; ≈ 11 файлов

### Задача 7: Контракт `ComponentId` и ссылка из `Component.id`
- Создать: `contracts/core/component/definitions/ComponentId.json` — именованный тип идентификатора компонента
- Изменить: `contracts/core/component/Component.json:13` — `id` ссылается на `ComponentId`
- Изменить: `contracts/core/component/README.md:13` — «Состав», «Варианты», модель на Kotlin
- Изменить (порождённые): `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/samples/max.json`, `.idea/jsonSchemas.xml`

Тест: не применим — данные контракта; проверка — `validate.py` (мета-схема, ссылки, образцы актуальны).

- [ ] 1. Создать `contracts/core/component/definitions/ComponentId.json`:
  ```json
  {
    "name": "ComponentId",
    "type": "string",
    "description": "Идентификатор компонента: стабильная осмысленная строка, а не случайная. Отличает идентификатор от любой другой строки в коде платформ",
    "sample": "checkout.payButton"
  }
  ```
- [ ] 2. В `contracts/core/component/Component.json` у свойства `id` строку `"type": "string",` (строка 13) заменить на `"$ref": "ComponentId",`
- [ ] 3. В `contracts/core/component/README.md`:
  - в таблицу «Состав» после строки `definitions/ComponentIndicatorAnchor.json` (строка 17):
    ```markdown
    | `definitions/ComponentId.json`              | Идентификатор компонента: именованный тип над `string`.          |
    ```
  - в таблице «Варианты» строку `id` (строка 25) заменить на:
    ```markdown
    | `id`         | `ComponentId`, необязательное                 | UI-тесты, источник событий, ключ элемента в списках, аналитика |
    ```
  - в модели на Kotlin `val id: String?` → `val id: ComponentId?`; после блока `enum class ComponentIndicatorAnchor { … }` внутри того же блока кода добавить:
    ```kotlin

    @JvmInline
    value class ComponentId(val value: String)
    ```
- [ ] 4. Запустить `python3 tools/sync.py` (после правки) — выводит `обновлён contracts/components/<компонент>/samples/max.json` для `badge`, `container`, `image`, `pressable`, `scrollList`, `text`, `textField` и `обновлён .idea/jsonSchemas.xml`; в каждом `max.json` — `"id": "checkout.payButton"` вместо `"id": "id"`
- [ ] 5. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] 6. Запустить `pytest` — `N passed`
- [ ] 7. Коммит — контракт, README и порождённые файлы вместе: «Component.id получает тип ComponentId»

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `pytest` — `N passed`
- [ ] Что даёт этот PR — проверено: `git diff` по `contracts/` — только `ComponentId.json`, `Component.json`, README `Component` и строка `id` в 7 `max.json`; `figma-plugin/` и `spec-versions.json` не менялись
- [ ] Крайние случаи обработаны: именованные образцы с `id` (например, `image/samples/icon.json`) по-прежнему проходят — `validate.py`
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам

## Открыто
- нет

## После завершения
- Ручная проверка: открыть набор ветки в плагине Figma (`python3 tools/bundle.py`, «Открыть файл…») — набор открывается, страница документации `Component` строится, в таблице полей у `id` тип `ComponentId`.
