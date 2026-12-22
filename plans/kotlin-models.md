# Модели Kotlin из контрактов

**Цель:** модели Kotlin генерируются из `contracts/` программой на JVM и собираются в CI на каждом PR, который меняет контракты, схему или `kotlin/`.
**Архитектура:** проект Gradle `kotlin/`: модуль `generator/` (JVM) читает контракты и схему, связывает их в описание типов без Kotlin и выводит Kotlin через KotlinPoet по таблице конструкций; модуль `models/` (KMP: Android и desktop) получает код задачей `generateModels` и компилирует его вместе с рукописным `runtime`. Перед генератором формат получает правило общей величины шкалы (правило 7 «Композиции типов»), и `Elevation.custom` переходит на него.
**Стек:** Kotlin 2.4.21, Gradle 9.8.2, AGP 9.4.1 (`com.android.kotlin.multiplatform.library`), плагин `standards.kotlin` 1.4.0, kotlinx-serialization-json 1.12.0 (дерево `JsonElement`, без плагина сериализации), KotlinPoet 2.5.0, KotestKit 2.3.1, mockk 1.14.9; Python 3 (валидатор), TypeScript (плагин Figma).

---

## Ограничения
- Не трогать: сериализацию моделей — #365, отрисовку — #366, публикацию — #367.
- В генераторе нет имён контрактов: всё, что он знает, — конструкции формата (`Constructs`).
- Сгенерированный код в git не хранится: он в `kotlin/models/build/generated/contracts/commonMain`.
- В `models` проверки (detekt, Kover) — только для рукописного кода: detekt исключает `build/generated`, Kover берёт только пакет `io.github.nakulov.uidesign.runtime`.
- Без `bundleFormat` в `spec-versions.json`: запись `Elevation.custom` меняется без новой версии набора — как в #388.
- Генератор не создаёт файлы иконок и шрифтов.

## Обзор
- Что реализуется: правило общей величины шкалы в формате и валидаторе; `Elevation.custom` по этому правилу; проект Gradle `kotlin/` с генератором и модулем моделей; шаг CI «Модели Kotlin».
- Какую проблему решает, что даёт: модели Kotlin, описанные в README сущностей, не пишутся вручную и не расходятся с контрактами; поломку генерации или компиляции ловит CI.
- Как встраивается: CI-задание `check` после шага «Контракты и значения» собирает `kotlin/` (`./gradlew build`); в PR шаг идёт, только если менялись `contracts/`, `schemas/`, `kotlin/` или `.github/workflows/check.yml`.
- Критерии цели:
  - `kotlin/gradlew -p kotlin build` проходит: генератор с тестами, генерация, компиляция `models` для Android и desktop, тесты моделей.
  - Генератор: при неизвестном поле, виде или типе печатает все ошибки с файлом и местом, ничего не пишет и завершается с кодом 1; при успехе папка вывода заменяется целиком; вывод детерминирован.
  - Статусы Android `released` и `notReleased` генерируются, `willNotBeReleased` пропускается.
  - Шкала с величинами: `sealed interface X { val value: T }`, значения — `data object` с `override val value`, `custom` — `Custom(override val value: T)`; правило 7 проверяет валидатор.
  - `Elevation.custom` записывается `{"custom":{"value":{…}}}`; плагин рисует его как раньше.
  - Шаг CI «Модели Kotlin» в `check`; строки зоны `kotlin/` — в `docs/project/architecture/README.md` и `docs/project/README.md`.

## Контекст
- Задействованные файлы:
  - `tools/validation/check_contracts.py:92-99` — список проверок контракта; `:258` — `_variant_messages`.
  - `tools/registry/contracts.py:430` — `scale`, `:447` — `value_type`, `:357` — `properties`, `:354` — `resolve`.
  - `tests/test_check_contracts.py:408-451` — `between_scales` и тесты `notLessThan` между шкалами.
  - `docs/project/contracts/format.md:532-547` — правила «Композиции типов», `:562-570` — пример Kotlin, `:611` — ссылка на задачи.
  - `contracts/foundation/elevation/Elevation.json`, `README.md`; `figma-plugin/src/render.ts:21`, `:701-709`.
  - `.github/workflows/check.yml` — задание `check`.
- Паттерны: сборка Gradle — по образцу репозитория стандартов (`settings.gradle.kts` с GitHub Packages и `gpr.user`/`gpr.key`, плагины корня `apply false`, `standards { coverageMinBound }`, исключение `MainKt` из Kover); тесты — `BehaviorSpec` и KotestKit, данные — `*SpecData.kt`.
- Зависимости: GitHub Packages (`standards.kotlin`, KotestKit) — локально через `gpr.user`/`gpr.key` в `~/.gradle/gradle.properties`, в CI — `GITHUB_TOKEN` с `packages: read`; Android SDK — `ANDROID_HOME` (есть на раннерах GitHub).

## Структура файлов
Карта пакетов `kotlin/generator` (`io.github.nakulov.uidesign.generator`):
- корень пакета — запуск генерации: `Main`, `Generator`
- `files` — файлы генератора на диске
- `reading` — чтение контрактов и схемы в узлы JSON с местом
- `linking` — связывание контрактов в описание типов без Kotlin
- `emitting` — вывод описания типов в код Kotlin
- Источник структуры: `COM-PKG` — в документации проекта структуры Kotlin нет

Карта пакетов `kotlin/models` (`io.github.nakulov.uidesign`):
- `runtime` — рукописные типы, на которые ссылается сгенерированный код
- `<слой>.<сущность>` — сгенерированные модели, по пакету на папку `contracts/<слой>/<сущность>`
- Источник структуры: решение груминга #364 (пакет на сущность)

Отвечает за общую величину шкалы (PR 1):
- Создать: `contracts/foundation/elevation/definitions/ElevationCustom.json` — вариант `custom` с одним свойством `value`
- Изменить: `contracts/foundation/elevation/Elevation.json` — `custom` ссылается на `ElevationCustom`
- Изменить: `contracts/foundation/elevation/README.md` — состав, запись `custom`, модель Kotlin
- Изменить: `figma-plugin/src/render.ts:21`, `:701-709` — тип и чтение `shadow.custom.value`
- Изменить: `tools/validation/check_contracts.py:97` — проверка `_shared_value_messages`
- Изменить: `tests/test_check_contracts.py:408-451` — случаи общей величины
- Изменить: `docs/project/contracts/format.md:547`, `:562-570`, `:611` — правило 7, пример, ссылка #365
- Порождённые `tools/sync.py` — образцы `samples/` с `custom` тени, если они есть

Отвечает за границу проверки репозитория (PR 1):
- Изменить: `tools/registry/contracts.py:53` — `SKIPPED` с `kotlin`: валидатор и реестр не читают JSON проекта Gradle (данные тестов, `build/`)
- Изменить: `tests/test_load.py:143-150` — `kotlin/` не читается

Отвечает за сборку и чтение (PR 2):
- Создать: `kotlin/settings.gradle.kts`, `kotlin/build.gradle.kts`, `kotlin/gradle/libs.versions.toml` — проект Gradle
- Создать: `kotlin/gradlew`, `kotlin/gradlew.bat`, `kotlin/gradle/wrapper/gradle-wrapper.jar`, `kotlin/gradle/wrapper/gradle-wrapper.properties` — обёртка Gradle 9.8.2
- Создать: `kotlin/generator/build.gradle.kts` — модуль генератора
- Создать: `files/TextFile.kt` — текстовый файл: путь и текст
- Создать: `reading/Constructs.kt` — конструкции формата, которые знает генератор; вход: `Constructs.schema: Map<String, Set<String>>`
- Создать: `reading/Node.kt` — объект JSON с файлом и местом
- Создать: `reading/Problem.kt` — ошибка с файлом и местом; вход: `toLine(): String`
- Создать: `reading/Checked.kt` — результат с ошибками
- Создать: `reading/ContractSource.kt` — прочитанный контракт: идентификатор, корень, публичность
- Создать: `reading/SchemaCheck.kt` — сверка схемы с конструкциями; вход: `findProblems(schema: TextFile): List<Problem>`
- Создать: `reading/ContractReader.kt` — чтение файлов контрактов; вход: `read(files: List<TextFile>): Checked<List<ContractSource>>`
- Создать: `SchemaCheckSpec.kt`, `SchemaCheckSpecData.kt`, `ContractReaderSpec.kt`, `ContractReaderSpecData.kt` — тесты чтения

Отвечает за связывание (PR 3), пакет `linking`:
- Создать: `Name.kt`, `TypeUse.kt`, `Value.kt`, `Bounds.kt`, `Field.kt`, `Variant.kt`, `Declaration.kt` — описание типов без Kotlin
- Создать: `Placement.kt` — где живёт класс объекта: свой, вариант, копия полей
- Создать: `ContractIndex.kt` — поиск контракта по ссылке
- Создать: `ContractGraph.kt` — достижимость, ошибки ссылок, размещение объектов, параметры типа
- Создать: `TypeResolver.kt` — тип места использования
- Создать: `ValueLinker.kt` — значение JSON по типу
- Создать: `FieldLinker.kt` — поля объекта с уточнениями
- Создать: `DeclarationLinker.kt` — описание одного контракта
- Создать: `Linker.kt` — связывание всех контрактов; вход: `makeDeclarations(sources: List<ContractSource>): Checked<List<Declaration>>`
- Создать: `LinkerSpec.kt`, `LinkerSpecData.kt`, `ValueLinkerSpec.kt`, `ValueLinkerSpecData.kt` — тесты связывания
- Изменить: `kotlin/generator/build.gradle.kts` — порог покрытия

Отвечает за вывод Kotlin (PR 4), пакет `emitting`:
- Создать: `KotlinNames.kt` — пакеты и имена Kotlin
- Создать: `TypeNames.kt` — тип KotlinPoet по `TypeUse`
- Создать: `ValueCode.kt` — код значения
- Создать: `RequireCode.kt` — `require` границ
- Создать: `FieldCode.kt` — параметр и свойство поля
- Создать: `ObjectEmitter.kt`, `BaseEmitter.kt`, `EnumEmitter.kt`, `UnionEmitter.kt`, `RoleEmitter.kt`, `NamedEmitter.kt` — по классу на конструкцию
- Создать: `KotlinOutput.kt` — файлы Kotlin по описанию; вход: `KotlinOutput(basePackage, declarations).makeFiles(): List<TextFile>`
- Создать: `KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt`, `ValueCodeSpec.kt`, `ValueCodeSpecData.kt`, `RequireCodeSpec.kt`, `RequireCodeSpecData.kt` — тесты вывода
- Изменить: `kotlin/generator/build.gradle.kts` — KotlinPoet, порог

Отвечает за запуск генератора и модуль моделей (PR 5):
- Создать: `files/GeneratorFiles.kt` — чтение входа и замена вывода; вход: `readContracts()`, `readSchema()`, `replaceOutput(files)`
- Создать: `files/DiskFiles.kt` — то же на диске
- Создать: `Generator.kt` — чтение, связывание, вывод; вход: `Generator(files, basePackage, sections).generate(): List<Problem>`
- Создать: `Main.kt` — точка входа: четыре аргумента, код 1 при ошибках
- Создать: `DiskFilesSpec.kt`, `DiskFilesSpecData.kt`, `DiskFilesSpecTree.kt`, `GeneratorSpec.kt`, `GeneratorSpecData.kt` — тесты
- Создать: `src/test/fixtures/input/…` — три файла дерева входа для `DiskFilesSpec`
- Изменить: `kotlin/generator/build.gradle.kts` — mockk, путь к данным тестов, исключение `MainKt`, порог
- Изменить: `kotlin/settings.gradle.kts` — модуль `models`
- Создать: `kotlin/models/build.gradle.kts` — KMP, задача `generateModels`
- Создать: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/ColorValue.kt`, `Payload.kt` — рукописные типы
- Создать: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/runtime/ColorValueSpec.kt`, `ColorValueSpecData.kt` — граница `argb`

Отвечает за проверку моделей, CI и документацию (PR 6):
- Создать: `kotlin/models/src/desktopTest/…` — спеки поведения сгенерированных моделей
- Изменить: `.github/workflows/check.yml` — шаг «Модели Kotlin», `packages: read`
- Изменить: `docs/project/architecture/README.md`, `docs/project/README.md` — зона `kotlin/`

Пути Kotlin генератора — от `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/` (код) и `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/<тот же пакет>/` (тесты).

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.
- ⚠️ Задача 7: после связывания покрытие было 92.1% при пороге 93 — в `LinkerSpec` добавлен случай `makeToneSources` (KT-TEST-7), порог поднят до 97.
- ⚠️ Задача 8: со спеками плана покрытие было 95.7% при пороге 97 — добавлены случаи (KT-TEST-7): в `KotlinOutputSpec` — базовая модель, перечисление с величиной (KotlinPoet ставит `;` после значений), объект без полей, обобщённый объект с коллекциями; в `RequireCodeSpec` — дробная граница и `notLessThan` у поля без числа; порог поднят до 98.

## Обзор решения
- Подходы: из груминга — генератор на JVM в три шага (чтение → связывание → вывод через таблицу конструкций), модуль `models` KMP, шаг CI в задании `check` с фильтром путей.
- Решения:
  - Общая величина шкалы — правило 7 формата и проверка валидатора: иначе `Spacing.value` не выразить одним полем интерфейса.
  - `Elevation.custom` → `ElevationCustom { value: ElevationStyle }`: шкала тени получает общую величину, как остальные.
  - Связывание отдельно от вывода: описание типов (`Declaration`) не знает Kotlin, вывод не знает JSON.
  - Значения по умолчанию проверяет `validate.py` (шаг CI раньше): связывание значений на нарушении формата падает с файлом и местом, а не собирает ошибки.
  - Сужение `overrides` с одним вариантом — только у `oneOf`: значение `enum` типом Kotlin не бывает.
  - Шаг CI и документация зоны перенесены из PR 5 в PR 6 (изменено при плане): PR 5 упёрся в лимит 20 файлов.
  - Валидатор и реестр не читают `kotlin/` (`SKIPPED`): JSON данных тестов генератора и `build/` — не контракты; иначе `validate.py` падает после первой сборки Gradle.
  - `DiskFiles` проверяется на настоящих папках (`tempdir` и `src/test/fixtures`) с вспомогательными функциями в `DiskFilesSpecTree.kt` — исключение KT-TEST-6, согласовано с пользователем при плане (2026-12-22): адаптер диска не спрятать за интерфейсом, а замену папки целиком без подготовки диска не проверить.
- Как вписывается в систему: `kotlin/` — новая зона рядом с `tools/` и `figma-plugin/`; читает `contracts/` и `schemas/`, ничего в них не пишет.
- Обратная совместимость: запись `Elevation.custom` меняется; данных с `custom` тени в `screens/` и `figma/` нет, образцы обновляет `sync.py`; плагин меняется в том же PR.
- Запасной: генерация JSON-описания Python-скриптом и вывод Kotlin шаблонами — переходим, если KotlinPoet не даёт детерминированный вывод.
- Отклонено:
  - отдельное задание CI `kotlin` с `needs: check` — лишний запуск раннера и второй setup;
  - Kotlin только при слиянии — поломку видно поздно;
  - `on.pull_request.paths` — пропущенное задание блокирует обязательную проверку `check`;
  - плагин `kotlinx.serialization` и JSON KotestKit — это #365;
  - проект Gradle в корне репозитория — корень остаётся за Python и плагином;
  - вывод в `src/commonMain` с `.gitignore` — сгенерированное смешивается с рукописным;
  - вариант, ссылающийся на T напрямую, — теряется имя варианта;
  - `Elevation` без общей величины — шкала тени выпадает из правила.

## Технические детали
- Описание типов (`linking`):
  - `Name(entity, simple)` — `foundation/spacing` и `Spacing`.
  - `TypeUse`: `Primitive(kind)`, `Declared(name, variant, bound)`, `Items(item, isUnique)`, `Parameter`.
  - `Value`: `Literal(kind, json)`, `Single(type)`, `Construct(type, arguments)`.
  - `Declaration`: `ObjectType`, `BaseType`, `EnumType`, `UnionType`, `RoleType`, `NamedType`.
- Размещение объекта (`Placement`, format.md «Типы в коде»): публичный или ни разу не вариант — свой класс; вариант ровно одного `oneOf` — класс варианта (`Appearance.Plain`); вариант нескольких — поля копируются, свой класс — только если на объект ссылается поле.
- Параметр типа: поле со ссылкой на `base` с `defaultsTo` или цель чужого `defaultsTo` — `T`; объект с таким полем — `X<T : Base>`, поле на него — `X<out Base>`.
- Вывод: файл на тип, пакет `io.github.nakulov.uidesign.<слой>.<сущность в нижнем регистре>`, первая строка `// Сгенерировано из contracts/: не править.`, отступ 4 пробела, `public` явно (KotlinPoet), ключевые слова в именах — в обратных кавычках (KotlinPoet `%N`).
- Таблица конструкций:

| Контракт | Kotlin |
|----------|--------|
| `object` | `data class X(…)`, границы — `init { require(…) }`; без полей — `data object X` |
| `base` | `interface X { val … }`; реализация — `override val` |
| `enum` | `enum class X { A, B }`; с `valueType` — `enum class X(val value: T)` |
| `oneOf` | `sealed interface X`; значения `inline` — `data object`, остальные — `data class` |
| `oneOf` со шкалой с величинами | `sealed interface X { val value: T }`, `override val value` |
| `role` | `interface X { val name: String; val value: T }`, при `custom` — `data class Custom(override val value: T) : X` с `name = "custom"` |
| именованный тип | `@JvmInline value class X(val value: T)` с `require` границ |

- Примитивы: `string` — `String`, `boolean` — `Boolean`, `integer` — `Int`, `float` — `Float`, `color` — `runtime.ColorValue`, `payload` — `runtime.Payload`; `array` — `List`, с `uniqueVariants` — `Set`; необязательное поле — `T? = null`.
- Значения: целое — как есть, `float` — `1.5f`/`0f`, `color` — `ColorValue(argb = 0xAARRGGBBL)`, `enum`/значение шкалы — `X.Entry`, объект — `X(поле = …)` только с переданными полями.
- Границы: `min` — `require(x >= m) { "x: меньше m" }`, `exclusiveMin` — `require(x > m) { "x: должно быть больше m" }`, `max` — `require(x <= m) { "x: больше m" }`; необязательное — `x == null || …`. `notLessThan` — `require((a ?: Double.POSITIVE_INFINITY) >= (b ?: Double.NEGATIVE_INFINITY)) { "a: меньше b" }`, число — `x.toDouble()`, `x.value.toDouble()` (именованный тип, шкала с величинами) или `(x as? U.V)?.value?.toDouble()` (числовой вариант `oneOf`); элвис — только у nullable.
- Поток: `Main(contracts, schema, output, package)` → `DiskFiles` → `Generator.generate()`: `SchemaCheck` → `ContractReader` → `Linker` → `KotlinOutput` → `DiskFiles.replaceOutput` (только без ошибок); ошибки — строки `файл, место: сообщение` в stderr и код 1.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: репозиторий контрактов готов к генератору Kotlin
  - [x] Задача 1: `Elevation.custom` с общей величиной
  - [x] Задача 2: правило 7 и проверка валидатора
  - [x] Задача 3: валидатор не читает `kotlin/`
  - [x] Приёмка
- PR 2: проект Gradle читает контракты и сверяет схему
  - [x] Задача 4: проект `kotlin/` и модуль `generator`
  - [x] Задача 5: сверка схемы с конструкциями
  - [x] Задача 6: чтение контрактов
  - [x] Приёмка
- PR 3: контракты связываются в описание типов
  - [x] Задача 7: описание типов, граф, значения и поля контрактов
  - [x] Приёмка
- PR 4: описание типов выводится в Kotlin
  - [x] Задача 8: имена, значения, границы и конструкции Kotlin
  - [x] Приёмка
- PR 5: модели собираются из контрактов задачей Gradle
  - [x] Задача 9: файлы на диске
  - [x] Задача 10: генератор и точка входа
  - [x] Задача 11: модуль `models`, `ColorValue` и `generateModels`
  - [x] Приёмка
- PR 6: поведение моделей проверено в CI
  - [x] Задача 12: поведение сгенерированных моделей
  - [ ] Задача 13: шаг CI «Модели Kotlin»
  - [ ] Задача 14: документация зоны `kotlin/`
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Обновить задачу #364 на GitHub: критерии готовности отмечены по приёмкам.

## PR 1: репозиторий контрактов готов к генератору Kotlin
**Объём:** `contracts/foundation/elevation/` — `custom` по правилу; `figma-plugin/src/render.ts` — чтение новой записи; `tools/validation/check_contracts.py`, `tests/test_check_contracts.py` — проверка правила 7; `docs/project/contracts/format.md` — правило; `tools/registry/contracts.py`, `tests/test_load.py` — `kotlin/` вне проверки; ≈ 10 файлов и порождённые `sync.py`

### Задача 1: `Elevation.custom` с общей величиной
- Создать: `contracts/foundation/elevation/definitions/ElevationCustom.json` — вариант `custom`
- Изменить: `contracts/foundation/elevation/Elevation.json` — ссылка `custom`
- Изменить: `contracts/foundation/elevation/README.md` — состав, запись, модель
- Изменить: `figma-plugin/src/render.ts:21`, `:701-709` — чтение `custom.value`

Тест: не применим — данные контракта и плагин без тестов; проверка формата — `validate.py`, плагина — `typecheck` и `build`.

- [x] 1. Создать `contracts/foundation/elevation/definitions/ElevationCustom.json`:
  ```json
  {
    "name": "ElevationCustom",
    "type": "object",
    "description": "Произвольная тень вне уровней",
    "properties": [
      {
        "name": "value",
        "$ref": "ElevationStyle",
        "required": true,
        "description": "Параметры тени"
      }
    ]
  }
  ```
- [x] 2. В `contracts/foundation/elevation/Elevation.json` второй элемент `oneOf`:
  было
  ```json
      {
        "$ref": "ElevationStyle",
        "name": "custom"
      }
  ```
  стало
  ```json
      {
        "$ref": "ElevationCustom",
        "name": "custom"
      }
  ```
- [x] 3. `contracts/foundation/elevation/README.md`:
  - в таблице «Состав» строку `ElevationStyle` заменить двумя (ширину колонок выровнять):
    ```markdown
    | `definitions/ElevationStyle.json`  | Вспомогательный объект: параметры тени уровня и `custom`.   |
    | `definitions/ElevationCustom.json` | Вспомогательный объект: вариант `custom` с полем `value`.   |
    ```
  - абзац про `custom` после таблицы уровней:
    было `` `custom` — произвольная тень с собственными параметрами `ElevationStyle`; цвет — роль `ColorRole` или пара ``
    стало `` `custom` — произвольная тень: параметры `ElevationStyle` в поле `value`, `{ "custom": { "value": { … } } }`; цвет — роль `ColorRole` или пара ``
  - модель Kotlin:
    ```kotlin
    sealed interface Elevation {
        val value: ElevationStyle

        data object Zero : Elevation {
            override val value = ElevationStyle(
                offsetX = 0f,
                offsetY = 0f,
                blur = 0f,
                color = …,
            )
        }

        data object S : Elevation { … }
        data object M : Elevation { … }
        data object L : Elevation { … }
        data object Xl : Elevation { … }

        data class Custom(override val value: ElevationStyle) : Elevation
    }
    ```
  - абзац под моделью: было «`Custom` несёт собственные параметры.» стало «Величина `value` — у каждого уровня и у `Custom`: код рисует тень по `elevation.value`, не разбирая варианты.»
- [x] 4. `figma-plugin/src/render.ts:21`:
  было `  shadow?: string | { custom: ElevationStyle };`
  стало `  shadow?: string | { custom: { value: ElevationStyle } };`
- [x] 5. `figma-plugin/src/render.ts:701-703`:
  было
  ```ts
      const [kind, value] = variant<ElevationStyle>(plain.shadow);
      if (kind === "custom") {
        const shadow: DropShadowEffect = {
  ```
  стало
  ```ts
      const [kind, custom] = variant<{ value: ElevationStyle }>(plain.shadow);
      if (kind === "custom") {
        const value = custom.value;
        const shadow: DropShadowEffect = {
  ```
- [x] 6. Запустить `python3 tools/sync.py` — пусто или строки «обновлён …»; обновлённые файлы — в этот коммит.
- [x] 7. Запустить `python3 tools/validate.py` — код выхода 0.
- [x] 8. Запустить `python3 tools/bundle.py` — код выхода 0.
- [x] 9. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0.
- [x] 10. Коммит: «`Elevation.custom` — вариант с полем `value`».

### Задача 2: правило 7 и проверка валидатора
- Изменить: `tests/test_check_contracts.py:408-451` — случаи общей величины
- Изменить: `tools/validation/check_contracts.py:97`, после `:268` — `_shared_value_messages`
- Изменить: `docs/project/contracts/format.md:547`, `:562-570`, `:611`

- [x] 1. Падающий тест. В `tests/test_check_contracts.py` после `NUMBER_CUSTOM` (строка 424) добавить константы и помощник, а тесты `test_not_less_than_between_scales` и `test_not_less_than_between_scales_without_number` заменить:
  ```python
  SHARED = "(docs/project/contracts/format.md, «Композиция типов»)"
  CARRIER = "вариант шкалы с величинами — объект с одним свойством value типа valueType"
  INLINE = "inline у шкалы с величинами — перечисление с тем же valueType"
  OTHER = "contracts/foundation/size/definitions/SizeOther.json"
  VALUE_STRING = {"type": "object", "properties": [prop("value", type="string")]}


  def shared_value(kind: object, value: object, *elements: dict, others: tuple[tuple[str, dict], ...] = ()) -> list[str]:
      main = (SIZE, {"type": "oneOf", "oneOf": [{"$ref": "SizeScale", "inline": True}, *elements]})
      scale = (SCALE, {"type": "enum", "valueType": kind, "values": [{"name": "s", "value": value}]})
      return report(main, scale, *others)


  CUSTOM = {"$ref": "SizeCustom", "name": "custom"}


  def test_shared_value() -> None:
      assert shared_value("integer", 8, CUSTOM, others=((SIZE_CUSTOM, NUMBER_CUSTOM),)) == []


  def test_shared_value_of_object() -> None:
      custom = {"type": "object", "properties": [prop("value", **{"$ref": "SizeStyle"})]}
      kind = {"$ref": "SizeStyle"}
      assert shared_value(kind, {"blur": 1}, CUSTOM, others=((SIZE_CUSTOM, custom), STYLE)) == []


  @pytest.mark.parametrize(
      "custom",
      [
          VALUE_STRING,
          {"type": "object", "properties": [prop("amount", type="integer")]},
          {"type": "object", "properties": [prop("value", type="integer"), prop("extra", type="integer")]},
          {"type": "enum", "values": [{"name": "a"}]},
      ],
  )
  def test_shared_value_without_carrier(custom: dict) -> None:
      assert shared_value("integer", 8, CUSTOM, others=((SIZE_CUSTOM, custom),)) == [f"«custom»: {CARRIER} {SHARED}"]


  def test_shared_value_primitive_element() -> None:
      assert shared_value("integer", 8, {"name": "fixed", "type": "integer"}) == [f"«fixed»: {CARRIER} {SHARED}"]


  @pytest.mark.parametrize(
      ("other", "expected"),
      [
          ({"type": "enum", "valueType": "integer", "values": [{"name": "t", "value": 4}]}, []),
          ({"type": "enum", "valueType": "float", "values": [{"name": "t", "value": 1.5}]}, [f"«SizeOther»: {INLINE} {SHARED}"]),
          ({"type": "enum", "values": [{"name": "t"}]}, [f"«SizeOther»: {INLINE} {SHARED}"]),
      ],
  )
  def test_shared_value_other_inline(other: dict, expected: list[str]) -> None:
      assert shared_value("integer", 8, {"$ref": "SizeOther", "inline": True}, others=((OTHER, other),)) == expected


  @pytest.mark.parametrize(
      ("scale_type", "value", "custom"),
      [
          ("integer", 8, NUMBER_CUSTOM),
          ("float", 1.5, {"type": "object", "properties": [prop("value", type="float")]}),
      ],
  )
  def test_not_less_than_between_scales(scale_type: object, value: object, custom: dict) -> None:
      assert between_scales(scale_type, value, custom) == []


  @pytest.mark.parametrize(
      ("scale_type", "value", "custom"),
      [("string", "s", NUMBER_CUSTOM), ("integer", 8, VALUE_STRING)],
  )
  def test_not_less_than_between_scales_with_other_value(scale_type: object, value: object, custom: dict) -> None:
      assert between_scales(scale_type, value, custom) == [f"«custom»: {CARRIER} {SHARED}"]


  @pytest.mark.parametrize("custom", [None, VALUE_STRING])
  def test_not_less_than_between_scales_without_number(custom: dict | None) -> None:
      assert between_scales("string", "s", custom) == [
          f"«high»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}",
          f"«high»: notLessThan только у числа или oneOf с числовым вариантом {BOUNDS}",
      ]


  def test_not_less_than_between_scales_without_value() -> None:
      custom = {"type": "object", "properties": [prop("amount", type="integer")]}
      assert between_scales("string", "s", custom) == [
          f"«custom»: {CARRIER} {SHARED}",
          f"«high»: notLessThan — соседнее числовое свойство этого объекта {BOUNDS}",
          f"«high»: notLessThan только у числа или oneOf с числовым вариантом {BOUNDS}",
      ]
  ```
- [x] 2. Запустить `pytest tests/test_check_contracts.py --no-cov -k "shared_value or between_scales"` — падает: `assert [] == ['«custom»: вариант шкалы с величинами — объект с одним свойством value типа valueType (docs/project/contracts/format.md, «Композиция типов»)']` (и такие же у `fixed`, `SizeOther`).
- [x] 3. Код. В `tools/validation/check_contracts.py`:
  - в кортеж проверок `check_contracts` после `*_variant_messages(repo.registry, contract),` (строка 97) добавить `*_shared_value_messages(repo.registry, contract),`;
  - после `_variant_messages` (после строки 268) добавить:
  ```python
  SHARED = "(docs/project/contracts/format.md, «Композиция типов»)"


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
                  yield f"«{element['$ref']}»: inline у шкалы с величинами — перечисление с тем же valueType {SHARED}"
          elif not ("$ref" in element and target is None) and not _carries_value(registry, target, kind):
              name = element.get("name") or element["$ref"]
              yield f"«{name}»: вариант шкалы с величинами — объект с одним свойством value типа valueType {SHARED}"


  def _scale_kind(registry: Registry, scale: Contract) -> str | Contract | None:
      return registry.value_type(scale) if "valueType" in scale.data else None


  def _carries_value(registry: Registry, target: Contract | None, kind: str | Contract) -> bool:
      if target is None or target.type != "object":
          return False
      props = registry.properties(target)
      if len(props) != 1 or props[0]["name"] != "value":
          return False
      prop = props[0]
      return (registry.resolve(target, prop["$ref"]) if "$ref" in prop else prop.get("type")) == kind
  ```
  Константу `SHARED` поднять к остальным константам модуля, если они вверху файла (`grep -n '^[A-Z_]* = ' tools/validation/check_contracts.py`).
- [x] 4. `docs/project/contracts/format.md`:
  - после правила 6 (строка 547) добавить:
    ```markdown
    7. Если `inline` разворачивает закрытую шкалу с `valueType` ([Перечисления](#перечисления)), величина — общее поле
       сущности: генераторы выпускают его полем `value` родителя, и `notLessThan` читает его без разбора вариантов.
       Тогда остальные элементы ссылаются на объекты с одним свойством `value` типа `valueType` (как `SpacingCustom`),
       а другие перечисления с `inline` — с тем же `valueType`. Элемент с `type` в такой сущности не используется.
    ```
  - пример Kotlin (строки 564-570) заменить:
    ```kotlin
    sealed interface Spacing {
        val value: Int

        data object Zero : Spacing {
            override val value = 0
        }

        data object Xs2 : Spacing {
            override val value = 2
        }

        data class Custom(override val value: Int) : Spacing
    }
    ```
  - строка 611: было «Генератор и разбор — #364 и #356.» стало «Генератор — #364, разбор — #365.»
- [x] 5. Запустить `pytest tests/test_check_contracts.py --no-cov` — `passed`, без `failed`.
- [x] 6. Запустить `python3 tools/validate.py` — код выхода 0 (все шкалы контрактов уже по правилу 7 после задачи 1).
- [x] 7. Запустить `ruff format` (переносит длинные строки теста), затем `ruff format --check` — «files already formatted»; `ruff check` — «All checks passed!»; `pytest` — `passed`, покрытие не ниже `fail_under`.
- [x] 8. Коммит: «Правило 7: общая величина шкалы в `oneOf`» — тест, проверка и формат вместе.

### Задача 3: валидатор не читает `kotlin/`
- Изменить: `tools/registry/contracts.py:53` — `SKIPPED` с `kotlin`; `:131` — описание `is_skipped`
- Изменить: `tests/test_load.py:143-150` — `test_skipped_folders_not_read` с файлами в `kotlin/`

Проект Gradle `kotlin/` (PR 2) держит JSON, которые не контракты: данные тестов генератора и `build/`. `load.py:109` и `load_registry` (`contracts.py:141`) пропускают только то, что пропускает `is_skipped`.

- [x] 1. Падающий тест — в `tests/test_load.py` функцию `test_skipped_folders_not_read` заменить:
  ```python
  def test_skipped_folders_not_read(root: Path) -> None:
      write(root, Path("figma-plugin/package.json"), "{")
      write(root, Path(".idea/a.json"), "{")
      write(root, Path("kotlin/generator/src/test/fixtures/input/contracts/core/sample/Sample.json"), "{")
      write(root, Path("kotlin/models/build/generated/a.json"), "{")

      repo, problems = load(root)

      assert problems == []
      assert {path.parts[0] for path in repo.files} == {"schemas"}
  ```
- [x] 2. Запустить `pytest tests/test_load.py --no-cov -k skipped_folders` — падает: `assert [...] == []` — две ошибки «некорректный JSON» у файлов `kotlin/…`.
- [x] 3. В `tools/registry/contracts.py`:
  было
  ```python
  SKIPPED = {"build", "figma-plugin"}  # верхние каталоги без контрактов
  ```
  стало
  ```python
  SKIPPED = {"build", "figma-plugin", "kotlin"}  # верхние каталоги без контрактов
  ```
  и в `is_skipped`:
  было
  ```python
      """Не файлы репозитория контрактов: скрытые каталоги, производный build/ и плагин со своими JSON (npm, manifest)."""
  ```
  стало
  ```python
      """Не файлы репозитория контрактов: скрытые каталоги, производный build/, плагин и kotlin/ со своими JSON."""
  ```
- [x] 4. Запустить `pytest tests/test_load.py --no-cov` — `passed`, без `failed`.
- [x] 5. Запустить `ruff format --check` — «files already formatted»; `ruff check` — «All checks passed!»; `pytest` — `passed`, покрытие не ниже `fail_under`; `python3 tools/validate.py` — код выхода 0.
- [x] 6. Коммит: «Валидатор не читает проект Gradle kotlin/» — тест и код вместе.

### Приёмка
- [x] Запустить `pytest` — `passed`, код выхода 0
- [x] Запустить `ruff format --check` — код выхода 0
- [x] Запустить `ruff check` — код выхода 0
- [x] Запустить `python3 tools/validate.py` — код выхода 0 (ловит и забытый `sync.py`: `docs/project/README.md`, «Команды»)
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `Spacing`, `Size` и другие шкалы проходят правило 7, `Elevation` — после `ElevationCustom`; JSON в `kotlin/` валидатор не читает
- [x] Крайние случаи обработаны: элемент с `type`, второй `inline` с другим `valueType`, неразрешённая ссылка (молчит — её ловит `check_refs`)
- [x] Документация: `format.md` — правило 7, пример, #365; README `Elevation`
- [x] В «Вручную» PR — сценарий проверки в Figma (`docs/project/figma/check.md`, в открытом PR, до слияния): отрисовать экран с `appearance.plain.shadow = {"custom": {"value": {…}}}` (любые величины `ElevationStyle`, например из `contracts/foundation/elevation/preview.json`) — тень та же, что до PR 1 у записи `{"custom": {…}}`; значение шкалы (`"s"`) рисуется без изменений — ✋ вручную: не автоматизируется, проверяет человек

## PR 2: проект Gradle читает контракты и сверяет схему
**Объём:** `kotlin/` — проект Gradle, обёртка, модуль `generator` с пакетами `files` и `reading`; 20 файлов

Код генератора — от `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/`, тесты — от `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/`.

### Задача 4: проект `kotlin/` и модуль `generator`
- Создать: `kotlin/settings.gradle.kts`, `kotlin/build.gradle.kts`, `kotlin/gradle/libs.versions.toml`, `kotlin/generator/build.gradle.kts`
- Создать: обёртку `kotlin/gradlew`, `kotlin/gradlew.bat`, `kotlin/gradle/wrapper/gradle-wrapper.jar`, `kotlin/gradle/wrapper/gradle-wrapper.properties`
- Создать: `files/TextFile.kt`, `reading/Problem.kt`, `reading/Checked.kt`

Тест: не применим — сборка и типы-данные без логики; проверка — `check` модуля (задачи 5–6 добавляют тесты к этим типам).

- [x] 1. `kotlin/gradle/libs.versions.toml`:
  ```toml
  # Каталог версий проекта kotlin/: генератор моделей и модели.
  [versions]
  kotlin = "2.4.21"
  agp = "9.4.1"
  standards = "1.4.0"
  kotestkit = "2.3.1"
  kotlinpoet = "2.5.0"
  kotlinx-serialization = "1.12.0"
  mockk = "1.14.9"

  [libraries]
  kotestkit = { module = "io.github.nakulov:kotestkit", version.ref = "kotestkit" }
  kotlinpoet = { module = "com.squareup:kotlinpoet", version.ref = "kotlinpoet" }
  kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "kotlinx-serialization" }
  mockk = { module = "io.mockk:mockk", version.ref = "mockk" }

  [plugins]
  android-kotlin-multiplatform-library = { id = "com.android.kotlin.multiplatform.library", version.ref = "agp" }
  kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
  kotlin-multiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
  standards-kotlin = { id = "standards.kotlin", version.ref = "standards" }
  ```
- [x] 2. `kotlin/settings.gradle.kts`:
  ```kotlin
  pluginManagement {
      repositories {
          gradlePluginPortal()
          google()
          mavenCentral()
          // Плагин соглашений standards.kotlin — из GitHub Packages репозитория стандартов.
          maven {
              url = uri(/* path = */ "https://maven.pkg.github.com/Nakulov/engineering-standards")
              credentials {
                  username = providers.gradleProperty(/* propertyName = */ "gpr.user")
                      .orNull
                  password = providers.gradleProperty(/* propertyName = */ "gpr.key")
                      .orNull
              }
          }
      }
  }
  plugins {
      // Версия строкой, а не из gradle/libs.versions.toml: в plugins {} файла settings каталог ещё недоступен.
      id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
  }

  dependencyResolutionManagement {
      repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
      repositories {
          google()
          mavenCentral()

          // KotestKit нужен только тестам; в CI учётные данные — GITHUB_TOKEN с packages: read.
          maven {
              url = uri(/* path = */ "https://maven.pkg.github.com/Nakulov/KotestKit")
              credentials {
                  username = providers.gradleProperty(/* propertyName = */ "gpr.user")
                      .orNull
                  password = providers.gradleProperty(/* propertyName = */ "gpr.key")
                      .orNull
              }
          }
      }
  }

  // Ссылки на модули без строк: projects.generator вместо project(":generator"); опечатку ловит компилятор.
  enableFeaturePreview(/* name = */ "TYPESAFE_PROJECT_ACCESSORS")

  rootProject.name = "ui-design-system"

  include("generator")
  ```
- [x] 3. `kotlin/build.gradle.kts`:
  ```kotlin
  // Плагины модулей — один раз на сборку: без apply false каждый модуль грузит Kotlin Gradle Plugin своим загрузчиком
  // классов, и модули видят разные копии плагина.
  plugins {
      alias(libs.plugins.kotlin.jvm) apply false
      alias(libs.plugins.kotlin.multiplatform) apply false
      alias(libs.plugins.android.kotlin.multiplatform.library) apply false
      alias(libs.plugins.standards.kotlin) apply false
  }
  ```
- [x] 4. `kotlin/generator/build.gradle.kts`:
  ```kotlin
  plugins {
      alias(libs.plugins.kotlin.jvm)
      alias(libs.plugins.standards.kotlin)
  }

  dependencies {
      // Дерево JsonElement без плагина сериализации: генератор читает контракты как дерево, классов под них нет.
      implementation(libs.kotlinx.serialization.json)
      testImplementation(libs.kotestkit)
  }

  // Kotest — на JUnit Platform: плагин standards.kotlin его не включает, без строки Gradle не найдёт спеки.
  tasks.test {
      useJUnitPlatform()
  }

  // Порог — замер после чтения контрактов с округлением вниз (KT-TEST-7). Поднимается, не снижается.
  standards {
      coverageMinBound = 0
  }
  ```
- [x] 5. Обёртка: запустить `/Users/nakulov/.claude/plugins/cache/engineering-standards/engineering-standards/944f57463207/gradlew -p kotlin wrapper --gradle-version 9.8.2` — `BUILD SUCCESSFUL`; появились `kotlin/gradlew`, `kotlin/gradlew.bat`, `kotlin/gradle/wrapper/gradle-wrapper.jar`, `kotlin/gradle/wrapper/gradle-wrapper.properties` (в последнем `gradle-9.8.2-bin.zip`). Падает на `401` при разрешении `standards.kotlin` — нет `gpr.user`/`gpr.key` в `~/.gradle/gradle.properties`: остановиться и сообщить пользователю.
- [x] 6. `files/TextFile.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.files

  internal data class TextFile(
      val path: String,
      val text: String,
  )
  ```
- [x] 7. `reading/Problem.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  internal data class Problem(
      val file: String,
      val place: String,
      val message: String,
  ) {

      fun toLine(): String = if (place.isEmpty()) {
          "$file: $message"
      } else {
          "$file, $place: $message"
      }
  }
  ```
- [x] 8. `reading/Checked.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  internal data class Checked<out T>(
      val value: T,
      val problems: List<Problem>,
  )
  ```
- [x] 9. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`.
- [x] 10. Коммит: «Проект Gradle `kotlin/` и модуль генератора».

### Задача 5: сверка схемы с конструкциями
- Создать: `reading/Constructs.kt` — конструкции формата
- Создать: `reading/SchemaCheck.kt` — сверка разделов схемы
- Создать: `reading/SchemaCheckSpec.kt`, `reading/SchemaCheckSpecData.kt`

- [x] 1. Тест `reading/SchemaCheckSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  const val SCHEMA_PATH = "schemas/contract.schema.json"
  const val SCHEMA_ROOT_POINTER = "/properties"
  const val SCHEMA_KIND_POINTER = "/properties/type/anyOf/0/enum"
  const val SCHEMA_KNOWN_TEXT = """{"properties": {"name": {}, "type": {"anyOf": [{"enum": ["object", "enum"]}]}}}"""
  const val SCHEMA_NEW_TEXT =
      """{"properties": {"name": {}, "alias": {}, "type": {"anyOf": [{"enum": ["object", "enum", "tuple"]}]}}}"""
  const val SCHEMA_NO_SECTION_TEXT = """{"properties": {"name": {}, "type": {}}}"""
  const val SCHEMA_BROKEN_TEXT = "{"

  fun makeSchemaSections(): Map<String, Set<String>> {
      return mapOf(
          SCHEMA_ROOT_POINTER to setOf("name", "type"),
          SCHEMA_KIND_POINTER to setOf("object", "enum"),
      )
  }

  internal fun makeNewSchemaProblems(): List<Problem> {
      return listOf(
          makeSchemaProblem(place = SCHEMA_ROOT_POINTER, message = "генератор не знает «alias»"),
          makeSchemaProblem(place = SCHEMA_KIND_POINTER, message = "генератор не знает «tuple»"),
      )
  }

  internal fun makeNoSectionProblems(): List<Problem> {
      return listOf(makeSchemaProblem(place = SCHEMA_KIND_POINTER, message = "в схеме нет раздела"))
  }

  internal fun makeBrokenSchemaProblems(): List<Problem> {
      return listOf(makeSchemaProblem(place = "", message = "схема — не JSON"))
  }

  private fun makeSchemaProblem(place: String, message: String): Problem {
      return Problem(
          file = SCHEMA_PATH,
          place = place,
          message = message,
      )
  }
  ```
  `reading/SchemaCheckSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.kotest.core.spec.style.BehaviorSpec

  class SchemaCheckSpec : BehaviorSpec({
      withGivens(
          nameFn = { case -> "схема: ${case.arg1}" },
          case(
              arg1 = "разделы совпадают",
              arg2 = SCHEMA_KNOWN_TEXT,
              arg3 = emptyList<Problem>(),
          ),
          case(
              arg1 = "новый ключ и новый вид",
              arg2 = SCHEMA_NEW_TEXT,
              arg3 = makeNewSchemaProblems(),
          ),
          case(
              arg1 = "раздела нет",
              arg2 = SCHEMA_NO_SECTION_TEXT,
              arg3 = makeNoSectionProblems(),
          ),
          case(
              arg1 = "не JSON",
              arg2 = SCHEMA_BROKEN_TEXT,
              arg3 = makeBrokenSchemaProblems(),
          ),
      ) { _, text, expected ->
          shouldReturnTest(expected) {
              SchemaCheck(makeSchemaSections()).findProblems(TextFile(path = SCHEMA_PATH, text = text))
          }
      }
  })
  ```
- [x] 2. Код `reading/Constructs.kt` — все конструкции формата, которые знает генератор, и разделы схемы, где они перечислены:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  // Конструкции формата контрактов (docs/project/contracts/format.md), которые знает генератор.
  internal object Constructs {

      const val NAME = "name"
      const val TYPE = "type"
      const val REF = "\$ref"
      const val DESCRIPTION = "description"
      const val SAMPLE = "sample"
      const val RELEASE_VERSIONS = "releaseVersions"
      const val PROPERTIES = "properties"
      const val VALUES = "values"
      const val ONE_OF = "oneOf"
      const val VALUE_TYPE = "valueType"
      const val CUSTOM = "custom"
      const val EXTENDS = "extends"
      const val OVERRIDES = "overrides"
      const val MIN = "min"
      const val EXCLUSIVE_MIN = "exclusiveMin"
      const val MAX = "max"
      const val NOT_LESS_THAN = "notLessThan"
      const val REQUIRED = "required"
      const val ITEMS = "items"
      const val UNIQUE_VARIANTS = "uniqueVariants"
      const val DEFAULT = "default"
      const val DEFAULTS_TO = "defaultsTo"
      const val VARIANTS = "variants"
      const val INLINE = "inline"
      const val VALUE = "value"
      const val STATUS = "status"
      const val VERSION = "version"
      const val ANDROID = "android"
      const val WILL_NOT_BE_RELEASED = "willNotBeReleased"
      const val OBJECT = "object"
      const val BASE = "base"
      const val ENUM = "enum"
      const val ROLE = "role"
      const val ARRAY = "array"
      const val STRING = "string"
      const val BOOLEAN = "boolean"
      const val INTEGER = "integer"
      const val FLOAT = "float"
      const val COLOR = "color"
      const val PAYLOAD = "payload"

      val rootKeys = setOf(
          NAME,
          TYPE,
          DESCRIPTION,
          SAMPLE,
          RELEASE_VERSIONS,
          PROPERTIES,
          VALUES,
          ONE_OF,
          VALUE_TYPE,
          CUSTOM,
          EXTENDS,
          OVERRIDES,
          MIN,
          EXCLUSIVE_MIN,
          MAX,
      )
      val kinds = setOf(
          OBJECT,
          BASE,
          ENUM,
          ONE_OF,
          ROLE,
      )
      val named = setOf(
          STRING,
          INTEGER,
          FLOAT,
      )
      val primitives = setOf(
          STRING,
          BOOLEAN,
          INTEGER,
          FLOAT,
          COLOR,
          PAYLOAD,
      )
      val propertyKeys = setOf(
          NAME,
          TYPE,
          REF,
          MIN,
          EXCLUSIVE_MIN,
          MAX,
          NOT_LESS_THAN,
          DESCRIPTION,
          REQUIRED,
          ITEMS,
          UNIQUE_VARIANTS,
          DEFAULT,
          DEFAULTS_TO,
          SAMPLE,
          RELEASE_VERSIONS,
      )
      val overrideKeys = setOf(
          NAME,
          VARIANTS,
          DEFAULT,
      )
      val itemKeys = setOf(TYPE, REF)
      val valueKeys = setOf(
          NAME,
          DESCRIPTION,
          VALUE,
          RELEASE_VERSIONS,
      )
      val elementKeys = setOf(
          REF,
          TYPE,
          INLINE,
          NAME,
          MIN,
          EXCLUSIVE_MIN,
          MAX,
          SAMPLE,
          RELEASE_VERSIONS,
      )
      val referenceKeys = setOf(REF)
      val platforms = setOf(
          "figma",
          ANDROID,
          "ios",
      )
      val versionedKeys = setOf(STATUS, VERSION)
      val statuses = setOf(
          "released",
          "notReleased",
          WILL_NOT_BE_RELEASED,
      )

      // Разделы схемы контракта (указатель JSON) и что генератор в них знает.
      val schema: Map<String, Set<String>> = mapOf(
          "/properties" to rootKeys,
          "/properties/type/anyOf/0/enum" to kinds,
          "/\$defs/namedType/enum" to named,
          "/\$defs/primitiveType/enum" to primitives,
          "/\$defs/property/properties" to propertyKeys,
          "/\$defs/override/properties" to overrideKeys,
          "/\$defs/arrayItems/properties" to itemKeys,
          "/\$defs/enumValue/properties" to valueKeys,
          "/\$defs/oneOfItem/properties" to elementKeys,
          "/\$defs/valueType/anyOf/1/properties" to referenceKeys,
          "/\$defs/releaseVersions/properties" to platforms,
          "/\$defs/versionedStatus/anyOf/1/properties" to versionedKeys,
          "/\$defs/status/enum" to statuses,
      )
  }
  ```
  `reading/SchemaCheck.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import io.github.nakulov.uidesign.generator.files.TextFile
  import kotlinx.serialization.json.Json
  import kotlinx.serialization.json.JsonArray
  import kotlinx.serialization.json.JsonElement
  import kotlinx.serialization.json.JsonObject
  import kotlinx.serialization.json.JsonPrimitive

  private const val NOT_JSON = "схема — не JSON"
  private const val MISSING = "в схеме нет раздела"

  // Сверяет разделы схемы контракта с конструкциями генератора: новое в формате — ошибка, а не молчаливый пропуск.
  internal class SchemaCheck(
      private val sections: Map<String, Set<String>>,
  ) {

      fun findProblems(schema: TextFile): List<Problem> {
          val json = runCatching { Json.parseToJsonElement(schema.text) }
              .getOrNull()
              ?: return listOf(
                  Problem(
                      file = schema.path,
                      place = "",
                      message = NOT_JSON,
                  ),
              )
          return sections.flatMap { (pointer, known) ->
              findSectionProblems(
                  json = json,
                  file = schema.path,
                  pointer = pointer,
                  known = known,
              )
          }
      }

      private fun findSectionProblems(
          json: JsonElement,
          file: String,
          pointer: String,
          known: Set<String>,
      ): List<Problem> {
          val names = findNames(findSection(json, pointer))
              ?: return listOf(
                  Problem(
                      file = file,
                      place = pointer,
                      message = MISSING,
                  ),
              )
          return (names - known).map { name ->
              Problem(
                  file = file,
                  place = pointer,
                  message = "генератор не знает «$name»",
              )
          }
      }

      private fun findSection(json: JsonElement, pointer: String): JsonElement? = pointer.split('/')
          .drop(n = 1)
          .fold<String, JsonElement?>(initial = json) { node, segment ->
              when (node) {
                  is JsonObject -> node[segment]
                  is JsonArray -> segment.toIntOrNull()?.let { index -> node.getOrNull(index) }
                  else -> null
              }
          }

      private fun findNames(section: JsonElement?): Set<String>? = when (section) {
          is JsonObject -> section.keys
          is JsonArray -> section.mapNotNull { item -> (item as? JsonPrimitive)?.content }.toSet()
          else -> null
      }
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*SchemaCheckSpec*'` — `BUILD SUCCESSFUL`.
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`.
- [x] 5. Коммит: «Генератор сверяет схему контракта со своими конструкциями».

### Задача 6: чтение контрактов
- Создать: `reading/Node.kt`, `reading/ContractSource.kt`, `reading/ContractReader.kt`
- Создать: `reading/ContractReaderSpec.kt`, `reading/ContractReaderSpecData.kt`

- [x] 1. Тест `reading/ContractReaderSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import io.github.nakulov.uidesign.generator.files.TextFile
  import kotlinx.serialization.json.addJsonObject
  import kotlinx.serialization.json.buildJsonObject
  import kotlinx.serialization.json.put
  import kotlinx.serialization.json.putJsonArray

  const val READER_SPACING_PATH = "foundation/spacing/Spacing.json"
  const val READER_KIND_PATH = "foundation/spacing/definitions/SpacingKind.json"
  const val READER_SPACING_TEXT = """{"name": "Spacing", "type": "integer", "min": 0}"""
  const val READER_KIND_TEXT =
      """{"name": "SpacingKind", "type": "enum", "values": [{"name": "zero", "description": "Ноль"}]}"""
  const val READER_BAD_FILE = "contracts/core/bad/Bad.json"
  const val READER_BAD_TEXT = """{"name": "Bad", "type": "tuple", "alias": 1,
      "properties": [{"name": "a", "type": "list", "items": {"type": "int"}, "hint": 1}],
      "oneOf": [{"name": "b", "type": "integer", "tag": 1}],
      "valueType": {"kind": 1},
      "releaseVersions": {"android": "soon", "web": "released"}}"""

  internal fun makeReaderFiles(): List<TextFile> {
      return listOf(
          TextFile(path = READER_KIND_PATH, text = READER_KIND_TEXT),
          TextFile(path = READER_SPACING_PATH, text = READER_SPACING_TEXT),
          TextFile(path = "foundation/spacing/figma.json", text = "[]"),
          TextFile(path = "foundation/spacing/samples/max.json", text = "[]"),
          TextFile(path = "foundation/spacing/README.md", text = "# Spacing"),
      )
  }

  internal fun makeReaderSources(): Checked<List<ContractSource>> {
      val spacing = ContractSource(
          id = "foundation/spacing/Spacing",
          root = Node(
              json = buildJsonObject {
                  put(key = "name", value = "Spacing")
                  put(key = "type", value = "integer")
                  put(key = "min", value = 0)
              },
              file = "contracts/$READER_SPACING_PATH",
              place = "",
          ),
          isPublic = true,
      )
      val kind = ContractSource(
          id = "foundation/spacing/SpacingKind",
          root = Node(
              json = buildJsonObject {
                  put(key = "name", value = "SpacingKind")
                  put(key = "type", value = "enum")
                  putJsonArray(key = "values") {
                      addJsonObject {
                          put(key = "name", value = "zero")
                          put(key = "description", value = "Ноль")
                      }
                  }
              },
              file = "contracts/$READER_KIND_PATH",
              place = "",
          ),
          isPublic = false,
      )
      return Checked(value = listOf(spacing, kind), problems = emptyList())
  }

  internal fun makeBadFiles(): List<TextFile> {
      return listOf(
          TextFile(path = "core/bad/Bad.json", text = READER_BAD_TEXT),
          TextFile(path = "core/broken/Broken.json", text = "[]"),
      )
  }

  internal fun makeBadSources(): Checked<List<ContractSource>> {
      return Checked(value = emptyList(), problems = makeBadProblems())
  }

  private fun makeBadProblems(): List<Problem> {
      return listOf(
          makeBadProblem(place = "alias", message = "неизвестное поле «alias»"),
          makeBadProblem(place = "type", message = "неизвестное значение «tuple»"),
          makeBadProblem(place = "properties[0].hint", message = "неизвестное поле «hint»"),
          makeBadProblem(place = "properties[0].type", message = "неизвестное значение «list»"),
          makeBadProblem(place = "properties[0].items.type", message = "неизвестное значение «int»"),
          makeBadProblem(place = "oneOf[0].tag", message = "неизвестное поле «tag»"),
          makeBadProblem(place = "valueType.kind", message = "неизвестное поле «kind»"),
          makeBadProblem(place = "releaseVersions.web", message = "неизвестное поле «web»"),
          makeBadProblem(place = "releaseVersions.android", message = "неизвестное значение «soon»"),
          Problem(
              file = "contracts/core/broken/Broken.json",
              place = "",
              message = "не JSON-объект",
          ),
      )
  }

  private fun makeBadProblem(place: String, message: String): Problem {
      return Problem(
          file = READER_BAD_FILE,
          place = place,
          message = message,
      )
  }
  ```
  `reading/ContractReaderSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class ContractReaderSpec : BehaviorSpec({
      withGivens(
          nameFn = { case -> "файлы: ${case.arg1}" },
          case(
              arg1 = "контракт, определение, служебные файлы и образцы",
              arg2 = makeReaderFiles(),
              arg3 = makeReaderSources(),
          ),
          case(
              arg1 = "неизвестные поля, виды и статусы, файл не объект — только ошибки",
              arg2 = makeBadFiles(),
              arg3 = makeBadSources(),
          ),
      ) { _, files, expected ->
          shouldReturnTest(expected) {
              ContractReader().read(files)
          }
      }
  })
  ```
- [x] 2. Код `reading/Node.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import kotlinx.serialization.json.JsonArray
  import kotlinx.serialization.json.JsonElement
  import kotlinx.serialization.json.JsonObject
  import kotlinx.serialization.json.JsonPrimitive
  import kotlinx.serialization.json.booleanOrNull
  import kotlinx.serialization.json.doubleOrNull

  // Объект JSON контракта с файлом и местом в нём: по ним ошибка указывает, что исправить.
  internal data class Node(
      val json: JsonObject,
      val file: String,
      val place: String,
  ) {

      val keys: Set<String>
          get() = json.keys

      // Статус Android `willNotBeReleased`: генератор такое не выпускает (docs/project/contracts/release.md).
      val isSkipped: Boolean
          get() {
              val android = findChild(Constructs.RELEASE_VERSIONS)?.findElement(Constructs.ANDROID)
              val status = (android as? JsonObject)?.get(Constructs.STATUS) ?: android
              return (status as? JsonPrimitive)?.content == Constructs.WILL_NOT_BE_RELEASED
          }

      fun findElement(key: String): JsonElement? = json[key]

      fun findString(key: String): String? = (json[key] as? JsonPrimitive)?.takeIf { primitive -> primitive.isString }
          ?.content

      fun getText(key: String): String = findString(key) ?: error(message = "$file, ${getPlace(key)}: нет строки")

      fun isFlag(key: String): Boolean = (json[key] as? JsonPrimitive)?.booleanOrNull == true

      fun findNumber(key: String): Double? = (json[key] as? JsonPrimitive)?.doubleOrNull

      fun findChild(key: String): Node? = (json[key] as? JsonObject)?.let { obj ->
          Node(
              json = obj,
              file = file,
              place = getPlace(key),
          )
      }

      fun getChild(key: String): Node = findChild(key) ?: error(message = "$file, ${getPlace(key)}: нет объекта")

      fun getChildren(key: String): List<Node> = (json[key] as? JsonArray).orEmpty()
          .mapIndexedNotNull { index, item ->
              (item as? JsonObject)?.let { obj ->
                  Node(
                      json = obj,
                      file = file,
                      place = getPlace(key = "$key[$index]"),
                  )
              }
          }

      fun makeProblem(message: String, key: String? = null): Problem = Problem(
          file = file,
          place = key?.let { name -> getPlace(name) } ?: place,
          message = message,
      )

      private fun getPlace(key: String): String = if (place.isEmpty()) {
          key
      } else {
          "$place.$key"
      }
  }
  ```
  `reading/ContractSource.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  // Прочитанный контракт: идентификатор `<слой>/<сущность>/<Имя>` — как у ссылок формата.
  internal data class ContractSource(
      val id: String,
      val root: Node,
      val isPublic: Boolean,
  ) {

      val entity: String
          get() = id.substringBeforeLast(delimiter = '/')

      val name: String
          get() = id.substringAfterLast(delimiter = '/')
  }
  ```
  `reading/ContractReader.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import io.github.nakulov.uidesign.generator.files.TextFile
  import kotlinx.serialization.json.Json
  import kotlinx.serialization.json.JsonObject

  private const val JSON = ".json"
  private const val DEFINITIONS = "definitions"
  private const val ROOT_DEPTH = 3
  private const val DEFINITION_DEPTH = 4
  private const val NOT_OBJECT = "не JSON-объект"
  private val SERVICE_FILES = setOf(
      "figma.json",
      "docs.json",
      "preview.json",
  )

  // Пути — от папки contracts/: <слой>/<сущность>/<Имя>.json и <слой>/<сущность>/definitions/<Имя>.json
  // (docs/project/contracts/files.md). Неизвестное поле, вид, тип или статус — ошибка с местом, а не пропуск.
  internal class ContractReader {

      fun read(files: List<TextFile>): Checked<List<ContractSource>> {
          val read = files.filter { file -> isContract(file.path) }
              .sortedBy { file -> file.path }
              .map { file -> readFile(file) }
          val problems = read.flatMap { checked -> checked.problems }
          // С ошибками контракты дальше не идут: генератор печатает ошибки и ничего не пишет.
          val sources = if (problems.isEmpty()) {
              read.mapNotNull { checked -> checked.value }
          } else {
              emptyList()
          }
          return Checked(value = sources, problems = problems)
      }

      private fun isContract(path: String): Boolean {
          val parts = path.split('/')
          val isJson = parts.last().endsWith(JSON)
          return when (parts.size) {
              ROOT_DEPTH -> isJson && parts.last() !in SERVICE_FILES
              DEFINITION_DEPTH -> isJson && parts[2] == DEFINITIONS
              else -> false
          }
      }

      private fun readFile(file: TextFile): Checked<ContractSource?> {
          val path = "contracts/${file.path}"
          val json = runCatching { Json.parseToJsonElement(file.text) }
              .getOrNull() as? JsonObject
              ?: return Checked(value = null, problems = listOf(makeNotObjectProblem(path)))
          val parts = file.path.removeSuffix(JSON).split('/')
          val root = Node(
              json = json,
              file = path,
              place = "",
          )
          val entityName = parts[1].replaceFirstChar { char -> char.uppercaseChar() }
          val source = ContractSource(
              id = "${parts[0]}/${parts[1]}/${parts.last()}",
              root = root,
              isPublic = parts.size == ROOT_DEPTH && parts.last() == entityName,
          )
          return Checked(value = source, problems = findRootProblems(root))
      }

      private fun makeNotObjectProblem(path: String): Problem = Problem(
          file = path,
          place = "",
          message = NOT_OBJECT,
      )

      private fun findRootProblems(root: Node): List<Problem> = findKeyProblems(root, Constructs.rootKeys) +
          findTypeProblems(root, Constructs.kinds + Constructs.named) +
          root.getChildren(Constructs.PROPERTIES).flatMap { prop -> findPropertyProblems(prop) } +
          root.getChildren(Constructs.OVERRIDES).flatMap { item -> findKeyProblems(item, Constructs.overrideKeys) } +
          root.getChildren(Constructs.VALUES).flatMap { value -> findValueProblems(value) } +
          root.getChildren(Constructs.ONE_OF).flatMap { element -> findElementProblems(element) } +
          findValueTypeProblems(root) +
          findReleaseProblems(root)

      private fun findPropertyProblems(prop: Node): List<Problem> {
          val itemProblems = prop.findChild(Constructs.ITEMS)
              ?.let { items ->
                  findKeyProblems(items, Constructs.itemKeys) + findTypeProblems(items, Constructs.primitives)
              }
              .orEmpty()
          return findKeyProblems(prop, Constructs.propertyKeys) +
              findTypeProblems(prop, Constructs.primitives + Constructs.ARRAY) +
              itemProblems +
              findReleaseProblems(prop)
      }

      private fun findValueProblems(value: Node): List<Problem> =
          findKeyProblems(value, Constructs.valueKeys) + findReleaseProblems(value)

      private fun findElementProblems(element: Node): List<Problem> = findKeyProblems(element, Constructs.elementKeys) +
          findTypeProblems(element, Constructs.primitives) +
          findReleaseProblems(element)

      private fun findValueTypeProblems(root: Node): List<Problem> {
          val reference = root.findChild(Constructs.VALUE_TYPE)
          return if (reference == null) {
              findChoiceProblems(
                  root,
                  Constructs.VALUE_TYPE,
                  Constructs.primitives,
              )
          } else {
              findKeyProblems(reference, Constructs.referenceKeys)
          }
      }

      private fun findReleaseProblems(node: Node): List<Problem> {
          val release = node.findChild(Constructs.RELEASE_VERSIONS) ?: return emptyList()
          return findKeyProblems(release, Constructs.platforms) +
              release.keys.flatMap { platform -> findStatusProblems(release, platform) }
      }

      private fun findStatusProblems(release: Node, platform: String): List<Problem> {
          val versioned = release.findChild(platform)
          return if (versioned == null) {
              findChoiceProblems(
                  release,
                  platform,
                  Constructs.statuses,
              )
          } else {
              findKeyProblems(versioned, Constructs.versionedKeys) +
                  findChoiceProblems(
                      versioned,
                      Constructs.STATUS,
                      Constructs.statuses,
                  )
          }
      }

      private fun findKeyProblems(node: Node, known: Set<String>): List<Problem> =
          (node.keys - known).map { key -> node.makeProblem(message = "неизвестное поле «$key»", key = key) }

      private fun findTypeProblems(node: Node, allowed: Set<String>): List<Problem> = findChoiceProblems(
          node,
          Constructs.TYPE,
          allowed,
      )

      private fun findChoiceProblems(
          node: Node,
          key: String,
          allowed: Set<String>,
      ): List<Problem> {
          val choice = node.findString(key) ?: return emptyList()
          return if (choice in allowed) {
              emptyList()
          } else {
              listOf(node.makeProblem(message = "неизвестное значение «$choice»", key = key))
          }
      }
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractReaderSpec*'` — `BUILD SUCCESSFUL`.
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`. Затем `kotlin/gradlew -p kotlin :generator:koverLog` — строка `application line coverage: N%`; в `kotlin/generator/build.gradle.kts` записать `coverageMinBound = N` с округлением вниз и снова `:generator:check` — `BUILD SUCCESSFUL`.
- [x] 5. Коммит: «Генератор читает контракты с местом ошибки».

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: проект `kotlin/` собирается, чтение и сверка схемы покрыты тестами
- [x] Крайние случаи обработаны: служебные файлы и образцы пропущены, файл не объект, статус строкой и объектом
- [x] Документация: не нужна — зону `kotlin/` описывает PR 6

## PR 3: контракты связываются в описание типов
**Объём:** `kotlin/generator/…/linking/` — описание типов и связывание, тесты; `kotlin/generator/build.gradle.kts` — порог; 20 файлов

### Задача 7: описание типов, граф, значения и поля контрактов
- Создать: `linking/Name.kt`, `linking/TypeUse.kt`, `linking/Value.kt`, `linking/Bounds.kt`, `linking/Field.kt`, `linking/Variant.kt`, `linking/Declaration.kt`, `linking/Placement.kt` — типы-данные
- Создать: `linking/ContractIndex.kt`, `linking/ContractGraph.kt`, `linking/TypeResolver.kt`
- Создать: `linking/ValueLinker.kt`, `linking/FieldLinker.kt`, `linking/DeclarationLinker.kt`, `linking/Linker.kt`
- Создать: `linking/ValueLinkerSpec.kt`, `linking/ValueLinkerSpecData.kt`, `linking/LinkerSpec.kt`, `linking/LinkerSpecData.kt`
- Изменить: `kotlin/generator/build.gradle.kts` — порог

Тест: `ValueLinkerSpec` (шаг 5) и `LinkerSpec` (шаг 7). Индекс, граф и резолвер наружу видны только через связывание — их проверяет `LinkerSpec`; поэтому задача одна: порог Kover из PR 2 держится только с обеими спеками.

- [x] 1. Типы-данные. `linking/Name.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  // Сущность `<слой>/<сущность>` хранится отдельно от имени: из неё — пакет Kotlin.
  internal data class Name(
      val entity: String,
      val simple: String,
  )
  ```
  `linking/TypeUse.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  internal sealed interface TypeUse {

      data class Primitive(
          val kind: String,
      ) : TypeUse

      // `variant` — класс варианта (`Appearance.Plain`), `bound` — `X<out Bound>` у обобщённого.
      data class Declared(
          val name: Name,
          val variant: String? = null,
          val bound: Name? = null,
      ) : TypeUse

      data class Items(
          val item: TypeUse,
          val isUnique: Boolean,
      ) : TypeUse

      data object Parameter : TypeUse
  }
  ```
  `linking/Value.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import kotlinx.serialization.json.JsonPrimitive

  internal sealed interface Value {

      data class Literal(
          val kind: String,
          val json: JsonPrimitive,
      ) : Value

      data class Single(
          val type: TypeUse.Declared,
      ) : Value

      data class Construct(
          val type: TypeUse.Declared,
          val arguments: List<Pair<String, Value>>,
      ) : Value
  }
  ```
  `linking/Bounds.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  internal data class Bounds(
      val min: Double? = null,
      val exclusiveMin: Double? = null,
      val max: Double? = null,
  )
  ```
  `linking/Field.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  internal data class Field(
      val name: String,
      val type: TypeUse,
      val isRequired: Boolean,
      val bounds: Bounds = Bounds(),
      val isOverride: Boolean = false,
      val default: Value? = null,
      val defaultsTo: String? = null,
      val notLessThan: String? = null,
  )
  ```
  `linking/Variant.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  internal sealed interface Variant {

      val name: String

      // `value` — величина шкалы.
      data class Empty(
          override val name: String,
          val value: Value? = null,
      ) : Variant

      data class Data(
          override val name: String,
          val fields: List<Field>,
      ) : Variant
  }
  ```
  `linking/Declaration.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  // Описание типа без Kotlin: по одному на тип, который получает свой класс.
  internal sealed interface Declaration {

      val name: Name

      data class ObjectType(
          override val name: Name,
          val fields: List<Field>,
          val parent: Name? = null,
          val bound: Name? = null,
      ) : Declaration

      data class BaseType(
          override val name: Name,
          val fields: List<Field>,
      ) : Declaration

      data class EnumType(
          override val name: Name,
          val entries: List<Variant.Empty>,
          val valueType: TypeUse? = null,
      ) : Declaration

      // `shared` — тип общей величины шкалы (format.md, «Композиция типов», правило 7).
      data class UnionType(
          override val name: Name,
          val variants: List<Variant>,
          val shared: TypeUse? = null,
      ) : Declaration

      data class RoleType(
          override val name: Name,
          val valueType: TypeUse,
          val isCustom: Boolean,
      ) : Declaration

      data class NamedType(
          override val name: Name,
          val kind: String,
          val bounds: Bounds,
      ) : Declaration
  }
  ```
  `linking/Placement.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.ContractSource

  // Где живёт класс объекта (docs/project/contracts/format.md, «Типы в коде»).
  internal sealed interface Placement {

      data object Own : Placement

      data class AsVariant(
          val union: ContractSource,
          val variant: String,
      ) : Placement

      data class Copied(
          val hasOwnClass: Boolean,
      ) : Placement
  }
  ```
- [x] 2. `linking/ContractIndex.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.Constructs
  import io.github.nakulov.uidesign.generator.reading.ContractSource
  import io.github.nakulov.uidesign.generator.reading.Node

  // Ссылки — по docs/project/contracts/format.md, «Ссылки на другие контракты».
  internal class ContractIndex(
      sources: List<ContractSource>,
  ) {

      private val byId = sources.associateBy { source -> source.id }

      fun findSource(from: ContractSource, ref: String): ContractSource? = byId[getId(from, ref)]

      fun getSource(from: ContractSource, ref: String): ContractSource =
          findSource(from, ref) ?: error(message = "${from.root.file}: контракт «$ref» не найден")

      fun getSourceByName(name: Name): ContractSource = byId.getValue(key = "${name.entity}/${name.simple}")

      fun getName(source: ContractSource): Name = Name(entity = source.entity, simple = source.name)

      // Имя варианта: `name` элемента или имя контракта с маленькой буквы («Композиция типов», правило 2).
      fun getVariantName(union: ContractSource, element: Node): String = element.findString(Constructs.NAME)
          ?: getSource(union, element.getText(Constructs.REF)).name
              .replaceFirstChar { char -> char.lowercaseChar() }

      // Объект из `definitions/`: в варианте `oneOf` его поля становятся данными варианта («Типы в коде»).
      fun isVariantObject(source: ContractSource): Boolean =
          source.root.findString(Constructs.TYPE) == Constructs.OBJECT && !source.isPublic

      private fun getId(from: ContractSource, ref: String): String = if ('/' in ref) {
          ref
      } else {
          "${from.entity}/$ref"
      }
  }
  ```
- [x] 3. `linking/ContractGraph.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.Constructs
  import io.github.nakulov.uidesign.generator.reading.ContractSource
  import io.github.nakulov.uidesign.generator.reading.Node
  import io.github.nakulov.uidesign.generator.reading.Problem

  // Генерируется только достижимое от публичных контрактов Android: остальное в коде не нужно.
  internal class ContractGraph(
      private val index: ContractIndex,
      private val sources: List<ContractSource>,
  ) {

      private val reachableSources: List<ContractSource> by lazy { findReachable() }
      private val uses: List<Pair<ContractSource, Node>> by lazy {
          reachableSources.flatMap { union -> findElements(union).map { element -> union to element } }
              .filterNot { (_, element) -> element.isFlag(Constructs.INLINE) }
      }

      // Порядок идентификаторов: от него зависит порядок вывода.
      fun getReachable(): List<ContractSource> = reachableSources

      fun findProblems(): List<Problem> = reachableSources.flatMap { source ->
          findRefs(source, isInlineIncluded = true).mapNotNull { use -> findRefProblem(source, use) }
      }

      // Свой класс — у публичного типа или у того, на который ссылаются не через `inline`.
      fun isEmitted(source: ContractSource): Boolean =
          source.isPublic || reachableSources.any { owner -> source in findTargets(owner, isInlineIncluded = false) }

      fun getPlacement(source: ContractSource): Placement {
          val variantUses = uses.filter { (union, element) -> findTarget(union, element) == source }
          val use = variantUses.singleOrNull()
          return when {
              source.isPublic || variantUses.isEmpty() -> Placement.Own

              use != null -> Placement.AsVariant(
                  union = use.first,
                  variant = index.getVariantName(use.first, use.second),
              )

              else -> Placement.Copied(hasOwnClass = isFieldTarget(source))
          }
      }

      // Параметр типа `T`: ссылка на `base`, связанная `defaultsTo` (format.md, «Компоненты и базовая модель»).
      fun isParameter(owner: ContractSource, prop: Node): Boolean {
          val name = prop.findString(Constructs.NAME)
          val isLinked = prop.findString(Constructs.DEFAULTS_TO) != null ||
              owner.root.getChildren(Constructs.PROPERTIES)
                  .any { sibling -> sibling.findString(Constructs.DEFAULTS_TO) == name }
          return isLinked && findTarget(owner, prop)?.root?.findString(Constructs.TYPE) == Constructs.BASE
      }

      fun findBound(source: ContractSource): Name? = source.root.getChildren(Constructs.PROPERTIES)
          .firstOrNull { prop -> isParameter(source, prop) }
          ?.let { prop -> findTarget(source, prop) }
          ?.let { base -> index.getName(base) }

      private fun findReachable(): List<ContractSource> {
          val found = sources.filter { source -> source.isPublic && !source.root.isSkipped }
              .toMutableSet()
          var frontier = found.toList()
          while (frontier.isNotEmpty()) {
              frontier = frontier.flatMap { source -> findTargets(source, isInlineIncluded = true) }
                  .filter { target -> found.add(target) }
          }
          return found.sortedBy { source -> source.id }
      }

      private fun findTargets(owner: ContractSource, isInlineIncluded: Boolean): List<ContractSource> =
          findRefs(owner, isInlineIncluded).mapNotNull { (_, ref) -> index.findSource(owner, ref) }

      private fun findRefs(source: ContractSource, isInlineIncluded: Boolean): List<Pair<Node, String>> {
          val root = source.root
          val elements = findElements(source).filter { element -> isInlineIncluded || !element.isFlag(Constructs.INLINE) }
          val nodes = findFieldNodes(source) + listOfNotNull(root.findChild(Constructs.VALUE_TYPE)) + elements
          val parent = root.findString(Constructs.EXTENDS)
              ?.let { ref -> listOf(root to ref) }
              .orEmpty()
          return parent + nodes.mapNotNull { node -> node.findString(Constructs.REF)?.let { ref -> node to ref } }
      }

      private fun findFieldNodes(source: ContractSource): List<Node> = source.root.getChildren(Constructs.PROPERTIES)
          .filterNot { prop -> prop.isSkipped }
          .flatMap { prop -> listOfNotNull(prop, prop.findChild(Constructs.ITEMS)) }

      private fun findElements(source: ContractSource): List<Node> =
          source.root.getChildren(Constructs.ONE_OF).filterNot { element -> element.isSkipped }

      private fun findTarget(owner: ContractSource, node: Node): ContractSource? =
          node.findString(Constructs.REF)?.let { ref -> index.findSource(owner, ref) }

      private fun isFieldTarget(source: ContractSource): Boolean =
          reachableSources.any { owner -> findFieldNodes(owner).any { node -> findTarget(owner, node) == source } }

      private fun findRefProblem(source: ContractSource, use: Pair<Node, String>): Problem? {
          val (node, ref) = use
          val target = index.findSource(source, ref)
          return when {
              target == null -> node.makeProblem(message = "контракт «$ref» не найден")
              target.root.isSkipped -> node.makeProblem(message = "«$ref» не выпускается на Android (willNotBeReleased)")
              else -> null
          }
      }
  }
  ```
- [x] 4. `linking/TypeResolver.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.Constructs
  import io.github.nakulov.uidesign.generator.reading.ContractSource
  import io.github.nakulov.uidesign.generator.reading.Node

  internal class TypeResolver(
      private val index: ContractIndex,
      private val graph: ContractGraph,
  ) {

      fun getType(owner: ContractSource, node: Node): TypeUse {
          val kind = node.findString(Constructs.TYPE)
          return when (kind) {
              null -> getDeclared(owner, node.getText(Constructs.REF))

              Constructs.ARRAY -> TypeUse.Items(
                  item = getType(owner, node.getChild(Constructs.ITEMS)),
                  isUnique = node.isFlag(Constructs.UNIQUE_VARIANTS),
              )

              else -> TypeUse.Primitive(kind = kind)
          }
      }

      // Объект-вариант — класс варианта (`Appearance.Plain`); обобщённый объект — с границей.
      fun getDeclared(owner: ContractSource, ref: String): TypeUse.Declared {
          val target = index.getSource(owner, ref)
          val placement = graph.getPlacement(target)
          return when {
              index.isVariantObject(target) && placement is Placement.AsVariant -> TypeUse.Declared(
                  name = index.getName(placement.union),
                  variant = placement.variant,
              )

              else -> TypeUse.Declared(name = index.getName(target), bound = graph.findBound(target))
          }
      }

      // Тип величин шкалы (format.md, «Перечисления», «Открытые шкалы»); без `valueType` — null.
      fun findValueType(source: ContractSource): TypeUse? {
          val root = source.root
          val reference = root.findChild(Constructs.VALUE_TYPE)
          val kind = root.findString(Constructs.VALUE_TYPE)
          return when {
              reference != null -> getType(source, reference)
              kind != null -> TypeUse.Primitive(kind = kind)
              else -> null
          }
      }
  }
  ```
- [x] 5. Тест `linking/ValueLinkerSpecData.kt` — сущность `core/choice`: перечисление, `oneOf` со всеми видами вариантов, именованный тип, пустой объект, объект, роль:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.Constructs
  import io.github.nakulov.uidesign.generator.reading.ContractSource
  import io.github.nakulov.uidesign.generator.reading.Node
  import kotlinx.serialization.json.JsonElement
  import kotlinx.serialization.json.JsonObject
  import kotlinx.serialization.json.JsonObjectBuilder
  import kotlinx.serialization.json.JsonPrimitive
  import kotlinx.serialization.json.add
  import kotlinx.serialization.json.buildJsonObject
  import kotlinx.serialization.json.put
  import kotlinx.serialization.json.putJsonArray
  import kotlinx.serialization.json.putJsonObject

  const val CHOICE_ENTITY = "core/choice"
  const val CHOICE_COLOR = "#C9A227"

  internal fun makeSource(
      id: String,
      isPublic: Boolean = false,
      contentConsumer: JsonObjectBuilder.() -> Unit,
  ): ContractSource {
      return ContractSource(
          id = id,
          root = Node(
              json = buildJsonObject(contentConsumer),
              file = "contracts/$id.json",
              place = "",
          ),
          isPublic = isPublic,
      )
  }

  internal fun makeProp(name: String, contentConsumer: JsonObjectBuilder.() -> Unit): JsonObject {
      return buildJsonObject {
          put(key = Constructs.NAME, value = name)
          put(key = Constructs.REQUIRED, value = true)
          contentConsumer()
      }
  }

  internal fun makeElement(ref: String, name: String): JsonObject {
      return buildJsonObject {
          put(key = Constructs.REF, value = ref)
          put(key = Constructs.NAME, value = name)
      }
  }

  internal fun makeInlineElement(ref: String): JsonObject {
      return buildJsonObject {
          put(key = Constructs.REF, value = ref)
          put(key = Constructs.INLINE, value = true)
      }
  }

  internal fun makeChoiceSources(): List<ContractSource> {
      return listOf(
          makeChoiceSource(),
          makeSource(id = "$CHOICE_ENTITY/Kind") {
              put(key = Constructs.TYPE, value = Constructs.ENUM)
              putJsonArray(key = Constructs.VALUES) {
                  add(buildJsonObject { put(key = Constructs.NAME, value = "a") })
              }
          },
          makeSource(id = "$CHOICE_ENTITY/Percent") {
              put(key = Constructs.TYPE, value = Constructs.INTEGER)
          },
          makeSource(id = "$CHOICE_ENTITY/Empty") {
              put(key = Constructs.TYPE, value = Constructs.OBJECT)
          },
          makeSource(id = "$CHOICE_ENTITY/Box") {
              put(key = Constructs.TYPE, value = Constructs.OBJECT)
              putJsonArray(key = Constructs.PROPERTIES) {
                  add(makeProp(name = "width") { put(key = Constructs.TYPE, value = Constructs.INTEGER) })
                  add(makeProp(name = "kind") { put(key = Constructs.REF, value = "Kind") })
              }
          },
          makeSource(id = "$CHOICE_ENTITY/Tint") {
              put(key = Constructs.TYPE, value = Constructs.ROLE)
              put(key = Constructs.VALUE_TYPE, value = Constructs.COLOR)
              put(key = Constructs.CUSTOM, value = true)
          },
      )
  }

  private fun makeChoiceSource(): ContractSource {
      return makeSource(id = "$CHOICE_ENTITY/Choice", isPublic = true) {
          put(key = Constructs.TYPE, value = Constructs.ONE_OF)
          putJsonArray(key = Constructs.ONE_OF) {
              add(makeInlineElement(ref = "Kind"))
              add(
                  buildJsonObject {
                      put(key = Constructs.NAME, value = "count")
                      put(key = Constructs.TYPE, value = Constructs.INTEGER)
                  },
              )
              add(makeElement(ref = "Percent", name = "ratio"))
              add(makeElement(ref = "Empty", name = "none"))
              add(makeElement(ref = "Box", name = "box"))
          }
      }
  }

  internal fun makeChoiceName(simple: String): Name {
      return Name(entity = CHOICE_ENTITY, simple = simple)
  }

  internal fun makeChoiceType(simple: String, variant: String? = null): TypeUse.Declared {
      return TypeUse.Declared(name = makeChoiceName(simple), variant = variant)
  }

  internal fun makeChoiceAt(): Node {
      return Node(
          json = JsonObject(content = emptyMap()),
          file = "contracts/core/choice/Choice.json",
          place = "default",
      )
  }

  internal fun makeVariantJson(variant: String, inner: JsonElement): JsonObject {
      return buildJsonObject { put(key = variant, element = inner) }
  }

  internal fun makeBoxJson(): JsonObject {
      return buildJsonObject {
          putJsonObject(key = "box") { put(key = "kind", value = "a") }
      }
  }

  internal fun makeIntegerLiteral(number: Int): Value.Literal {
      return Value.Literal(kind = Constructs.INTEGER, json = JsonPrimitive(value = number))
  }

  internal fun makeColorLiteral(): Value.Literal {
      return Value.Literal(kind = Constructs.COLOR, json = JsonPrimitive(value = CHOICE_COLOR))
  }

  internal fun makeCountValue(): Value {
      return Value.Construct(
          type = makeChoiceType(simple = "Choice", variant = "count"),
          arguments = listOf(Constructs.VALUE to makeIntegerLiteral(number = 3)),
      )
  }

  internal fun makeRatioValue(): Value {
      val percent = Value.Construct(
          type = makeChoiceType(simple = "Percent"),
          arguments = listOf(Constructs.VALUE to makeIntegerLiteral(number = 5)),
      )
      return Value.Construct(
          type = makeChoiceType(simple = "Choice", variant = "ratio"),
          arguments = listOf(Constructs.VALUE to percent),
      )
  }

  internal fun makeBoxValue(): Value {
      return Value.Construct(
          type = makeChoiceType(simple = "Choice", variant = "box"),
          arguments = listOf("kind" to Value.Single(type = makeChoiceType(simple = "Kind", variant = "a"))),
      )
  }

  internal fun makeTintValue(): Value {
      return Value.Construct(
          type = makeChoiceType(simple = "Tint", variant = Constructs.CUSTOM),
          arguments = listOf(Constructs.VALUE to makeColorLiteral()),
      )
  }
  ```
  `linking/ValueLinkerSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.github.nakulov.uidesign.generator.reading.Constructs
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.json.JsonPrimitive
  import kotlinx.serialization.json.buildJsonObject

  class ValueLinkerSpec : BehaviorSpec({
      val sources = makeChoiceSources()
      val index = ContractIndex(sources)
      val resolver = TypeResolver(index, ContractGraph(index, sources))
      val linker = ValueLinker(index, resolver)

      withGivens(
          nameFn = { case -> "значение: ${case.arg1}" },
          case(
              arg1 = "цвет",
              arg2 = JsonPrimitive(value = CHOICE_COLOR),
              arg3 = TypeUse.Primitive(kind = Constructs.COLOR),
              arg4 = makeColorLiteral(),
          ),
          case(
              arg1 = "значение перечисления",
              arg2 = JsonPrimitive(value = "a"),
              arg3 = makeChoiceType(simple = "Kind"),
              arg4 = Value.Single(type = makeChoiceType(simple = "Kind", variant = "a")),
          ),
          case(
              arg1 = "развёрнутое значение oneOf",
              arg2 = JsonPrimitive(value = "a"),
              arg3 = makeChoiceType(simple = "Choice"),
              arg4 = Value.Single(type = makeChoiceType(simple = "Choice", variant = "a")),
          ),
          case(
              arg1 = "вариант с type",
              arg2 = makeVariantJson(variant = "count", inner = JsonPrimitive(value = 3)),
              arg3 = makeChoiceType(simple = "Choice"),
              arg4 = makeCountValue(),
          ),
          case(
              arg1 = "вариант с именованным типом",
              arg2 = makeVariantJson(variant = "ratio", inner = JsonPrimitive(value = 5)),
              arg3 = makeChoiceType(simple = "Choice"),
              arg4 = makeRatioValue(),
          ),
          case(
              arg1 = "вариант — объект без полей",
              arg2 = makeVariantJson(variant = "none", inner = buildJsonObject {}),
              arg3 = makeChoiceType(simple = "Choice"),
              arg4 = Value.Single(type = makeChoiceType(simple = "Choice", variant = "none")),
          ),
          case(
              arg1 = "вариант — объект с переданным полем",
              arg2 = makeBoxJson(),
              arg3 = makeChoiceType(simple = "Choice"),
              arg4 = makeBoxValue(),
          ),
          case(
              arg1 = "custom роли",
              arg2 = makeVariantJson(variant = Constructs.CUSTOM, inner = JsonPrimitive(value = CHOICE_COLOR)),
              arg3 = makeChoiceType(simple = "Tint"),
              arg4 = makeTintValue(),
          ),
      ) { _, json, type, expected ->
          shouldReturnTest(expected) {
              linker.makeValue(
                  json = json,
                  type = type,
                  at = makeChoiceAt(),
              )
          }
      }
  })
  ```
- [x] 6. Код `linking/ValueLinker.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.Constructs
  import io.github.nakulov.uidesign.generator.reading.ContractSource
  import io.github.nakulov.uidesign.generator.reading.Node
  import kotlinx.serialization.json.JsonElement
  import kotlinx.serialization.json.JsonObject
  import kotlinx.serialization.json.JsonPrimitive

  // Значения уже проверил tools/validate.py (docs/project/contracts/format.md, «Запись значений»): нарушение формата
  // здесь — исключение с файлом и местом, а не пропуск.
  internal class ValueLinker(
      private val index: ContractIndex,
      private val resolver: TypeResolver,
  ) {

      fun makeValue(
          json: JsonElement,
          type: TypeUse,
          at: Node,
      ): Value = when (type) {
          is TypeUse.Primitive -> makeLiteral(
              json = json,
              kind = type.kind,
              at = at,
          )

          is TypeUse.Declared -> makeDeclared(
              json = json,
              type = type,
              at = at,
          )

          is TypeUse.Items, TypeUse.Parameter -> fail(at, message = "у массива и параметра типа значения нет")
      }

      private fun makeLiteral(
          json: JsonElement,
          kind: String,
          at: Node,
      ): Value {
          val primitive = json as? JsonPrimitive
          if (primitive == null || kind == Constructs.PAYLOAD) {
              fail(at, message = "«$json» — не значение $kind")
          }
          return Value.Literal(kind = kind, json = primitive)
      }

      private fun makeDeclared(
          json: JsonElement,
          type: TypeUse.Declared,
          at: Node,
      ): Value {
          val variant = type.variant ?: return makeByKind(
              json = json,
              type = type,
              at = at,
          )
          return makeVariant(
              union = index.getSourceByName(type.name),
              variant = variant,
              inner = json,
              at = at,
          )
      }

      private fun makeByKind(
          json: JsonElement,
          type: TypeUse.Declared,
          at: Node,
      ): Value {
          val source = index.getSourceByName(type.name)
          return when (val kind = source.root.getText(Constructs.TYPE)) {
              Constructs.OBJECT -> makeObject(
                  source = source,
                  type = type,
                  json = json,
                  at = at,
              )

              Constructs.ENUM -> Value.Single(type = type.copy(variant = makeText(json, at)))

              Constructs.ONE_OF -> makeUnion(
                  union = source,
                  json = json,
                  at = at,
              )

              Constructs.ROLE -> makeCustom(
                  role = source,
                  json = json,
                  at = at,
              )

              in Constructs.named -> makeWrapped(
                  type,
                  makeLiteral(
                      json = json,
                      kind = kind,
                      at = at,
                  ),
              )

              else -> fail(at, message = "у базовой модели значения нет")
          }
      }

      private fun makeText(json: JsonElement, at: Node): String =
          (json as? JsonPrimitive)?.takeIf { primitive -> primitive.isString }
              ?.content
              ?: fail(at, message = "«$json» — не имя значения")

      private fun makeUnion(
          union: ContractSource,
          json: JsonElement,
          at: Node,
      ): Value {
          if (json is JsonPrimitive) {
              return Value.Single(type = TypeUse.Declared(name = index.getName(union), variant = makeText(json, at)))
          }
          val entry = (json as? JsonObject)?.entries?.singleOrNull() ?: fail(at, message = "«$json» — не вариант")
          return makeVariant(
              union = union,
              variant = entry.key,
              inner = entry.value,
              at = at,
          )
      }

      private fun makeVariant(
          union: ContractSource,
          variant: String,
          inner: JsonElement,
          at: Node,
      ): Value {
          val element = union.root.getChildren(Constructs.ONE_OF)
              .filterNot { item -> item.isFlag(Constructs.INLINE) }
              .firstOrNull { item -> index.getVariantName(union, item) == variant }
              ?: fail(at, message = "нет варианта «$variant»")
          val type = TypeUse.Declared(name = index.getName(union), variant = variant)
          val kind = element.findString(Constructs.TYPE)
          val ref = element.findString(Constructs.REF)
          val target = ref?.let { reference -> index.getSource(union, reference) }
          val value = when {
              kind != null -> makeLiteral(
                  json = inner,
                  kind = kind,
                  at = at,
              )

              ref == null || target == null -> fail(at, message = "у варианта «$variant» нет типа")

              index.isVariantObject(target) -> return makeObject(
                  source = target,
                  type = type,
                  json = inner,
                  at = at,
              )

              else -> makeValue(
                  json = inner,
                  type = resolver.getDeclared(union, ref),
                  at = at,
              )
          }
          return makeWrapped(type, value)
      }

      private fun makeObject(
          source: ContractSource,
          type: TypeUse.Declared,
          json: JsonElement,
          at: Node,
      ): Value {
          val values = json as? JsonObject ?: fail(at, message = "«$json» — не объект")
          val props = source.root.getChildren(Constructs.PROPERTIES).filterNot { prop -> prop.isSkipped }
          val arguments = props.filter { prop -> prop.getText(Constructs.NAME) in values }
              .map { prop ->
                  val name = prop.getText(Constructs.NAME)
                  name to makeValue(
                      json = values.getValue(name),
                      type = resolver.getType(source, prop),
                      at = at,
                  )
              }
          return if (props.isEmpty()) {
              Value.Single(type = type)
          } else {
              Value.Construct(type = type, arguments = arguments)
          }
      }

      private fun makeCustom(
          role: ContractSource,
          json: JsonElement,
          at: Node,
      ): Value {
          val custom = (json as? JsonObject)?.get(Constructs.CUSTOM)
              ?: fail(at, message = "роль «$json» в значении: роли задаёт продукт")
          val valueType = resolver.findValueType(role) ?: fail(at, message = "у роли нет valueType")
          val type = TypeUse.Declared(name = index.getName(role), variant = Constructs.CUSTOM)
          val value = makeValue(
              json = custom,
              type = valueType,
              at = at,
          )
          return makeWrapped(type, value)
      }

      private fun makeWrapped(type: TypeUse.Declared, value: Value): Value =
          Value.Construct(type = type, arguments = listOf(Constructs.VALUE to value))

      private fun fail(at: Node, message: String): Nothing = error(message = "${at.file}, ${at.place}: $message")
  }
  ```
- [x] 7. Тест `linking/LinkerSpecData.kt` — четыре набора: шкала с общей величиной, компонент с обобщённым объектом и уточнением, битые ссылки, пропуск `willNotBeReleased` у контракта, свойства, значения `enum` и элемента `oneOf`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.Constructs
  import io.github.nakulov.uidesign.generator.reading.ContractSource
  import io.github.nakulov.uidesign.generator.reading.Problem
  import kotlinx.serialization.json.JsonArrayBuilder
  import kotlinx.serialization.json.JsonObject
  import kotlinx.serialization.json.JsonPrimitive
  import kotlinx.serialization.json.add
  import kotlinx.serialization.json.buildJsonObject
  import kotlinx.serialization.json.put
  import kotlinx.serialization.json.putJsonArray
  import kotlinx.serialization.json.putJsonObject

  const val SPACING_ENTITY = "foundation/spacing"
  const val COMPONENT_REF = "core/component/Component"
  const val APPEARANCE_REF = "core/appearance/Appearance"
  const val PLAIN = "plain"
  const val BROKEN_FILE = "contracts/core/a/A.json"
  const val KEPT = "kept"
  const val DROPPED = "dropped"
  const val TONE_ENTITY = "core/tone"

  internal fun makeSpacingSources(): List<ContractSource> {
      return listOf(
          makeSource(id = "$SPACING_ENTITY/Spacing", isPublic = true) {
              put(key = Constructs.TYPE, value = Constructs.ONE_OF)
              putJsonArray(key = Constructs.ONE_OF) {
                  add(makeInlineElement(ref = "SpacingScale"))
                  add(makeElement(ref = "SpacingCustom", name = Constructs.CUSTOM))
              }
          },
          makeSource(id = "$SPACING_ENTITY/SpacingScale") {
              put(key = Constructs.TYPE, value = Constructs.ENUM)
              put(key = Constructs.VALUE_TYPE, value = Constructs.INTEGER)
              putJsonArray(key = Constructs.VALUES) {
                  add(
                      buildJsonObject {
                          put(key = Constructs.NAME, value = "zero")
                          put(key = Constructs.VALUE, value = 0)
                      },
                  )
                  add(
                      buildJsonObject {
                          put(key = Constructs.NAME, value = "xs2")
                          put(key = Constructs.VALUE, value = 2)
                      },
                  )
              }
          },
          makeSource(id = "$SPACING_ENTITY/SpacingCustom") {
              put(key = Constructs.TYPE, value = Constructs.OBJECT)
              putJsonArray(key = Constructs.PROPERTIES) {
                  add(
                      makeProp(name = Constructs.VALUE) {
                          put(key = Constructs.TYPE, value = Constructs.INTEGER)
                          put(key = Constructs.MIN, value = 0)
                      },
                  )
              }
          },
      )
  }

  internal fun makeSpacingDeclarations(): List<Declaration> {
      val value = Field(
          name = Constructs.VALUE,
          type = TypeUse.Primitive(kind = Constructs.INTEGER),
          isRequired = true,
          bounds = Bounds(min = 0.0),
          isOverride = true,
      )
      return listOf(
          Declaration.UnionType(
              name = Name(entity = SPACING_ENTITY, simple = "Spacing"),
              variants = listOf(
                  Variant.Empty(name = "zero", value = makeIntegerLiteral(number = 0)),
                  Variant.Empty(name = "xs2", value = makeIntegerLiteral(number = 2)),
                  Variant.Data(name = Constructs.CUSTOM, fields = listOf(value)),
              ),
              shared = TypeUse.Primitive(kind = Constructs.INTEGER),
          ),
      )
  }

  internal fun makeComponentSources(): List<ContractSource> {
      return listOf(
          makeSource(id = COMPONENT_REF, isPublic = true) {
              put(key = Constructs.TYPE, value = Constructs.BASE)
              putJsonArray(key = Constructs.PROPERTIES) {
                  add(makeProp(name = "appearance") { put(key = Constructs.REF, value = APPEARANCE_REF) })
              }
          },
          makeAppearanceSource(),
          makeSource(id = "core/appearance/AppearancePlain") {
              put(key = Constructs.TYPE, value = Constructs.OBJECT)
              putJsonArray(key = Constructs.PROPERTIES) {
                  add(
                      makeProp(name = "clip") {
                          put(key = Constructs.TYPE, value = Constructs.BOOLEAN)
                          put(key = Constructs.DEFAULT, value = false)
                      },
                  )
              }
          },
          makePressableSource(),
          makeStatesSource(),
      )
  }

  internal fun makeComponentDeclarations(): List<Declaration> {
      return listOf(
          makePressableDeclaration(),
          makeStatesDeclaration(),
          makeAppearanceDeclaration(),
          Declaration.BaseType(
              name = makeComponentName(),
              fields = listOf(
                  Field(
                      name = "appearance",
                      type = TypeUse.Declared(name = makeAppearanceName()),
                      isRequired = true,
                  ),
              ),
          ),
      )
  }

  private fun makeAppearanceSource(): ContractSource {
      return makeSource(id = APPEARANCE_REF, isPublic = true) {
          put(key = Constructs.TYPE, value = Constructs.ONE_OF)
          putJsonArray(key = Constructs.ONE_OF) {
              add(makeElement(ref = "AppearancePlain", name = PLAIN))
              add(
                  buildJsonObject {
                      put(key = Constructs.NAME, value = "fill")
                      put(key = Constructs.TYPE, value = Constructs.COLOR)
                  },
              )
          }
      }
  }

  private fun makePressableSource(): ContractSource {
      return makeSource(id = "components/pressable/Pressable", isPublic = true) {
          put(key = Constructs.TYPE, value = Constructs.OBJECT)
          put(key = Constructs.EXTENDS, value = COMPONENT_REF)
          putJsonArray(key = Constructs.OVERRIDES) {
              add(
                  buildJsonObject {
                      put(key = Constructs.NAME, value = "appearance")
                      putJsonArray(key = Constructs.VARIANTS) { add(PLAIN) }
                      putJsonObject(key = Constructs.DEFAULT) { putJsonObject(key = PLAIN) {} }
                  },
              )
          }
          putJsonArray(key = Constructs.PROPERTIES) {
              add(makeProp(name = "states") { put(key = Constructs.REF, value = "PressableStates") })
          }
      }
  }

  private fun makeStatesSource(): ContractSource {
      return makeSource(id = "components/pressable/PressableStates") {
          put(key = Constructs.TYPE, value = Constructs.OBJECT)
          putJsonArray(key = Constructs.PROPERTIES) {
              add(makeProp(name = Constructs.DEFAULT) { put(key = Constructs.REF, value = COMPONENT_REF) })
              add(
                  makeProp(name = "pressed") {
                      put(key = Constructs.REF, value = COMPONENT_REF)
                      put(key = Constructs.DEFAULTS_TO, value = Constructs.DEFAULT)
                  },
              )
          }
      }
  }

  private fun makeComponentName(): Name {
      return Name(entity = "core/component", simple = "Component")
  }

  private fun makeAppearanceName(): Name {
      return Name(entity = "core/appearance", simple = "Appearance")
  }

  private fun makeStatesName(): Name {
      return Name(entity = "components/pressable", simple = "PressableStates")
  }

  private fun makePressableDeclaration(): Declaration {
      val plain = TypeUse.Declared(name = makeAppearanceName(), variant = PLAIN)
      return Declaration.ObjectType(
          name = Name(entity = "components/pressable", simple = "Pressable"),
          fields = listOf(
              Field(
                  name = "appearance",
                  type = plain,
                  isRequired = true,
                  isOverride = true,
                  default = Value.Construct(type = plain, arguments = emptyList()),
              ),
              Field(
                  name = "states",
                  type = TypeUse.Declared(name = makeStatesName(), bound = makeComponentName()),
                  isRequired = true,
              ),
          ),
          parent = makeComponentName(),
      )
  }

  private fun makeStatesDeclaration(): Declaration {
      return Declaration.ObjectType(
          name = makeStatesName(),
          fields = listOf(
              Field(
                  name = Constructs.DEFAULT,
                  type = TypeUse.Parameter,
                  isRequired = true,
              ),
              Field(
                  name = "pressed",
                  type = TypeUse.Parameter,
                  isRequired = true,
                  defaultsTo = Constructs.DEFAULT,
              ),
          ),
          bound = makeComponentName(),
      )
  }

  private fun makeAppearanceDeclaration(): Declaration {
      val clip = Field(
          name = "clip",
          type = TypeUse.Primitive(kind = Constructs.BOOLEAN),
          isRequired = true,
          default = Value.Literal(kind = Constructs.BOOLEAN, json = JsonPrimitive(value = false)),
      )
      val fill = Field(
          name = Constructs.VALUE,
          type = TypeUse.Primitive(kind = Constructs.COLOR),
          isRequired = true,
      )
      return Declaration.UnionType(
          name = makeAppearanceName(),
          variants = listOf(
              Variant.Data(name = PLAIN, fields = listOf(clip)),
              Variant.Data(name = "fill", fields = listOf(fill)),
          ),
      )
  }

  internal fun makeBrokenSources(): List<ContractSource> {
      return listOf(
          makeSource(id = "core/a/A", isPublic = true) {
              put(key = Constructs.TYPE, value = Constructs.OBJECT)
              putJsonArray(key = Constructs.PROPERTIES) {
                  add(makeProp(name = "x") { put(key = Constructs.REF, value = "Missing") })
                  add(makeProp(name = "y") { put(key = Constructs.REF, value = "core/b/B") })
              }
          },
          makeSource(id = "core/b/B") {
              put(key = Constructs.TYPE, value = Constructs.OBJECT)
              putJsonObject(key = Constructs.RELEASE_VERSIONS) {
                  put(key = Constructs.ANDROID, value = Constructs.WILL_NOT_BE_RELEASED)
              }
          },
      )
  }

  internal fun makeBrokenProblems(): List<Problem> {
      return listOf(
          Problem(
              file = BROKEN_FILE,
              place = "properties[0]",
              message = "контракт «Missing» не найден",
          ),
          Problem(
              file = BROKEN_FILE,
              place = "properties[1]",
              message = "«core/b/B» не выпускается на Android (willNotBeReleased)",
          ),
      )
  }

  internal fun makeSkippedSources(): List<ContractSource> {
      return listOf(
          makeSource(id = "core/c/C", isPublic = true) {
              put(key = Constructs.TYPE, value = Constructs.OBJECT)
              putJsonArray(key = Constructs.PROPERTIES) {
                  add(makeProp(name = "x") { put(key = Constructs.TYPE, value = Constructs.INTEGER) })
                  add(
                      makeProp(name = "y") {
                          put(key = Constructs.TYPE, value = Constructs.INTEGER)
                          putJsonObject(key = Constructs.RELEASE_VERSIONS) {
                              putJsonObject(key = Constructs.ANDROID) {
                                  put(key = Constructs.STATUS, value = Constructs.WILL_NOT_BE_RELEASED)
                              }
                          }
                      },
                  )
              }
          },
          makeSource(id = "core/d/D", isPublic = true) {
              put(key = Constructs.TYPE, value = Constructs.OBJECT)
              putJsonObject(key = Constructs.RELEASE_VERSIONS) {
                  put(key = Constructs.ANDROID, value = Constructs.WILL_NOT_BE_RELEASED)
              }
          },
          makeSource(id = "core/e/E", isPublic = true) {
              put(key = Constructs.TYPE, value = Constructs.ENUM)
              putJsonArray(key = Constructs.VALUES) {
                  add(buildJsonObject { put(key = Constructs.NAME, value = KEPT) })
                  add(makeSkippedNamed(name = DROPPED))
              }
          },
          makeSource(id = "core/f/F", isPublic = true) {
              put(key = Constructs.TYPE, value = Constructs.ONE_OF)
              putJsonArray(key = Constructs.ONE_OF) {
                  add(makeIntegerElement(name = KEPT))
                  add(makeSkippedNamed(name = DROPPED))
              }
          },
      )
  }

  internal fun makeSkippedDeclarations(): List<Declaration> {
      val integer = Field(
          name = Constructs.VALUE,
          type = TypeUse.Primitive(kind = Constructs.INTEGER),
          isRequired = true,
      )
      return listOf(
          Declaration.ObjectType(
              name = Name(entity = "core/c", simple = "C"),
              fields = listOf(integer.copy(name = "x")),
          ),
          Declaration.EnumType(
              name = Name(entity = "core/e", simple = "E"),
              entries = listOf(Variant.Empty(name = KEPT)),
          ),
          Declaration.UnionType(
              name = Name(entity = "core/f", simple = "F"),
              variants = listOf(Variant.Data(name = KEPT, fields = listOf(integer))),
          ),
      )
  }

  private fun makeIntegerElement(name: String): JsonObject {
      return buildJsonObject {
          put(key = Constructs.NAME, value = name)
          put(key = Constructs.TYPE, value = Constructs.INTEGER)
      }
  }

  // Элемент `oneOf` или значение `enum` с `willNotBeReleased` у Android: в описании его нет.
  private fun makeSkippedNamed(name: String): JsonObject {
      return buildJsonObject {
          put(key = Constructs.NAME, value = name)
          putJsonObject(key = Constructs.RELEASE_VERSIONS) {
              put(key = Constructs.ANDROID, value = Constructs.WILL_NOT_BE_RELEASED)
          }
      }
  }

  internal fun makeToneSources(): List<ContractSource> {
      return listOf(
          makeToneRoleSource(),
          makeAlphaSource(),
          makeNamedBaseSource(),
          makePaletteSource(),
          makeWeightSource(id = "$TONE_ENTITY/Size", name = "width"),
          makeWeightSource(id = "$TONE_ENTITY/Border", name = "weight"),
          makeSideSource(id = "$TONE_ENTITY/Left") {
              add(makeElement(ref = "Size", name = "size"))
              add(buildJsonObject { put(key = Constructs.REF, value = "Alpha") })
              add(makeElement(ref = "Border", name = "border"))
          },
          makeSideSource(id = "$TONE_ENTITY/Right") {
              add(makeElement(ref = "Size", name = "size"))
          },
      )
  }

  internal fun makeToneDeclarations(): List<Declaration> {
      return listOf(
          Declaration.NamedType(
              name = makeToneName(simple = "Alpha"),
              kind = Constructs.FLOAT,
              bounds = Bounds(min = 0.0, max = 1.0),
          ),
          makeLeftDeclaration(),
          Declaration.BaseType(
              name = makeToneName(simple = "Named"),
              fields = listOf(makeTitleField()),
          ),
          makePaletteDeclaration(),
          Declaration.UnionType(
              name = makeToneName(simple = "Right"),
              variants = listOf(Variant.Data(name = "size", fields = listOf(makeWeightField(name = "width")))),
          ),
          Declaration.ObjectType(
              name = makeToneName(simple = "Size"),
              fields = listOf(makeWeightField(name = "width")),
          ),
          Declaration.RoleType(
              name = makeToneName(simple = "Tone"),
              valueType = TypeUse.Primitive(kind = Constructs.COLOR),
              isCustom = true,
          ),
      )
  }

  private fun makeToneRoleSource(): ContractSource {
      return makeSource(id = "$TONE_ENTITY/Tone", isPublic = true) {
          put(key = Constructs.TYPE, value = Constructs.ROLE)
          put(key = Constructs.VALUE_TYPE, value = Constructs.COLOR)
          put(key = Constructs.CUSTOM, value = true)
      }
  }

  private fun makeAlphaSource(): ContractSource {
      return makeSource(id = "$TONE_ENTITY/Alpha", isPublic = true) {
          put(key = Constructs.TYPE, value = Constructs.FLOAT)
          put(key = Constructs.MIN, value = 0)
          put(key = Constructs.MAX, value = 1)
      }
  }

  private fun makeNamedBaseSource(): ContractSource {
      return makeSource(id = "$TONE_ENTITY/Named", isPublic = true) {
          put(key = Constructs.TYPE, value = Constructs.BASE)
          putJsonArray(key = Constructs.PROPERTIES) {
              add(makeProp(name = "title") { put(key = Constructs.TYPE, value = Constructs.STRING) })
          }
      }
  }

  // `tones` — массив, `size` — копия полей со своим классом, `border` — класс варианта; у обоих значения по умолчанию.
  private fun makePaletteSource(): ContractSource {
      return makeSource(id = "$TONE_ENTITY/Palette", isPublic = true) {
          put(key = Constructs.TYPE, value = Constructs.OBJECT)
          put(key = Constructs.EXTENDS, value = "Named")
          putJsonArray(key = Constructs.PROPERTIES) {
              add(
                  makeProp(name = "tones") {
                      put(key = Constructs.TYPE, value = Constructs.ARRAY)
                      putJsonObject(key = Constructs.ITEMS) { put(key = Constructs.REF, value = "Tone") }
                      put(key = Constructs.UNIQUE_VARIANTS, value = true)
                  },
              )
              add(
                  makeProp(name = "size") {
                      put(key = Constructs.REF, value = "Size")
                      putJsonObject(key = Constructs.DEFAULT) { put(key = "width", value = 1) }
                  },
              )
              add(
                  makeProp(name = "border") {
                      put(key = Constructs.REF, value = "Border")
                      putJsonObject(key = Constructs.DEFAULT) { put(key = "weight", value = 2) }
                  },
              )
          }
      }
  }

  private fun makeWeightSource(id: String, name: String): ContractSource {
      return makeSource(id = id) {
          put(key = Constructs.TYPE, value = Constructs.OBJECT)
          putJsonArray(key = Constructs.PROPERTIES) {
              add(makeProp(name = name) { put(key = Constructs.TYPE, value = Constructs.INTEGER) })
          }
      }
  }

  private fun makeSideSource(id: String, contentConsumer: JsonArrayBuilder.() -> Unit): ContractSource {
      return makeSource(id = id, isPublic = true) {
          put(key = Constructs.TYPE, value = Constructs.ONE_OF)
          putJsonArray(key = Constructs.ONE_OF, builderAction = contentConsumer)
      }
  }

  private fun makeToneName(simple: String): Name {
      return Name(entity = TONE_ENTITY, simple = simple)
  }

  private fun makeTitleField(): Field {
      return Field(
          name = "title",
          type = TypeUse.Primitive(kind = Constructs.STRING),
          isRequired = true,
      )
  }

  private fun makeWeightField(name: String): Field {
      return Field(
          name = name,
          type = TypeUse.Primitive(kind = Constructs.INTEGER),
          isRequired = true,
      )
  }

  private fun makeLeftDeclaration(): Declaration {
      val alpha = Field(
          name = Constructs.VALUE,
          type = TypeUse.Declared(name = makeToneName(simple = "Alpha")),
          isRequired = true,
      )
      return Declaration.UnionType(
          name = makeToneName(simple = "Left"),
          variants = listOf(
              Variant.Data(name = "size", fields = listOf(makeWeightField(name = "width"))),
              Variant.Data(name = "alpha", fields = listOf(alpha)),
              Variant.Data(name = "border", fields = listOf(makeWeightField(name = "weight"))),
          ),
      )
  }

  private fun makePaletteDeclaration(): Declaration {
      val tones = Field(
          name = "tones",
          type = TypeUse.Items(
              item = TypeUse.Declared(name = makeToneName(simple = "Tone")),
              isUnique = true,
          ),
          isRequired = true,
      )
      return Declaration.ObjectType(
          name = makeToneName(simple = "Palette"),
          fields = listOf(makeTitleField().copy(isOverride = true), tones, makeSizeField(), makeBorderField()),
          parent = makeToneName(simple = "Named"),
      )
  }

  private fun makeSizeField(): Field {
      val size = TypeUse.Declared(name = makeToneName(simple = "Size"))
      return Field(
          name = "size",
          type = size,
          isRequired = true,
          default = Value.Construct(type = size, arguments = listOf("width" to makeIntegerLiteral(number = 1))),
      )
  }

  private fun makeBorderField(): Field {
      val border = TypeUse.Declared(name = makeToneName(simple = "Left"), variant = "border")
      return Field(
          name = "border",
          type = border,
          isRequired = true,
          default = Value.Construct(type = border, arguments = listOf("weight" to makeIntegerLiteral(number = 2))),
      )
  }
  ```
  `linking/LinkerSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.github.nakulov.uidesign.generator.reading.Checked
  import io.github.nakulov.uidesign.generator.reading.Problem
  import io.kotest.core.spec.style.BehaviorSpec

  class LinkerSpec : BehaviorSpec({
      withGivens(
          nameFn = { case -> "контракты: ${case.arg1}" },
          case(
              arg1 = "шкала с общей величиной — один sealed interface, шкала и custom без своих классов",
              arg2 = makeSpacingSources(),
              arg3 = Checked(value = makeSpacingDeclarations(), problems = emptyList<Problem>()),
          ),
          case(
              arg1 = "компонент: уточнение с одним вариантом, обобщённый объект, класс варианта",
              arg2 = makeComponentSources(),
              arg3 = Checked(value = makeComponentDeclarations(), problems = emptyList()),
          ),
          case(
              arg1 = "битые ссылки — ошибки с местом, описаний нет",
              arg2 = makeBrokenSources(),
              arg3 = Checked(value = emptyList<Declaration>(), problems = makeBrokenProblems()),
          ),
          case(
              arg1 = "willNotBeReleased — контракт, свойство, значение enum и элемент oneOf пропущены",
              arg2 = makeSkippedSources(),
              arg3 = Checked(value = makeSkippedDeclarations(), problems = emptyList()),
          ),
          case(
              arg1 = "роль, именованный тип, массив, копия полей, класс варианта, поле базовой модели без уточнения",
              arg2 = makeToneSources(),
              arg3 = Checked(value = makeToneDeclarations(), problems = emptyList()),
          ),
      ) { _, sources, expected ->
          shouldReturnTest(expected) {
              Linker().makeDeclarations(sources)
          }
      }
  })
  ```
- [x] 8. Код `linking/FieldLinker.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.Constructs
  import io.github.nakulov.uidesign.generator.reading.ContractSource
  import io.github.nakulov.uidesign.generator.reading.Node
  import kotlinx.serialization.json.JsonArray
  import kotlinx.serialization.json.JsonPrimitive

  // Сначала поля базовой модели с уточнениями `overrides`, затем свои: порядок параметров в коде.
  internal class FieldLinker(
      private val index: ContractIndex,
      private val graph: ContractGraph,
      private val resolver: TypeResolver,
      private val values: ValueLinker,
  ) {

      fun getFields(source: ContractSource): List<Field> {
          val root = source.root
          val overrides = root.getChildren(Constructs.OVERRIDES).associateBy { item -> item.getText(Constructs.NAME) }
          val inherited = root.findString(Constructs.EXTENDS)
              ?.let { ref -> getOwnFields(index.getSource(source, ref)) }
              .orEmpty()
              .map { field -> makeNarrowed(field, overrides[field.name]) }
          return inherited + getOwnFields(source)
      }

      fun getOwnFields(source: ContractSource): List<Field> = source.root.getChildren(Constructs.PROPERTIES)
          .filterNot { prop -> prop.isSkipped }
          .map { prop -> makeField(source, prop) }

      fun makeBounds(node: Node): Bounds = Bounds(
          min = node.findNumber(Constructs.MIN),
          exclusiveMin = node.findNumber(Constructs.EXCLUSIVE_MIN),
          max = node.findNumber(Constructs.MAX),
      )

      private fun makeField(source: ContractSource, prop: Node): Field {
          val type = if (graph.isParameter(source, prop)) {
              TypeUse.Parameter
          } else {
              resolver.getType(source, prop)
          }
          return Field(
              name = prop.getText(Constructs.NAME),
              type = type,
              isRequired = prop.isFlag(Constructs.REQUIRED),
              bounds = makeBounds(prop),
              default = findDefault(prop, type),
              defaultsTo = prop.findString(Constructs.DEFAULTS_TO),
              notLessThan = prop.findString(Constructs.NOT_LESS_THAN),
          )
      }

      // Поле базовой модели в реализации: `override`, один вариант `oneOf` сужает тип, `default` уточнения.
      private fun makeNarrowed(field: Field, override: Node?): Field {
          if (override == null) {
              return field.copy(isOverride = true)
          }
          val only = (override.findElement(Constructs.VARIANTS) as? JsonArray)?.singleOrNull()
              .let { variant -> (variant as? JsonPrimitive)?.content }
          val type = field.type
          val narrowed = if (only != null && type is TypeUse.Declared && isUnion(type)) {
              type.copy(variant = only)
          } else {
              type
          }
          return field.copy(
              type = narrowed,
              isOverride = true,
              default = findDefault(override, type) ?: field.default,
          )
      }

      private fun findDefault(node: Node, type: TypeUse): Value? = node.findElement(Constructs.DEFAULT)?.let { json ->
          values.makeValue(
              json = json,
              type = type,
              at = node,
          )
      }

      private fun isUnion(type: TypeUse.Declared): Boolean =
          index.getSourceByName(type.name).root.findString(Constructs.TYPE) == Constructs.ONE_OF
  }
  ```
  `linking/DeclarationLinker.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.Constructs
  import io.github.nakulov.uidesign.generator.reading.ContractSource
  import io.github.nakulov.uidesign.generator.reading.Node

  // null — своего класса у контракта нет.
  internal class DeclarationLinker(
      private val index: ContractIndex,
      private val graph: ContractGraph,
      private val resolver: TypeResolver,
      private val fields: FieldLinker,
      private val values: ValueLinker,
  ) {

      fun findDeclaration(source: ContractSource): Declaration? {
          if (!graph.isEmitted(source)) {
              return null
          }
          val name = index.getName(source)
          val root = source.root
          return when (val kind = root.getText(Constructs.TYPE)) {
              Constructs.OBJECT -> findObject(source)

              Constructs.BASE -> Declaration.BaseType(name = name, fields = fields.getOwnFields(source))

              Constructs.ENUM -> makeEnum(source)

              Constructs.ONE_OF -> makeUnion(source)

              Constructs.ROLE -> Declaration.RoleType(
                  name = name,
                  valueType = resolver.findValueType(source) ?: error(message = "${root.file}: у роли нет valueType"),
                  isCustom = root.isFlag(Constructs.CUSTOM),
              )

              else -> Declaration.NamedType(
                  name = name,
                  kind = kind,
                  bounds = fields.makeBounds(root),
              )
          }
      }

      private fun findObject(source: ContractSource): Declaration? {
          val placement = graph.getPlacement(source)
          val hasClass = placement == Placement.Own || placement == Placement.Copied(hasOwnClass = true)
          val parent = source.root.findString(Constructs.EXTENDS)
              ?.let { ref -> index.getName(index.getSource(source, ref)) }
          return if (hasClass) {
              Declaration.ObjectType(
                  name = index.getName(source),
                  fields = fields.getFields(source),
                  parent = parent,
                  bound = graph.findBound(source),
              )
          } else {
              null
          }
      }

      private fun makeEnum(source: ContractSource): Declaration.EnumType {
          val valueType = resolver.findValueType(source)
          return Declaration.EnumType(
              name = index.getName(source),
              entries = makeEntries(source, valueType),
              valueType = valueType,
          )
      }

      private fun makeEntries(source: ContractSource, valueType: TypeUse?): List<Variant.Empty> =
          source.root.getChildren(Constructs.VALUES)
              .filterNot { value -> value.isSkipped }
              .map { value ->
                  Variant.Empty(
                      name = value.getText(Constructs.NAME),
                      value = valueType?.let { type -> makeScaleValue(value, type) },
                  )
              }

      private fun makeScaleValue(value: Node, type: TypeUse): Value {
          val json = value.findElement(Constructs.VALUE)
              ?: error(message = "${value.file}, ${value.place}: у значения нет value")
          return values.makeValue(
              json = json,
              type = type,
              at = value,
          )
      }

      private fun makeUnion(union: ContractSource): Declaration.UnionType {
          val elements = union.root.getChildren(Constructs.ONE_OF).filterNot { element -> element.isSkipped }
          val shared = elements.filter { element -> element.isFlag(Constructs.INLINE) }
              .firstNotNullOfOrNull { element ->
                  resolver.findValueType(index.getSource(union, element.getText(Constructs.REF)))
              }
          return Declaration.UnionType(
              name = index.getName(union),
              variants = elements.flatMap { element ->
                  makeVariants(
                      union = union,
                      element = element,
                      shared = shared,
                  )
              },
              shared = shared,
          )
      }

      private fun makeVariants(
          union: ContractSource,
          element: Node,
          shared: TypeUse?,
      ): List<Variant> {
          if (element.isFlag(Constructs.INLINE)) {
              val source = index.getSource(union, element.getText(Constructs.REF))
              return makeEntries(source, resolver.findValueType(source))
          }
          val kind = element.findString(Constructs.TYPE)
          val data = if (kind == null) {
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
              data
          } else {
              data.map { field -> field.copy(isOverride = true) }
          }
          return listOf(Variant.Data(name = index.getVariantName(union, element), fields = variantFields))
      }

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
  `linking/Linker.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.uidesign.generator.reading.Checked
  import io.github.nakulov.uidesign.generator.reading.ContractSource

  // Битые ссылки — ошибки, тогда описаний нет: вывод не пишется по неполному графу.
  internal class Linker {

      fun makeDeclarations(sources: List<ContractSource>): Checked<List<Declaration>> {
          val index = ContractIndex(sources)
          val graph = ContractGraph(index, sources)
          val problems = graph.findProblems()
          if (problems.isNotEmpty()) {
              return Checked(value = emptyList(), problems = problems)
          }
          val resolver = TypeResolver(index, graph)
          val values = ValueLinker(index, resolver)
          val fields = FieldLinker(
              index = index,
              graph = graph,
              resolver = resolver,
              values = values,
          )
          val declarations = DeclarationLinker(
              index = index,
              graph = graph,
              resolver = resolver,
              fields = fields,
              values = values,
          )
          return Checked(
              value = graph.getReachable().mapNotNull { source -> declarations.findDeclaration(source) },
              problems = emptyList(),
          )
      }
  }
  ```
- [x] 9. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*'` — `BUILD SUCCESSFUL` (`LinkerSpec` и `ValueLinkerSpec`).
- [x] 10. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`; `kotlin/gradlew -p kotlin :generator:koverLog` — `application line coverage: N%`; поднять `coverageMinBound` в `kotlin/generator/build.gradle.kts` до N с округлением вниз, комментарий — «замер после связывания»; снова `:generator:check` — `BUILD SUCCESSFUL`. Падает `koverVerify` (покрытие ниже порога PR 2) — непокрытые строки в `kotlin/generator/build/reports/kover/html`: на каждую — случай в `LinkerSpecData.kt` (KT-TEST-7), порог не снижать, ⚠️ в «Прогресс».
- [x] 11. Коммит: «Контракты связываются в описание типов» — тесты и код вместе.

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: шкала, компонент, обобщение, сужение, пропуски и ошибки ссылок — в `LinkerSpec`, значения — в `ValueLinkerSpec`
- [x] Крайние случаи обработаны: объект-вариант без полей, `custom` роли, именованный тип в варианте, статус объектом с `status`, пропущенные значение `enum` и элемент `oneOf`
- [x] Документация: не нужна — описание типов внутреннее

## PR 4: описание типов выводится в Kotlin
**Объём:** `kotlin/generator/…/emitting/` — имена, типы, значения, границы, конструкции, файлы, тесты; `kotlin/generator/build.gradle.kts` — KotlinPoet и порог; 19 файлов

Код и тесты — в пакете `io.github.nakulov.uidesign.generator.emitting`. Ожидаемый текст — вывод KotlinPoet 2.5.0: `public` явно (кроме `override`), `value` — ключевое слово-модификатор и пишется в обратных кавычках, параметры конструктора — по строке с запятой в конце, тело `init` — из тела первичного конструктора.

### Задача 8: имена, значения, границы и конструкции Kotlin
- Изменить: `kotlin/generator/build.gradle.kts` — KotlinPoet, порог
- Создать: `emitting/KotlinNames.kt`, `emitting/TypeNames.kt`, `emitting/ValueCode.kt`, `emitting/RequireCode.kt`
- Создать: `emitting/FieldCode.kt`, `emitting/ObjectEmitter.kt`, `emitting/BaseEmitter.kt`, `emitting/EnumEmitter.kt`, `emitting/UnionEmitter.kt`, `emitting/RoleEmitter.kt`, `emitting/NamedEmitter.kt`, `emitting/KotlinOutput.kt`
- Создать: `emitting/ValueCodeSpec.kt`, `emitting/ValueCodeSpecData.kt`, `emitting/RequireCodeSpec.kt`, `emitting/RequireCodeSpecData.kt`, `emitting/KotlinOutputSpec.kt`, `emitting/KotlinOutputSpecData.kt`

Тест: `ValueCodeSpec` (шаг 2), `RequireCodeSpec` (шаг 4), `KotlinOutputSpec` (шаг 6). Имена и типы Kotlin (`KotlinNames`, `TypeNames`) и `FieldCode` видны через них; задача одна, чтобы `check` с порогом Kover шёл один раз — со всеми тремя спеками.

- [x] 1. В `kotlin/generator/build.gradle.kts` в `dependencies` после `implementation(libs.kotlinx.serialization.json)` добавить:
  ```kotlin
      implementation(libs.kotlinpoet)
  ```
- [x] 2. Тест `emitting/ValueCodeSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.CodeBlock
  import io.github.nakulov.uidesign.generator.linking.Name
  import io.github.nakulov.uidesign.generator.linking.TypeUse
  import io.github.nakulov.uidesign.generator.linking.Value
  import io.github.nakulov.uidesign.generator.reading.Constructs
  import kotlinx.serialization.json.JsonPrimitive

  const val OUTPUT_PACKAGE = "io.github.nakulov.uidesign"
  const val PADDING_CODE = "io.github.nakulov.uidesign.core.padding.Padding.All(`value` = " +
      "io.github.nakulov.uidesign.foundation.spacing.Spacing.Zero)"
  const val TRANSLUCENT_CODE = "io.github.nakulov.uidesign.runtime.ColorValue(argb = 0x141E2B44L)"
  const val OPAQUE_CODE = "io.github.nakulov.uidesign.runtime.ColorValue(argb = 0xFFC9A227L)"
  const val PLAIN_CODE = "io.github.nakulov.uidesign.core.appearance.Appearance.Plain()"

  // `CodeBlock` равен другому по тексту: `equals` KotlinPoet сравнивает `toString`.
  fun makeCode(text: String): CodeBlock {
      return CodeBlock.of(text)
  }

  internal fun makeLiteral(kind: String, json: JsonPrimitive): Value {
      return Value.Literal(kind = kind, json = json)
  }

  internal fun makeSpacingZero(): Value {
      return Value.Single(
          type = TypeUse.Declared(name = Name(entity = "foundation/spacing", simple = "Spacing"), variant = "zero"),
      )
  }

  internal fun makePaddingValue(): Value {
      return Value.Construct(
          type = TypeUse.Declared(name = Name(entity = "core/padding", simple = "Padding"), variant = "all"),
          arguments = listOf(Constructs.VALUE to makeSpacingZero()),
      )
  }

  internal fun makePlainValue(): Value {
      return Value.Construct(
          type = TypeUse.Declared(name = Name(entity = "core/appearance", simple = "Appearance"), variant = "plain"),
          arguments = emptyList(),
      )
  }
  ```
  `emitting/ValueCodeSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.github.nakulov.uidesign.generator.reading.Constructs
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.json.JsonPrimitive

  class ValueCodeSpec : BehaviorSpec({
      val names = KotlinNames(OUTPUT_PACKAGE)
      val code = ValueCode(names, TypeNames(names))

      withGivens(
          nameFn = { case -> "код значения: ${case.arg1}" },
          case(
              arg1 = "строка",
              arg2 = makeLiteral(Constructs.STRING, JsonPrimitive(value = "Привет")),
              arg3 = "\"Привет\"",
          ),
          case(
              arg1 = "целое",
              arg2 = makeLiteral(Constructs.INTEGER, JsonPrimitive(value = 8)),
              arg3 = "8",
          ),
          case(
              arg1 = "дробное",
              arg2 = makeLiteral(Constructs.FLOAT, JsonPrimitive(value = 1.5)),
              arg3 = "1.5f",
          ),
          case(
              arg1 = "дробное без дроби",
              arg2 = makeLiteral(Constructs.FLOAT, JsonPrimitive(value = 0)),
              arg3 = "0f",
          ),
          case(
              arg1 = "логическое",
              arg2 = makeLiteral(Constructs.BOOLEAN, JsonPrimitive(value = true)),
              arg3 = "true",
          ),
          case(
              arg1 = "цвет с прозрачностью",
              arg2 = makeLiteral(Constructs.COLOR, JsonPrimitive(value = "#1E2B4414")),
              arg3 = TRANSLUCENT_CODE,
          ),
          case(
              arg1 = "цвет без прозрачности",
              arg2 = makeLiteral(Constructs.COLOR, JsonPrimitive(value = "#C9A227")),
              arg3 = OPAQUE_CODE,
          ),
          case(
              arg1 = "значение шкалы",
              arg2 = makeSpacingZero(),
              arg3 = "io.github.nakulov.uidesign.foundation.spacing.Spacing.Zero",
          ),
          case(
              arg1 = "вариант с полем",
              arg2 = makePaddingValue(),
              arg3 = PADDING_CODE,
          ),
          case(
              arg1 = "вариант без переданных полей",
              arg2 = makePlainValue(),
              arg3 = PLAIN_CODE,
          ),
      ) { _, value, expected ->
          shouldReturnTest(makeCode(expected)) {
              code.getCode(value)
          }
      }
  })
  ```
- [x] 3. Код `emitting/KotlinNames.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import io.github.nakulov.uidesign.generator.linking.Name

  // Пакет на сущность: `<база>.<слой>.<сущность в нижнем регистре>`, рукописные типы — в `<база>.runtime`.
  internal class KotlinNames(
      private val basePackage: String,
  ) {

      companion object {

          const val RUNTIME = "runtime"
          const val COLOR_VALUE = "ColorValue"
          const val PAYLOAD = "Payload"
          const val PARAMETER = "T"
          const val CUSTOM_CLASS = "Custom"
          const val NAME_FORMAT = "%N"
          const val STRING_FORMAT = "%S"
          const val ARGUMENT_FORMAT = "%N·=·%L"

          fun toPascal(name: String): String = name.replaceFirstChar { char -> char.uppercaseChar() }
      }

      private val runtimePackage = "$basePackage.$RUNTIME"

      fun getPackage(name: Name): String = "$basePackage.${name.entity.lowercase().replace(oldChar = '/', newChar = '.')}"

      fun getClassName(name: Name): ClassName = ClassName(getPackage(name), name.simple)

      fun getRuntimeClass(simple: String): ClassName = ClassName(runtimePackage, simple)
  }
  ```
  `emitting/TypeNames.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.BOOLEAN
  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.FLOAT
  import com.squareup.kotlinpoet.INT
  import com.squareup.kotlinpoet.LIST
  import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
  import com.squareup.kotlinpoet.SET
  import com.squareup.kotlinpoet.STRING
  import com.squareup.kotlinpoet.TypeName
  import com.squareup.kotlinpoet.TypeVariableName
  import com.squareup.kotlinpoet.WildcardTypeName
  import io.github.nakulov.uidesign.generator.linking.Field
  import io.github.nakulov.uidesign.generator.linking.TypeUse
  import io.github.nakulov.uidesign.generator.reading.Constructs

  // Типы — по docs/project/contracts/format.md, «Примитивные типы», «Массивы».
  internal class TypeNames(
      private val names: KotlinNames,
  ) {

      fun getTypeName(type: TypeUse): TypeName = when (type) {
          is TypeUse.Primitive -> getPrimitive(type.kind)
          is TypeUse.Declared -> getDeclared(type)
          is TypeUse.Items -> getCollection(type).parameterizedBy(getTypeName(type.item))
          TypeUse.Parameter -> TypeVariableName(KotlinNames.PARAMETER)
      }

      fun getFieldType(field: Field): TypeName = getTypeName(field.type).copy(nullable = !field.isRequired)

      fun getClassName(type: TypeUse.Declared): ClassName {
          val owner = names.getClassName(type.name)
          val variant = type.variant
          return if (variant == null) {
              owner
          } else {
              owner.nestedClass(KotlinNames.toPascal(variant))
          }
      }

      private fun getDeclared(type: TypeUse.Declared): TypeName {
          val bound = type.bound
          val className = getClassName(type)
          return if (bound == null) {
              className
          } else {
              className.parameterizedBy(WildcardTypeName.producerOf(names.getClassName(bound)))
          }
      }

      private fun getCollection(items: TypeUse.Items): ClassName = if (items.isUnique) {
          SET
      } else {
          LIST
      }

      private fun getPrimitive(kind: String): TypeName = when (kind) {
          Constructs.STRING -> STRING
          Constructs.BOOLEAN -> BOOLEAN
          Constructs.INTEGER -> INT
          Constructs.FLOAT -> FLOAT
          Constructs.COLOR -> names.getRuntimeClass(KotlinNames.COLOR_VALUE)
          else -> names.getRuntimeClass(KotlinNames.PAYLOAD)
      }
  }
  ```
  `emitting/ValueCode.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.joinToCode
  import io.github.nakulov.uidesign.generator.linking.Value
  import io.github.nakulov.uidesign.generator.reading.Constructs

  private const val TYPE_FORMAT = "%T"
  private const val CALL_FORMAT = "%T(%L)"
  private const val COLOR_FORMAT = "%T(argb·=·%L)"
  private const val LITERAL_FORMAT = "%L"
  private const val SEPARATOR = ",·"
  private const val RGB_END = 7
  private const val ALPHA_END = 9
  private const val OPAQUE = "FF"

  // Значения — по docs/project/contracts/format.md, «Запись значений»; `·` — пробел без переноса строки KotlinPoet.
  internal class ValueCode(
      private val names: KotlinNames,
      private val types: TypeNames,
  ) {

      fun getCode(value: Value): CodeBlock = when (value) {
          is Value.Literal -> getLiteral(value)

          is Value.Single -> CodeBlock.of(TYPE_FORMAT, types.getClassName(value.type))

          is Value.Construct -> CodeBlock.of(
              CALL_FORMAT,
              types.getClassName(value.type),
              value.arguments.map { (name, argument) -> getArgument(name, argument) }
                  .joinToCode(separator = SEPARATOR),
          )
      }

      // `float` — с суффиксом `f`: иначе литерал Kotlin — Double.
      fun getNumber(number: Double, kind: String): String = when {
          kind == Constructs.INTEGER -> number.toLong().toString()
          number % 1.0 == 0.0 -> "${number.toLong()}f"
          else -> "${number}f"
      }

      private fun getArgument(name: String, argument: Value): CodeBlock = CodeBlock.of(
          KotlinNames.ARGUMENT_FORMAT,
          name,
          getCode(argument),
      )

      private fun getLiteral(literal: Value.Literal): CodeBlock {
          val content = literal.json.content
          return when (literal.kind) {
              Constructs.STRING -> CodeBlock.of(KotlinNames.STRING_FORMAT, content)

              Constructs.FLOAT -> CodeBlock.of(LITERAL_FORMAT, getNumber(content.toDouble(), Constructs.FLOAT))

              Constructs.COLOR -> CodeBlock.of(
                  COLOR_FORMAT,
                  names.getRuntimeClass(KotlinNames.COLOR_VALUE),
                  getArgb(content),
              )

              else -> CodeBlock.of(LITERAL_FORMAT, content)
          }
      }

      // `#RRGGBB` или `#RRGGBBAA` → `0xAARRGGBBL` (format.md, «Запись значений», правило 6).
      private fun getArgb(color: String): String {
          val alpha = if (color.length == ALPHA_END) {
              color.substring(startIndex = RGB_END, endIndex = ALPHA_END)
          } else {
              OPAQUE
          }
          return "0x$alpha${color.substring(startIndex = 1, endIndex = RGB_END)}L"
      }
  }
  ```
- [x] 4. Тест `emitting/RequireCodeSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.uidesign.generator.linking.Bounds
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Field
  import io.github.nakulov.uidesign.generator.linking.Name
  import io.github.nakulov.uidesign.generator.linking.TypeUse
  import io.github.nakulov.uidesign.generator.linking.Variant
  import io.github.nakulov.uidesign.generator.reading.Constructs

  const val MIN_CODE = "require(`value` >= 0) { \"value: меньше 0\" }\n"
  const val FRACTION_CODE = "require(fraction == null || fraction > 0f) { \"fraction: должно быть больше 0\" }\n" +
      "require(fraction == null || fraction <= 1f) { \"fraction: больше 1\" }\n"
  const val PRIMITIVE_ORDER_CODE = "require(high.toDouble() >= low.toDouble()) { \"high: меньше low\" }\n"
  const val SHARED_ORDER_CODE =
      "require((max?.value?.toDouble() ?: Double.POSITIVE_INFINITY) >= min.value.toDouble()) { \"max: меньше min\" }\n"
  const val VARIANT_ORDER_CODE = "require(((max as? io.github.nakulov.uidesign.components.text.MaxLines.Count)" +
      "?.value?.toDouble() ?: Double.POSITIVE_INFINITY) >= ((min as? " +
      "io.github.nakulov.uidesign.components.text.MaxLines.Count)?.value?.toDouble() ?: Double.NEGATIVE_INFINITY))" +
      " { \"max: меньше min\" }\n"

  internal fun makeMinFields(): List<Field> {
      return listOf(
          Field(
              name = Constructs.VALUE,
              type = TypeUse.Primitive(kind = Constructs.INTEGER),
              isRequired = true,
              bounds = Bounds(min = 0.0),
          ),
      )
  }

  internal fun makeFractionFields(): List<Field> {
      return listOf(
          Field(
              name = "fraction",
              type = TypeUse.Primitive(kind = Constructs.FLOAT),
              isRequired = false,
              bounds = Bounds(exclusiveMin = 0.0, max = 1.0),
          ),
      )
  }

  internal fun makePrimitiveOrderFields(): List<Field> {
      val integer = TypeUse.Primitive(kind = Constructs.INTEGER)
      return listOf(
          Field(
              name = "low",
              type = integer,
              isRequired = true,
          ),
          Field(
              name = "high",
              type = integer,
              isRequired = true,
              notLessThan = "low",
          ),
      )
  }

  internal fun makeSizeName(): Name {
      return Name(entity = "foundation/size", simple = "Size")
  }

  internal fun makeSharedOrderFields(): List<Field> {
      val size = TypeUse.Declared(name = makeSizeName())
      return listOf(
          Field(
              name = "min",
              type = size,
              isRequired = true,
          ),
          Field(
              name = "max",
              type = size,
              isRequired = false,
              notLessThan = "min",
          ),
      )
  }

  internal fun makeMaxLinesName(): Name {
      return Name(entity = "components/text", simple = "MaxLines")
  }

  internal fun makeVariantOrderFields(): List<Field> {
      val lines = TypeUse.Declared(name = makeMaxLinesName())
      return listOf(
          Field(
              name = "min",
              type = lines,
              isRequired = true,
          ),
          Field(
              name = "max",
              type = lines,
              isRequired = true,
              notLessThan = "min",
          ),
      )
  }

  internal fun makeOrderDeclarations(): Map<Name, Declaration> {
      val count = Variant.Data(
          name = "count",
          fields = listOf(
              Field(
                  name = Constructs.VALUE,
                  type = TypeUse.Primitive(kind = Constructs.INTEGER),
                  isRequired = true,
              ),
          ),
      )
      return mapOf(
          makeSizeName() to Declaration.UnionType(
              name = makeSizeName(),
              variants = emptyList(),
              shared = TypeUse.Primitive(kind = Constructs.INTEGER),
          ),
          makeMaxLinesName() to Declaration.UnionType(
              name = makeMaxLinesName(),
              variants = listOf(count, Variant.Empty(name = "unlimited")),
          ),
      )
  }
  ```
  `emitting/RequireCodeSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class RequireCodeSpec : BehaviorSpec({
      val names = KotlinNames(OUTPUT_PACKAGE)
      val types = TypeNames(names)
      val code = RequireCode(
          declarations = makeOrderDeclarations(),
          types = types,
          values = ValueCode(names, types),
      )

      withGivens(
          nameFn = { case -> "require: ${case.arg1}" },
          case(
              arg1 = "min у целого",
              arg2 = makeMinFields(),
              arg3 = MIN_CODE,
          ),
          case(
              arg1 = "exclusiveMin и max у необязательного дробного",
              arg2 = makeFractionFields(),
              arg3 = FRACTION_CODE,
          ),
          case(
              arg1 = "notLessThan между числами",
              arg2 = makePrimitiveOrderFields(),
              arg3 = PRIMITIVE_ORDER_CODE,
          ),
          case(
              arg1 = "notLessThan между шкалами с величинами",
              arg2 = makeSharedOrderFields(),
              arg3 = SHARED_ORDER_CODE,
          ),
          case(
              arg1 = "notLessThan между oneOf с числовым вариантом",
              arg2 = makeVariantOrderFields(),
              arg3 = VARIANT_ORDER_CODE,
          ),
      ) { _, fields, expected ->
          shouldReturnTest(makeCode(expected)) {
              code.getCode(fields)
          }
      }
  })
  ```
- [x] 5. Код `emitting/RequireCode.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.CodeBlock
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Field
  import io.github.nakulov.uidesign.generator.linking.Name
  import io.github.nakulov.uidesign.generator.linking.TypeUse
  import io.github.nakulov.uidesign.generator.linking.Variant
  import io.github.nakulov.uidesign.generator.reading.Constructs

  private const val REQUIRE_FORMAT = "require(%L)·{·%S·}"
  private const val COMPARISON_FORMAT = "%N·%L·%L"
  private const val OPTIONAL_FORMAT = "%N·==·null·||·%L"
  private const val ORDER_FORMAT = "%L·>=·%L"
  private const val ELVIS_FORMAT = "(%L·?:·%L)"
  private const val NUMBER_FORMAT = "%N%LtoDouble()"
  private const val VALUE_FORMAT = "%N%Lvalue%LtoDouble()"
  private const val VARIANT_FORMAT = "(%N·as?·%T)?.value?.toDouble()"
  private const val UPPER = "Double.POSITIVE_INFINITY"
  private const val LOWER = "Double.NEGATIVE_INFINITY"
  private const val AT_LEAST = ">="
  private const val ABOVE = ">"
  private const val AT_MOST = "<="
  private const val CALL = "."
  private const val SAFE_CALL = "?."
  private val NUMBERS = setOf(TypeUse.Primitive(kind = Constructs.INTEGER), TypeUse.Primitive(kind = Constructs.FLOAT))

  // Границы чисел — `require` в конструкторе (docs/project/contracts/format.md, «Границы чисел», правило 6). У
  // `notLessThan` сравниваются числа: вариант без числа даёт бесконечность и подходит всегда (правило 3).
  internal class RequireCode(
      private val declarations: Map<Name, Declaration>,
      private val types: TypeNames,
      private val values: ValueCode,
  ) {

      fun getCode(fields: List<Field>): CodeBlock {
          val builder = CodeBlock.builder()
          fields.flatMap { field -> getChecks(field, fields) }
              .forEach { (condition, message) ->
                  builder.addStatement(
                      REQUIRE_FORMAT,
                      condition,
                      message,
                  )
              }
          return builder.build()
      }

      private fun getChecks(field: Field, fields: List<Field>): List<Pair<CodeBlock, String>> {
          val order = fields.firstOrNull { sibling -> sibling.name == field.notLessThan }
              ?.let { lower -> getOrder(field, lower) to "${field.name}: меньше ${lower.name}" }
          return getBoundChecks(field) + listOfNotNull(order)
      }

      private fun getBoundChecks(field: Field): List<Pair<CodeBlock, String>> {
          val kind = (field.type as? TypeUse.Primitive)?.kind ?: return emptyList()
          val bounds = field.bounds
          val name = field.name
          val min = bounds.min?.let { limit ->
              val bound = getBound(
                  field = field,
                  operator = AT_LEAST,
                  limit = values.getNumber(limit, kind),
              )
              bound to "$name: меньше ${getShown(limit)}"
          }
          val above = bounds.exclusiveMin?.let { limit ->
              val bound = getBound(
                  field = field,
                  operator = ABOVE,
                  limit = values.getNumber(limit, kind),
              )
              bound to "$name: должно быть больше ${getShown(limit)}"
          }
          val max = bounds.max?.let { limit ->
              val bound = getBound(
                  field = field,
                  operator = AT_MOST,
                  limit = values.getNumber(limit, kind),
              )
              bound to "$name: больше ${getShown(limit)}"
          }
          return listOfNotNull(
              min,
              above,
              max,
          )
      }

      private fun getBound(
          field: Field,
          operator: String,
          limit: String,
      ): CodeBlock {
          val comparison = CodeBlock.of(
              COMPARISON_FORMAT,
              field.name,
              operator,
              limit,
          )
          return if (field.isRequired) {
              comparison
          } else {
              CodeBlock.of(
                  OPTIONAL_FORMAT,
                  field.name,
                  comparison,
              )
          }
      }

      private fun getOrder(upper: Field, lower: Field): CodeBlock = CodeBlock.of(
          ORDER_FORMAT,
          getNumber(upper, UPPER),
          getNumber(lower, LOWER),
      )

      private fun getNumber(field: Field, fallback: String): CodeBlock {
          val (access, isNullable) = getAccess(field)
          return if (isNullable) {
              CodeBlock.of(
                  ELVIS_FORMAT,
                  access,
                  fallback,
              )
          } else {
              access
          }
      }

      // Шкала с величинами и именованный тип читают `value`.
      private fun getAccess(field: Field): Pair<CodeBlock, Boolean> {
          val call = if (field.isRequired) {
              CALL
          } else {
              SAFE_CALL
          }
          val type = field.type
          val declaration = (type as? TypeUse.Declared)?.let { declared -> declarations[declared.name] }
          val isShared = declaration is Declaration.NamedType || (declaration as? Declaration.UnionType)?.shared != null
          return when {
              type is TypeUse.Primitive -> CodeBlock.of(
                  NUMBER_FORMAT,
                  field.name,
                  call,
              ) to !field.isRequired

              isShared -> CodeBlock.of(
                  VALUE_FORMAT,
                  field.name,
                  call,
                  call,
              ) to !field.isRequired

              declaration is Declaration.UnionType -> CodeBlock.of(
                  VARIANT_FORMAT,
                  field.name,
                  getNumericVariant(declaration),
              ) to true

              else -> error(message = "${field.name}: notLessThan у поля без числа")
          }
      }

      private fun getNumericVariant(union: Declaration.UnionType): ClassName {
          val variant = union.variants.filterIsInstance<Variant.Data>()
              .first { data -> data.fields.singleOrNull()?.type in NUMBERS }
          return types.getClassName(TypeUse.Declared(name = union.name, variant = variant.name))
      }

      private fun getShown(limit: Double): String = if (limit % 1.0 == 0.0) {
          limit.toLong().toString()
      } else {
          limit.toString()
      }
  }
  ```
- [x] 6. Тест `emitting/KotlinOutputSpecData.kt` (строки сырых строк — с начала строки, без отступа плана):
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.linking.Bounds
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Field
  import io.github.nakulov.uidesign.generator.linking.Name
  import io.github.nakulov.uidesign.generator.linking.TypeUse
  import io.github.nakulov.uidesign.generator.linking.Value
  import io.github.nakulov.uidesign.generator.linking.Variant
  import io.github.nakulov.uidesign.generator.reading.Constructs
  import kotlinx.serialization.json.JsonPrimitive

  const val COUNT_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.text

  import kotlin.jvm.JvmInline

  @JvmInline
  public value class Count(
      public val `value`: Int,
  ) {
      init {
          require(`value` >= 1) { "value: меньше 1" }
      }
  }
  """
  const val SIZING_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.layout

  public enum class LayoutSizing {
      Hug,
      Fill,
  }
  """
  const val SPACING_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.foundation.spacing

  public sealed interface Spacing {
      public val `value`: Int

      public data object Zero : Spacing {
          override val `value`: Int = 0
      }

      public data class Custom(
          override val `value`: Int,
      ) : Spacing {
          init {
              require(`value` >= 0) { "value: меньше 0" }
          }
      }
  }
  """
  const val TINT_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.foundation.colorrole

  import io.github.nakulov.uidesign.runtime.ColorValue

  public interface Tint {
      public val name: String

      public val `value`: ColorValue

      public data class Custom(
          override val `value`: ColorValue,
      ) : Tint {
          override val name: String = "custom"
      }
  }
  """
  const val BOX_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.components.box

  import io.github.nakulov.uidesign.core.component.Component
  import io.github.nakulov.uidesign.core.component.ComponentId

  public data class Box(
      override val id: ComponentId? = null,
      public val width: Int,
      public val enabled: Boolean = true,
  ) : Component {
      init {
          require(width >= 0) { "width: меньше 0" }
      }
  }
  """

  internal fun makeCountDeclaration(): Declaration {
      return Declaration.NamedType(
          name = Name(entity = "core/text", simple = "Count"),
          kind = Constructs.INTEGER,
          bounds = Bounds(min = 1.0),
      )
  }

  internal fun makeCountFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/core/text/Count.kt", text = COUNT_TEXT)
  }

  internal fun makeSizingDeclaration(): Declaration {
      return Declaration.EnumType(
          name = Name(entity = "core/layout", simple = "LayoutSizing"),
          entries = listOf(Variant.Empty(name = "hug"), Variant.Empty(name = "fill")),
      )
  }

  internal fun makeSizingFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/core/layout/LayoutSizing.kt", text = SIZING_TEXT)
  }

  internal fun makeSpacingDeclaration(): Declaration {
      val integer = TypeUse.Primitive(kind = Constructs.INTEGER)
      val custom = Field(
          name = Constructs.VALUE,
          type = integer,
          isRequired = true,
          bounds = Bounds(min = 0.0),
          isOverride = true,
      )
      return Declaration.UnionType(
          name = Name(entity = "foundation/spacing", simple = "Spacing"),
          variants = listOf(
              Variant.Empty(
                  name = "zero",
                  value = Value.Literal(kind = Constructs.INTEGER, json = JsonPrimitive(value = 0)),
              ),
              Variant.Data(name = Constructs.CUSTOM, fields = listOf(custom)),
          ),
          shared = integer,
      )
  }

  internal fun makeSpacingFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/foundation/spacing/Spacing.kt", text = SPACING_TEXT)
  }

  internal fun makeTintDeclaration(): Declaration {
      return Declaration.RoleType(
          name = Name(entity = "foundation/colorRole", simple = "Tint"),
          valueType = TypeUse.Primitive(kind = Constructs.COLOR),
          isCustom = true,
      )
  }

  internal fun makeTintFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/foundation/colorrole/Tint.kt", text = TINT_TEXT)
  }

  internal fun makeBoxDeclaration(): Declaration {
      val component = Name(entity = "core/component", simple = "Component")
      return Declaration.ObjectType(
          name = Name(entity = "components/box", simple = "Box"),
          fields = listOf(
              Field(
                  name = "id",
                  type = TypeUse.Declared(name = Name(entity = "core/component", simple = "ComponentId")),
                  isRequired = false,
                  isOverride = true,
              ),
              Field(
                  name = "width",
                  type = TypeUse.Primitive(kind = Constructs.INTEGER),
                  isRequired = true,
                  bounds = Bounds(min = 0.0),
              ),
              Field(
                  name = "enabled",
                  type = TypeUse.Primitive(kind = Constructs.BOOLEAN),
                  isRequired = true,
                  default = Value.Literal(kind = Constructs.BOOLEAN, json = JsonPrimitive(value = true)),
              ),
          ),
          parent = component,
      )
  }

  internal fun makeBoxFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/components/box/Box.kt", text = BOX_TEXT)
  }
  ```
  `emitting/KotlinOutputSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class KotlinOutputSpec : BehaviorSpec({
      withGivens(
          nameFn = { case -> "вывод: ${case.arg1}" },
          case(
              arg1 = "именованный тип с границей",
              arg2 = listOf(makeCountDeclaration()),
              arg3 = listOf(makeCountFile()),
          ),
          case(
              arg1 = "перечисление",
              arg2 = listOf(makeSizingDeclaration()),
              arg3 = listOf(makeSizingFile()),
          ),
          case(
              arg1 = "шкала с общей величиной",
              arg2 = listOf(makeSpacingDeclaration()),
              arg3 = listOf(makeSpacingFile()),
          ),
          case(
              arg1 = "роль с custom",
              arg2 = listOf(makeTintDeclaration()),
              arg3 = listOf(makeTintFile()),
          ),
          case(
              arg1 = "реализация базовой модели",
              arg2 = listOf(makeBoxDeclaration()),
              arg3 = listOf(makeBoxFile()),
          ),
          case(
              arg1 = "файлы — по пути, не по порядку описаний",
              arg2 = listOf(makeSpacingDeclaration(), makeCountDeclaration()),
              arg3 = listOf(makeCountFile(), makeSpacingFile()),
          ),
      ) { _, declarations, expected ->
          shouldReturnTest(expected) {
              KotlinOutput(basePackage = OUTPUT_PACKAGE, declarations = declarations).makeFiles()
          }
      }
  })
  ```
- [x] 7. Код `emitting/FieldCode.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.FunSpec
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.ParameterSpec
  import com.squareup.kotlinpoet.PropertySpec
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Field

  private const val NULL_FORMAT = "null"

  // Поле в коде (format.md, «Свойства»): необязательное — `T? = null`, `default` и `defaultsTo` — значение.
  internal class FieldCode(
      private val types: TypeNames,
      private val values: ValueCode,
  ) {

      fun getParameter(field: Field): ParameterSpec {
          val builder = ParameterSpec.builder(field.name, types.getFieldType(field))
          getDefault(field)?.let { code -> builder.defaultValue(code) }
          return builder.build()
      }

      fun getProperty(field: Field, isAbstract: Boolean = false): PropertySpec {
          val builder = PropertySpec.builder(field.name, types.getFieldType(field))
          if (field.isOverride) {
              builder.addModifiers(KModifier.OVERRIDE)
          }
          if (!isAbstract) {
              builder.initializer(KotlinNames.NAME_FORMAT, field.name)
          }
          return builder.build()
      }

      // Границы — в теле первичного конструктора (`init`): объект с нарушением не создаётся.
      fun makeWithFields(
          builder: TypeSpec.Builder,
          fields: List<Field>,
          requires: CodeBlock,
      ): TypeSpec.Builder {
          val constructor = FunSpec.constructorBuilder()
              .addCode(requires)
          fields.forEach { field ->
              constructor.addParameter(getParameter(field))
              builder.addProperty(getProperty(field))
          }
          return builder.primaryConstructor(constructor.build())
      }

      private fun getDefault(field: Field): CodeBlock? {
          val default = field.default
          val defaultsTo = field.defaultsTo
          return when {
              default != null -> values.getCode(default)
              defaultsTo != null -> CodeBlock.of(KotlinNames.NAME_FORMAT, defaultsTo)
              !field.isRequired -> CodeBlock.of(NULL_FORMAT)
              else -> null
          }
      }
  }
  ```
  `emitting/ObjectEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.TypeSpec
  import com.squareup.kotlinpoet.TypeVariableName
  import io.github.nakulov.uidesign.generator.linking.Declaration

  // `object` → `data class`; без полей — `data object`; обобщённый — `<T : Base>`; реализация — `: Base`.
  internal class ObjectEmitter(
      private val names: KotlinNames,
      private val fields: FieldCode,
      private val requires: RequireCode,
  ) {

      fun getType(declaration: Declaration.ObjectType): TypeSpec {
          val simple = declaration.name.simple
          val builder = if (declaration.fields.isEmpty()) {
              TypeSpec.objectBuilder(simple)
          } else {
              fields.makeWithFields(
                  builder = TypeSpec.classBuilder(simple),
                  fields = declaration.fields,
                  requires = requires.getCode(declaration.fields),
              )
          }
          declaration.bound?.let { bound ->
              builder.addTypeVariable(TypeVariableName(KotlinNames.PARAMETER, names.getClassName(bound)))
          }
          declaration.parent?.let { parent -> builder.addSuperinterface(names.getClassName(parent)) }
          return builder.addModifiers(KModifier.DATA)
              .build()
      }
  }
  ```
  `emitting/BaseEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration

  // `base` → `interface` с полями без значений: реализации — и библиотека, и продукт.
  internal class BaseEmitter(
      private val fields: FieldCode,
  ) {

      fun getType(declaration: Declaration.BaseType): TypeSpec {
          val builder = TypeSpec.interfaceBuilder(declaration.name.simple)
          declaration.fields.forEach { field -> builder.addProperty(fields.getProperty(field, isAbstract = true)) }
          return builder.build()
      }
  }
  ```
  `emitting/EnumEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.FunSpec
  import com.squareup.kotlinpoet.PropertySpec
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Variant
  import io.github.nakulov.uidesign.generator.reading.Constructs

  // `enum` → `enum class`; с `valueType` — величина в поле `value` каждого значения.
  internal class EnumEmitter(
      private val types: TypeNames,
      private val values: ValueCode,
  ) {

      fun getType(declaration: Declaration.EnumType): TypeSpec {
          val builder = TypeSpec.enumBuilder(declaration.name.simple)
          declaration.valueType?.let { valueType ->
              val type = types.getTypeName(valueType)
              val constructor = FunSpec.constructorBuilder()
                  .addParameter(Constructs.VALUE, type)
                  .build()
              val property = PropertySpec.builder(Constructs.VALUE, type)
                  .initializer(KotlinNames.NAME_FORMAT, Constructs.VALUE)
                  .build()
              builder.primaryConstructor(constructor)
                  .addProperty(property)
          }
          declaration.entries.forEach { entry ->
              builder.addEnumConstant(KotlinNames.toPascal(entry.name), makeConstant(entry))
          }
          return builder.build()
      }

      private fun makeConstant(entry: Variant.Empty): TypeSpec {
          val constant = TypeSpec.anonymousClassBuilder()
          entry.value?.let { value ->
              constant.addSuperclassConstructorParameter(
                  KotlinNames.ARGUMENT_FORMAT,
                  Constructs.VALUE,
                  values.getCode(value),
              )
          }
          return constant.build()
      }
  }
  ```
  `emitting/UnionEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.PropertySpec
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.TypeUse
  import io.github.nakulov.uidesign.generator.linking.Variant
  import io.github.nakulov.uidesign.generator.reading.Constructs

  // `oneOf` → `sealed interface` с вложенными вариантами (format.md, «Типы в коде»); шкала с величинами — общее поле
  // `value` (правило 7 «Композиции типов»).
  internal class UnionEmitter(
      private val names: KotlinNames,
      private val types: TypeNames,
      private val values: ValueCode,
      private val fields: FieldCode,
      private val requires: RequireCode,
  ) {

      fun getType(declaration: Declaration.UnionType): TypeSpec {
          val union = names.getClassName(declaration.name)
          val shared = declaration.shared
          val builder = TypeSpec.interfaceBuilder(union)
              .addModifiers(KModifier.SEALED)
          shared?.let { type ->
              val property = PropertySpec.builder(Constructs.VALUE, types.getTypeName(type))
                  .build()
              builder.addProperty(property)
          }
          declaration.variants.forEach { variant ->
              builder.addType(
                  getVariant(
                      union = union,
                      variant = variant,
                      shared = shared,
                  ),
              )
          }
          return builder.build()
      }

      private fun getVariant(
          union: ClassName,
          variant: Variant,
          shared: TypeUse?,
      ): TypeSpec {
          val simple = KotlinNames.toPascal(variant.name)
          val data = (variant as? Variant.Data)?.fields.orEmpty()
          val builder = if (data.isEmpty()) {
              TypeSpec.objectBuilder(simple)
          } else {
              fields.makeWithFields(
                  builder = TypeSpec.classBuilder(simple),
                  fields = data,
                  requires = requires.getCode(data),
              )
          }
          val value = (variant as? Variant.Empty)?.value
          if (value != null && shared != null) {
              val property = PropertySpec
                  .builder(
                      Constructs.VALUE,
                      types.getTypeName(shared),
                      KModifier.OVERRIDE,
                  )
                  .initializer(values.getCode(value))
                  .build()
              builder.addProperty(property)
          }
          return builder.addModifiers(KModifier.DATA)
              .addSuperinterface(union)
              .build()
      }
  }
  ```
  `emitting/RoleEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.FunSpec
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.PropertySpec
  import com.squareup.kotlinpoet.STRING
  import com.squareup.kotlinpoet.TypeName
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.reading.Constructs

  // `role` → `interface` с `name` и `value`, `custom` — `data class Custom` (format.md, «Типы в коде»).
  internal class RoleEmitter(
      private val names: KotlinNames,
      private val types: TypeNames,
  ) {

      fun getType(declaration: Declaration.RoleType): TypeSpec {
          val role = names.getClassName(declaration.name)
          val valueType = types.getTypeName(declaration.valueType)
          val builder = TypeSpec.interfaceBuilder(role)
              .addProperty(PropertySpec.builder(Constructs.NAME, STRING).build())
              .addProperty(PropertySpec.builder(Constructs.VALUE, valueType).build())
          if (declaration.isCustom) {
              builder.addType(makeCustom(role, valueType))
          }
          return builder.build()
      }

      private fun makeCustom(role: ClassName, valueType: TypeName): TypeSpec {
          val constructor = FunSpec.constructorBuilder()
              .addParameter(Constructs.VALUE, valueType)
              .build()
          val value = PropertySpec
              .builder(
                  Constructs.VALUE,
                  valueType,
                  KModifier.OVERRIDE,
              )
              .initializer(KotlinNames.NAME_FORMAT, Constructs.VALUE)
              .build()
          val name = PropertySpec
              .builder(
                  Constructs.NAME,
                  STRING,
                  KModifier.OVERRIDE,
              )
              .initializer(KotlinNames.STRING_FORMAT, Constructs.CUSTOM)
              .build()
          return TypeSpec.classBuilder(KotlinNames.CUSTOM_CLASS)
              .addModifiers(KModifier.DATA)
              .primaryConstructor(constructor)
              .addProperty(value)
              .addProperty(name)
              .addSuperinterface(role)
              .build()
      }
  }
  ```
  `emitting/NamedEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Field
  import io.github.nakulov.uidesign.generator.linking.TypeUse
  import io.github.nakulov.uidesign.generator.reading.Constructs

  // Именованный тип → `@JvmInline value class` с границами (format.md, «Типы в коде»).
  internal class NamedEmitter(
      private val fields: FieldCode,
      private val requires: RequireCode,
  ) {

      fun getType(declaration: Declaration.NamedType): TypeSpec {
          val value = listOf(
              Field(
                  name = Constructs.VALUE,
                  type = TypeUse.Primitive(kind = declaration.kind),
                  isRequired = true,
                  bounds = declaration.bounds,
              ),
          )
          return fields.makeWithFields(
              builder = TypeSpec.classBuilder(declaration.name.simple),
              fields = value,
              requires = requires.getCode(value),
          )
              .addModifiers(KModifier.VALUE)
              .addAnnotation(JvmInline::class)
              .build()
      }
  }
  ```
  `emitting/KotlinOutput.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.FileSpec
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.linking.Declaration

  private const val COMMENT = "Сгенерировано из contracts/: не править."
  private const val INDENT = "    "

  // Файлы — по пути: вывод детерминирован.
  internal class KotlinOutput(
      basePackage: String,
      private val declarations: List<Declaration>,
  ) {

      private val names = KotlinNames(basePackage)
      private val types = TypeNames(names)
      private val values = ValueCode(names, types)
      private val requires = RequireCode(
          declarations = declarations.associateBy { declaration -> declaration.name },
          types = types,
          values = values,
      )
      private val fields = FieldCode(types, values)
      private val objects = ObjectEmitter(
          names,
          fields,
          requires,
      )
      private val bases = BaseEmitter(fields)
      private val enums = EnumEmitter(types, values)
      private val unions = UnionEmitter(
          names = names,
          types = types,
          values = values,
          fields = fields,
          requires = requires,
      )
      private val roles = RoleEmitter(names, types)
      private val named = NamedEmitter(fields, requires)

      fun makeFiles(): List<TextFile> = declarations.map { declaration -> makeFile(declaration) }
          .sortedBy { file -> file.path }

      private fun makeFile(declaration: Declaration): TextFile {
          val packageName = names.getPackage(declaration.name)
          val simple = declaration.name.simple
          val spec = FileSpec.builder(packageName, simple)
              .addFileComment(COMMENT)
              .addKotlinDefaultImports(includeJvm = false, includeJs = false)
              .indent(INDENT)
              .addType(getType(declaration))
              .build()
          return TextFile(
              path = "${packageName.replace(oldChar = '.', newChar = '/')}/$simple.kt",
              text = spec.toString(),
          )
      }

      private fun getType(declaration: Declaration): TypeSpec = when (declaration) {
          is Declaration.ObjectType -> objects.getType(declaration)
          is Declaration.BaseType -> bases.getType(declaration)
          is Declaration.EnumType -> enums.getType(declaration)
          is Declaration.UnionType -> unions.getType(declaration)
          is Declaration.RoleType -> roles.getType(declaration)
          is Declaration.NamedType -> named.getType(declaration)
      }
  }
  ```
- [x] 8. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ValueCodeSpec*' --tests '*RequireCodeSpec*' --tests '*KotlinOutputSpec*'` — `BUILD SUCCESSFUL`. Падение на тексте — сверить `expected`/`actual` построчно: расхождение в пробелах или порядке членов — вывод KotlinPoet, поправить ожидание в `KotlinOutputSpecData.kt` и записать отличие в «Прогресс» ⚠️; расхождение в типах, значениях или `require` — ошибка кода, разобраться до коммита.
- [x] 9. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`; `kotlin/gradlew -p kotlin :generator:koverLog` — `application line coverage: N%`; поднять `coverageMinBound` до N с округлением вниз, комментарий — «замер после вывода Kotlin»; снова `:generator:check` — `BUILD SUCCESSFUL`. Падает `koverVerify` — непокрытые строки в `kotlin/generator/build/reports/kover/html`: на каждую — случай в спеке её класса (KT-TEST-7), порог не снижать, ⚠️ в «Прогресс».
- [x] 10. Коммит: «Описание типов выводится в Kotlin» — тесты и код вместе.

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: все шесть конструкций таблицы выводятся (`KotlinOutputSpec` — пять, `base` — через `BaseEmitter` в PR 5 на реальных контрактах)
- [x] Крайние случаи обработаны: ключевое слово `value` в именах, цвет без прозрачности, необязательное поле с границей, `notLessThan` у шкалы и у `oneOf` с числовым вариантом
- [x] Документация: не нужна — вывод описывает таблица конструкций этого плана, правила — format.md

## PR 5: модели собираются из контрактов задачей Gradle
**Объём:** `kotlin/generator/` — файлы на диске, `Generator`, `Main`, данные тестов; `kotlin/models/` — модуль KMP, `runtime`, задача `generateModels`; `kotlin/settings.gradle.kts`; 19 файлов

### Задача 9: файлы на диске
- Создать: `files/GeneratorFiles.kt`, `files/DiskFiles.kt`
- Создать: `files/DiskFilesSpec.kt`, `files/DiskFilesSpecData.kt`, `files/DiskFilesSpecTree.kt`
- Создать: `kotlin/generator/src/test/fixtures/input/contracts/core/sample/Sample.json`, `kotlin/generator/src/test/fixtures/input/contracts/core/sample/definitions/SampleKind.json`, `kotlin/generator/src/test/fixtures/input/contract.schema.json`
- Изменить: `kotlin/generator/build.gradle.kts` — путь к данным тестов

`DiskFiles` ничего не фильтрует, кроме расширения `.json`: что из файлов контракт, решает `ContractReader` (задача 6). Содержимое данных тестов не важно — проверяются пути и текст.

- [x] 1. Данные тестов — три файла с текстом `{}` и переводом строки в конце (JSON-FMT-1: пустой объект — одной строкой):
  - `kotlin/generator/src/test/fixtures/input/contracts/core/sample/Sample.json`
  - `kotlin/generator/src/test/fixtures/input/contracts/core/sample/definitions/SampleKind.json`
  - `kotlin/generator/src/test/fixtures/input/contract.schema.json`
- [x] 2. В `kotlin/generator/build.gradle.kts` блок `tasks.test` заменить:
  ```kotlin
  // Kotest — на JUnit Platform: плагин standards.kotlin его не включает, без строки Gradle не найдёт спеки.
  // DiskFilesSpec читает настоящие папки: путь к данным тестов — свойством.
  tasks.test {
      useJUnitPlatform()
      systemProperty(
          /* name = */ "generator.fixtures",
          /* value = */ layout.projectDirectory.dir(/* path = */ "src/test/fixtures").asFile.path,
      )
  }
  ```
- [x] 3. Тест `files/DiskFilesSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.files

  const val FIXTURE_TEXT = "{}\n"
  const val OUTPUT_PATH = "io/example/A.kt"
  const val OUTPUT_TEXT = "class A\n"

  internal fun makeFixtureContracts(): List<TextFile> {
      return listOf(
          TextFile(path = "core/sample/Sample.json", text = FIXTURE_TEXT),
          TextFile(path = "core/sample/definitions/SampleKind.json", text = FIXTURE_TEXT),
      )
  }

  internal fun makeFixtureSchema(): TextFile {
      return TextFile(path = "contract.schema.json", text = FIXTURE_TEXT)
  }

  internal fun makeOutputFiles(): List<TextFile> {
      return listOf(TextFile(path = OUTPUT_PATH, text = OUTPUT_TEXT))
  }

  fun makeReplacedTree(): Map<String, String> {
      return mapOf(OUTPUT_PATH to OUTPUT_TEXT)
  }
  ```
  `files/DiskFilesSpecTree.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.files

  import java.nio.file.Files
  import java.nio.file.Path
  import kotlin.io.path.Path
  import kotlin.io.path.createDirectories
  import kotlin.io.path.invariantSeparatorsPathString
  import kotlin.io.path.isRegularFile
  import kotlin.io.path.readText
  import kotlin.io.path.writeText

  private const val FIXTURES_PROPERTY = "generator.fixtures"

  // Исключение KT-TEST-6: DiskFiles — адаптер файловой системы, диск за интерфейсом не спрятать; его проверяют на
  // настоящих папках — данных src/test/fixtures и временной папке Kotest, а дерево вывода переводится в «путь → текст».
  internal fun makeDiskFiles(output: Path): DiskFiles {
      val input = Path(System.getProperty(FIXTURES_PROPERTY)).resolve(/* other = */ "input")
      return DiskFiles(
          contracts = input.resolve(/* other = */ "contracts"),
          schema = input.resolve(/* other = */ "contract.schema.json"),
          output = output,
      )
  }

  internal fun writeStaleFile(output: Path) {
      val stale = output.resolve(/* other = */ "old/Stale.kt")
      stale.parent.createDirectories()
      stale.writeText(text = "stale")
  }

  internal fun readTree(root: Path): Map<String, String> = Files.walk(root).use { paths ->
      paths.filter { path -> path.isRegularFile() }
          .toList()
          .associate { path -> root.relativize(path).invariantSeparatorsPathString to path.readText() }
  }
  ```
  `files/DiskFilesSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.files

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.then
  import io.github.nakulov.kotestkit.`when`
  import io.kotest.core.spec.style.BehaviorSpec
  import io.kotest.engine.spec.tempdir
  import io.kotest.matchers.shouldBe

  class DiskFilesSpec : BehaviorSpec({
      val output = tempdir().toPath()
      val files = makeDiskFiles(output)

      shouldReturnTest(
          makeFixtureContracts(),
          options = TestOptions(name = "папка контрактов: все файлы JSON, пути от неё, по порядку"),
      ) {
          files.readContracts()
      }

      shouldReturnTest(makeFixtureSchema(), options = TestOptions(name = "схема: имя файла и текст")) {
          files.readSchema()
      }

      given(name = "в папке вывода старый файл") {
          writeStaleFile(output)
          `when` {
              files.replaceOutput(makeOutputFiles())
              then {
                  readTree(output) shouldBe makeReplacedTree()
              }
          }
      }
  })
  ```
- [x] 4. Код `files/GeneratorFiles.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.files

  internal interface GeneratorFiles {

      fun readContracts(): List<TextFile>

      fun readSchema(): TextFile

      fun replaceOutput(files: List<TextFile>)
  }
  ```
  `files/DiskFiles.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.files

  import java.nio.file.Files
  import java.nio.file.Path
  import kotlin.io.path.createDirectories
  import kotlin.io.path.extension
  import kotlin.io.path.invariantSeparatorsPathString
  import kotlin.io.path.isRegularFile
  import kotlin.io.path.readText
  import kotlin.io.path.writeText

  private const val JSON = "json"

  internal class DiskFiles(
      private val contracts: Path,
      private val schema: Path,
      private val output: Path,
  ) : GeneratorFiles {

      override fun readContracts(): List<TextFile> = Files.walk(contracts).use { paths ->
          paths.filter { path -> path.isRegularFile() && path.extension == JSON }
              .toList()
              .map { path ->
                  TextFile(
                      path = contracts.relativize(path).invariantSeparatorsPathString,
                      text = path.readText(),
                  )
              }
              .sortedBy { file -> file.path }
      }

      override fun readSchema(): TextFile = TextFile(path = schema.fileName.toString(), text = schema.readText())

      override fun replaceOutput(files: List<TextFile>) {
          output.toFile().deleteRecursively()
          files.forEach { file ->
              val target = output.resolve(file.path)
              target.parent.createDirectories()
              target.writeText(file.text)
          }
      }
  }
  ```
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*DiskFilesSpec*'` — `BUILD SUCCESSFUL`.
- [x] 6. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`.
- [x] 7. Коммит: «Генератор читает вход и заменяет вывод на диске».

### Задача 10: генератор и точка входа
- Создать: `Generator.kt`, `Main.kt` (пакет `io.github.nakulov.uidesign.generator`)
- Создать: `GeneratorSpec.kt`, `GeneratorSpecData.kt`
- Изменить: `kotlin/generator/build.gradle.kts` — mockk, исключение `MainKt`, порог

- [x] 1. В `kotlin/generator/build.gradle.kts`: в `dependencies` добавить `testImplementation(libs.mockk)`; в конец файла:
  ```kotlin
  kover {
      reports {
          filters {
              excludes {
                  // Точка входа: exitProcess завершает JVM, в тестах её не вызвать (KT-TEST-7); проверяется задачей
                  // :models:generateModels на настоящих контрактах и на контракте с ошибкой (задача 11).
                  classes("io.github.nakulov.uidesign.generator.MainKt")
              }
          }
      }
  }
  ```
- [x] 2. Тест `GeneratorSpecData.kt` (строки сырой строки `SAMPLE_KOTLIN` — с начала строки, без отступа плана):
  ```kotlin
  package io.github.nakulov.uidesign.generator

  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.reading.Problem

  const val GENERATOR_PACKAGE = "io.github.nakulov.uidesign"
  const val SAMPLE_PATH = "core/sample/Sample.json"
  const val SAMPLE_CONTRACT = """{"name": "Sample", "type": "integer", "min": 0}"""
  const val UNKNOWN_CONTRACT = """{"name": "Sample", "type": "integer", "alias": 1}"""
  const val BROKEN_CONTRACT = """{"name": "Broken", "type": "object", "extends": "Missing"}"""
  const val SAMPLE_KOTLIN = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.sample

  import kotlin.jvm.JvmInline

  @JvmInline
  public value class Sample(
      public val `value`: Int,
  ) {
      init {
          require(`value` >= 0) { "value: меньше 0" }
      }
  }
  """

  internal fun makeGeneratorSchema(): TextFile {
      return TextFile(path = "contract.schema.json", text = "{}")
  }

  internal fun makeSampleContracts(): List<TextFile> {
      return listOf(TextFile(path = SAMPLE_PATH, text = SAMPLE_CONTRACT))
  }

  internal fun makeSampleOutput(): List<TextFile> {
      return listOf(TextFile(path = "io/github/nakulov/uidesign/core/sample/Sample.kt", text = SAMPLE_KOTLIN))
  }

  internal fun makeUnknownContracts(): List<TextFile> {
      return listOf(TextFile(path = SAMPLE_PATH, text = UNKNOWN_CONTRACT))
  }

  internal fun makeUnknownProblems(): List<Problem> {
      return listOf(
          Problem(
              file = "contracts/$SAMPLE_PATH",
              place = "alias",
              message = "неизвестное поле «alias»",
          ),
      )
  }

  internal fun makeBrokenContracts(): List<TextFile> {
      return listOf(TextFile(path = "core/broken/Broken.json", text = BROKEN_CONTRACT))
  }

  internal fun makeBrokenGeneratorProblems(): List<Problem> {
      return listOf(
          Problem(
              file = "contracts/core/broken/Broken.json",
              place = "",
              message = "контракт «Missing» не найден",
          ),
      )
  }
  ```
  `GeneratorSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator

  import io.github.nakulov.kotestkit.then
  import io.github.nakulov.kotestkit.`when`
  import io.github.nakulov.uidesign.generator.files.GeneratorFiles
  import io.github.nakulov.uidesign.generator.reading.Problem
  import io.kotest.core.spec.IsolationMode
  import io.kotest.core.spec.style.BehaviorSpec
  import io.kotest.matchers.shouldBe
  import io.mockk.every
  import io.mockk.justRun
  import io.mockk.mockk
  import io.mockk.verifySequence

  class GeneratorSpec : BehaviorSpec({
      isolationMode = IsolationMode.InstancePerRoot

      val files = mockk<GeneratorFiles> {
          every { readSchema() } returns makeGeneratorSchema()
          justRun { replaceOutput(any()) }
      }
      val generator = Generator(
          files,
          GENERATOR_PACKAGE,
          sections = emptyMap(),
      )

      given(name = "контракты верны: вывод заменён файлами Kotlin") {
          every { files.readContracts() } returns makeSampleContracts()
          `when` {
              val problems = generator.generate()
              then {
                  problems shouldBe emptyList<Problem>()
                  verifySequence {
                      files.readSchema()
                      files.readContracts()
                      files.replaceOutput(makeSampleOutput())
                  }
              }
          }
      }

      given(name = "неизвестное поле: ошибка с местом, вывод не тронут") {
          every { files.readContracts() } returns makeUnknownContracts()
          `when` {
              val problems = generator.generate()
              then {
                  problems shouldBe makeUnknownProblems()
                  verifySequence {
                      files.readSchema()
                      files.readContracts()
                  }
              }
          }
      }

      given(name = "битая ссылка: ошибка связывания, вывод не тронут") {
          every { files.readContracts() } returns makeBrokenContracts()
          `when` {
              val problems = generator.generate()
              then {
                  problems shouldBe makeBrokenGeneratorProblems()
                  verifySequence {
                      files.readSchema()
                      files.readContracts()
                  }
              }
          }
      }
  })
  ```
  `any()` — член `MockKMatcherScope` в блоках `every` и `justRun`, импорт не нужен.
- [x] 3. Код `Generator.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator

  import io.github.nakulov.uidesign.generator.emitting.KotlinOutput
  import io.github.nakulov.uidesign.generator.files.GeneratorFiles
  import io.github.nakulov.uidesign.generator.linking.Linker
  import io.github.nakulov.uidesign.generator.reading.ContractReader
  import io.github.nakulov.uidesign.generator.reading.Problem
  import io.github.nakulov.uidesign.generator.reading.SchemaCheck

  // Чтение → связывание → вывод; при ошибках вывод не трогается.
  internal class Generator(
      private val files: GeneratorFiles,
      private val basePackage: String,
      private val sections: Map<String, Set<String>>,
  ) {

      fun generate(): List<Problem> {
          val schemaProblems = SchemaCheck(sections).findProblems(files.readSchema())
          val read = ContractReader().read(files.readContracts())
          if (schemaProblems.isNotEmpty() || read.problems.isNotEmpty()) {
              return schemaProblems + read.problems
          }
          val linked = Linker().makeDeclarations(read.value)
          if (linked.problems.isEmpty()) {
              files.replaceOutput(KotlinOutput(basePackage, linked.value).makeFiles())
          }
          return linked.problems
      }
  }
  ```
  `Main.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator

  import io.github.nakulov.uidesign.generator.files.DiskFiles
  import io.github.nakulov.uidesign.generator.reading.Constructs
  import kotlin.io.path.Path
  import kotlin.system.exitProcess

  private const val ARGUMENT_COUNT = 4
  private const val USAGE = "Запуск: generator <папка contracts> <contract.schema.json> <папка вывода> <пакет>"

  /** Генератор моделей Kotlin: контракты и схема → файлы Kotlin в папке вывода; ошибки — в stderr и код 1. */
  fun main(args: Array<String>) {
      if (args.size != ARGUMENT_COUNT) {
          System.err.println(USAGE)
          exitProcess(status = 1)
      }
      val (contracts, schema, output) = args
      val basePackage = args.last()
      val files = DiskFiles(
          contracts = Path(contracts),
          schema = Path(schema),
          output = Path(output),
      )
      val generator = Generator(
          files,
          basePackage,
          sections = Constructs.schema,
      )
      val problems = generator.generate()
      problems.forEach { problem -> System.err.println(problem.toLine()) }
      if (problems.isNotEmpty()) {
          exitProcess(status = 1)
      }
  }
  ```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*GeneratorSpec*'` — `BUILD SUCCESSFUL`.
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`; `kotlin/gradlew -p kotlin :generator:koverLog` — `application line coverage: N%`; поднять `coverageMinBound` до N с округлением вниз, комментарий — «замер после генератора»; снова `:generator:check` — `BUILD SUCCESSFUL`.
- [x] 6. Коммит: «Генератор: чтение, связывание и вывод с кодом выхода».

### Задача 11: модуль `models`, `ColorValue` и `generateModels`
- Изменить: `kotlin/settings.gradle.kts` — `include("models")`
- Создать: `kotlin/models/build.gradle.kts`
- Создать: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/ColorValue.kt`, `Payload.kt`
- Создать: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/runtime/ColorValueSpec.kt`, `ColorValueSpecData.kt`

Тест: `ColorValueSpec` — граница `argb`; генерация по настоящим контрактам, код выхода 1 на контракте с ошибкой и компиляция для Android и desktop — командами шагов 6–9; поведение сгенерированных моделей — задача 12.

- [x] 1. В `kotlin/settings.gradle.kts` после `include("generator")` добавить `include("models")`.
- [x] 2. Тест `runtime/ColorValueSpecData.kt` и `runtime/ColorValueSpec.kt` (в `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/`):
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  const val OPAQUE_BLACK = 0xFF000000L
  const val ARGB_ABOVE = 0x1FFFFFFFFL
  const val ARGB_NEGATIVE = -1L
  const val ARGB_MESSAGE = "argb: вне 0x00000000..0xFFFFFFFF"

  fun makeOpaqueBlack(): ColorValue {
      return ColorValue(argb = OPAQUE_BLACK)
  }
  ```
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class ColorValueSpec :
      BehaviorSpec({
          shouldReturnTest(makeOpaqueBlack(), options = TestOptions(name = "argb в пределах 32 бит")) {
              ColorValue(OPAQUE_BLACK)
          }

          withGivens(
              nameFn = { case -> "argb вне 32 бит: ${case.arg1}" },
              case(arg1 = ARGB_ABOVE),
              case(arg1 = ARGB_NEGATIVE),
          ) { argb ->
              shouldThrowWithMessageTest<IllegalArgumentException>(message = ARGB_MESSAGE) {
                  ColorValue(argb)
              }
          }
      })
  ```
- [x] 3. Код `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/ColorValue.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import kotlin.jvm.JvmInline

  private const val MAX_ARGB = 0xFFFFFFFFL

  /** Цвет sRGB с прозрачностью `0xAARRGGBB` (docs/project/contracts/format.md, «Запись значений», правило 6). */
  @JvmInline
  value class ColorValue(
      val argb: Long,
  ) {

      init {
          require(argb in 0..MAX_ARGB) { "argb: вне 0x00000000..0xFFFFFFFF" }
      }
  }
  ```
  `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/Payload.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  /** Данные приложения: реализуют модели приложения (docs/project/contracts/format.md, «Примитивные типы»). */
  interface Payload
  ```
- [x] 4. `kotlin/models/build.gradle.kts`:
  ```kotlin
  plugins {
      alias(libs.plugins.kotlin.multiplatform)
      alias(libs.plugins.android.kotlin.multiplatform.library)
      alias(libs.plugins.standards.kotlin)
  }

  // Генератор — JAR модуля :generator с зависимостями: generateModels запускает его как программу.
  val generator by configurations.creating {
      isCanBeConsumed = false
      attributes {
          attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
          attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
          attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
      }
  }

  dependencies {
      generator(projects.generator)
  }

  // Вход — контракты и схема репозитория, вывод — build/: сгенерированный код в git не хранится.
  val contracts = rootProject.layout.projectDirectory.dir(/* path = */ "../contracts")
  val schema = rootProject.layout.projectDirectory.file(/* path = */ "../schemas/contract.schema.json")
  val generatedDir = layout.buildDirectory.dir(/* path = */ "generated/contracts/commonMain")

  val generateModels = tasks.register<JavaExec>(name = "generateModels") {
      classpath = generator
      mainClass = "io.github.nakulov.uidesign.generator.MainKt"
      inputs.dir(contracts)
      inputs.file(schema)
      outputs.dir(generatedDir)
      argumentProviders.add(
          CommandLineArgumentProvider {
              listOf(
                  contracts.asFile.path,
                  schema.asFile.path,
                  generatedDir.get().asFile.path,
                  "io.github.nakulov.uidesign",
              )
          },
      )
  }

  kotlin {
      jvm(name = "desktop")
      android {
          namespace = "io.github.nakulov.uidesign.models"
          compileSdk = 36
          minSdk = 24
      }
      sourceSets {
          commonMain {
              kotlin.srcDir(generateModels)
          }
          named(/* name = */ "desktopTest") {
              dependencies {
                  implementation(libs.kotestkit)
              }
          }
      }
  }

  // Kotest — на JUnit Platform: плагин standards.kotlin его не включает, без строки Gradle не найдёт спеки.
  tasks.named<Test>(name = "desktopTest") {
      useJUnitPlatform()
  }

  // Сгенерированный код detekt не проверяет: его вид задаёт KotlinPoet, правила вывода — генератор и его тесты.
  tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
      exclude { element -> element.file.startsWith(generatedDir.get().asFile) }
  }

  // Покрытие — только рукописного runtime: сгенерированные модели — данные, их поведение проверяют спеки desktopTest.
  kover {
      reports {
          filters {
              includes {
                  packages("io.github.nakulov.uidesign.runtime")
              }
          }
      }
  }

  // Порог — замер после ColorValue с округлением вниз (KT-TEST-7). Поднимается, не снижается.
  standards {
      coverageMinBound = 100
  }
  ```
- [x] 5. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*ColorValueSpec*'` — `BUILD SUCCESSFUL`.
- [x] 6. Запустить `kotlin/gradlew -p kotlin :models:generateModels` — `BUILD SUCCESSFUL`, в `kotlin/models/build/generated/contracts/commonMain/io/github/nakulov/uidesign/` — папки `foundation/`, `core/`, `components/`. Падает с ошибками `contracts/…, место: сообщение` — конструкция настоящих контрактов, которую план не учёл: остановиться и сообщить пользователю (ошибка плана).
- [x] 7. Запустить `kotlin/gradlew -p kotlin :models:generateModels --rerun-tasks` и `git -C kotlin status --short` — пусто: сгенерированное в `build/`, в git ничего не появилось.
- [x] 8. Код выхода 1 и нетронутый вывод на контракте с ошибкой:
  - в `contracts/foundation/spacing/Spacing.json` временно добавить в корень поле `"alias": 1`;
  - запустить `kotlin/gradlew -p kotlin :models:generateModels` — `BUILD FAILED`, в выводе строка `contracts/foundation/spacing/Spacing.json, alias: неизвестное поле «alias»` и `finished with non-zero exit value 1`;
  - запустить `ls kotlin/models/build/generated/contracts/commonMain/io/github/nakulov/uidesign` — `components`, `core`, `foundation`: вывод прошлого запуска на месте;
  - вернуть файл: `git checkout -- contracts/foundation/spacing/Spacing.json`, затем `git status --short contracts` — пусто.
- [x] 9. Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`: компиляция `commonMain` для Android и desktop, `check` обоих модулей. Ошибка компиляции сгенерированного кода — ошибка генератора: остановиться и сообщить пользователю с первой ошибкой компилятора. Затем `kotlin/gradlew -p kotlin :models:koverLog` — `application line coverage: N%`; в `kotlin/models/build.gradle.kts` `coverageMinBound = N` с округлением вниз, комментарий — «замер после ColorValue»; снова `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`.
- [x] 10. Коммит: «Модуль models собирается из контрактов» — тест `ColorValue` и код вместе.

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: `generateModels` генерирует модели из `contracts/`, `models` компилируется для Android и desktop
- [x] Крайние случаи обработаны: ошибки чтения и связывания не трогают вывод (`GeneratorSpec`, шаг 8 задачи 11), код выхода 1 (шаг 8 задачи 11), вывод заменяется целиком (`DiskFilesSpec`), `argb` вне 32 бит (`ColorValueSpec`)
- [x] Документация: зона `kotlin/` — в PR 6

## PR 6: поведение моделей проверено в CI
**Объём:** `kotlin/models/src/desktopTest/` — спеки моделей; `.github/workflows/check.yml` — шаг «Модели Kotlin»; `docs/project/architecture/README.md`, `docs/project/README.md` — зона `kotlin/`; 13 файлов

Спеки — в `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/<пакет проверяемого типа>/`.

### Задача 12: поведение сгенерированных моделей
- Создать: `foundation/spacing/SpacingSpec.kt`, `SpacingSpecData.kt` — общая величина и граница `custom`
- Создать: `core/layout/LayoutDimensionSpec.kt`, `LayoutDimensionSpecData.kt` — `notLessThan` между шкалами
- Создать: `components/textfield/TextFieldLinesSpec.kt`, `TextFieldLinesSpecData.kt` — `notLessThan` с вариантом-числом, значение по умолчанию
- Создать: `foundation/colorrole/ColorRoleSpec.kt`, `ColorRoleSpecData.kt` — `custom` роли
- Создать: `components/pressable/PressableSpec.kt`, `PressableSpecData.kt` — значения по умолчанию, `defaultsTo`, сужение `appearance`

Код уже есть (сгенерирован в PR 5): шаги — тест под готовое поведение, затем прогон. Порог Kover `models` не меняется: покрытие считается только по рукописному `runtime` (задача 11).

- [x] 1. `foundation/spacing/SpacingSpecData.kt` и `SpacingSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.foundation.spacing

  const val SPACING_M = 12
  const val SPACING_CUSTOM = 6

  fun makeCustomSpacing(): Spacing {
      return Spacing.Custom(value = SPACING_CUSTOM)
  }
  ```
  ```kotlin
  package io.github.nakulov.uidesign.foundation.spacing

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class SpacingSpec :
      BehaviorSpec({
          withGivens(
              nameFn = { case -> "величина: ${case.arg1}" },
              case(
                  arg1 = "значение шкалы",
                  arg2 = Spacing.M,
                  arg3 = SPACING_M,
              ),
              case(
                  arg1 = "custom",
                  arg2 = makeCustomSpacing(),
                  arg3 = SPACING_CUSTOM,
              ),
          ) { _, spacing, expected ->
              shouldReturnTest(expected) {
                  spacing.value
              }
          }

          shouldThrowWithMessageTest<IllegalArgumentException>(
              message = "value: меньше 0",
              options = TestOptions(name = "custom меньше 0"),
          ) {
              Spacing.Custom(value = -1)
          }
      })
  ```
- [x] 2. `core/layout/LayoutDimensionSpecData.kt` и `LayoutDimensionSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.core.layout

  import io.github.nakulov.uidesign.foundation.size.Size

  const val LAYOUT_SMALL = 5
  const val LAYOUT_LARGE = 10

  fun makeBoundedDimension(): LayoutDimension {
      return LayoutDimension(
          sizing = LayoutSizing.Fill,
          min = Size.Custom(value = LAYOUT_SMALL),
          max = Size.Custom(value = LAYOUT_LARGE),
      )
  }
  ```
  ```kotlin
  package io.github.nakulov.uidesign.core.layout

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.github.nakulov.uidesign.foundation.size.Size
  import io.kotest.core.spec.style.BehaviorSpec

  class LayoutDimensionSpec :
      BehaviorSpec({
          shouldReturnTest(makeBoundedDimension(), options = TestOptions(name = "max не меньше min")) {
              LayoutDimension(
                  sizing = LayoutSizing.Fill,
                  min = Size.Custom(value = LAYOUT_SMALL),
                  max = Size.Custom(value = LAYOUT_LARGE),
              )
          }

          shouldThrowWithMessageTest<IllegalArgumentException>(
              message = "max: меньше min",
              options = TestOptions(name = "max меньше min"),
          ) {
              LayoutDimension(
                  sizing = LayoutSizing.Fill,
                  min = Size.Custom(value = LAYOUT_LARGE),
                  max = Size.Custom(value = LAYOUT_SMALL),
              )
          }
      })
  ```
- [x] 3. `components/textfield/TextFieldLinesSpecData.kt` и `TextFieldLinesSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.components.textfield

  import io.github.nakulov.uidesign.components.text.MaxLines

  const val LINES_MIN = 3

  fun makeUnlimitedLines(): TextFieldLines {
      return TextFieldLines.Multi(min = LINES_MIN, max = MaxLines.Unlimited)
  }
  ```
  ```kotlin
  package io.github.nakulov.uidesign.components.textfield

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.github.nakulov.uidesign.components.text.MaxLines
  import io.kotest.core.spec.style.BehaviorSpec

  class TextFieldLinesSpec :
      BehaviorSpec({
          shouldReturnTest(
              makeUnlimitedLines(),
              options = TestOptions(name = "max по умолчанию — unlimited, сравнение без числа проходит"),
          ) {
              TextFieldLines.Multi(min = LINES_MIN)
          }

          shouldThrowWithMessageTest<IllegalArgumentException>(
              message = "max: меньше min",
              options = TestOptions(name = "max-число меньше min"),
          ) {
              TextFieldLines.Multi(min = LINES_MIN, max = MaxLines.Count(value = 2))
          }

          shouldThrowWithMessageTest<IllegalArgumentException>(
              message = "value: меньше 1",
              options = TestOptions(name = "число строк меньше 1"),
          ) {
              MaxLines.Count(value = 0)
          }
      })
  ```
- [x] 4. `foundation/colorrole/ColorRoleSpecData.kt` и `ColorRoleSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.foundation.colorrole

  import io.github.nakulov.uidesign.runtime.ColorValue

  const val CUSTOM_ROLE = "custom"

  fun makeThemedColor(): ThemedColor {
      return ThemedColor(light = ColorValue(argb = 0xFF000000L), dark = ColorValue(argb = 0xFFFFFFFFL))
  }
  ```
  ```kotlin
  package io.github.nakulov.uidesign.foundation.colorrole

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.kotest.core.spec.style.BehaviorSpec

  class ColorRoleSpec :
      BehaviorSpec({
          shouldReturnTest(CUSTOM_ROLE, options = TestOptions(name = "custom — роль с именем custom")) {
              ColorRole.Custom(makeThemedColor()).name
          }
      })
  ```
- [x] 5. `components/pressable/PressableSpecData.kt` и `PressableSpec.kt` — реализация `Component` в данных — продукт, как в format.md («набор реализаций открыт»):
  ```kotlin
  package io.github.nakulov.uidesign.components.pressable

  import io.github.nakulov.uidesign.core.appearance.Appearance
  import io.github.nakulov.uidesign.core.component.Component
  import io.github.nakulov.uidesign.core.component.ComponentId
  import io.github.nakulov.uidesign.core.component.ComponentIndicator
  import io.github.nakulov.uidesign.core.event.Event
  import io.github.nakulov.uidesign.core.layout.Layout
  import io.github.nakulov.uidesign.core.layout.LayoutDimension
  import io.github.nakulov.uidesign.core.layout.LayoutSizing
  import io.github.nakulov.uidesign.core.padding.Padding
  import io.github.nakulov.uidesign.foundation.spacing.Spacing

  fun makeHugLayout(): Layout {
      return Layout(
          width = LayoutDimension(sizing = LayoutSizing.Hug),
          height = LayoutDimension(sizing = LayoutSizing.Hug),
      )
  }

  fun makeLeaf(): Component {
      return object : Component {
          override val id: ComponentId? = null
          override val layout: Layout = makeHugLayout()
          override val padding: Padding = Padding.All(value = Spacing.Zero)
          override val appearance: Appearance = Appearance.Plain()
          override val indicators: List<ComponentIndicator>? = null
          override val events: Set<Event>? = null
      }
  }

  fun makeControl(): Appearance.Control {
      return Appearance.Control(
          default = Appearance.Plain(),
          pressed = Appearance.Plain(),
          disabled = Appearance.Plain(),
      )
  }

  fun makeStates(leaf: Component): PressableStates<Component> {
      return PressableStates(
          default = leaf,
          pressed = leaf,
          disabled = leaf,
      )
  }

  fun makePressable(leaf: Component): Pressable {
      return Pressable(
          id = null,
          layout = makeHugLayout(),
          padding = Padding.All(value = Spacing.Zero),
          appearance = makeControl(),
          indicators = null,
          events = null,
          enabled = true,
          states = makeStates(leaf),
      )
  }
  ```
  ```kotlin
  package io.github.nakulov.uidesign.components.pressable

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.kotest.core.spec.style.BehaviorSpec

  class PressableSpec :
      BehaviorSpec({
          val leaf = makeLeaf()

          shouldReturnTest(
              makeStates(leaf),
              options = TestOptions(name = "pressed и disabled по умолчанию — дерево default"),
          ) {
              PressableStates(default = leaf)
          }

          shouldReturnTest(
              makePressable(leaf),
              options = TestOptions(name = "поля базовой модели и свои — по умолчанию, appearance сужен до control"),
          ) {
              Pressable(appearance = makeControl(), states = PressableStates(default = leaf))
          }
      })
  ```
- [x] 6. Запустить `kotlin/gradlew -p kotlin :models:desktopTest` — `BUILD SUCCESSFUL`. Не компилируется — имя или поле сгенерированного типа отличается от спеки: сверить с `kotlin/models/build/generated/contracts/commonMain/…` и поправить спеку, если отличие — в данных контракта (имя поля, вариант), а не в правиле генератора; правило генератора — остановиться и сообщить пользователю.
- [x] 7. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`.
- [x] 8. Коммит: «Поведение сгенерированных моделей».

### Задача 13: шаг CI «Модели Kotlin»
- Изменить: `.github/workflows/check.yml` — `permissions`, шаги после «Контракты и значения»

Тест: не применим — конфигурация CI; проверка — прогон задания `check` в PR этого блока.

- [ ] 1. В `.github/workflows/check.yml` у задания `check`:
  было
  ```yaml
      permissions:
        contents: read
      steps:
  ```
  стало
  ```yaml
      permissions:
        contents: read
        # standards.kotlin и KotestKit — из GitHub Packages.
        packages: read
      steps:
  ```
- [ ] 2. После шага «Контракты и значения» вставить:
  ```yaml
        # Модели Kotlin — только когда их вход мог измениться: в PR — по изменённым путям, в dev — всегда.
        - name: Нужны ли модели Kotlin
          id: kotlin
          env:
            EVENT: ${{ github.event_name }}
            BASE: ${{ github.base_ref }}
          run: |
            if [ "$EVENT" != "pull_request" ] || git diff --name-only "origin/$BASE...HEAD" -- contracts schemas kotlin .github/workflows/check.yml | grep -q .; then
              echo "changed=true" >> "$GITHUB_OUTPUT"
            fi
        - uses: actions/setup-java@v6
          if: steps.kotlin.outputs.changed == 'true'
          with:
            distribution: corretto
            java-version: |
              17
              21
        - uses: gradle/actions/setup-gradle@v4
          if: steps.kotlin.outputs.changed == 'true'
        - name: Модели Kotlin
          if: steps.kotlin.outputs.changed == 'true'
          working-directory: kotlin
          env:
            GPR_USER: ${{ github.actor }}
            GPR_KEY: ${{ secrets.GITHUB_TOKEN }}
          run: ./gradlew build -Pgpr.user="$GPR_USER" -Pgpr.key="$GPR_KEY"
  ```
- [ ] 3. Запустить `ruby -ryaml -e "YAML.load_file('.github/workflows/check.yml'); puts 'ok'"` — `ok` (PyYAML в `tools/requirements.txt` нет, Ruby есть в macOS); сам шаг проверяет прогон CI в PR этого блока.
- [ ] 4. Коммит: «CI собирает модели Kotlin при изменении контрактов».

### Задача 14: документация зоны `kotlin/`
- Изменить: `docs/project/architecture/README.md` — схема, каталог, команда, правило
- Изменить: `docs/project/README.md` — строка работы и команда

Тест: не применим — документация.

- [ ] 1. `docs/project/architecture/README.md`:
  - в схему под первой строкой `contracts/ + …` добавить вторую:
    ```
    contracts/ + schemas/ → kotlin/generator → kotlin/models (модели Kotlin, KMP)
    ```
  - в таблицу «Каталоги» после строки `figma-plugin/`:
    ```markdown
    | `kotlin/` | проект Gradle: генератор `generator/` (JVM) и модели `models/` (KMP: Android и desktop); код моделей генерируется при сборке в `models/build/` и в git не хранится | `contracts/`, `schemas/` |
    ```
  - в таблицу «Скрипты» последней строкой:
    ```markdown
    | `kotlin/gradlew -p kotlin build` | собирает генератор, генерирует модели из `contracts/` (`:models:generateModels`), компилирует их для Android и desktop и проверяет |
    ```
  - в «Правила» последним пунктом:
    ```markdown
    - `kotlin/` читает `contracts/` и `schemas/` и ничего в них не пишет. Модель в коде неверна — правится генератор или контракт, а не вывод в `build/`. Новая конструкция формата — сначала генератор (`Constructs` и таблица конструкций), иначе генерация падает с ошибкой «генератор не знает».
    ```
- [ ] 2. `docs/project/README.md`:
  - в таблицу после строки «меняешь код в `tools/`»:
    ```markdown
    | меняешь генератор или модели в `kotlin/` | [architecture/README.md](architecture/README.md), [contracts/format.md](contracts/format.md) | `kotlin build` |
    ```
  - в блок «Команды» последней строкой: `kotlin/gradlew -p kotlin build                     # генератор и модели Kotlin`
  - абзац под блоком: было «CI запускает то же в задании `check`, кроме `sync.py`, `presets.py` и `validate_model.py`.» стало «CI запускает то же в задании `check`, кроме `sync.py`, `presets.py` и `validate_model.py`; `kotlin build` — в PR, который меняет `contracts/`, `schemas/`, `kotlin/` или `check.yml`, и на каждом слиянии в `dev`.»
- [ ] 3. Коммит: «Зона kotlin/ в правилах проекта».

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Запустить `python3 tools/validate.py` — код выхода 0
- [ ] Что даёт этот PR — проверено: шаг «Модели Kotlin» прошёл в CI этого PR (`gh pr checks` — `check` зелёный)
- [ ] Крайние случаи обработаны: PR без изменений `contracts/`, `schemas/`, `kotlin/` пропускает шаг; push в `dev` — всегда
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам
- [ ] Документация: `docs/project/architecture/README.md`, `docs/project/README.md`

## Открыто
- Ожидаемые тексты `KotlinOutputSpecData` и `GeneratorSpecData` записаны по исходникам KotlinPoet 2.5.0, без прогона: расхождение в пробелах или порядке членов правит исполнитель (задача 8, шаг 8, ⚠️ в «Прогрессе»), в типах или значениях — останавливается и сообщает пользователю — до приёмки PR 4.
- Генерация по настоящим контрактам впервые идёт в задаче 11: конструкция, которую план не учёл, — остановка и вопрос пользователю — до приёмки PR 5.

## После завершения
- Задача #364 на GitHub: отметить критерии готовности по приёмкам блоков; закрывается слиянием long-ветки.
