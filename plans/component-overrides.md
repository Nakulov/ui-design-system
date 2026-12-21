# Компонент уточняет поля базовой модели правилом overrides

**Цель:** заменить поле `appearanceContext` контракта компонента общим правилом `overrides`, которое сужает варианты любого поля базовой модели (`variants`) и задаёт его значение по умолчанию (`default`).
**Архитектура:** реестр `tools/registry/contracts.py` отдаёт свойства базовой модели уже с уточнением компонента: `variants` и `default` вливаются в копию свойства. Поэтому проверка деревьев, «обязательное без значения по умолчанию» и генерация образцов работают с уточнением без знания имени `appearance`. Схема и валидатор описывают и проверяют `overrides`; 7 контрактов переходят на него, документация формата и Figma — следом.
**Стек:** Python 3 (`jsonschema`, pytest, ruff), JSON Schema 2020-12, TypeScript (плагин Figma).

---

## Ограничения
- Не трогать: `figma-plugin/src/components.ts`, `figma-plugin/src/render.ts` — вариант `appearance` они берут из образца, отрисовка не меняется (журнал груминга #360).
- Не ставить значения `default` в контрактах (`padding`, `position`, размеры, `appearance`) — это #361; здесь `default` только вводится в формат, схему, валидатор и образцы.
- Правило «`selectable` требует обязательное `selected` типа `boolean`» остаётся в валидаторе, генератор его не знает (журнал груминга #360).

## Обзор
- Что реализуется: поле контракта `overrides` — массив уточнений `{ "name", "variants"?, "default"? }` полей базовой модели; `appearanceContext` удаляется отовсюду.
- Какую проблему решает, что даёт: генератор кода не знает поле `appearance` по имени; так же можно уточнить `layout` или `padding` (это использует #361).
- Как встраивается: схема `schemas/contract.schema.json`, валидатор `check_contracts.py`, реестр (`declared_properties`, `property_value_errors`), образцы `samples.py`, набор плагина (`bundleFormat` 0.17, тип `Contract`), строка `Component` в документации Figma.
- Критерии цели:
  - в схеме, контрактах, коде и документации нет `appearanceContext` (`grep -rn appearanceContext` по репозиторию без `plans/` пуст);
  - 7 компонентов уточняют `appearance` через `overrides` с `variants`;
  - `default` уточнения описан в схеме и `format.md`, валидатор проверяет его, образец `min` не включает поле с ним;
  - `validate.py`, `pytest`, `typecheck` и `build` зелёные.

## Контекст
- Задействованные файлы:
  - `schemas/contract.schema.json:67-96` — поле `appearanceContext` и `dependentRequired`; строки 139-145, 221-227, 265-271, 309-315 — запрет поля у других `type`;
  - `tools/validation/check_contracts.py:250-269` — `_component_messages`: контексты и правило `selectable`;
  - `tools/registry/contracts.py:299-303` — `declared_properties`; `:389-394` — проверка `appearance` по контексту в дереве; `:481-486` — `property_value_errors`;
  - `tools/generation/samples.py:72-76` — выбор варианта `appearance` по контексту;
  - `contracts/components/*/<Имя>.json` строки 5-7 — `appearanceContext` (`TextField.json:5-7` — `focusable`, `Pressable` — `control`, остальные — `plain`);
  - `figma-plugin/src/documentation.ts:184-195` — строка `Component`; `figma-plugin/src/bundle.ts:18-24` — тип `Contract`;
  - `spec-versions.json` — `bundleFormat` `0.16`.
- Паттерны: новая проверка — генератор сообщений `_*_messages` в `check_contracts.py`, вызывается из `check_contracts`; тесты — `report(...)` в `tests/test_check_contracts.py`, `value_errors` в `tests/test_contracts.py`, `generate` в `tests/test_samples.py`; значение по умолчанию проверяет `_default_messages` (`check_contracts.py:187-195`) — переиспользуем.
- Зависимости: `validation.repeats.duplicates` (`check_contracts.py:23`), `registry.contracts.has_default` (`contracts.py:179`).

## Структура файлов
PR 1:
- Изменить: `tools/registry/contracts.py:299-303` — свойства базовой модели с уточнением компонента; вход: `narrowed(prop, override) -> dict`
- Изменить: `tools/registry/contracts.py:389-394,481-486` — значение поля с `variants` — вариант из них; вход: `variant_errors(value, variants, at) -> Iterator[str]`
- Изменить: `tests/test_contracts.py` — дерево: вне `variants` у `enum` и у `oneOf` с вариантом-объектом, поле с `default` уточнения не обязательно
- Изменить: `schemas/contract.schema.json` — поле `overrides` и `$defs/override` вместо `appearanceContext`
- Изменить: `tools/validation/check_contracts.py:250-269` — проверка `overrides` и правило `selectable` по `variants`
- Изменить: `tests/test_check_contracts.py` — сообщения `overrides`, фикстуры на `overrides`
- Изменить: `tests/test_load.py:191-192` — схема не допускает `overrides` у именованного типа
- Изменить: `tools/generation/samples.py:72-76` — выбор варианта по `variants` свойства
- Изменить: `tests/test_samples.py` — образец компонента с `overrides`
- Изменить: `contracts/components/{badge/Badge,container/Container,image/Image,pressable/Pressable,scrollList/ScrollList,text/Text,textField/TextField}.json` — `overrides` вместо `appearanceContext`
- Изменить: `docs/project/contracts/format.md:33,39,364-375,405` — правило `overrides`
- Изменить: `docs/project/contracts/files.md:101` — выбор варианта по `variants`
- Изменить: `spec-versions.json` — `bundleFormat` `0.17`
- Изменить: `figma-plugin/src/bundle.ts:18-24` — поле `overrides` в типе `Contract`
- Изменить: `figma-plugin/src/documentation.ts:184-195` — строка `Component`: варианты из `overrides`

PR 2:
- Изменить (если замер выше): `.coveragerc` — `fail_under`
- Изменить: `docs/project/figma/mapping.md:166-170,186-187` — состояния оформления по `variants` поля `appearance`
- Изменить: `docs/project/figma/manifest.md:115-117` — строка `Component` с вариантами из `overrides`
- Изменить: `docs/project/figma/documentation.md:111-112` — то же
- Изменить: `contracts/core/appearance/README.md:96` — контекст объявляет `overrides`
- Изменить: `contracts/components/scrollList/README.md:43` — `overrides: appearance plain`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — массив уточнений с `name`, та же форма, что у `properties` и `oneOf`.
- Решения:
  - имя `overrides` — совпадает с `override val` в Kotlin; в `format.md` оговорено, что тип поля не заменяется, а сужается (груминг);
  - #360 вводит `overrides` целиком (`variants` и `default`), контракты получают только `variants`; значения — #361 (груминг);
  - уточнение вливается в копию свойства базовой модели в `Registry.declared_properties` — один источник для дерева, образцов и проверки обязательных полей; генератор и валидатор деревьев не знают имени `appearance` (при плане);
  - `overrides` необязателен: без уточнения поле принимает все варианты своего типа; `extends` у компонента по-прежнему обязателен. Поэтому компонент без уточнения `appearance` принимает и `selectable` и обязан иметь `selected` (при плане: общее правило не требует уточнять каждое поле);
  - значение по умолчанию уточнения проверяется теми же правилами, что `default` свойства (`_default_messages`), плюс «значение — из `variants`»;
  - `bundleFormat` 0.16 → 0.17 и тип `Contract` в `bundle.ts` — по `docs/project/architecture/bundle.md:172` в том же PR, где меняется формат набора (решение при плане, этап 2; тип `bundle.ts` добавлен по тому же правилу);
  - `documentation.ts` — в PR 1, а не в PR 2: иначе между PR строка `Component` в Figma теряет варианты; PR 1 — ровно 20 файлов, поэтому подъём порога в `.coveragerc` — в PR 2 (ревью плана, В2).
- Как вписывается в систему: проверки деревьев (`value_errors` → `property_value_errors`) и образцы (`generate`) уже идут по `declared_properties`, поэтому уточнение доходит до них без правок вызовов.
- Обратная совместимость: не нужна — формат до 1.0, `appearanceContext` удаляется вместе с повышением `bundleFormat`; плагин со старым набором не откроется и попросит обновиться (`bundle.md:168-171`).
- Запасной: нет — подход груминга, других вариантов не рассматривали на плане.
- Отклонено:
  - словарь уточнений по имени поля — вторая форма именованных элементов в формате, ключ не описать через `$ref` (груминг);
  - повтор свойства в `properties` — нарушает правило 4 `format.md:366`, свойству нужен второй вид в схеме (груминг);
  - оставить `appearanceContext` исключением в генераторе — исключения порождают костыли в коде (эпик #353);
  - общая конструкция `requires` у варианта `oneOf` вместо правила `selectable` — новая конструкция формата ради одного случая (груминг).

## Технические детали
- Уточнение в контракте:
  ```json
  "overrides": [
    {
      "name": "appearance",
      "variants": [
        "control"
      ]
    }
  ]
  ```
- `$defs/override`: `name` обязателен (`lowerCamelCaseName`), `variants` — непустой массив имён без повторов, `default` — не `null`; `additionalProperties: false`; `anyOf` — нужен `variants` или `default`. `dependentRequired`: `overrides` → `extends`.
- Поток: `declared_properties(component)` → пары `(Component, prop | {variants, default})` → `value_errors` объекта проверяет каждое поле через `property_value_errors`, где `variant_errors` сверяет имя варианта; `has_default(prop)` видит `default` уточнения (обязательность в дереве, пропуск в `min`); `generate` берёт `allowed=prop.get("variants")`.
- Сообщения валидатора (`where` = `(docs/project/contracts/format.md, «Компоненты и базовая модель»)`):
  - `публичный контракт components/ указывает extends {where}`;
  - `overrides: поле «<имя>» уточняется больше одного раза {where}`;
  - `overrides: «<имя>» — не поле базовой модели <Base> {where}`;
  - `overrides «<имя>»: variants только у поля типа enum или oneOf {where}`;
  - `overrides «<имя>»: «<вариант>» — не вариант <Тип>`;
  - `overrides «<имя>»: default только у обязательного поля (docs/project/contracts/format.md, «Свойства»)`;
  - в дереве и в `default`: `<путь>: «<вариант>» вне variants (<варианты через запятую>)`.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: компоненты уточняют appearance правилом overrides
  - [x] Задача 1: реестр отдаёт свойства базовой модели с уточнением компонента
  - [x] Задача 2: формат контракта переходит на overrides
  - [x] Задача 3: документация формата описывает overrides
  - [x] Задача 4: набор плагина версии 0.17 с полем overrides
  - [x] Задача 5: строка Component в документации Figma берёт варианты из overrides
  - [x] Приёмка
- PR 2: Figma и README говорят об overrides
  - [x] Задача 6: документация Figma и README говорят об overrides
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Ручная проверка в Figma — сценарий в разделе «После завершения» в конце плана.

## PR 1: компоненты уточняют appearance правилом overrides
**Объём:** `tools/registry/contracts.py`, `tools/validation/check_contracts.py`, `tools/generation/samples.py` — правило в коде; `tests/test_contracts.py`, `tests/test_check_contracts.py`, `tests/test_load.py`, `tests/test_samples.py` — тесты; `schemas/contract.schema.json` — схема; 7 контрактов компонентов; `docs/project/contracts/format.md`, `files.md` — формат; `spec-versions.json`, `figma-plugin/src/bundle.ts` — набор; `figma-plugin/src/documentation.ts` — строка `Component`; ≈ 20 файлов

### Задача 1: реестр отдаёт свойства базовой модели с уточнением компонента
- Изменить: `tools/registry/contracts.py:299-303` — `declared_properties` вливает уточнение; новая функция `narrowed`
- Изменить: `tools/registry/contracts.py:389-394` — удалить проверку по `appearanceContext`
- Изменить: `tools/registry/contracts.py:481-486` — `property_value_errors` сверяет `variants`; новая функция `variant_errors`
- Изменить: `tests/test_contracts.py` — дерево компонента с `overrides`

Изменение поведения: компонент с `overrides` в текущем коде не сужает варианты и не даёт полю значение по умолчанию.

- [x] 1. Падающий тест: в конец `tests/test_contracts.py`
  ```python
  BASE = {
      "name": "Component",
      "type": "base",
      "properties": [
          {"name": "appearance", "$ref": "Look", "required": True},
          {"name": "gap", "type": "integer", "required": True},
          {"name": "shape", "$ref": "Shape", "required": False},
      ],
  }
  LOOK = {"name": "Look", "type": "enum", "values": [{"name": "plain"}, {"name": "control"}]}
  SHAPE = {
      "name": "Shape",
      "type": "oneOf",
      "oneOf": [{"name": "round", "type": "integer"}, {"name": "square", "type": "integer"}],
  }
  BADGE = {
      "name": "Badge",
      "type": "object",
      "extends": "core/component/Component",
      "overrides": [
          {"name": "appearance", "variants": ["plain"]},
          {"name": "gap", "default": 2},
          {"name": "shape", "variants": ["round"]},
      ],
  }


  def badge_errors(value: object) -> list[str]:
      folder = ROOT / "contracts/core/component"
      registry = Registry(
          [
              Contract(folder / "Component.json", BASE),
              Contract(folder / "definitions/Look.json", LOOK),
              Contract(folder / "definitions/Shape.json", SHAPE),
              Contract(ROOT / "contracts/components/badge/Badge.json", BADGE),
          ]
      )
      return list(registry.value_errors(value, registry.by_id["components/badge/Badge"], "badge"))


  @pytest.mark.parametrize(
      ("value", "messages"),
      [
          ({"appearance": "plain", "shape": {"round": 1}}, []),
          ({"appearance": "control"}, ["badge.appearance: «control» вне variants (plain)"]),
          ({"appearance": "plain", "shape": {"square": 1}}, ["badge.shape: «square» вне variants (round)"]),
          ({"appearance": "glass"}, ["badge.appearance: «glass» — не вариант без данных Look"]),
          ({}, ["badge: нет обязательного поля «appearance»"]),
      ],
  )
  def test_overrides_narrow_base_fields(value: dict, messages: list[str]) -> None:
      assert badge_errors(value) == messages
  ```
- [x] 2. Запустить `pytest tests/test_contracts.py --no-cov -k overrides` — падают все 5 случаев, на проверке, а не на импорте: старый код не вливает `default` уточнения, и в каждом случае есть лишняя ошибка `badge: нет обязательного поля «gap»`; например, `assert ['badge: нет обязательного поля «gap»'] == []` (первый случай), `assert ['badge: нет обязательного поля «gap»'] == ['badge.appearance: «control» вне variants (plain)']` (второй)
- [x] 3. Минимальный код в `tools/registry/contracts.py`.
  После `has_default` (строка 184) — функции:
  ```python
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
          value: Верно записанное значение `enum` или `oneOf`: имя варианта или объект с одним ключом.
          variants: Варианты, которые поле принимает в компоненте.
          at: Путь к значению.

      Yields:
          Ошибку, если вариант не из `variants`.
      """
      name = next(iter(value)) if isinstance(value, dict) else value
      if name not in variants:
          yield f"{at}: «{name}» вне variants ({', '.join(variants)})"
  ```
  `declared_properties` (строки 299-303) целиком:
  ```python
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
  ```
  Удалить строки 389-394 (`appearance = value.get("appearance")` … `yield f"{at}.appearance: … вне appearanceContext …"`).
  Ветка без массива в `property_value_errors` (строки 482-486):
  ```python
          if prop.get("type") != "array":
              kind = self.resolve(owner, prop["$ref"]) if "$ref" in prop else prop["type"]
              if kind is not None:
                  errors = list(self.checked_errors(value, kind, prop, at))
                  yield from errors
                  if not errors and "variants" in prop:
                      yield from variant_errors(value, prop["variants"], at)
              return
  ```
- [x] 4. Запустить `pytest tests/test_contracts.py --no-cov` — `N passed`
- [x] 5. Проверки языка: `ruff format` (после правки), затем `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — код выхода 0 (контракты ещё на `appearanceContext`: реестр его больше не читает, образцы не меняются)
- [x] 6. Коммит — тест и код вместе: «Реестр отдаёт свойства базовой модели с уточнением компонента»

### Задача 2: формат контракта переходит на overrides
- Изменить: `schemas/contract.schema.json` — `overrides` и `$defs/override`
- Изменить: `tools/validation/check_contracts.py:250-269` — проверка `overrides`, правило `selectable`
- Изменить: `tools/generation/samples.py:72-76` — `allowed` из `variants`
- Изменить: 7 контрактов компонентов — `overrides` вместо `appearanceContext`
- Изменить: `tests/test_check_contracts.py`, `tests/test_load.py`, `tests/test_samples.py`

Изменение поведения: схема, валидатор, образцы и контракты переходят на новое поле одним коммитом — по отдельности `validate.py` упадёт (образцы `Pressable` и `TextField` выбрали бы другой вариант `appearance`).

- [x] 1. Падающие тесты.
  `tests/test_check_contracts.py` — фикстуры (строки 12 и 42-44):
  ```python
  COMPONENT = (
      "contracts/core/component/Component.json",
      {"type": "base", "properties": [{"name": "appearance", "$ref": "core/appearance/Appearance", "required": True}]},
  )
  ```
  ```python
  def appearance(*variants: str) -> list[dict]:
      return [{"name": "appearance", "variants": list(variants)}]


  def image(*properties: dict, **changes: object) -> tuple[str, dict]:
      data = {"type": "object", "extends": "core/component/Component", "overrides": appearance("plain")}
      return IMAGE, data | {"properties": list(properties)} | changes
  ```
  В `test_valid_contracts` (строка 57): `image(prop("source", **{"$ref": "ImageSource"}), selected, overrides=appearance("selectable"))`.
  Тесты компонента (строки 199-221) целиком:
  ```python
  def test_component_without_extends() -> None:
      assert report((IMAGE, {"type": "object", "properties": []})) == [
          f"публичный контракт components/ указывает extends {COMPONENTS}"
      ]


  def test_extends_outside_components() -> None:
      assert report(COMPONENT, APPEARANCE, size(extends="core/component/Component", overrides=appearance("plain"))) == [
          f"extends допустим только у публичных контрактов components/ {COMPONENTS}"
      ]


  def test_extends_not_base() -> None:
      assert report(image(extends="core/appearance/Appearance"), APPEARANCE) == [
          f"extends ссылается только на контракт типа base {COMPONENTS}"
      ]


  @pytest.mark.parametrize(
      ("overrides", "messages"),
      [
          (appearance("glass"), ["overrides «appearance»: «glass» — не вариант Appearance"]),
          (
              [*appearance("plain"), {"name": "size", "default": 1}],
              [f"overrides: «size» — не поле базовой модели Component {COMPONENTS}"],
          ),
          (appearance("plain") * 2, [f"overrides: поле «appearance» уточняется больше одного раза {COMPONENTS}"]),
          (
              [*appearance("plain"), {"name": "id", "variants": ["a"]}],
              [f"overrides «id»: variants только у поля типа enum или oneOf {COMPONENTS}"],
          ),
          (
              [*appearance("plain"), {"name": "id", "default": "a"}],
              [f"overrides «id»: default только у обязательного поля {PROPERTIES}"],
          ),
          (
              [{"name": "appearance", "variants": ["plain"], "default": "selectable"}],
              ["«appearance».default: «selectable» вне variants (plain)"],
          ),
          ([{"name": "appearance", "variants": ["plain"], "default": "plain"}], []),
      ],
  )
  def test_overrides(overrides: list[dict], messages: list[str]) -> None:
      path, base = COMPONENT
      with_id = (path, base | {"properties": [*base["properties"], prop("id", required=False, type="string")]})

      assert report(with_id, APPEARANCE, image(overrides=overrides)) == messages


  def test_selectable_needs_selected() -> None:
      message = "при варианте selectable нужно обязательное свойство selected типа boolean"
      path, data = image()
      without_overrides = (path, {key: value for key, value in data.items() if key != "overrides"})

      assert report(COMPONENT, APPEARANCE, image(overrides=appearance("selectable"))) == [message]
      assert report(COMPONENT, APPEARANCE, without_overrides) == [message]
  ```

  `tests/test_load.py:191-192`:
  ```text
          (
              {"type": "integer", "extends": "core/component/Component", "overrides": [{"name": "layout", "default": {}}]},
              ["корень: поле «extends» здесь не допускается", "корень: поле «overrides» здесь не допускается"],
          ),
  ```
  `tests/test_samples.py` — в конец:
  ```python
  BASE = {
      "name": "Component",
      "type": "base",
      "properties": [
          {"name": "appearance", "$ref": "Look", "required": True},
          {"name": "gap", "type": "integer", "required": True},
      ],
  }
  LOOK = {"name": "Look", "type": "enum", "values": [{"name": "plain"}, {"name": "control"}]}
  BADGE = {
      "name": "Badge",
      "type": "object",
      "extends": "core/component/Component",
      "overrides": [{"name": "appearance", "variants": ["control"]}, {"name": "gap", "default": 2}],
  }


  def test_overrides_in_component_sample() -> None:
      folder = ROOT / "contracts/core/component"
      registry = Registry(
          [
              Contract(folder / "Component.json", BASE),
              Contract(folder / "definitions/Look.json", LOOK),
              Contract(ROOT / "contracts/components/badge/Badge.json", BADGE),
          ]
      )
      badge = registry.by_id["components/badge/Badge"]

      assert generate(registry, badge, "min") == {"Badge": {"appearance": "control"}}
      assert generate(registry, badge, "max") == {"Badge": {"appearance": "control", "gap": 1}}
  ```
- [x] 2. Запустить `pytest tests/test_check_contracts.py tests/test_load.py tests/test_samples.py --no-cov` — падают на проверках, не на импорте:
  - `test_component_without_extends`: `assert ['публичный контракт components/ указывает extends и appearanceContext …'] == ['публичный контракт components/ указывает extends …']`;
  - `test_overrides[...]`: `KeyError: 'appearanceContext'` в `_component_messages` — допустимая причина: старый код читает удаляемое поле;
  - `test_named_type_checked_by_schema`: сообщение `overrides` не совпало — схема не знает поля (`Additional properties …`);
  - `test_overrides_in_component_sample`: `{'Badge': {'appearance': 'plain'}} == {'Badge': {'appearance': 'control'}}`.
- [x] 3. Минимальный код.
  `schemas/contract.schema.json` — свойство `appearanceContext` (строки 67-80) заменить на:
  ```json
      "overrides": {
        "description": "Уточнения полей базовой модели в компоненте: тип поля сужается, а не заменяется (docs/project/contracts/format.md, «Компоненты и базовая модель»); имена полей и значения проверяет tools/validate.py.",
        "type": "array",
        "minItems": 1,
        "items": {
          "$ref": "#/$defs/override"
        }
      },
  ```
  `dependentRequired` (строки 89-96):
  ```json
    "dependentRequired": {
      "overrides": [
        "extends"
      ]
    },
  ```
  В четырёх запретах (строки 142, 224, 268, 312) `"appearanceContext"` → `"overrides"`.
  В `$defs` после `property` (после строки 500):
  ```json
      "override": {
        "description": "Уточнение поля базовой модели в компоненте (docs/project/contracts/format.md, «Компоненты и базовая модель»).",
        "type": "object",
        "required": [
          "name"
        ],
        "properties": {
          "name": {
            "$ref": "#/$defs/lowerCamelCaseName"
          },
          "variants": {
            "description": "Варианты enum или oneOf, которые поле принимает в этом компоненте; что это варианты типа поля, проверяет tools/validate.py.",
            "type": "array",
            "minItems": 1,
            "uniqueItems": true,
            "items": {
              "$ref": "#/$defs/lowerCamelCaseName"
            }
          },
          "default": {
            "description": "Значение поля по умолчанию в этом компоненте: значение по docs/project/contracts/format.md, «Запись значений»; допустимость проверяет tools/validate.py.",
            "not": {
              "type": "null"
            }
          }
        },
        "additionalProperties": false,
        "anyOf": [
          {
            "required": [
              "variants"
            ]
          },
          {
            "required": [
              "default"
            ]
          }
        ]
      },
  ```
  `tools/validation/check_contracts.py` — `_component_messages` (строки 250-269) заменить на три функции:
  ```python
  def _component_messages(registry: Registry, contract: Contract) -> Iterator[str]:
      where = "(docs/project/contracts/format.md, «Компоненты и базовая модель»)"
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
      if "selectable" in _appearance_variants(registry, contract):
          selected = next((prop for prop in _properties(contract) if prop["name"] == "selected"), None)
          if not selected or selected.get("type") != "boolean" or not selected["required"]:
              yield "при варианте selectable нужно обязательное свойство selected типа boolean"


  def _override_messages(registry: Registry, contract: Contract, base: Contract) -> Iterator[str]:
      """Уточнения `overrides` называют поля базовой модели, их `variants` и `default` допустимы для типа поля."""
      where = "(docs/project/contracts/format.md, «Компоненты и базовая модель»)"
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
          if "default" in item:
              if not prop["required"]:
                  yield (
                      f"overrides «{prop['name']}»: default только у обязательного поля "
                      "(docs/project/contracts/format.md, «Свойства»)"
                  )
              else:
                  yield from _default_messages(registry, base, prop)


  def _narrowed_variant_messages(registry: Registry, base: Contract, prop: dict[str, Json], where: str) -> Iterator[str]:
      """`variants` уточнения — у поля типа `enum` или `oneOf` и только из вариантов этого типа."""
      target = registry.resolve(base, prop.get("$ref"))
      if target is None or target.type not in ("enum", "oneOf"):
          yield f"overrides «{prop['name']}»: variants только у поля типа enum или oneOf {where}"
          return
      known = {variant.name for variant in registry.variants(target)}
      for name in prop["variants"]:
          if name not in known:
              yield f"overrides «{prop['name']}»: «{name}» — не вариант {target.name}"


  def _appearance_variants(registry: Registry, contract: Contract) -> list[str]:
      """Варианты оформления компонента: `variants` уточнения `appearance`, без уточнения — все варианты Appearance."""
      field = next((prop for _, prop in registry.declared_properties(contract) if prop["name"] == "appearance"), {})
      appearance = registry.by_id.get(APPEARANCE)
      return field.get("variants") or ([variant.name for variant in registry.variants(appearance)] if appearance else [])
  ```
  Проверка `variants` вынесена в `_narrowed_variant_messages`, чтобы `_override_messages` осталась под порогом McCabe 10 (PY-LINT-6); `prop` в ней — свойство с уже влитым уточнением (`narrowed`), поэтому `prop["variants"]` есть. `noqa` не ставить.
  `tools/generation/samples.py` — строки 72-76:
  ```python
                      target = registry.resolve(owner, prop["$ref"]) if "$ref" in prop else prop["type"]
                      # Уточнение overrides сужает варианты поля базовой модели
                      # (docs/project/contracts/format.md, «Компоненты и базовая модель»).
                      result[prop["name"]] = value(target, prop["name"], allowed=prop.get("variants"))
  ```
  7 контрактов — строки 5-7 (`"appearanceContext": [ "<вариант>" ],`) заменить на (у `Pressable` — `control`, у `TextField` — `focusable`, у `Badge`, `Container`, `Image`, `ScrollList`, `Text` — `plain`):
  ```json
    "overrides": [
      {
        "name": "appearance",
        "variants": [
          "plain"
        ]
      }
    ],
  ```
- [x] 4. После правки: `python3 tools/sync.py` — код выхода 0, `git status` не показывает изменённых `samples/min.json` и `samples/max.json` (выбор варианта `appearance` прежний); изменились — разобраться до коммита
- [x] 5. Запустить `pytest tests/test_check_contracts.py tests/test_load.py tests/test_samples.py tests/test_contracts.py --no-cov` — `N passed`
- [x] 6. Проверки языка: `ruff format`, затем `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог пройден; `python3 tools/validate.py` — код выхода 0
- [x] 7. Коммит — тесты, код, схема и контракты вместе: «Формат контракта переходит на overrides»

### Задача 3: документация формата описывает overrides
- Изменить: `docs/project/contracts/format.md:33,39,364-375,405`
- Изменить: `docs/project/contracts/files.md:101`

Тест: не применим — текст документации; проверка ссылок — `validate.py`.

- [x] 1. `format.md:33` — строка таблицы полей (столбцы выровнены по ширине соседних строк):
  ```
  | `overrides`                  | Уточнения полей базовой модели в компоненте ([Компоненты и базовая модель](#компоненты-и-базовая-модель)).                  |
  ```
  `format.md:39` — заголовок последнего столбца: `` `extends`, `overrides` `` (дополнить пробелами до ширины столбца).
- [x] 2. `format.md:364-375` — правила 3–6 раздела «Компоненты и базовая модель» заменить на (правило 7 со строки 376 — без изменений):
  ```
  3. Каждый публичный контракт слоя `components/` указывает `extends`. Поле `overrides` указывается только вместе с
     `extends`. Контракты других слоёв эти поля не указывают.
  4. Имена собственных свойств компонента не совпадают с именами свойств `Component`.
  5. Поле `overrides` уточняет поля базовой модели в компоненте: массив объектов, по одному на поле. Уточнение не
     заменяет тип поля, а сужает его:

     | Поле       | Назначение                                                                                     |
     |------------|------------------------------------------------------------------------------------------------|
     | `name`     | Имя поля базовой модели.                                                                       |
     | `variants` | Варианты `enum` или `oneOf`, которые поле принимает в этом компоненте: непустой, без повторов. |
     | `default`  | Значение поля по умолчанию в этом компоненте.                                                  |

     `name` обязательно, вместе с ним — `variants`, `default` или оба; поле уточняется не больше одного раза. `default`
     подчиняется правилам [Свойств](#свойства): только у обязательного поля, не у `array`, ссылки на контракт типа
     `base` и `payload`; если указаны `variants`, значение — из них. Поле с `default` в данных можно не передавать.

     Без уточнения поле принимает все варианты своего типа. Если вариант в `variants` один, генераторы сужают тип
     свойства (например, `override val appearance: Appearance.Control` в Kotlin); если вариантов несколько, тип
     остаётся прежним, а соответствие проверяет валидатор деревьев. `default` становится значением свойства по
     умолчанию (`override val padding: Padding = …` в Kotlin). Запись значения не меняется. Варианты `appearance`
     определяют variant-свойства состояний в Figma ([Состояния оформления](../figma/mapping.md#состояния-оформления)).
  6. Компонент, свойство `appearance` которого принимает вариант `selectable`, содержит обязательное свойство
     `selected` типа `boolean`: оно выбирает оформление `selected` или `unselected`.
  ```
- [x] 3. `format.md:405` — в примере `Container` строку `"appearanceContext": ["plain"],` заменить на:
  ```
    "overrides": [
      { "name": "appearance", "variants": ["plain"] }
    ],
  ```
- [x] 4. `files.md:101` — строку заменить на:
  ```
       у свойства с `variants` из `overrides` компонента выбор идёт только среди них
       ([Компоненты и базовая модель](format.md#компоненты-и-базовая-модель));
  ```
- [x] 5. Запустить `python3 tools/validate.py` — код выхода 0; `grep -n appearanceContext docs/project/contracts/format.md docs/project/contracts/files.md` — пусто
- [x] 6. Коммит: «Документация формата описывает overrides»

### Задача 4: набор плагина версии 0.17 с полем overrides
- Изменить: `spec-versions.json` — `"bundleFormat": "0.17"`
- Изменить: `figma-plugin/src/bundle.ts:18-24` — поле `overrides` в типе `Contract`

Тест: не применим — версия и тип; проверка — `typecheck` и `build`.

- [x] 1. `spec-versions.json`: `"bundleFormat": "0.16"` → `"bundleFormat": "0.17"`
- [x] 2. `bundle.ts` — тип `Contract`:
  ```ts
  /** Уточнение поля базовой модели в компоненте (docs/project/contracts/format.md, «Компоненты и базовая модель»). */
  export type Override = { name: string; variants?: string[]; default?: unknown };

  /** Контракт с идентификаторами вместо относительных $ref и extends (bundle.md, «Контракты»). */
  export type Contract = {
    name: string;
    type: string;
    description: string;
    extends?: Id;
    overrides?: Override[];
    [field: string]: unknown;
  };
  ```
- [x] 3. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0; `python3 tools/validate.py` — код выхода 0
- [x] 4. Коммит: «Набор плагина версии 0.17 с полем overrides»

### Задача 5: строка Component в документации Figma берёт варианты из overrides
- Изменить: `figma-plugin/src/documentation.ts:184-195`

Задача в PR 1: без неё после слияния PR 1 строка `Component` теряет варианты («appearance» вместо «appearance (control)»), а `typecheck` и `build` этого не ловят (ревью плана, В2).

Тест: не применим — у плагина нет тестов (`figma-plugin/package.json`: только `build`, `typecheck`); проверка — `typecheck`, `build` и ручная проверка в Figma («После завершения»).

- [x] 1. `documentation.ts:184-195` — метод `base` целиком:
  ```ts
    /** Строка `Component` у компонента: поля базовой модели, у уточнённых `variants` — варианты (docs/project/figma/manifest.md, «Секции по видам сущностей»). */
    private base(contract: Contract): Model[] {
      const base = contract.extends ? this.bundle.contracts[contract.extends] : undefined;
      if (!base) return [];
      const overrides = contract.overrides ?? [];
      const fields = (base.properties as Record<string, unknown>[]).map((prop) => {
        const variants = overrides.find((item) => item.name === prop.name)?.variants;
        return variants ? `${String(prop.name)} (${variants.join(", ")})` : String(prop.name);
      });
      return [this.element(`${ELEMENTS}propertyRow`, {
        name: base.name, type: base.name, description: `Базовая модель: ${fields.join(", ")}`,
        platforms: this.platforms(inherit({}, base.releaseVersions)),
      })];
    }
  ```
- [x] 2. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0; `python3 tools/bundle.py` — код выхода 0
- [x] 3. Коммит: «Строка Component в документации Figma берёт варианты из overrides»

### Приёмка
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден (порог не поднимаем: `.coveragerc` — в PR 2, лимит PR 1 — 20 файлов)
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `grep -rn appearanceContext schemas tools tests contracts/components/*/*.json docs/project/contracts figma-plugin/src` пусто; 7 компонентов с `overrides`
- [x] Крайние случаи обработаны: повтор уточнения, неизвестное поле, `variants` у не-`enum`/`oneOf`, `default` у необязательного поля и вне `variants`, вариант-объект `oneOf` вне `variants`, компонент без уточнения `appearance` и `selectable` — тесты `test_overrides`, `test_selectable_needs_selected`, `test_overrides_narrow_base_fields`
- [x] Документация: `format.md`, `files.md` — задача 3

## PR 2: Figma и README говорят об overrides
**Объём:** `docs/project/figma/mapping.md`, `manifest.md`, `documentation.md`, `contracts/core/appearance/README.md`, `contracts/components/scrollList/README.md` — текст; `.coveragerc` — если замер выше; ≈ 5–6 файлов

### Задача 6: документация Figma и README говорят об overrides
- Изменить: `docs/project/figma/mapping.md:166-170,186-187`
- Изменить: `docs/project/figma/manifest.md:115-117`
- Изменить: `docs/project/figma/documentation.md:111-112`
- Изменить: `contracts/core/appearance/README.md:96`
- Изменить: `contracts/components/scrollList/README.md:43`

Тест: не применим — текст; проверка — `validate.py` (ссылки, разделы README) и `sync.py`.

- [x] 1. `mapping.md:166-170`:
  ```
  Варианты `appearance` компонента — `variants` его уточнения в `overrides`, без уточнения — все варианты `Appearance`
  ([Компоненты и базовая модель](../contracts/format.md#компоненты-и-базовая-модель)) — добавляют variant-свойства
  состояний, если оформление образца ([Образцы](figma-json.md#образцы)) задаёт эти состояния — `appearance` образца
  является таким вариантом, например `control`. Образец с оформлением `plain` даёт Figma-компонент без свойств
  состояний: одинаковые variant дизайнеру не нужны.
  ```
  Заголовок первого столбца таблицы (строка 172): `Контекст` → `Вариант` (столбец выровнен). `mapping.md:186-187` (правило 5):
  ```
  5. Если вариантов несколько, их свойства и значения объединяются в порядке таблицы. Например, `variants`
     `["plain", "control"]` даёт `state` со значениями `default`, `pressed`, `disabled`.
  ```
- [x] 2. `manifest.md:115-117`:
  ```
  8. **Properties** у компонента: строки его собственных свойств, как у core, и последней строкой `Component` — базовая
     модель списком полей `Component`, у поля с `variants` в `overrides` компонента — с этими вариантами:
     «Базовая модель: id, layout, padding, appearance (plain, control), indicators, events». Поля базовой модели
  ```
- [x] 3. `documentation.md:111-112`:
  ```
     строкой `Component`: тип — `Component`, описание — «Базовая модель: » и поля `Component` через запятую, у поля с
     `variants` в `overrides` — варианты в скобках; платформы — по `releaseVersions` контракта `Component`.
  ```
- [x] 4. `contracts/core/appearance/README.md:96`:
  ```
  - Варианты компонента объявляет его контракт полем `overrides` — `variants` у `appearance` ([Компоненты и базовая модель](../../../docs/project/contracts/format.md#компоненты-и-базовая-модель)); в Figma они
  ```
  (следующая строка 97 — без изменений).
- [x] 5. `contracts/components/scrollList/README.md:43`:
  ```
  ScrollList : Component                         overrides: appearance plain
  ```
- [x] 6. Запустить `python3 tools/sync.py` — код выхода 0, README не меняются; `python3 tools/validate.py` — код выхода 0; `grep -rn appearanceContext --exclude-dir=node_modules --exclude-dir=.git --exclude-dir=plans --exclude-dir=build --exclude-dir=dist .` — пусто
- [x] 7. Коммит: «Документация Figma и README говорят об overrides»

### Приёмка
- [ ] Запустить `pytest` — `N passed`, порог покрытия пройден
- [ ] Порог покрытия: если замер `pytest` (строка `TOTAL`) выше `fail_under` в `.coveragerc` с округлением вниз — поднять `fail_under` до замера и закоммитить («Порог покрытия поднят»), PY-TEST-2
- [ ] Запустить `ruff format --check` — `N files already formatted`
- [ ] Запустить `python3 tools/validate.py` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] Запустить `! grep -rqn appearanceContext --exclude-dir=node_modules --exclude-dir=.git --exclude-dir=plans --exclude-dir=build --exclude-dir=dist .` — код выхода 0 (упоминаний нет)
- [ ] Что даёт этот PR — проверено: строка `Component` и документы Figma говорят о `variants` из `overrides`
- [ ] Крайние случаи обработаны: поле без уточнения выводится без скобок; компонент без `overrides` — строка без вариантов
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам
- [ ] Документация: `mapping.md`, `manifest.md`, `documentation.md`, README `appearance` и `scrollList` — задача 6

## Открыто
- нет

## После завершения
- Ручная проверка в Figma: `python3 tools/bundle.py`, запустить плагин, построить библиотеку; страница документации `Pressable` — строка `Component`: «Базовая модель: id, layout, padding, appearance (control), indicators, events», `TextField` — «… appearance (focusable) …»; Component Set `TextField` — variant `state`: `default`, `focused`, `disabled`, как до изменений.
