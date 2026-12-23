# Интерфейс отрисовки компонентов

**Цель:** генератор выпускает для нового модуля `kotlin/renderers` интерфейс `ComponentRenderers` — `@Composable`-функция на каждый компонент контрактов и `Other` — и выбор `Render`, чтобы забытый в библиотеке компонент не компилировался.
**Архитектура:** тот же генератор с выбором цели запуска (`--target models | renderers`, аргументы именованные); `renderers` запускает его своей задачей `generateRenderers` и компилирует вывод под Android и десктоп с плагином компилятора Compose. Спека `Render` генерируется по образцам компонентов: мост `ComponentRenderCalls` к моку `mockk`, композиция на одном `runtime`.
**Стек:** Kotlin 2.4.21, KotlinPoet 2.5.0, Kotlin Multiplatform (Android + desktop), Compose Multiplatform 1.13.0 (`runtime`, `ui`), плагин `org.jetbrains.kotlin.plugin.compose`, Kotest + KotestKit 2.3.1, mockk 1.14.9.

---

## Ограничения
- Не трогать: `contracts/`, `schemas/`, `themes/` — `kotlin/` их только читает (`docs/project/architecture/README.md`, «Правила»).
- Не трогать: вывод в `build/` — неверный код правится в генераторе.
- Без Gradle-плагина `org.jetbrains.compose` — тянет ресурсы и упаковку десктопа, версии в двух местах (груминг, «Отклонено»).
- Без `foundation` и `material` — их подключает библиотека (#356).
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: цель запуска генератора и именованные аргументы; вывод `<База>Renderers.kt` — интерфейс и `Render`; тестовый вывод — мост `<База>RenderCalls`, `<База>RenderersBridge` и спека `<База>RenderersSpec` по образцам; модуль `kotlin/renderers`.
- Какую проблему решает, что даёт: компонент добавили в контракты, а библиотека (#356) его не нарисовала — сейчас это видно только при запуске; с интерфейсом реализация библиотеки без новой функции не компилируется.
- Как встраивается: `kotlin build` собирает `renderers` вместе с `models`; библиотека реализует `ComponentRenderers` и вызывает `Render` для детей.
- Критерии цели:
  - `kotlin/gradlew -p kotlin build` собирает `renderers` под Android и десктоп — `BUILD SUCCESSFUL`;
  - спеки генератора проверяют интерфейс (функция на каждую реализацию по имени и `Other`, параметры без значений по умолчанию) и `Render` (ветка на каждую реализацию и `else -> Other`);
  - спека `ComponentRenderersSpec` в `renderers` зелёная: образец каждого компонента вызывает свою функцию, компонент продукта — `Other`, `modifier` и `interactionConsumer` доходят без изменений.

## Контекст
- Задействованные файлы:
  - `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/Main.kt` — 6 позиционных аргументов → именованные;
  - `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/Generator.kt:53` — `write` пишет модели и спеку образцов;
  - `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/SamplesSpecOutput.kt` — спека образцов: тестовые роли и выбор образцов, нужны и спеке `Render`;
  - `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/KotlinNames.kt` — имена пакетов и классов;
  - `kotlin/models/build.gradle.kts:37` — задача `generateModels`, образец для `generateRenderers`;
  - `kotlin/settings.gradle.kts:48`, `kotlin/build.gradle.kts`, `kotlin/gradle/libs.versions.toml` — модули, плагины, версии;
  - `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/Interaction.kt` — `Interaction` для обработчика.
- Паттерны: вывод — класс `*Output` с `makeFiles(): List<TextFile>`, код типов — `*Emitter` (`KotlinOutput.kt`, `RegistrationEmitter.kt`); спеки вывода сравнивают файлы целиком (`KotlinOutputSpec.kt`, `SamplesSpecOutputSpec.kt`); реализации базовой модели — `ObjectType.parent` (`KotlinOutput.kt:98`).
- Зависимости: `willNotBeReleased` генератор пропускает при чтении (`reading/Node.kt:20`, проверяет `LinkerSpec`) — в вывод отрисовки такие контракты не попадают без новой логики.

## Структура файлов
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/GeneratorTarget.kt` — цель запуска генератора
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/GeneratorArguments.kt` — значения аргументов запуска
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/ArgumentReader.kt` — разбор именованных аргументов; вход: `read(args: List<String>): GeneratorArguments?`
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/ArgumentReaderSpec.kt`, `ArgumentReaderSpecData.kt` — верные и неверные наборы аргументов
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/Main.kt` — читает аргументы `ArgumentReader`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/Generator.kt:15` — вывод по цели запуска
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/GeneratorSpec.kt` — цель запуска, случай `renderers`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/KotlinNames.kt:20` — классы Compose и имя `<База>Renderers`
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/BaseImplementations.kt` — реализации базовой модели по имени; вход: `getImplementations(base): List<Declaration.ObjectType>`
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderersEmitter.kt` — код интерфейса отрисовки и `Render`
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderersOutput.kt` — файлы интерфейса отрисовки; вход: `makeFiles(): List<TextFile>`
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderersOutputSpec.kt`, `RenderersOutputSpecData.kt` — интерфейс и `Render` по описаниям
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/SampleRoles.kt` — тестовые роли демо-темы и `UiDesignJson` спек на образцах
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/ContractSamples.kt` — образцы контрактов с типом сущности
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/SamplesSpecOutput.kt` — роли и образцы через `SampleRoles` и `ContractSamples`
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderCallsEmitter.kt` — код моста спеки `Render` к моку
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderersSpecOutput.kt` — тестовые файлы спеки `Render`; вход: `makeFiles(): List<TextFile>`
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderersSpecOutputSpec.kt`, `RenderersSpecOutputSpecData.kt` — мост и спека по описаниям и образцам
- Изменить: `kotlin/models/build.gradle.kts:45` — именованные аргументы, `--target models`; compileSdk и minSdk из каталога версий
- Изменить: `kotlin/settings.gradle.kts:48` — модуль `renderers`
- Изменить: `kotlin/build.gradle.kts` — плагин компилятора Compose с `apply false`
- Изменить: `kotlin/gradle/libs.versions.toml` — Compose Multiplatform, плагин компилятора Compose, версии Android SDK модулей
- Создать: `kotlin/renderers/build.gradle.kts` — модуль интерфейса отрисовки
- Создать: `kotlin/renderers/src/desktopTest/kotlin/io/github/nakulov/uidesign/ReadSample.kt` — модель из ресурса-образца
- Создать: `kotlin/renderers/src/desktopTest/kotlin/io/github/nakulov/uidesign/ComposeOnce.kt` — первая композиция `@Composable`-кода
- Создать: `kotlin/renderers/src/desktopTest/kotlin/io/github/nakulov/uidesign/NoNodeApplier.kt` — `Applier` композиции без узлов
- Изменить: `docs/project/architecture/README.md:8` — модуль `renderers`, отступление от KT-TEST-6
- Изменить: `docs/project/contracts/format.md:640` — интерфейс отрисовки в «Типах в коде»

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: решения груминга `plans/journal/groom-366.md` — функция на реализацию и `Other`, модель + `modifier` + обработчик без значений по умолчанию, `Render` — расширение с `when` и `else -> Other`, своя задача Gradle, Compose — плагин компилятора и `api` библиотек `runtime` и `ui`.
- Подходы: из груминга — решения «Проектные решения» журнала.
- Решения:
  - обработчик называется `interactionConsumer`, а не `onInteraction` — KT-NAME-11 банка (изменено при плане, решение пользователя);
  - спека `Render` вызывает его в композиции на `runtime` (`Composition` + `Recomposer` + `NoNodeApplier`), а не `runComposeUiTest`: `ui-test-desktop` 1.13.0 тянет только `skiko-awt` без нативной библиотеки, без Gradle-плагина Compose её пришлось бы выбирать по ОС в сборке (изменено при плане, решение пользователя);
  - вместо подставной реализации, которая записывает вызовы, генерируется мост: обычный интерфейс `ComponentRenderCalls` (функция на реализацию и `other`) и `ComponentRenderersBridge`, который передаёт в него каждый `@Composable`-вызов; спека мокает `ComponentRenderCalls` и проверяет `verifySequence` — KT-KIT-3 запрещает ручной фейк, а `mockk` не подменяет `@Composable`-функцию (изменено при плане, решение пользователя);
  - модели спеки `Render` — из образцов `contracts/components/*/samples/`; чтение ресурса (`readSample`) и композиция (`composeOnce`) — рукописные функции `renderers/src/desktopTest` с комментарием «Исключение KT-TEST-6»; отступление записано в «Правила» `docs/project/architecture/README.md` (решение пользователя);
  - в git у `renderers`, кроме `build.gradle.kts`, — три помощника `desktopTest` (`ReadSample.kt`, `ComposeOnce.kt`, `NoNodeApplier.kt`); на груминге было «в git только `build.gradle.kts`» (изменено при плане — следствие выбора «образцы + отступление»);
  - `notReleased` входит в интерфейс, `willNotBeReleased` — нет без нового кода: такие контракты генератор отбрасывает при чтении (`reading/Node.kt:20`, `LinkerSpec`);
  - компонент продукта в спеке — `object : Component by sample {}`: класс не из библиотеки, значит `Render` уходит в `Other`, а поля берутся из образца без своего класса компонента;
  - тестовые роли и выбор образцов выносятся из `SamplesSpecOutput` в `SampleRoles` и `ContractSamples` — их берут обе спеки на образцах (абстракция вместо копии: один разбор путей `<слой>/<сущность>/samples/`);
  - реализации базовой модели сортируются по имени (`BaseImplementations`) — интерфейс, `Render` и мост выпускаются в одном порядке, вывод детерминирован;
  - конфигурация `generator` в `renderers/build.gradle.kts` повторяет `models` — общий `build-logic` ради двух модулей не заводим.
- Как вписывается в систему: `models` запускает генератор с `--target models`, `renderers` — с `--target renderers`; модели `renderers` получает через `api(projects.models)`.
- Обратная совместимость: не нужна — генератор запускают только задачи сборки этого репозитория, позиционные аргументы меняются вместе с `models/build.gradle.kts`.
- Запасной: `runComposeUiTest` из `ui-test` и артефакт `skiko-awt-runtime-<ОС>-<архитектура>`, выбранный в сборке, — переходим, если первая композиция на `runtime` не вызывает `Render` (Compose 1.13.0 требует часы кадров или `Applier` с узлами); Compose 1.14.0-alpha01 — если 1.13.0 не собирается с Kotlin 2.4.21.
- Отклонено:
  - `onInteraction` — расходится с KT-NAME-11 банка, отступления проект не объявлял;
  - `runComposeUiTest` по умолчанию — нужна нативная библиотека `skiko` под ОС и логика выбора платформы в сборке;
  - подставная реализация, которая записывает вызовы, — ручной фейк, запрещён KT-KIT-3;
  - модели в коде спеки — новый компонент не попадает в спеку сам, правка контракта ломает тестовые данные;
  - один запуск пишет и в `renderers`, ссылка на `:models:generateModels`, Gradle-плагин `org.jetbrains.compose`, `= Modifier` по умолчанию, выбор методом интерфейса, `(Event, EventResult?)` и прочее — по причинам «Отклонено» журнала груминга.

## Технические детали
- Структуры данных и изменения: `GeneratorTarget { MODELS, RENDERERS }`; `GeneratorArguments(target, contracts, schema, themes, output, testOutput, basePackage)`; у `Generator` — параметр `target`.
- Параметры и форматы: аргументы — пары `--<имя> <значение>`: `--target models|renderers`, `--contracts`, `--schema`, `--themes`, `--output`, `--test-output`, `--package`; каждое имя ровно один раз, иначе подсказка и код 1.
- Поток обработки: `renderers:generateRenderers` → генератор с `--target renderers` → `build/generated/renderers/commonMain/…/core/component/ComponentRenderers.kt` (интерфейс + `Render`) и `build/generated/renderers/desktopTest/…` (роли демо-темы, `ComponentRenderCalls`, `ComponentRenderersBridge`, `ComponentRenderersSpec`).
- Сгенерированный интерфейс (сейчас — `Component`, 7 реализаций):

  ```kotlin
  public interface ComponentRenderers {
      @Composable
      public fun Text(
          component: Text,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      )

      @Composable
      public fun Other(
          component: Component,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      )
  }

  @Composable
  public fun ComponentRenderers.Render(
      component: Component,
      modifier: Modifier,
      interactionConsumer: (Interaction) -> Unit,
  ) {
      when (component) {
          is Text -> Text(
              component,
              modifier,
              interactionConsumer,
          )
          else -> Other(
              component,
              modifier,
              interactionConsumer,
          )
      }
  }
  ```

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: генератор выпускает интерфейс отрисовки по цели запуска
  - [x] Задача 1: цель запуска и именованные аргументы
  - [x] Задача 2: интерфейс отрисовки в выводе генератора
  - [x] Задача 3: генератор выбирает вывод по цели, `models` передаёт `--target models`
  - [x] Приёмка
- PR 2: модуль `renderers` компилирует и проверяет `Render`
  - [x] Задача 4: общий код спек на образцах
  - [x] Задача 5: тестовый вывод — мост и спека `Render`
  - [ ] Задача 6: модуль `renderers`
  - [ ] Задача 7: документация
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Комментарий в #356: обработчик в `ComponentRenderers` называется `interactionConsumer` (KT-NAME-11), а не `onInteraction`; `TODO()` у `notReleased` в библиотеке противоречит KT-DOC-6 банка — решается в #356.
- Ручная проверка — в #356: реализация `ComponentRenderers` без функции одного компонента не компилируется.

## PR 1: генератор выпускает интерфейс отрисовки по цели запуска
**Объём:** `kotlin/generator/` — цель запуска, именованные аргументы, вывод интерфейса отрисовки; `kotlin/models/build.gradle.kts` — новые аргументы; ≈ 15 файлов

### Задача 1: цель запуска и именованные аргументы
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/GeneratorTarget.kt` — цель запуска
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/GeneratorArguments.kt` — значения аргументов
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/ArgumentReader.kt` — разбор аргументов
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/ArgumentReaderSpec.kt`, `ArgumentReaderSpecData.kt` — наборы аргументов

- [x] 1. Тест: верные наборы (`models`, `renderers`, имена в другом порядке) → `GeneratorArguments`; неизвестная цель, имя без `--`, имя без значения, имя дважды, незнакомое имя → `null`

  `ArgumentReaderSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class ArgumentReaderSpec : BehaviorSpec({
      val reader = ArgumentReader()

      withGivens(
          nameFn = { case -> "аргументы: ${case.arg1}" },
          case(
              arg1 = "модели",
              arg2 = makeModelsArgs(),
              arg3 = makeModelsArguments(),
          ),
          case(
              arg1 = "интерфейс отрисовки",
              arg2 = makeRenderersArgs(),
              arg3 = makeRenderersArguments(),
          ),
          case(
              arg1 = "имена в другом порядке",
              arg2 = makeReorderedArgs(),
              arg3 = makeModelsArguments(),
          ),
          case(
              arg1 = "неизвестная цель",
              arg2 = makeUnknownTargetArgs(),
              arg3 = null,
          ),
          case(
              arg1 = "имя без --",
              arg2 = makeNoPrefixArgs(),
              arg3 = null,
          ),
          case(
              arg1 = "у последнего имени нет значения",
              arg2 = makeNoValueArgs(),
              arg3 = null,
          ),
          case(
              arg1 = "имя дважды",
              arg2 = makeRepeatedArgs(),
              arg3 = null,
          ),
          case(
              arg1 = "незнакомое имя вместо нужного",
              arg2 = makeUnknownNameArgs(),
              arg3 = null,
          ),
      ) { _, args, expected ->
          shouldReturnTest(expected) {
              reader.read(args)
          }
      }
  })
  ```

  `ArgumentReaderSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator

  import io.github.nakulov.uidesign.generator.emitting.OUTPUT_PACKAGE

  const val CONTRACTS_DIR = "repo/contracts"
  const val SCHEMA_FILE = "repo/schemas/contract.schema.json"
  const val THEMES_DIR = "repo/themes/default"
  const val OUTPUT_DIR = "build/generated/main"
  const val TEST_OUTPUT_DIR = "build/generated/test"
  const val TARGET_ARG = "--target"
  const val CONTRACTS_ARG = "--contracts"
  const val SCHEMA_ARG = "--schema"
  const val THEMES_ARG = "--themes"
  const val OUTPUT_ARG = "--output"
  const val TEST_OUTPUT_ARG = "--test-output"
  const val PACKAGE_ARG = "--package"
  const val MODELS_TARGET = "models"

  internal fun makeModelsArgs(): List<String> {
      return makeArgs(target = MODELS_TARGET)
  }

  internal fun makeRenderersArgs(): List<String> {
      return makeArgs(target = "renderers")
  }

  internal fun makeUnknownTargetArgs(): List<String> {
      return makeArgs(target = "views")
  }

  internal fun makeReorderedArgs(): List<String> {
      return listOf(
          PACKAGE_ARG,
          OUTPUT_PACKAGE,
          OUTPUT_ARG,
          OUTPUT_DIR,
          TARGET_ARG,
          MODELS_TARGET,
          TEST_OUTPUT_ARG,
          TEST_OUTPUT_DIR,
          SCHEMA_ARG,
          SCHEMA_FILE,
          THEMES_ARG,
          THEMES_DIR,
          CONTRACTS_ARG,
          CONTRACTS_DIR,
      )
  }

  internal fun makeNoPrefixArgs(): List<String> {
      return listOf(
          TARGET_ARG,
          MODELS_TARGET,
          CONTRACTS_ARG,
          CONTRACTS_DIR,
          SCHEMA_ARG,
          SCHEMA_FILE,
          THEMES_ARG,
          THEMES_DIR,
          OUTPUT_ARG,
          OUTPUT_DIR,
          TEST_OUTPUT_ARG,
          TEST_OUTPUT_DIR,
          "package",
          OUTPUT_PACKAGE,
      )
  }

  internal fun makeNoValueArgs(): List<String> {
      return listOf(
          TARGET_ARG,
          MODELS_TARGET,
          CONTRACTS_ARG,
          CONTRACTS_DIR,
          SCHEMA_ARG,
          SCHEMA_FILE,
          THEMES_ARG,
          THEMES_DIR,
          OUTPUT_ARG,
          OUTPUT_DIR,
          TEST_OUTPUT_ARG,
          TEST_OUTPUT_DIR,
          PACKAGE_ARG,
      )
  }

  internal fun makeRepeatedArgs(): List<String> {
      return listOf(
          TARGET_ARG,
          MODELS_TARGET,
          CONTRACTS_ARG,
          CONTRACTS_DIR,
          SCHEMA_ARG,
          SCHEMA_FILE,
          THEMES_ARG,
          THEMES_DIR,
          OUTPUT_ARG,
          OUTPUT_DIR,
          TEST_OUTPUT_ARG,
          TEST_OUTPUT_DIR,
          PACKAGE_ARG,
          OUTPUT_PACKAGE,
          OUTPUT_ARG,
          OUTPUT_DIR,
      )
  }

  internal fun makeUnknownNameArgs(): List<String> {
      return listOf(
          TARGET_ARG,
          MODELS_TARGET,
          CONTRACTS_ARG,
          CONTRACTS_DIR,
          SCHEMA_ARG,
          SCHEMA_FILE,
          "--theme",
          THEMES_DIR,
          OUTPUT_ARG,
          OUTPUT_DIR,
          TEST_OUTPUT_ARG,
          TEST_OUTPUT_DIR,
          PACKAGE_ARG,
          OUTPUT_PACKAGE,
      )
  }

  internal fun makeModelsArguments(): GeneratorArguments {
      return makeArguments(target = GeneratorTarget.MODELS)
  }

  internal fun makeRenderersArguments(): GeneratorArguments {
      return makeArguments(target = GeneratorTarget.RENDERERS)
  }

  private fun makeArgs(target: String): List<String> {
      return listOf(
          TARGET_ARG,
          target,
          CONTRACTS_ARG,
          CONTRACTS_DIR,
          SCHEMA_ARG,
          SCHEMA_FILE,
          THEMES_ARG,
          THEMES_DIR,
          OUTPUT_ARG,
          OUTPUT_DIR,
          TEST_OUTPUT_ARG,
          TEST_OUTPUT_DIR,
          PACKAGE_ARG,
          OUTPUT_PACKAGE,
      )
  }

  private fun makeArguments(target: GeneratorTarget): GeneratorArguments {
      return GeneratorArguments(
          target = target,
          contracts = CONTRACTS_DIR,
          schema = SCHEMA_FILE,
          themes = THEMES_DIR,
          output = OUTPUT_DIR,
          testOutput = TEST_OUTPUT_DIR,
          basePackage = OUTPUT_PACKAGE,
      )
  }
  ```
- [x] 2. Минимальный код: цель, значения и разбор

  `GeneratorTarget.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator

  // Что выпускает запуск: модели и спеку образцов для :models или интерфейс отрисовки для :renderers; `argument` —
  // значение `--target`.
  internal enum class GeneratorTarget(
      val argument: String,
  ) {
      MODELS(argument = "models"),
      RENDERERS(argument = "renderers"),
  }
  ```

  `GeneratorArguments.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator

  internal data class GeneratorArguments(
      val target: GeneratorTarget,
      val contracts: String,
      val schema: String,
      val themes: String,
      val output: String,
      val testOutput: String,
      val basePackage: String,
  )
  ```

  `ArgumentReader.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator

  private const val PREFIX = "--"
  private const val PAIR_SIZE = 2
  private const val TARGET = "target"
  private const val CONTRACTS = "contracts"
  private const val SCHEMA = "schema"
  private const val THEMES = "themes"
  private const val OUTPUT = "output"
  private const val TEST_OUTPUT = "test-output"
  private const val PACKAGE = "package"
  private val NAMES = setOf(
      TARGET,
      CONTRACTS,
      SCHEMA,
      THEMES,
      OUTPUT,
      TEST_OUTPUT,
      PACKAGE,
  )

  // Аргументы запуска — пары `--<имя> <значение>` в любом порядке: каждое имя ровно один раз, цель — значение одной из
  // `GeneratorTarget`; иначе null — Main печатает подсказку.
  internal class ArgumentReader {

      fun read(args: List<String>): GeneratorArguments? {
          val values = getValues(args)
          val target = values?.let { found -> findTarget(found.getValue(TARGET)) }
          if (values == null || target == null) return null
          return GeneratorArguments(
              target = target,
              contracts = values.getValue(CONTRACTS),
              schema = values.getValue(SCHEMA),
              themes = values.getValue(THEMES),
              output = values.getValue(OUTPUT),
              testOutput = values.getValue(TEST_OUTPUT),
              basePackage = values.getValue(PACKAGE),
          )
      }

      // Пара без `--` или без значения выпадает, повтор имени схлопывается: размер карты меньше числа пар — null.
      private fun getValues(args: List<String>): Map<String, String>? {
          val pairs = args.chunked(size = PAIR_SIZE)
          val values = pairs.filter { pair -> isPair(pair) }
              .associate { pair ->
                  pair.first()
                      .removePrefix(PREFIX) to pair.last()
              }
          return values.takeIf { found -> found.size == pairs.size && found.keys == NAMES }
      }

      private fun isPair(pair: List<String>): Boolean = pair.size == PAIR_SIZE && pair.first()
          .startsWith(PREFIX)

      private fun findTarget(argument: String): GeneratorTarget? = GeneratorTarget.entries
          .firstOrNull { entry -> entry.argument == argument }
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ArgumentReaderSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить проверки языка `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`; падение — имя правила detekt или порог покрытия
- [x] 5. Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 6. Коммит «Генератор читает именованные аргументы» — тест и код вместе

### Задача 2: интерфейс отрисовки в выводе генератора
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/KotlinNames.kt:20` — классы Compose, `getRenderersClass`
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/BaseImplementations.kt` — реализации по имени
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderersEmitter.kt` — интерфейс и `Render`
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderersOutput.kt` — файлы интерфейса
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderersOutputSpec.kt`, `RenderersOutputSpecData.kt` — вывод по описаниям

- [x] 1. Тест: реализации — функции по имени и `Other`, `Render` — ветки по имени и `else`; базовая модель без реализаций — только `Other` и `else`; без базовой модели — файлов нет

  `RenderersOutputSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class RenderersOutputSpec : BehaviorSpec({
      withGivens(
          nameFn = { case -> "интерфейс отрисовки: ${case.arg1}" },
          case(
              arg1 = "функция на реализацию по имени и Other, Render — ветка на реализацию и else, объект без extends " +
                  "не входит",
              arg2 = makeRenderedDeclarations(),
              arg3 = makeComponentRenderersFiles(),
          ),
          case(
              arg1 = "базовая модель без реализаций — только Other, Render только с else",
              arg2 = listOf(makeRenderedBase()),
              arg3 = makeOtherRenderersFiles(),
          ),
          case(
              arg1 = "нет базовой модели — файлов нет",
              arg2 = makeLayoutDeclarations(),
              arg3 = emptyList(),
          ),
      ) { _, declarations, expected ->
          shouldReturnTest(expected) {
              RenderersOutput(basePackage = OUTPUT_PACKAGE, declarations = declarations).makeFiles()
          }
      }
  })
  ```

  `RenderersOutputSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.linking.COMPONENT_ENTITY
  import io.github.nakulov.uidesign.generator.linking.COMPONENT_TYPE
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Name

  const val RENDERERS_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderers.kt"
  const val RENDERED_BOX_ENTITY = "components/box"
  const val RENDERED_BOX_TYPE = "Box"
  const val RENDERED_CARD_ENTITY = "components/card"
  const val RENDERED_CARD_TYPE = "Card"
  const val RENDERED_LAYOUT_ENTITY = "core/layout"
  const val RENDERED_LAYOUT_TYPE = "Layout"
  const val COMPONENT_RENDERERS_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import androidx.compose.runtime.Composable
  import androidx.compose.ui.Modifier
  import io.github.nakulov.uidesign.components.box.Box
  import io.github.nakulov.uidesign.components.card.Card
  import io.github.nakulov.uidesign.runtime.Interaction

  public interface ComponentRenderers {
      @Composable
      public fun Box(
          component: Box,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      )

      @Composable
      public fun Card(
          component: Card,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      )

      @Composable
      public fun Other(
          component: Component,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      )
  }

  @Composable
  public fun ComponentRenderers.Render(
      component: Component,
      modifier: Modifier,
      interactionConsumer: (Interaction) -> Unit,
  ) {
      when (component) {
          is Box -> Box(
              component,
              modifier,
              interactionConsumer,
          )
          is Card -> Card(
              component,
              modifier,
              interactionConsumer,
          )
          else -> Other(
              component,
              modifier,
              interactionConsumer,
          )
      }
  }
  """
  const val OTHER_RENDERERS_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import androidx.compose.runtime.Composable
  import androidx.compose.ui.Modifier
  import io.github.nakulov.uidesign.runtime.Interaction

  public interface ComponentRenderers {
      @Composable
      public fun Other(
          component: Component,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      )
  }

  @Composable
  public fun ComponentRenderers.Render(
      component: Component,
      modifier: Modifier,
      interactionConsumer: (Interaction) -> Unit,
  ) {
      when (component) {
          else -> Other(
              component,
              modifier,
              interactionConsumer,
          )
      }
  }
  """

  // Card описан раньше Box: функции и ветки идут по имени, а не по порядку контрактов; Layout — объект без extends.
  internal fun makeRenderedDeclarations(): List<Declaration> {
      return listOf(
          makeRenderedBase(),
          makeRenderedImplementation(entity = RENDERED_CARD_ENTITY, simple = RENDERED_CARD_TYPE),
          makeRenderedImplementation(entity = RENDERED_BOX_ENTITY, simple = RENDERED_BOX_TYPE),
          makeRenderedLayout(),
      )
  }

  internal fun makeRenderedBase(): Declaration.BaseType {
      return Declaration.BaseType(
          name = Name(entity = COMPONENT_ENTITY, simple = COMPONENT_TYPE),
          fields = emptyList(),
      )
  }

  internal fun makeLayoutDeclarations(): List<Declaration> {
      return listOf(makeRenderedLayout())
  }

  internal fun makeComponentRenderersFiles(): List<TextFile> {
      return listOf(TextFile(path = RENDERERS_PATH, text = COMPONENT_RENDERERS_TEXT))
  }

  internal fun makeOtherRenderersFiles(): List<TextFile> {
      return listOf(TextFile(path = RENDERERS_PATH, text = OTHER_RENDERERS_TEXT))
  }

  internal fun makeRenderedImplementation(entity: String, simple: String): Declaration {
      return Declaration.ObjectType(
          name = Name(entity = entity, simple = simple),
          fields = emptyList(),
          parent = Name(entity = COMPONENT_ENTITY, simple = COMPONENT_TYPE),
      )
  }

  internal fun makeRenderedLayout(): Declaration {
      return Declaration.ObjectType(
          name = Name(entity = RENDERED_LAYOUT_ENTITY, simple = RENDERED_LAYOUT_TYPE),
          fields = emptyList(),
      )
  }
  ```
- [x] 2. Минимальный код: имена Compose, реализации, код и файлы интерфейса

  `KotlinNames.kt` — константы над классом и в `companion object`, функция после `getRootClass`:
  ```kotlin
  private const val COMPOSE_RUNTIME_PACKAGE = "androidx.compose.runtime"
  private const val COMPOSE_UI_PACKAGE = "androidx.compose.ui"
  private const val COMPOSABLE_CLASS = "Composable"
  private const val MODIFIER_CLASS = "Modifier"
  private const val RENDERERS_SUFFIX = "Renderers"
  ```
  ```kotlin
          val COMPOSABLE = ClassName(COMPOSE_RUNTIME_PACKAGE, COMPOSABLE_CLASS)
          val MODIFIER = ClassName(COMPOSE_UI_PACKAGE, MODIFIER_CLASS)
  ```
  ```kotlin
      // Интерфейс отрисовки базовой модели: `Component` → `ComponentRenderers` в пакете `Component`.
      fun getRenderersClass(name: Name): ClassName = ClassName(getPackage(name), "${name.simple}$RENDERERS_SUFFIX")
  ```

  `BaseImplementations.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.uidesign.generator.linking.Declaration

  // Реализации базовой модели по имени: функции интерфейса отрисовки, ветки `Render` и функции моста спеки идут в одном
  // порядке, который не зависит от порядка контрактов.
  internal class BaseImplementations(
      private val declarations: List<Declaration>,
  ) {

      fun getImplementations(base: Declaration.BaseType): List<Declaration.ObjectType> =
          declarations.filterIsInstance<Declaration.ObjectType>()
              .filter { declaration -> declaration.parent == base.name }
              .sortedBy { declaration ->
                  declaration.name
                      .simple
              }
  }
  ```

  `RenderersEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.FunSpec
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.LambdaTypeName
  import com.squareup.kotlinpoet.ParameterSpec
  import com.squareup.kotlinpoet.TypeSpec
  import com.squareup.kotlinpoet.UNIT
  import io.github.nakulov.uidesign.generator.linking.Declaration

  private const val WHEN_FORMAT = "when·(%N)·{\n⇥"
  private const val BRANCH_FORMAT = "is·%T·->·%N(\n⇥%N,\n%N,\n%N,\n⇤)\n"
  private const val ELSE_FORMAT = "else·->·%N(\n⇥%N,\n%N,\n%N,\n⇤)\n"
  private const val END_FORMAT = "⇤}\n"

  // Интерфейс отрисовки базовой модели (docs/project/contracts/format.md, «Типы в коде»): `@Composable`-функция на
  // реализацию и `Other` для реализаций продукта. Значений по умолчанию у параметров нет: забытый `modifier` или
  // обработчик не компилируется. `Render` — расширение, а не метод интерфейса: выбор нельзя переопределить и потерять
  // компонент.
  internal class RenderersEmitter(
      private val names: KotlinNames,
  ) {

      companion object {

          const val OTHER = "Other"
          const val RENDER = "Render"
          const val MODIFIER_PARAMETER = "modifier"
          const val CONSUMER_PARAMETER = "interactionConsumer"
      }

      val consumerType: LambdaTypeName = LambdaTypeName.get(
          parameters = listOf(ParameterSpec.unnamed(names.getRuntimeClass(KotlinNames.INTERACTION))),
          returnType = UNIT,
      )

      fun getInterface(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): TypeSpec {
          val builder = TypeSpec.interfaceBuilder(names.getRenderersClass(base.name))
          implementations.forEach { implementation ->
              val simple = implementation.name
                  .simple
              val function = getFunction(
                  base,
                  simple,
                  names.getClassName(implementation.name),
              )
              builder.addFunction(function)
          }
          val other = getFunction(
              base,
              OTHER,
              names.getClassName(base.name),
          )
          return builder.addFunction(other)
              .build()
      }

      fun getRender(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): FunSpec {
          val component = getComponentParameter(base)
          val code = CodeBlock.builder()
              .add(WHEN_FORMAT, component)
          implementations.forEach { implementation ->
              code.add(
                  BRANCH_FORMAT,
                  names.getClassName(implementation.name),
                  implementation.name
                      .simple,
                  component,
                  MODIFIER_PARAMETER,
                  CONSUMER_PARAMETER,
              )
          }
          code.add(
              ELSE_FORMAT,
              OTHER,
              component,
              MODIFIER_PARAMETER,
              CONSUMER_PARAMETER,
          )
              .add(END_FORMAT)
          return FunSpec.builder(RENDER)
              .addAnnotation(KotlinNames.COMPOSABLE)
              .receiver(names.getRenderersClass(base.name))
              .addParameters(getParameters(base, names.getClassName(base.name)))
              .addCode(code.build())
              .build()
      }

      // Модель, `modifier` от родителя (`weight` из `RowScope`) и обработчик взаимодействий — в этом порядке.
      fun getParameters(base: Declaration.BaseType, type: ClassName): List<ParameterSpec> = listOf(
          ParameterSpec.builder(getComponentParameter(base), type)
              .build(),
          ParameterSpec.builder(MODIFIER_PARAMETER, KotlinNames.MODIFIER)
              .build(),
          ParameterSpec.builder(CONSUMER_PARAMETER, consumerType)
              .build(),
      )

      // Параметр модели — имя базовой модели с маленькой буквы: `component`.
      fun getComponentParameter(base: Declaration.BaseType): String = KotlinNames.toCamel(
          base.name
              .simple,
      )

      private fun getFunction(
          base: Declaration.BaseType,
          simple: String,
          type: ClassName,
      ): FunSpec = FunSpec.builder(simple)
          .addModifiers(KModifier.ABSTRACT)
          .addAnnotation(KotlinNames.COMPOSABLE)
          .addParameters(getParameters(base, type))
          .build()
  }
  ```

  `RenderersOutput.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.linking.Declaration

  // Вывод для модуля renderers: на базовую модель — файл `<База>Renderers.kt` с интерфейсом отрисовки и `Render`;
  // файлы — по пути: вывод детерминирован.
  internal class RenderersOutput(
      basePackage: String,
      private val declarations: List<Declaration>,
  ) {

      private val names = KotlinNames(basePackage)
      private val files = KotlinFiles()
      private val renderers = RenderersEmitter(names)
      private val implementations = BaseImplementations(declarations)

      fun makeFiles(): List<TextFile> = declarations.filterIsInstance<Declaration.BaseType>()
          .map { base -> makeFile(base) }
          .sortedBy { file -> file.path }

      private fun makeFile(base: Declaration.BaseType): TextFile {
          val found = implementations.getImplementations(base)
          val renderersClass = names.getRenderersClass(base.name)
          val spec = files.makeSpec(renderersClass.packageName, renderersClass.simpleName)
              .addType(renderers.getInterface(base, found))
              .addFunction(renderers.getRender(base, found))
              .build()
          return files.toTextFile(spec)
      }
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*RenderersOutputSpec*'` — `BUILD SUCCESSFUL`; расхождение только в порядке импортов или пустых строках, которые выбирает KotlinPoet, — правка ожидаемого текста, о ней — строкой пользователю
- [x] 4. Запустить проверки языка `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 6. Коммит «Генератор выпускает интерфейс отрисовки» — тест и код вместе

### Задача 3: генератор выбирает вывод по цели, `models` передаёт `--target models`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/Generator.kt:15` — параметр `target`, вывод по цели
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/GeneratorSpec.kt` — цель у всех запусков, случай `renderers`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/Main.kt` — разбор `ArgumentReader`
- Изменить: `kotlin/models/build.gradle.kts:45` — именованные аргументы

Новая сигнатура `Generator` — тест на старом коде не компилируется, поэтому шаги нового кода.

- [x] 1. Тест: `GeneratorSpec` целиком — у всех запусков `target`, новый случай `renderers` пишет только вывод интерфейса

  ```kotlin
  package io.github.nakulov.uidesign.generator

  import io.github.nakulov.kotestkit.then
  import io.github.nakulov.kotestkit.`when`
  import io.github.nakulov.uidesign.generator.emitting.OUTPUT_PACKAGE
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
          every { readThemes() } returns emptyList()
          justRun { replaceOutput(any()) }
          justRun { replaceTestOutput(any()) }
      }
      val generator = Generator(
          files = files,
          basePackage = OUTPUT_PACKAGE,
          target = GeneratorTarget.MODELS,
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
                      files.readThemes()
                      files.replaceOutput(makeSampleOutput())
                      files.replaceTestOutput(makeSampleTestOutput())
                  }
              }
          }
      }

      given(name = "цель renderers: вывод заменён интерфейсом отрисовки, без базовой модели — пустым") {
          every { files.readContracts() } returns makeSampleContracts()
          val rendering = Generator(
              files = files,
              basePackage = OUTPUT_PACKAGE,
              target = GeneratorTarget.RENDERERS,
              sections = emptyMap(),
          )
          `when` {
              val problems = rendering.generate()
              then {
                  problems shouldBe emptyList<Problem>()
                  verifySequence {
                      files.readSchema()
                      files.readContracts()
                      files.readThemes()
                      files.replaceOutput(emptyList())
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

      given(name = "незнакомая конструкция в схеме при верных контрактах: ошибка, вывод не тронут") {
          every { files.readSchema() } returns makeUnknownSchema()
          every { files.readContracts() } returns makeSampleContracts()
          val checking = Generator(
              files = files,
              basePackage = OUTPUT_PACKAGE,
              target = GeneratorTarget.MODELS,
              sections = makeGeneratorSections(),
          )
          `when` {
              val problems = checking.generate()
              then {
                  problems shouldBe makeSchemaProblems()
                  verifySequence {
                      files.readSchema()
                      files.readContracts()
                  }
              }
          }
      }

      given(name = "незнакомая конструкция в схеме и неизвестное поле: обе ошибки, вывод не тронут") {
          every { files.readSchema() } returns makeUnknownSchema()
          every { files.readContracts() } returns makeUnknownContracts()
          val checking = Generator(
              files = files,
              basePackage = OUTPUT_PACKAGE,
              target = GeneratorTarget.MODELS,
              sections = makeGeneratorSections(),
          )
          `when` {
              val problems = checking.generate()
              then {
                  problems shouldBe makeSchemaAndReadProblems()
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

      given(name = "роль без имён в теме: ошибка, вывод не тронут") {
          every { files.readContracts() } returns makeRoleContracts()
          `when` {
              val problems = generator.generate()
              then {
                  problems shouldBe makeThemeProblems()
                  verifySequence {
                      files.readSchema()
                      files.readContracts()
                      files.readThemes()
                  }
              }
          }
      }
  })
  ```
- [x] 2. Минимальный код: `Generator` с целью, `Main` с `ArgumentReader`, аргументы `models`

  `Generator.kt` — комментарий класса, конструктор, `write` и две функции вывода вместо прежнего `write` (импорт `io.github.nakulov.uidesign.generator.emitting.RenderersOutput`):
  ```kotlin
  // Чтение → связывание → имена ролей темы → вывод по цели запуска: модели и спека образцов или интерфейс отрисовки;
  // при ошибках вывод не трогается.
  internal class Generator(
      private val files: GeneratorFiles,
      private val basePackage: String,
      private val target: GeneratorTarget,
      private val sections: Map<String, Set<String>>,
  ) {
  ```
  ```kotlin
      private fun write(
          declarations: List<Declaration>,
          contracts: List<TextFile>,
          roleNames: Map<String, List<String>>,
      ) {
          when (target) {
              GeneratorTarget.MODELS -> writeModels(
                  declarations,
                  contracts,
                  roleNames,
              )

              GeneratorTarget.RENDERERS -> writeRenderers(declarations)
          }
      }

      private fun writeModels(
          declarations: List<Declaration>,
          contracts: List<TextFile>,
          roleNames: Map<String, List<String>>,
      ) {
          files.replaceOutput(KotlinOutput(basePackage, declarations).makeFiles())
          val samples = SamplesSpecOutput(
              basePackage = basePackage,
              declarations = declarations,
              roleNames = roleNames,
              contractPaths = contracts.map { file -> file.path },
          )
          files.replaceTestOutput(samples.makeFiles())
      }

      private fun writeRenderers(declarations: List<Declaration>) {
          files.replaceOutput(RenderersOutput(basePackage, declarations).makeFiles())
      }
  ```

  `Main.kt` целиком:
  ```kotlin
  package io.github.nakulov.uidesign.generator

  import io.github.nakulov.uidesign.generator.files.DiskFiles
  import io.github.nakulov.uidesign.generator.reading.Constructs
  import kotlin.io.path.Path
  import kotlin.system.exitProcess

  private const val USAGE = "Запуск: generator --target <models | renderers> --contracts <папка contracts> " +
      "--schema <contract.schema.json> --themes <папка темы> --output <папка вывода> " +
      "--test-output <папка тестового вывода> --package <пакет>"

  /**
   * Генератор кода Kotlin по контрактам: `--target models` — модели в папке вывода и спека образцов в папке тестового
   * вывода, `--target renderers` — интерфейс отрисовки; ошибки — в stderr и код 1.
   */
  fun main(args: Array<String>) {
      val arguments = ArgumentReader().read(args.toList())
      if (arguments == null) {
          System.err.println(USAGE)
          exitProcess(status = 1)
      }
      val files = DiskFiles(
          contracts = Path(arguments.contracts),
          schema = Path(arguments.schema),
          themes = Path(arguments.themes),
          output = Path(arguments.output),
          testOutput = Path(arguments.testOutput),
      )
      val generator = Generator(
          files = files,
          basePackage = arguments.basePackage,
          target = arguments.target,
          sections = Constructs.schema,
      )
      val problems = generator.generate()
      problems.forEach { problem -> System.err.println(problem.toLine()) }
      if (problems.isNotEmpty()) {
          exitProcess(status = 1)
      }
  }
  ```

  `kotlin/models/build.gradle.kts` — `argumentProviders` задачи `generateModels`:
  ```kotlin
      argumentProviders.add(
          CommandLineArgumentProvider {
              listOf(
                  "--target",
                  "models",
                  "--contracts",
                  contracts.asFile
                      .path,
                  "--schema",
                  schema.asFile
                      .path,
                  "--themes",
                  themes.asFile
                      .path,
                  "--output",
                  generatedDir.get()
                      .asFile
                      .path,
                  "--test-output",
                  generatedTestDir.get()
                      .asFile
                      .path,
                  "--package",
                  basePackage,
              )
          },
      )
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*GeneratorSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить проверки языка `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`: `:models:generateModels` с новыми аргументами, `SamplesSpec` зелёная
- [x] 6. Коммит «Генератор выбирает вывод по цели запуска» — тест и код вместе

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: `RenderersOutputSpec` и случай `renderers` в `GeneratorSpec` зелёные
- [x] Крайние случаи обработаны: базовая модель без реализаций, нет базовой модели, неверные аргументы

## PR 2: модуль `renderers` компилирует и проверяет `Render`
**Объём:** `kotlin/generator/` — общий код спек на образцах, мост и спека `Render`; `kotlin/renderers/` — модуль; Gradle — модуль и Compose; `docs/project/` — устройство и формат; ≈ 18 файлов

### Задача 4: общий код спек на образцах
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/SampleRoles.kt` — тестовые роли и `UiDesignJson`
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/ContractSamples.kt` — образцы с типом сущности
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/SamplesSpecOutput.kt` — через `SampleRoles` и `ContractSamples`

Рефакторинг без изменения поведения: проверки прежние — `SamplesSpecOutputSpec` не меняется.

- [x] 1. Тест: не применим — новых случаев нет, поведение `SamplesSpecOutput` прежнее; его проверяет существующая `SamplesSpecOutputSpec` (тестовая роль, образец каждого вида корня, открытый `oneOf` — без проверки)
- [x] 2. Минимальный код: перенос тестовых ролей и выбора образцов

  `SampleRoles.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.FunSpec
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.PropertySpec
  import com.squareup.kotlinpoet.STRING
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.reading.Constructs

  private const val SAMPLE_PREFIX = "Sample"
  private const val JSON_PAYLOAD = "JsonPayload"
  private const val VALUE_MESSAGE = "образцы проверяют только имена ролей"
  private const val JSON_FORMAT = "%T·{\n⇥%Lpayload<%T>()\n⇤}"
  private const val ROLES_FORMAT = "%M(\n⇥%L⇤)\n"
  private const val ROLE_FORMAT = "%T(name·=·%S),\n"
  private const val THROW_FORMAT = "throw·%T(%S)"
  private const val KOTLIN_PACKAGE = "kotlin"
  private const val UNSUPPORTED_CLASS = "UnsupportedOperationException"
  private val UNSUPPORTED = ClassName(KOTLIN_PACKAGE, UNSUPPORTED_CLASS)

  // Роли демо-темы для спек на образцах: тестовый класс на роль контрактов только с именем — образцы проверяют имена
  // ролей, величины задаёт тема продукта; обращение к величине — ошибка теста, а не тихое значение. `UiDesignJson`
  // регистрирует их и `JsonPayload`.
  internal class SampleRoles(
      private val names: KotlinNames,
      private val types: TypeNames,
      private val roleNames: Map<String, List<String>>,
      declarations: List<Declaration>,
  ) {

      private val roles = declarations.filterIsInstance<Declaration.RoleType>()

      fun getTypes(): List<TypeSpec> = roles.map { role -> getSampleRole(role) }

      fun getJson(): CodeBlock {
          val registrations = CodeBlock.builder()
          roles.forEach { role -> registrations.add(getRolesCall(role)) }
          return CodeBlock.of(
              JSON_FORMAT,
              names.getRootClass(KotlinNames.ENTRY),
              registrations.build(),
              names.getRuntimeClass(JSON_PAYLOAD),
          )
      }

      private fun getRolesCall(role: Declaration.RoleType): CodeBlock {
          val items = CodeBlock.builder()
          roleNames.getValue(role.name.simple)
              .forEach { name ->
                  items.add(
                      ROLE_FORMAT,
                      getSampleRoleClass(role),
                      name,
                  )
              }
          return CodeBlock.of(
              ROLES_FORMAT,
              names.getRolesFunction(role.name),
              items.build(),
          )
      }

      private fun getSampleRole(role: Declaration.RoleType): TypeSpec {
          val constructor = FunSpec.constructorBuilder()
              .addParameter(Constructs.NAME, STRING)
              .build()
          val name = PropertySpec.builder(
              Constructs.NAME,
              STRING,
              KModifier.OVERRIDE,
          )
              .initializer(KotlinNames.NAME_FORMAT, Constructs.NAME)
              .build()
          val getter = FunSpec.getterBuilder()
              .addStatement(
                  THROW_FORMAT,
                  UNSUPPORTED,
                  VALUE_MESSAGE,
              )
              .build()
          val value = PropertySpec.builder(
              Constructs.VALUE,
              types.getTypeName(role.valueType),
              KModifier.OVERRIDE,
          )
              .getter(getter)
              .build()
          return TypeSpec.classBuilder(getSampleRoleClass(role))
              .addModifiers(KModifier.DATA)
              .primaryConstructor(constructor)
              .addProperty(name)
              .addProperty(value)
              .addSuperinterface(names.getClassName(role.name))
              .build()
      }

      private fun getSampleRoleClass(role: Declaration.RoleType): ClassName {
          val simple = "$SAMPLE_PREFIX${role.name.simple}"
          return names.getRootClass(simple)
      }
  }
  ```

  `ContractSamples.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.uidesign.generator.linking.Declaration

  private const val SAMPLES = "samples"
  private const val SAMPLE_DEPTH = 4
  private const val SAMPLES_INDEX = 2
  private const val PATH_SEPARATOR = "/"

  // Образцы контрактов: `<слой>/<сущность>/samples/<имя>.json` → путь ресурса от contracts/ и публичный тип сущности,
  // в порядке путей контрактов.
  internal class ContractSamples(
      private val declarations: List<Declaration>,
      private val contractPaths: List<String>,
  ) {

      fun getSamples(): List<Pair<String, Declaration>> {
          val types = declarations.filter { declaration -> isEntityType(declaration) }
              .associateBy { declaration -> declaration.name.entity }
          return contractPaths.map { path -> path.split(PATH_SEPARATOR) }
              .filter { parts -> parts.size == SAMPLE_DEPTH && parts[SAMPLES_INDEX] == SAMPLES }
              .map { parts -> parts.joinToString(separator = PATH_SEPARATOR) to types.getValue(getEntity(parts)) }
      }

      private fun getEntity(parts: List<String>): String = parts.take(n = SAMPLES_INDEX)
          .joinToString(separator = PATH_SEPARATOR)

      // Публичный тип сущности — с именем сущности: `components/textField` → `TextField`, `core/event` → `Event`.
      private fun isEntityType(declaration: Declaration): Boolean {
          val name = declaration.name
          val entity = name.entity
              .substringAfterLast(delimiter = PATH_SEPARATOR)
          return name.simple == KotlinNames.toPascal(entity)
      }
  }
  ```

  `SamplesSpecOutput.kt` целиком:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.MemberName
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Name

  private const val SPEC = "SamplesSpec"
  private const val SPEC_FORMAT = "{\n⇥%M(\n⇥json·=·%L,\n⇤)·{\n⇥%L⇤}\n⇤}"
  private const val TEST_FORMAT = "shouldRoundTripTest<%T>(resource·=·%S)\n"
  private const val KOTEST_PACKAGE = "io.kotest.core.spec.style"
  private const val BEHAVIOR_SPEC_CLASS = "BehaviorSpec"
  private const val KIT_PACKAGE = "io.github.nakulov.kotestkit.serialization"
  private const val WITH_JSON_FUNCTION = "withJson"
  private val BEHAVIOR_SPEC = ClassName(KOTEST_PACKAGE, BEHAVIOR_SPEC_CLASS)
  private val WITH_JSON = MemberName(KIT_PACKAGE, WITH_JSON_FUNCTION)

  // Спека образцов для desktopTest (docs/project/architecture/README.md): каждый `<слой>/<сущность>/samples/*.json`
  // разбирается и записывается через `UiDesignJson` с ролями демо-темы (`SampleRoles`).
  internal class SamplesSpecOutput(
      basePackage: String,
      declarations: List<Declaration>,
      roleNames: Map<String, List<String>>,
      contractPaths: List<String>,
  ) {

      private val names = KotlinNames(basePackage)
      private val files = KotlinFiles()
      private val roles = SampleRoles(
          names = names,
          types = TypeNames(names),
          roleNames = roleNames,
          declarations = declarations,
      )
      private val samples = ContractSamples(declarations, contractPaths)

      fun makeFiles(): List<TextFile> = (roles.getTypes() + getSpec()).map { type -> makeFile(type) }
          .sortedBy { file -> file.path }

      private fun getSpec(): TypeSpec {
          val tests = CodeBlock.builder()
          getSamples().forEach { (path, root) ->
              tests.add(
                  TEST_FORMAT,
                  names.getClassName(root),
                  path,
              )
          }
          return TypeSpec.classBuilder(SPEC)
              .superclass(BEHAVIOR_SPEC)
              .addSuperclassConstructorParameter(
                  SPEC_FORMAT,
                  WITH_JSON,
                  roles.getJson(),
                  tests.build(),
              )
              .build()
      }

      // Образец открытого `oneOf` не разбирается: классы вариантов задают наборы (format.md, «Композиция типов»,
      // правило 8).
      private fun getSamples(): List<Pair<String, Name>> = samples.getSamples()
          .filterNot { (_, declaration) -> declaration is Declaration.OpenType }
          .map { (path, declaration) -> path to getRoot(declaration) }

      // Корень разбора: у реализации — её базовая модель (`Text` → `Component`), иначе — сам тип (`Event`, `Layout`).
      private fun getRoot(declaration: Declaration): Name =
          (declaration as? Declaration.ObjectType)?.parent ?: declaration.name

      private fun makeFile(type: TypeSpec): TextFile {
          val root = names.getRootClass(KotlinNames.ENTRY)
          val spec = files.makeSpec(root.packageName, requireNotNull(type.name))
              .addType(type)
              .build()
          return files.toTextFile(spec)
      }
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*SamplesSpecOutputSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить проверки языка `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 6. Коммит «Тестовые роли и образцы — общий код спек на образцах» — код

### Задача 5: тестовый вывод — мост и спека `Render`
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderCallsEmitter.kt` — `<База>RenderCalls` и `<База>RenderersBridge`
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderersSpecOutput.kt` — тестовые файлы спеки `Render`
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderersSpecOutputSpec.kt`, `RenderersSpecOutputSpecData.kt` — по описаниям и образцам
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/Generator.kt` — `writeRenderers` пишет и тестовый вывод
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/GeneratorSpec.kt` — случай `renderers` заменяет и тестовый вывод

- [x] 1. Тест: роли, мост и спека с образцом каждой реализации и компонентом продукта; без базовой модели — файлов нет; базовая модель без реализаций и образцов — мост с `Other`, спека без случаев

  `RenderersSpecOutputSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class RenderersSpecOutputSpec : BehaviorSpec({
      withGivens(
          nameFn = { case -> "спека Render: ${case.arg1}" },
          case(
              arg1 = "тестовая роль, мост с функцией на реализацию, случай на образец реализации и компонент продукта " +
                  "по первому образцу; образец объекта без extends не входит",
              arg2 = makeSpecDeclarations(),
              arg3 = makeSpecContractPaths(),
              arg4 = makeRenderSpecFiles(),
          ),
          case(
              arg1 = "нет базовой модели — файлов нет",
              arg2 = makeLayoutDeclarations(),
              arg3 = makeLayoutContractPaths(),
              arg4 = emptyList(),
          ),
          case(
              arg1 = "базовая модель без реализаций и образцов — мост с Other, спека без случаев",
              arg2 = listOf(makeRenderedBase()),
              arg3 = makeBaseContractPaths(),
              arg4 = makeOtherSpecFiles(),
          ),
      ) { _, declarations, contractPaths, expected ->
          shouldReturnTest(expected) {
              RenderersSpecOutput(
                  basePackage = OUTPUT_PACKAGE,
                  declarations = declarations,
                  roleNames = makeSampleRoleNames(),
                  contractPaths = contractPaths,
              ).makeFiles()
          }
      }
  })
  ```

  `RenderersSpecOutputSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Name
  import io.github.nakulov.uidesign.generator.linking.TypeUse
  import io.github.nakulov.uidesign.generator.reading.Constructs

  const val SAMPLE_TINT_PATH = "io/github/nakulov/uidesign/SampleTint.kt"
  const val RENDER_CALLS_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderCalls.kt"
  const val RENDERERS_BRIDGE_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderersBridge.kt"
  const val RENDERERS_SPEC_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderersSpec.kt"
  const val COMPONENT_CONTRACT_PATH = "core/component/Component.json"
  const val LAYOUT_CONTRACT_PATH = "core/layout/Layout.json"
  const val LAYOUT_SAMPLE_PATH = "core/layout/samples/min.json"
  const val RENDER_CALLS_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import androidx.compose.ui.Modifier
  import io.github.nakulov.uidesign.runtime.Interaction

  public interface ComponentRenderCalls {
      public fun box(
          component: Component,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      )

      public fun card(
          component: Component,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      )

      public fun other(
          component: Component,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      )
  }
  """
  const val RENDERERS_BRIDGE_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import androidx.compose.runtime.Composable
  import androidx.compose.ui.Modifier
  import io.github.nakulov.uidesign.components.box.Box
  import io.github.nakulov.uidesign.components.card.Card
  import io.github.nakulov.uidesign.runtime.Interaction

  public class ComponentRenderersBridge(
      private val calls: ComponentRenderCalls,
  ) : ComponentRenderers {
      @Composable
      override fun Box(
          component: Box,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      ) {
          calls.box(
              component,
              modifier,
              interactionConsumer,
          )
      }

      @Composable
      override fun Card(
          component: Card,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      ) {
          calls.card(
              component,
              modifier,
              interactionConsumer,
          )
      }

      @Composable
      override fun Other(
          component: Component,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      ) {
          calls.other(
              component,
              modifier,
              interactionConsumer,
          )
      }
  }
  """
  const val RENDERERS_SPEC_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import androidx.compose.ui.Modifier
  import io.github.nakulov.kotestkit.`when`
  import io.github.nakulov.kotestkit.then
  import io.github.nakulov.uidesign.SampleTint
  import io.github.nakulov.uidesign.UiDesignJson
  import io.github.nakulov.uidesign.composeOnce
  import io.github.nakulov.uidesign.foundation.colorrole.tints
  import io.github.nakulov.uidesign.readSample
  import io.github.nakulov.uidesign.runtime.Interaction
  import io.github.nakulov.uidesign.runtime.JsonPayload
  import io.kotest.core.spec.IsolationMode
  import io.kotest.core.spec.style.BehaviorSpec
  import io.mockk.mockk
  import io.mockk.verifySequence

  public class ComponentRenderersSpec : BehaviorSpec({
      isolationMode = IsolationMode.InstancePerRoot

      val json = UiDesignJson {
          tints(
              SampleTint(name = "warm"),
              SampleTint(name = "cold"),
          )
          payload<JsonPayload>()
      }
      val modifier: Modifier = object : Modifier.Element {}
      val interactionConsumer = mockk<(Interaction) -> Unit>()
      val calls = mockk<ComponentRenderCalls>(relaxUnitFun = true)
      val renderers = ComponentRenderersBridge(calls)

      given(name = "components/box/samples/max.json") {
          val component = json.readSample<Component>(resource = "components/box/samples/max.json")
          `when` {
              composeOnce { renderers.Render(component, modifier, interactionConsumer) }
              then {
                  verifySequence { calls.box(component, modifier, interactionConsumer) }
              }
          }
      }

      given(name = "components/card/samples/min.json") {
          val component = json.readSample<Component>(resource = "components/card/samples/min.json")
          `when` {
              composeOnce { renderers.Render(component, modifier, interactionConsumer) }
              then {
                  verifySequence { calls.card(component, modifier, interactionConsumer) }
              }
          }
      }

      given(name = "components/card/samples/wide.json") {
          val component = json.readSample<Component>(resource = "components/card/samples/wide.json")
          `when` {
              composeOnce { renderers.Render(component, modifier, interactionConsumer) }
              then {
                  verifySequence { calls.card(component, modifier, interactionConsumer) }
              }
          }
      }

      given(name = "компонент продукта → Other") {
          val sample = json.readSample<Component>(resource = "components/box/samples/max.json")
          val component = object : Component by sample {}
          `when` {
              composeOnce { renderers.Render(component, modifier, interactionConsumer) }
              then {
                  verifySequence { calls.other(component, modifier, interactionConsumer) }
              }
          }
      }
  })
  """
  const val OTHER_RENDER_CALLS_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import androidx.compose.ui.Modifier
  import io.github.nakulov.uidesign.runtime.Interaction

  public interface ComponentRenderCalls {
      public fun other(
          component: Component,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      )
  }
  """
  const val OTHER_RENDERERS_BRIDGE_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import androidx.compose.runtime.Composable
  import androidx.compose.ui.Modifier
  import io.github.nakulov.uidesign.runtime.Interaction

  public class ComponentRenderersBridge(
      private val calls: ComponentRenderCalls,
  ) : ComponentRenderers {
      @Composable
      override fun Other(
          component: Component,
          modifier: Modifier,
          interactionConsumer: (Interaction) -> Unit,
      ) {
          calls.other(
              component,
              modifier,
              interactionConsumer,
          )
      }
  }
  """
  const val OTHER_RENDERERS_SPEC_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import androidx.compose.ui.Modifier
  import io.github.nakulov.uidesign.UiDesignJson
  import io.github.nakulov.uidesign.runtime.Interaction
  import io.github.nakulov.uidesign.runtime.JsonPayload
  import io.kotest.core.spec.IsolationMode
  import io.kotest.core.spec.style.BehaviorSpec
  import io.mockk.mockk

  public class ComponentRenderersSpec : BehaviorSpec({
      isolationMode = IsolationMode.InstancePerRoot

      val json = UiDesignJson {
          payload<JsonPayload>()
      }
      val modifier: Modifier = object : Modifier.Element {}
      val interactionConsumer = mockk<(Interaction) -> Unit>()
      val calls = mockk<ComponentRenderCalls>(relaxUnitFun = true)
      val renderers = ComponentRenderersBridge(calls)
  })
  """

  // Роль, базовая модель, реализации Card и Box, объект Layout без extends — как в RenderersOutputSpecData.
  internal fun makeSpecDeclarations(): List<Declaration> {
      return listOf(
          Declaration.RoleType(
              name = Name(entity = "foundation/colorRole", simple = TINT_ROLE),
              valueType = TypeUse.Primitive(kind = Constructs.COLOR),
              isCustom = false,
          ),
          makeRenderedBase(),
          makeRenderedImplementation(entity = RENDERED_CARD_ENTITY, simple = RENDERED_CARD_TYPE),
          makeRenderedImplementation(entity = RENDERED_BOX_ENTITY, simple = RENDERED_BOX_TYPE),
          makeRenderedLayout(),
      )
  }

  internal fun makeSpecContractPaths(): List<String> {
      return listOf(
          "components/box/Box.json",
          "components/box/samples/max.json",
          "components/card/Card.json",
          "components/card/samples/min.json",
          "components/card/samples/wide.json",
          COMPONENT_CONTRACT_PATH,
          LAYOUT_CONTRACT_PATH,
          LAYOUT_SAMPLE_PATH,
          "foundation/colorRole/Tint.json",
      )
  }

  internal fun makeLayoutContractPaths(): List<String> {
      return listOf(LAYOUT_CONTRACT_PATH, LAYOUT_SAMPLE_PATH)
  }

  internal fun makeBaseContractPaths(): List<String> {
      return listOf(COMPONENT_CONTRACT_PATH)
  }

  internal fun makeRenderSpecFiles(): List<TextFile> {
      return listOf(
          TextFile(path = SAMPLE_TINT_PATH, text = SAMPLE_TINT_TEXT),
          TextFile(path = RENDER_CALLS_PATH, text = RENDER_CALLS_TEXT),
          TextFile(path = RENDERERS_BRIDGE_PATH, text = RENDERERS_BRIDGE_TEXT),
          TextFile(path = RENDERERS_SPEC_PATH, text = RENDERERS_SPEC_TEXT),
      )
  }

  internal fun makeOtherSpecFiles(): List<TextFile> {
      return listOf(
          TextFile(path = RENDER_CALLS_PATH, text = OTHER_RENDER_CALLS_TEXT),
          TextFile(path = RENDERERS_BRIDGE_PATH, text = OTHER_RENDERERS_BRIDGE_TEXT),
          TextFile(path = RENDERERS_SPEC_PATH, text = OTHER_RENDERERS_SPEC_TEXT),
      )
  }
  ```

  `GeneratorSpec.kt` — случай `renderers`:
  ```kotlin
      given(
          name = "цель renderers: вывод и тестовый вывод заменены интерфейсом отрисовки, " +
              "без базовой модели — пустыми",
      ) {
          every { files.readContracts() } returns makeSampleContracts()
          val rendering = Generator(
              files = files,
              basePackage = OUTPUT_PACKAGE,
              target = GeneratorTarget.RENDERERS,
              sections = emptyMap(),
          )
          `when` {
              val problems = rendering.generate()
              then {
                  problems shouldBe emptyList<Problem>()
                  verifySequence {
                      files.readSchema()
                      files.readContracts()
                      files.readThemes()
                      files.replaceOutput(emptyList())
                      files.replaceTestOutput(emptyList())
                  }
              }
          }
      }
  ```
- [x] 2. Минимальный код: мост, тестовый вывод, запись в `Generator`

  `RenderCallsEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.FunSpec
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.PropertySpec
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Name

  private const val CALLS_SUFFIX = "RenderCalls"
  private const val BRIDGE_SUFFIX = "RenderersBridge"
  private const val CALLS = "calls"
  private const val CALL_FORMAT = "%N.%N(\n⇥%N,\n%N,\n%N,\n⇤)\n"

  // Мост спеки `Render` (docs/project/architecture/README.md, «Правила»): `mockk` не подменяет `@Composable`-функцию,
  // поэтому `<База>RenderersBridge` передаёт каждый вызов интерфейса отрисовки в обычный `<База>RenderCalls` — его мокает
  // спека. Функция моста — имя реализации с маленькой буквы, модель — базовым типом.
  internal class RenderCallsEmitter(
      private val names: KotlinNames,
      private val renderers: RenderersEmitter,
  ) {

      fun getCallsClass(base: Name): ClassName = ClassName(names.getPackage(base), "${base.simple}$CALLS_SUFFIX")

      fun getBridgeClass(base: Name): ClassName = ClassName(names.getPackage(base), "${base.simple}$BRIDGE_SUFFIX")

      fun getCalls(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): TypeSpec {
          val builder = TypeSpec.interfaceBuilder(getCallsClass(base.name))
          val simples = implementations.map { implementation ->
              implementation.name
                  .simple
          } + RenderersEmitter.OTHER
          simples.forEach { simple ->
              val function = FunSpec.builder(KotlinNames.toCamel(simple))
                  .addModifiers(KModifier.ABSTRACT)
                  .addParameters(renderers.getParameters(base, names.getClassName(base.name)))
                  .build()
              builder.addFunction(function)
          }
          return builder.build()
      }

      fun getBridge(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): TypeSpec {
          val calls = getCallsClass(base.name)
          val constructor = FunSpec.constructorBuilder()
              .addParameter(CALLS, calls)
              .build()
          val property = PropertySpec.builder(
              CALLS,
              calls,
              KModifier.PRIVATE,
          )
              .initializer(KotlinNames.NAME_FORMAT, CALLS)
              .build()
          val builder = TypeSpec.classBuilder(getBridgeClass(base.name))
              .primaryConstructor(constructor)
              .addProperty(property)
              .addSuperinterface(names.getRenderersClass(base.name))
          implementations.forEach { implementation ->
              val simple = implementation.name
                  .simple
              val function = getOverride(
                  base,
                  simple,
                  names.getClassName(implementation.name),
              )
              builder.addFunction(function)
          }
          val other = getOverride(
              base,
              RenderersEmitter.OTHER,
              names.getClassName(base.name),
          )
          return builder.addFunction(other)
              .build()
      }

      private fun getOverride(
          base: Declaration.BaseType,
          simple: String,
          type: ClassName,
      ): FunSpec = FunSpec.builder(simple)
          .addModifiers(KModifier.OVERRIDE)
          .addAnnotation(KotlinNames.COMPOSABLE)
          .addParameters(renderers.getParameters(base, type))
          .addCode(
              CALL_FORMAT,
              CALLS,
              KotlinNames.toCamel(simple),
              renderers.getComponentParameter(base),
              RenderersEmitter.MODIFIER_PARAMETER,
              RenderersEmitter.CONSUMER_PARAMETER,
          )
          .build()
  }
  ```

  `RenderersSpecOutput.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.MemberName
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Name

  private const val SPEC_SUFFIX = "RenderersSpec"
  private const val PRODUCT_CASE = "компонент продукта → Other"
  private const val READ_SAMPLE_FUNCTION = "readSample"
  private const val COMPOSE_ONCE_FUNCTION = "composeOnce"
  private const val ELEMENT_CLASS = "Element"
  private const val SPEC_FORMAT = "{\n⇥isolationMode·=·%T.InstancePerRoot\n\nval·json·=·%L\n" +
      "val·modifier:·%T·=·object·:·%T·{}\nval·interactionConsumer·=·%M<%T>()\n" +
      "val·calls·=·%M<%T>(relaxUnitFun·=·true)\nval·renderers·=·%T(calls)\n%L⇤}"
  private const val SAMPLE_FORMAT = "\ngiven(name·=·%S)·{\n⇥val·component·=·json.%M<%T>(resource·=·%S)\n%L"
  private const val PRODUCT_FORMAT = "\ngiven(name·=·%S)·{\n⇥val·sample·=·json.%M<%T>(resource·=·%S)\n" +
      "val·component·=·object·:·%T·by·sample·{}\n%L"
  private const val RENDER_FORMAT = "%M·{\n⇥%M·{·renderers.%M(component,·modifier,·interactionConsumer)·}\n" +
      "%M·{\n⇥%M·{·calls.%N(component,·modifier,·interactionConsumer)·}\n⇤}\n⇤}\n⇤}\n"
  private const val SPEC_PACKAGE = "io.kotest.core.spec"
  private const val STYLE_PACKAGE = "io.kotest.core.spec.style"
  private const val KIT_PACKAGE = "io.github.nakulov.kotestkit"
  private const val MOCKK_PACKAGE = "io.mockk"
  private const val BEHAVIOR_SPEC_CLASS = "BehaviorSpec"
  private const val ISOLATION_MODE_CLASS = "IsolationMode"
  private const val WHEN_FUNCTION = "when"
  private const val THEN_FUNCTION = "then"
  private const val MOCKK_FUNCTION = "mockk"
  private const val VERIFY_SEQUENCE_FUNCTION = "verifySequence"
  private val BEHAVIOR_SPEC = ClassName(STYLE_PACKAGE, BEHAVIOR_SPEC_CLASS)
  private val ISOLATION_MODE = ClassName(SPEC_PACKAGE, ISOLATION_MODE_CLASS)
  private val WHEN = MemberName(KIT_PACKAGE, WHEN_FUNCTION)
  private val THEN = MemberName(KIT_PACKAGE, THEN_FUNCTION)
  private val MOCKK = MemberName(MOCKK_PACKAGE, MOCKK_FUNCTION)
  private val VERIFY_SEQUENCE = MemberName(MOCKK_PACKAGE, VERIFY_SEQUENCE_FUNCTION)

  // Спека `Render` для desktopTest модуля renderers (docs/project/architecture/README.md, «Правила»): на базовую модель
  // — мост к моку и спека, которая разбирает каждый образец реализации, вызывает `Render` в композиции и проверяет
  // вызов функции этой реализации; компонент продукта — объект с делегированием первому образцу — уходит в `Other`.
  // `readSample` и `composeOnce` — рукописные функции desktopTest, роли — тестовые, как в спеке образцов.
  internal class RenderersSpecOutput(
      private val basePackage: String,
      private val declarations: List<Declaration>,
      roleNames: Map<String, List<String>>,
      contractPaths: List<String>,
  ) {

      private val names = KotlinNames(basePackage)
      private val files = KotlinFiles()
      private val renderers = RenderersEmitter(names)
      private val calls = RenderCallsEmitter(names, renderers)
      private val implementations = BaseImplementations(declarations)
      private val roles = SampleRoles(
          names = names,
          types = TypeNames(names),
          roleNames = roleNames,
          declarations = declarations,
      )
      private val samples = ContractSamples(declarations, contractPaths)
      private val readSample = MemberName(basePackage, READ_SAMPLE_FUNCTION)
      private val composeOnce = MemberName(basePackage, COMPOSE_ONCE_FUNCTION)

      // Без базовой модели спеки нет — тестовые роли не нужны.
      fun makeFiles(): List<TextFile> {
          val bases = declarations.filterIsInstance<Declaration.BaseType>()
          if (bases.isEmpty()) return emptyList()
          val roleFiles = roles.getTypes()
              .map { type -> makeFile(basePackage, type) }
          val baseFiles = bases.flatMap { base -> makeBaseFiles(base) }
          return (roleFiles + baseFiles).sortedBy { file -> file.path }
      }

      private fun makeBaseFiles(base: Declaration.BaseType): List<TextFile> {
          val found = implementations.getImplementations(base)
          val packageName = names.getPackage(base.name)
          return listOf(
              calls.getCalls(base, found),
              calls.getBridge(base, found),
              getSpec(base, found),
          ).map { type -> makeFile(packageName, type) }
      }

      private fun getSpec(base: Declaration.BaseType, found: List<Declaration.ObjectType>): TypeSpec {
          val baseClass = names.getClassName(base.name)
          val paths = getSamplePaths(found)
          val tests = CodeBlock.builder()
          paths.forEach { (path, implementation) ->
              tests.add(
                  SAMPLE_FORMAT,
                  path,
                  readSample,
                  baseClass,
                  path,
                  getRenderCheck(base, KotlinNames.toCamel(implementation.simple)),
              )
          }
          paths.firstOrNull()?.let { (path, _) -> tests.add(getProductCase(base, path)) }
          return TypeSpec.classBuilder(ClassName(baseClass.packageName, "${base.name.simple}$SPEC_SUFFIX"))
              .superclass(BEHAVIOR_SPEC)
              .addSuperclassConstructorParameter(
                  SPEC_FORMAT,
                  ISOLATION_MODE,
                  roles.getJson(),
                  KotlinNames.MODIFIER,
                  KotlinNames.MODIFIER
                      .nestedClass(ELEMENT_CLASS),
                  MOCKK,
                  renderers.consumerType,
                  MOCKK,
                  calls.getCallsClass(base.name),
                  calls.getBridgeClass(base.name),
                  tests.build(),
              )
              .build()
      }

      // Образцы реализаций этой базовой модели: путь ресурса и имя реализации, в порядке путей.
      private fun getSamplePaths(found: List<Declaration.ObjectType>): List<Pair<String, Name>> {
          val implementationNames = found.map { implementation -> implementation.name }
              .toSet()
          return samples.getSamples()
              .filter { (_, declaration) -> declaration.name in implementationNames }
              .map { (path, declaration) -> path to declaration.name }
      }

      // Класс объекта — не из библиотеки, поэтому `Render` выбирает `Other`; поля — из образца.
      private fun getProductCase(base: Declaration.BaseType, path: String): CodeBlock {
          val baseClass = names.getClassName(base.name)
          return CodeBlock.of(
              PRODUCT_FORMAT,
              PRODUCT_CASE,
              readSample,
              baseClass,
              path,
              baseClass,
              getRenderCheck(base, KotlinNames.toCamel(RenderersEmitter.OTHER)),
          )
      }

      private fun getRenderCheck(base: Declaration.BaseType, call: String): CodeBlock = CodeBlock.of(
          RENDER_FORMAT,
          WHEN,
          composeOnce,
          MemberName(names.getPackage(base.name), RenderersEmitter.RENDER),
          THEN,
          VERIFY_SEQUENCE,
          call,
      )

      private fun makeFile(packageName: String, type: TypeSpec): TextFile {
          val spec = files.makeSpec(packageName, requireNotNull(type.name))
              .addType(type)
              .build()
          return files.toTextFile(spec)
      }
  }
  ```

  `Generator.kt` — `write` передаёт в `writeRenderers` контракты и имена ролей, `writeRenderers` пишет и тестовый вывод (импорт `io.github.nakulov.uidesign.generator.emitting.RenderersSpecOutput`; комментарий класса — «…модели и спека образцов или интерфейс отрисовки и спека `Render`…»):
  ```kotlin
              GeneratorTarget.RENDERERS -> writeRenderers(
                  declarations,
                  contracts,
                  roleNames,
              )
  ```
  ```kotlin
      private fun writeRenderers(
          declarations: List<Declaration>,
          contracts: List<TextFile>,
          roleNames: Map<String, List<String>>,
      ) {
          files.replaceOutput(RenderersOutput(basePackage, declarations).makeFiles())
          val spec = RenderersSpecOutput(
              basePackage = basePackage,
              declarations = declarations,
              roleNames = roleNames,
              contractPaths = contracts.map { file -> file.path },
          )
          files.replaceTestOutput(spec.makeFiles())
      }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*RenderersSpecOutputSpec*' --tests '*GeneratorSpec*'` — `BUILD SUCCESSFUL`; расхождение только в порядке импортов или пустых строках KotlinPoet — правка ожидаемого текста, о ней — строкой пользователю
- [x] 4. Запустить проверки языка `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] 6. Коммит «Генератор выпускает спеку Render с мостом к моку» — тест и код вместе

### Задача 6: модуль `renderers`
- Изменить: `kotlin/gradle/libs.versions.toml` — Compose Multiplatform, плагин компилятора Compose, версии Android SDK модулей
- Изменить: `kotlin/models/build.gradle.kts:76` — compileSdk и minSdk из каталога версий
- Изменить: `kotlin/build.gradle.kts` — плагин компилятора Compose с `apply false`
- Изменить: `kotlin/settings.gradle.kts:48` — `include("renderers")`
- Создать: `kotlin/renderers/build.gradle.kts` — модуль, задача `generateRenderers`
- Создать: `kotlin/renderers/src/desktopTest/kotlin/io/github/nakulov/uidesign/ReadSample.kt` — модель из ресурса-образца
- Создать: `kotlin/renderers/src/desktopTest/kotlin/io/github/nakulov/uidesign/ComposeOnce.kt` — первая композиция
- Создать: `kotlin/renderers/src/desktopTest/kotlin/io/github/nakulov/uidesign/NoNodeApplier.kt` — `Applier` без узлов

- [x] 1. Тест: сгенерированная `ComponentRenderersSpec` (задача 5) на образцах `contracts/components/*/samples/` — 48 образцов семи компонентов и компонент продукта. Рукописных случаев нет: функции `readSample` и `composeOnce` — помощники спеки (исключение KT-TEST-6)
- [x] 2. Минимальный код: модуль и помощники спеки

  `kotlin/gradle/libs.versions.toml`:
  ```toml
  # в [versions] после kotlin
  compose-multiplatform = "1.13.0"
  # Compose UI 1.13 требует compileSdk не ниже 37.1; один на все модули Android.
  android-compileSdk = "37"
  android-compileSdkMinor = "1"
  android-minSdk = "24"
  ```
  ```toml
  # в [libraries]
  compose-runtime = { module = "org.jetbrains.compose.runtime:runtime", version.ref = "compose-multiplatform" }
  compose-ui = { module = "org.jetbrains.compose.ui:ui", version.ref = "compose-multiplatform" }
  ```
  ```toml
  # в [plugins]
  kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
  ```
  Комментарий первой строки каталога — `# Каталог версий проекта kotlin/: генератор, модели и интерфейс отрисовки.`

  `kotlin/build.gradle.kts` — в `plugins` после `kotlin.serialization`:
  ```kotlin
      alias(libs.plugins.kotlin.compose) apply false
  ```

  `kotlin/settings.gradle.kts` — после `include("models")`:
  ```kotlin
  include("renderers")
  ```

  `kotlin/renderers/build.gradle.kts`:
  ```kotlin
  plugins {
      alias(libs.plugins.kotlin.multiplatform)
      alias(libs.plugins.android.kotlin.multiplatform.library)
      alias(libs.plugins.kotlin.compose)
      // serializer<Component>() в readSample спеки Render подставляет плагин, а не поиск через рефлексию.
      alias(libs.plugins.kotlin.serialization)
      alias(libs.plugins.standards.kotlin)
  }

  // Генератор — JAR модуля :generator с зависимостями: generateRenderers запускает его как программу.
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

  // Вход — как у :models: контракты, схема и имена ролей демо-темы — для спеки Render на образцах; вывод — build/.
  val contracts = rootProject.layout
      .projectDirectory
      .dir(/* path = */ "../contracts")
  val schema = rootProject.layout
      .projectDirectory
      .file(/* path = */ "../schemas/contract.schema.json")
  val themes = rootProject.layout
      .projectDirectory
      .dir(/* path = */ "../themes/default")
  val basePackage = "io.github.nakulov.uidesign"
  val generatedDir = layout.buildDirectory.dir(/* path = */ "generated/renderers/commonMain")
  val generatedTestDir = layout.buildDirectory.dir(/* path = */ "generated/renderers/desktopTest")

  // Свой запуск генератора, а не вывод :models:generateModels: ссылка на задачу соседнего модуля — против изоляции
  // проектов, а модуль без Compose не выпускает код с Compose.
  val generateRenderers = tasks.register<JavaExec>(name = "generateRenderers") {
      classpath = generator
      mainClass = "io.github.nakulov.uidesign.generator.MainKt"
      inputs.dir(contracts)
      inputs.file(schema)
      inputs.dir(themes)
      outputs.dir(generatedDir)
      outputs.dir(generatedTestDir)
      argumentProviders.add(
          CommandLineArgumentProvider {
              listOf(
                  "--target",
                  "renderers",
                  "--contracts",
                  contracts.asFile
                      .path,
                  "--schema",
                  schema.asFile
                      .path,
                  "--themes",
                  themes.asFile
                      .path,
                  "--output",
                  generatedDir.get()
                      .asFile
                      .path,
                  "--test-output",
                  generatedTestDir.get()
                      .asFile
                      .path,
                  "--package",
                  basePackage,
              )
          },
      )
  }

  kotlin {
      jvm(name = "desktop")
      android {
          namespace = "$basePackage.renderers"
          compileSdk {
              version = release(libs.versions.android.compileSdk.get().toInt()) {
                  minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
              }
          }
          minSdk = libs.versions.android.minSdk.get().toInt()
      }
      sourceSets {
          commonMain {
              kotlin.srcDir(generateRenderers.map { _ -> generatedDir.get() })
              // Модели и Modifier — в публичных сигнатурах интерфейса отрисовки; foundation и material подключает
              // библиотека (#356).
              dependencies {
                  api(projects.models)
                  api(libs.compose.runtime)
                  api(libs.compose.ui)
              }
          }
          named(/* name = */ "desktopTest") {
              kotlin.srcDir(generateRenderers.map { _ -> generatedTestDir.get() })
              // Образцы — ресурсы спеки Render: путь ресурса — от contracts/, как в спеке образцов :models.
              resources.srcDir(contracts)
              resources.include("**/samples/**")
              dependencies {
                  implementation(libs.kotestkit)
                  implementation(libs.mockk)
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
      exclude { element ->
          listOf(generatedDir, generatedTestDir).any { dir ->
              element.file
                  .startsWith(
                      dir.get()
                          .asFile,
                  )
          }
      }
  }

  // Покрытие — сгенерированного Render: рукописного кода в commonMain нет, Render проверяет спека на образцах.
  // Порог — замер с округлением вниз (KT-TEST-7). Поднимается, не снижается.
  standards {
      coverageMinBound = 100
  }
  ```

  `ReadSample.kt`:
  ```kotlin
  package io.github.nakulov.uidesign

  import kotlinx.serialization.json.Json
  import kotlinx.serialization.serializer

  // Исключение KT-TEST-6 (docs/project/architecture/README.md, «Правила»): спеке Render нужна сама модель образца
  // contracts/, а KotestKit разбирает ресурс только внутри своих проверок формата. Путь — от contracts/, как в
  // SamplesSpec :models; ресурс — через загрузчик классов потока, как читает KotestKit.
  internal inline fun <reified T : Any> Json.readSample(resource: String): T {
      val stream = Thread.currentThread()
          .contextClassLoader
          .getResourceAsStream(resource)
      val text = requireNotNull(stream) { "нет образца $resource" }.use { input ->
          input.readBytes()
              .decodeToString()
      }
      return decodeFromString(serializer<T>(), text)
  }
  ```

  `ComposeOnce.kt`:
  ```kotlin
  package io.github.nakulov.uidesign

  import androidx.compose.runtime.Composable
  import androidx.compose.runtime.Composition
  import androidx.compose.runtime.Recomposer
  import kotlin.coroutines.EmptyCoroutineContext

  // Исключение KT-TEST-6 (docs/project/architecture/README.md, «Правила»): спека Render вызывает @Composable-функцию, а
  // композицию даёт только библиотека Compose. ui-test без нативной библиотеки skiko под ОС не запускается; первой
  // композиции на runtime хватает: Render и мост к моку узлов не создают.
  internal fun composeOnce(contentAction: @Composable () -> Unit) {
      val composition = Composition(applier = NoNodeApplier(), parent = Recomposer(EmptyCoroutineContext))
      composition.setContent(contentAction)
      composition.dispose()
  }
  ```

  `NoNodeApplier.kt`:
  ```kotlin
  package io.github.nakulov.uidesign

  import androidx.compose.runtime.AbstractApplier

  // Applier композиции composeOnce: интерфейс отрисовки и мост к моку узлов не создают — вставлять, двигать и удалять
  // нечего.
  internal class NoNodeApplier : AbstractApplier<Unit>(root = Unit) {

      override fun insertTopDown(index: Int, instance: Unit) {
          // Узлов нет: вставлять нечего.
      }

      override fun insertBottomUp(index: Int, instance: Unit) {
          // Узлов нет: вставлять нечего.
      }

      override fun remove(index: Int, count: Int) {
          // Узлов нет: удалять нечего.
      }

      override fun move(
          from: Int,
          to: Int,
          count: Int,
      ) {
          // Узлов нет: двигать нечего.
      }

      override fun onClear() {
          // Узлов нет: очищать нечего.
      }
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :renderers:desktopTest --tests '*ComponentRenderersSpec*'` — `BUILD SUCCESSFUL`, в отчёте случай на каждый образец и «компонент продукта → Other». Падение «Unresolved reference» в сгенерированном коде — правка генератора (задачи 2, 5), не вывода; `Serializer for class 'Component' is not found` — проверить, что в `plugins` модуля есть `kotlin.serialization`; композиция не вызывает `Render` — ⚠️ и переход на запасной вариант с согласия пользователя
- [x] 4. Замер порога: запустить `kotlin/gradlew -p kotlin :renderers:koverVerify` — при неполном покрытии падает `lines covered percentage is <N>, but expected minimum is 100`; записать `coverageMinBound = <N с округлением вниз>` в `kotlin/renderers/build.gradle.kts`, снова `:renderers:koverVerify` — `BUILD SUCCESSFUL`
- [x] 5. Запустить проверки языка `kotlin/gradlew -p kotlin :renderers:check` — `BUILD SUCCESSFUL`; падение — имя правила detekt в рукописных файлах `desktopTest`
- [ ] 6. Правка: Android SDK модулей из каталога — шаги 1–5 выполнены с `compileSdk = 36`, `build` падает на `checkAndroidMainAarMetadata` (Compose UI 1.13 требует compileSdk ≥ 37.1). Привести к коду шага 2: в `libs.versions.toml` — версии `android-*`; в `kotlin/renderers/build.gradle.kts` — блок `android {}` и комментарий о покрытии. В `kotlin/models/build.gradle.kts` — тот же `android {}` с `namespace = "$basePackage.models"`:
  ```kotlin
      android {
          namespace = "$basePackage.models"
          compileSdk {
              version = release(libs.versions.android.compileSdk.get().toInt()) {
                  minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
              }
          }
          minSdk = libs.versions.android.minSdk.get().toInt()
      }
  ```
- [ ] 7. Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`: `renderers` и `models` скомпилированы под Android (compileSdk 37.1) и десктоп
- [ ] 8. Коммит «Модуль renderers: интерфейс отрисовки компонентов» — помощники спеки и сборка вместе

### Задача 7: документация
- Изменить: `docs/project/architecture/README.md:8` — модуль `renderers`, отступление от KT-TEST-6
- Изменить: `docs/project/contracts/format.md:640` — интерфейс отрисовки в «Типах в коде»

- [ ] 1. Тест: не применим — текст документации без логики; проверки языка тоже не применимы
- [ ] 2. Правка `docs/project/architecture/README.md`:

  Схема (строка 8) — после строки `kotlin/models`:
  ```
  contracts/ + schemas/ + themes/default → kotlin/generator → kotlin/renderers (интерфейс отрисовки на Compose, KMP, и спека Render)
  ```
  Строка `kotlin/` таблицы «Каталоги»:
  ```
  | `kotlin/` | проект Gradle: генератор `generator/` (JVM), модели `models/` и интерфейс отрисовки `renderers/` (KMP: Android и desktop); код моделей и интерфейса генерируется при сборке в `build/` своего модуля и в git не хранится; там же — спеки `desktopTest`: образцов в `models`, `Render` в `renderers` | `contracts/`, `schemas/`, имена ролей `themes/default/*.values.json` |
  ```
  Строка `kotlin/gradlew -p kotlin build` таблицы «Скрипты»:
  ```
  | `kotlin/gradlew -p kotlin build` | собирает генератор, генерирует из `contracts/` модели (`:models:generateModels`) и интерфейс отрисовки (`:renderers:generateRenderers`), компилирует их для Android и desktop и проверяет |
  ```
  В «Правилах» — «Имена ролей нужны только спеке образцов» → «Имена ролей нужны только спекам на образцах: спеке образцов в `models` и спеке `Render` в `renderers`»; новый пункт в конце:
  ```
  - Спека `Render` в `kotlin/renderers` генерируется по образцам `contracts/components/*/samples/`. Модель образца читает `readSample`, композицию даёт `composeOnce` — рукописные функции `renderers/src/desktopTest` с комментарием «Исключение KT-TEST-6». Это отступление от KT-TEST-6 банка: в KotestKit нет разбора ресурса в значение вне проверок формата, а `@Composable` вызывается только в композиции. `mockk` не подменяет `@Composable`-функции, поэтому спека мокает сгенерированный мост `ComponentRenderCalls`, а не `ComponentRenderers` (KT-KIT-3).
  ```
- [ ] 3. Правка `docs/project/contracts/format.md` — в «Типах в коде» после блока `TextInteraction` (перед «Именованный тип становится обёрткой…»):
  ````
  Базовая модель получает интерфейс отрисовки `<База>Renderers` в модуле `renderers` (Compose Multiplatform):
  `@Composable`-функция на каждую реализацию библиотеки и `Other` для реализаций продукта. Выбор функции по классу модели
  — расширение `Render`, его нельзя переопределить. Значений по умолчанию у параметров нет: не компилируется ни
  забытый `modifier` или обработчик, ни реализация библиотеки без функции нового компонента.

  ```kotlin
  interface ComponentRenderers {
      @Composable
      fun Text(component: Text, modifier: Modifier, interactionConsumer: (Interaction) -> Unit)

      @Composable
      fun Other(component: Component, modifier: Modifier, interactionConsumer: (Interaction) -> Unit)
  }

  @Composable
  fun ComponentRenderers.Render(component: Component, modifier: Modifier, interactionConsumer: (Interaction) -> Unit) {
      when (component) {
          is Text -> Text(component, modifier, interactionConsumer)
          else -> Other(component, modifier, interactionConsumer)
      }
  }
  ```
  ````
- [ ] 4. Коммит «Документация: модуль renderers и интерфейс отрисовки»

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: `ComponentRenderersSpec` зелёная, `renderers` собран под Android и десктоп
- [ ] Крайние случаи обработаны: компонент продукта — `Other`; базовая модель без реализаций — мост с `Other`
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам
- [ ] Документация: `docs/project/architecture/README.md`, `docs/project/contracts/format.md` — обновлены

## Открыто
- Нет.

## После завершения
- Ручная проверка — в #356: реализация `ComponentRenderers` в библиотеке без функции одного компонента не компилируется (`is not abstract and does not implement abstract member`); правило Kotlin, в этой задаче отдельно не проверяется (груминг, «тестирование (3)»).
- Комментарий в #356: обработчик называется `interactionConsumer` (KT-NAME-11), а не `onInteraction`; `TODO()` у `notReleased` противоречит KT-DOC-6 банка.
