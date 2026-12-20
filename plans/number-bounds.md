# Контракт задаёт границы чисел

**Цель:** границы чисел записаны в контрактах полями, и валидатор проверяет их у значений, `default` и `sample`.
**Архитектура:** формат получает поля `min`, `exclusiveMin`, `max` и `notLessThan`. Структуру полей проверяет мета-схема, значения — `Registry`, согласованность самих границ — `check_contracts`. Затем границы записываются у 14 полей, а фразы о них уходят из описаний и README.
**Стек:** JSON Schema 2020-12, Python 3.11, pytest, ruff.

---

## Ограничения
- Не трогать: `figma-plugin/` — плагину границы не нужны (груминг)
- Не трогать: `tools/generation/` — генератор образцов границ не читает (груминг)
- Не трогать: `spec-versions.json` — контракты попадают в набор как есть (`tools/bundling/collect.py:29`), а тип `Contract` в плагине принимает любые поля (`figma-plugin/src/bundle.ts:18`)
- `contracts/**/samples/min.json` и `max.json` после `sync.py` не меняются
- `fail_under` в `.coveragerc` не снижается
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: четыре поля формата, их проверка и границы у 14 полей.
- Какую проблему решает, что даёт: граница во фразе не проверяется и не видна генератору кода. Граница в поле проверяется сейчас, а позже станет `require` в Kotlin (#364).
- Как встраивается: значения проверяет тот же `value_errors`, через который идут образцы, темы, экраны и пресеты.
- Критерии цели:
  - К1: формат описывает `min`, `exclusiveMin`, `max` и `notLessThan`; схема отклоняет границу у нечислового типа и `min` вместе с `exclusiveMin`
  - К2: число вне границ — ошибка с путём к полю: у свойства, у варианта `oneOf`, в `default` и в `sample`
  - К3: число меньше соседнего свойства из `notLessThan` — ошибка; значения по умолчанию учитываются
  - К4: ошибка в самих границах контракта — ошибка валидатора
  - К5: границы стоят у 14 полей, у `TextFieldMultiLines.max` — `notLessThan`
  - К6: из описаний и README ушли фразы об этих границах, из `text_field_errors` — три проверки строк

## Контекст
- Задействованные файлы:
  - `tools/registry/contracts.py:299` — `value_errors`: получает только тип, границ не видит
  - `tools/registry/contracts.py:360` — `property_value_errors`: знает свойство целиком
  - `tools/registry/contracts.py:453-458` — три проверки `TextFieldMultiLines`
  - `tools/validation/check_contracts.py:192` — `sample` элемента `oneOf` проверяется только по типу
  - `schemas/contract.schema.json:287`, `:453` — `property` и `oneOfItem`
- Паттерны: проверка — генератор строк-ошибок с путём `at`; сообщение о контракте заканчивается ссылкой на раздел `format.md`; тесты строят выдуманные контракты через `Registry([Contract(...)])`.
- Зависимости: `tools/validation/` импортирует `tools/registry/`, обратно нельзя (`docs/project/architecture/README.md`).
- Расхождение с банком: функции `contracts.py` без аннотаций, с `noqa` из бейзлайна. Новые функции — с аннотациями и докстрингами Google (PY-FMT-3).

## Структура файлов
Формат и проверка границ (PR 1):
- Изменить: `schemas/contract.schema.json:287`, `:453` — поля границ у свойства и элемента `oneOf`
- Изменить: `docs/project/contracts/format.md:167`, `:383` — правила границ
- Изменить: `tools/registry/contracts.py:299-378` — сверка значений с границами; вход: `bound_errors(value, bounds, at)`, `Registry.checked_errors(value, kind, bounds, at)`, `Registry.order_errors(properties, value, at)`, `Registry.number(owner, prop, value)`
- Изменить: `tools/validation/check_contracts.py:123-192` — проверка самих границ контракта
- Создать: `tests/test_contracts.py` — тесты значений на выдуманных контрактах
- Изменить: `tests/test_check_contracts.py` — сообщения о границах контракта
- Изменить: `tests/test_load.py` — границы в мета-схеме

Границы у компонентов (PR 2):
- Изменить: `contracts/components/scrollList/definitions/ScrollListItem.json` — `viewportFraction`
- Изменить: `contracts/components/scrollList/definitions/ScrollListPager.json` — `initialPage`
- Изменить: `contracts/components/scrollList/definitions/ScrollListGridTracks.json` — `fixed`
- Изменить: `contracts/components/scrollList/definitions/ScrollListGridSpan.json` — `count`
- Изменить: `contracts/components/textField/definitions/TextFieldMultiLines.json` — `min` и `max`
- Изменить: `contracts/components/text/definitions/MaxLines.json` — `count`
- Изменить: `contracts/components/text/Text.json:56` — фраза о границе в описании `maxLines`
- Изменить: `contracts/components/scrollList/README.md:5691`, `contracts/components/textField/README.md:1544`, `contracts/components/text/README.md:283` — фразы о границах
- Изменить: `tools/registry/contracts.py` — три проверки строк уходят из `text_field_errors`
- Изменить: `tests/test_contracts.py` — тест на настоящем `TextField`
- Изменить: `.coveragerc` — порог покрытия

Границы у foundation и шрифтов темы (PR 3):
- Изменить: `contracts/foundation/size/definitions/SizeCustom.json`, `contracts/foundation/spacing/definitions/SpacingCustom.json`, `contracts/foundation/borderWidth/definitions/BorderWidthCustom.json` — `value`
- Изменить: `contracts/foundation/elevation/definitions/ElevationStyle.json` — `blur`
- Изменить: `contracts/foundation/typographyRole/definitions/TypographyStyle.json` — `fontWeight`, `fontSize`, `lineHeight`
- Изменить: `themes/default/FontFaceValue.json` — `weight`
- Изменить: `contracts/foundation/size/README.md:73`, `contracts/foundation/spacing/README.md:77`, `contracts/foundation/borderWidth/README.md:62` — фразы о границах
- Изменить: `docs/project/contracts/format.md:236` — пример `SpacingCustom`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — отдельные поля формата.
- Решения:
  - `exclusiveMin` — отдельное поле: признак рядом с `min` легко не заметить, и ноль прошёл бы
  - `notLessThan` — поле формата, а не проверка в коде: правило увидит и генератор Kotlin
  - три PR вместо одного (изменено при плане): все файлы вместе превышают лимит 20. Старые проверки `TextField` уходят в том же PR, где появляются границы, поэтому двойной записи нет
  - строка «Ограничение размытия…» в README `Elevation` остаётся: она о верхнем пределе 24 (`contracts/foundation/elevation/README.md:73`), а не о нуле
  - `notLessThan` у нечислового свойства или у `oneOf` без единственного числового варианта — своё сообщение (добавлено при плане): правило груминга есть, текста ошибки не было
- Как вписывается в систему: новых проверок в `CHECKS` нет, расширяются `check_contracts` и `Registry`.
- Обратная совместимость: нужна — контракты без границ проходят как раньше; значения репозитория границ не нарушают (проверено `validate.py` на копии).
- Запасной: нет.
- Отклонено:
  - `max ≥ min` проверкой в `text_field_errors` — генератор правила не увидит
  - `min: 0.01` вместо строгой границы — число выдумано
  - признак `minExclusive: true` — без `min` не имеет смысла, легко не заметить
  - перенести шесть полей в задачи сущностей — правка небольшая

## Технические детали
- Поля стоят сразу после `type` или `$ref`: `min`, `exclusiveMin`, `max`, `notLessThan` — порядок `properties` схемы (JSON-FMT-4).
- Сообщения о значениях: `<путь>: 0 — меньше 1`, `<путь>: 0 — должно быть больше 0`, `<путь>: 1.5 — больше 1`, `<путь>: 3 — меньше «min» (5)`.
- Поток: `value_errors` → `property_value_errors` или вариант `oneOf` → `checked_errors`. Сначала тип; он верный — границы. Затем `order_errors` сравнивает свойства объекта.
- Неверный тип — одна ошибка: границы и `notLessThan` для такого значения не проверяются.
- Не переданное свойство в `notLessThan` берёт `default` или значение `defaultsTo`; нет числа — сравнения нет.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: валидатор проверяет границы, записанные в контракте
  - [ ] Задача 1: Формат описывает границы
  - [ ] Задача 2: Значение сверяется с границами
  - [ ] Задача 3: Значение сверяется с соседним свойством
  - [ ] Задача 4: Границы контракта согласованы
  - [ ] Приёмка
- PR 2: границы у полей компонентов
  - [ ] Задача 5: Границы `ScrollList`
  - [ ] Задача 6: Границы числа строк `Text` и `TextField`
  - [ ] Приёмка
- PR 3: границы у величин foundation
  - [ ] Задача 7: Произвольные величины не меньше нуля
  - [ ] Задача 8: Границы стилей текста, тени и начертаний
  - [ ] Приёмка

## PR 1: валидатор проверяет границы, записанные в контракте
**Объём:** `schemas/contract.schema.json`, `docs/project/contracts/format.md` — формат; `tools/registry/contracts.py`, `tools/validation/check_contracts.py` — проверки; три файла тестов; ≈ 7 файлов

### Задача 1: Формат описывает границы
- Изменить: `tests/test_load.py` — границы в мета-схеме
- Изменить: `schemas/contract.schema.json:287`, `:453` — поля границ
- Изменить: `docs/project/contracts/format.md:167`, `:383` — правила границ

- [ ] 1. Падающий тест в `tests/test_load.py`. Импорт `dumps` и константа `SIZE` в файле уже есть, добавляются две строки.
  Отдельным блоком между `from pathlib import Path` и `from generation.samples import dumps`, с пустой строкой до и после:
  ```python
  import pytest
  ```
  Сразу после константы `SIZE`:
  ```python
  SPACING = Path("contracts/foundation/spacing/Spacing.json")
  ```
  В конец файла:
  ```python
  @pytest.mark.parametrize(
      ("bounds", "message"),
      [
          ({"type": "string", "min": 1}, "/type: 'string' is not one of ['integer', 'float']"),
          ({"type": "integer", "min": 1, "exclusiveMin": 0}, ": поле «min» здесь не допускается"),
          ({"type": "integer", "min": 1, "max": 2}, None),
      ],
  )
  def test_number_bounds_checked_by_schema(root: Path, bounds: dict, message: str | None) -> None:
      prop = {"name": "value", "required": True, "description": "Число", **bounds}
      data = {"type": "object", "description": "Размер"}
      write(root, SIZE, dumps({"name": "Size", **data, "properties": [prop]}))
      element = {"name": "value", **bounds}
      write(root, SPACING, dumps({"name": "Spacing", **data, "type": "oneOf", "oneOf": [element]}))

      expected = [f"{SIZE}: properties/0{message}", f"{SPACING}: oneOf/0{message}"] if message else []

      assert report(root) == expected
  ```
- [ ] 2. Запустить `pytest tests/test_load.py --no-cov` — падают 3 случая `test_number_bounds_checked_by_schema`: `properties/0: Additional properties are not allowed ('min' was unexpected)`
- [ ] 3. Минимальный код: `schemas/contract.schema.json`
  В `$defs/property/properties` после `"$ref"`, до `"description"`:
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
        "notLessThan": {
          "description": "Соседнее числовое свойство, меньше которого значение быть не может (docs/project/contracts/format.md, «Границы чисел»); цель проверяет tools/validate.py.",
          "$ref": "#/$defs/lowerCamelCaseName"
        },
  ```
  В `$defs/property` перед ключом `"if"`:
  ```json
      "allOf": [
        {
          "$ref": "#/$defs/numberBounds"
        }
      ],
  ```
  В `$defs/oneOfItem/properties` после `"type"`, до `"inline"`:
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
  Первым элементом существующего `$defs/oneOfItem/allOf`:
  ```json
        {
          "$ref": "#/$defs/numberBounds"
        },
  ```
  В `$defs` после `oneOfItem`, до `status`:
  ```json
    "min": {
      "description": "Наименьшее допустимое число, само число допустимо (docs/project/contracts/format.md, «Границы чисел»).",
      "type": "number"
    },
    "exclusiveMin": {
      "description": "Строгая нижняя граница: значение больше этого числа (docs/project/contracts/format.md, «Границы чисел»).",
      "type": "number"
    },
    "max": {
      "description": "Наибольшее допустимое число, само число допустимо (docs/project/contracts/format.md, «Границы чисел»).",
      "type": "number"
    },
    "numberBounds": {
      "description": "Границы — только у типов integer и float; min и exclusiveMin вместе не указываются (docs/project/contracts/format.md, «Границы чисел»).",
      "if": {
        "anyOf": [
          {
            "required": [
              "min"
            ]
          },
          {
            "required": [
              "exclusiveMin"
            ]
          },
          {
            "required": [
              "max"
            ]
          }
        ]
      },
      "then": {
        "required": [
          "type"
        ],
        "properties": {
          "type": {
            "enum": [
              "integer",
              "float"
            ]
          }
        },
        "dependentSchemas": {
          "exclusiveMin": {
            "not": {
              "required": [
                "min"
              ]
            }
          }
        }
      }
    },
  ```
- [ ] 4. Правила в `docs/project/contracts/format.md`.
  В таблицу полей свойства после строки `$ref`:
  ```md
  | `min`, `exclusiveMin`, `max` | Границы числа ([Границы чисел](#границы-чисел)).                                          |
  | `notLessThan`     | Соседнее свойство, меньше которого число быть не может ([Границы чисел](#границы-чисел)).            |
  ```
  В таблицу полей элемента `oneOf` после строки `type`:
  ```md
  | `min`, `exclusiveMin`, `max` | Границы числа для элемента с `type` ([Границы чисел](#границы-чисел)).                             |
  ```
  Новый раздел перед `### Массивы`:
  ````md
  ### Границы чисел

  Граница числа записывается полем: её проверяет валидатор и читает генератор кода. В описании и README граница не
  повторяется.

  | Поле           | Значение                                                             | Где указывается             |
  |----------------|----------------------------------------------------------------------|-----------------------------|
  | `min`          | Не меньше этого числа.                                               | Свойство и элемент `oneOf`. |
  | `exclusiveMin` | Больше этого числа.                                                  | Свойство и элемент `oneOf`. |
  | `max`          | Не больше этого числа.                                               | Свойство и элемент `oneOf`. |
  | `notLessThan`  | Не меньше числа соседнего свойства; значение поля — имя свойства.    | Только свойство.            |

  ```json
  { "name": "viewportFraction", "type": "float", "exclusiveMin": 0, "max": 1, "required": false, "description": "…" }
  { "name": "max", "$ref": "components/text/MaxLines", "notLessThan": "min", "required": true, "description": "…" }
  ```

  1. `min`, `exclusiveMin` и `max` указываются только вместе с `"type": "integer"` или `"type": "float"`. `min` и
     `exclusiveMin` вместе не указываются.
  2. `min` не больше `max`, `exclusiveMin` меньше `max`. У типа `integer` границы целые.
  3. `notLessThan` называет другое свойство того же объекта с типом `integer` или `float`. Само свойство — число или
     `oneOf`, в котором ровно один вариант несёт число: сравнивается оно, а вариант без числа подходит всегда.
  4. Если свойство не передано, `notLessThan` сравнивает его значение по умолчанию (`default` или `defaultsTo`). Нет и
     его — сравнения нет.
  5. Границы действуют на любое значение, в том числе на `default` и `sample`. Число вне границ — ошибка: к границе оно
     не подтягивается. Если заглушка генератора образцов `1` вне границ, у поля нужна подсказка `sample`
     ([Образцы](files.md#образцы)).
  6. В Kotlin границы становятся `require` в конструкторе модели.
  ````
- [ ] 5. Запустить `pytest tests/test_load.py --no-cov` — `passed`, упавших нет
- [ ] 6. Запустить `ruff format`, затем `ruff check` — `All checks passed!`, `pytest` — `passed`, порог пройден, и `python3 tools/validate.py` — `Ошибок нет`
- [ ] 7. Коммит — тест, схема и правила вместе

### Задача 2: Значение сверяется с границами
- Создать: `tests/test_contracts.py` — тесты значений
- Изменить: `tests/test_check_contracts.py` — `default` и `sample` вне границ
- Изменить: `tools/registry/contracts.py:356`, `:360-365` — сверка с границами
- Изменить: `tools/validation/check_contracts.py:192` — `sample` элемента `oneOf`

- [ ] 1. Падающие тесты. Файл `tests/test_contracts.py`:
  ```python
  import pytest

  from registry.contracts import ROOT, Contract, Registry

  SIZE = "foundation/size/Size"
  AUTO = {"$ref": "Mode", "inline": True}


  def errors(value: object, *properties: dict) -> list[str]:
      rows = {"name": "Rows", "type": "oneOf", "oneOf": [{"name": "count", "type": "integer", "min": 1}, AUTO]}
      size = {"name": "Size", "type": "object", "properties": list(properties)}
      mode = {"name": "Mode", "type": "enum", "values": [{"name": "unlimited"}]}
      contracts = [
          Contract(ROOT / "contracts/foundation/size" / path, data)
          for path, data in (("Size.json", size), ("definitions/Rows.json", rows), ("definitions/Mode.json", mode))
      ]
      registry = Registry(contracts)
      return list(registry.value_errors(value, registry.by_id[SIZE], "size"))


  def prop(name: str, *, required: bool = False, **kind: object) -> dict:
      return {"name": name, "required": required, **kind}


  @pytest.mark.parametrize(
      ("bounds", "value", "messages"),
      [
          ({"min": 1}, 0.5, ["size.a: 0.5 — меньше 1"]),
          ({"min": 1}, 1, []),
          ({"min": 1}, 1.5, []),
          ({"exclusiveMin": 0}, -1, ["size.a: -1 — должно быть больше 0"]),
          ({"exclusiveMin": 0}, 0, ["size.a: 0 — должно быть больше 0"]),
          ({"exclusiveMin": 0}, 0.1, []),
          ({"max": 1}, 1.5, ["size.a: 1.5 — больше 1"]),
          ({"max": 1}, 1, []),
          ({"max": 1}, 0.5, []),
      ],
  )
  def test_bound_of_property(bounds: dict, value: float, messages: list[str]) -> None:
      assert errors({"a": value}, prop("a", type="float", **bounds)) == messages


  @pytest.mark.parametrize(("value", "messages"), [(0, ["size.a.count: 0 — меньше 1"]), (1, []), (2, [])])
  def test_bound_of_variant(value: int, messages: list[str]) -> None:
      assert errors({"a": {"count": value}}, prop("a", **{"$ref": "Rows"})) == messages
  ```
  В конец `tests/test_check_contracts.py`:
  ```python
  def test_default_and_sample_out_of_bounds() -> None:
      one_of = (SIZE, {"type": "oneOf", "oneOf": [{"name": "fixed", "type": "integer", "min": 1, "sample": 0}]})

      assert report(size(prop("a", type="integer", min=1, default=0, sample=-1))) == [
          "«a».default: 0 — меньше 1",
          "«a».sample: -1 — меньше 1",
      ]
      assert report(one_of) == ["«fixed».sample: 0 — меньше 1"]
  ```
- [ ] 2. Запустить `pytest tests/test_contracts.py tests/test_check_contracts.py --no-cov` — падают 6 случаев: `assert [] == ['size.a: 0.5 — меньше 1']`
- [ ] 3. Минимальный код. `tools/registry/contracts.py`, импорты:
  ```python
  from collections.abc import Collection, Iterator
  from dataclasses import dataclass
  from pathlib import Path
  from typing import Any
  ```
  Перед `@dataclass(eq=False)` класса `Contract`:
  ```python
  def bound_errors(value: object, bounds: dict[str, Any], at: str) -> Iterator[str]:
      """Сверяет число с границами (docs/project/contracts/format.md, «Границы чисел»).

      Args:
          value: Число; у описания без границ — любое значение.
          bounds: Описание свойства или элемента `oneOf`, где записаны границы.
          at: Путь к значению.

      Yields:
          По ошибке на нарушенную границу.
      """
      if "min" in bounds and value < bounds["min"]:
          yield f"{at}: {value} — меньше {bounds['min']}"
      if "exclusiveMin" in bounds and value <= bounds["exclusiveMin"]:
          yield f"{at}: {value} — должно быть больше {bounds['exclusiveMin']}"
      if "max" in bounds and value > bounds["max"]:
          yield f"{at}: {value} — больше {bounds['max']}"
  ```
  В `value_errors` вместо строки `yield from self.value_errors(data, variants[name].target, f"{at}.{name}")`:
  ```python
                      variant = variants[name]
                      yield from self.checked_errors(data, variant.target, variant.element, f"{at}.{name}")
  ```
  Перед `property_value_errors`:
  ```python
      def checked_errors(self, value: object, kind: str | Contract, bounds: dict[str, Any], at: str) -> Iterator[str]:
          """Проверяет запись значения, а у верно записанного — и границы.

          Args:
              value: Значение.
              kind: Примитивный тип или контракт.
              bounds: Описание свойства или элемента `oneOf`, где записаны границы.
              at: Путь к значению.

          Yields:
              Ошибки записи; их нет — нарушенные границы.
          """
          errors = list(self.value_errors(value, kind, at))
          yield from errors or bound_errors(value, bounds, at)
  ```
  В `property_value_errors`, ветка не-массива:
  ```python
              if kind is not None:
                  yield from self.checked_errors(value, kind, prop, at)
              return
  ```
  `tools/validation/check_contracts.py`, конец `_hint_messages`:
  ```python
          if "sample" in element:
              at = f"«{element['name']}».sample"
              yield from registry.checked_errors(element["sample"], element["type"], element, at)
  ```
- [ ] 4. Запустить `pytest tests/test_contracts.py tests/test_check_contracts.py --no-cov` — `passed`, упавших нет
- [ ] 5. Запустить `ruff format`, затем `ruff check` — `All checks passed!`, `pytest` — `passed`, порог пройден, и `python3 tools/validate.py` — `Ошибок нет`
- [ ] 6. Коммит — тест и код вместе

### Задача 3: Значение сверяется с соседним свойством
- Изменить: `tests/test_contracts.py` — случаи `notLessThan`
- Изменить: `tools/registry/contracts.py` — `NUMBERS`, `order_errors`, `number`

- [ ] 1. Падающие тесты в конец `tests/test_contracts.py`:
  ```python
  def test_wrong_type_reported_once() -> None:
      low, high = prop("low", type="integer", min=1), prop("high", type="integer", min=1, notLessThan="low")

      assert errors({"low": "s", "high": True}, low, high) == [
          "size.low: 's' — не integer",
          "size.high: True — не integer",
      ]


  @pytest.mark.parametrize(
      ("value", "messages"),
      [
          ({"low": 5, "high": {"count": 3}}, ["size.high: 3 — меньше «low» (5)"]),
          ({"low": 3, "high": {"count": 3}}, []),
          ({"low": 3, "high": {"count": 5}}, []),
          ({"low": 5, "high": "unlimited"}, []),
          ({"low": 5}, []),
          ({"high": {"count": 1}}, []),
      ],
  )
  def test_not_less_than(value: dict, messages: list[str]) -> None:
      high = prop("high", notLessThan="low", **{"$ref": "Rows"})

      assert errors(value, prop("low", type="integer"), high) == messages


  def test_not_less_than_compares_defaults() -> None:
      low, base = prop("low", type="integer", default=4), prop("base", type="integer", default=2)
      high = prop("high", type="integer", notLessThan="low", defaultsTo="base")

      assert errors({}, low, base, high) == ["size.high: 2 — меньше «low» (4)"]
      assert errors({"high": 3}, low, base, high) == ["size.high: 3 — меньше «low» (4)"]
      assert errors({"base": 4}, low, base, high) == []
  ```
- [ ] 2. Запустить `pytest tests/test_contracts.py --no-cov` — падают первый случай `test_not_less_than` и `test_not_less_than_compares_defaults`: `assert [] == ['size.high: 3 — меньше «low» (5)']`
- [ ] 3. Минимальный код в `tools/registry/contracts.py`. После `PRIMITIVES`:
  ```python
  # Типы, у которых бывают границы (docs/project/contracts/format.md, «Границы чисел»).
  NUMBERS = ("integer", "float")
  ```
  В `value_errors`, ветка `object`, перед `appearance = value.get("appearance")`:
  ```python
              yield from self.order_errors(properties, value, at)
  ```
  После `checked_errors`:
  ```python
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
              Само число или число варианта `oneOf`; None — числа нет или тип неверный.
          """
          kind = prop.get("type")
          target = self.resolve(owner, prop.get("$ref"))
          if target is not None and isinstance(value, dict) and len(value) == 1:
              name, value = next(iter(value.items()))
              kind = next((variant.target for variant in self.variants(target) if variant.name == name), None)
          return value if kind in NUMBERS and PRIMITIVES[kind](value) else None
  ```
- [ ] 4. Запустить `pytest tests/test_contracts.py --no-cov` — `passed`, упавших нет
- [ ] 5. Запустить `ruff format`, затем `ruff check` — `All checks passed!`, `pytest` — `passed`, порог пройден, и `python3 tools/validate.py` — `Ошибок нет`
- [ ] 6. Коммит — тест и код вместе

### Задача 4: Границы контракта согласованы
- Изменить: `tests/test_check_contracts.py` — тест на каждое сообщение
- Изменить: `tools/validation/check_contracts.py:123`, `:171` — проверка границ контракта

- [ ] 1. Падающие тесты в `tests/test_check_contracts.py`. После константы `COMPONENTS`:
  ```python
  BOUNDS = "(docs/project/contracts/format.md, «Границы чисел»)"
  ```
  В конец файла:
  ```python
  @pytest.mark.parametrize(
      ("kind", "message"),
      [
          ({"type": "integer", "min": 5, "max": 1}, "min 5 больше max 1"),
          ({"type": "float", "exclusiveMin": 1, "max": 1}, "exclusiveMin 1 не меньше max 1"),
          ({"type": "integer", "min": 0.5}, "граница 0.5 — не integer"),
      ],
  )
  def test_bounds(kind: dict, message: str) -> None:
      one_of = (SIZE, {"type": "oneOf", "oneOf": [{"name": "a", **kind}]})

      assert report(size(prop("a", **kind))) == [f"«a»: {message} {BOUNDS}"]
      assert report(one_of) == [f"«a»: {message} {BOUNDS}"]


  @pytest.mark.parametrize("low", [prop("b", type="integer"), prop("low", type="string")])
  def test_not_less_than_target(low: dict) -> None:
      assert report(size(low, prop("a", type="integer", notLessThan="low"))) == [
          f"«a»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}"
      ]


  def test_not_less_than_itself() -> None:
      assert report(size(prop("a", type="integer", notLessThan="a"))) == [
          f"«a»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}"
      ]


  def test_not_less_than_without_single_number() -> None:
      numbers = [{"name": name, "type": "integer"} for name in ("count", "share")]
      source = (SOURCE, {"type": "oneOf", "oneOf": numbers})
      message = f"notLessThan только у числа или oneOf с одним числовым вариантом {BOUNDS}"
      contract = image(
          prop("low", type="integer"),
          prop("a", type="string", notLessThan="low"),
          prop("b", notLessThan="low", **{"$ref": "ImageSource"}),
      )

      assert report(COMPONENT, APPEARANCE, source, contract) == [f"«a»: {message}", f"«b»: {message}"]
  ```
- [ ] 2. Запустить `pytest tests/test_check_contracts.py --no-cov` — падают 7 случаев: `assert [] == ['«a»: min 5 больше max 1 (docs/project/contracts/format.md, «Границы чисел»)']`
- [ ] 3. Минимальный код в `tools/validation/check_contracts.py`. В импорт из `registry.contracts` после `APPEARANCE` — `NUMBERS` и `PRIMITIVES`. После импортов:
  ```python
  BOUNDS = "(docs/project/contracts/format.md, «Границы чисел»)"
  ```
  В `_property_messages`, внутри цикла по свойствам, после обработки `default`:
  ```python
          yield from _bound_messages(prop)
          if "notLessThan" in prop:
              yield from _not_less_than_messages(registry, contract, prop)
  ```
  В `_variant_messages`, последней строкой цикла по элементам:
  ```python
          yield from _bound_messages(element)
  ```
  Перед `_variant_messages`:
  ```python
  def _bound_messages(item: dict[str, Json]) -> Iterator[str]:
      """Границы свойства или элемента `oneOf` записаны по его типу, нижняя — не больше верхней."""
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


  def _not_less_than_messages(registry: Registry, contract: Contract, prop: dict[str, Json]) -> Iterator[str]:
      other = next((item for item in _properties(contract) if item["name"] == prop["notLessThan"]), None)
      if other is None or other is prop or other.get("type") not in NUMBERS:
          yield f"«{prop['name']}»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}"
      target = registry.resolve(contract, prop.get("$ref"))
      numbers = [variant for variant in registry.variants(target) if variant.target in NUMBERS] if target else []
      if prop.get("type") not in NUMBERS and len(numbers) != 1:
          yield f"«{prop['name']}»: notLessThan только у числа или oneOf с одним числовым вариантом {BOUNDS}"
  ```
- [ ] 4. Запустить `pytest tests/test_check_contracts.py --no-cov` — `passed`, упавших нет
- [ ] 5. Запустить `ruff format`, затем `ruff check` — `All checks passed!`, `pytest` — `passed`, порог пройден, и `python3 tools/validate.py` — `Ошибок нет`
- [ ] 6. Коммит — тест и код вместе

### Приёмка
- [ ] Запустить `pytest` — `passed`, порог покрытия пройден
- [ ] Запустить `ruff format --check` — `files already formatted`
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Что даёт этот PR — проверено: валидатор проверяет границы, записанные в контракте (К1–К4)
- [ ] Крайние случаи обработаны: число на границе, неверный тип, вариант без числа, значение по умолчанию
- [ ] Порог `fail_under` не меняется: замер ≈ 91,60 %, округление вниз — 91

## PR 2: границы у полей компонентов
**Объём:** семь контрактов, три README, `tools/registry/contracts.py`, `tests/test_contracts.py`, `.coveragerc`; ≈ 13 файлов

### Задача 5: Границы `ScrollList`
- Изменить: `ScrollListItem.json`, `ScrollListPager.json`, `ScrollListGridTracks.json`, `ScrollListGridSpan.json` в `contracts/components/scrollList/definitions/` — границы
- Изменить: `contracts/components/scrollList/README.md:5691`, `:5699`, `:5708` — фразы о границах

Тест: не применим — граница здесь данные, логика проверена в PR 1; формат и образцы проверяет `validate.py`.

- [ ] 1. Границы сразу после `"type"`:
  - `ScrollListItem.json`, свойство `viewportFraction`:
    ```json
      "name": "viewportFraction",
      "type": "float",
      "exclusiveMin": 0,
      "max": 1,
      "required": false,
      "sample": 0.4,
      "description": "Размер ячейки вдоль оси — доля окна за вычетом contentPadding. Если не задан, элемент меряется своим layout"
    ```
  - `ScrollListPager.json`, свойство `initialPage`:
    ```json
      "name": "initialPage",
      "type": "integer",
      "min": 0,
      "required": true,
    ```
  - `ScrollListGridTracks.json`, вариант `fixed`:
    ```json
      "name": "fixed",
      "type": "integer",
      "min": 1,
      "sample": 4
    ```
  - `ScrollListGridSpan.json`, вариант `count`:
    ```json
      "name": "count",
      "type": "integer",
      "min": 1,
      "sample": 2
    ```
- [ ] 2. Удалить из `contracts/components/scrollList/README.md` три пункта целиком:
  ```md
  - `viewportFraction` — в пределах `0 < значение ≤ 1`; формат это ограничение не выражает, валидатор его не
    проверяет.
  - `fixed` у `columns` / `rows` и `count` у `span` — не меньше 1; формат это ограничение не выражает, валидатор его не
    проверяет.
  - `initialPage` — не меньше 0; формат это ограничение не выражает, валидатор его не проверяет.
  ```
- [ ] 3. Запустить `python3 tools/sync.py` — код выхода 0, `min.json` и `max.json` не изменились (`git status --short`)
- [ ] 4. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] 5. Коммит

### Задача 6: Границы числа строк `Text` и `TextField`
- Изменить: `tests/test_contracts.py` — тест на настоящем `TextField`
- Изменить: `contracts/components/textField/definitions/TextFieldMultiLines.json`, `contracts/components/text/definitions/MaxLines.json` — границы
- Изменить: `contracts/components/text/Text.json:56` — описание `maxLines`
- Изменить: `tools/registry/contracts.py`, `text_field_errors` — три проверки уходят
- Изменить: `contracts/components/textField/README.md:1544`, `contracts/components/text/README.md:283` — фразы о границах
- Изменить: `.coveragerc` — `fail_under`

- [ ] 1. Падающий тест в `tests/test_contracts.py`. Импорты:
  ```python
  import json

  import pytest

  from registry.contracts import COMPONENT, CONTRACTS, ROOT, Contract, Registry, load_registry
  ```
  В конец файла:
  ```python
  def test_text_field_lines() -> None:
      registry = load_registry()
      model = json.loads((CONTRACTS / "components/textField/samples/min.json").read_text(encoding="utf-8"))
      model["TextField"]["lines"] = {"multi": {"min": 5, "max": {"count": 3}}}

      assert list(registry.model_errors(model, registry.by_id[COMPONENT], "model")) == [
          "model.TextField.lines.multi.max: 3 — меньше «min» (5)"
      ]
  ```
- [ ] 2. Запустить `pytest tests/test_contracts.py --no-cov` — падает `test_text_field_lines`: `'model.TextField.lines.multi: min 5 больше max 3' != 'model.TextField.lines.multi.max: 3 — меньше «min» (5)'`
- [ ] 3. Минимальный код.
  `TextFieldMultiLines.json`:
  ```json
    {
      "name": "min",
      "type": "integer",
      "min": 1,
      "required": true,
      "sample": 1,
      "description": "Наименьшее число видимых строк"
    },
    {
      "name": "max",
      "$ref": "components/text/MaxLines",
      "notLessThan": "min",
      "required": true,
      "default": "unlimited",
      "sample": {
        "count": 5
      },
      "description": "Наибольшее число видимых строк; дальше — вертикальная прокрутка"
    }
  ```
  `MaxLines.json`, вариант `count`:
  ```json
      "name": "count",
      "type": "integer",
      "min": 1,
      "sample": 2
  ```
  `Text.json:56`:
  ```json
      "description": "Наибольшее число строк. Не поместившийся текст обрезается многоточием"
  ```
  `text_field_errors` после правки начинается так — переменные `low`, `high`, `count`, три проверки и ставший лишним `C901` уходят:
  ```python
      def text_field_errors(self, data, at):  # noqa: ANN001, ANN201
          """Правила TextField, которых нет в контракте (contracts/components/textField/README.md, «Варианты»)."""
          lines = data.get("lines")
          multi = lines.get("multi") if isinstance(lines, dict) else None
          if isinstance(multi, dict):
              if data.get("secure") is True:
                  yield f"{at}.secure: скрытый ввод только в однострочном поле"
  ```
- [ ] 4. README. `contracts/components/textField/README.md:1544` — пункт становится таким:
  ```md
  - В формате пока не выражаются и проверяются валидатором деревьев: одно `autofocus = true` в дереве; при `multi` —
    `secure = false` и `returnKey = default`; нет `click` во фрагментах подсказки поля; у `clearButton.button` нет
    `enabled` и `events`. События `change`, `submit`, `focus`, `unfocus` у других компонентов валидатор не отклоняет.
  ```
  `contracts/components/text/README.md:283`:
  ```md
  - Ограничение «`spans` не пуст» в формате пока не выражается.
  ```
- [ ] 5. Запустить `python3 tools/sync.py` — код выхода 0, `min.json` и `max.json` не изменились (`git status --short`)
- [ ] 6. Запустить `pytest` — `passed`, `Total coverage` ≈ 93,20 %; в `.coveragerc` поставить `fail_under = 93` (замер с округлением вниз)
- [ ] 7. Запустить `ruff format`, затем `ruff check` — `All checks passed!`, `pytest` — `passed`, порог пройден, и `python3 tools/validate.py` — `Ошибок нет`
- [ ] 8. Коммит — тест, код и контракты вместе

### Приёмка
- [ ] Запустить `pytest` — `passed`, порог покрытия пройден
- [ ] Запустить `ruff format --check` — `files already formatted`
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `python3 tools/bundle.py` — `Набор собран: build/bundle.json`
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — `dist/code.js`
- [ ] Что даёт этот PR — проверено: границы стоят у шести полей компонентов, у `TextFieldMultiLines.max` — `notLessThan`
- [ ] Крайние случаи обработаны: у неверных строк `TextField` одна ошибка, а не две

## PR 3: границы у величин foundation
**Объём:** пять контрактов foundation, `themes/default/FontFaceValue.json`, три README, `docs/project/contracts/format.md`; ≈ 10 файлов

### Задача 7: Произвольные величины не меньше нуля
- Изменить: `contracts/foundation/size/definitions/SizeCustom.json`, `contracts/foundation/spacing/definitions/SpacingCustom.json`, `contracts/foundation/borderWidth/definitions/BorderWidthCustom.json` — `value`
- Изменить: `contracts/foundation/size/README.md:73`, `contracts/foundation/spacing/README.md:77`, `contracts/foundation/borderWidth/README.md:62` — фразы о границах
- Изменить: `docs/project/contracts/format.md:236` — пример `SpacingCustom`

Тест: не применим — граница здесь данные; формат и значения тем проверяет `validate.py`.

- [ ] 1. Во всех трёх контрактах у свойства `value`:
  ```json
      "name": "value",
      "type": "integer",
      "min": 0,
      "required": true,
  ```
- [ ] 2. Удалить из трёх README пункт:
  ```md
  - Неотрицательность `custom.value` пока не выражается форматом контракта.
  ```
- [ ] 3. В примере `SpacingCustom` в `docs/project/contracts/format.md` после `"type": "integer",` добавить строку с тем же отступом:
  ```json
           "min": 0,
  ```
- [ ] 4. Запустить `python3 tools/sync.py` — код выхода 0, образцы не изменились (`git status --short`)
- [ ] 5. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] 6. Коммит

### Задача 8: Границы стилей текста, тени и начертаний
- Изменить: `contracts/foundation/typographyRole/definitions/TypographyStyle.json` — `fontWeight`, `fontSize`, `lineHeight`
- Изменить: `contracts/foundation/elevation/definitions/ElevationStyle.json` — `blur`
- Изменить: `themes/default/FontFaceValue.json` — `weight`

Тест: не применим — граница здесь данные; формат и значения тем проверяет `validate.py`.

- [ ] 1. `TypographyStyle.json`:
  ```json
    {
      "name": "fontWeight",
      "type": "integer",
      "min": 100,
      "max": 900,
      "required": true,
      "description": "Вес шрифта: 400 — обычный, 500 — средний, 700 — жирный"
    },
    {
      "name": "fontSize",
      "type": "float",
      "exclusiveMin": 0,
      "required": true,
      "description": "Размер шрифта"
    },
    {
      "name": "lineHeight",
      "type": "float",
      "exclusiveMin": 0,
      "required": true,
      "description": "Межстрочный интервал"
    },
  ```
- [ ] 2. `ElevationStyle.json`, свойство `blur`; `offsetX`, `offsetY` и `spread` без границ — отрицательные значения осмысленны:
  ```json
      "name": "blur",
      "type": "float",
      "min": 0,
      "required": true,
  ```
- [ ] 3. `themes/default/FontFaceValue.json`, свойство `weight`:
  ```json
      "name": "weight",
      "type": "integer",
      "min": 100,
      "max": 900,
      "required": true,
      "description": "Вес начертания"
  ```
- [ ] 4. Запустить `python3 tools/sync.py` — код выхода 0, образцы не изменились (`git status --short`)
- [ ] 5. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] 6. Коммит

### Приёмка
- [ ] Запустить `pytest` — `passed`, порог покрытия пройден
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `python3 tools/bundle.py` — `Набор собран: build/bundle.json`
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — `dist/code.js`
- [ ] Что даёт этот PR — проверено: границы стоят у восьми полей foundation и темы
- [ ] Крайние случаи обработаны: ноль допустим у отступа, размера, обводки и размытия, но не у размера шрифта
- [ ] Критерии цели К1–К6 из «Обзора» — по пунктам

## Открыто
- Нет

## После завершения
- Ручная проверка не нужна: плагин и картинка в Figma не меняются.
