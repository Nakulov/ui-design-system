# Модели Kotlin несут описание, поведение и релизные версии

**Цель:** генератор переносит в модели Kotlin описания контрактов, раздел «Поведение» README сущностей и `releaseVersions` — аннотациями `@Documentation` и `@Release`.
**Архитектура:** сначала формат получает `description` у варианта `oneOf`, затем генератор читает README, связывает документацию с типом, полем и вариантом, а одно место вывода ставит аннотации. Объявления аннотаций — рукописные, в `kotlin/models`, пакет `runtime.documentation`.
**Стек:** JSON Schema, Python (`tools/`, pytest), Kotlin Multiplatform, KotlinPoet 2.5.0, KotestKit, TypeScript (плагин Figma).

---

## Ограничения
- Не трогать: `kotlin/renderers/` — вывод интерфейса отрисовки не меняется.
- Не трогать: `spec-versions.json` — `bundleFormat` прежний (0.16): необязательное поле набора добавляется без повышения, как в #371, #375, #424.
- Не трогать руками: `kotlin/models/api/` — эталоны ABI пишет только `updateKotlinAbi` (`docs/project/architecture/README.md`, «Правила»).
- Пороги покрытия не снижаются (KT-TEST-7, PY-TEST-2).
- Жёсткое: модели без Compose; генератор знает правила формата, а не имена контрактов.
- Жёсткое: блок PR — до 20 файлов.

## Обзор
- Что реализуется: `description` у элемента `oneOf`, аннотации `@Documentation(description, behavior)` и `@Release(platform, status, version)` на сгенерированных моделях.
- Какую проблему решает, что даёт: по классу `Pressable` видно, что из вложенных нажимаемых элементов срабатывает самый глубокий, по `TextField.cursorColor` — что курсор виден только в фокусе; библиотека на Compose (#356) читает это в исходнике модели, процессор документации — из jar.
- Как встраивается: контракт и README той же папки → чтение → связывание → вывод → аннотации в исходниках и jar. JSON моделей и его разбор не меняются.
- Критерии цели:
  - у классов, полей, вариантов и значений перечислений, которые есть в контрактах, стоит `@Documentation` с их `description`;
  - у класса главного контракта, в README которого есть «Поведение», раздел лежит в `behavior` целиком;
  - `@Release` стоит ровно там, где в контракте есть `releaseVersions`, и повторяет записанное;
  - вариант `oneOf` без нужного `description` или с лишним — ошибка `validate.py`;
  - `python3 tools/validate.py`, `pytest`, `kotlin/gradlew -p kotlin build` зелёные.

## Контекст
- Задействованные файлы:
  - `schemas/contract.schema.json:780` — `oneOfItem`, у элемента нет `description`;
  - `tools/validation/check_contracts.py:123` — проверки контрактов; список запуска — `tools/validate.py:38`;
  - `kotlin/generator/.../reading/` — чтение контрактов, `linking/` — связывание в `Declaration`, `emitting/` — вывод KotlinPoet;
  - `figma-plugin/src/documentation.ts:213` — таблица вариантов на странице документации.
- Паттерны: новая проверка валидатора — `check_*(repo)` и строка в `CHECKS`; спека генератора — данные в `*SpecData.kt`, случаи `withGivens`; рукописная машинерия моделей — подпакет `runtime` (`runtime.json`).
- Зависимости: новых нет.
- Код всех шагов собран и проверен на копии репозитория от `17e1c7b`: `kotlin build` — после задач 1, 3, 5 и каждой из 6–16; `pytest`, `ruff`, `validate.py` — после PR 1 и PR 2 и на итоге.

## Структура файлов
Карта пакетов `kotlin/models`:
- `io.github.nakulov.uidesign.runtime.documentation` — аннотации документации моделей
- Источник структуры: `COM-PKG` — в документации проекта структуры пакетов нет

`<gen>` — `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator`, `<genTest>` — `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator`, `<doc>` — `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/documentation`, `<docTest>` — `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/runtime/documentation`. Сокращения действуют во всём плане.

Описание варианта в формате:
- Изменить: `schemas/contract.schema.json:780` — поле `description` элемента `oneOf`
- Изменить: `tools/validation/check_contracts.py:123` — проверка описаний вариантов; вход: `check_variant_descriptions(repo: Repo) -> Iterator[Problem]`
- Изменить: `tools/validate.py:19` — импорт и строка в `CHECKS`
- Изменить: `tests/test_check_contracts.py:350` — случаи проверки
- Изменить: `contracts/core/event/Event.json`, `contracts/core/event/README.md` — пояснения событий переезжают в контракт
- Изменить: 17 контрактов с вариантами (список — в задаче 4) — описания вариантов
- Изменить: `<gen>/reading/Constructs.kt:119` — ключ `description` элемента
- Изменить: `docs/project/contracts/format.md` — правило 9 «Композиции типов», «Типы в коде»

Страница документации в Figma:
- Изменить: `figma-plugin/src/documentation.ts:213` — описание варианта в таблице
- Изменить: `docs/project/figma/documentation.md:70` — правило об этой колонке

Объявления аннотаций:
- Создать: `<doc>/Documentation.kt` — аннотация описания и поведения
- Создать: `<doc>/Release.kt` — аннотация выпуска на одной платформе
- Создать: `<doc>/Platform.kt` — платформы `releaseVersions`
- Создать: `<doc>/ReleaseStatus.kt` — статусы `releaseVersions`
- Создать: `<docTest>/PlatformSpec.kt`, `<docTest>/ReleaseStatusSpec.kt` — имена констант, которые пишет генератор
- Изменить командой: `kotlin/models/api/android/models.api`, `kotlin/models/api/desktop/models.api` — эталоны ABI

Чтение:
- Создать: `<gen>/reading/BehaviorSection.kt` — раздел «Поведение» README; вход: `findText(readme: String): String?`
- Создать: `<genTest>/reading/BehaviorSectionSpec.kt`, `BehaviorSectionSpecData.kt` — случаи раздела
- Изменить: `<gen>/files/GeneratorFiles.kt`, `<gen>/files/DiskFiles.kt:21` — README среди файлов контрактов
- Изменить: `<genTest>/files/DiskFilesSpec.kt`, `DiskFilesSpecData.kt`, `kotlin/generator/src/test/fixtures/input/contracts/core/sample/README.md` — README читается
- Изменить: `<gen>/reading/ContractSource.kt:6`, `<gen>/reading/ContractReader.kt:20` — `behavior` у главного контракта
- Изменить: `<genTest>/reading/ContractReaderSpecData.kt` — `behavior` в прочитанном

Связывание:
- Создать: `<gen>/linking/VariantLinker.kt` — варианты `oneOf` и значения перечислений; вход: `makeEntries(source)`, `makeVariants(union, element, shared)`
- Создать: `<gen>/linking/Documentation.kt` — документация типа, поля или варианта
- Создать: `<gen>/linking/Release.kt` — запись `releaseVersions` об одной платформе
- Создать: `<gen>/linking/DocumentationLinker.kt` — выбор узла, который описывает тип, поле или вариант; вход: `getDocumentation(node)`, `getTypeDocumentation(source)`, `getVariantDocumentation(union, element)`, `getInlineDocumentation(entry, element)`
- Изменить: `<gen>/linking/Declaration.kt`, `Field.kt`, `Variant.kt` — поле `documentation`
- Изменить: `<gen>/linking/DeclarationLinker.kt`, `FieldLinker.kt`, `Linker.kt` — документация при сборке описаний
- Изменить: `<genTest>/linking/LinkerSpec.kt`, `LinkerSpecData.kt` — источники описания, поведения и версий

Вывод:
- Создать: `<gen>/emitting/DocumentationAnnotations.kt` — аннотации документации; вход: `getAnnotations(documentation: Documentation): List<AnnotationSpec>`
- Изменить: `<gen>/emitting/KotlinNames.kt`, `FieldCode.kt`, `EnumEmitter.kt`, `UnionEmitter.kt`, `OpenEmitter.kt`, `KotlinOutput.kt` — аннотации на классе, поле, варианте и значении
- Изменить: `<genTest>/emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt`, `SamplesSpecOutputSpecData.kt` — аннотации в выводе

Правила:
- Изменить: `docs/project/architecture/README.md:67` — генератор читает README сущностей

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — «две аннотации на моделях».
- Подход и архитектура: `DocumentationLinker` выбирает узел-источник, `DocumentationAnnotations` — единственное место вывода аннотаций. Без аннотаций остаются типы и поля, которых в контрактах нет: сериализаторы, регистрация, `UiDesignJson`, поле `value` варианта, `TextEvent` и его варианты, `TextInteraction`, `Custom` роли.
- Решения:
  - описание варианта обязательно, если вариант — примитив, общий тип или объект нескольких вариантов, и запрещено в остальных случаях — текст уже есть у объекта или значения перечисления, вторая копия разойдётся;
  - варианты вынесены из `DeclarationLinker` в `VariantLinker` — с документацией класс переходит порог detekt `LargeClass`;
  - `behavior` — сырая строка `"""`: абзацы читаются в исходнике. `$` и `"""` вставляются константой; `·` — тоже: KotlinPoet считает его неразрывным пробелом и заменил бы пробелом;
  - `@Release` — только записанное: нет аннотации или платформы — действует статус владельца. Поле базовой модели несёт аннотации `Component`, поэтому `events` семи реализаций повторяет `figma: willNotBeReleased`;
  - значение `inline`-перечисления объединяет свои версии с версиями элемента `oneOf`: оба уровня ложатся на один класс, значение важнее.
- Как вписывается в систему: файлы JSON, образцы и интерфейс отрисовки не меняются; вход `:models:generateModels` — вся `contracts/`, поэтому правка README запускает генерацию.
- Обратная совместимость: не нужна — аннотации только добавляются в API, запись значений прежняя.
- Запасной: нет — подход подтверждён на груминге опытом на копии.
- Отклонено:
  - одна аннотация на всё — статус выпуска прячется после длинного «Поведения»;
  - версии без `ios`, итоговый статус на каждом уровне — неполный перенос или сотни одинаковых строк;
  - обычная строка с `\n` для поведения — до 2100 знаков в строку, в исходнике не прочитать;
  - `description` у каждого элемента `oneOf` — 35 текстов повторят описание объекта;
  - формат не менять — 30 вариантов без текста, среди них все события;
  - поведение в `description` контракта — вторая копия README без абзацев;
  - архив `uidesign-docs` рядом с моделями — лишний артефакт.

## Технические детали
- Структуры данных: `Documentation(releases: List<Release>, description: String?, behavior: String?)` у `Declaration`, `Field`, `Variant` — перед их nullable-полями (KT-CLASS-7); `Declaration.OpenType.variants` — `List<Variant.Empty>` вместо `List<String>`.
- Параметры и форматы: статус в `releaseVersions` — строка (`"notReleased"`) или объект (`{"status": "released", "version": "1.5"}`); `notReleased` → `ReleaseStatus.NOT_RELEASED`.
- Поток обработки: `DiskFiles.readContracts` (JSON и README) → `ContractReader` (`ContractSource.behavior`) → `Linker` (`Documentation`) → `KotlinOutput` (аннотации).
- Правки существующих файлов даны в формате diff: строку с `-` убрать, с `+` добавить, без знака — место правки. Новые файлы — целиком.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: формат допускает описание варианта `oneOf`
  - [x] Задача 1: поле `description` варианта и проверка лишнего
  - [x] Задача 2: события `Event` описаны в контракте
  - [x] Задача 3: плагин показывает описание варианта
  - [x] Приёмка
- PR 2: каждый вариант `oneOf` описан
  - [x] Задача 4: описания вариантов в 17 контрактах
  - [x] Задача 5: вариант без описания — ошибка
  - [x] Приёмка
  - ⚠️ В PR 2 (#445) вошёл 21 файл без `plans/` при ограничении «до 20 файлов»: `contracts/components/scrollList/README.md` добавлен правкой по ревью
- PR 3: классы и поля моделей несут описание контракта
  - [x] Задача 6: варианты связывает `VariantLinker`
  - [x] Задача 7: описание типа и поля в связывании
  - [x] Задача 8: `@Documentation` у класса и поля
  - [x] Приёмка
- PR 4: варианты и значения перечислений несут описание контракта
  - [x] Задача 9: описание варианта в связывании
  - [x] Задача 10: `@Documentation` у варианта и значения
  - [x] Приёмка
- PR 5: классы моделей несут поведение из README
  - [x] Задача 11: раздел «Поведение» из текста README
  - [x] Задача 12: README сущностей в чтении контрактов
  - [x] Задача 13: `behavior` в `@Documentation`
  - [x] Приёмка
- PR 6: модели несут релизные версии
  - [x] Задача 14: аннотация `@Release`
  - [x] Задача 15: `releaseVersions` в связывании
  - [x] Задача 16: `@Release` в выводе
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- модель в IDE — проверяет человек (раздел «После завершения»); страницы в Figma — раньше, в приёмке PR 1 и PR 2

## PR 1: формат допускает описание варианта `oneOf`
**Объём:** `schemas/`, `tools/`, `tests/`, `contracts/core/event/`, `figma-plugin/`, `docs/project/`, `Constructs.kt` — поле, проверка, события, показ в Figma; ≈ 10 файлов

### Задача 1: поле `description` варианта и проверка лишнего
- Изменить: `schemas/contract.schema.json:780` — поле элемента `oneOf`
- Изменить: `tools/validation/check_contracts.py:123` — `check_variant_descriptions`
- Изменить: `tools/validate.py:19` — импорт и `CHECKS`
- Изменить: `<gen>/reading/Constructs.kt:119` — генератор знает ключ: `SchemaCheck` сверяет набор со схемой, без правки генерация падает
- Изменить: `docs/project/contracts/format.md:543` — строка таблицы и правило 9
- Изменить: `tests/test_check_contracts.py:350` — случаи без ошибок и с лишним описанием

- [x] 1. Тест: описание там, где вариант не описан, — без ошибок; у своего объекта и `inline` — ошибка. `tests/test_check_contracts.py`:
```diff
-from validation.check_contracts import check_contract_names, check_contracts, check_reference_cycles, check_refs
+from validation.check_contracts import (
+    check_contract_names,
+    check_contracts,
+    check_reference_cycles,
+    check_refs,
+    check_variant_descriptions,
+)
```
  и после `test_open_one_of_shape`, перед `test_selectable_needs_selected`:
```python
CUSTOM_OBJECT = ("contracts/foundation/size/definitions/SizeCustom.json", {"type": "object", "properties": []})
SCALE_ENUM = (SCALE, {"type": "enum", "values": [{"name": "s"}]})


def descriptions(*elements: dict, others: tuple[tuple[str, dict], ...] = ()) -> list[str]:
    main = (SIZE, {"type": "oneOf", "oneOf": list(elements)})
    return [str(problem) for problem in check_variant_descriptions(repo(main, *others))]


@pytest.mark.parametrize(
    ("elements", "others"),
    [
        ([{"name": "fixed", "type": "integer", "description": "Число"}], ()),
        ([{"$ref": "Percent", "name": "share", "description": "Доля"}], (PERCENT,)),
        (
            [
                {"$ref": "SizeCustom", "name": "low", "description": "Снизу"},
                {"$ref": "SizeCustom", "name": "high", "description": "Сверху"},
            ],
            (CUSTOM_OBJECT,),
        ),
        ([{"$ref": "components/image/Image", "name": "image", "description": "Картинка"}], (image(),)),
        (
            [{"$ref": "SizeCustom", "name": "custom"}, {"$ref": "SizeScale", "inline": True}],
            (CUSTOM_OBJECT, SCALE_ENUM),
        ),
        ([{"$ref": "Missing", "name": "lost", "description": "Нет контракта"}], ()),
    ],
)
def test_variant_description_valid(elements: list[dict], others: tuple[tuple[str, dict], ...]) -> None:
    assert descriptions(*elements, others=others) == []


@pytest.mark.parametrize(
    ("element", "other", "message"),
    [
        (
            {"$ref": "SizeCustom", "name": "custom", "description": "Вне шкалы"},
            CUSTOM_OBJECT,
            "«custom»: description не указывается — вариант описывает SizeCustom",
        ),
        (
            {"$ref": "SizeScale", "inline": True, "description": "Шкала"},
            SCALE_ENUM,
            "«SizeScale»: description не указывается — вариант описывает SizeScale",
        ),
    ],
)
def test_variant_description_extra(element: dict, other: tuple[str, dict], message: str) -> None:
    assert descriptions(element, others=(other,)) == [f"{SIZE}: {message} {COMPOSITION}"]
```
- [x] 2. Минимальный код. `tools/validation/check_contracts.py` — импорт:
```diff
 import re
+from collections import Counter
 from collections.abc import Iterator
```
  и новая функция после `check_contract_names`, перед `_refs`:
```python
def check_variant_descriptions(repo: Repo) -> Iterator[Problem]:
    """Проверяет `description` элементов `oneOf`: вариант, описанный своим объектом или перечислением, его не повторяет.

    Args:
        repo: Содержимое репозитория.

    Yields:
        По ошибке на элемент с лишним `description`.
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
```
  `tools/validate.py`:
```diff
-from validation.check_contracts import check_contract_names, check_contracts, check_reference_cycles, check_refs
+from validation.check_contracts import (
+    check_contract_names,
+    check_contracts,
+    check_reference_cycles,
+    check_refs,
+    check_variant_descriptions,
+)
```
```diff
     check_contract_names,
+    check_variant_descriptions,
     check_release_versions,
```
  `<gen>/reading/Constructs.kt`, набор `elementKeys`:
```diff
         INLINE,
         NAME,
+        DESCRIPTION,
         MIN,
```
  `schemas/contract.schema.json`, `oneOfItem`:
```diff
         "name": {
           "$ref": "#/$defs/lowerCamelCaseName"
         },
+        "description": {
+          "description": "Назначение варианта, который не описан своим объектом (docs/project/contracts/format.md, «Композиция типов», правило 9); где указывается, проверяет tools/validate.py.",
+          "$ref": "#/$defs/description"
+        },
         "sample": {
```
  `docs/project/contracts/format.md`, таблица полей элемента `oneOf` и правила «Композиции типов»:
```diff
 | `name`                       | Имя варианта в родительской сущности.                                                                         |
+| `description`                | Назначение варианта (правило 9).                                                                              |
 | `sample`                     | Подсказка генератору образцов для элемента с `type` ([Образцы](files.md#образцы)).                            |
```
```diff
    тип ([Типы в коде](#типы-в-коде)). Образцы открытого `oneOf` генераторы не разбирают: классов вариантов у него нет,
    их задают наборы. Запись значений не меняется.
+9. `description` элемента говорит, что значит вариант, например `click` у `Event` — «Нажатие». Если вариант уже описан,
+   `description` не указывается: `inline` описывают значения перечисления, а объект из `definitions/`, на который
+   ссылается один элемент `oneOf`, — его собственный `description`.
```
- [x] 3. Запустить `pytest tests/test_check_contracts.py --no-cov` — `passed`
- [x] 4. Запустить `ruff format`, `ruff format --check` — `already formatted`, `ruff check` — `All checks passed!`, `pytest` — `Required test coverage of 95.0% reached`, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL` (в одном вызове Gradle падает на неявной зависимости)
- [x] 6. Коммит — тест и код вместе: «Элемент oneOf может нести description»

### Задача 2: события `Event` описаны в контракте
- Изменить: `contracts/core/event/Event.json:11` — описания семи событий
- Изменить: `contracts/core/event/README.md:15` — пояснения уходят: контракт их уже говорит (CTR-FILE-3)

- [x] 1. Тест: не применим — данные контракта; проверяют `validate.py` и генерация в `kotlin build`
- [x] 2. Правка. `contracts/core/event/Event.json`, раздел `oneOf` целиком:
```json
  "oneOf": [
    {
      "$ref": "EventData",
      "name": "click",
      "description": "Нажатие"
    },
    {
      "$ref": "EventData",
      "name": "longPress",
      "description": "Долгое нажатие; click после него не приходит"
    },
    {
      "$ref": "EventData",
      "name": "change",
      "description": "Изменился текст поля ввода"
    },
    {
      "$ref": "EventData",
      "name": "submit",
      "description": "Нажата клавиша Return в однострочном поле ввода"
    },
    {
      "$ref": "EventData",
      "name": "focus",
      "description": "Поле ввода получило фокус"
    },
    {
      "$ref": "EventData",
      "name": "unfocus",
      "description": "Поле ввода потеряло фокус"
    },
    {
      "$ref": "EventData",
      "name": "reachEnd",
      "description": "Список долистали до конца"
    }
  ]
```
  `contracts/core/event/README.md`:
```diff
 ## Поведение
 
-### Когда срабатывает
-
-- `click` — нажатие.
-- `longPress` — долгое нажатие; `click` после него не приходит.
-- `change` — изменился текст поля ввода.
-- `submit` — нажата клавиша Return в однострочном поле ввода.
-- `focus` и `unfocus` — поле ввода получило и потеряло фокус.
-- `reachEnd` — список долистали до конца.
-
 ### Чужое событие
```
- [x] 3. Запустить `python3 tools/sync.py` — код выхода 0, `git status` без новых файлов
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется
- [x] 5. Запустить `python3 tools/validate.py` — `Ошибок нет`; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 6. Коммит: «События Event описаны в контракте»

### Задача 3: плагин показывает описание варианта
- Изменить: `figma-plugin/src/documentation.ts:213` — `description` элемента важнее описания определения
- Изменить: `docs/project/figma/documentation.md:70` — правило колонки

- [x] 1. Тест: не применим — у `figma-plugin/` нет тестов; проверяют типы, сборка и человек в Figma
- [x] 2. Правка. `figma-plugin/src/documentation.ts`:
```diff
-    // У элемента oneOf своего описания нет: берётся описание вспомогательного определения сущности, а у общего
-    // типа (например, `Spacing` у `padding.all`) оно говорит о типе, а не о варианте, и не выводится.
+    // Описание варианта — `description` элемента, а без него — вспомогательного определения сущности (format.md,
+    // «Композиция типов», правило 9). Описание общего типа (`Spacing`) говорит о типе, а не о варианте, и не выводится.
     const directory = id.slice(0, id.lastIndexOf("/") + 1);
     return (contract.oneOf as Record<string, unknown>[]).map((element) => {
       const kind = target(element.$ref);
       const name = String(element.name ?? (kind ? kind.name[0].toLowerCase() + kind.name.slice(1) : ""));
-      const own = typeof element.$ref === "string" && element.$ref.startsWith(directory);
-      return row(name, kind?.name ?? String(element.type ?? "—"), own ? kind?.description ?? "—" : "—",
+      const own = typeof element.$ref === "string" && element.$ref.startsWith(directory) ? kind?.description : undefined;
+      return row(name, kind?.name ?? String(element.type ?? "—"), String(element.description ?? own ?? "—"),
         element.releaseVersions ?? kind?.releaseVersions);
     });
```
  `docs/project/figma/documentation.md`, пункт 2:
```diff
-   (у массива — с `[]`) или примитивный тип. Описание поля — его `description`; у элемента `oneOf` своего описания нет, и
-   выводится описание вспомогательного определения сущности, а у общего типа (`Spacing` у `padding.all`) — «—». Платформы — выпущенные (`released`) по итоговому статусу `releaseVersions`
+   (у массива — с `[]`) или примитивный тип. Описание поля и варианта — его `description`; у элемента `oneOf` без
+   `description` ([Композиция типов](../contracts/format.md#композиция-типов), правило 9) — описание вспомогательного определения сущности. Платформы — выпущенные (`released`) по итоговому статусу `releaseVersions`
```
- [x] 3. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] 4. Запустить `npm --prefix figma-plugin run build` — код выхода 0; `python3 tools/bundle.py` — код выхода 0
- [x] 5. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] 6. Коммит: «Плагин показывает описание варианта oneOf»

### Приёмка
- [x] Запустить `ruff format --check` — `already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `Required test coverage of 95.0% reached`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: описания событий лежат в `Event.json` и попадают в набор
- [x] Крайние случаи обработаны: битая ссылка, `inline`, объект одного и нескольких вариантов
- [x] Вручную, в открытом PR до слияния (`docs/project/figma/check.md`), сценарий — в «Вручную» PR: пользователь открывает `build/bundle.json` в плагине и обновляет библиотеку; на странице документации `Event` у `click` стоит «Нажатие», у `reachEnd` — «Список долистали до конца» — ✋ вручную: не автоматизируется, проверяет человек
- [x] Документация: `docs/project/contracts/format.md`, `docs/project/figma/documentation.md` обновлены

## PR 2: каждый вариант `oneOf` описан
**Объём:** 17 контрактов — описания; `check_contracts.py`, его тест и `format.md` — обязательность; ≈ 20 файлов

### Задача 4: описания вариантов в 17 контрактах
- Изменить: контракты из таблицы — поле `description` варианта

- [x] 1. Тест: не применим — данные контрактов; проверяют `validate.py` и `kotlin build`
- [x] 2. Правка: у варианта добавить `"description"`. У элемента со ссылкой — последним полем, после `name`; у элемента с `type` — перед `sample`:
```json
    {
      "$ref": "ImageResource",
      "name": "resource",
      "description": "Ресурс темы или приложения: показывается сразу, без загрузки"
    }
```
```json
    {
      "name": "count",
      "type": "integer",
      "min": 1,
      "description": "Не больше этого числа строк",
      "sample": 2
    }
```

| Файл | Вариант | `description` |
|------|---------|---------------|
| `contracts/components/badge/definitions/BadgeContent.json` | `image` | Символ или картинка вместо текста |
| `contracts/components/image/definitions/ImageOrigin.json` | `url` | Адрес картинки в сети |
| `contracts/components/image/definitions/ImageSource.json` | `resource` | Ресурс темы или приложения: показывается сразу, без загрузки |
| `contracts/components/scrollList/definitions/ScrollListContent.json` | `verticalPager` | Пейджер с прокруткой по вертикали: страницы друг под другом |
| `contracts/components/scrollList/definitions/ScrollListContent.json` | `horizontalPager` | Пейджер с прокруткой по горизонтали: страницы в ряд |
| `contracts/components/scrollList/definitions/ScrollListElement.json` | `header` | Заголовок раздела: прилипает к началу окна, пока виден его раздел |
| `contracts/components/scrollList/definitions/ScrollListGridElement.json` | `header` | Заголовок раздела на всю строку (весь столбец): прилипает к началу окна, пока виден его раздел |
| `contracts/components/scrollList/definitions/ScrollListGridSpan.json` | `count` | Сколько колонок (строк) занимает элемент |
| `contracts/components/scrollList/definitions/ScrollListGridTracks.json` | `fixed` | Число колонок (строк), одинаковое при любом размере окна |
| `contracts/components/scrollList/definitions/ScrollListGridTracks.json` | `adaptive` | Наименьшая ширина колонки (высота строки): колонок (строк) столько, сколько поместится в окно |
| `contracts/components/text/definitions/MaxLines.json` | `count` | Не больше этого числа строк |
| `contracts/components/text/definitions/TextColor.json` | `solid` | Сплошная заливка одним цветом |
| `contracts/components/text/definitions/TextContent.json` | `plain` | Текст целиком в одном стиле |
| `contracts/components/textField/definitions/TextFieldValue.json` | `plain` | Текст без оформления |
| `contracts/core/appearance/definitions/AppearanceFill.json` | `solid` | Сплошная заливка одним цветом |
| `contracts/core/layout/definitions/LayoutPinHorizontal.json` | `start` | У начала родителя: слева, а в письме справа налево — справа |
| `contracts/core/layout/definitions/LayoutPinHorizontal.json` | `end` | У конца родителя: справа, а в письме справа налево — слева |
| `contracts/core/layout/definitions/LayoutPinHorizontal.json` | `center` | В центре родителя по горизонтали |
| `contracts/core/layout/definitions/LayoutPinVertical.json` | `top` | У верхнего края родителя |
| `contracts/core/layout/definitions/LayoutPinVertical.json` | `bottom` | У нижнего края родителя |
| `contracts/core/layout/definitions/LayoutPinVertical.json` | `center` | В центре родителя по вертикали |
| `contracts/core/layout/definitions/LayoutSizing.json` | `fixed` | Заданный размер: не зависит от содержимого и места в родителе |
| `contracts/core/padding/Padding.json` | `all` | Одинаковый отступ со всех сторон |

- [x] 3. Запустить `python3 tools/sync.py` — код выхода 0, `git status` без новых файлов
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется
- [x] 5. Запустить `python3 tools/validate.py` — `Ошибок нет`; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 6. Коммит: «Варианты oneOf описаны в контрактах»

### Задача 5: вариант без описания — ошибка
- Изменить: `tools/validation/check_contracts.py` — `check_variant_descriptions` требует нужное описание
- Изменить: `docs/project/contracts/format.md` — правило 9
- Изменить: `tests/test_check_contracts.py` — случаи без описания

- [x] 1. Падающий тест: примитив, общий тип, объект двух вариантов и публичный контракт без `description` — ошибка. После `test_variant_description_extra`:
```python
@pytest.mark.parametrize(
    ("elements", "others", "names"),
    [
        ([{"name": "fixed", "type": "integer"}], (), ["fixed"]),
        ([{"$ref": "Percent"}], (PERCENT,), ["Percent"]),
        (
            [{"$ref": "SizeCustom", "name": "low"}, {"$ref": "SizeCustom", "name": "high"}],
            (CUSTOM_OBJECT,),
            ["low", "high"],
        ),
        ([{"$ref": "components/image/Image", "name": "image"}], (image(),), ["image"]),
    ],
)
def test_variant_description_missing(
    elements: list[dict], others: tuple[tuple[str, dict], ...], names: list[str]
) -> None:
    assert descriptions(*elements, others=others) == [
        f"{SIZE}: «{name}»: нет description — вариант ничем не описан {COMPOSITION}" for name in names
    ]
```
- [x] 2. Запустить `pytest tests/test_check_contracts.py --no-cov` — падает: `4 failed`, `AssertionError: assert [] == [...]`, `Right contains one more item: '…«fixed»: нет description — вариант ничем не описан…'`
- [x] 3. Минимальный код. `tools/validation/check_contracts.py`:
```diff
-    """Проверяет `description` элементов `oneOf`: вариант, описанный своим объектом или перечислением, его не повторяет.
+    """Проверяет `description` элементов `oneOf`: есть, если вариант не описан своим объектом или перечислением.
 
     Args:
         repo: Содержимое репозитория.
 
     Yields:
-        По ошибке на элемент с лишним `description`.
+        По ошибке на элемент с лишним `description` или без нужного.
     """
```
```diff
                 f"«{name}»: description не указывается — вариант описывает {target.name} {COMPOSITION}",
             )
+        if not described and "description" not in element:
+            yield Problem(contract_path(contract), f"«{name}»: нет description — вариант ничем не описан {COMPOSITION}")
```
  `docs/project/contracts/format.md`, правило 9:
```diff
-   ссылается один элемент `oneOf`, — его собственный `description`.
+   ссылается один элемент `oneOf`, — его собственный `description`. У остальных элементов `description` обязателен:
+   примитив, общий тип (`Spacing` у `Padding.all`) и объект нескольких вариантов о самом варианте ничего не говорят.
```
- [x] 4. Запустить `pytest tests/test_check_contracts.py --no-cov` — `passed`
- [x] 5. Запустить `ruff format`, `ruff format --check` — `already formatted`, `ruff check` — `All checks passed!`, `pytest` — `Required test coverage of 95.0% reached`, `python3 tools/validate.py` — `Ошибок нет`
- [x] 6. Коммит — тест и код вместе: «Вариант oneOf без описания — ошибка валидатора»

### Приёмка
- [x] Запустить `ruff format --check` — `already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `Required test coverage of 95.0% reached`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `validate.py` требует описание, и все контракты его проходят
- [x] Крайние случаи обработаны: элемент без `name` назван по `$ref`
- [x] Вручную, в открытом PR до слияния (`docs/project/figma/check.md`), сценарий — в «Вручную» PR: пользователь открывает `build/bundle.json` в плагине и обновляет библиотеку; на странице документации `Padding` у `all` вместо «—» стоит «Одинаковый отступ со всех сторон», у остальных вариантов описания прежние — ✋ вручную: не автоматизируется, проверяет человек
- [x] Документация: `docs/project/contracts/format.md` обновлён

## PR 3: классы и поля моделей несут описание контракта
**Объём:** `linking/` — документация типа и поля, `emitting/` — аннотация, `runtime.documentation` — её объявление, тесты, ABI, `format.md`; ≈ 20 файлов

### Задача 6: варианты связывает `VariantLinker`
Рефакторинг без изменения поведения: `DeclarationLinker` уже у порога detekt `LargeClass`, документация его переходит.
- Создать: `<gen>/linking/VariantLinker.kt` — варианты `oneOf` и значения перечислений
- Изменить: `<gen>/linking/DeclarationLinker.kt:18` — зовёт `VariantLinker`
- Изменить: `<gen>/linking/Linker.kt:18` — создаёт его

- [x] 1. Тест: новых случаев нет — сигнатура `Linker.makeDeclarations` прежняя, варианты и значения покрывают случаи `<genTest>/linking/LinkerSpec.kt`
- [x] 2. Код. `<gen>/linking/VariantLinker.kt`:
```kotlin
package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

// Варианты `oneOf` и значения перечислений (format.md, «Композиция типов»).
internal class VariantLinker(
    private val index: ContractIndex,
    private val resolver: TypeResolver,
    private val fields: FieldLinker,
    private val values: ValueLinker,
) {

    fun makeEntries(source: ContractSource): List<Variant.Empty> {
        val valueType = resolver.findValueType(source)
        return source.root
            .getUnskippedChildren(Constructs.VALUES)
            .map { value ->
                Variant.Empty(
                    name = value.getText(Constructs.NAME),
                    value = valueType?.let { type -> makeScaleValue(value, type) },
                )
            }
    }

    // `shared` — тип общей величины шкалы: поля вариантов его уточняют (правило 7).
    fun makeVariants(
        union: ContractSource,
        element: Node,
        shared: TypeUse?,
    ): List<Variant> {
        if (element.isFlag(Constructs.INLINE)) {
            return makeEntries(index.getSource(union, element.getText(Constructs.REF)))
        }
        val kind = element.findString(Constructs.TYPE)
        val elementFields = if (kind == null) {
            makeReferenceFields(union, element)
        } else {
            listOf(
                Field(
                    name = Constructs.VALUE,
                    type = TypeUse.Primitive(kind = kind),
                    isRequired = true,
                    bounds = fields.makeBounds(element),
                ),
            )
        }
        val variantFields = if (shared == null) {
            elementFields
        } else {
            elementFields.map { field -> field.copy(isOverride = true) }
        }
        return listOf(
            Variant.Data(
                name = index.getVariantName(union, element),
                fields = variantFields,
                isValue = kind != null || !isVariantObject(union, element),
            ),
        )
    }

    private fun makeScaleValue(value: Node, type: TypeUse): Value {
        val json = value.findElement(Constructs.VALUE)
            ?: error(message = value.makeProblem(message = "у значения нет value").toLine())
        return values.makeValue(
            json,
            type,
            at = value,
        )
    }

    private fun isVariantObject(union: ContractSource, element: Node): Boolean =
        index.isVariantObject(index.getSource(union, element.getText(Constructs.REF)))

    // Объект из `definitions/` отдаёт варианту свои поля, другой тип — одно поле `value` (правило 4).
    private fun makeReferenceFields(union: ContractSource, element: Node): List<Field> {
        val ref = element.getText(Constructs.REF)
        val target = index.getSource(union, ref)
        return if (index.isVariantObject(target)) {
            fields.getFields(target)
        } else {
            listOf(
                Field(
                    name = Constructs.VALUE,
                    type = resolver.getDeclared(union, ref),
                    isRequired = true,
                ),
            )
        }
    }
}
```
  `<gen>/linking/DeclarationLinker.kt` — параметр конструктора:
```diff
     private val fields: FieldLinker,
-    private val values: ValueLinker,
+    private val variants: VariantLinker,
 ) {
```
  `makeEnum` заменить, функции `makeEntries` и `makeScaleValue` за ней удалить:
```kotlin
    private fun makeEnum(source: ContractSource): Declaration.EnumType = Declaration.EnumType(
        name = index.getName(source),
        entries = variants.makeEntries(source),
        valueType = resolver.findValueType(source),
    )
```
  в `makeUnion` — вызов; функции `makeVariants`, `isVariantObject` и `makeReferenceFields` за ней (до конца класса) удалить:
```diff
             variants = elements.flatMap { element ->
-                makeVariants(
+                variants.makeVariants(
                     union,
                     element,
                     shared,
                 )
             },
```
  `<gen>/linking/Linker.kt`:
```diff
             values = values,
         )
+        val variants = VariantLinker(
+            index = index,
+            resolver = resolver,
+            fields = fields,
+            values = values,
+        )
         val declarations = DeclarationLinker(
             index = index,
             graph = graph,
             resolver = resolver,
             fields = fields,
-            values = values,
+            variants = variants,
         )
```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 5. Коммит: «Варианты связывает VariantLinker»

### Задача 7: описание типа и поля в связывании
- Создать: `<gen>/linking/Documentation.kt` — документация типа или поля
- Создать: `<gen>/linking/DocumentationLinker.kt` — выбор узла с описанием
- Изменить: `<gen>/linking/Declaration.kt:3`, `Field.kt:12` — поле `documentation`
- Изменить: `<gen>/linking/DeclarationLinker.kt`, `FieldLinker.kt:13`, `Linker.kt` — заполняют его
- Изменить: `<genTest>/linking/LinkerSpec.kt:44`, `LinkerSpecData.kt:78` — случай

- [x] 1. Тест: описание у типа — из контракта, у поля — из свойства, у поля базовой модели — из неё. `LinkerSpec.kt`, последний случай `withGivens`:
```diff
             arg3 = Checked(value = makeGestureDeclarations(), problems = emptyList()),
         ),
+        case(
+            arg1 = "документация — у типа из контракта, у поля из свойства, у поля базовой модели из неё",
+            arg2 = makeDocumentedSources(),
+            arg3 = Checked(value = makeDocumentedDeclarations(), problems = emptyList()),
+        ),
     ) { _, sources, expected ->
```
  `LinkerSpecData.kt` — константы после `INTERACTION_TYPE`:
```kotlin
const val COMPONENT_DESCRIPTION = "Базовая модель"
const val TITLE_DESCRIPTION = "Заголовок"
const val CARD_DESCRIPTION = "Карточка"
const val WIDTH_DESCRIPTION = "Ширина карточки"
```
  и функции после `makeGestureOwnerSource`:
```kotlin
internal fun makeDocumentedSources(): List<ContractSource> {
    return listOf(
        makeSource(id = COMPONENT_REF, isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.BASE)
            put(key = Constructs.DESCRIPTION, value = COMPONENT_DESCRIPTION)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(
                    makeProp(name = TITLE_PROP) {
                        put(key = Constructs.TYPE, value = Constructs.STRING)
                        put(key = Constructs.DESCRIPTION, value = TITLE_DESCRIPTION)
                    },
                )
            }
        },
        makeSource(id = "$CARD_ENTITY/$CARD_TYPE", isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
            put(key = Constructs.EXTENDS, value = COMPONENT_REF)
            put(key = Constructs.DESCRIPTION, value = CARD_DESCRIPTION)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(
                    makeProp(name = WIDTH) {
                        put(key = Constructs.TYPE, value = Constructs.INTEGER)
                        put(key = Constructs.DESCRIPTION, value = WIDTH_DESCRIPTION)
                    },
                )
            }
        },
    )
}

internal fun makeDocumentedDeclarations(): List<Declaration> {
    val title = makeTitleField().copy(documentation = Documentation(description = TITLE_DESCRIPTION))
    val width = makeWeightField(name = WIDTH).copy(documentation = Documentation(description = WIDTH_DESCRIPTION))
    return listOf(
        Declaration.ObjectType(
            name = Name(entity = CARD_ENTITY, simple = CARD_TYPE),
            fields = listOf(title.copy(isOverride = true), width),
            parent = makeComponentName(),
            documentation = Documentation(description = CARD_DESCRIPTION),
        ),
        Declaration.BaseType(
            name = makeComponentName(),
            fields = listOf(title),
            documentation = Documentation(description = COMPONENT_DESCRIPTION),
        ),
    )
}
```
- [x] 2. Минимальный код. `<gen>/linking/Documentation.kt`:
```kotlin
package io.github.nakulov.uidesign.generator.linking

// Что контракт говорит о типе или поле: из этого вывод делает аннотации (format.md, «Типы в коде»). Без текста —
// типы и поля, которых в контрактах нет: `TextEvent`, поле `value` варианта.
internal data class Documentation(
    val description: String? = null,
)
```
  `<gen>/linking/DocumentationLinker.kt`:
```kotlin
package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

// Документация — из узла, который описывает тип или поле: контракта или свойства.
internal class DocumentationLinker {

    fun getDocumentation(node: Node): Documentation =
        Documentation(description = node.findString(Constructs.DESCRIPTION))

    fun getTypeDocumentation(source: ContractSource): Documentation = getDocumentation(source.root)
}
```
  `<gen>/linking/Declaration.kt` — в интерфейсе:
```diff
     val name: Name
+    val documentation: Documentation
```
  и параметром каждого из восьми классов — последним в `BaseType`, `OpenType`, `InteractionType`, `RoleType`, `NamedType`; перед первым nullable-полем (KT-CLASS-7) в `ObjectType` (перед `parent`), `EnumType` (перед `valueType`), `UnionType` (перед `shared`):
```kotlin
        override val documentation: Documentation = Documentation(),
```
  `<gen>/linking/Field.kt`:
```diff
     val isNarrowed: Boolean = false,
+    val documentation: Documentation = Documentation(),
     val default: Value? = null,
```
  `<gen>/linking/FieldLinker.kt`:
```diff
     private val values: ValueLinker,
+    private val documentation: DocumentationLinker,
 ) {
```
```diff
             notLessThan = prop.findString(Constructs.NOT_LESS_THAN),
+            documentation = documentation.getDocumentation(prop),
         )
```
  `<gen>/linking/DeclarationLinker.kt` — конструктор, `findDeclaration`, `makeOpen`, `findObject`, `makeEnum`, `makeUnion`:
```diff
     private val variants: VariantLinker,
+    private val documentation: DocumentationLinker,
 ) {
```
```diff
-            Constructs.BASE -> Declaration.BaseType(name = name, fields = fields.getOwnFields(source))
+            Constructs.BASE -> Declaration.BaseType(
+                name = name,
+                fields = fields.getOwnFields(source),
+                documentation = documentation.getTypeDocumentation(source),
+            )
```
```diff
                 isCustom = root.isFlag(Constructs.CUSTOM),
+                documentation = documentation.getTypeDocumentation(source),
             )
```
```diff
                 kind = kind,
                 bounds = fields.makeBounds(root),
+                documentation = documentation.getTypeDocumentation(source),
             )
```
```diff
         fields = getOpenFields(open),
+        documentation = documentation.getTypeDocumentation(open),
     )
```
```diff
                 bound = graph.findBound(source),
+                documentation = documentation.getTypeDocumentation(source),
             )
```
```diff
         valueType = resolver.findValueType(source),
+        documentation = documentation.getTypeDocumentation(source),
     )
```
```diff
             shared = shared,
+            documentation = documentation.getTypeDocumentation(union),
         )
```
  `<gen>/linking/Linker.kt`:
```diff
         val values = ValueLinker(index, resolver)
+        val documentation = DocumentationLinker()
         val fields = FieldLinker(
             index = index,
             graph = graph,
             resolver = resolver,
             values = values,
+            documentation = documentation,
         )
```
```diff
             variants = variants,
+            documentation = documentation,
         )
```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 5. Коммит — тест и код вместе: «Связывание берёт описание типа и поля из контракта»

### Задача 8: `@Documentation` у класса и поля
- Создать: `<doc>/Documentation.kt` — аннотация
- Создать: `<gen>/emitting/DocumentationAnnotations.kt` — вывод аннотаций
- Изменить: `<gen>/emitting/KotlinNames.kt:6`, `FieldCode.kt:18`, `KotlinOutput.kt:26` — имя аннотации, поле, тип
- Изменить: `docs/project/contracts/format.md:633` — «Типы в коде»
- Изменить командой: `kotlin/models/api/android/models.api`, `kotlin/models/api/desktop/models.api`
- Изменить: `<genTest>/emitting/KotlinOutputSpec.kt:104`, `KotlinOutputSpecData.kt:402` — случай

- [x] 1. Падающий тест: аннотация у класса и поля, `$` и `"""` в тексте. `KotlinOutputSpec.kt`, перед случаем «файлы — по пути, не по порядку описаний»:
```kotlin
        case(
            arg1 = "документация — аннотация типа и поля, текст в ней совпадает с исходным",
            arg2 = listOf(makeNoteDeclaration()),
            arg3 = listOf(makeEntryFile(), makeNoteFile()),
        ),
```
  `KotlinOutputSpecData.kt` — импорт `io.github.nakulov.uidesign.generator.linking.Documentation` после `linking.Declaration`; константы перед `ENTRY_TEXT`:
```kotlin
const val NOTE_DESCRIPTION = "Заметка за ${'$'}5 в \"\"\"кавычках\"\"\""
const val NOTE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.note

import io.github.nakulov.uidesign.runtime.documentation.Documentation
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Documentation(description = "Заметка за ${'$'}{'${'$'}'}5 в \"\"\"кавычках\"\"\"")
@Serializable
public data class Note(
    @Documentation(description = "Текст заметки")
    @SerialName("title")
    public val title: String,
)
"""
```
  функции перед `makeEntryFile`:
```kotlin
internal fun makeNoteDeclaration(): Declaration {
    return Declaration.ObjectType(
        name = Name(entity = "components/note", simple = "Note"),
        fields = listOf(
            Field(
                name = "title",
                type = TypeUse.Primitive(kind = Constructs.STRING),
                isRequired = true,
                documentation = Documentation(description = "Текст заметки"),
            ),
        ),
        documentation = Documentation(description = NOTE_DESCRIPTION),
    )
}

internal fun makeNoteFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/components/note/Note.kt", text = NOTE_TEXT)
}
```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — падает случай «вывод: документация — …»: `AssertionFailedError`, в выводе `Note.kt` нет `@Documentation`
- [x] 3. Минимальный код. `<doc>/Documentation.kt`:
```kotlin
package io.github.nakulov.uidesign.runtime.documentation

/**
 * Документация модели из её контракта (docs/project/contracts/format.md, «Типы в коде»). Сохраняется в jar: её видно в
 * исходниках модели и читает процессор.
 *
 * @property description назначение типа, поля, варианта или значения перечисления.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.PROPERTY)
annotation class Documentation(
    val description: String,
)
```
  `<gen>/emitting/DocumentationAnnotations.kt`:
```kotlin
package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.AnnotationSpec
import io.github.nakulov.uidesign.generator.linking.Documentation

private const val DOCUMENTATION_CLASS = "Documentation"
private const val DESCRIPTION_FORMAT = "description·=·%S"

// Документация контракта в выводе — аннотации пакета `runtime.documentation` (format.md, «Типы в коде»); `$` в тексте
// экранирует `%S`.
internal class DocumentationAnnotations(
    private val names: KotlinNames,
) {

    fun getAnnotations(documentation: Documentation): List<AnnotationSpec> = listOfNotNull(
        documentation.description
            ?.let { description -> getDocumentation(description) },
    )

    private fun getDocumentation(description: String): AnnotationSpec =
        AnnotationSpec.builder(names.getDocumentationClass(DOCUMENTATION_CLASS))
            .addMember(DESCRIPTION_FORMAT, description)
            .build()
}
```
  `<gen>/emitting/KotlinNames.kt`:
```diff
 private const val JSON_RUNTIME = "json"
+private const val DOCUMENTATION_RUNTIME = "documentation"
```
```diff
-// формата JSON — в `<база>.runtime.json`; свой сериализатор типа — объект `<Тип>Serializer` рядом с типом.
+// формата JSON — в `<база>.runtime.json`, аннотации документации — в `<база>.runtime.documentation`; свой сериализатор
+// типа — объект `<Тип>Serializer` рядом с типом.
```
```diff
     private val jsonPackage = "$runtimePackage.$JSON_RUNTIME"
+    private val documentationPackage = "$runtimePackage.$DOCUMENTATION_RUNTIME"
```
```diff
     fun getJsonClass(simple: String): ClassName = ClassName(jsonPackage, simple)
 
+    fun getDocumentationClass(simple: String): ClassName = ClassName(documentationPackage, simple)
+
```
  `<gen>/emitting/FieldCode.kt`:
```diff
     private val annotations: SerialAnnotations,
+    private val documentation: DocumentationAnnotations,
 ) {
```
```diff
         val builder = PropertySpec.builder(field.name, types.getFieldType(field))
+            .addAnnotations(documentation.getAnnotations(field.documentation))
```
  `<gen>/emitting/KotlinOutput.kt`:
```diff
+    private val documentation = DocumentationAnnotations(names)
     private val fields = FieldCode(
-        types,
-        values,
-        annotations,
+        types = types,
+        values = values,
+        annotations = annotations,
+        documentation = documentation,
     )
```
  функцию `getTypes` с её комментарием заменить:
```kotlin
    // Рядом с типом — его сериализатор формата; документация — только у типа, первой из аннотаций.
    private fun getTypes(declaration: Declaration): List<TypeSpec> {
        val builder = getType(declaration).toBuilder()
        builder.annotations
            .addAll(index = 0, elements = documentation.getAnnotations(declaration.documentation))
        return listOfNotNull(builder.build(), findSerializer(declaration))
    }

    private fun getType(declaration: Declaration): TypeSpec = when (declaration) {
        is Declaration.ObjectType -> objects.getType(declaration)
        is Declaration.BaseType -> bases.getType(declaration)
        is Declaration.EnumType -> enums.getType(declaration)
        is Declaration.UnionType -> unions.getType(declaration)
        is Declaration.OpenType -> opens.getType(declaration)
        is Declaration.InteractionType -> interactions.getType(declaration)
        is Declaration.RoleType -> roles.getType(declaration)
        is Declaration.NamedType -> named.getType(declaration)
    }

    // Сериализатор формата — у `oneOf` (кроме открытого), `base` и роли.
    private fun findSerializer(declaration: Declaration): TypeSpec? = when (declaration) {
        is Declaration.BaseType -> serializers.getBase(declaration)

        is Declaration.UnionType -> serializers.getUnion(declaration)

        is Declaration.RoleType -> serializers.getRole(declaration)

        is Declaration.ObjectType,
        is Declaration.EnumType,
        is Declaration.OpenType,
        is Declaration.InteractionType,
        is Declaration.NamedType,
        -> null
    }
```
  `docs/project/contracts/format.md`, «Типы в коде», перед абзацем «Открытый `oneOf` … становится интерфейсом»:
```markdown
Описания контракта переходят в аннотации модели из `runtime.documentation`: у класса и поля —
`@Documentation(description = …)` с их `description`, у поля базовой модели — с описанием из неё. У типов и полей,
которых в контрактах нет, аннотации нет: набор событий (`TextEvent`), взаимодействие, поле `value` варианта.
```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, в обоих `models.api` появился `annotation class …/runtime/documentation/Documentation` с `description ()`; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`; `python3 tools/validate.py` — `Ошибок нет`
- [x] 6. Коммит — тест, код и эталоны ABI вместе: «Классы и поля моделей несут описание контракта»

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `pytest` — `Required test coverage of 95.0% reached`
- [x] Запустить `grep -q '@Documentation' kotlin/models/build/generated/contracts/commonMain/io/github/nakulov/uidesign/components/text/Text.kt` — код выхода 0
- [x] Что даёт этот PR — проверено: у `Text` и его полей стоят описания из контракта
- [x] Крайние случаи обработаны: `$` и `"""` в описании; поле базовой модели; тип без контракта — без аннотации
- [x] Документация: `docs/project/contracts/format.md` обновлён

## PR 4: варианты и значения перечислений несут описание контракта
**Объём:** `linking/` — источник описания варианта, `emitting/` — аннотация варианта и значения, тесты, `format.md`; ≈ 17 файлов

### Задача 9: описание варианта в связывании
- Изменить: `<gen>/linking/Variant.kt:3` — поле `documentation`
- Изменить: `<gen>/linking/Documentation.kt`, `DocumentationLinker.kt` — источник описания варианта
- Изменить: `<gen>/linking/VariantLinker.kt`, `DeclarationLinker.kt`, `Linker.kt` — заполняют его
- Изменить: `<gen>/linking/Declaration.kt:36`, `<gen>/emitting/OpenEmitter.kt:17` — варианты открытого `oneOf` — `Variant.Empty`
- Изменить: `<genTest>/linking/LinkerSpec.kt:56`, `LinkerSpecData.kt`, `<genTest>/emitting/KotlinOutputSpecData.kt`, `SamplesSpecOutputSpecData.kt:79` — случаи и новый тип вариантов

- [x] 1. Тест: описание значения, варианта со своим объектом, примитива, общего объекта, открытого `oneOf`; нет описания — остановка с местом. `LinkerSpec.kt`, в конце спеки — два однотипных случая одним набором (KT-KIT-7):
```diff
-    shouldThrowWithMessageTest<IllegalStateException>(message = NO_VALUE_MESSAGE) {
-        Linker().makeDeclarations(makeValuelessSources())
-    }
+    withGivens(
+        nameFn = { case -> "остановка: ${case.arg1}" },
+        case(arg1 = NO_VALUE_MESSAGE, arg2 = makeValuelessSources()),
+        case(arg1 = NO_DESCRIPTION_MESSAGE, arg2 = makeUndescribedSources()),
+    ) { message, sources ->
+        shouldThrowWithMessageTest<IllegalStateException>(message = message) {
+            Linker().makeDeclarations(sources)
+        }
+    }
 })
```
  `LinkerSpecData.kt` — константы после `WIDTH_DESCRIPTION`:
```kotlin
const val ZERO_DESCRIPTION = "Без отступа"
const val PLAIN_DESCRIPTION = "Оформление без состояний"
const val VARIANT_DESCRIPTION = "Назначение варианта"
const val NO_DESCRIPTION_MESSAGE = "contracts/core/h/H.json, oneOf[0].description: нет строки"
```
  `makeSpacingSources` и новая функция сразу после неё:
```diff
             putJsonArray(key = Constructs.VALUES) {
-                add(
-                    buildJsonObject {
-                        put(key = Constructs.NAME, value = ZERO_ENTRY)
-                        put(key = Constructs.VALUE, value = 0)
-                    },
-                )
+                add(makeZeroValue())
                 add(
```
```kotlin
private fun makeZeroValue(): JsonObject {
    return buildJsonObject {
        put(key = Constructs.NAME, value = ZERO_ENTRY)
        put(key = Constructs.DESCRIPTION, value = ZERO_DESCRIPTION)
        put(key = Constructs.VALUE, value = 0)
    }
}
```
  `makeSpacingDeclarations`:
```diff
-                Variant.Empty(name = ZERO_ENTRY, value = makeIntegerLiteral(number = 0)),
+                Variant.Empty(
+                    name = ZERO_ENTRY,
+                    value = makeIntegerLiteral(number = 0),
+                    documentation = Documentation(description = ZERO_DESCRIPTION),
+                ),
```
  `makeComponentSources`, `makeAppearanceSource`, `makeAppearanceDeclaration`:
```diff
         makeSource(id = "$APPEARANCE_ENTITY/$APPEARANCE_PLAIN_TYPE") {
             put(key = Constructs.TYPE, value = Constructs.OBJECT)
+            put(key = Constructs.DESCRIPTION, value = PLAIN_DESCRIPTION)
```
```diff
                     put(key = Constructs.NAME, value = FILL_VARIANT)
                     put(key = Constructs.TYPE, value = Constructs.COLOR)
+                    put(key = Constructs.DESCRIPTION, value = VARIANT_DESCRIPTION)
```
```diff
-            Variant.Data(name = PLAIN, fields = listOf(clip)),
-            Variant.Data(name = FILL_VARIANT, fields = listOf(fill), isValue = true),
+            Variant.Data(
+                name = PLAIN,
+                fields = listOf(clip),
+                documentation = Documentation(description = PLAIN_DESCRIPTION),
+            ),
+            makeDescribedVariant(name = FILL_VARIANT, field = fill).copy(isValue = true),
```
  `makeSkippedDeclarations`, `makeReleasedIntegerElement` и новые функции после неё:
```diff
-            variants = listOf(Variant.Data(name = KEPT, fields = listOf(integer), isValue = true)),
+            variants = listOf(makeDescribedVariant(name = KEPT, field = integer).copy(isValue = true)),
```
```diff
         put(key = Constructs.TYPE, value = Constructs.INTEGER)
+        put(key = Constructs.DESCRIPTION, value = VARIANT_DESCRIPTION)
         put(key = Constructs.RELEASE_VERSIONS, element = makeAndroidStatus(RELEASED))
```
```kotlin
private fun makeDescribedElement(ref: String, name: String): JsonObject {
    return buildJsonObject {
        put(key = Constructs.REF, value = ref)
        put(key = Constructs.NAME, value = name)
        put(key = Constructs.DESCRIPTION, value = VARIANT_DESCRIPTION)
    }
}

private fun makeDescribedVariant(name: String, field: Field): Variant.Data {
    return Variant.Data(
        name = name,
        fields = listOf(field),
        documentation = Documentation(description = VARIANT_DESCRIPTION),
    )
}

private fun makeDescribedEntry(name: String): Variant.Empty {
    return Variant.Empty(name = name, documentation = Documentation(description = VARIANT_DESCRIPTION))
}
```
  после `makeValuelessSources`:
```kotlin
internal fun makeUndescribedSources(): List<ContractSource> {
    return listOf(
        makeSource(id = "core/h/H", isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.ONE_OF)
            putJsonArray(key = Constructs.ONE_OF) {
                add(
                    buildJsonObject {
                        put(key = Constructs.NAME, value = KEPT)
                        put(key = Constructs.TYPE, value = Constructs.INTEGER)
                    },
                )
            }
        },
    )
}
```
  `makeToneSources`:
```diff
         makeSideSource(id = "$TONE_ENTITY/$LEFT_TYPE") {
-            add(makeElement(ref = SIZE_TYPE, name = SIZE))
-            add(buildJsonObject { put(key = Constructs.REF, value = ALPHA_TYPE) })
+            add(makeDescribedElement(ref = SIZE_TYPE, name = SIZE))
+            add(
+                buildJsonObject {
+                    put(key = Constructs.REF, value = ALPHA_TYPE)
+                    put(key = Constructs.DESCRIPTION, value = VARIANT_DESCRIPTION)
+                },
+            )
             add(makeElement(ref = BORDER_TYPE, name = BORDER))
-            add(makeElement(ref = OFFSET_TYPE, name = OFFSET))
+            add(makeDescribedElement(ref = OFFSET_TYPE, name = OFFSET))
         },
         makeSideSource(id = "$TONE_ENTITY/$RIGHT_TYPE") {
-            add(makeElement(ref = SIZE_TYPE, name = SIZE))
-            add(makeElement(ref = OFFSET_TYPE, name = OFFSET))
+            add(makeDescribedElement(ref = SIZE_TYPE, name = SIZE))
+            add(makeDescribedElement(ref = OFFSET_TYPE, name = OFFSET))
         },
```
  `makeToneDeclarations` (`RIGHT_TYPE`) и `makeLeftDeclaration`:
```diff
-                Variant.Data(name = SIZE, fields = listOf(makeWeightField(name = WIDTH))),
-                Variant.Data(name = OFFSET, fields = listOf(makeWeightField(name = WEIGHT))),
+                makeDescribedVariant(name = SIZE, field = makeWeightField(name = WIDTH)),
+                makeDescribedVariant(name = OFFSET, field = makeWeightField(name = WEIGHT)),
```
```diff
-            Variant.Data(name = SIZE, fields = listOf(makeWeightField(name = WIDTH))),
-            Variant.Data(name = "alpha", fields = listOf(alpha), isValue = true),
+            makeDescribedVariant(name = SIZE, field = makeWeightField(name = WIDTH)),
+            makeDescribedVariant(name = "alpha", field = alpha).copy(isValue = true),
             Variant.Data(name = BORDER, fields = listOf(makeWeightField(name = WEIGHT))),
-            Variant.Data(name = OFFSET, fields = listOf(makeWeightField(name = WEIGHT))),
+            makeDescribedVariant(name = OFFSET, field = makeWeightField(name = WEIGHT)),
```
  `makeGestureSources` и `makeGestureDeclarations`:
```diff
-                add(makeElement(ref = GESTURE_DATA_TYPE, name = TAP))
-                add(makeElement(ref = GESTURE_DATA_TYPE, name = HOLD))
+                add(makeDescribedElement(ref = GESTURE_DATA_TYPE, name = TAP))
+                add(makeDescribedElement(ref = GESTURE_DATA_TYPE, name = HOLD))
```
```diff
-            variants = listOf(TAP, HOLD),
+            variants = listOf(makeDescribedEntry(name = TAP), makeDescribedEntry(name = HOLD)),
```
  `KotlinOutputSpecData.kt`, `makeGestureDeclaration`, и `SamplesSpecOutputSpecData.kt`, `makeSampleDeclarations`:
```diff
-        variants = listOf(TAP, HOLD),
+        variants = listOf(Variant.Empty(name = TAP), Variant.Empty(name = HOLD)),
```
```diff
-            variants = listOf(TAP),
+            variants = listOf(Variant.Empty(name = TAP)),
```
- [x] 2. Минимальный код. `<gen>/linking/Variant.kt`:
```diff
     val name: String
+    val documentation: Documentation
```
```diff
         override val name: String,
+        override val documentation: Documentation = Documentation(),
         val value: Value? = null,
```
```diff
         val isValue: Boolean = false,
+        override val documentation: Documentation = Documentation(),
     ) : Variant
```
  `<gen>/linking/Documentation.kt` — комментарий:
```diff
-// Что контракт говорит о типе или поле: из этого вывод делает аннотации (format.md, «Типы в коде»). Без текста —
-// типы и поля, которых в контрактах нет: `TextEvent`, поле `value` варианта.
+// Что контракт говорит о типе, поле или варианте: из этого вывод делает аннотации (format.md, «Типы в коде»). Без
+// текста — то, чего в контрактах нет: `TextEvent` и его варианты, поле `value` варианта.
```
  `<gen>/linking/DocumentationLinker.kt` целиком:
```kotlin
package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

// Документация — из узла, который описывает тип, поле или вариант: контракта, свойства, значения, элемента `oneOf`.
internal class DocumentationLinker(
    private val index: ContractIndex,
    private val graph: ContractGraph,
) {

    fun getDocumentation(node: Node): Documentation =
        Documentation(description = node.findString(Constructs.DESCRIPTION))

    fun getTypeDocumentation(source: ContractSource): Documentation = getDocumentation(source.root)

    // Вариант со своим объектом описывает объект, остальные — элемент (format.md, «Композиция типов», правило 9): без
    // `description` у такого элемента — остановка с его местом.
    fun getVariantDocumentation(union: ContractSource, element: Node): Documentation {
        val own = findOwnObject(union, element)
        val description = element.findString(Constructs.DESCRIPTION)
        return if (own == null || description != null) {
            Documentation(description = element.getText(Constructs.DESCRIPTION))
        } else {
            getDocumentation(own.root)
        }
    }

    private fun findOwnObject(union: ContractSource, element: Node): ContractSource? =
        element.findString(Constructs.REF)
            ?.let { ref -> index.getSource(union, ref) }
            ?.takeIf { target -> index.isVariantObject(target) && graph.getPlacement(target) is Placement.AsVariant }
}
```
  `<gen>/linking/VariantLinker.kt`:
```diff
     private val values: ValueLinker,
+    private val documentation: DocumentationLinker,
 ) {
```
```diff
                     value = valueType?.let { type -> makeScaleValue(value, type) },
+                    documentation = documentation.getDocumentation(value),
                 )
```
```diff
                 isValue = kind != null || !isVariantObject(union, element),
+                documentation = documentation.getVariantDocumentation(union, element),
             ),
```
  `<gen>/linking/Linker.kt`:
```diff
-        val documentation = DocumentationLinker()
+        val documentation = DocumentationLinker(index, graph)
```
```diff
         val variants = VariantLinker(
             index = index,
             resolver = resolver,
             fields = fields,
             values = values,
+            documentation = documentation,
         )
```
  `<gen>/linking/Declaration.kt`, `OpenType`:
```diff
-    // Открытый `oneOf` (format.md, «Композиция типов», правило 8): имена вариантов и общие поля объекта элементов.
+    // Открытый `oneOf` (format.md, «Композиция типов», правило 8): варианты без данных и общие поля объекта элементов.
     data class OpenType(
         override val name: Name,
-        val variants: List<String>,
+        val variants: List<Variant.Empty>,
```
  `<gen>/linking/DeclarationLinker.kt`, `makeOpen`:
```diff
-            .map { element -> index.getVariantName(open, element) },
+            .map { element ->
+                Variant.Empty(
+                    name = index.getVariantName(open, element),
+                    documentation = documentation.getVariantDocumentation(open, element),
+                )
+            },
```
  `<gen>/emitting/OpenEmitter.kt`:
```diff
-            val type = TypeSpec.interfaceBuilder(KotlinNames.toPascal(variant))
+            val type = TypeSpec.interfaceBuilder(KotlinNames.toPascal(variant.name))
```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 5. Коммит — тест и код вместе: «Связывание берёт описание варианта из объекта или элемента oneOf»

### Задача 10: `@Documentation` у варианта и значения
- Изменить: `<gen>/emitting/EnumEmitter.kt:13`, `UnionEmitter.kt:19`, `OpenEmitter.kt:9`, `KotlinOutput.kt` — аннотация варианта и значения
- Изменить: `docs/project/contracts/format.md` — «Типы в коде»
- Изменить: `<genTest>/emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt` — случай

- [x] 1. Падающий тест: вариант `oneOf`, вариант открытого `oneOf`, значение перечисления. `KotlinOutputSpec.kt`, после случая «документация — …»:
```kotlin
        case(
            arg1 = "описание — аннотация варианта oneOf, варианта открытого oneOf и значения перечисления",
            arg2 = listOf(makeShapeDeclaration(), makeSignalDeclaration(), makeSideDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeShapeFile(),
                makeShapeSerializerFile(),
                makeSideFile(),
                makeSignalFile(),
            ),
        ),
```
  `KotlinOutputSpecData.kt` — константы после `NOTE_TEXT`:
```kotlin
const val SHAPE_ENTITY = "core/shape"
const val ROUND_VARIANT = "round"
const val ROUND_DESCRIPTION = "Без углов"
const val SHAPE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.shape

import io.github.nakulov.uidesign.runtime.documentation.Documentation
import kotlinx.serialization.Serializable

@Serializable(with = ShapeSerializer::class)
public sealed interface Shape {
    @Documentation(description = "Без углов")
    public data object Round : Shape
}
"""
const val SHAPE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.shape

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant

public object ShapeSerializer : OneOfSerializer<Shape>(
    serialName = "core/shape/Shape",
    variants = listOf(
        OneOfVariant.Empty(name = "round", value = Shape.Round),
    ),
)
"""
const val SIDE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.shape

import io.github.nakulov.uidesign.runtime.documentation.Documentation
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class Side {
    @Documentation(description = "Без углов")
    @SerialName("round")
    Round,
}
"""
const val SIGNAL_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.shape

import io.github.nakulov.uidesign.runtime.documentation.Documentation

public interface Signal {
    @Documentation(description = "Без углов")
    public interface Round : Signal
}
"""
```
  функции перед `makeEntryFile`:
```kotlin
internal fun makeShapeDeclaration(): Declaration {
    return Declaration.UnionType(
        name = Name(entity = SHAPE_ENTITY, simple = "Shape"),
        variants = listOf(makeRoundEntry()),
    )
}

internal fun makeSideDeclaration(): Declaration {
    return Declaration.EnumType(
        name = Name(entity = SHAPE_ENTITY, simple = "Side"),
        entries = listOf(makeRoundEntry()),
    )
}

internal fun makeSignalDeclaration(): Declaration {
    return Declaration.OpenType(
        name = Name(entity = SHAPE_ENTITY, simple = "Signal"),
        variants = listOf(makeRoundEntry()),
        fields = emptyList(),
    )
}

private fun makeRoundEntry(): Variant.Empty {
    return Variant.Empty(name = ROUND_VARIANT, documentation = Documentation(description = ROUND_DESCRIPTION))
}

internal fun makeShapeFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/shape/Shape.kt", text = SHAPE_TEXT)
}

internal fun makeShapeSerializerFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/shape/ShapeSerializer.kt", text = SHAPE_SERIALIZER_TEXT)
}

internal fun makeSideFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/shape/Side.kt", text = SIDE_TEXT)
}

internal fun makeSignalFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/shape/Signal.kt", text = SIGNAL_TEXT)
}
```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — `17 tests completed, 1 failed`: `AssertionFailedError`, в выводе `Shape.kt`, `Side.kt` и `Signal.kt` нет `@Documentation`
- [x] 3. Минимальный код. `<gen>/emitting/EnumEmitter.kt`:
```diff
     private val annotations: SerialAnnotations,
+    private val documentation: DocumentationAnnotations,
 ) {
```
```diff
         val constant = TypeSpec.anonymousClassBuilder()
+            .addAnnotations(documentation.getAnnotations(entry.documentation))
             .addAnnotation(annotations.getSerialName(entry.name))
```
  `<gen>/emitting/UnionEmitter.kt`:
```diff
     private val annotations: SerialAnnotations,
+    private val documentation: DocumentationAnnotations,
 ) {
```
```diff
+        builder.addAnnotations(documentation.getAnnotations(variant.documentation))
         // Вариант-объект пишет сериализатор класса; у варианта-значения класс — только контейнер `value`.
```
  `<gen>/emitting/OpenEmitter.kt`:
```diff
     private val fields: FieldCode,
+    private val documentation: DocumentationAnnotations,
 ) {
```
```diff
             val type = TypeSpec.interfaceBuilder(KotlinNames.toPascal(variant.name))
+                .addAnnotations(documentation.getAnnotations(variant.documentation))
                 .addSuperinterface(open)
```
  `<gen>/emitting/KotlinOutput.kt`:
```diff
     private val enums = EnumEmitter(
-        types,
-        values,
-        annotations,
+        types = types,
+        values = values,
+        annotations = annotations,
+        documentation = documentation,
     )
```
```diff
         requires = requires,
         annotations = annotations,
+        documentation = documentation,
+    )
+    private val opens = OpenEmitter(
+        names,
+        fields,
+        documentation,
     )
-    private val opens = OpenEmitter(names, fields)
```
  `docs/project/contracts/format.md`, «Типы в коде» — абзац об аннотациях заменить:
```markdown
Описания контракта переходят в аннотации модели из `runtime.documentation`: у класса, поля, варианта и значения
перечисления — `@Documentation(description = …)` с их `description`, у поля базовой модели — с описанием из неё. Вариант
со своим объектом описывает объект, остальные — элемент `oneOf` ([Композиция типов](#композиция-типов), правило 9). У
типов и полей, которых в контрактах нет, аннотации нет: набор событий (`TextEvent`) и его варианты, взаимодействие, поле
`value` варианта.
```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`; `python3 tools/validate.py` — `Ошибок нет`
- [x] 6. Коммит — тест и код вместе: «Варианты и значения перечислений несут описание контракта»

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `pytest` — `Required test coverage of 95.0% reached`
- [x] Запустить `grep -q 'description = "Нажатие"' kotlin/models/build/generated/contracts/commonMain/io/github/nakulov/uidesign/core/event/Event.kt` — код выхода 0
- [x] Что даёт этот PR — проверено: у `Event.Click` стоит «Нажатие»
- [x] Крайние случаи обработаны: вариант со своим объектом; общий объект; примитив; `inline`; нет описания — остановка с файлом и местом
- [x] Документация: `docs/project/contracts/format.md` обновлён

## PR 5: классы моделей несут поведение из README
**Объём:** `reading/`, `files/` — README сущностей, `linking/`, `emitting/` — `behavior`, `Documentation.kt`, ABI, тесты, `format.md`; ≈ 20 файлов

### Задача 11: раздел «Поведение» из текста README
- Создать: `<gen>/reading/BehaviorSection.kt` — раздел «Поведение»
- Создать: `<genTest>/reading/BehaviorSectionSpec.kt`, `BehaviorSectionSpecData.kt` — случаи раздела

- [x] 1. Тест: раздел с подразделом, последний раздел, раздела нет, раздел пуст. `BehaviorSectionSpec.kt`:
```kotlin
package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class BehaviorSectionSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "README: ${case.arg1}" },
        case(
            arg1 = "раздел с подразделом — до следующего раздела, без пустых строк по краям",
            arg2 = FULL_README,
            arg3 = BEHAVIOR_TEXT,
        ),
        case(
            arg1 = "раздел последний — до конца файла",
            arg2 = LAST_README,
            arg3 = "Текст.",
        ),
        case(
            arg1 = "раздела нет",
            arg2 = "# Sample\n\n## Почему так\n\nТекст.\n",
            arg3 = null,
        ),
        case(
            arg1 = "раздел пуст",
            arg2 = "# Sample\n\n## Поведение\n\n## Почему так\n\nТекст.\n",
            arg3 = null,
        ),
    ) { _, readme, expected ->
        shouldReturnTest(expected) {
            BehaviorSection().findText(readme)
        }
    }
})
```
  `BehaviorSectionSpecData.kt`:
```kotlin
package io.github.nakulov.uidesign.generator.reading

const val BEHAVIOR_TEXT = """### Состояния

- Нажатое — пока палец на компоненте.

Остальное — `default`."""
const val FULL_README = """# Sample

## Когда использовать

- Всегда.

## Поведение

$BEHAVIOR_TEXT

## Почему так

Текст.
"""
const val LAST_README = """# Sample

## Поведение

Текст.
"""
```
- [x] 2. Минимальный код. `<gen>/reading/BehaviorSection.kt`:
```kotlin
package io.github.nakulov.uidesign.generator.reading

private const val HEADING = "## Поведение"
private const val HEADING_PREFIX = "## "
private const val LINE_BREAK = "\n"

// Раздел «Поведение» README сущности (docs/project/contracts/files.md): текст до следующего раздела вместе с
// подразделами `###`; null — раздела нет или он пуст.
internal class BehaviorSection {

    fun findText(readme: String): String? = readme.lines()
        .dropWhile { line -> line.trimEnd() != HEADING }
        .drop(n = 1)
        .takeWhile { line -> !line.startsWith(HEADING_PREFIX) }
        .dropWhile { line -> line.isBlank() }
        .dropLastWhile { line -> line.isBlank() }
        .takeIf { lines -> lines.isNotEmpty() }
        ?.joinToString(separator = LINE_BREAK)
}
```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*BehaviorSectionSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 5. Коммит — тест и код вместе: «Генератор достаёт раздел «Поведение» из README»

### Задача 12: README сущностей в чтении контрактов
- Изменить: `<gen>/files/GeneratorFiles.kt:6`, `DiskFiles.kt:21` — README среди файлов контрактов
- Изменить: `<gen>/reading/ContractSource.kt:6`, `ContractReader.kt:20` — `behavior` у главного контракта
- Изменить: `<genTest>/files/DiskFilesSpec.kt:16`, `DiskFilesSpecData.kt:8`, `kotlin/generator/src/test/fixtures/input/contracts/core/sample/README.md` — README читается
- Изменить: `<genTest>/reading/ContractReaderSpecData.kt:30` — `behavior` только у главного контракта

- [x] 1. Падающий тест: README лежит среди прочитанных файлов. Файл `kotlin/generator/src/test/fixtures/input/contracts/core/sample/README.md` целиком:
```markdown
# Sample
```
  `DiskFilesSpec.kt` и `DiskFilesSpecData.kt`:
```diff
-        options = TestOptions(name = "папка контрактов: все файлы JSON, пути от неё, по порядку"),
+        options = TestOptions(name = "папка контрактов: файлы JSON и README, пути от неё, по порядку"),
```
```diff
     return listOf(
+        TextFile(path = "core/sample/README.md", text = "# Sample\n"),
         TextFile(path = "core/sample/Sample.json", text = FIXTURE_TEXT),
```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*DiskFilesSpec*'` — `5 tests completed, 1 failed`: случай «папка контрактов: файлы JSON и README…», `AssertionFailedError` — в списке нет `core/sample/README.md`
- [x] 3. Минимальный код чтения файлов. `<gen>/files/GeneratorFiles.kt`:
```diff
         const val VALUES_SUFFIX = ".values.json"
+        const val README = "README.md"
     }
 
+    // Файлы JSON папки контрактов и README сущностей: из них генератор берёт раздел «Поведение».
     fun readContracts(): List<TextFile>
```
  `<gen>/files/DiskFiles.kt`:
```diff
 import kotlin.io.path.isRegularFile
+import kotlin.io.path.name
 import kotlin.io.path.readText
```
```diff
-    override fun readContracts(): List<TextFile> = readJson(contracts)
+    override fun readContracts(): List<TextFile> = readFiles(contracts) { path ->
+        path.extension == JSON || path.name == GeneratorFiles.README
+    }
```
```diff
-    override fun readThemes(): List<TextFile> = readJson(themes)
-        .filter { file ->
-            file.path
-                .endsWith(GeneratorFiles.VALUES_SUFFIX)
-        }
+    override fun readThemes(): List<TextFile> = readFiles(themes) { path ->
+        path.name
+            .endsWith(GeneratorFiles.VALUES_SUFFIX)
+    }
```
  функцию `readJson` заменить:
```kotlin
    private fun readFiles(root: Path, filePredicate: (Path) -> Boolean): List<TextFile> = Files.walk(root)
        .use { paths ->
            paths.filter { path -> path.isRegularFile() && filePredicate(path) }
                .toList()
                .map { path ->
                    TextFile(
                        path = root.relativize(path)
                            .invariantSeparatorsPathString,
                        text = path.readText(),
                    )
                }
                .sortedBy { file -> file.path }
        }
```
- [x] 4. Тест и код «Поведения» у главного контракта (у определения его нет). `ContractReaderSpecData.kt`, `makeReaderFiles` и `makeReaderSources`:
```diff
-        TextFile(path = "foundation/spacing/README.md", text = "# Spacing"),
+        TextFile(path = "foundation/spacing/README.md", text = FULL_README),
```
```diff
         isPublic = true,
+        behavior = BEHAVIOR_TEXT,
     )
     val kind = ContractSource(
```
  `<gen>/reading/ContractSource.kt`:
```diff
-// Прочитанный контракт: идентификатор `<слой>/<сущность>/<Имя>` — как у ссылок формата.
+// Прочитанный контракт: идентификатор `<слой>/<сущность>/<Имя>` — как у ссылок формата; `behavior` — раздел «Поведение»
+// README сущности, только у главного контракта.
 internal data class ContractSource(
     val id: String,
     val root: Node,
     val isPublic: Boolean,
+    val behavior: String? = null,
 ) {
```
  `<gen>/reading/ContractReader.kt`:
```diff
+import io.github.nakulov.uidesign.generator.files.GeneratorFiles
 import io.github.nakulov.uidesign.generator.files.TextFile
```
```diff
-// (docs/project/contracts/files.md). Неизвестное поле, вид, тип или статус — ошибка с местом, а не пропуск.
+// (docs/project/contracts/files.md); из README сущности — «Поведение» главного контракта. Неизвестное поле, вид, тип
+// или статус — ошибка с местом, а не пропуск.
 internal class ContractReader {
 
+    private val section = BehaviorSection()
+
     fun read(files: List<TextFile>): Checked<List<ContractSource>> {
+        val textsByPath = files.associate { file -> file.path to file.text }
         val read = files.filter { file -> isContract(file.path) }
             .sortedBy { file -> file.path }
-            .map { file -> readFile(file) }
+            .map { file -> readFile(file, textsByPath) }
```
```diff
-    private fun readFile(file: TextFile): Checked<ContractSource?> {
+    private fun readFile(file: TextFile, textsByPath: Map<String, String>): Checked<ContractSource?> {
```
```diff
         val entityName = parts[1].replaceFirstChar { char -> char.uppercaseChar() }
+        val isPublic = parts.size == ROOT_DEPTH && parts.last() == entityName
         val source = ContractSource(
             id = "${parts[0]}/${parts[1]}/${parts.last()}",
             root = root,
-            isPublic = parts.size == ROOT_DEPTH && parts.last() == entityName,
+            isPublic = isPublic,
+            behavior = textsByPath["${parts[0]}/${parts[1]}/${GeneratorFiles.README}"]
+                ?.takeIf { _ -> isPublic }
+                ?.let { readme -> section.findText(readme) },
         )
```
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractReaderSpec*' --tests '*DiskFilesSpec*'` — `BUILD SUCCESSFUL`
- [x] 6. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 7. Коммит — тест и код вместе: «Генератор читает «Поведение» из README сущностей»

### Задача 13: `behavior` в `@Documentation`
- Изменить: `<doc>/Documentation.kt` — параметр `behavior`
- Изменить: `<gen>/linking/Documentation.kt`, `DocumentationLinker.kt` — поведение типа
- Изменить: `<gen>/emitting/DocumentationAnnotations.kt` — сырая строка
- Изменить: `docs/project/contracts/format.md` — «Типы в коде»
- Изменить командой: `kotlin/models/api/android/models.api`, `kotlin/models/api/desktop/models.api`
- Изменить: `<genTest>/linking/LinkerSpecData.kt`, `<genTest>/emitting/KotlinOutputSpecData.kt` — поведение в данных случаев «документация — …»

- [x] 1. Тест: поведение доходит до типа; в выводе `$`, `"""` и `·` не меняют текст. `LinkerSpecData.kt`:
```diff
 const val CARD_DESCRIPTION = "Карточка"
+const val CARD_BEHAVIOR = "Нажатие открывает карточку."
```
  в `makeDocumentedSources` — конец контракта `Card`, в `makeDocumentedDeclarations` — его описание:
```diff
-        },
+        }.copy(behavior = CARD_BEHAVIOR),
     )
 }
```
```diff
-            documentation = Documentation(description = CARD_DESCRIPTION),
+            documentation = Documentation(description = CARD_DESCRIPTION, behavior = CARD_BEHAVIOR),
```
  `KotlinOutputSpecData.kt`:
```diff
-const val NOTE_DESCRIPTION = "Заметка за ${'$'}5 в \"\"\"кавычках\"\"\""
+const val NOTE_DESCRIPTION = "Заметка · за ${'$'}5 в \"\"\"кавычках\"\"\""
+const val NOTE_BEHAVIOR = "### Цена\n\nПоказывает ${'$'}5 · 100 % в \"\"\"кавычках\"\"\"."
```
```diff
-@Documentation(description = "Заметка за ${'$'}{'${'$'}'}5 в \"\"\"кавычках\"\"\"")
+@Documentation(
+    description = "Заметка · за ${'$'}{'${'$'}'}5 в \"\"\"кавычках\"\"\"",
+    behavior = ${"\"\"\""}
+    ### Цена
+
+    Показывает ${'$'}{'${'$'}'}5 ${'$'}{'\u00B7'} 100 % в ${'$'}{"\"\"\""}кавычках${'$'}{"\"\"\""}.
+    ${"\"\"\""},
+)
 @Serializable
 public data class Note(
```
```diff
-        documentation = Documentation(description = NOTE_DESCRIPTION),
+        documentation = Documentation(description = NOTE_DESCRIPTION, behavior = NOTE_BEHAVIOR),
```
- [x] 2. Минимальный код. `<doc>/Documentation.kt`:
```diff
  * @property description назначение типа, поля, варианта или значения перечисления.
+ * @property behavior раздел «Поведение» README сущности в Markdown — только у класса главного контракта; пустая строка,
+ * если раздела нет. Строки — с отступом кода: перед чтением нужен `trimIndent()`.
  */
```
```diff
     val description: String,
+    val behavior: String = "",
 )
```
  `<gen>/linking/Documentation.kt`:
```diff
     val description: String? = null,
+    val behavior: String? = null,
 )
```
  `<gen>/linking/DocumentationLinker.kt`:
```diff
-    fun getTypeDocumentation(source: ContractSource): Documentation = getDocumentation(source.root)
+    fun getTypeDocumentation(source: ContractSource): Documentation =
+        getDocumentation(source.root).copy(behavior = source.behavior)
```
  `<gen>/emitting/DocumentationAnnotations.kt` целиком:
```kotlin
package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.AnnotationSpec
import io.github.nakulov.uidesign.generator.linking.Documentation

private const val DOCUMENTATION_CLASS = "Documentation"
private const val DESCRIPTION_FORMAT = "description·=·%S"
private const val BEHAVIOR_FORMAT = "behavior·=·%L"
private const val DOLLAR = "$"
private const val DOLLAR_CODE = "\${'$'}"
private const val MIDDLE_DOT = "·"
private const val MIDDLE_DOT_CODE = "\${'\\u00B7'}"
private const val RAW_QUOTES = "\"\"\""
private const val RAW_QUOTES_CODE = "\${\"\\\"\\\"\\\"\"}"

// Документация контракта в выводе — аннотации пакета `runtime.documentation` (format.md, «Типы в коде»). `$` в описании
// экранирует `%S`; поведение — сырая строка: абзацы README читаются в исходнике модели.
internal class DocumentationAnnotations(
    private val names: KotlinNames,
) {

    fun getAnnotations(documentation: Documentation): List<AnnotationSpec> = listOfNotNull(
        documentation.description
            ?.let { description -> getDocumentation(description, documentation) },
    )

    private fun getDocumentation(description: String, documentation: Documentation): AnnotationSpec {
        val builder = AnnotationSpec.builder(names.getDocumentationClass(DOCUMENTATION_CLASS))
            .addMember(DESCRIPTION_FORMAT, description)
        documentation.behavior
            ?.let { behavior -> builder.addMember(BEHAVIOR_FORMAT, getRawString(behavior)) }
        return builder.build()
    }

    // В сырой строке `\` не экранирует: `$` и `"""` — вставкой константы; `·` KotlinPoet заменил бы пробелом.
    private fun getRawString(text: String): String {
        val escaped = text.replace(DOLLAR, DOLLAR_CODE)
            .replace(RAW_QUOTES, RAW_QUOTES_CODE)
            .replace(MIDDLE_DOT, MIDDLE_DOT_CODE)
        return "$RAW_QUOTES\n$escaped\n$RAW_QUOTES"
    }
}
```
  `docs/project/contracts/format.md`, «Типы в коде»:
```diff
 со своим объектом описывает объект, остальные — элемент `oneOf` ([Композиция типов](#композиция-типов), правило 9). У
-типов и полей, которых в контрактах нет, аннотации нет: набор событий (`TextEvent`) и его варианты, взаимодействие, поле
-`value` варианта.
+класса главного контракта в `behavior` — раздел «Поведение» README сущности целиком, если он есть. У типов и полей,
+которых в контрактах нет, аннотации нет: набор событий (`TextEvent`) и его варианты, взаимодействие, поле `value`
+варианта.
```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*' --tests '*KotlinOutputSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, в обоих `models.api` у `Documentation` появился `behavior ()`; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`; `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит — тест, код и эталоны ABI вместе: «Классы моделей несут поведение из README»

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `pytest` — `Required test coverage of 95.0% reached`
- [x] Запустить `grep -q 'behavior = """' kotlin/models/build/generated/contracts/commonMain/io/github/nakulov/uidesign/components/pressable/Pressable.kt` — код выхода 0
- [x] Что даёт этот PR — проверено: раздел «Поведение» `contracts/components/pressable/README.md` целиком лежит в `behavior` класса `Pressable`
- [x] Крайние случаи обработаны: README или раздела нет — `behavior` нет; раздел последний; `$`, `"""`, `·`
- [x] Документация: `docs/project/contracts/format.md` обновлён

## PR 6: модели несут релизные версии
**Объём:** `runtime.documentation` — `@Release` с перечислениями, `linking/`, `emitting/` — версии, тесты, ABI, `docs/project/`; ≈ 16 файлов

### Задача 14: аннотация `@Release`
- Создать: `<doc>/Platform.kt`, `<doc>/ReleaseStatus.kt`, `<doc>/Release.kt` — платформа, статус, аннотация
- Создать: `<docTest>/PlatformSpec.kt`, `<docTest>/ReleaseStatusSpec.kt` — имена констант: их пишет генератор, и без спек Kover `runtime` ниже 100 %
- Изменить командой: `kotlin/models/api/android/models.api`, `kotlin/models/api/desktop/models.api`

- [x] 1. Тест. `<docTest>/PlatformSpec.kt`:
```kotlin
package io.github.nakulov.uidesign.runtime.documentation

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.kotest.core.spec.style.BehaviorSpec

class PlatformSpec : BehaviorSpec({
    shouldReturnTest(
        listOf(
            Platform.ANDROID,
            Platform.IOS,
            Platform.FIGMA,
        ),
        options = TestOptions(name = "константа на каждую платформу releaseVersions: её имя пишет генератор"),
    ) {
        Platform.entries
    }
})
```
  `<docTest>/ReleaseStatusSpec.kt`:
```kotlin
package io.github.nakulov.uidesign.runtime.documentation

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.kotest.core.spec.style.BehaviorSpec

class ReleaseStatusSpec : BehaviorSpec({
    shouldReturnTest(
        listOf(
            ReleaseStatus.RELEASED,
            ReleaseStatus.NOT_RELEASED,
            ReleaseStatus.WILL_NOT_BE_RELEASED,
        ),
        options = TestOptions(name = "константа на каждый статус releaseVersions: её имя пишет генератор"),
    ) {
        ReleaseStatus.entries
    }
})
```
- [x] 2. Минимальный код. `<doc>/Platform.kt`:
```kotlin
package io.github.nakulov.uidesign.runtime.documentation

/** Целевая платформа контракта (docs/project/contracts/release.md). */
enum class Platform {
    ANDROID,
    IOS,
    FIGMA,
}
```
  `<doc>/ReleaseStatus.kt`:
```kotlin
package io.github.nakulov.uidesign.runtime.documentation

/** Статус выпуска на платформе (docs/project/contracts/release.md). */
enum class ReleaseStatus {
    RELEASED,
    NOT_RELEASED,
    WILL_NOT_BE_RELEASED,
}
```
  `<doc>/Release.kt`:
```kotlin
package io.github.nakulov.uidesign.runtime.documentation

/**
 * Выпуск на одной платформе — как записан в `releaseVersions` контракта. Платформы в аннотациях нет — действует статус
 * владельца (docs/project/contracts/release.md, «Наследование статусов»).
 *
 * @property platform целевая платформа.
 * @property status статус выпуска.
 * @property version версия библиотеки платформы; пустая строка — в контракте не указана.
 */
@Repeatable
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.PROPERTY)
annotation class Release(
    val platform: Platform,
    val status: ReleaseStatus,
    val version: String = "",
)
```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*PlatformSpec*' --tests '*ReleaseStatusSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, в обоих `models.api` появились `Platform`, `Release`, `Release$Container`, `ReleaseStatus`; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 5. Коммит — тест, код и эталоны ABI вместе: «Аннотация релизной версии для моделей»

### Задача 15: `releaseVersions` в связывании
- Создать: `<gen>/linking/Release.kt` — запись об одной платформе
- Изменить: `<gen>/linking/Documentation.kt`, `DocumentationLinker.kt`, `VariantLinker.kt:33` — версии типа, поля, варианта, значения
- Изменить: `<genTest>/linking/LinkerSpecData.kt` — версии в данных случаев

- [x] 1. Тест: статус строкой и объектом с версией; у типа, поля, значения и варианта; значение `inline` дополняется элементом. `LinkerSpecData.kt`:
```diff
 const val NOT_RELEASED = "notReleased"
+const val RELEASE_VERSION = "1.5"
```
  `makeSpacingSources`, `makeZeroValue`, `makeSpacingDeclarations`:
```diff
-                add(makeInlineElement(ref = SPACING_SCALE_TYPE))
+                add(
+                    JsonObject(
+                        content = makeInlineElement(ref = SPACING_SCALE_TYPE) +
+                            (Constructs.RELEASE_VERSIONS to makeAndroidStatus(RELEASED)),
+                    ),
+                )
```
```diff
         put(key = Constructs.VALUE, value = 0)
+        put(key = Constructs.RELEASE_VERSIONS, element = makeAndroidStatus(NOT_RELEASED))
     }
```
```diff
-                    documentation = Documentation(description = ZERO_DESCRIPTION),
+                    documentation = makeReleasedDocumentation(status = NOT_RELEASED)
+                        .copy(description = ZERO_DESCRIPTION),
+                ),
+                Variant.Empty(
+                    name = XS2_ENTRY,
+                    value = makeIntegerLiteral(number = 2),
+                    documentation = makeReleasedDocumentation(status = RELEASED),
                 ),
-                Variant.Empty(name = XS2_ENTRY, value = makeIntegerLiteral(number = 2)),
```
  `makeSkippedDeclarations` и две функции сразу после неё:
```diff
-            fields = listOf(integer.copy(name = FIRST_PROP), integer.copy(name = THIRD_PROP)),
+            fields = listOf(
+                integer.copy(
+                    name = FIRST_PROP,
+                    documentation = makeReleasedDocumentation(status = RELEASED, version = RELEASE_VERSION),
+                ),
+                integer.copy(name = THIRD_PROP, documentation = makeReleasedDocumentation(status = NOT_RELEASED)),
+            ),
+            documentation = makeReleasedDocumentation(status = RELEASED),
         ),
```
```diff
-            entries = listOf(Variant.Empty(name = KEPT)),
+            entries = listOf(
+                Variant.Empty(
+                    name = KEPT,
+                    documentation = makeReleasedDocumentation(status = NOT_RELEASED, version = RELEASE_VERSION),
+                ),
+            ),
         ),
```
```diff
-            variants = listOf(makeDescribedVariant(name = KEPT, field = integer).copy(isValue = true)),
+            variants = listOf(makeReleasedVariant(integer)),
```
```kotlin
private fun makeReleasedVariant(field: Field): Variant.Data {
    return Variant.Data(
        name = KEPT,
        fields = listOf(field),
        isValue = true,
        documentation = makeReleasedDocumentation(status = RELEASED).copy(description = VARIANT_DESCRIPTION),
    )
}

private fun makeReleasedDocumentation(status: String, version: String? = null): Documentation {
    val release = Release(
        platform = Constructs.ANDROID,
        status = status,
        version = version,
    )
    return Documentation(releases = listOf(release))
}
```
  `makeAndroidVersioned`:
```diff
-        putJsonObject(key = Constructs.ANDROID) { put(key = Constructs.STATUS, value = status) }
+        putJsonObject(key = Constructs.ANDROID) {
+            put(key = Constructs.STATUS, value = status)
+            put(key = Constructs.VERSION, value = RELEASE_VERSION)
+        }
```
- [x] 2. Минимальный код. `<gen>/linking/Release.kt`:
```kotlin
package io.github.nakulov.uidesign.generator.linking

// Запись `releaseVersions` об одной платформе; платформа и статус — именами формата (`android`, `notReleased`).
internal data class Release(
    val platform: String,
    val status: String,
    val version: String? = null,
)
```
  `<gen>/linking/Documentation.kt`:
```diff
 internal data class Documentation(
+    val releases: List<Release> = emptyList(),
     val description: String? = null,
```
  `<gen>/linking/DocumentationLinker.kt` целиком:
```kotlin
package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

// Документация — из узла, который описывает тип, поле или вариант: контракта, свойства, значения, элемента `oneOf`.
internal class DocumentationLinker(
    private val index: ContractIndex,
    private val graph: ContractGraph,
) {

    fun getDocumentation(node: Node): Documentation = Documentation(
        description = node.findString(Constructs.DESCRIPTION),
        releases = getReleases(node),
    )

    fun getTypeDocumentation(source: ContractSource): Documentation =
        getDocumentation(source.root).copy(behavior = source.behavior)

    // Вариант со своим объектом описывает объект, остальные — элемент (format.md, «Композиция типов», правило 9): без
    // `description` у такого элемента — остановка с его местом. Версии — только у элемента: у объекта их не бывает
    // (release.md, «Наследование статусов»).
    fun getVariantDocumentation(union: ContractSource, element: Node): Documentation {
        val own = findOwnObject(union, element)
        val description = element.findString(Constructs.DESCRIPTION)
        val documentation = if (own == null || description != null) {
            Documentation(description = element.getText(Constructs.DESCRIPTION))
        } else {
            getDocumentation(own.root)
        }
        return documentation.copy(releases = getReleases(element))
    }

    // Значение перечисления в `inline`-элементе: платформы, о которых оно молчит, — из элемента.
    fun getInlineDocumentation(entry: Documentation, element: Node): Documentation = entry.copy(
        releases = (entry.releases + getReleases(element)).distinctBy { release -> release.platform },
    )

    private fun findOwnObject(union: ContractSource, element: Node): ContractSource? =
        element.findString(Constructs.REF)
            ?.let { ref -> index.getSource(union, ref) }
            ?.takeIf { target -> index.isVariantObject(target) && graph.getPlacement(target) is Placement.AsVariant }

    // Ровно то, что записано в контракте: недостающие платформы не дописываются (release.md, «Наследование статусов»).
    private fun getReleases(node: Node): List<Release> {
        val versions = node.findChild(Constructs.RELEASE_VERSIONS) ?: return emptyList()
        return versions.keys
            .map { platform ->
                val versioned = versions.findChild(platform)
                Release(
                    platform = platform,
                    status = versioned?.getText(Constructs.STATUS) ?: versions.getText(platform),
                    version = versioned?.findString(Constructs.VERSION),
                )
            }
    }
}
```
  `<gen>/linking/VariantLinker.kt`, `makeVariants`:
```diff
-            return makeEntries(index.getSource(union, element.getText(Constructs.REF)))
+            return makeEntries(index.getSource(union, element.getText(Constructs.REF))).map { entry ->
+                entry.copy(documentation = documentation.getInlineDocumentation(entry.documentation, element))
+            }
```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 5. Коммит — тест и код вместе: «Связывание берёт релизные версии из контракта»

### Задача 16: `@Release` в выводе
- Изменить: `<gen>/emitting/DocumentationAnnotations.kt` — аннотация на платформу
- Изменить: `docs/project/contracts/format.md` — «Типы в коде»
- Изменить: `docs/project/architecture/README.md:67` — что генератор читает из `contracts/`
- Изменить: `<genTest>/emitting/KotlinOutputSpecData.kt` — версии в случае «документация — …»

- [x] 1. Падающий тест: статус с версией и без неё. `KotlinOutputSpecData.kt` — импорт `io.github.nakulov.uidesign.generator.linking.Release` после `linking.Name`; в `NOTE_TEXT`:
```diff
 import io.github.nakulov.uidesign.runtime.documentation.Documentation
+import io.github.nakulov.uidesign.runtime.documentation.Platform
+import io.github.nakulov.uidesign.runtime.documentation.Release
+import io.github.nakulov.uidesign.runtime.documentation.ReleaseStatus
 import kotlinx.serialization.SerialName
```
```diff
     @Documentation(description = "Текст заметки")
+    @Release(
+        platform = Platform.ANDROID,
+        status = ReleaseStatus.RELEASED,
+        version = "1.5",
+    )
+    @Release(
+        platform = Platform.FIGMA,
+        status = ReleaseStatus.WILL_NOT_BE_RELEASED,
+    )
     @SerialName("title")
```
  в `makeNoteDeclaration`:
```diff
-                documentation = Documentation(description = "Текст заметки"),
+                documentation = Documentation(
+                    description = "Текст заметки",
+                    releases = listOf(
+                        Release(
+                            platform = Constructs.ANDROID,
+                            status = "released",
+                            version = "1.5",
+                        ),
+                        Release(platform = "figma", status = Constructs.WILL_NOT_BE_RELEASED),
+                    ),
+                ),
```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — `17 tests completed, 1 failed`: `AssertionFailedError`, в выводе `Note.kt` нет `@Release`
- [x] 3. Минимальный код. `<gen>/emitting/DocumentationAnnotations.kt`:
```diff
 import io.github.nakulov.uidesign.generator.linking.Documentation
+import io.github.nakulov.uidesign.generator.linking.Release
```
```diff
 private const val BEHAVIOR_FORMAT = "behavior·=·%L"
+private const val RELEASE_CLASS = "Release"
+private const val PLATFORM_CLASS = "Platform"
+private const val STATUS_CLASS = "ReleaseStatus"
+private const val PLATFORM_FORMAT = "platform·=·%T.%N"
+private const val STATUS_FORMAT = "status·=·%T.%N"
+private const val VERSION_FORMAT = "version·=·%S"
+private const val WORD_FORMAT = "_$0"
 private const val DOLLAR = "$"
```
```diff
 private const val RAW_QUOTES_CODE = "\${\"\\\"\\\"\\\"\"}"
+private val WORD_START = Regex(pattern = "[A-Z]")
```
```diff
-    fun getAnnotations(documentation: Documentation): List<AnnotationSpec> = listOfNotNull(
-        documentation.description
-            ?.let { description -> getDocumentation(description, documentation) },
-    )
+    fun getAnnotations(documentation: Documentation): List<AnnotationSpec> {
+        val texts = documentation.description
+            ?.let { description -> getDocumentation(description, documentation) }
+        val releases = documentation.releases
+            .map { release -> getRelease(release) }
+        return listOfNotNull(texts) + releases
+    }
+
+    private fun getRelease(release: Release): AnnotationSpec {
+        val builder = AnnotationSpec.builder(names.getDocumentationClass(RELEASE_CLASS))
+            .addMember(
+                PLATFORM_FORMAT,
+                names.getDocumentationClass(PLATFORM_CLASS),
+                getConstant(release.platform),
+            )
+            .addMember(
+                STATUS_FORMAT,
+                names.getDocumentationClass(STATUS_CLASS),
+                getConstant(release.status),
+            )
+        release.version
+            ?.let { version -> builder.addMember(VERSION_FORMAT, version) }
+        return builder.build()
+    }
+
+    // Имя формата — константа перечисления: `notReleased` → `NOT_RELEASED`.
+    private fun getConstant(name: String): String = name.replace(WORD_START, WORD_FORMAT)
+        .uppercase()
```
  `docs/project/contracts/format.md`, «Типы в коде» — новый абзац после абзаца о `@Documentation`:
```markdown
Версии переходят в `@Release(platform, status, version)` — по аннотации на платформу, ровно как записаны: только на том
уровне, где в контракте есть `releaseVersions`, и только записанные платформы. Платформы нет — действует статус владельца
([Наследование статусов](release.md#наследование-статусов)).
```
  `docs/project/architecture/README.md`, «Правила», строка про `kotlin/`: после «и ничего в них не пишет.» вставить предложение:
```markdown
Описания, раздел «Поведение» README сущностей и релизные версии генератор переносит в аннотации моделей ([Типы в коде](../contracts/format.md#типы-в-коде)).
```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `kotlin/models/api/` не меняется; отдельным вызовом `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`; `python3 tools/validate.py` — `Ошибок нет`
- [x] 6. Коммит — тест и код вместе: «Модели несут релизные версии контракта»

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `Required test coverage of 95.0% reached`
- [x] Запустить `grep -q 'status = ReleaseStatus.WILL_NOT_BE_RELEASED' kotlin/models/build/generated/contracts/commonMain/io/github/nakulov/uidesign/components/text/TextTruncation.kt` — код выхода 0
- [x] Что даёт этот PR — проверено: у `TextTruncation.Start` стоит `@Release` с Figma, у `Text` — три платформы
- [x] Крайние случаи обработаны: статус строкой и объектом; версии нет; `releaseVersions` нет — аннотации нет; `inline`
- [x] Критерии цели — описания. Запустить `grep -q 'description = "Одинаковый отступ со всех сторон"' kotlin/models/build/generated/contracts/commonMain/io/github/nakulov/uidesign/core/padding/Padding.kt` — код выхода 0; в том же файле описаны класс `Padding`, варианты `All`, `Symmetric`, `Sides` и поле `Symmetric.horizontal`; в `components/text/TextTruncation.kt` — значения перечисления
- [x] Критерии цели — поведение. Запустить `grep -rl 'behavior = """' kotlin/models/build/generated/contracts/commonMain | wc -l | grep -qw 14` — код выхода 0: столько же README в `contracts/` с разделом «## Поведение»
- [x] Критерии цели — версии. Запустить `grep -c '@Release(' kotlin/models/build/generated/contracts/commonMain/io/github/nakulov/uidesign/components/text/Text.kt | grep -qx 5` — код выхода 0: три платформы у класса, по записи у `events` (из `Component.events`) и `truncation`
- [x] Критерии цели — формат. Запустить `pytest tests/test_check_contracts.py --no-cov` — `passed`: случаи `test_variant_description_missing` и `test_variant_description_extra`
- [x] Документация: `docs/project/contracts/format.md`, `docs/project/architecture/README.md` обновлены

## Открыто
Нет.

## После завершения
- Ручная проверка модели: открыть в IDE `Pressable` из `uidesign-models-desktop` — видны описание, «Поведение» и версии.
