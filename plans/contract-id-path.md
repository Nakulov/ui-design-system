# Идентификатор контракта — точный путь файла

**Цель:** идентификатор контракта — путь его файла от `contracts/` без `.json` (`components/text/definitions/TextColor`), пакет Kotlin и serial name — каталог файла, короткая ссылка ищется в своей сущности на любой глубине.
**Архитектура:** подход груминга А «поиск по имени внутри сущности»: короткое имя ищется среди контрактов своей сущности (первые два сегмента пути) на любой глубине, найденный файл даёт точный путь. Python считает идентификатор одной функцией `file_id`, генератор Kotlin различает сущность (короткие ссылки) и каталог (пакет, serial name). Новые `$ref` ломают и старый Python, и старый генератор, поэтому генератор на время PR 3–4 находит ссылку с `/` и в старой форме, PR 5 это убирает.
**Стек:** Python 3 (`tools/`, pytest, ruff), Kotlin/JVM (генератор `kotlin/generator`, Kotest + KotestKit), KMP-модели `kotlin/models`, JSON контрактов.

---

## Ограничения
- Не трогать: `figma-plugin/` — плагин получает новые идентификаторы готовыми из набора (`collect.py` переписывает `$ref` через `ref_id`), его объекты ищут контракты по имени (`foundation.ts:130`, журнал груминга).
- Не трогать: раскладку файлов `contracts/` и `docs/project/contracts/files.md` («плоско, без вложенных») — это #489; вложенные папки `definitions/` — только в тестовых данных.
- Изменено при плане: новые случаи генератора — в `ContractSourceSpec` и `ContractIndexSpec`, а не в `ContractReaderSpec` и `LinkerSpec` из груминга: спека соответствует файлу с публичным вызовом (KT-TEST-1).
- Изменено при плане: `collect.py` и `check_values.py` передают в `ref_id` файлы контрактов реестра (`Registry.files`), а не `Repo.files`: набор и проверка значений работают только с контрактами верной структуры, а тесты набора не передают `Repo.files`; `check_contracts.py` передаёт `Repo.files` — ссылка на контракт с ошибкой схемы не должна давать «не найден».
- Изменено при плане: `element_id` переименована в `file_id` и считает и идентификатор контракта — решение пользователя (одна функция вместо дубля), 2026-12-30.

## Обзор
- Что реализуется: идентификатор контракта = путь файла от `contracts/` без `.json` в Python и Kotlin; поиск короткой ссылки по файлам своей сущности на любой глубине; пакет Kotlin и serial name — из каталога файла; ссылки с `/` на определения в данных — с `definitions/`; документы формата, обновления Figma и набора.
- Какую проблему решает, что даёт: `id_path` (`tools/registry/contracts.py:188-202`) ищет файл только в корне сущности и в `definitions/`, поэтому вложенные папки не найти, а пакет Kotlin не повторяет путь файла. После задачи адрес контракта однозначно указывает на файл — основа перекладки папок в #489.
- Как встраивается: `Contract.id` и `ref_id` в `tools/registry/contracts.py` дают идентификаторы набора (`collect.py`) и проверок; генератор Kotlin читает контракты сам (`ContractReader`), ссылки разрешает `ContractIndex`.
- Критерии цели:
  - идентификатор определения — точный путь: `components/text/definitions/TextColor`; главного — прежний: `components/text/Text`;
  - короткое имя находит контракт своей сущности во вложенной папке `definitions/`;
  - пакет Kotlin определения — `io.github.nakulov.uidesign.components.text.definitions`, у главного — прежний;
  - ссылка с `/` в старой форме (`components/text/TextColor`) — «контракт не найден» в `validate.py` и ошибка генератора;
  - `validate.py`, `pytest`, `ruff format --check`, `ruff check`, `kotlin build` зелёные;
  - импорт в пустой файл Figma без ошибок, в `sharedPluginData` новые идентификаторы.

## Контекст
- Задействованные файлы:
  - `tools/registry/contracts.py:152-202` — `scope`, `ref_id`, `theme_roles`, `id_path`; `:107-110` — `element_id`; `:287-326` — `Contract.id`, `kind`; `:363-374` — `Registry`, `resolve`; `:55` — `STATE_TREES`
  - `tools/bundling/collect.py:43-178` — `_rewrite_refs`, `_values`, `_scale_values`, `_value`, `_figma`, `_manifests`, документация через `element_id`
  - `tools/validation/check_values.py:42,176,241` — `ref_id` по файлам значений темы
  - `tools/validation/check_contracts.py:27,52,89` — `REF`, `check_refs`, `check_contracts`
  - `tools/validation/check_figma.py:12` — `UNREPRESENTABLE`; `tools/validate_model.py:6` — подсказка формата идентификатора
  - `schemas/contract.schema.json:508-512`, `schemas/values.schema.json:55-59` — `$defs/ref`: шаблон `<слой>/<сущность>/<Имя>`
  - `kotlin/generator/.../reading/ContractSource.kt`, `reading/ContractReader.kt:48-82` — идентификатор, сущность, чтение файлов
  - `kotlin/generator/.../linking/Name.kt`, `linking/ContractIndex.kt`, `linking/DeclarationLinker.kt:120`
  - `kotlin/generator/.../emitting/KotlinNames.kt:64-69,88`, `emitting/ContractSamples.kt:17-35`, `emitting/RequireCode.kt:203`
  - `kotlin/models/src/desktopTest/...` — рукописные спеки и данные, которые импортируют типы определений
  - `docs/project/contracts/format.md:500-518,618-621`, `docs/project/figma/update.md:95-117`, `docs/project/architecture/bundle.md:14-17`
- Паттерны: проверки валидатора — `check_*(repo)` с тестом на каждое сообщение; спеки генератора — `withGivens` + `shouldReturnTest`, данные в `*SpecData.kt`; эталоны ABI пишет только `updateKotlinAbi`.
- Зависимости: имена контрактов уникальны во всём `contracts/` — `check_contract_names` (`check_contracts.py:109-125`), поэтому пара «сущность + имя» однозначна; плагин ищет `TypographyStyle`, `ElevationStyle` по имени контракта (`foundation.ts:130,292`) и не зависит от идентификатора.

## Структура файлов
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/reading/ContractSource.kt` — `directory` (PR 1), `entity` — два сегмента (PR 3)
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/reading/ContractSourceSpec.kt`, `ContractSourceSpecData.kt` — сущность, каталог и имя по идентификатору
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/linking/Name.kt` — `entity` → `directory`
- Изменить: `kotlin/generator/.../linking/ContractIndex.kt` — `Name.directory` (PR 1), поиск по паре «сущность + имя» (PR 3), строгая ссылка с `/` (PR 5)
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/linking/ContractIndexSpec.kt`, `ContractIndexSpecData.kt` — разрешение ссылок
- Изменить: `kotlin/generator/.../linking/DeclarationLinker.kt:120` — `Name(directory = owner.directory, …)`
- Изменить: `kotlin/generator/.../emitting/KotlinNames.kt:64-69,88`, `emitting/RequireCode.kt:203`, `emitting/ContractSamples.kt:17-35` — `name.directory`
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt` — `Name(directory = …)`, случай «`oneOf` из `definitions/`: пакет и serial name по каталогу»
- Изменить: `kotlin/generator/src/test/.../emitting/RenderersOutputSpecData.kt`, `RenderersSpecOutputSpecData.kt`, `SamplesSpecOutputSpecData.kt`, `RequireCodeSpecData.kt`, `ValueCodeSpecData.kt`, `linking/LinkerSpecData.kt`, `linking/ValueLinkerSpecData.kt` — `Name(directory = …)`
- Изменить: `kotlin/generator/.../reading/ContractReader.kt` — идентификатор — путь, вложенные папки `definitions/`
- Изменить: `kotlin/generator/src/test/.../reading/ContractReaderSpec.kt`, `ContractReaderSpecData.kt` — идентификаторы определений, вложенная папка
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/ProductBanner.kt`, `UiDesignJsonSpecData.kt`, `components/pressable/PressableSpec.kt`, `components/pressable/PressableSpecData.kt`, `foundation/color/ColorRoleSpecData.kt` — импорты типов определений
- Перенести: `kotlin/models/src/desktopTest/.../core/layout/LayoutDimensionSpec.kt`, `LayoutDimensionSpecData.kt` → `core/layout/definitions/` — спека в пакете своего типа (KT-TEST-1); правки — только `package` и `import`
- Перенести: `kotlin/models/src/desktopTest/.../components/textfield/TextFieldLinesSpec.kt`, `TextFieldLinesSpecData.kt` → `components/textfield/definitions/` — то же
- Изменить: `kotlin/models/api/android/models.api`, `kotlin/models/api/desktop/models.api`, `kotlin/renderers/api/android/renderers.api`, `kotlin/renderers/api/desktop/renderers.api` — порождённые `updateKotlinAbi`
- Изменить: `tools/registry/contracts.py` — `ref_id(file, ref, files)`, `file_id`, `Registry.files` (PR 2); `Contract.id`, `id_path`, `STATE_TREES` (PR 4)
- Изменить: `tools/bundling/collect.py` — файлы реестра в `ref_id`, `file_id` вместо `element_id`
- Изменить: `tools/validation/check_values.py:42,176,241` — файлы реестра в `ref_id`
- Изменить: `tools/validation/check_contracts.py:27,48-52,89` — файлы репозитория в `ref_id`, `REF` и сообщение (PR 2)
- Изменить: `schemas/contract.schema.json:508-512`, `schemas/values.schema.json:55-59` — `$defs/ref`: ссылка — путь любой глубины (PR 2)
- Изменить: `tools/validation/check_figma.py:12` — `core/event/definitions/EventData`
- Изменить: `tools/validate_model.py:6` — подсказка: идентификатор — путь файла
- Изменить: `tests/test_contracts.py` — `ref_id`, `file_id` (PR 2), `id_path`, идентификаторы определений (PR 4)
- Изменить: `tests/test_load.py` — шаблон `ref` обеих схем (PR 2)
- Изменить: `tests/test_check_contracts.py` — сообщение, ссылка — путь любой глубины (PR 2), ссылка — точный путь (PR 4)
- Изменить: `tests/test_collect.py`, `tests/test_check_values.py` — идентификаторы определений (PR 4)
- Изменить: 9 файлов `contracts/` и 2 файла `themes/default/` — `$ref` с `/` на определения с `definitions/`
- Изменить: `.coveragerc` — `fail_under`, только если замер вырос до следующего целого
- Изменить: `docs/project/contracts/format.md`, `docs/project/figma/update.md`, `docs/project/architecture/bundle.md` — идентификатор — путь файла

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — А «поиск по имени внутри сущности». Короткое имя (`TextColor`) — контракт своей сущности `<слой>/<сущность>` на любой глубине её каталога; ссылка с `/` — точный путь файла от `contracts/` без `.json`.
- Решения:
  - Python: одна функция `file_id(path)` — путь без `.json` от `contracts/` или от корня; её вызывают `Contract.id`, `ref_id` и ключи шаблонов документации — одно правило адреса (решение пользователя).
  - Python: `ref_id(file, ref, files)` ищет короткое имя по индексу «сущность, имя» → путь, индекс строится один раз на набор файлов (`functools.cache` по `frozenset`): `ref_id` вызывается на каждую ссылку репозитория.
  - Kotlin: `ContractSource.entity` — первые два сегмента (короткие ссылки, README), `ContractSource.directory` — до последнего `/` (пакет, serial name); `Name` хранит каталог. У главного контракта каталог равен сущности: пакеты главных типов, наборов (`TextEvent`) и взаимодействий (`…Interaction`) прежние.
  - Kotlin: `ContractIndex` ищет короткую ссылку по паре «сущность + имя»; ссылку с `/` — по идентификатору, в PR 3–4 ещё и по паре «сущность + имя» (старая форма данных), с PR 5 — только по идентификатору.
  - Kotlin: `ContractReader` читает контракты во вложенных папках `definitions/` любой глубины; другие папки сущности (`samples/`, `demos/`, `docs/`) — не контракты.
- Как вписывается в систему: путь данных тот же — меняются значения идентификаторов и поиск короткого имени. Набор получает новые идентификаторы из `ref_id`, плагин их не разбирает.
- Обратная совместимость: не нужна — решение эпика #483: меняются идентификаторы определений в наборе и Figma (объекты со старыми удаляются), пакеты и ABI определений в моделях Kotlin (до `1.0.0` — второе число версии).
- Запасной: нет — подход утверждён на груминге, другие нарушают правило 1 формата или его правило 3 (`../`).
- Отклонено:
  - путь относительно папки файла — `format.md` правило 3 запрещает `../`, не находит соседнюю зону (груминг);
  - поиск по имени во всём `contracts/` — нарушает правило 1 «имя без `/` — контракт своей сущности» (груминг);
  - только полные идентификаторы — нарушает правило 1, каждая перекладка ломает внутренние ссылки (груминг);
  - смена идентификатора одним блоком без переходной формы в генераторе — ≈ 30 файлов, больше лимита блока PR (при плане);
  - отдельная `file_id` рядом с `element_id` — дубль правила адреса (решение пользователя при плане).

## Технические детали
- Структуры данных и изменения:
  - Python `Registry.files: frozenset[Path]` — пути контрактов реестра от корня репозитория.
  - Kotlin `Name(directory, simple)` вместо `Name(entity, simple)`; `ContractSource.directory`.
- Параметры и форматы:
  - идентификатор: `components/text/definitions/TextColor`, `components/text/definitions/rich/TextRichColor`, `components/text/Text`, внутренний — `themes/default/ColorPalette`;
  - `REF` проверки ссылок и `pattern` `$defs/ref` обеих схем: `([a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/([a-z][A-Za-z0-9]*/)*)?[A-Z][A-Za-z0-9]*` (в схеме — с `^…$`); пропускает и старые ссылки из трёх сегментов;
  - пакет Kotlin: каталог в нижнем регистре через `.`, `components/textField/definitions` → `components.textfield.definitions`.
- Поток обработки:
  - Python: `ref_id(file, ref, files)` → с `/` — ссылка как есть; иначе в `contracts/` — индекс `(сущность, имя)` → `file_id(найденный)`; не найден или вне `contracts/` — `<область>/<имя>`;
  - Kotlin: `ContractReader` → `ContractSource(id = путь)` → `ContractIndex.findSource` → `Name(directory, simple)` → `KotlinNames.getPackage`.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: тип в генераторе хранит каталог файла
  - [x] Задача 1: `ContractSource.directory`
  - [x] Задача 2: `Name.directory` — пакет и serial name по каталогу
  - [x] Приёмка
- PR 2: ссылки в Python готовы к контракту на любой глубине сущности
  - [x] Задача 3: `file_id` вместо `element_id`
  - [x] Задача 4: `ref_id` с файлами репозитория
  - [x] Задача 5: ссылка с `/` — путь любой глубины в схемах и проверке
  - [x] Приёмка
- PR 3: генератор берёт идентификатор и пакет из пути файла
  - [x] Задача 6: `ContractSource.entity` — два сегмента
  - [x] Задача 7: `ContractIndex` — поиск по сущности и имени
  - [ ] Задача 8: `ContractReader` — идентификатор — путь файла
  - [ ] Приёмка
- PR 4: идентификатор контракта в Python и данных — точный путь
  - [ ] Задача 9: идентификатор — точный путь в коде и данных
  - [ ] Приёмка
- PR 5: правило «ссылка с `/` — только точный путь» действует везде
  - [ ] Задача 10: `ContractIndex` — без старой формы
  - [ ] Задача 11: документы — идентификатор — путь файла
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Импорт набора в пустой файл Figma: без ошибок, в `sharedPluginData` (`uiContracts`, `ref`) объектов определений — идентификаторы с `definitions/`.
- PluginTest пересобрать импортом в пустой файл: объекты определений со старыми идентификаторами плагин удалит.

## PR 1: тип в генераторе хранит каталог файла
**Объём:** `kotlin/generator` — `ContractSource`, `Name` и их пользователи, спеки; ≈ 18 файлов. Поведение не меняется: у всех контрактов каталог пока равен сущности, эталоны ABI те же.

### Задача 1: `ContractSource.directory`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/reading/ContractSource.kt` — свойство `directory`
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/reading/ContractSourceSpec.kt` — сущность, каталог, имя
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/reading/ContractSourceSpecData.kt` — идентификаторы

<!-- Новый код -->
- [x] 1. Тест: сущность, каталог и имя главного контракта и определения.
  `ContractSourceSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import kotlinx.serialization.json.JsonObject

  const val SOURCE_PUBLIC_ID = "components/text/Text"
  const val SOURCE_HELPER_ID = "components/text/TextColor"
  const val SOURCE_ENTITY = "components/text"
  const val SOURCE_FILE = "contracts/components/text/Text.json"

  internal fun makeSource(id: String): ContractSource {
      return ContractSource(
          id = id,
          root = Node(
              json = JsonObject(content = emptyMap()),
              file = SOURCE_FILE,
              place = "",
          ),
          isPublic = true,
      )
  }
  ```
  `ContractSourceSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class ContractSourceSpec : BehaviorSpec({
      withGivens(
          nameFn = { case -> "сущность: ${case.arg1}" },
          case(arg1 = SOURCE_PUBLIC_ID, arg2 = SOURCE_ENTITY),
          case(arg1 = SOURCE_HELPER_ID, arg2 = SOURCE_ENTITY),
      ) { id, expected ->
          shouldReturnTest(expected) {
              makeSource(id).entity
          }
      }

      withGivens(
          nameFn = { case -> "каталог: ${case.arg1}" },
          case(arg1 = SOURCE_PUBLIC_ID, arg2 = SOURCE_ENTITY),
          case(arg1 = SOURCE_HELPER_ID, arg2 = SOURCE_ENTITY),
      ) { id, expected ->
          shouldReturnTest(expected) {
              makeSource(id).directory
          }
      }

      withGivens(
          nameFn = { case -> "имя: ${case.arg1}" },
          case(arg1 = SOURCE_PUBLIC_ID, arg2 = "Text"),
          case(arg1 = SOURCE_HELPER_ID, arg2 = "TextColor"),
      ) { id, expected ->
          shouldReturnTest(expected) {
              makeSource(id).name
          }
      }
  })
  ```
- [x] 2. Минимальный код: свойство `directory` в `ContractSource.kt` — файл целиком:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  private const val ID_SEPARATOR = '/'

  // Прочитанный контракт: идентификатор `<слой>/<сущность>/<Имя>` — как у ссылок формата; `behavior` — раздел «Поведение»
  // README сущности, только у главного контракта.
  internal data class ContractSource(
      val id: String,
      val root: Node,
      val isPublic: Boolean,
      val behavior: String? = null,
  ) {

      // Сущность `<слой>/<сущность>`: в ней ищутся короткие ссылки.
      val entity: String
          get() = id.substringBeforeLast(ID_SEPARATOR)

      // Каталог файла от contracts/: из него пакет Kotlin и serial name.
      val directory: String
          get() = id.substringBeforeLast(ID_SEPARATOR)

      val name: String
          get() = id.substringAfterLast(ID_SEPARATOR)
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractSourceSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` — пусто
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 6. Коммит — тест и код вместе

### Задача 2: `Name.directory` — пакет и serial name по каталогу
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/linking/Name.kt` — `entity` → `directory`
- Изменить: `kotlin/generator/.../linking/ContractIndex.kt:19,21,38-39` — ключ и создание `Name` по каталогу
- Изменить: `kotlin/generator/.../linking/DeclarationLinker.kt:120` — `Name(directory = owner.directory, …)`
- Изменить: `kotlin/generator/.../emitting/KotlinNames.kt:64-69,88` — пакет и serial name по каталогу
- Изменить: `kotlin/generator/.../emitting/RequireCode.kt:203` — путь в ошибке
- Изменить: `kotlin/generator/.../emitting/ContractSamples.kt:17-35` — группировка по каталогу
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpec.kt` — случай «пакет по каталогу с подпапкой»
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpecData.kt`, `RenderersOutputSpecData.kt`, `RenderersSpecOutputSpecData.kt`, `SamplesSpecOutputSpecData.kt`, `RequireCodeSpecData.kt`, `ValueCodeSpecData.kt`, `linking/LinkerSpecData.kt`, `linking/ValueLinkerSpecData.kt` — `Name(directory = …)`

<!-- Рефакторинг без изменения поведения: тест под новую сигнатуру с прежними проверками → код → зелёный -->
- [x] 1. Тест под новую сигнатуру:
  - во всех восьми файлах данных выше заменить каждое `Name(entity = ` на `Name(directory = ` (вхождений: `KotlinOutputSpecData.kt` 26, `LinkerSpecData.kt` 20, `SamplesSpecOutputSpecData.kt` 7, `RequireCodeSpecData.kt` 6, `RenderersOutputSpecData.kt` 4, `ValueCodeSpecData.kt` 3, `RenderersSpecOutputSpecData.kt` 1, `ValueLinkerSpecData.kt` 1). Параметры `entity` у приватных `make…` (`makeRenderedImplementation`, `makeGestureOwnerDeclaration`) не переименовываются: в них — сущность главного типа, она же каталог;
  - в `KotlinOutputSpecData.kt` функцию `makeMarkDeclaration` заменить четырьмя функциями и добавить две константы после `MARK_SERIALIZER_TEXT` — `oneOf` из `definitions/`: пакет и serial name (`serialName` сериализатора) — по каталогу:
    ```kotlin
    const val DEFINITION_MARK_TEXT = """// Сгенерировано из contracts/: не править.
    package io.github.nakulov.uidesign.core.mark.definitions

    import kotlinx.serialization.Serializable

    @Serializable(with = MarkSerializer::class)
    public sealed interface Mark {
        @Serializable
        public data object Blank : Mark
    }
    """
    const val DEFINITION_MARK_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
    package io.github.nakulov.uidesign.core.mark.definitions

    import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
    import io.github.nakulov.uidesign.runtime.json.OneOfVariant
    import kotlinx.serialization.serializer

    public object MarkSerializer : OneOfSerializer<Mark>(
        serialName = "core/mark/definitions/Mark",
        variants = listOf(
            OneOfVariant.Data(
                name = "blank",
                type = Mark.Blank::class,
                serializer = serializer<Mark.Blank>(),
            ),
        ),
    )
    """
    ```
    ```kotlin
    internal fun makeMarkDeclaration(): Declaration {
        return makeMarkUnion(directory = "core/mark")
    }

    internal fun makeDefinitionMarkDeclaration(): Declaration {
        return makeMarkUnion(directory = "core/mark/definitions")
    }

    internal fun makeDefinitionMarkFile(): TextFile {
        return TextFile(path = "io/github/nakulov/uidesign/core/mark/definitions/Mark.kt", text = DEFINITION_MARK_TEXT)
    }

    internal fun makeDefinitionMarkSerializerFile(): TextFile {
        return TextFile(
            path = "io/github/nakulov/uidesign/core/mark/definitions/MarkSerializer.kt",
            text = DEFINITION_MARK_SERIALIZER_TEXT,
        )
    }

    private fun makeMarkUnion(directory: String): Declaration {
        return Declaration.UnionType(
            name = Name(directory = directory, simple = "Mark"),
            variants = listOf(Variant.Data(name = "blank", fields = emptyList())),
        )
    }
    ```
    `makeMarkUnion` — приватная, поэтому стоит в конце файла, после публичных `make…`; строки обеих констант — без отступа, как у `MARK_TEXT`;
  - в `KotlinOutputSpec.kt` после случая «вариант-объект без полей»:
    ```kotlin
        case(
            arg1 = "oneOf из definitions/ — пакет и serial name по каталогу файла с подпапкой",
            arg2 = listOf(makeDefinitionMarkDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeDefinitionMarkFile(),
                makeDefinitionMarkSerializerFile(),
            ),
        ),
    ```
    Точка входа — та же `makeEntryFile()`, что в случае «вариант-объект без полей»: `Mark` в ней не регистрируется.
- [x] 2. Код: `Name.kt` — файл целиком:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  // Каталог файла контракта от contracts/ хранится отдельно от имени: из него — пакет Kotlin и serial name.
  internal data class Name(
      val directory: String,
      val simple: String,
  )
  ```
  `ContractIndex.kt`:
  ```kotlin
      fun getSourceByName(name: Name): ContractSource = byId.getValue(key = "${name.directory}/${name.simple}")

      fun getName(source: ContractSource): Name = Name(directory = source.directory, simple = source.name)
  ```
  ```kotlin
      // Набор открытого `oneOf` у реализации — тип в её каталоге: `Event` у `Text` — `components/text/TextEvent`.
      fun getSubsetName(owner: ContractSource, open: Name): Name =
          Name(directory = owner.directory, simple = "${owner.name}${open.simple}")
  ```
  `DeclarationLinker.kt:120`:
  ```kotlin
              name = Name(directory = owner.directory, simple = "${owner.name}$INTERACTION_SUFFIX"),
  ```
  `KotlinNames.kt` — комментарий класса (перенесён под `MaxLineLength`):
  ```kotlin
  // Пакет на каталог файла контракта от contracts/: `<база>.<каталог в нижнем регистре через точку>`, рукописные
  // типы — в `<база>.runtime`, машинерия формата JSON — в `<база>.runtime.json`, аннотации документации —
  // в `<база>.runtime.documentation`; свой сериализатор типа — объект `<Тип>Serializer` рядом с типом.
  ```
  функции:
  ```kotlin
      fun getPackage(name: Name): String {
          val directoryPackage = name.directory
              .lowercase()
              .replace(oldChar = '/', newChar = '.')
          return "$basePackage.$directoryPackage"
      }
  ```
  ```kotlin
      // Имя типа в ошибках разбора — путь контракта: `core/component/Component`.
      fun getSerialName(name: Name): String = "${name.directory}/${name.simple}"
  ```
  `RequireCode.kt:203`:
  ```kotlin
              val path = "${union.name.directory}/${union.name.simple}"
  ```
  `ContractSamples.kt`:
  ```kotlin
          val types = declarations.filter { declaration -> isEntityType(declaration) }
              .associateBy { declaration -> declaration.name.directory }
  ```
  ```kotlin
      // Публичный тип сущности — с именем сущности: `components/textField` → `TextField`, `core/event` → `Event`;
      // у типа из `definitions/` последняя папка каталога — не имя сущности.
      private fun isEntityType(declaration: Declaration): Boolean {
          val name = declaration.name
          val folder = name.directory
              .substringAfterLast(delimiter = PATH_SEPARATOR)
          return name.simple == KotlinNames.toPascal(folder)
      }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` — пусто: поведение не изменилось
- [x] 6. Коммит — тесты и код вместе

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: `Name` хранит каталог, пакет каталога с подпапкой — `core.mark.definitions`, serial name — `core/mark/definitions/Mark` (случай `KotlinOutputSpec`), эталоны ABI не изменились
- [x] Крайние случаи обработаны: набор открытого `oneOf` и взаимодействие — в каталоге главного типа (`LinkerSpec` зелёный); спека образцов группирует только публичные типы (`SamplesSpecOutputSpec` зелёный)

## PR 2: ссылки в Python готовы к контракту на любой глубине сущности
**Объём:** `tools/registry/contracts.py`, `tools/bundling/collect.py`, `tools/validation/check_values.py`, `tools/validation/check_contracts.py`, `schemas/contract.schema.json`, `schemas/values.schema.json`, `tests/test_contracts.py`, `tests/test_load.py`, `tests/test_check_contracts.py`, `.coveragerc` (если замер вырос); ≈ 10 файлов. Поведение для текущих данных не меняется: пока идентификатор — `<сущность>/<Имя>`, найденный файл даёт тот же идентификатор, что и запасной, а новый шаблон ссылки пропускает и старые.

### Задача 3: `file_id` вместо `element_id`
- Изменить: `tools/registry/contracts.py:107-110` — `element_id` → `file_id`
- Изменить: `tools/bundling/collect.py:17,52,194` — импорт и вызовы
- Изменить: `tests/test_contracts.py` — тест `file_id`

<!-- Рефакторинг без изменения поведения -->
- [x] 1. Тест под новую сигнатуру: в `tests/test_contracts.py` в импорт `from registry.contracts import …` добавить `file_id` (по алфавиту функций: `expand, file_id, load_registry, theme_roles`) и после `test_kind`:
  ```python
  @pytest.mark.parametrize(
      ("path", "expected"),
      [
          ("contracts/components/text/definitions/TextColor.json", "components/text/definitions/TextColor"),
          ("contracts/core/layout/demos/pinned.json", "core/layout/demos/pinned"),
          ("themes/default/ColorPalette.json", "themes/default/ColorPalette"),
      ],
  )
  def test_file_id(path: str, expected: str) -> None:
      assert file_id(ROOT / path) == expected
  ```
- [x] 2. Код: в `tools/registry/contracts.py` функцию `element_id` заменить:
  ```python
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
  ```
  В `tools/bundling/collect.py`: в импорте `element_id,` → `file_id,`; строка 52 — `"documentation": {file_id(ROOT / path): data for path, data in sorted(repo.elements.items())},`; строка 194 — `return {**example, "demo": file_id(owner.entity / DEMOS / f"{example['demo']}.json")}`.
- [x] 3. Запустить `ruff format` — `N files left unchanged` или `N files reformatted`
- [x] 4. Запустить `pytest tests/test_contracts.py tests/test_collect.py --no-cov` — `N passed`
- [x] 5. Запустить `pytest` — `N passed`, `Required test coverage of 95% reached`
- [x] 6. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 7. Запустить `python3 tools/validate.py` — код выхода 0
- [x] 8. Коммит — тест и код вместе

### Задача 4: `ref_id` с файлами репозитория
- Изменить: `tools/registry/contracts.py:162-185` — `ref_id(file, ref, files)`, индекс `_contracts_by_name`, `theme_roles`; `:363-374` — `Registry.files`, `resolve`
- Изменить: `tools/bundling/collect.py:43,58-88,91-99,123-139,177` — файлы реестра в `ref_id`
- Изменить: `tools/validation/check_values.py:42,176,241` — файлы реестра в `ref_id`
- Изменить: `tools/validation/check_contracts.py:52,89` — файлы репозитория в `ref_id`
- Изменить: `tests/test_contracts.py` — тест `ref_id`

<!-- Рефакторинг без изменения поведения -->
- [x] 1. Тест под новую сигнатуру: в `tests/test_contracts.py` в импорт добавить `ref_id` (`… load_registry, ref_id, theme_roles`) и после `test_file_id`:
  ```python
  REF_FILES = frozenset(
      {
          Path("contracts/components/text/Text.json"),
          Path("contracts/components/text/definitions/TextColor.json"),
          Path("contracts/components/text/definitions/rich/TextRichColor.json"),
          Path("contracts/components/text/samples/TextSampleMax.json"),
          Path("contracts/components/text/docs/README.md"),
      }
  )
  TEXT_FILE = ROOT / "contracts/components/text/Text.json"


  @pytest.mark.parametrize(
      ("file", "ref", "expected"),
      [
          (ROOT / "contracts/components/text/definitions/TextColor.json", "Text", "components/text/Text"),
          (TEXT_FILE, "TextColor", "components/text/TextColor"),
          (TEXT_FILE, "TextRichColor", "components/text/TextRichColor"),
          (TEXT_FILE, "TextSampleMax", "components/text/TextSampleMax"),
          (TEXT_FILE, "Lost", "components/text/Lost"),
          (TEXT_FILE, "core/event/Event", "core/event/Event"),
          (ROOT / "themes/default/Icon.values.json", "IconValue", "themes/default/IconValue"),
      ],
  )
  def test_ref_id(file: Path, ref: str, expected: str) -> None:
      assert ref_id(file, ref, REF_FILES) == expected
  ```
- [x] 2. Код. `tools/registry/contracts.py`: импорт `from functools import cache` (после `from dataclasses import dataclass`); `ref_id` заменить:
  ```python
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
  ```
  `theme_roles`:
  ```python
      return {
          # тема: поиск по contracts/ не нужен
          ref_id(ROOT / path, data["$ref"], frozenset()): list(data["modes"][0]["values"])
          for path, data in values.items()
          if path.parent == DEFAULT_THEME
      }
  ```
  `Registry.__init__` — строка после `self.by_entity = …`:
  ```python
          self.files = frozenset(c.path.relative_to(ROOT) for c in contracts)  # пути контрактов для ref_id
  ```
  `Registry.resolve`:
  ```python
      def resolve(self, contract, ref):  # noqa: ANN001, ANN201, D102
          return self.by_id.get(ref_id(contract.path, ref, self.files)) if isinstance(ref, str) else None
  ```
  `tools/bundling/collect.py`:
  ```python
          "contracts": {
              c.id: _rewrite_refs(c.data, c.path, repo.registry.files) for c in sorted(repo.registry, key=lambda c: c.id)
          },
  ```
  ```python
  def _rewrite_refs(node: Json, file: Path, files: frozenset[Path]) -> Json:
      """Копирует узел: $ref и extends — идентификаторы целевых контрактов (bundle.md, «Контракты»)."""
      if isinstance(node, list):
          return [_rewrite_refs(item, file, files) for item in node]
      if not isinstance(node, dict):
          return node
      result = {}
      for key, item in node.items():
          is_ref = key in ("$ref", "extends") and isinstance(item, str)
          result[key] = ref_id(file, item, files) if is_ref else _rewrite_refs(item, file, files)
      return result
  ```
  В `_values`: перед циклом `files = repo.registry.files`; в цикле `ref_id(file, data["$ref"], files)`, `_rewrite_refs(data["valueType"], file, files)`, `_value(item, file, files)`.
  В `_scale_values`: `"valueType": _rewrite_refs(scale.data["valueType"], scale.path, registry.files),`.
  ```python
  def _value(node: Json, file: Path, files: frozenset[Path]) -> Json:
      """Величина: алиас — ссылкой, пути ресурсов — от корня репозитория (bundle.md, «Значения»)."""
      if not isinstance(node, dict):
          return node
      if "$ref" in node and "value" in node:
          return {"alias": f"{ref_id(file, node['$ref'], files)}#{node['value']}"}
      folder = file.parent.relative_to(ROOT)
      return {key: (folder / item).as_posix() if key == "source" else item for key, item in node.items()}
  ```
  ```python
  def _figma(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, data in sorted(repo.figma.items()):
          file = ROOT / path
          content = {key: item for key, item in data.items() if key != "$ref"}
          result[ref_id(file, data["$ref"], repo.registry.files)] = _rewrite_refs(content, file, repo.registry.files)
      return result
  ```
  В `_manifests`: `owner = repo.registry.by_id[ref_id(ROOT / path, data["$ref"], repo.registry.files)]`.
  `tools/validation/check_values.py`: строки 42, 176, 241 — третьим аргументом `ref_id` добавить `repo.registry.files`: `ref_id(ROOT / path, data["$ref"], repo.registry.files)`, `ref_id(ROOT / path, alias["$ref"], repo.registry.files)`, `ref_id(ROOT / path, kind["$ref"], repo.registry.files)`.
  `tools/validation/check_contracts.py`: строка 52 — `elif id_path(ref_id(ROOT / path, ref, repo.files), repo.files) is None:`; строка 89 — `referenced = {ref_id(ROOT / path, ref, repo.files) for path, _, ref in _refs(repo) if REF.fullmatch(ref)}`.
- [x] 3. Запустить `ruff format` — `N files left unchanged` или `N files reformatted`
- [x] 4. Запустить `pytest` — `N passed`, `Required test coverage of 95% reached`. Если в отчёте `TOTAL` ≥ 96% — `fail_under` в `.coveragerc` поднять до замера с округлением вниз
- [x] 5. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 6. Запустить `python3 tools/validate.py` — код выхода 0
- [x] 7. Коммит — тест и код вместе

### Задача 5: ссылка с `/` — путь любой глубины в схемах и проверке
Правка совместима со старыми ссылками: шаблон пропускает и `<слой>/<сущность>/<Имя>`, поэтому идёт до смены данных в PR 4.
- Изменить: `schemas/contract.schema.json:508-512`, `schemas/values.schema.json:55-59` — `$defs/ref`: шаблон и описание
- Изменить: `tools/validation/check_contracts.py:25-27,47-51` — `REF`, сообщение
- Изменить: `tests/test_load.py` — шаблон `ref` обеих схем
- Изменить: `tests/test_check_contracts.py` — сообщение, ссылка с `definitions/` без ошибки формата

<!-- Изменение поведения -->
- [x] 1. Падающий тест. `tests/test_load.py`: в импорт добавить `from registry.contracts import ROOT` (после `from generation.samples import dumps`); после `test_field_not_allowed_here`:
  ```python
  @pytest.mark.parametrize("schema", ["contract.schema.json", "values.schema.json"])
  @pytest.mark.parametrize(
      "ref",
      [
          "TextColor",
          "components/text/Text",
          "components/text/definitions/TextColor",
          "components/text/definitions/rich/TextRichColor",
      ],
  )
  def test_ref_pattern_allows_file_path(schema: str, ref: str) -> None:
      defs = json.loads((ROOT / "schemas" / schema).read_text(encoding="utf-8"))["$defs"]

      assert list(structure_problems(SIZE, ref, {"$ref": "#/$defs/ref", "$defs": defs})) == []
  ```
  `tests/test_check_contracts.py`: в `test_ref_format_and_target` строка сообщения — `f"{SIZE}: $ref «size»: имя контракта или идентификатор — путь файла от contracts/ без .json "`; после него:
  ```python
  def test_ref_file_path_format() -> None:
      refs = {"oneOf": [{"$ref": "foundation/size/definitions/Label"}]}

      assert [str(problem) for problem in check_refs(repo((SIZE, refs), LABEL))] == []
  ```
- [x] 2. Запустить `pytest tests/test_load.py tests/test_check_contracts.py --no-cov` — падает: `test_ref_pattern_allows_file_path[components/text/definitions/TextColor-…]` — `корень: 'components/text/definitions/TextColor' does not match …`; `test_ref_file_path_format` — ошибка формата `$ref «foundation/size/definitions/Label»: имя контракта или идентификатор <слой>/<сущность>/<Имя>`; `test_ref_format_and_target` — старый текст сообщения
- [x] 3. Минимальный код. В обеих схемах `$defs/ref`:
  ```json
      "ref": {
        "description": "Имя контракта в своей сущности или теме либо идентификатор — путь файла от contracts/ без .json (docs/project/contracts/format.md, «Ссылки на другие контракты»).",
        "type": "string",
        "pattern": "^([a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/([a-z][A-Za-z0-9]*/)*)?[A-Z][A-Za-z0-9]*$"
      },
  ```
  `tools/validation/check_contracts.py`:
  ```python
  # Ссылка: имя контракта в своей сущности или теме либо идентификатор — путь файла от contracts/ без `.json`
  # (docs/project/contracts/format.md, «Ссылки на другие контракты»).
  REF = re.compile(r"([a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/([a-z][A-Za-z0-9]*/)*)?[A-Z][A-Za-z0-9]*")
  ```
  ```python
              yield Problem(
                  path,
                  f"{key} «{ref}»: имя контракта или идентификатор — путь файла от contracts/ без .json "
                  "(docs/project/contracts/format.md, «Ссылки на другие контракты»)",
              )
  ```
- [x] 4. Запустить `pytest tests/test_load.py tests/test_check_contracts.py --no-cov` — `N passed`
- [x] 5. Запустить `python3 tools/sync.py` — код выхода 0 (сопоставление схем в IDE не меняется); `ruff format` — без изменений
- [x] 6. Запустить `pytest` — `Required test coverage of 95% reached`; `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [x] 7. Запустить `python3 tools/validate.py` — код выхода 0 (раскладка схем — JSON-FMT-1)
- [x] 8. Коммит — тест и код вместе

### Приёмка
- [x] Запустить `pytest` — `Required test coverage of` … `reached`
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Что даёт этот PR — проверено: `ref_id` ищет короткое имя по файлам сущности, все вызовы передают файлы; схемы и `REF` пропускают ссылку — путь любой глубины
- [x] Крайние случаи обработаны: образец и README не контракты (`TextSampleMax` — запасной идентификатор), ссылка из темы — в папке темы, ссылка с `/` — как есть; старые ссылки из трёх сегментов по-прежнему проходят схемы

## PR 3: генератор берёт идентификатор и пакет из пути файла
**Объём:** `kotlin/generator` — `ContractSource`, `ContractIndex`, `ContractReader`, их спеки; `kotlin/models/src/desktopTest` — импорты и перенос двух спек; эталоны ABI; ≈ 17 файлов и 4 переноса без правок, кроме `package` и `import`.

### Задача 6: `ContractSource.entity` — два сегмента
- Изменить: `kotlin/generator/.../reading/ContractSource.kt` — `entity` — первые два сегмента
- Изменить: `kotlin/generator/src/test/.../reading/ContractSourceSpec.kt`, `ContractSourceSpecData.kt` — идентификаторы с `definitions/`

<!-- Изменение поведения -->
- [x] 1. Падающий тест. `ContractSourceSpecData.kt`: `SOURCE_HELPER_ID = "components/text/definitions/TextColor"`, новые константы:
  ```kotlin
  const val SOURCE_NESTED_ID = "components/text/definitions/rich/TextRichColor"
  const val SOURCE_DEFINITIONS = "components/text/definitions"
  const val SOURCE_NESTED_DEFINITIONS = "components/text/definitions/rich"
  ```
  `ContractSourceSpec.kt` — наборы целиком:
  ```kotlin
      withGivens(
          nameFn = { case -> "сущность: ${case.arg1}" },
          case(arg1 = SOURCE_PUBLIC_ID, arg2 = SOURCE_ENTITY),
          case(arg1 = SOURCE_HELPER_ID, arg2 = SOURCE_ENTITY),
          case(arg1 = SOURCE_NESTED_ID, arg2 = SOURCE_ENTITY),
      ) { id, expected ->
          shouldReturnTest(expected) {
              makeSource(id).entity
          }
      }

      withGivens(
          nameFn = { case -> "каталог: ${case.arg1}" },
          case(arg1 = SOURCE_PUBLIC_ID, arg2 = SOURCE_ENTITY),
          case(arg1 = SOURCE_HELPER_ID, arg2 = SOURCE_DEFINITIONS),
          case(arg1 = SOURCE_NESTED_ID, arg2 = SOURCE_NESTED_DEFINITIONS),
      ) { id, expected ->
          shouldReturnTest(expected) {
              makeSource(id).directory
          }
      }

      withGivens(
          nameFn = { case -> "имя: ${case.arg1}" },
          case(arg1 = SOURCE_PUBLIC_ID, arg2 = "Text"),
          case(arg1 = SOURCE_HELPER_ID, arg2 = "TextColor"),
          case(arg1 = SOURCE_NESTED_ID, arg2 = "TextRichColor"),
      ) { id, expected ->
          shouldReturnTest(expected) {
              makeSource(id).name
          }
      }
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractSourceSpec*'` — падает: `сущность: components/text/definitions/TextColor` — `expected:<"components/text"> but was:<"components/text/definitions">`
- [x] 3. Минимальный код: `ContractSource.kt` — файл целиком:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  private const val ID_SEPARATOR = "/"
  private const val ENTITY_SEGMENTS = 2

  // Прочитанный контракт: идентификатор — путь файла от contracts/ без `.json`, как у ссылок формата
  // (`components/text/definitions/TextColor`); `behavior` — раздел «Поведение» README сущности,
  // только у главного контракта.
  internal data class ContractSource(
      val id: String,
      val root: Node,
      val isPublic: Boolean,
      val behavior: String? = null,
  ) {

      // Сущность `<слой>/<сущность>`: в ней ищутся короткие ссылки.
      val entity: String
          get() = id.split(ID_SEPARATOR)
              .take(n = ENTITY_SEGMENTS)
              .joinToString(separator = ID_SEPARATOR)

      // Каталог файла от contracts/: из него пакет Kotlin и serial name.
      val directory: String
          get() = id.substringBeforeLast(ID_SEPARATOR)

      val name: String
          get() = id.substringAfterLast(ID_SEPARATOR)
  }
  ```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractSourceSpec*'` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` — пусто: у идентификаторов из трёх сегментов сущность прежняя
- [x] 6. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 7. Коммит — тест и код вместе

### Задача 7: `ContractIndex` — поиск по сущности и имени
- Изменить: `kotlin/generator/.../linking/ContractIndex.kt:12-17,41-45` — `byEntityName`, `findSource`, без `getId`
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/linking/ContractIndexSpec.kt` — разрешение ссылок
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/linking/ContractIndexSpecData.kt` — контракты с идентификаторами-путями

<!-- Изменение поведения: findSource есть, тест компилируется на старом коде -->
- [x] 1. Падающий тест. `ContractIndexSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.ContractSource
  import io.github.nakulov.uidesign.generator.reading.Node
  import kotlinx.serialization.json.JsonObject

  const val INDEX_FILE = "contracts/components/text/Text.json"
  const val INDEX_HELPER_REF = "components/text/definitions/TextColor"
  const val INDEX_OLD_HELPER_REF = "components/text/TextColor"
  const val INDEX_EVENT_REF = "core/event/Event"

  internal fun makeIndexSources(): List<ContractSource> {
      return listOf(
          makeTextSource(),
          makeTextColorSource(),
          makeTextRichColorSource(),
          makeEventSource(),
      )
  }

  internal fun makeTextSource(): ContractSource {
      return makeIndexSource(id = "components/text/Text", isPublic = true)
  }

  internal fun makeTextColorSource(): ContractSource {
      return makeIndexSource(id = INDEX_HELPER_REF, isPublic = false)
  }

  internal fun makeTextRichColorSource(): ContractSource {
      return makeIndexSource(id = "components/text/definitions/rich/TextRichColor", isPublic = false)
  }

  internal fun makeEventSource(): ContractSource {
      return makeIndexSource(id = INDEX_EVENT_REF, isPublic = true)
  }

  private fun makeIndexSource(id: String, isPublic: Boolean): ContractSource {
      return ContractSource(
          id = id,
          root = Node(
              json = JsonObject(content = emptyMap()),
              file = INDEX_FILE,
              place = "",
          ),
          isPublic = isPublic,
      )
  }
  ```
  `ContractIndexSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class ContractIndexSpec : BehaviorSpec({
      withGivens(
          nameFn = { case -> "ссылка: ${case.arg2}" },
          case(arg1 = makeTextColorSource(), arg2 = "Text", arg3 = makeTextSource()),
          case(arg1 = makeTextSource(), arg2 = "TextColor", arg3 = makeTextColorSource()),
          case(arg1 = makeTextSource(), arg2 = "TextRichColor", arg3 = makeTextRichColorSource()),
          case(arg1 = makeTextSource(), arg2 = INDEX_HELPER_REF, arg3 = makeTextColorSource()),
          case(arg1 = makeTextSource(), arg2 = INDEX_EVENT_REF, arg3 = makeEventSource()),
          case(arg1 = makeTextSource(), arg2 = INDEX_OLD_HELPER_REF, arg3 = makeTextColorSource()),
          case(arg1 = makeTextSource(), arg2 = "Lost", arg3 = null),
      ) { from, ref, expected ->
          shouldReturnTest(expected) {
              ContractIndex(makeIndexSources()).findSource(from, ref)
          }
      }
  })
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractIndexSpec*'` — падает на случаях `ссылка: TextColor`, `ссылка: TextRichColor`, `ссылка: components/text/TextColor`: `expected:<ContractSource(id=components/text/definitions/…)> but was:<null>`
- [x] 3. Минимальный код: в `ContractIndex.kt` после `byId`:
  ```kotlin
      // Имена контрактов уникальны во всём contracts/ (files.md, «Структура каталогов»):
      // пара «сущность + имя» однозначна.
      private val byEntityName = sources.associateBy { source -> "${source.entity}/${source.name}" }

      fun findSource(from: ContractSource, ref: String): ContractSource? = if ('/' in ref) {
          // Данные ещё ссылаются на определения без каталога внутри сущности (`components/text/TextColor`): их переводит
          // PR 4 задачи #488, до него старая форма ищется по сущности и имени.
          byId[ref] ?: byEntityName[ref]
      } else {
          byEntityName["${from.entity}/$ref"]
      }
  ```
  Прежний `findSource` и приватную `getId` удалить.
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractIndexSpec*'` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` — пусто: идентификаторы генератора ещё из трёх сегментов
- [x] 6. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 7. Коммит — тест и код вместе

### Задача 8: `ContractReader` — идентификатор — путь файла
- Изменить: `kotlin/generator/.../reading/ContractReader.kt:7-12,20-22,48-56,58-82` — вложенные `definitions/`, идентификатор — путь
- Изменить: `kotlin/generator/src/test/.../reading/ContractReaderSpec.kt`, `ContractReaderSpecData.kt` — идентификаторы определений, случай вложенной папки
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/ProductBanner.kt`, `UiDesignJsonSpecData.kt`, `components/pressable/PressableSpec.kt`, `components/pressable/PressableSpecData.kt`, `foundation/color/ColorRoleSpecData.kt` — импорты
- Перенести: `.../core/layout/LayoutDimensionSpec.kt`, `LayoutDimensionSpecData.kt` → `.../core/layout/definitions/`; `.../components/textfield/TextFieldLinesSpec.kt`, `TextFieldLinesSpecData.kt` → `.../components/textfield/definitions/`
- Изменить: `kotlin/models/api/*/models.api`, `kotlin/renderers/api/*/renderers.api` — `updateKotlinAbi`

<!-- Изменение поведения -->
- [ ] 1. Падающий тест. `ContractReaderSpecData.kt`: в `makeReaderSources` — `id = "foundation/spacing/definitions/SpacingKind"`, в `makeCornersSources` — `id = "foundation/corners/definitions/CornerRadiusScale"`; новые данные:
  ```kotlin
  const val READER_STEP_PATH = "foundation/spacing/definitions/steps/SpacingStep.json"
  const val READER_STEP_TEXT = """{"name": "SpacingStep", "type": "integer", "min": 0}"""
  ```
  ```kotlin
  internal fun makeNestedFiles(): List<TextFile> {
      return listOf(
          TextFile(path = READER_SPACING_PATH, text = READER_SPACING_TEXT),
          TextFile(path = READER_STEP_PATH, text = READER_STEP_TEXT),
          TextFile(path = "foundation/spacing/samples/steps/max.json", text = "[]"),
      )
  }

  internal fun makeNestedSources(): Checked<List<ContractSource>> {
      val spacing = makeIntegerSource(
          id = "foundation/spacing/Spacing",
          name = "Spacing",
          file = "contracts/$READER_SPACING_PATH",
          isPublic = true,
      )
      val step = makeIntegerSource(
          id = "foundation/spacing/definitions/steps/SpacingStep",
          name = "SpacingStep",
          file = "contracts/$READER_STEP_PATH",
          isPublic = false,
      )
      return Checked(value = listOf(spacing, step), problems = emptyList())
  }
  ```
  Закрытая `make…` для повтора (KT-TEST-4) — в конце файла, после публичных:
  ```kotlin
  private fun makeIntegerSource(
      id: String,
      name: String,
      file: String,
      isPublic: Boolean,
  ): ContractSource {
      return ContractSource(
          id = id,
          root = Node(
              json = buildJsonObject {
                  put(key = Constructs.NAME, value = name)
                  put(key = Constructs.TYPE, value = Constructs.INTEGER)
                  put(key = Constructs.MIN, value = 0)
              },
              file = file,
              place = "",
          ),
          isPublic = isPublic,
      )
  }
  ```
  Блоки `Spacing` в `makeReaderSources` не трогаем — у них `behavior` из README и другие данные.
  `ContractReaderSpec.kt` — случай после «главный контракт не по имени каталога и его определение»:
  ```kotlin
          case(
              arg1 = "определение во вложенной папке definitions/, образец во вложенной папке samples/ — не контракт",
              arg2 = makeNestedFiles(),
              arg3 = makeNestedSources(),
          ),
  ```
  `Spacing` без README — `behavior` у него `null`: файла `docs/README.md` в `makeNestedFiles` нет.
- [ ] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractReaderSpec*'` — падает: у определений `id=foundation/spacing/SpacingKind` вместо `foundation/spacing/definitions/SpacingKind`, во вложенном случае нет `SpacingStep`
- [ ] 3. Минимальный код. `ContractReader.kt`: константу `DEFINITION_DEPTH = 4` заменить на `private const val ZONE_INDEX = 2`; комментарий класса:
  ```kotlin
  // Пути — от папки contracts/: <слой>/<сущность>/<Имя>.json — главный контракт
  // и <слой>/<сущность>/definitions/[<папки>/]<Имя>.json (docs/project/contracts/files.md); идентификатор — путь без
  // `.json`. Из README сущности — «Поведение» главного контракта. Неизвестное поле, вид, тип или статус — ошибка с местом,
  // а не пропуск.
  ```
  ```kotlin
      private fun isContract(path: String): Boolean {
          val parts = path.split(PATH_SEPARATOR)
          val isJson = parts.last()
              .endsWith(JSON)
          return when {
              parts.size == ROOT_DEPTH -> isJson && parts.last() !in SERVICE_FILES
              parts.size > ROOT_DEPTH -> isJson && parts[ZONE_INDEX] == DEFINITIONS
              else -> false
          }
      }
  ```
  В `readFile`:
  ```kotlin
          val id = file.path.removeSuffix(JSON)
          val parts = id.split(PATH_SEPARATOR)
  ```
  вместо прежнего `val parts = file.path.removeSuffix(JSON).split(PATH_SEPARATOR)`, и `id = id,` вместо `id = "${parts[0]}/${parts[1]}/${parts.last()}",` в `ContractSource(…)`.
- [ ] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractReaderSpec*'` — `BUILD SUCCESSFUL`
- [ ] 5. Рукописные спеки моделей — типы определений теперь в пакетах `…definitions`:
  - `ProductBanner.kt` и `components/pressable/PressableSpecData.kt` — импорты `core.component.ComponentId`, `core.component.ComponentIndicator`, `core.component.ComponentTestId`, `core.layout.LayoutDimension`, `core.layout.LayoutSizing` → `core.component.definitions.ComponentId`, `core.component.definitions.ComponentIndicator`, `core.component.definitions.ComponentTestId`, `core.layout.definitions.LayoutDimension`, `core.layout.definitions.LayoutSizing` (порядок импортов сохраняется: `…core.component.Component` < `…core.component.definitions…`, `…core.layout.Layout` < `…core.layout.definitions…`); в `PressableSpecData.kt` ещё первым импортом `import io.github.nakulov.uidesign.components.pressable.definitions.PressableStates`;
  - `components/pressable/PressableSpec.kt` — импорт `import io.github.nakulov.uidesign.components.pressable.definitions.PressableStates` после `import io.github.nakulov.kotestkit.shouldThrowWithMessageTest`;
  - `UiDesignJsonSpecData.kt` — импорты `components.container.ContainerArrangement`, `components.container.ContainerHorizontalDistribution`, `components.container.ContainerRowAlignment`, `foundation.color.ThemedColor` → `components.container.definitions.ContainerArrangement`, `components.container.definitions.ContainerHorizontalDistribution`, `components.container.definitions.ContainerRowAlignment`, `foundation.color.definitions.ThemedColor`; блок импортов после правки:
    ```kotlin
    import io.github.nakulov.uidesign.components.container.Container
    import io.github.nakulov.uidesign.components.container.ContainerEvent
    import io.github.nakulov.uidesign.components.container.definitions.ContainerArrangement
    import io.github.nakulov.uidesign.components.container.definitions.ContainerHorizontalDistribution
    import io.github.nakulov.uidesign.components.container.definitions.ContainerRowAlignment
    import io.github.nakulov.uidesign.core.component.component
    import io.github.nakulov.uidesign.core.event.Event
    import io.github.nakulov.uidesign.foundation.color.ColorRole
    import io.github.nakulov.uidesign.foundation.color.definitions.ThemedColor
    ```
  - `foundation/color/ColorRoleSpecData.kt` — импорт `import io.github.nakulov.uidesign.foundation.color.definitions.ThemedColor` перед `import io.github.nakulov.uidesign.runtime.ColorValue`;
  - `core/layout/LayoutDimensionSpec.kt`, `LayoutDimensionSpecData.kt` — `git mv` в `core/layout/definitions/`, `package io.github.nakulov.uidesign.core.layout.definitions`;
  - `components/textfield/TextFieldLinesSpec.kt`, `TextFieldLinesSpecData.kt` — `git mv` в `components/textfield/definitions/`, `package io.github.nakulov.uidesign.components.textfield.definitions`, импорт `components.text.MaxLines` → `components.text.definitions.MaxLines`.
- [ ] 6. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; в `git diff --stat kotlin/models/api kotlin/renderers/api` — классы определений в пакетах `…definitions`
- [ ] 7. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [ ] 8. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`: перенесённые и исправленные спеки моделей компилируются и проходят
- [ ] 9. Коммит — тесты, код, спеки моделей и эталоны ABI вместе

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: идентификатор генератора — путь файла, пакет определения — `…definitions` (эталон ABI), главные типы, наборы и взаимодействия — в прежних пакетах (в диффе эталона их пакеты не меняются)
- [ ] Крайние случаи обработаны: короткая ссылка из определения на главный и во вложенную папку, ссылка с `/` в обеих формах, ненайденная — `null` (`ContractIndexSpec`); образец во вложенной папке `samples/` — не контракт (`ContractReaderSpec`)

## PR 4: идентификатор контракта в Python и данных — точный путь
**Объём:** `tools/registry/contracts.py`, `tools/validation/check_figma.py`, `tools/validate_model.py`, 4 файла `tests/`, 11 файлов данных, `.coveragerc` (если замер вырос); ≈ 19 файлов.

### Задача 9: идентификатор — точный путь в коде и данных
Одна задача: смена идентификатора и перевод данных не работают друг без друга (шаг 11).
- Изменить: `tools/registry/contracts.py` — `Contract.id`, конец `ref_id`, `id_path`, `STATE_TREES`
- Изменить: `tools/validation/check_figma.py:12` — `UNREPRESENTABLE`
- Изменить: `tools/validate_model.py:6` — подсказка формата идентификатора
- Изменить: `tests/test_contracts.py`, `tests/test_collect.py`, `tests/test_check_values.py` — идентификаторы определений, тест `id_path`
- Изменить: `tests/test_check_contracts.py` — ссылка — точный путь
- Изменить: `contracts/components/scrollList/definitions/ScrollListHorizontal.json:8,22`, `ScrollListVertical.json:8,22`, `contracts/components/textField/TextField.json:78`, `contracts/components/textField/definitions/TextFieldColor.json:8,17,27,40`, `PlaceholderColor.json:8,17,27`, `Placeholder.json:8`, `TextFieldMultiLines.json:16`, `contracts/components/text/definitions/TextSpanText.json:33`, `contracts/components/badge/definitions/BadgeContent.json:11`, `themes/default/TypographyRole.values.json:4`, `themes/default/Icon.values.json:4` — `$ref`

<!-- Изменение поведения -->
- [ ] 1. Падающий тест.
  `tests/test_contracts.py`: в импорт добавить `id_path` (`… expand, file_id, id_path, load_registry, ref_id, theme_roles`); в `test_ref_id` ожидания `(TEXT_FILE, "TextColor", "components/text/definitions/TextColor")` и `(TEXT_FILE, "TextRichColor", "components/text/definitions/rich/TextRichColor")`; ключи `by_id`: строки 305, 328, 333, 335 — `"foundation/size/definitions/SizeScale"`, строка 334 — `"foundation/size/definitions/SizeStyle"`, строка 405 — `"foundation/color/definitions/ThemedColor"`; после `test_ref_id`:
  ```python
  ID_FILES = frozenset(
      {
          Path("contracts/components/text/Text.json"),
          Path("contracts/components/text/definitions/TextColor.json"),
          Path("themes/default/ColorPalette.json"),
      }
  )


  @pytest.mark.parametrize(
      ("ident", "expected"),
      [
          ("components/text/Text", Path("contracts/components/text/Text.json")),
          ("components/text/definitions/TextColor", Path("contracts/components/text/definitions/TextColor.json")),
          ("themes/default/ColorPalette", Path("themes/default/ColorPalette.json")),
          ("components/text/TextColor", None),
      ],
  )
  def test_id_path(ident: str, expected: Path | None) -> None:
      assert id_path(ident, ID_FILES) == expected
  ```
  `tests/test_collect.py`: строка 165 — `assert "foundation/spacing/definitions/SpacingScale" not in values`; строка 200 — `"valueType": {"$ref": "foundation/elevation/definitions/ElevationStyle"},`.
  `tests/test_check_values.py`: строка 66 — `{"$ref": "foundation/icon/definitions/IconValue"},`; строка 101 — `assert report({path: size() | {"$ref": "foundation/size/definitions/SizeScale"}}) == [`.
  `tests/test_check_contracts.py`: строки 194 и 198 — `components/image/definitions/ImageSource` вместо `components/image/ImageSource`; после `test_ref_file_path_format` (задача 5):
  ```python
  def test_ref_exact_path() -> None:
      step = ("contracts/foundation/size/definitions/steps/Step.json", {"type": "string"})
      refs = {
          "oneOf": [
              {"$ref": "Step"},
              {"$ref": "foundation/size/definitions/Label"},
              {"$ref": "foundation/size/Label"},
          ]
      }

      assert [str(problem) for problem in check_refs(repo((SIZE, refs), step, LABEL))] == [
          f"{SIZE}: $ref «foundation/size/Label»: контракт не найден",
      ]
  ```
- [ ] 2. Запустить `pytest tests/test_contracts.py tests/test_collect.py tests/test_check_values.py tests/test_check_contracts.py --no-cov` — падает:
  - `test_contracts.py`: `KeyError: 'foundation/size/definitions/SizeScale'` (`test_scale_of_one_of_and_enum`, `test_value_type`), `KeyError: 'foundation/color/definitions/ThemedColor'` (`test_role_variants`), `assert 'components/text/TextColor' == 'components/text/definitions/TextColor'` (`test_ref_id`), `test_id_path[components/text/TextColor-None]` — вернулся путь в `definitions/`;
  - `test_collect.py`: `test_values_from_contract` (строка 165) и `test_scale_colors_by_mode` (строка 200) — ключ и ссылка с `definitions/` не совпадают с идентификатором `foundation/<сущность>/<Имя>`;
  - `test_check_values.py`: `test_icon_drawing`, `test_broken_svg`, `test_resource_missing` (через `icon_report`, строка 66) и `test_helper_has_no_values` (строка 101) — ссылка с `definitions/` не находит контракт, сообщения другие;
  - `test_check_contracts.py`: `test_ref_exact_path` — ошибки `[«Step»: контракт не найден]` вместо `[«foundation/size/Label»: контракт не найден]` (прежний `id_path` не смотрит во вложенную `steps/` и находит старую форму в `definitions/`); `test_inline_only_for_enum` — нет сообщения про `components/image/definitions/ImageSource`.
  Другое падение (в том числе на реальных контрактах) — разобраться до кода
- [ ] 3. Минимальный код. `tools/registry/contracts.py`:
  ```python
  STATE_TREES = {"components/pressable/definitions/PressableStates", "components/textField/definitions/TextFieldStates"}
  ```
  последняя строка `ref_id`:
  ```python
      return f"{area}/{ref}" if found is None else file_id(ROOT / found)
  ```
  ```python
  def id_path(ident: str, files: Collection[Path]) -> Path | None:
      """Находит файл контракта по идентификатору — пути файла от contracts/ или от корня без .json.

      Args:
          ident: Идентификатор контракта.
          files: Файлы репозитория, пути от его корня.

      Returns:
          Путь от корня репозитория или None, если файла нет.
      """
      candidates = (Path("contracts", f"{ident}.json"), Path(f"{ident}.json"))
      return next((path for path in candidates if path in files and is_contract(ROOT / path)), None)
  ```
  ```python
      @property
      def id(self) -> str:
          """Путь файла без .json от contracts/, вне contracts/ — от корня репозитория.

          Идентификация объектов: docs/project/figma/update.md, «Идентификация объектов».
          """
          return file_id(self.path)
  ```
  `tools/validation/check_figma.py:12` — константа без своего теста: `tests/test_check_figma.py` случаев с `EventData` не имеет, правку проверяет `validate.py` на реальных данных (шаг 9: `TextSpanText.json` ссылается на `EventData`):
  ```python
  UNREPRESENTABLE = {"core/event/Event", "core/event/definitions/EventData"}
  ```
  `tools/validate_model.py:6`:
  ```python
  Идентификатор контракта — путь файла от contracts/ без .json, например core/layout/Layout.
  ```
- [ ] 4. Данные — в каждом `$ref` вставить `definitions/` перед именем:
  - `components/container/ContainerVerticalAlignment` → `components/container/definitions/ContainerVerticalAlignment`, `components/container/ContainerHorizontalAlignment` → `components/container/definitions/ContainerHorizontalAlignment` (`ScrollListHorizontal.json`, `ScrollListVertical.json`);
  - `components/text/TextAlignment` → `components/text/definitions/TextAlignment` (`TextField.json`);
  - `components/text/TextColor` → `components/text/definitions/TextColor` (`TextFieldColor.json` ×4, `PlaceholderColor.json` ×3);
  - `components/text/TextContent` → `components/text/definitions/TextContent` (`Placeholder.json`);
  - `components/text/MaxLines` → `components/text/definitions/MaxLines` (`TextFieldMultiLines.json`);
  - `core/event/EventData` → `core/event/definitions/EventData` (`TextSpanText.json`);
  - `components/image/ImageSource` → `components/image/definitions/ImageSource` (`BadgeContent.json`);
  - `foundation/typography/TypographyStyle` → `foundation/typography/definitions/TypographyStyle` (`TypographyRole.values.json`);
  - `foundation/icon/IconValue` → `foundation/icon/definitions/IconValue` (`Icon.values.json`).
- [ ] 5. Запустить `python3 tools/sync.py` — код выхода 0, `git status --short contracts` — только 9 файлов с правкой `$ref`
- [ ] 6. Запустить `ruff format` — `N files left unchanged` или `N files reformatted`
- [ ] 7. Запустить `pytest` — `N passed`, `Required test coverage of 95% reached`. Если в отчёте `TOTAL` ≥ 96% — `fail_under` в `.coveragerc` поднять до замера с округлением вниз
- [ ] 8. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`
- [ ] 9. Запустить `python3 tools/validate.py` — код выхода 0
- [ ] 10. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` — пусто: генератор уже читает ссылки с `/` в новой форме
- [ ] 11. Коммит — тесты, код и данные вместе: идентификатор без данных роняет тесты на реальных контрактах (`load_registry`), данные без идентификатора — `validate.py`

### Приёмка
- [ ] Запустить `pytest` — `Required test coverage of` … `reached`
- [ ] Запустить `python3 tools/validate.py` — код выхода 0
- [ ] Запустить `python3 tools/bundle.py` — код выхода 0
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: в `build/bundle.json` ключ `components/text/definitions/TextColor`, ключа `components/text/TextColor` нет
- [ ] Крайние случаи обработаны: старая ссылка с `/` — «контракт не найден», короткая во вложенную папку найдена (`test_ref_exact_path`), ненайденная ссылка набора — запасной идентификатор (`test_figma_without_own_ref`)

## PR 5: правило «ссылка с `/` — только точный путь» действует везде
**Объём:** `kotlin/generator/.../linking/ContractIndex.kt`, `ContractIndexSpec.kt`, `docs/project/contracts/format.md`, `docs/project/figma/update.md`, `docs/project/architecture/bundle.md`; ≈ 5 файлов. Документы здесь, а не в PR 4: там уже ≈ 19 файлов, с тремя документами — 22, больше лимита блока; промежуточные PR вливаются в long-ветку, в `dev` код и документы приходят вместе.

### Задача 10: `ContractIndex` — без старой формы
- Изменить: `kotlin/generator/.../linking/ContractIndex.kt` — `findSource` для ссылки с `/`
- Изменить: `kotlin/generator/src/test/.../linking/ContractIndexSpec.kt` — старая форма не находится

<!-- Изменение поведения -->
- [ ] 1. Падающий тест: в `ContractIndexSpec.kt` заменить случай `INDEX_OLD_HELPER_REF` из задачи 7 (`arg3 = makeTextColorSource()`) на:
  ```kotlin
          case(arg1 = makeTextSource(), arg2 = INDEX_OLD_HELPER_REF, arg3 = null),
  ```
- [ ] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractIndexSpec*'` — падает: `ссылка: components/text/TextColor` — `expected:<null> but was:<ContractSource(id=components/text/definitions/TextColor, …)>`
- [ ] 3. Минимальный код:
  ```kotlin
      fun findSource(from: ContractSource, ref: String): ContractSource? = if ('/' in ref) {
          byId[ref]
      } else {
          byEntityName["${from.entity}/$ref"]
      }
  ```
- [ ] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractIndexSpec*'` — `BUILD SUCCESSFUL`
- [ ] 5. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`; `kotlin/gradlew -p kotlin updateKotlinAbi` — `git status --short kotlin/models/api kotlin/renderers/api` пусто
- [ ] 6. Коммит — тест и код вместе

### Задача 11: документы — идентификатор — путь файла
- Изменить: `docs/project/contracts/format.md:506-524` — правила 1–2, пример; `:618-621` — пакет Kotlin
- Изменить: `docs/project/figma/update.md:95-117` — правила 2 и 4
- Изменить: `docs/project/architecture/bundle.md:14-17` — правило 1

Тест: не применим — текст документов без логики; проверки языка не применимы.
- [ ] 1. `format.md`, правила ссылок:
  ```markdown
  1. **Имя** без `/` — контракт своей сущности (`<слой>/<сущность>`) на любой глубине её каталога: главный или
     вспомогательное определение из `definitions/` ([Структура каталогов](files.md#структура-каталогов)). Имена
     контрактов уникальны во всём `contracts/`, поэтому имя однозначно. В файле темы имя указывает на внутренний
     контракт этой темы ([Темы](values.md#темы)).
  2. **Идентификатор** с `/` — контракт другой сущности: путь его файла от `contracts/` без `.json`, например
     `components/text/Text` или `components/text/definitions/TextColor`. Перенос или переименование файла меняет
     идентификатор.
  3. Относительные пути (`../`), ведущий `/` и расширение `.json` не используются.
  ```
  в примеры — строка `{ "$ref": "components/text/definitions/TextColor" }`; в «Типы в коде» после первого абзаца:
  ```markdown
  Пакет Kotlin — каталог файла контракта от `contracts/` в нижнем регистре: `components/text/definitions/TextColor.json` —
  `io.github.nakulov.uidesign.components.text.definitions.TextColor`. Перенос файла меняет пакет.
  ```
- [ ] 2. `update.md`, правило 2 — вместо «логический `<слой>/<сущность>/<Имя>` без корня `contracts/` и без `definitions/`»: «путь файла от `contracts/` без `.json`»; таблица примеров не меняется — в ней идентификаторы главных контрактов; правило 4 целиком:
  ```markdown
  4. Идентификатор меняется при любом переносе или переименовании файла контракта, в том числе внутри сущности
     (например, перенос в `definitions/`), и при переименовании слоя или сущности; имя корня `contracts/` его не
     меняет. Объекты со старым идентификатором плагин удаляет как исчезнувшие из контрактов ([Правила](#правила)) и
     создаёт новые: перепривязки нет (#94), связь макетов с прежними объектами рвётся.
  ```
- [ ] 3. `bundle.md`, правило 1:
  ```markdown
  1. Идентификатор контракта — путь его файла от `contracts/` без `.json`, например `components/badge/Badge` и
     `components/badge/definitions/BadgeContent`; у внутреннего контракта темы — путь от корня репозитория без
     `.json`, например `themes/default/ColorPalette` ([Ссылки на другие контракты](../contracts/format.md#ссылки-на-другие-контракты)). Он
     совпадает с ключом `ref` в `sharedPluginData` объектов Figma ([Идентификация объектов](../figma/update.md#идентификация-объектов)).
  ```
- [ ] 4. Запустить `python3 tools/validate.py` — код выхода 0 (проверка ссылок документации)
- [ ] 5. Коммит

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Запустить `pytest` — `Required test coverage of` … `reached`
- [ ] Запустить `python3 tools/validate.py` — код выхода 0
- [ ] Что даёт этот PR — проверено: генератор не находит ссылку с `/` в старой форме, документы описывают идентификатор — путь
- [ ] Крайние случаи обработаны: старая форма — `null` и ошибка «контракт не найден» генератора (`ContractIndexSpec`)
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам
- [ ] Документация: `format.md`, `update.md`, `bundle.md` — обновлены в задаче 11

## Открыто
- нет

## После завершения
- Ручная проверка: собрать набор `python3 tools/bundle.py`, плагин `npm --prefix figma-plugin run build`, импортировать в пустой файл Figma — импорт без ошибок; у объектов, которые плагин создаёт по определениям, в `sharedPluginData` (`uiContracts`, `ref`) — идентификаторы с `definitions/` (какие определения хранят идентификатор в Figma, груминг не проверял — смотреть по файлу).
- PluginTest пересобрать импортом в пустой файл: объекты определений со старыми идентификаторами плагин удалит (#94).
