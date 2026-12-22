# Величины закрытых шкал в контракте

**Цель:** величины `Spacing`, `Size`, `BorderWidth`, `CornerRadius` и `Elevation` записаны в контракте полем `value`, а не в теме.
**Архитектура:** перечисление закрытой шкалы получает поле `valueType`, каждое его значение — поле `value`; валидатор проверяет величины по `valueType`, набор (`collect.py`) собирает их в `values` в прежней форме, поэтому плагин переменных не меняется. Цвет тени — `$ref ColorRole`, у которого появляется вариант `custom { light, dark }`; набор раскладывает пару по режимам `light` и `dark`.
**Стек:** JSON-контракты и JSON Schema 2020-12, Python (`tools/`, pytest, ruff), TypeScript плагина Figma (`figma-plugin/src/render.ts`).

---

## Ограничения
- Не трогать: `figma-plugin/src/foundation.ts` — переменные строятся из `values` набора, форма которых не меняется (решение груминга: правила поиска величин знает инструмент, а не плагин, `docs/project/architecture/bundle.md`).
- Не трогать: 8 контрактов со ссылкой на `ColorRole` — запись существующих значений не меняется (решение груминга).
- Новые свойства и варианты — `notReleased` (CTR-FILE-2): `CornerRadius.custom` и `ColorRole.custom` получают `"figma": "notReleased"`.
- Плагин: тень с цветом-ролью привязывается к переменной роли; цвет-пара рисуется цветом режима `light` без привязки — тёмный режим его не переключает (решение этапа 2, записывается в `render.md`).
- Роль цвета в величине закрытой шкалы запрещена валидатором — только `custom`: `foundation.ts:277` (`syncEffectStyles`) строит стиль эффекта через `rgba(value.color)` и алиас роли не выдержит (решение по ревью плана, В2).
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: поле `valueType` у контракта `enum` и поле `value` у его значений; перенос величин пяти шкал из `themes/default` в контракты; `CornerRadius.custom`; `ColorRole.custom { light, dark }` и `ElevationStyle.color` со ссылкой на `ColorRole`; `notLessThan` между вариантами шкал и `LayoutDimension.max` с `notLessThan: "min"`.
- Какую проблему решает, что даёт: модели, сгенерированные из контракта, получают величины шкал (`Spacing.M.value == 12`); у `CornerRadius` есть произвольный радиус; цвет тени различает светлый и тёмный режим без копии геометрии.
- Как встраивается: проверки валидатора (`tools/validation/`), реестр (`tools/registry/contracts.py`), сборка набора (`tools/bundling/collect.py`); плагин получает те же `values`, что и раньше.
- Критерии цели:
  - величины `Spacing`, `Size`, `BorderWidth`, `CornerRadius` и `Elevation` записаны полем `value` в контрактах;
  - файлов `themes/default/{Spacing,Size,BorderWidth,CornerRadius,Elevation}.values.json` нет;
  - `python3 tools/validate.py` и `python3 tools/bundle.py` проходят;
  - в наборе `values` у числовых шкал прежние величины в режиме `default`, у `Elevation` — режимы `light` и `dark` с прежними параметрами и цветами.

## Контекст
- Задействованные файлы:
  - `schemas/contract.schema.json` — мета-схема контракта (принцип 9 `format.md`);
  - `tools/registry/contracts.py:346` (`variants`), `:385` (`value_errors`), `:486` (`number`) — реестр;
  - `tools/validation/check_contracts.py:76` (`check_contracts`), `:213` (`_not_less_than_messages`);
  - `tools/validation/check_values.py:31` (`check_values`), `:52` (`check_themes`);
  - `tools/validation/check_figma.py:86` (`check_figma_foundation`);
  - `tools/validation/check_documentation.py:61` (`check_previews`);
  - `tools/bundling/collect.py:56` (`_values`);
  - `figma-plugin/src/render.ts:16-20` (типы), `:577` (`paint`), `:688` (тень `custom`), `:709` (`radius`);
  - `contracts/foundation/{spacing,size,borderWidth,cornerRadius,elevation,colorRole}/` — контракты и README;
  - `contracts/core/layout/definitions/LayoutDimension.json` — `min` и `max` размера.
- Паттерны: проверка — функция `check_*(repo)` или `_…_messages` с тестом на каждое сообщение (`docs/project/README.md`, «Тесты Python»); ссылки контрактов — `registry.resolve`; величины в набор — `_values` в `collect.py`.
- Зависимости: `jsonschema` (проверка схемы в `tools/validation/load.py`), Figma Plugin API (`figma.variables.setBoundVariableForEffect`).

## Структура файлов

PR 1 — формат величин в контракте:
- Изменить: `schemas/contract.schema.json` — `valueType` у `enum`, `value` у значения, условия обязательности.
- Изменить: `tests/test_load.py` — случаи схемы для `valueType` и `value`.
- Изменить: `tools/registry/contracts.py` — `Registry.scale(contract)`, `Registry.value_type(scale)`; вход: `scale(contract: Contract) -> Contract | None`, `value_type(scale: Contract) -> str | Contract | None`.
- Изменить: `tests/test_contracts.py` — шкала `oneOf` и `enum`, тип величин.
- Изменить: `tools/validation/check_contracts.py:76` — `_scale_messages`: величины по `valueType`, цвет в величине — только `custom`.
- Изменить: `tests/test_check_contracts.py` — сообщения о величинах шкалы.
- Изменить: `tools/validation/check_values.py:31`, `:52` — файл значений шкалы с величинами в контракте — ошибка; тема его не требует.
- Изменить: `tests/test_check_values.py` — оба случая.
- Изменить: `tools/validation/check_figma.py:86` — тип величин из контракта или файла темы.
- Изменить: `tests/test_check_figma.py` — `figma.json` шкалы с величинами в контракте.
- Изменить: `tools/validation/check_documentation.py:61` — превью нужно и шкале с величинами в контракте.
- Изменить: `tests/test_check_documentation.py` — превью шкалы с величинами в контракте.
- Изменить: `tools/bundling/collect.py:56` — `values` шкал из контракта, режим `default`.
- Изменить: `tests/test_collect.py` — величины из контракта в наборе.
- Изменить: `docs/project/contracts/format.md` — принцип 8, поля контракта, «Перечисления».
- Изменить: `docs/project/contracts/values.md` — вступление, пример, правило 2 «Тем».
- Изменить: `docs/project/contracts/files.md` — правило 4, слой `foundation`, пример дерева.
- Изменить: `docs/project/architecture/bundle.md` — раздел «Значения».
- Изменить: `docs/project/figma/mapping.md` — «Ответственность», «Foundation-сущности».
- Изменить: `docs/project/contracts/new-component.md:11` — величины закрытых шкал в контракте, а не в теме.
- Изменить: `.coveragerc` — порог покрытия по замеру (если вырос).

PR 2 — числовые шкалы несут свои величины:
- Изменить: `contracts/foundation/spacing/definitions/SpacingScale.json`, `size/definitions/SizeScale.json`, `borderWidth/definitions/BorderWidthScale.json`, `cornerRadius/definitions/CornerRadiusScale.json` — `valueType` и `value`, описания без чисел.
- Удалить: `themes/default/{Spacing,Size,BorderWidth,CornerRadius}.values.json`.
- Изменить: `contracts/foundation/{spacing,size,borderWidth,cornerRadius}/README.md` — источник величин, модель Kotlin с полем `value`.
- Изменить: `docs/project/contracts/values.md` — дерево темы.
- Создать: `contracts/foundation/cornerRadius/definitions/CornerRadiusCustom.json` — произвольный радиус.
- Изменить: `contracts/foundation/cornerRadius/CornerRadius.json` — вариант `custom`.
- Изменить: `figma-plugin/src/render.ts:20`, `:709` — `cornerRadius` принимает `custom`.
- Изменить: `tools/registry/contracts.py:486` — `number`, новые `carries_number`, `variant_number`.
- Изменить: `tests/test_contracts.py` — `notLessThan` между вариантами шкалы.
- Изменить: `tools/validation/check_contracts.py:213` — `notLessThan` у `oneOf` с числовым вариантом с обеих сторон.
- Изменить: `tests/test_check_contracts.py` — новые и изменённые сообщения `notLessThan`.
- Изменить: `docs/project/contracts/format.md` — правила 3 и 6 «Границ чисел».
- Изменить: `contracts/core/layout/definitions/LayoutDimension.json` — `max.notLessThan: "min"`.
- Изменить: `.coveragerc` — порог покрытия по замеру (если вырос).

PR 3 — цвет тени: роль или пара цветов:
- Создать: `contracts/foundation/colorRole/definitions/ColorRoleCustom.json` — пара цветов `light` и `dark`.
- Изменить: `contracts/foundation/colorRole/ColorRole.json` — вариант `custom`, подсказка `sample`.
- Изменить: `contracts/foundation/colorRole/README.md` — состав, варианты, модель, ограничения.
- Изменить: `tools/bundling/collect.py` — цвет-пара по режимам, роль — алиасом.
- Изменить: `tests/test_collect.py` — величины тени по режимам.
- Изменить: `docs/project/architecture/bundle.md` — правило о режимах цвета.
- Изменить: `contracts/foundation/elevation/definitions/ElevationStyle.json` — `color` — `$ref ColorRole`.
- Изменить: `contracts/foundation/elevation/definitions/ElevationScale.json` — `valueType` и `value`.
- Изменить: `contracts/foundation/elevation/Elevation.json` — описание без «задаются темой».
- Удалить: `themes/default/Elevation.values.json`.
- Изменить: `contracts/foundation/elevation/README.md` — источник величин, модель, рекомендации.
- Изменить: `docs/project/contracts/values.md` — дерево темы.
- Изменить: `figma-plugin/src/render.ts:16`, `:577`, `:688` — цвет `custom` и тень с ролью.
- Изменить: `docs/project/figma/render.md` — правило 3 «Общих правил».
- Изменить: `.coveragerc` — порог покрытия по замеру.

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — величина записывается полем `value` у значения `enum`, тип — полем `valueType` у контракта `enum`; есть `valueType` — `value` обязателен у каждого значения.
- Решения:
  - перечисление с `valueType` находит `Registry.scale`: сам `enum` или `enum`, развёрнутый в `oneOf` через `inline` — одна точка для валидатора и набора;
  - набор кладёт величины шкалы в `values` в той же форме, что файл значений: `foundation.ts` не меняется;
  - `bundleFormat` не повышается: раздел `contracts` переносится в набор как есть (`bundle.md`, «Контракты», п. 1), а форма `values` и типы `bundle.ts` не меняются; новые поля контрактов плагин читать не обязан;
  - режимы величин: `default`, если в типе величины нет ссылки на `ColorRole`; иначе — имена свойств `ColorRole.custom` (`light`, `dark`); роль цвета в величине шкалы — ошибка валидатора (задача 3), в набор не попадает;
  - `ColorRole.sample = "primary"` — без подсказки `max.json` 8 контрактов выбрал бы `custom` (первый вариант с данными-объектом, `files.md`, «Образцы», пункт 4); `"primary"` — тот же выбор, что сейчас;
  - `notLessThan` разрешён, если с обеих сторон число или `oneOf` с вариантом, который несёт число; сравниваются числа выбранных вариантов (решение груминга).
- Как вписывается в систему: другие темы по-прежнему задают величины контрактов без `valueType`; файл значений шкалы в любой теме — ошибка валидатора.
- Обратная совместимость: не нужна для данных — файлы пяти шкал удаляются в той же задаче; для кода приложений модель меняется ожидаемо (общее поле `value`, решение эпика).
- Запасной: нет — подход принят на груминге, альтернативы отклонены там.
- Отклонено (из груминга):
  - величина `Elevation` отдельным объектом на `light` и `dark` — геометрия одинакова в обоих режимах, две копии разойдутся;
  - пара `{ light, dark }` прямо в `ElevationStyle.color` — цвет должен быть ссылкой на `ColorRole`;
  - одиночный цвет третьим вариантом — цвет без тёмного варианта, одно значение двумя записями;
  - файл величин рядом с контрактом вместо поля — генератор читает два файла, величина не в контракте;
  - плагин сам читает `value` из контракта — нарушает договорённость `architecture/bundle.md`;
  - отдельный тип-обёртка над `ColorRole` — не нужен: `ColorRole` уже `oneOf`.

## Технические детали
- Структуры данных и изменения:
  - контракт `enum`: `"valueType": "integer"` или `"valueType": { "$ref": "ElevationStyle" }`; значение: `{ "name": "m", "description": "Средний отступ", "value": 12 }`;
  - `ColorRole`: `oneOf` — `ColorRoleScale` (`inline`) и `{ "$ref": "ColorRoleCustom", "name": "custom" }`; запись — `"primary"` или `{ "custom": { "light": "#0000001F", "dark": "#00000052" } }`.
- Параметры и форматы: порядок полей — как в `properties` схемы (JSON-FMT-4): у контракта `valueType` перед `values`, у значения `value` после `description`.
- Поток обработки: контракт → `load.py` (схема) → `check_contracts` (`value` по `valueType`) → `collect._values` → `values[<id>]` = `{ valueType, modes }` → `foundation.ts` (переменные, без изменений).

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: формат величин в контракте
  - [x] Задача 1: схема контракта принимает `valueType` и `value`
  - [x] Задача 2: реестр находит шкалу с величинами
  - [x] Задача 3: величины шкалы проверяются по `valueType`
  - [x] Задача 4: файл значений шкалы из контракта — ошибка, тема его не требует
  - [x] Задача 5: `figma.json` и превью у шкалы с величинами в контракте
  - [x] Задача 6: набор собирает величины шкалы из контракта
  - [x] Задача 7: документация формата величин
  - [x] Приёмка
- PR 2: числовые шкалы несут свои величины
  - [x] Задача 8: величины `Spacing`, `Size`, `BorderWidth`, `CornerRadius` в контрактах
  - [x] Задача 9: `CornerRadius.custom`
  - [x] Задача 10: `notLessThan` сравнивает варианты шкал
  - [x] Задача 11: `LayoutDimension.max` не меньше `min`
  - [x] Приёмка
- PR 3: цвет тени — роль или пара цветов
  - [x] Задача 12: `ColorRole.custom`
  - [x] Задача 13: набор раскладывает цвет-пару по режимам
  - [x] Задача 14: величины `Elevation` в контракте
  - [x] Задача 15: плагин рисует цвет `custom` и тень с ролью
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Проверка в Figma по `docs/project/figma/check.md` для PR 2 и PR 3: «Построить foundation», «Отрисовать образцы» — коллекции `Spacing`, `Size`, `BorderWidth`, `CornerRadius` с прежними величинами, `Elevation` с режимами `light` и `dark` и прежними цветами, стили `elevation/*` не изменились.

## PR 1: формат величин в контракте
**Объём:** `schemas/contract.schema.json`, `tools/registry/contracts.py`, `tools/validation/{check_contracts,check_values,check_figma,check_documentation}.py`, `tools/bundling/collect.py`, их тесты, `docs/project/{contracts/format.md,contracts/values.md,contracts/files.md,contracts/new-component.md,architecture/bundle.md,figma/mapping.md}`, `.coveragerc`, `ruff.toml` — величины в контракте допустимы, проверяются и попадают в набор; ≈ 21 файл

### Задача 1: схема контракта принимает `valueType` и `value`
- Изменить: `schemas/contract.schema.json` — поле `valueType` корня, поле `value` у `enumValue`, условия в `allOf`
- Изменить: `tests/test_load.py` — случаи схемы

- [x] 1. Падающий тест: в `tests/test_load.py` после `test_named_type_checked_by_schema` добавить
  ```python
  SCALE_VALUE = {"name": "m", "description": "Средний", "value": 12}


  @pytest.mark.parametrize(
      ("data", "messages"),
      [
          ({"valueType": "integer", "values": [SCALE_VALUE]}, []),
          ({"valueType": {"$ref": "SizeStyle"}, "values": [SCALE_VALUE | {"value": {}}]}, []),
          ({"valueType": "integer"}, ["values/0: 'value' is a required property"]),
          ({"values": [SCALE_VALUE]}, ["values/0: поле «value» здесь не допускается"]),
      ],
  )
  def test_value_type_checked_by_schema(root: Path, data: dict, messages: list[str]) -> None:
      write(root, SIZE, dumps(ENUM | data))

      assert report(root) == [f"{SIZE}: {message}" for message in messages]


  def test_value_type_only_for_enum(root: Path) -> None:
      data = {"name": "Size", "type": "oneOf", "description": "Размер", "valueType": "integer"}
      write(root, SIZE, dumps(data | {"oneOf": [{"name": "a", "type": "integer"}]}))

      assert report(root) == [f"{SIZE}: корень: поле «valueType» здесь не допускается"]
  ```
- [x] 2. Запустить `pytest tests/test_load.py --no-cov` — падает: `assert ["…: корень: Additional properties are not allowed ('valueType' was unexpected)"] == []` в первых двух случаях
- [x] 3. Минимальный код: в `schemas/contract.schema.json`
  - в корневые `properties` перед `"values"` вставить
    ```json
        "valueType": {
          "$ref": "#/$defs/valueType"
        },
    ```
  - в `allOf` корня после `{ "$ref": "#/$defs/numberBounds" },` вставить
    ```json
        {
          "if": {
            "properties": {
              "type": {
                "const": "enum"
              }
            }
          },
          "then": {
            "if": {
              "required": [
                "valueType"
              ]
            },
            "then": {
              "properties": {
                "values": {
                  "items": {
                    "required": [
                      "value"
                    ]
                  }
                }
              }
            },
            "else": {
              "properties": {
                "values": {
                  "items": {
                    "not": {
                      "required": [
                        "value"
                      ]
                    }
                  }
                }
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
        },
    ```
  - в `$defs.enumValue.properties` после `"description"` вставить
    ```json
            "value": {
              "description": "Величина значения закрытой шкалы, записанная по valueType перечисления (docs/project/contracts/format.md, «Перечисления»); запись проверяет tools/validate.py.",
              "not": {
                "type": "null"
              }
            },
    ```
  - в `$defs` после `"primitiveType"` добавить
    ```json
        "valueType": {
          "description": "Тип величин закрытой шкалы: примитив или ссылка на контракт типа object (docs/project/contracts/format.md, «Перечисления»); тип контракта по ссылке проверяет tools/validate.py.",
          "anyOf": [
            {
              "$ref": "#/$defs/primitiveType"
            },
            {
              "type": "object",
              "required": [
                "$ref"
              ],
              "properties": {
                "$ref": {
                  "$ref": "#/$defs/ref"
                }
              },
              "additionalProperties": false
            }
          ]
        },
    ```
- [x] 4. Запустить `pytest tests/test_load.py --no-cov` — `N passed`
- [x] 5. Запустить `ruff format`, затем `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `python3 tools/validate.py` — код выхода 0
- [x] 6. Коммит — тест и схема вместе: «Схема контракта принимает valueType и value»

### Задача 2: реестр находит шкалу с величинами
- Изменить: `tools/registry/contracts.py:346` — после `variants` методы `scale` и `value_type`
- Изменить: `tests/test_contracts.py` — новые тесты

- [x] 1. Тест: в `tests/test_contracts.py` в конец файла добавить
  ```python
  SCALE = {"name": "SizeScale", "type": "enum", "valueType": "integer", "values": [{"name": "m", "value": 12}]}
  INLINE = {"name": "Size", "type": "oneOf", "oneOf": [{"$ref": "SizeScale", "inline": True}]}


  def scales(*contracts: dict) -> Registry:
      folder = ROOT / "contracts/foundation/size"
      return Registry(
          [
              Contract(folder / ("" if data["name"] == "Size" else "definitions") / f"{data['name']}.json", data)
              for data in contracts
          ]
      )


  def test_scale_of_one_of_and_enum() -> None:
      registry = scales(INLINE, SCALE)
      scale = registry.by_id["foundation/size/SizeScale"]

      assert registry.scale(registry.by_id[SIZE]) is scale
      assert registry.scale(scale) is scale


  @pytest.mark.parametrize(
      "contracts",
      [
          (INLINE, {"name": "SizeScale", "type": "enum", "values": [{"name": "m"}]}),
          ({"name": "Size", "type": "object", "properties": []},),
          ({"name": "Size", "type": "enum", "values": [{"name": "m"}]},),
      ],
  )
  def test_no_scale(contracts: tuple[dict, ...]) -> None:
      registry = scales(*contracts)

      assert registry.scale(registry.by_id[SIZE]) is None


  def test_value_type() -> None:
      style = {"name": "SizeStyle", "type": "object", "properties": []}
      registry = scales(SCALE | {"valueType": {"$ref": "SizeStyle"}}, style)
      scale = registry.by_id["foundation/size/SizeScale"]

      primitive = scales(SCALE)
      broken = scales(SCALE | {"valueType": {"$ref": "Nope"}})

      assert primitive.value_type(primitive.by_id["foundation/size/SizeScale"]) == "integer"
      assert registry.value_type(scale) is registry.by_id["foundation/size/SizeStyle"]
      assert broken.value_type(broken.by_id["foundation/size/SizeScale"]) is None
  ```
- [x] 2. Минимальный код: в `tools/registry/contracts.py` после метода `variants` (`:346-364`) добавить
  ```python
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
          """Тип величин закрытой шкалы (docs/project/contracts/format.md, «Перечисления»).

          Args:
              scale: Перечисление с `valueType`.

          Returns:
              Примитивный тип, контракт по ссылке или None — ссылка не разрешилась.
          """
          kind = scale.data["valueType"]
          return kind if isinstance(kind, str) else self.resolve(scale, kind["$ref"])
  ```
- [x] 3. Запустить `pytest tests/test_contracts.py --no-cov` — `N passed`
- [x] 4. Запустить `ruff format`, `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 5. Коммит — тест и код вместе: «Реестр находит шкалу с величинами в контракте»

### Задача 3: величины шкалы проверяются по `valueType`
- Изменить: `tools/validation/check_contracts.py:29`, `:91` — константа `SCALES`, вызов и функция `_scale_messages`
- Изменить: `tests/test_check_contracts.py` — тесты

- [x] 1. Падающий тест: в `tests/test_check_contracts.py` после `BOUNDS = …` добавить константы и в конец файла — тесты
  ```python
  SCALES = "(docs/project/contracts/format.md, «Перечисления»)"
  SCALE = "contracts/foundation/size/definitions/SizeScale.json"
  STYLE = (
      "contracts/foundation/size/definitions/SizeStyle.json",
      {"type": "object", "properties": [{"name": "blur", "type": "float", "min": 0, "required": True}]},
  )
  ```
  ```python
  def scale(kind: object, values: list[object], *others: tuple[str, dict]) -> list[str]:
      items = [{"name": f"v{number}", "value": value} for number, value in enumerate(values)]
      main = (SIZE, {"type": "oneOf", "oneOf": [{"$ref": "SizeScale", "inline": True}]})
      return report(main, (SCALE, {"type": "enum", "valueType": kind, "values": items}), *others)


  def test_scale_values_of_value_type() -> None:
      assert scale("integer", [12, "x", 1.5]) == ["«v1».value: 'x' — не integer", "«v2».value: 1.5 — не integer"]
      assert scale({"$ref": "SizeStyle"}, [{"blur": 2}, {"blur": -1}, {}], STYLE) == [
          "«v1».value.blur: -1 — меньше 0",
          "«v2».value: нет обязательного поля «blur»",
      ]


  def test_scale_value_type_not_object() -> None:
      assert scale({"$ref": "Percent"}, [1], PERCENT) == [
          f"valueType ссылается на Percent типа integer, а не object {SCALES}"
      ]


  def test_scale_color_only_custom() -> None:
      roles = "contracts/foundation/colorRole"
      role = (
          f"{roles}/ColorRole.json",
          {
              "type": "oneOf",
              "oneOf": [{"$ref": "ColorRoleScale", "inline": True}, {"$ref": "ColorRoleCustom", "name": "custom"}],
          },
      )
      names = (f"{roles}/definitions/ColorRoleScale.json", {"type": "enum", "values": [{"name": "shadow"}]})
      pair = (
          f"{roles}/definitions/ColorRoleCustom.json",
          {"type": "object", "properties": [prop("light", type="color"), prop("dark", type="color")]},
      )
      shadow = (
          "contracts/foundation/size/definitions/SizeStyle.json",
          {"type": "object", "properties": [prop("color", **{"$ref": "foundation/colorRole/ColorRole"})]},
      )
      custom = {"color": {"custom": {"light": "#000000", "dark": "#FFFFFF"}}}

      assert scale({"$ref": "SizeStyle"}, [custom, {"color": "shadow"}], shadow, role, names, pair) == [
          f"«v1».value.color: роль цвета в величине закрытой шкалы не допускается — только custom {SCALES}"
      ]
  ```
- [x] 2. Запустить `pytest tests/test_check_contracts.py --no-cov -k scale` — падает: `assert [] == ["«v1».value: 'x' — не integer", …]`
- [x] 3. Минимальный код: в `tools/validation/check_contracts.py` после `BOUNDS = …` (`:29`) добавить
  ```python
  SCALES = "(docs/project/contracts/format.md, «Перечисления»)"
  # Роль цвета: в величине закрытой шкалы — только custom (format.md, «Перечисления»).
  COLOR_ROLE = "foundation/colorRole/ColorRole"
  ```
  в `check_contracts` в кортеж сообщений после `*_bound_messages(contract.data),` добавить строку `*_scale_messages(repo.registry, contract),`; после функции `_bound_messages` добавить
  ```python
  def _scale_messages(registry: Registry, contract: Contract) -> Iterator[str]:
      """Величины значений закрытой шкалы записаны по её `valueType`."""
      if "valueType" not in contract.data:
          return
      kind = registry.value_type(contract)
      if kind is None:
          return
      if isinstance(kind, Contract) and kind.type != "object":
          yield f"valueType ссылается на {kind.name} типа {kind.type}, а не object {SCALES}"
          return
      for item in contract.data["values"]:
          errors = list(registry.checked_errors(item["value"], kind, {}, f"«{item['name']}».value"))
          yield from errors or _role_messages(registry, kind, item)


  def _role_messages(registry: Registry, kind: str | Contract, item: dict[str, Json]) -> Iterator[str]:
      """Цвет в величине шкалы — пара `custom`: стиль эффекта Figma строится по цвету, а не по переменной роли."""
      if not isinstance(kind, Contract):
          return
      for owner, prop in registry.declared_properties(kind):
          target = registry.resolve(owner, prop.get("$ref"))
          if target is not None and target.id == COLOR_ROLE and isinstance(item["value"].get(prop["name"]), str):
              yield (
                  f"«{item['name']}».value.{prop['name']}: роль цвета в величине закрытой шкалы не допускается — "
                  f"только custom {SCALES}"
              )
  ```
- [x] 4. Запустить `pytest tests/test_check_contracts.py --no-cov` — `N passed`
- [x] 5. Запустить `ruff format`, `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 6. Коммит — тест и код вместе: «Величины шкалы проверяются по valueType»

### Задача 4: файл значений шкалы из контракта — ошибка, тема его не требует
- Изменить: `tools/validation/check_values.py:41`, `:61-66` — `check_values`, `check_themes`
- Изменить: `tests/test_check_values.py` — тест

- [x] 1. Падающий тест: в `tests/test_check_values.py` в конец файла добавить
  ```python
  SPACING = Path("themes/default/Spacing.values.json")
  SCALE_REGISTRY = Registry(
      [
          Contract(
              ROOT / "contracts/foundation/spacing/Spacing.json",
              {"name": "Spacing", "type": "enum", "valueType": "integer", "values": [{"name": "m", "value": 12}]},
          )
      ]
  )


  def test_scale_values_not_in_theme() -> None:
      found = {SPACING: values("foundation/spacing/Spacing", {"default": {"m": 12}})}
      repo = Repo(files=frozenset(found), registry=SCALE_REGISTRY, values=found)

      assert [str(problem) for problem in check_values(repo)] == [
          f"{SPACING}: величины Spacing записаны в контракте (valueType): файл значений не нужен ({VALUES_DOC}, «Темы»)"
      ]
      assert list(check_themes(Repo(registry=SCALE_REGISTRY))) == []
  ```
- [x] 2. Запустить `pytest tests/test_check_values.py --no-cov -k scale` — падает: `assert [] == ['themes/default/Spacing.values.json: величины Spacing записаны в контракте …']`
- [x] 3. Минимальный код: в `tools/validation/check_values.py`
  - в `check_values` после `if target is None: continue` вставить
    ```python
            if repo.registry.scale(target) is not None:
                yield Problem(
                    path,
                    f"величины {target.name} записаны в контракте (valueType): файл значений не нужен "
                    "(docs/project/contracts/values.md, «Темы»)",
                )
                continue
    ```
  - в `check_themes` заменить
    ```python
            is_foundation = contract.kind == "public" and contract.layer == "foundation"
            if is_foundation and DEFAULT_THEME / f"{contract.name}.values.json" not in repo.values:
    ```
    на
    ```python
            is_foundation = contract.kind == "public" and contract.layer == "foundation"
            in_contract = repo.registry.scale(contract) is not None
            if is_foundation and not in_contract and DEFAULT_THEME / f"{contract.name}.values.json" not in repo.values:
    ```
    и первую строку докстринга `check_themes` — на `"""Проверяет темы: в default есть величины foundation без величин в контракте, в остальных — все режимы default.`
- [x] 4. Запустить `pytest tests/test_check_values.py --no-cov` — `N passed`
- [x] 5. Запустить `ruff format`, `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 6. Коммит — тест и код вместе: «Файл значений шкалы с величинами в контракте — ошибка»

### Задача 5: `figma.json` и превью у шкалы с величинами в контракте
- Изменить: `tools/validation/check_figma.py:86-108` — тип величин через `_value_type`
- Изменить: `tools/validation/check_documentation.py:61-76` — превью и у шкалы из контракта
- Изменить: `tests/test_check_figma.py`, `tests/test_check_documentation.py` — тесты

- [x] 1. Падающие тесты: в `tests/test_check_figma.py` после `test_foundation_fields` добавить
  ```python
  def test_foundation_values_in_contract() -> None:
      scale = contract(SIZE, type="enum", valueType="integer", values=[{"name": "m", "value": 12}])
      figma = {SIZE_FIGMA: {"$ref": "Size", "scopes": ["GAP"]}}
      with_file = Repo(files=frozenset(figma), figma=figma, registry=Registry([scale, *HELPERS]))
      without_file = Repo(registry=Registry([scale, *HELPERS]))

      assert [str(problem) for problem in check_figma_foundation(with_file)] == []
      assert [str(problem) for problem in check_figma_foundation(without_file)] == [
          f"{SIZE}: нет figma.json: scopes переменных {FOUNDATION}"
      ]
  ```
  в `tests/test_check_documentation.py` после тестов превью добавить
  ```python
  def test_preview_of_values_in_contract() -> None:
      scale = contract(SIZE, type="enum", valueType="integer", values=[])
      repo = Repo(registry=Registry([BASE, scale]))

      assert [str(problem) for problem in check_previews(repo)] == [
          f"{SIZE}: нет превью величин {PREVIEW.as_posix()} {LIBRARY}"
      ]
  ```
- [x] 2. Запустить `pytest tests/test_check_figma.py tests/test_check_documentation.py --no-cov -k "values_in_contract"` — падают: `assert ['contracts/foundation/size/figma.json: файл нужен только сущности с примитивным valueType …'] == []` и `assert [] == ['contracts/foundation/size/Size.json: нет превью величин …']`
- [x] 3. Минимальный код:
  - в `tools/validation/check_figma.py` тело цикла `check_figma_foundation` после `continue` заменить на
    ```python
            kind = _value_type(repo, contract)
            path = _file(contract)
            if not isinstance(kind, str):
                if path in repo.files:
                    yield Problem(path, f"файл нужен только сущности с примитивным valueType {WHERE_FOUNDATION}")
            elif path not in repo.files:
                yield Problem(contract_path(contract), f"нет {path.name}: scopes переменных {WHERE_FOUNDATION}")
            elif path in repo.figma:
                for message in _foundation_messages(contract, repo.figma[path], kind):
                    yield Problem(path, message)
    ```
    и после `check_figma_foundation` добавить
    ```python
    def _value_type(repo: Repo, contract: Contract) -> object:
        """Тип величин foundation-сущности: `valueType` шкалы в контракте или файла значений темы default."""
        scale = repo.registry.scale(contract)
        if scale is not None:
            return repo.registry.value_type(scale)
        values = repo.values.get((THEMES / "default").relative_to(ROOT) / f"{contract.name}.values.json")
        return None if values is None else values["valueType"]
    ```
    (`Contract`, `THEMES`, `ROOT` уже импортированы, `check_figma.py:7`)
  - в `tools/validation/check_documentation.py` в `check_previews` условие
    ```python
            and DEFAULT_THEME / f"{contract.name}.values.json" in repo.values
    ```
    заменить на
    ```python
            and (DEFAULT_THEME / f"{contract.name}.values.json" in repo.values or repo.registry.scale(contract) is not None)
    ```
    и первую строку докстринга — на `"""Проверяет, что превью есть у каждой публичной foundation-сущности с величинами и только у неё.`
- [x] 4. Запустить `pytest tests/test_check_figma.py tests/test_check_documentation.py --no-cov` — `N passed`
- [x] 5. Запустить `ruff format`, `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 6. Коммит — тесты и код вместе: «figma.json и превью у шкалы с величинами в контракте»

### Задача 6: набор собирает величины шкалы из контракта
- Изменить: `tools/bundling/collect.py:9`, `:56-69` — константа `DEFAULT_MODE`, `_values`, новая `_scale_values`
- Изменить: `tests/test_collect.py` — тест

- [x] 1. Падающий тест: в `tests/test_collect.py` после `test_values_of_default_theme` добавить
  ```python
  def test_values_from_contract() -> None:
      folder = ROOT / "contracts/foundation/spacing"
      scale = {"name": "SpacingScale", "type": "enum", "valueType": "integer"}
      registry = Registry(
          [
              Contract(
                  folder / "Spacing.json",
                  {"name": "Spacing", "type": "oneOf", "oneOf": [{"$ref": "SpacingScale", "inline": True}]},
              ),
              Contract(
                  folder / "definitions/SpacingScale.json",
                  scale | {"values": [{"name": "s", "value": 8}, {"name": "m", "value": 12}]},
              ),
          ]
      )
      values = bundle(registry=registry)["values"]

      assert values["foundation/spacing/Spacing"] == {
          "valueType": "integer",
          "modes": [{"name": "default", "values": {"s": 8, "m": 12}}],
      }
      assert "foundation/spacing/SpacingScale" not in values
  ```
- [x] 2. Запустить `pytest tests/test_collect.py --no-cov -k from_contract` — падает: `KeyError: 'foundation/spacing/Spacing'`
- [x] 3. Минимальный код: в `tools/bundling/collect.py` после `SECTION = …` добавить
  ```python
  DEFAULT_MODE = "default"  # режим величин закрытой шкалы из контракта (bundle.md, «Значения»)
  ```
  в `_values` перед `return result` вставить
  ```python
      for contract in repo.registry:
          scale = repo.registry.scale(contract)
          if contract.kind == "public" and scale is not None:
              result[contract.id] = _scale_values(scale)
  ```
  после `_values` добавить
  ```python
  def _scale_values(scale: Contract) -> Json:
      """Величины закрытой шкалы из контракта — как файл значений с одним режимом (bundle.md, «Значения»)."""
      return {
          "valueType": _rewrite_refs(scale.data["valueType"], scale.path),
          "modes": [{"name": DEFAULT_MODE, "values": {item["name"]: item["value"] for item in scale.data["values"]}}],
      }
  ```
- [x] 4. Запустить `pytest tests/test_collect.py --no-cov` — `N passed`
- [x] 5. Запустить `ruff format`, `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 6. Коммит — тест и код вместе: «Набор собирает величины шкалы из контракта»

### Задача 7: документация формата величин
- Изменить: `docs/project/contracts/format.md`, `docs/project/contracts/values.md`, `docs/project/contracts/files.md`, `docs/project/contracts/new-component.md`, `docs/project/architecture/bundle.md`, `docs/project/figma/mapping.md`

Тест: не применим — текст документации без логики.

- [x] 1. `docs/project/contracts/format.md`:
  - принцип 8 заменить на `8. Контракт описывает тип сущности. Величины значений записывает только закрытая шкала — перечисление, величины которого задаёт дизайн-система ([Перечисления](#перечисления)); остальные величины задаются темами ([Значения](values.md)).`
  - в таблицу «Структура контракта» после строки `values` добавить строку `| \`valueType\` | Тип величин значений закрытой шкалы (для \`enum\`, [Перечисления](#перечисления)). |`
  - после абзаца «Контракт с примитивным `type` — именованный тип …» добавить предложение `Поле \`valueType\` допустимо только у \`enum\`.`
  - в таблицу полей значения перечисления после `description` добавить строку `| \`value\` | Величина значения закрытой шкалы. |`
  - после «Поля `name` и `description` обязательны.» добавить абзац:
    ```
    Закрытая шкала — перечисление, имена и величины которого задаёт дизайн-система (например, `SpacingScale`), —
    указывает поле `valueType`: имя примитивного типа ([Примитивные типы](#примитивные-типы)) или `{ "$ref": "..." }` на
    контракт типа `object`. Тогда каждое значение содержит поле `value` — величину, записанную по правилам
    [записи значений](#запись-значений). Без `valueType` поля `value` у значений нет. Тема величины закрытой шкалы не
    меняет: файла значений у неё нет ([Темы](values.md#темы)). Числа в `description` не пишутся. Цвет `ColorRole` в
    величине закрытой шкалы — только вариант `custom`, роль не допускается: стиль эффекта Figma строится по цвету, а не
    по переменной роли.
    ```
  - пример `SpacingScale` заменить на
    ```json
    {
      "name": "SpacingScale",
      "type": "enum",
      "description": "Именованные значения шкалы отступов",
      "valueType": "integer",
      "values": [
        { "name": "zero", "description": "Отсутствие отступа", "value": 0 },
        { "name": "xs2", "description": "Минимальный отступ", "value": 2 }
      ]
    }
    ```
- [x] 2. `docs/project/contracts/values.md`:
  - первый абзац заменить на
    ```
    Контракт описывает тип сущности: набор вариантов, значений и свойств. Конкретные величины (например, цвет роли
    `primary`) хранятся отдельно от контрактов в файлах значений, сгруппированных в темы ([Темы](#темы)). Это позволяет задавать
    разные величины для тем, брендов и режимов внутри темы (например, `light` и `dark`) без изменения контракта.
    Исключение — закрытые шкалы (например, отступы): их величины записаны в контракте полем `value`
    ([Перечисления](format.md#перечисления)), и тема их не меняет.
    ```
  - «Величины, указанные в `description`, являются справочными. Источником истины для величин являются файлы значений.» заменить на «Величины в `description` не пишутся: у закрытых шкал источник истины — поле `value` контракта, у остальных — файлы значений.»
  - «например `themes/default/Spacing.values.json`» заменить на «например `themes/default/ColorRole.values.json`»
  - пример файла значений заменить на
    ```json
    {
      "$ref": "foundation/colorRole/ColorRole",
      "valueType": "color",
      "modes": [
        {
          "name": "light",
          "values": {
            "primary": "#C9A227"
          }
        },
        {
          "name": "dark",
          "values": {
            "primary": "#E5B74F"
          }
        }
      ]
    }
    ```
  - правило 2 «Тем» заменить на `2. Тема \`default\` является темой по умолчанию и содержит файлы значений для всех публичных контрактов, у которых есть величины, кроме закрытых шкал: их величины записаны в контракте ([Перечисления](format.md#перечисления)). Файл значений закрытой шкалы в любой теме — ошибка.`
- [x] 3. `docs/project/contracts/files.md`:
  - правило 4 заменить на `4. Величины публичных сущностей хранятся не в каталоге сущности, а в темах ([Темы](values.md#темы)); исключение — закрытые шкалы: их величины записаны в контракте ([Перечисления](format.md#перечисления)).`
  - в таблице слоёв «Базовые сущности дизайн-системы с величинами в темах: отступы, цвета, типографика и т. д.» заменить на «Базовые сущности дизайн-системы с величинами: отступы, цвета, типографика и т. д.»
  - в дереве структуры каталогов строку `    Spacing.values.json` заменить на `    ColorRole.values.json`
- [x] 4. `docs/project/architecture/bundle.md`:
  - описание строки `values` таблицы набора заменить на «Величины по идентификатору контракта: файлы значений темы и закрытые шкалы из контрактов ([Значения](#значения)).»
  - правило 1 «Значений» дополнить: «…для внутреннего контракта темы, или идентификатор публичного контракта закрытой шкалы ([Перечисления](../contracts/format.md#перечисления)).»
  - в конец «Значений» добавить `6. Величины закрытой шкалы собираются из полей \`value\` её перечисления: \`valueType\` — \`valueType\` перечисления, режим один — \`default\`.`
- [x] 5. `docs/project/figma/mapping.md`:
  - строку «Ответственность» `| Файл значений | Величины foundation-сущностей по режимам ([Значения](../contracts/values.md)). |` заменить на `| Файл значений, поле \`value\` | Величины foundation-сущностей: в темах по режимам ([Значения](../contracts/values.md)), у закрытых шкал — в контракте. |` (выравнивание столбцов — по таблице)
  - в «Соответствии сущностей» «Foundation-сущность с файлом значений» → «Foundation-сущность с величинами», «Контракт, файл значений темы, `figma.json`» → «Контракт, величины ([Значения](../architecture/bundle.md#значения)), `figma.json`»
  - правило 1 «Foundation-сущностей» заменить на `1. Каждая foundation-сущность с величинами отображается в одну коллекцию переменных Figma. Величины берутся из набора: тема \`default\` или поле \`value\` закрытой шкалы ([Значения](../architecture/bundle.md#значения)).`
  - в правиле 2 «для вариантов из файла значений» → «для вариантов с величинами»; в правиле 3 «`modes` файла значений» → «режимам величин в наборе»; последнюю строку раздела «…напрямую из контракта и файла значений…» → «…напрямую из контракта и его величин…»
- [x] 6. `docs/project/contracts/new-component.md:11`: строку `| \`contracts/foundation/\`, \`themes/default/\` | добавить величины, если нужны новые |` заменить на `| \`contracts/foundation/\`, \`themes/default/\` | добавить величины, если нужны новые: у закрытой шкалы — полем \`value\` в контракте, у остальных — в теме |`
- [x] 7. Коммит: «Документация формата величин в контракте»

### Задача 7а: план не форматируется ruff

Блоки кода в `plans/*.md` — код будущих задач, а не код проекта: `ruff format --check` по всему дереву на них падает.

- [x] 1. В `ruff.toml` после строки `src = ["tools"]` добавить
  ```toml
  # Планы — markdown с кодом будущих задач, а не код проекта: ruff их не форматирует и не проверяет.
  extend-exclude = ["plans"]
  ```
- [x] 2. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 3. Коммит: «Планы не форматируются ruff»

### Приёмка
- [x] Запустить `ruff format --check` — `N files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден; `TOTAL` с округлением вниз выше `fail_under` — поднять `fail_under` в `.coveragerc` до него (PY-TEST-2) и закоммитить «Поднять порог покрытия»
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Что даёт этот PR — проверено: контракт с `valueType` проходит схему, его величины проверяются и попадают в `values` набора (тесты задач 1–6)
- [x] Крайние случаи обработаны: `value` без `valueType`, `valueType` не у `enum`, `valueType` на не-`object`, роль цвета в величине шкалы, файл значений шкалы в теме

## PR 2: числовые шкалы несут свои величины
**Объём:** 4 контракта `*Scale.json`, `CornerRadiusCustom.json`, `CornerRadius.json`, 4 README, `values.md`, `format.md`, `LayoutDimension.json`, `tools/registry/contracts.py`, `tools/validation/check_contracts.py`, 2 теста, `render.ts`, `.coveragerc`; удаляются 4 файла темы — величины `Spacing`, `Size`, `BorderWidth`, `CornerRadius` из контракта; ≈ 19 файлов

### Задача 8: величины `Spacing`, `Size`, `BorderWidth`, `CornerRadius` в контрактах
- Изменить: `contracts/foundation/spacing/definitions/SpacingScale.json`, `size/definitions/SizeScale.json`, `borderWidth/definitions/BorderWidthScale.json`, `cornerRadius/definitions/CornerRadiusScale.json`
- Удалить: `themes/default/Spacing.values.json`, `Size.values.json`, `BorderWidth.values.json`, `CornerRadius.values.json`
- Изменить: `contracts/foundation/{spacing,size,borderWidth,cornerRadius}/README.md`, `docs/project/contracts/values.md`

Тест: не применим — данные без логики; проверка формата — `validate.py` (схема и `_scale_messages` задачи 3) и сверка набора.

- [x] 1. `SpacingScale.json` целиком:
  ```json
  {
    "name": "SpacingScale",
    "type": "enum",
    "description": "Именованные значения шкалы отступов",
    "valueType": "integer",
    "values": [
      {
        "name": "zero",
        "description": "Отсутствие отступа",
        "value": 0
      },
      {
        "name": "xs2",
        "description": "Минимальный отступ",
        "value": 2
      },
      {
        "name": "xs",
        "description": "Очень маленький отступ",
        "value": 4
      },
      {
        "name": "s",
        "description": "Маленький отступ",
        "value": 8
      },
      {
        "name": "m",
        "description": "Средний отступ",
        "value": 12
      },
      {
        "name": "l",
        "description": "Большой отступ",
        "value": 16
      },
      {
        "name": "xl",
        "description": "Очень большой отступ",
        "value": 24
      },
      {
        "name": "xl2",
        "description": "Крупный отступ",
        "value": 32
      },
      {
        "name": "xl3",
        "description": "Максимальный отступ шкалы",
        "value": 48
      }
    ]
  }
  ```
- [x] 2. `SizeScale.json` — та же раскладка, `"valueType": "integer"`, значения (имя — описание — величина): `zero` — «Нулевой размер» — 0; `xs2` — «Минимальный размер» — 12; `xs` — «Очень маленький размер» — 16; `s` — «Маленький размер» — 24; `m` — «Средний размер» — 32; `l` — «Большой размер» — 40; `xl` — «Очень большой размер» — 48; `xl2` — «Крупный размер» — 56; `xl3` — «Максимальный размер шкалы» — 64. `description` контракта — прежнее.
- [x] 3. `BorderWidthScale.json` — та же раскладка, `"valueType": "integer"`: `zero` — «Без обводки» — 0; `s` — «Обычная обводка и разделители» — 1; `m` — «Выделение: фокус, выбранный элемент» — 2; `l` — «Акцентная обводка и индикаторы» — 4.
- [x] 4. `CornerRadiusScale.json` — та же раскладка, `"valueType": "integer"`: `zero` — «Без скругления» — 0; `xs` — «Минимальное скругление» — 4; `s` — «Малое скругление» — 8; `m` — «Среднее скругление» — 12; `l` — «Большое скругление» — 16; `xl` — «Очень большое скругление» — 24; `full` — описание прежнее (в нём поведение, а не число) — 9999.
- [x] 5. Удалить `themes/default/Spacing.values.json`, `Size.values.json`, `BorderWidth.values.json`, `CornerRadius.values.json`; в дереве «Тем» `docs/project/contracts/values.md` убрать строки `BorderWidth.values.json`, `CornerRadius.values.json`, `Size.values.json`, `Spacing.values.json`.
- [x] 6. README четырёх шкал (`<Имя>` — `Spacing`, `Size`, `BorderWidth`, `CornerRadius`):
  - строку «Величины шкалы задаются в темах: по умолчанию — `themes/default/<Имя>.values.json`.» заменить на «Величины шкалы записаны в контракте: поле `value` значений `definitions/<Имя>Scale.json`. Тема их не меняет.»
  - строку «Величины справочные: источником истины является `themes/default/<Имя>.values.json`.» заменить на «Величины справочные: источником истины является `definitions/<Имя>Scale.json`.»
  - модель Kotlin: у интерфейса — общее поле `val value: Int`, у каждого `data object` — `{ override val value = <величина> }`, у `Custom` — `override val value: Int`; образец для `Spacing`:
    ```kotlin
    sealed interface Spacing {
        val value: Int

        data object Zero : Spacing { override val value = 0 }
        data object Xs2 : Spacing { override val value = 2 }
        data object Xs : Spacing { override val value = 4 }
        data object S : Spacing { override val value = 8 }
        data object M : Spacing { override val value = 12 }
        data object L : Spacing { override val value = 16 }
        data object Xl : Spacing { override val value = 24 }
        data object Xl2 : Spacing { override val value = 32 }
        data object Xl3 : Spacing { override val value = 48 }
        data class Custom(override val value: Int) : Spacing
    }
    ```
  - абзац после модели («Величины значений шкалы не входят в тип: …») заменить: `Spacing` — «Величина входит в тип: общее поле `value`, у `Custom` — собственная.» и блок кода `val Spacing.dp: Dp get() = value.dp` вместо `when`; `Size`, `BorderWidth` — «Величина входит в тип: общее поле `value`, у `Custom` — собственная, например `Size.M.value`.»; `CornerRadius` — «Величина входит в тип: общее поле `value`, например `CornerRadius.M.value`.» (без «генерируются из файла значений»)
- [x] 7. Запустить `python3 tools/sync.py` — код выхода 0; `git status --short contracts` — изменены только файлы этой задачи (образцы не меняются)
- [x] 8. Запустить `python3 tools/validate.py` — код выхода 0
- [x] 9. Запустить `python3 tools/bundle.py`, затем `python3 -c "import json; v = json.load(open('build/bundle.json'))['values']; print(v['foundation/spacing/Spacing'], v['foundation/cornerRadius/CornerRadius']['modes'][0]['values']['full'])"` — `{'valueType': 'integer', 'modes': [{'name': 'default', 'values': {'zero': 0, 'xs2': 2, 'xs': 4, 's': 8, 'm': 12, 'l': 16, 'xl': 24, 'xl2': 32, 'xl3': 48}}]} 9999`
- [x] 10. Коммит: «Величины Spacing, Size, BorderWidth и CornerRadius в контрактах»

### Задача 9: `CornerRadius.custom`
- Создать: `contracts/foundation/cornerRadius/definitions/CornerRadiusCustom.json` — произвольный радиус
- Изменить: `contracts/foundation/cornerRadius/CornerRadius.json` — вариант `custom`
- Изменить: `contracts/foundation/cornerRadius/README.md` — состав, варианты, ограничения
- Изменить: `figma-plugin/src/render.ts:20`, `:709` — `cornerRadius` типа `Token`

Тест: не применим к контракту — проверка формата `validate.py`; плагин — `typecheck`.

- [x] 1. Создать `CornerRadiusCustom.json`:
  ```json
  {
    "name": "CornerRadiusCustom",
    "type": "object",
    "description": "Произвольный радиус скругления вне шкалы",
    "properties": [
      {
        "name": "value",
        "type": "integer",
        "min": 0,
        "required": true,
        "description": "Радиус скругления в условных единицах"
      }
    ]
  }
  ```
- [x] 2. В `CornerRadius.json` в `oneOf` после элемента `CornerRadiusScale` добавить
  ```json
      {
        "$ref": "CornerRadiusCustom",
        "name": "custom",
        "releaseVersions": {
          "figma": "notReleased"
        }
      }
  ```
- [x] 3. README `cornerRadius`: в «Состав» строку `| \`definitions/CornerRadiusCustom.json\` | Вспомогательный объект: произвольный радиус вне шкалы. |`; в таблицу вариантов строку `| \`custom\` | произвольное целое |`; в модель Kotlin `data class Custom(override val value: Int) : CornerRadius`; абзац «Контракт имеет тип `oneOf` с одним развёрнутым перечислением, чтобы произвольный радиус (`custom`) можно было добавить …» и пункт ограничений «Произвольный радиус вне шкалы (`custom`) пока не предусмотрен.» — убрать; в «Рекомендации» добавить «- `custom` используйте только в исключительных случаях, когда ни одно значение шкалы не подходит.»
- [x] 4. В `figma-plugin/src/render.ts`: `cornerRadius?: string;` → `cornerRadius?: Token;`; `private radius(node: FrameNode | RectangleNode, token: string, at: string)` → `private radius(node: FrameNode | RectangleNode, token: Token, at: string)` (`assign` уже принимает `Token`, `render.ts:566`)
- [x] 5. Запустить `python3 tools/sync.py` — код выхода 0, образцы не меняются (`"sample": "m"` у `CornerRadius`)
- [x] 6. Запустить `python3 tools/validate.py` — код выхода 0; `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0
- [x] 7. Коммит: «Произвольный радиус скругления CornerRadius.custom»

### Задача 10: `notLessThan` сравнивает варианты шкал
- Изменить: `tools/registry/contracts.py:486-502` — `number`; новые `carries_number`, `variant_number`
- Изменить: `tools/validation/check_contracts.py:7-21`, `:213-221` — импорт без `expand`, `_not_less_than_messages`, новая `_has_number`
- Изменить: `tests/test_contracts.py`, `tests/test_check_contracts.py`
- Изменить: `docs/project/contracts/format.md` — правила 3 и 6 «Границ чисел»

- [x] 1. Падающие тесты:
  - `tests/test_contracts.py`: в `errors` в словарь `files` добавить три контракта
    ```python
        scale = {"name": "Scale", "type": "enum", "valueType": "integer"}
        scale["values"] = [{"name": "none"}, {"name": "s", "value": 8}, {"name": "l", "value": 16}]
        step = {"name": "Step", "type": "oneOf", "oneOf": [{"$ref": "Scale", "inline": True}, {"$ref": "Custom", "name": "custom"}]}
        custom = {"name": "Custom", "type": "object", "properties": [{"name": "value", "type": "integer", "required": True}]}
    ```
    (`"Scale": scale, "Step": step, "Custom": custom` — в `files`), и тест
    ```python
    @pytest.mark.parametrize(
        ("value", "messages"),
        [
            ({"low": "l", "high": "s"}, ["size.high: 8 — меньше «low» (16)"]),
            ({"low": "s", "high": "l"}, []),
            ({"low": "l", "high": {"custom": {"value": 8}}}, ["size.high: 8 — меньше «low» (16)"]),
            ({"low": {"custom": {"value": 8}}, "high": "l"}, []),
            ({"low": "l", "high": "none"}, []),
        ],
    )
    def test_not_less_than_between_scales(value: dict, messages: list[str]) -> None:
        low, high = prop("low", **{"$ref": "Step"}), prop("high", notLessThan="low", **{"$ref": "Step"})

        assert errors(value, low, high) == messages
    ```
  - `tests/test_check_contracts.py`: в `test_not_less_than_named_string` текст `kind` → `f"«b»: notLessThan только у числа или oneOf с числовым вариантом {BOUNDS}"`; `test_not_less_than_without_single_number` заменить на
    ```python
    def test_not_less_than_without_number() -> None:
        message = f"notLessThan только у числа или oneOf с числовым вариантом {BOUNDS}"
        numbers = [{"name": name, "type": "integer"} for name in ("count", "share")]
        names = [{"name": name, "type": "string"} for name in ("path", "url")]
        contract = image(
            prop("low", type="integer"),
            prop("a", type="string", notLessThan="low"),
            prop("b", notLessThan="low", **{"$ref": "ImageSource"}),
        )

        assert report(COMPONENT, APPEARANCE, (SOURCE, {"type": "oneOf", "oneOf": numbers}), contract) == [
            f"«a»: {message}"
        ]
        assert report(COMPONENT, APPEARANCE, (SOURCE, {"type": "oneOf", "oneOf": names}), contract) == [
            f"«a»: {message}",
            f"«b»: {message}",
        ]


    def test_not_less_than_between_scales() -> None:
        main = (SIZE, {"type": "oneOf", "oneOf": [{"$ref": "SizeScale", "inline": True}, {"$ref": "SizeCustom", "name": "custom"}]})
        scale = (SCALE, {"type": "enum", "valueType": "integer", "values": [{"name": "s", "value": 8}]})
        custom = ("contracts/foundation/size/definitions/SizeCustom.json", {"type": "object", "properties": [prop("value", type="integer")]})
        size_ref = {"$ref": "foundation/size/Size"}
        contract = image(prop("low", **size_ref), prop("high", notLessThan="low", **size_ref))

        assert report(COMPONENT, APPEARANCE, main, scale, custom, contract) == []
    ```
    (длинные строки разнесёт `ruff format`)
- [x] 2. Запустить `pytest tests/test_contracts.py tests/test_check_contracts.py --no-cov -k not_less_than` — падают: `assert [] == ['size.high: 8 — меньше «low» (16)']` и `assert ['«low»…', '«high»: notLessThan только у числа или oneOf с одним числовым вариантом …'] == []`
- [x] 3. Минимальный код:
  - `tools/registry/contracts.py`: метод `number` заменить на
    ```python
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
    ```
  - `tools/validation/check_contracts.py`: из импорта `registry.contracts` убрать `expand`; `_not_less_than_messages` заменить на
    ```python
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
    ```
- [x] 4. Запустить `pytest tests/test_contracts.py tests/test_check_contracts.py --no-cov` — `N passed`
- [x] 5. `docs/project/contracts/format.md`, «Границы чисел»: правило 3 заменить на
  ```
  3. `notLessThan` называет другое свойство того же объекта. Оба свойства — число или `oneOf`, в котором есть вариант
     с числом: значение закрытой шкалы с числовым `valueType` несёт свою величину `value`
     ([Перечисления](#перечисления)), вариант-число — само число, вариант-объект — своё свойство `value` типа
     `integer` или `float`. Сравниваются числа выбранных вариантов; вариант без числа подходит всегда.
  ```
  правило 6 — дополнить: «У `notLessThan` между шкалами сравниваются их поля `value`: `require(max.value >= min.value)`.»
- [x] 6. Запустить `ruff format`, `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `python3 tools/validate.py` — код выхода 0
- [x] 7. Коммит — тесты и код вместе: «notLessThan сравнивает варианты шкал»

### Задача 11: `LayoutDimension.max` не меньше `min`
- Изменить: `contracts/core/layout/definitions/LayoutDimension.json` — `notLessThan` у `max`

Тест: не применим — данные; правило проверено тестами задачи 10, контракт и модели проверяет `validate.py`.

- [x] 1. В свойство `max` после `"$ref": "foundation/size/Size",` вставить `"notLessThan": "min",`
- [x] 2. Запустить `python3 tools/sync.py` — код выхода 0; `python3 tools/validate.py` — код выхода 0 (ни одна модель не задаёт `min` больше `max`; есть — ⚠️ и вопрос пользователю, модели не правим молча)
- [x] 3. Коммит: «LayoutDimension.max не меньше min»

### Приёмка
- [x] Запустить `ruff format --check` — `N files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден; `TOTAL` с округлением вниз выше `fail_under` — поднять `fail_under` в `.coveragerc` до него (PY-TEST-2) и закоммитить «Поднять порог покрытия»
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: четырёх файлов темы нет, величины в наборе прежние (задача 8, шаг 9)
- [x] Крайние случаи обработаны: `full` = 9999 сохранён; вариант без числа в `notLessThan` подходит; образцы не изменились
- [x] В «Вручную» PR — сценарий проверки в Figma (`check.md`): «Построить foundation» — коллекции `Spacing`, `Size`, `BorderWidth`, `CornerRadius` с прежними величинами — ✋ вручную: не автоматизируется, проверяет человек

## PR 3: цвет тени — роль или пара цветов
**Объём:** `ColorRoleCustom.json`, `ColorRole.json`, README `colorRole` и `elevation`, `ElevationStyle.json`, `ElevationScale.json`, `Elevation.json`, `collect.py`, `test_collect.py`, `bundle.md`, `values.md`, `render.ts`, `render.md`, `.coveragerc`; удаляется `themes/default/Elevation.values.json` — величины `Elevation` в контракте с цветом по режимам; ≈ 14 файлов

### Задача 12: `ColorRole.custom`
- Создать: `contracts/foundation/colorRole/definitions/ColorRoleCustom.json` — пара цветов
- Изменить: `contracts/foundation/colorRole/ColorRole.json` — вариант `custom`, `"sample": "primary"`
- Изменить: `contracts/foundation/colorRole/README.md`

Тест: не применим — данные; проверка формата `validate.py`, неизменность образцов — `sync.py`.

- [x] 1. Создать `ColorRoleCustom.json`:
  ```json
  {
    "name": "ColorRoleCustom",
    "type": "object",
    "description": "Произвольный цвет вне ролей: отдельно для светлого и тёмного режима",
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
- [x] 2. В `ColorRole.json` после `"description"` вставить `"sample": "primary",`; в `oneOf` после элемента `ColorRoleScale` добавить
  ```json
      {
        "$ref": "ColorRoleCustom",
        "name": "custom",
        "releaseVersions": {
          "figma": "notReleased"
        }
      }
  ```
- [x] 3. README `colorRole`: в «Состав» строку `| \`definitions/ColorRoleCustom.json\` | Вспомогательный объект: пара цветов вне ролей. |`; после таблицы ролей абзац «`custom` — произвольный цвет вне ролей: пара `light` и `dark`, например `{ "custom": { "light": "#0000001F", "dark": "#00000052" } }`; в файл значений не входит. Одиночного цвета нет: у каждого цвета есть тёмный вариант.»; в модель Kotlin перед `// …` строку `data class Custom(val light: Color, val dark: Color) : ColorRole`; в «Рекомендации» «- `custom` используйте только для цвета без роли, например цвета тени `Elevation`.»; пункт ограничений «Произвольный цвет вне ролей (`custom`) пока не предусмотрен; добавляется новым элементом `oneOf`.» заменить на «В Figma цвет `custom` рисуется цветом режима `light` без привязки к переменной: тёмный режим его не переключает.»
- [x] 4. Запустить `python3 tools/sync.py` — код выхода 0; `git status --short contracts` — изменены только файлы `colorRole/` (образцы 8 контрактов со ссылкой на `ColorRole` не меняются)
- [x] 5. Запустить `python3 tools/validate.py` — код выхода 0
- [x] 6. Коммит: «Произвольный цвет ColorRole.custom: пара light и dark»

### Задача 13: набор раскладывает цвет-пару по режимам
- Изменить: `tools/bundling/collect.py` — `_scale_values` с реестром, новые `_color_fields`, `_color_modes`, `_in_mode`
- Изменить: `tests/test_collect.py` — тест

- [x] 1. Падающий тест: в `tests/test_collect.py` после `test_values_from_contract` добавить
  ```python
  def foundation(path: str, **data: Json) -> Contract:
      return Contract(ROOT / "contracts/foundation" / path, {"name": Path(path).stem} | data)


  SHADOW = {"blur": 3, "color": {"custom": {"light": "#0000001F", "dark": "#00000052"}}}
  SHADOWS = Registry(
      [
          foundation(
              "colorRole/ColorRole.json",
              type="oneOf",
              oneOf=[{"$ref": "ColorRoleScale", "inline": True}, {"$ref": "ColorRoleCustom", "name": "custom"}],
          ),
          foundation("colorRole/definitions/ColorRoleScale.json", type="enum", values=[{"name": "shadow"}]),
          foundation(
              "colorRole/definitions/ColorRoleCustom.json",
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
      ]
  )


  def test_scale_colors_by_mode() -> None:
      assert bundle(registry=SHADOWS)["values"]["foundation/elevation/Elevation"] == {
          "valueType": {"$ref": "foundation/elevation/ElevationStyle"},
          "modes": [
              {"name": "light", "values": {"s": {"blur": 3, "color": "#0000001F"}}},
              {"name": "dark", "values": {"s": {"blur": 3, "color": "#00000052"}}},
          ],
      }
  ```
- [x] 2. Запустить `pytest tests/test_collect.py --no-cov -k colors_by_mode` — падает: `assert {… 'modes': [{'name': 'default', …}]} == {… 'modes': [{'name': 'light', …}, …]}`
- [x] 3. Минимальный код: в `tools/bundling/collect.py`
  - после `DEFAULT_MODE = …` добавить
    ```python
    COLOR_ROLE = "foundation/colorRole/ColorRole"  # цвет-пара раскладывается по режимам (bundle.md, «Значения»)
    ```
  - в `_values` вызов `_scale_values(scale)` → `_scale_values(repo.registry, scale)`
  - `_scale_values` заменить и добавить функции после неё:
    ```python
    def _scale_values(registry: Registry, scale: Contract) -> Json:
        """Величины закрытой шкалы из контракта — как файл значений (bundle.md, «Значения»).

        Режимы — `default`, а если в величине есть цвет `ColorRole` — режимы его пары `custom`.
        """
        colors = _color_fields(registry, registry.value_type(scale))
        modes = _color_modes(registry) if colors else [DEFAULT_MODE]
        return {
            "valueType": _rewrite_refs(scale.data["valueType"], scale.path),
            "modes": [
                {
                    "name": mode,
                    "values": {item["name"]: _in_mode(item["value"], colors, mode) for item in scale.data["values"]},
                }
                for mode in modes
            ],
        }


    def _color_fields(registry: Registry, kind: str | Contract | None) -> set[str]:
        """Свойства объекта величины со ссылкой на `ColorRole`."""
        if not isinstance(kind, Contract) or kind.type != "object":
            return set()
        return {
            prop["name"]
            for owner, prop in registry.declared_properties(kind)
            if (target := registry.resolve(owner, prop.get("$ref"))) is not None and target.id == COLOR_ROLE
        }


    def _color_modes(registry: Registry) -> list[str]:
        """Режимы цвета — свойства варианта `custom` у `ColorRole`."""
        custom = next(variant.target for variant in registry.variants(registry.by_id[COLOR_ROLE]) if variant.has_data)
        return [prop["name"] for prop in registry.properties(custom)]


    def _in_mode(value: Json, colors: set[str], mode: str) -> Json:
        """Величина в режиме: пара `custom` заменена цветом режима; роль в величине шкалы запрещает валидатор."""
        if not colors:
            return value
        return {key: item["custom"][mode] if key in colors else item for key, item in value.items()}
    ```
- [x] 4. Запустить `pytest tests/test_collect.py --no-cov` — `N passed`
- [x] 5. `docs/project/architecture/bundle.md`, «Значения»: правило 6 дополнить: «Если тип величины — объект со свойством-ссылкой на `ColorRole`, режимы — свойства варианта `custom` у `ColorRole` (`light`, `dark`): пара цветов `custom` даёт цвет своего режима. Роли в величине закрытой шкалы нет — её запрещает валидатор ([Перечисления](../contracts/format.md#перечисления)).»
- [x] 6. Запустить `ruff format`, `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 7. Коммит — тест и код вместе: «Набор раскладывает цвет-пару шкалы по режимам»

### Задача 14: величины `Elevation` в контракте
- Изменить: `contracts/foundation/elevation/definitions/ElevationStyle.json`, `ElevationScale.json`, `Elevation.json`, `README.md`
- Удалить: `themes/default/Elevation.values.json`
- Изменить: `docs/project/contracts/values.md` — дерево темы

Тест: не применим — данные; проверка формата `validate.py`, сверка набора — шаг 7.

- [x] 1. `ElevationStyle.json`: свойство `color` заменить на
  ```json
      {
        "name": "color",
        "$ref": "foundation/colorRole/ColorRole",
        "required": true,
        "description": "Цвет тени: роль или пара цветов для светлого и тёмного режима"
      }
  ```
- [x] 2. `ElevationScale.json` целиком:
  ```json
  {
    "name": "ElevationScale",
    "type": "enum",
    "description": "Именованные уровни приподнятости",
    "valueType": {
      "$ref": "ElevationStyle"
    },
    "values": [
      {
        "name": "zero",
        "description": "Без тени",
        "value": {
          "offsetX": 0,
          "offsetY": 0,
          "blur": 0,
          "color": {
            "custom": {
              "light": "#00000000",
              "dark": "#00000000"
            }
          }
        }
      },
      {
        "name": "s",
        "description": "Слабая тень: карточки",
        "value": {
          "offsetX": 0,
          "offsetY": 1,
          "blur": 3,
          "color": {
            "custom": {
              "light": "#0000001F",
              "dark": "#00000052"
            }
          }
        }
      },
      {
        "name": "m",
        "description": "Средняя тень: плавающие кнопки, приподнятые элементы",
        "value": {
          "offsetX": 0,
          "offsetY": 2,
          "blur": 8,
          "color": {
            "custom": {
              "light": "#00000024",
              "dark": "#0000005C"
            }
          }
        }
      },
      {
        "name": "l",
        "description": "Заметная тень: меню, выпадающие списки",
        "value": {
          "offsetX": 0,
          "offsetY": 4,
          "blur": 16,
          "color": {
            "custom": {
              "light": "#00000029",
              "dark": "#00000066"
            }
          }
        }
      },
      {
        "name": "xl",
        "description": "Сильная тень: диалоги, нижние листы",
        "value": {
          "offsetX": 0,
          "offsetY": 8,
          "blur": 24,
          "color": {
            "custom": {
              "light": "#0000002E",
              "dark": "#00000070"
            }
          }
        }
      }
    ]
  }
  ```
- [x] 3. `Elevation.json`: `description` → «Уровень приподнятости элемента над поверхностью, передаваемый тенью. Параметры тени уровней записаны в контракте»
- [x] 4. Удалить `themes/default/Elevation.values.json`; в дереве «Тем» `values.md` убрать строку `Elevation.values.json`.
- [x] 5. README `elevation`:
  - «Компоненты используют только уровни; параметры тени задаются темой.» → «Компоненты используют только уровни; параметры тени уровней записаны в контракте.»
  - «Параметры уровней задаются в темах: по умолчанию — `themes/default/Elevation.values.json`.» → «Параметры уровней записаны в контракте: поле `value` значений `definitions/ElevationScale.json`. Тема их не меняет. Геометрия одна на оба режима, цвет — пара `light` и `dark` (`ColorRole.custom`).»
  - «Параметры справочные: источником истины является `themes/default/Elevation.values.json`.» → «Параметры справочные: источником истины является `definitions/ElevationScale.json`.»
  - «`custom` — произвольная тень с собственными параметрами `ElevationStyle`; в файл значений не входит.» → «`custom` — произвольная тень с собственными параметрами `ElevationStyle`; цвет — роль `ColorRole` или пара `custom { light, dark }`.»
  - в модели Kotlin `val color: Color,` → `val color: ColorRole,`
  - «Параметры тени не входят в тип: они генерируются из темы и берутся из неё, например `LocalElevationValues.current.of(Elevation.M)`. `Custom` несёт собственные параметры.» → «Параметры уровней записаны в контракте и генерируются в код; цвет пары выбирается по режиму темы. `Custom` несёт собственные параметры.»
  - «Не превышайте размытие 24 в собственных темах и в `custom`» → «Не превышайте размытие 24 в `custom`»
- [x] 6. Запустить `python3 tools/sync.py` — код выхода 0, образцы не меняются (`"sample": "s"` у `Elevation`); `python3 tools/validate.py` — код выхода 0
- [x] 7. Запустить `python3 tools/bundle.py`, затем `python3 -c "import json; v = json.load(open('build/bundle.json'))['values']['foundation/elevation/Elevation']; print([m['name'] for m in v['modes']], v['modes'][1]['values']['s'])"` — `['light', 'dark'] {'offsetX': 0, 'offsetY': 1, 'blur': 3, 'color': '#00000052'}`
- [x] 8. Коммит: «Величины Elevation в контракте, цвет — пара light и dark»

### Задача 15: плагин рисует цвет `custom` и тень с ролью
- Изменить: `figma-plugin/src/render.ts:16`, `:577`, `:688-693` — тип `Color`, `paint`, тень `custom`, новый `shadowColor`
- Изменить: `docs/project/figma/render.md` — правило 3 «Общих правил»

Тест: у плагина нет тестов — проверка `typecheck` и Figma (`check.md`).

- [x] 1. В `render.ts`:
  - перед `type Fill` добавить
    ```ts
    /** Цвет: роль или пара цветов режимов `custom` (contracts/foundation/colorRole/README.md, «Варианты»). */
    type Color = string | { custom: { light: string; dark: string } };
    ```
  - `type ElevationStyle = { …; color: string };` → `type ElevationStyle = { offsetX: number; offsetY: number; blur: number; spread?: number; color: Color };`
  - `paint` заменить на
    ```ts
      private paint(color: Color, at: string): SolidPaint {
        if (typeof color !== "string") {
          const { r, g, b, a } = rgba(color.custom.light);
          return { type: "SOLID", color: { r, g, b }, opacity: a };
        }
        const paint: SolidPaint = { type: "SOLID", color: { r: 0.5, g: 0.5, b: 0.5 } };
        const variable = this.tokens.variable(COLOR, color);
        if (variable) return figma.variables.setBoundVariableForPaint(paint, "color", variable);
        this.warn(at, `нет переменной color/${color}`);
        return paint;
      }
    ```
  - в `appearance` ветку `if (kind === "custom") { … }` заменить на
    ```ts
          if (kind === "custom") {
            const shadow: DropShadowEffect = {
              type: "DROP_SHADOW", visible: true, blendMode: "NORMAL", showShadowBehindNode: false,
              color: typeof value.color === "string" ? { r: 0, g: 0, b: 0, a: 1 } : rgba(value.color.custom.light),
              offset: { x: value.offsetX, y: value.offsetY }, radius: value.blur, spread: value.spread ?? 0,
            };
            frame.effects = [typeof value.color === "string" ? this.shadowColor(shadow, value.color, at) : shadow];
          }
    ```
  - после `paint` добавить
    ```ts
      /** Цвет тени `custom` с ролью — переменная роли (docs/project/figma/render.md, «Общие правила»). */
      private shadowColor(shadow: DropShadowEffect, role: string, at: string): Effect {
        const variable = this.tokens.variable(COLOR, role);
        if (variable) return figma.variables.setBoundVariableForEffect(shadow, "color", variable);
        this.warn(at, `нет переменной color/${role}`);
        return shadow;
      }
    ```
- [x] 2. `render.md`, «Общие правила», правило 3: после «Варианты со свойствами (например, `custom`) задаются числом без привязки.» вставить «Цвет `custom` — пара `light` и `dark` — задаётся цветом режима `light` без привязки: тёмный режим его не переключает. Тень `custom` с ролью цвета привязывает цвет эффекта к переменной роли.»
- [x] 3. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0
- [x] 4. Коммит: «Плагин рисует цвет custom и тень с ролью цвета»

### Приёмка
- [x] Запустить `ruff format --check` — `N files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден; `TOTAL` с округлением вниз выше `fail_under` — поднять `fail_under` в `.coveragerc` до него (PY-TEST-2) и закоммитить «Поднять порог покрытия»
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `Elevation` в наборе с режимами `light` и `dark` и прежними параметрами (задача 14, шаг 7)
- [x] Крайние случаи обработаны: роль цвета в величине шкалы — ошибка валидатора (тест задачи 3); тень `custom` в модели с ролью и с парой в плагине
- [x] Последний блок: критерии цели из «Обзора» — по пунктам: величины пяти шкал полем `value` (задачи 8, 14); пяти файлов темы нет; `validate.py` и `bundle.py` проходят; величины в наборе прежние (задача 8 шаг 9, задача 14 шаг 7)
- [x] В «Вручную» PR — сценарий проверки в Figma (`check.md`): «Построить foundation» — коллекция `Elevation` с режимами `light`/`dark`, стили `elevation/*` прежние; переключение режима у страницы `Samples` меняет цвет тени — ✋ вручную: не автоматизируется, проверяет человек

## Открыто
- нет

## После завершения
- Ручная проверка: в Figma «Построить foundation» и «Отрисовать образцы» из `build/bundle.json` последнего блока — коллекции `Spacing`, `Size`, `BorderWidth`, `CornerRadius` с прежними величинами в режиме `default`; `Elevation` — режимы `light` и `dark`, у `elevation/s` в тёмном режиме цвет `#00000052`; образцы с тенью выглядят как до задачи.
