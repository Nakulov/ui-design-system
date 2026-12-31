# Сгенерированный код Kotlin соответствует кодстайлу стандарта

**Цель:** генератор выпускает код Kotlin по кодстайлу `engineering-standards`, а detekt проверяет этот код наравне с рукописным.
**Архитектура:** содержание вывода (имена, порядок полей, раскладка типов, константы) задают эмиттеры, вид — новый шаг `formatting`: ktlint по `.editorconfig` репозитория перед записью файлов. Исключение сгенерированного кода из detekt снимается в `models` и `renderers`.
**Стек:** Kotlin 2.4.21, KotlinPoet 2.5.0, ktlint 1.8.0, detekt (`standards.kotlin` 2.0.0), Kotest + KotestKit 2.3.1, mockk, Compose Multiplatform 1.13.0, Gradle 9.8.2.

---

## Ограничения
- Не трогать: `contracts/`, `schemas/`, формат JSON — меняется только код Kotlin, ключи JSON прежние.
- Не трогать: `.editorconfig` — копия из стандарта; порог KT-FMT-10 и правило KT-FMT-3 задаёт генератор.
- Эталоны `kotlin/models/api/` и `kotlin/renderers/api/` пишет только `updateKotlinAbi`, руками не править.
- Пороги покрытия не снижать: generator 98, models 100, renderers 100.
- `Render`, `clip` и `snapToItem` не переименовывать — задачи #502 и #503.
- Отступление: `KT-NAME-6` — `@Composable`-функция без результата называется в `PascalCase`: так требуют правила API Compose — согласовано: журнал груминга, 2026-12-30.
- Отступление: `KT-TEST-2`, `KT-TEST-3`, `KT-TEST-5` — тестовые роли сгенерированной спеки отрисовки лежат в `val json` объекта `SampleJson`, а не в функции `make…` файла данных спеки; только для сгенерированного `SampleJson.kt`. Функция со всеми ролями цвета длиннее 40 строк (KT-FUN-7), вторая регистрация той же шкалы — ошибка, список через spread запрещает `SpreadOperator` — согласовано: в плане, 2026-12-30.
- `updateKotlinAbi` и `build` — двумя отдельными командами: одним вызовом Gradle они падают (проверено на копии).

## Обзор
- Что реализуется: явный `public` в моделях; порядок полей и префикс `is`; типы вариантов рядом с интерфейсом; форматирование вывода ktlint; константы границ, перенос длинных описаний; короткий `Render`; короткая спека отрисовки; detekt по сгенерированному коду.
- Какую проблему решает, что даёт: без исключения `build/` detekt даёт 789 находок, а часть нарушений не видит совсем. После задачи нарушение в выводе генератора роняет `kotlin build`.
- Как встраивается: `Generator` перед записью передаёт файлы в `KotlinFormatter`; путь к `.editorconfig` — аргумент `--editorconfig` задач `generateModels` и `generateRenderers`.
- Критерии цели:
  - detekt проверяет сгенерированный код в `:models:check` и `:renderers:check` без исключений и без находок;
  - сверка вывода с правилами, которые detekt не ловит (KT-FMT-2, KT-FMT-3, KT-FMT-10, KT-FMT-11, KT-NAME-7, KT-CLASS-7, KT-CLASS-9), нарушений не находит;
  - объявление без `public` в `models` и `renderers` не компилируется;
  - JSON моделей не изменился: спека образцов зелёная без правок в `contracts/`.

## Контекст
- Задействованные файлы:
  - `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/Generator.kt` — чтение → связывание → вывод; здесь появляется шаг форматирования
  - `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/` — эмиттеры KotlinPoet, по классу на конструкцию
  - `kotlin/models/build.gradle.kts`, `kotlin/renderers/build.gradle.kts` — запуск генератора и исключение вывода из detekt
  - `docs/project/contracts/format.md` — «Типы в коде»: что получается в Kotlin из контракта
- Паттерны: ожидаемый вывод эмиттера — текст файла в `…SpecData.kt`; спека — `withGivens` + `shouldReturnTest`; граница с внешним миром (`GeneratorFiles`) — интерфейс, в `GeneratorSpec` он мокается. `KotlinFormatter` повторяет этот паттерн.
- Зависимости: новые — `ktlint-rule-engine`, `ktlint-ruleset-standard`, `slf4j-nop`, только у `generator`: он не публикуется.

## Структура файлов
Карта пакетов `kotlin/generator` (новое):
- `io.github.nakulov.uidesign.generator.formatting` — стиль сгенерированного текста
- Источник структуры: `COM-PKG` — в `docs/project/architecture/README.md` пакеты генератора не описаны

Ниже `generator/` = `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/`, `generator-test/` = `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/`, `runtime/` = `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/`, `models-test/` = `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/`.

Явный API (PR 1):
- Изменить: 19 файлов `runtime/**` — `public` у объявлений; `kotlin/models/build.gradle.kts:80` — `explicitApi()`

Поля модели (PR 2):
- Изменить: `generator/emitting/FieldCode.kt:21` — порядок и имена полей; вход: `getName(field: Field): String`
- Изменить: `generator/emitting/KotlinNames.kt:58` — `toFieldName(name: String, kind: String?): String`
- Изменить: `generator/emitting/InteractionEmitter.kt:33`, `generator/emitting/ValueCode.kt:52`, `generator/emitting/SerializerEmitter.kt:24` — имя поля в коде; `generator/emitting/KotlinOutput.kt` — `FieldCode` для сериализаторов
- Изменить: `generator-test/emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt`, `ValueCodeSpec.kt`, `ValueCodeSpecData.kt`; `models-test/components/pressable/PressableSpecData.kt:72`
- Изменить: `docs/project/contracts/format.md:253`, `:314`; эталоны `kotlin/models/api/{android,desktop}/models.api`

Типы рядом с интерфейсом (PR 3):
- Изменить: `generator/linking/Name.kt` — `getVariantTypeName(variant: String): Name`; `generator/linking/ValueLinker.kt:208`
- Изменить: `generator/emitting/`: `KotlinNames.kt`, `KotlinOutput.kt`, `OpenEmitter.kt`, `RegistrationEmitter.kt`, `RoleEmitter.kt`, `UnionEmitter.kt`
- Изменить: `generator-test/emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt`, `generator-test/linking/ValueLinkerSpecData.kt`
- Изменить: `models-test/`: `BannerEvent.kt`, `UiDesignJsonSpecData.kt`, `foundation/color/ColorRoleSpec.kt`
- Изменить: `docs/project/contracts/format.md`; эталоны `kotlin/models/api/{android,desktop}/models.api`

Форматирование вывода (PR 4):
- Создать: `generator/formatting/KotlinFormatter.kt` — граница форматирования; вход: `format(files: List<TextFile>): List<TextFile>`
- Создать: `generator/formatting/KtlintFormatter.kt` — форматирование движком ktlint; вход: `KtlintFormatter(editorConfig: Path)`
- Создать: `generator/formatting/BlankFirstLineRule.kt` — правило ktlint для KT-FMT-3
- Создать: `generator-test/formatting/KtlintFormatterSpec.kt`, `KtlintFormatterSpecData.kt` — форматирование на настоящем `.editorconfig`
- Изменить: `generator/Generator.kt`, `generator/Main.kt`, `generator/launch/ArgumentReader.kt`, `generator/launch/GeneratorArguments.kt` — аргумент `--editorconfig` и шаг форматирования
- Изменить: `generator/emitting/ValueCode.kt` — аргументы столбиком
- Изменить: `generator-test/GeneratorSpec.kt`, `GeneratorSpecData.kt`, `launch/ArgumentReaderSpecData.kt`, `emitting/ValueCodeSpec.kt`, `emitting/ValueCodeSpecData.kt`
- Изменить: `kotlin/gradle/libs.versions.toml`, `kotlin/{generator,models,renderers}/build.gradle.kts`, `docs/project/architecture/README.md`

Модели проходят detekt (PR 5):
- Создать: `kotlin/detekt-project.yml` — настройки detekt проекта поверх стандарта
- Создать: `generator/emitting/BoundKind.kt` — вид границы числа; `BoundLimit.kt` — граница одного поля
- Создать: `generator/emitting/BoundCode.kt` — код границ; вход: `getChecks(field, owner)`, `getConstants(fields, owner)`
- Изменить: `generator/emitting/`: `DocumentationAnnotations.kt`, `KotlinNames.kt`, `KotlinOutput.kt`, `NamedEmitter.kt`, `RegistrationEmitter.kt`, `RequireCode.kt`, `SampleRoles.kt`, `SerializerEmitter.kt`, `UnionEmitter.kt`
- Изменить: `generator-test/emitting/`: `KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt`, `RequireCodeSpec.kt`, `RequireCodeSpecData.kt`, `SamplesSpecOutputSpecData.kt`
- Изменить: `kotlin/models/build.gradle.kts`, `docs/project/contracts/format.md`

Отрисовка проходит detekt (PR 6):
- Создать: `generator/emitting/RenderEmitter.kt` — функция `Render`; вход: `getContext(base)`, `getFunctions(base, implementations)`
- Изменить: `generator/emitting/`: `KotlinNames.kt`, `RenderCallsEmitter.kt`, `RenderersEmitter.kt`, `RenderersOutput.kt`, `RenderersSpecOutput.kt`, `SampleRoles.kt`
- Изменить: `generator-test/GeneratorSpecData.kt`, `generator-test/emitting/RenderersOutputSpecData.kt`, `RenderersSpecOutputSpecData.kt`
- Изменить: `kotlin/detekt-project.yml`, `kotlin/renderers/build.gradle.kts`, `docs/project/architecture/README.md`, `docs/project/contracts/format.md`
- Изменить: `.github/workflows/check.yml:38`, `docs/project/README.md:48` — `.editorconfig` как вход сборки Kotlin

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — Б, ktlint в генераторе.
- Подход и архитектура: форматирование — отдельный шаг `Generator` перед записью, а не часть `KotlinFiles.toTextFile`: тот создаётся в четырёх классах вывода, а спеки эмиттеров остаются про содержание.
- Решения:
  - необязательные поля — в конце, внутри групп порядок контракта (KT-CLASS-7) — генератор сортирует, контракты не меняются;
  - `is` у булевых полей добавляет генератор (KT-NAME-7) — ключ JSON остаётся именем из контракта;
  - `Event.Click` → `EventClick`, `ColorRole.Custom` → `ColorRoleCustom` (KT-CLASS-9) — решено при плане, 2026-12-30;
  - граница числа, кроме −1, 0, 1 и 2, — `private const val` над классом (KT-CLASS-3);
  - `Render` вызывает приватную функцию на реализацию, общие аргументы — в `ComponentRenderContext`: иначе функция растёт на шесть строк с каждым компонентом (KT-FUN-7);
  - спека отрисовки — один `withGivens`, случай — одна строка (KT-CLASS-10);
  - изменено при плане: шесть PR вместо пяти — обязательный `public` не помещается в лимит вместе с порядком полей;
  - изменено при плане: тестовые роли спеки отрисовки — объект `SampleJson` в `SampleJson.kt`, а не `ComponentRenderersSpecData.kt`: причина — в «Отступлении» выше;
  - изменено при плане: `.editorconfig` входит в фильтр путей CI — иначе PR, который меняет только его, меняет вывод генератора без сборки.
- Как вписывается в систему: команды сборки прежние; генерация дольше примерно на 3 с.
- Обратная совместимость: JSON — нужна и сохраняется; API Kotlin — не нужна: версия до `1.0.0`, ломающие PR 2 и PR 3 выходят выпуском `0.3.0`.
- Запасной: А, генератор сам пишет по стилю — переходим, если ktlint меняет смысл вывода или ломает сборку при обновлении.
- Отклонено: А, свой форматтер — KotlinPoet не умеет пустую строку в начале тела класса, пришлось бы писать мини-форматтер. Переименовать булевы поля в контрактах — ломает JSON, ≈ 40 файлов.

## Технические детали
- Весь код плана собран на копии репозитория от `dfd52e1`: `kotlin build` зелёный после каждого из PR 2–6. Правки по ревью плана собраны на состоянии PR 2 (имя поля в `SerializerEmitter`, новые случаи спек) и на итоговом (все), `kotlin build` зелёный; PR 3–5 с переносом звеньев отдельно не пересобирались. PR 1 отдельно собран только на прежней базе; промежуточные коммиты внутри PR 4–6 в этой разбивке отдельно не собирались: упал — разобраться до следующего шага.
- Код изменений — диффом: строки `-` заменить строками `+`, остальные строки — контекст для поиска места. Номера строк — на начало своего блока PR.
- Поток: `Main` создаёт `KtlintFormatter` → `Generator` собирает вывод и спеки → форматируются оба → только потом запись. Сбой форматирования прежний вывод не портит.
- `KtlintFormatter` делает два прохода: сначала только `standard:indent`, потом всё. KotlinPoet сдвигает инициализатор свойства глубже, и за один проход ktlint переносит аргументы строки, которая после правки отступа помещается.
- Ошибки: нет файла `.editorconfig` — исключение при создании `KtlintFormatter` (сам ktlint молча берёт свои настройки); нет аргумента `--editorconfig` — подсказка и код 1, как у остальных аргументов; неразобранный код — исключение с путём файла и причиной; неисправимое ktlint генерацию не роняет, его ловит detekt.
- `class-signature` в форматтере выключен: параметры конструктора столбиком пишет KotlinPoet, а у спек правило переносит супертип.
- Булев вариант `oneOf` (`"type": "boolean"`) даёт поле `isValue` в классе и в сериализаторе. Шкала с `valueType: boolean` не поддерживается: шкала из `true` и `false` не имеет смысла, таких контрактов нет, а вывод с ней не скомпилируется — ошибка видна сразу.
- Разбивка описания считает символы исходного текста: описание с `$` или кавычками после экранирования длиннее. Перебор поймает detekt — тогда уменьшить длину части в `DESCRIPTION_PART`.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: видимость API моделей объявлена явно
  - [x] Задача 1: явный `public` в `models`
  - [x] Приёмка
- PR 2: поля моделей названы и упорядочены по кодстайлу
  - [x] Задача 2: необязательные поля — в конце
  - [x] Задача 3: префикс `is` у булевых полей
  - [x] Приёмка
- PR 3: вложенных типов у открытых интерфейсов нет
  - [x] Задача 4: типы вариантов — рядом с интерфейсом
  - [x] Приёмка
- PR 4: вывод генератора отформатирован по `.editorconfig`
  - [x] Задача 5: шаг форматирования ktlint
  - [ ] Задача 6: аргументы значений — столбиком
  - [ ] Приёмка
- PR 5: сгенерированные модели проверяет detekt
  - [ ] Задача 7: границы чисел — константами
  - [ ] Задача 8: описания и `@Release` помещаются в строку
  - [ ] Задача 9: перенос звеньев и аргументов
  - [ ] Задача 10: detekt по коду `models`
  - [ ] Приёмка
- PR 6: сгенерированную отрисовку проверяет detekt
  - [ ] Задача 11: `Render` — ветка в одну строку
  - [ ] Задача 12: спека отрисовки — один `withGivens`
  - [ ] Задача 13: detekt и явный `public` в `renderers`
  - [ ] Задача 14: CI собирает Kotlin при правке `.editorconfig`
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Выпуск `0.3.0` — «Публикация» в `docs/project/architecture/README.md`.

## PR 1: видимость API моделей объявлена явно
**Объём:** 19 файлов `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/**` — `public`; `kotlin/models/build.gradle.kts` — режим `explicitApi()`; ≈ 20 файлов

### Задача 1: явный `public` в `models`
- Изменить: `kotlin/models/build.gradle.kts:80` — `explicitApi()`
- Изменить: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/`: `ColorValue.kt`, `ColorValueSerializer.kt`, `Interaction.kt`, `JsonPayload.kt`, `JsonPayloadSerializer.kt`, `Payload.kt`, `PayloadSerializer.kt`, `Role.kt`
- Изменить: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/documentation/`: `Documentation.kt`, `Platform.kt`, `Release.kt`, `ReleaseStatus.kt`
- Изменить: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/json/`: `BaseSerializer.kt`, `CustomRole.kt`, `OneOfSerializer.kt`, `OneOfVariant.kt`, `RoleSerializer.kt`, `UiDesignJsonBuilder.kt`, `UniqueVariantsSerializer.kt`

Тест: не применим — поведение не меняется, модификаторы проверяет компилятор.

- [x] 1. Включить режим в `kotlin/models/build.gradle.kts`
  ```diff
   kotlin {
  +    // Видимость API библиотеки — явная: объявление без `public` не компилируется и не попадает в API случайно.
  +    explicitApi()
       // Эталон публичного API — api/<цель>/models.api в git: изменение API видно в диффе PR, а checkKotlinAbi в check
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :models:compileKotlinDesktop` — падает: `Visibility must be specified in explicit API mode`
- [x] 3. Дописать `public` в `runtime/`

  `ColorValue.kt`
  ```diff
  -value class ColorValue(
  +public value class ColorValue(
       @get:ValueClassGetter
  -    val argb: Long,
  +    public val argb: Long,
   ) {
  ```
  ```diff
  -    constructor(hex: String) : this(argb = parseArgb(hex))
  +    public constructor(hex: String) : this(argb = parseArgb(hex))
  ```
  ```diff
  -    fun toHex(): String {
  +    public fun toHex(): String {
  ```
  `ColorValueSerializer.kt`
  ```diff
  -object ColorValueSerializer : KSerializer<ColorValue> {
  +public object ColorValueSerializer : KSerializer<ColorValue> {
  ```
  `Interaction.kt`
  ```diff
  -interface Interaction {
  -    val event: Event
  +public interface Interaction {
  +
  +    public val event: Event
   }
  ```
  `JsonPayload.kt`
  ```diff
  -data class JsonPayload(
  -    val json: JsonElement,
  +public data class JsonPayload(
  +    public val json: JsonElement,
   ) : Payload {
  ```
  `JsonPayloadSerializer.kt`
  ```diff
  -object JsonPayloadSerializer : KSerializer<JsonPayload> {
  +public object JsonPayloadSerializer : KSerializer<JsonPayload> {
  ```
  `Payload.kt`
  ```diff
  -interface Payload
  +public interface Payload
  ```
  `PayloadSerializer.kt`
  ```diff
  -object PayloadSerializer : KSerializer<Payload> {
  +public object PayloadSerializer : KSerializer<Payload> {
  ```
  `Role.kt`
  ```diff
  -interface Role {
  +public interface Role {

       /** Имя роли в JSON; `custom` занято величиной вне ролей. */
  -    val name: String
  +    public val name: String
   }
  ```
- [x] 4. Дописать `public` в `runtime/documentation/`

  `Documentation.kt`
  ```diff
  -annotation class Documentation(
  -    val description: String,
  -    val behavior: String = "",
  +public annotation class Documentation(
  +    public val description: String,
  +    public val behavior: String = "",
   )
  ```
  `Platform.kt`
  ```diff
  -enum class Platform {
  +public enum class Platform {
  ```
  `Release.kt`
  ```diff
  -annotation class Release(
  -    val platform: Platform,
  -    val status: ReleaseStatus,
  -    val version: String = "",
  +public annotation class Release(
  +    public val platform: Platform,
  +    public val status: ReleaseStatus,
  +    public val version: String = "",
   )
  ```
  `ReleaseStatus.kt`
  ```diff
  -enum class ReleaseStatus {
  +public enum class ReleaseStatus {
  ```
- [x] 5. Дописать `public` в `runtime/json/`

  `BaseSerializer.kt`
  ```diff
  -open class BaseSerializer<B : Any>(
  +public open class BaseSerializer<B : Any>(
  ```
  `CustomRole.kt`
  ```diff
  -class CustomRole<R : Role, I>(
  +public class CustomRole<R : Role, I>(
  ```
  ```diff
  -    companion object {
  +    public companion object {

  -        const val NAME = "custom"
  +        public const val NAME: String = "custom"
       }
  ```
  `OneOfSerializer.kt`
  ```diff
  -open class OneOfSerializer<T : Any>(
  +public open class OneOfSerializer<T : Any>(
  ```
  `OneOfVariant.kt`
  ```diff
  -sealed class OneOfVariant<T : Any>(
  -    val name: String,
  +public sealed class OneOfVariant<T : Any>(
  +    public val name: String,
   ) {
  ```
  ```diff
  -    class Empty<T : Any>(
  +    public class Empty<T : Any>(
  ```
  ```diff
  -    class Data<T : Any, V : T>(
  +    public class Data<T : Any, V : T>(
  ```
  ```diff
  -    class Value<T : Any, V : T, I>(
  +    public class Value<T : Any, V : T, I>(
  ```
  `RoleSerializer.kt`
  ```diff
  -open class RoleSerializer<R : Role>(
  +public open class RoleSerializer<R : Role>(
  ```
  `UiDesignJsonBuilder.kt`
  ```diff
  -class UiDesignJsonBuilder internal constructor() {
  +public class UiDesignJsonBuilder internal constructor() {
  ```
  ```diff
  -    fun <B : Any, T : B> implementation(
  +    public fun <B : Any, T : B> implementation(
  ```
  ```diff
  -    fun <R : Role> roles(
  +    public fun <R : Role> roles(
  ```
  ```diff
  -    inline fun <reified P : Payload> payload() {
  +    public inline fun <reified P : Payload> payload() {
  ```
  ```diff
  -    fun <P : Payload> payload(type: KClass<P>, serializer: KSerializer<P>) {
  +    public fun <P : Payload> payload(type: KClass<P>, serializer: KSerializer<P>) {
  ```
  ```diff
  -    fun serializersModule(moduleConsumer: SerializersModuleBuilder.() -> Unit) {
  +    public fun serializersModule(moduleConsumer: SerializersModuleBuilder.() -> Unit) {
  ```
  `UniqueVariantsSerializer.kt`
  ```diff
  -class UniqueVariantsSerializer<T : Any>(
  +public class UniqueVariantsSerializer<T : Any>(
  ```
- [x] 6. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` ничего не выводит: API не изменился
- [x] 7. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 8. Коммит

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: в `kotlin/models` объявление без модификатора видимости не компилируется (шаг 2)
- [x] Крайние случаи: эталоны ABI в диффе PR отсутствуют

## PR 2: поля моделей названы и упорядочены по кодстайлу
**Объём:** `FieldCode`, `KotlinNames`, `InteractionEmitter`, `ValueCode`, `SerializerEmitter`, `KotlinOutput` — порядок и имена; их спеки; `format.md` — правило; `PressableSpecData.kt` — новое имя поля; эталоны ABI; ≈ 14 файлов

### Задача 2: необязательные поля — в конце
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/FieldCode.kt:47` — сортировка полей
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/KotlinOutputSpecData.kt:255` — ожидаемый порядок `Box`
- Изменить: `docs/project/contracts/format.md:254` — правило порядка
- Изменить: `kotlin/models/api/android/models.api`, `kotlin/models/api/desktop/models.api` — командой `updateKotlinAbi`

- [x] 1. Падающий тест: `id` реализации базовой модели стоит после обязательных полей — `KotlinOutputSpecData.kt`, `BOX_TEXT`
  ```diff
   public data class Box(
  -    @SerialName("id")
  -    override val id: ComponentId? = null,
       @SerialName("width")
       public val width: Int,
       @SerialName("enabled")
       public val enabled: Boolean = true,
  +    @SerialName("id")
  +    override val id: ComponentId? = null,
   ) : Component {
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — падает «вывод: реализация базовой модели», `AssertionFailedError`: `id` стоит первым
- [x] 3. Минимальный код: сортировка в `FieldCode.makeWithFields`
  ```diff
  +    // Необязательные поля — в конце (KT-CLASS-7), внутри групп — порядок контракта: `sortedBy` его сохраняет.
       // Границы — в теле первичного конструктора (`init`): объект с нарушением не создаётся.
       fun makeWithFields(
  ```
  ```diff
           val constructor = FunSpec.constructorBuilder()
               .addCode(requires)
  -        fields.forEach { field ->
  -            constructor.addParameter(getParameter(field))
  -            builder.addProperty(getProperty(field))
  -        }
  +        fields.sortedBy { field -> !field.isRequired }
  +            .forEach { field ->
  +                constructor.addParameter(getParameter(field))
  +                builder.addProperty(getProperty(field))
  +            }
           return builder.primaryConstructor(constructor.build())
  ```
- [x] 4. Документация: `docs/project/contracts/format.md`, «Свойства»
  ```diff
   Свойства задаются полем `properties` — упорядоченным массивом объектов. Порядок свойств значим: он может использоваться
  -генераторами, например, для порядка параметров конструктора.
  +генераторами, например, для порядка параметров конструктора. В Kotlin необязательные свойства идут после обязательных
  +(KT-CLASS-7 стандарта), внутри групп — порядок контракта.
  ```
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — `BUILD SUCCESSFUL`
- [x] 6. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; в `kotlin/models/api/` поменялся порядок параметров конструкторов, `copy` и `componentN`, `kotlin/renderers/api/` не изменился
- [x] 7. Запустить `kotlin/gradlew -p kotlin :generator:check :models:check` — `BUILD SUCCESSFUL`
- [x] 8. Коммит — тест, код, документация и эталоны вместе

### Задача 3: префикс `is` у булевых полей
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `KotlinNames.kt:27`, `:58` — `toFieldName`; `FieldCode.kt:21` — `getName`; `InteractionEmitter.kt:33`, `ValueCode.kt:52`, `SerializerEmitter.kt:24` — имя поля в коде; `KotlinOutput.kt` — `FieldCode` для сериализаторов
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt:258`, `ValueCodeSpec.kt:59`, `ValueCodeSpecData.kt:14`
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/components/pressable/PressableSpecData.kt:72` — `isEnabled`
- Изменить: `docs/project/contracts/format.md:257`, `:314`; эталоны `kotlin/models/api/{android,desktop}/models.api` — командой

- [x] 1. Падающий тест: булево поле класса, соседнее поле по умолчанию, булев вариант и булев аргумент значения — с `is`

  `KotlinOutputSpecData.kt`, `BOX_TEXT`
  ```diff
       @SerialName("enabled")
  -    public val enabled: Boolean = true,
  +    public val isEnabled: Boolean = true,
  ```
  `KotlinOutputSpec.kt`, перед случаем «объект без полей»
  ```diff
  +        case(
  +            arg1 = "булево поле по умолчанию равно соседнему — имя соседнего с is",
  +            arg2 = listOf(makeSlotDeclaration()),
  +            arg3 = listOf(makeEntryFile(), makeSlotFile()),
  +        ),
  +        case(
  +            arg1 = "булев вариант-значение — isValue в классе и в сериализаторе",
  +            arg2 = listOf(makeToggleDeclaration()),
  +            arg3 = listOf(
  +                makeEntryFile(),
  +                makeToggleFile(),
  +                makeToggleSerializerFile(),
  +            ),
  +        ),
           case(
               arg1 = "объект без полей",
  ```
  `KotlinOutputSpecData.kt`, перед `SIZE_TEXT`
  ```kotlin
  const val SLOT_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.slot

  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @Serializable
  public data class Slot(
      @SerialName("enabled")
      public val isEnabled: Boolean,
      @SerialName("focused")
      public val isFocused: Boolean = isEnabled,
  )
  """
  const val TOGGLE_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.toggle

  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @Serializable(with = ToggleSerializer::class)
  public sealed interface Toggle {
      public data class Fixed(
          @SerialName("value")
          public val isValue: Boolean,
      ) : Toggle
  }
  """
  const val TOGGLE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.toggle

  import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
  import io.github.nakulov.uidesign.runtime.json.OneOfVariant
  import kotlinx.serialization.serializer

  public object ToggleSerializer : OneOfSerializer<Toggle>(
      serialName = "core/toggle/Toggle",
      variants = listOf(
          OneOfVariant.Value(
              name = "fixed",
              type = Toggle.Fixed::class,
              serializer = serializer<Boolean>(),
              variantFunction = { value -> Toggle.Fixed(isValue = value) },
              valueFunction = { variant -> variant.isValue },
          ),
      ),
  )
  """
  ```
  `KotlinOutputSpecData.kt`, перед `makeSizeDeclaration`
  ```kotlin
  internal fun makeSlotDeclaration(): Declaration {
      val boolean = TypeUse.Primitive(kind = Constructs.BOOLEAN)
      val enabled = Field(
          name = "enabled",
          type = boolean,
          isRequired = true,
      )
      return Declaration.ObjectType(
          name = Name(entity = "core/slot", simple = "Slot"),
          fields = listOf(enabled, enabled.copy(name = "focused", defaultsTo = enabled.name)),
      )
  }

  internal fun makeSlotFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/core/slot/Slot.kt", text = SLOT_TEXT)
  }

  internal fun makeToggleDeclaration(): Declaration {
      val value = Field(
          name = Constructs.VALUE,
          type = TypeUse.Primitive(kind = Constructs.BOOLEAN),
          isRequired = true,
      )
      val fixed = Variant.Data(
          name = SIZE_FIXED_VARIANT,
          fields = listOf(value),
          isValue = true,
      )
      return Declaration.UnionType(name = Name(entity = "core/toggle", simple = "Toggle"), variants = listOf(fixed))
  }

  internal fun makeToggleFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/core/toggle/Toggle.kt", text = TOGGLE_TEXT)
  }

  internal fun makeToggleSerializerFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/core/toggle/ToggleSerializer.kt", text = TOGGLE_SERIALIZER_TEXT)
  }
  ```
  `ValueCodeSpec.kt`, перед случаем «вариант без переданных полей»
  ```diff
  +        case(
  +            arg1 = "вариант с булевым полем — имя с is",
  +            arg2 = makeClippedValue(),
  +            arg3 = CLIPPED_CODE,
  +        ),
           case(
               arg1 = "вариант без переданных полей",
  ```
  `ValueCodeSpecData.kt`
  ```diff
   const val PLAIN_CODE = "io.github.nakulov.uidesign.core.appearance.Appearance.Plain()"
  +const val CLIPPED_CODE = "io.github.nakulov.uidesign.core.appearance.Appearance.Plain(isClip = true)"
  ```
  ```diff
   internal fun makePlainValue(): Value {
  +    return makeAppearanceValue(arguments = emptyList())
  +}
  +
  +internal fun makeClippedValue(): Value {
  +    return makeAppearanceValue(
  +        arguments = listOf("clip" to makeLiteral(Constructs.BOOLEAN, JsonPrimitive(value = true))),
  +    )
  +}
  +
  +private fun makeAppearanceValue(arguments: List<Pair<String, Value>>): Value {
       return Value.Construct(
           type = TypeUse.Declared(name = Name(entity = "core/appearance", simple = "Appearance"), variant = "plain"),
  -        arguments = emptyList(),
  +        arguments = arguments,
       )
   }
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*' --tests '*ValueCodeSpec*'` — падают четыре случая: «вывод: реализация базовой модели», «вывод: булево поле по умолчанию равно соседнему…», «вывод: булев вариант-значение…» и «вариант с булевым полем — имя с is», `AssertionFailedError`: имя без `is`
- [x] 3. Минимальный код: имя поля в коде

  `KotlinNames.kt`
  ```diff
   import io.github.nakulov.uidesign.generator.linking.Name
  +import io.github.nakulov.uidesign.generator.reading.Constructs
  ```
  ```diff
   private const val BEHAVIOR_SPEC_CLASS = "BehaviorSpec"
  +private const val BOOLEAN_PREFIX = "is"
  ```
  ```diff
           fun toCamel(name: String): String = name.replaceFirstChar { char -> char.lowercaseChar() }
  +
  +        // Булево поле — с `is` (KT-NAME-7): `enabled` → `isEnabled`; ключ JSON — имя из контракта.
  +        fun toFieldName(name: String, kind: String?): String = if (kind == Constructs.BOOLEAN) {
  +            "$BOOLEAN_PREFIX${toPascal(name)}"
  +        } else {
  +            name
  +        }
       }
  ```
  `FieldCode.kt`
  ```diff
   ) {

  +    // Имя поля в коде; в JSON — `field.name`.
  +    fun getName(field: Field): String = getName(field.name, field.type)
  +
       fun getParameter(field: Field): ParameterSpec {
  -        val builder = ParameterSpec.builder(field.name, types.getFieldType(field))
  +        val builder = ParameterSpec.builder(getName(field), types.getFieldType(field))
  ```
  ```diff
       fun getProperty(field: Field, isAbstract: Boolean = false): PropertySpec {
  -        val builder = PropertySpec.builder(field.name, types.getFieldType(field))
  +        val builder = PropertySpec.builder(getName(field), types.getFieldType(field))
  ```
  ```diff
           if (!isAbstract) {
  -            builder.initializer(KotlinNames.NAME_FORMAT, field.name)
  +            builder.initializer(KotlinNames.NAME_FORMAT, getName(field))
                   .addAnnotation(annotations.getSerialName(field.name))
  ```
  ```diff
  +    private fun getName(name: String, type: TypeUse): String =
  +        KotlinNames.toFieldName(name, (type as? TypeUse.Primitive)?.kind)
  +
       private fun getDefault(field: Field): CodeBlock? {
  ```
  ```diff
  -            defaultsTo != null -> CodeBlock.of(KotlinNames.NAME_FORMAT, defaultsTo)
  +            defaultsTo != null -> CodeBlock.of(KotlinNames.NAME_FORMAT, getName(defaultsTo, field.type))
  ```
  `InteractionEmitter.kt`
  ```diff
               constructor.addParameter(fields.getParameter(field))
  -            val property = PropertySpec.builder(field.name, types.getFieldType(field))
  -                .initializer(KotlinNames.NAME_FORMAT, field.name)
  +            val name = fields.getName(field)
  +            val property = PropertySpec.builder(name, types.getFieldType(field))
  +                .initializer(KotlinNames.NAME_FORMAT, name)
  ```
  `ValueCode.kt`, `getArgument`
  ```diff
           KotlinNames.ARGUMENT_FORMAT,
  -        name,
  +        KotlinNames.toFieldName(name, (argument as? Value.Literal)?.kind),
           getCode(argument),
  ```
  `SerializerEmitter.kt`
  ```diff
  -    "variantFunction·=·{·value·->·%T(value·=·value)·},\nvalueFunction·=·{·variant·->·variant.value·},\n⇤)"
  +    "variantFunction·=·{·value·->·%T(%L·=·value)·},\nvalueFunction·=·{·variant·->·variant.%L·},\n⇤)"
  ```
  ```diff
       private val types: TypeNames,
  +    private val fields: FieldCode,
   ) {
  ```
  ```diff
               is Variant.Data -> if (variant.isValue) {
  -                CodeBlock.of(
  -                    VALUE_FORMAT,
  -                    oneOfVariant,
  -                    variant.name,
  -                    type,
  -                    KotlinNames.SERIALIZER,
  -                    types.getTypeName(
  -                        variant.fields.single()
  -                            .type,
  -                    ),
  -                    type,
  -                )
  +                getValue(
  +                    oneOfVariant,
  +                    type,
  +                    variant,
  +                )
               } else {
  ```
  В конец класса:
  ```kotlin
      // Имя поля — то же, что в классе варианта: у `boolean` это `isValue`.
      private fun getValue(
          oneOfVariant: ClassName,
          type: ClassName,
          variant: Variant.Data,
      ): CodeBlock {
          val field = variant.fields
              .single()
          val name = fields.getName(field)
          return CodeBlock.of(
              VALUE_FORMAT,
              oneOfVariant,
              variant.name,
              type,
              KotlinNames.SERIALIZER,
              types.getTypeName(field.type),
              type,
              name,
              name,
          )
      }
  ```
  `KotlinOutput.kt`
  ```diff
  -    private val serializers = SerializerEmitter(names, types)
  +    private val serializers = SerializerEmitter(
  +        names,
  +        types,
  +        fields,
  +    )
  ```
- [x] 4. Использование: `PressableSpecData.kt:72`
  ```diff
           events = null,
  -        enabled = true,
  +        isEnabled = true,
           states = makeStates(leaf),
  ```
- [x] 5. Документация: `docs/project/contracts/format.md`

  «Свойства», после абзаца о порядке
  ```diff
   (KT-CLASS-7 стандарта), внутри групп — порядок контракта.
  +
  +Имя свойства типа `boolean` в контракте — без префикса: `enabled`. В Kotlin генератор добавляет `is` (KT-NAME-7
  +стандарта): `@SerialName("enabled") val isEnabled: Boolean`; ключ JSON — имя из контракта.
  ```
  «Значения по умолчанию», пункт 7
  ```diff
  -7. В коде платформ свойство со значением по умолчанию не nullable: `val enabled: Boolean = true`,
  +7. В коде платформ свойство со значением по умолчанию не nullable: `val isEnabled: Boolean = true`,
  ```
- [x] 6. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*' --tests '*ValueCodeSpec*'` — `BUILD SUCCESSFUL`
- [x] 7. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; в `kotlin/models/api/` геттеры `getEnabled` стали `isEnabled`, `kotlin/renderers/api/` не изменился
- [x] 8. Запустить `kotlin/gradlew -p kotlin :generator:check :models:check` — `BUILD SUCCESSFUL`
- [x] 9. Коммит — тест, код, документация и эталоны вместе

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: в `kotlin/models/build/generated/**/Pressable.kt` `appearance` стоит раньше `id`, поле — `isEnabled` с `@SerialName("enabled")`
- [x] Крайние случаи: `defaultsTo` на булево поле и булев вариант `oneOf` дают имя с `is` — случаи `KotlinOutputSpec` зелёные; спека образцов зелёная — JSON не изменился
- [x] Документация: `docs/project/contracts/format.md` — порядок и имена полей

## PR 3: вложенных типов у открытых интерфейсов нет
**Объём:** `Name.getVariantTypeName`, эмиттеры открытого `oneOf`, роли и набора, `ValueLinker`; их спеки; рукописные тесты `models`; `format.md`; эталоны ABI; ≈ 17 файлов

### Задача 4: типы вариантов — рядом с интерфейсом
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/linking/`: `Name.kt:5` — `getVariantTypeName`; `ValueLinker.kt:208` — тип значения `custom`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `KotlinNames.kt:46` — без `CUSTOM_CLASS`; `KotlinOutput.kt:112` — `getOuterTypes`; `OpenEmitter.kt`, `RoleEmitter.kt` — тип варианта отдельно; `RegistrationEmitter.kt:70`, `UnionEmitter.kt:26` — новые имена
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/`: `emitting/KotlinOutputSpec.kt`, `emitting/KotlinOutputSpecData.kt`, `linking/ValueLinkerSpecData.kt:193`
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/`: `BannerEvent.kt`, `UiDesignJsonSpecData.kt`, `foundation/color/ColorRoleSpec.kt`
- Изменить: `docs/project/contracts/format.md:650`, `:722`; эталоны `kotlin/models/api/{android,desktop}/models.api` — командой

- [x] 1. Падающий тест: файл на вариант открытого интерфейса и на `custom` роли

  `KotlinOutputSpec.kt`
  ```diff
                   makeTintFile(),
  +                makeTintCustomFile(),
                   makeTintRegistrationFile(),
  ```
  ```diff
  -            arg1 = "открытый oneOf — интерфейс с общими полями и интерфейсами вариантов, без сериализатора",
  +            arg1 = "открытый oneOf — интерфейс с общими полями и файл на интерфейс варианта, без сериализатора",
               arg2 = listOf(makeGestureDeclaration()),
  -            arg3 = listOf(makeEntryFile(), makeGestureFile()),
  +            arg3 = listOf(
  +                makeEntryFile(),
  +                makeGestureFile(),
  +                makeGestureHoldFile(),
  +                makeGestureTapFile(),
  +            ),
  ```
  ```diff
                   makeSignalFile(),
  +                makeSignalRoundFile(),
               ),
  ```
  `KotlinOutputSpecData.kt`
  ```diff
   public interface Gesture {
       public val payload: Payload
  +}
  +"""
  +const val GESTURE_TAP_TEXT = """// Сгенерировано из contracts/: не править.
  +package io.github.nakulov.uidesign.core.gesture

  -    public interface Tap : Gesture
  +public interface GestureTap : Gesture
  +"""
  +const val GESTURE_HOLD_TEXT = """// Сгенерировано из contracts/: не править.
  +package io.github.nakulov.uidesign.core.gesture

  -    public interface Hold : Gesture
  -}
  +public interface GestureHold : Gesture
   """
  ```
  ```diff
   import io.github.nakulov.uidesign.core.gesture.Gesture
  +import io.github.nakulov.uidesign.core.gesture.GestureTap
   import io.github.nakulov.uidesign.runtime.Payload
  ```
  ```diff
       ) : TileGesture,
  -        Gesture.Tap
  +        GestureTap
   }
  ```
  ```diff
   public interface Tint : Role {
       public val `value`: ColorValue
  +}
  +"""
  +const val TINT_CUSTOM_TEXT = """// Сгенерировано из contracts/: не править.
  +package io.github.nakulov.uidesign.foundation.color

  -    public data class Custom(
  -        override val `value`: ColorValue,
  -    ) : Tint {
  -        override val name: String = "custom"
  -    }
  +import io.github.nakulov.uidesign.runtime.ColorValue
  +
  +public data class TintCustom(
  +    override val `value`: ColorValue,
  +) : Tint {
  +    override val name: String = "custom"
   }
   """
  ```
  ```diff
   package io.github.nakulov.uidesign.core.shape

  +public interface Signal
  +"""
  +const val SIGNAL_ROUND_TEXT = """// Сгенерировано из contracts/: не править.
  +package io.github.nakulov.uidesign.core.shape
  +
   import io.github.nakulov.uidesign.runtime.documentation.Documentation

  -public interface Signal {
  -    @Documentation(description = "Без углов")
  -    public interface Round : Signal
  -}
  +@Documentation(description = "Без углов")
  +public interface SignalRound : Signal
   """
  ```
  ```diff
  -            roleFunction = { value -> Tint.Custom(value = value) },
  +            roleFunction = { value -> TintCustom(value = value) },
  ```
  ```diff
  +internal fun makeGestureTapFile(): TextFile {
  +    return TextFile(path = "io/github/nakulov/uidesign/core/gesture/GestureTap.kt", text = GESTURE_TAP_TEXT)
  +}
  +
  +internal fun makeGestureHoldFile(): TextFile {
  +    return TextFile(path = "io/github/nakulov/uidesign/core/gesture/GestureHold.kt", text = GESTURE_HOLD_TEXT)
  +}
  +
   internal fun makeTileGestureFile(): TextFile {
  ```
  ```diff
  +internal fun makeTintCustomFile(): TextFile {
  +    return TextFile(path = "io/github/nakulov/uidesign/foundation/color/TintCustom.kt", text = TINT_CUSTOM_TEXT)
  +}
  +
   internal fun makeBoxDeclaration(): Declaration {
  ```
  ```diff
  +internal fun makeSignalRoundFile(): TextFile {
  +    return TextFile(path = "io/github/nakulov/uidesign/core/shape/SignalRound.kt", text = SIGNAL_ROUND_TEXT)
  +}
  +
   internal fun makeEntryFile(): TextFile {
  ```
  `ValueLinkerSpecData.kt`, `makeTintValue`
  ```diff
  -        type = makeChoiceType(simple = TINT_TYPE, variant = Constructs.CUSTOM),
  +        type = makeChoiceType(simple = "TintCustom"),
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*' --tests '*ValueLinkerSpec*'` — падают 4 случая `KotlinOutputSpec` и 1 случай `ValueLinkerSpec`, `AssertionFailedError`: тип варианта вложен
- [x] 3. Минимальный код: имя варианта и типы рядом

  `Name.kt`
  ```diff
       val simple: String,
  -)
  +) {
  +
  +    companion object {
  +
  +        fun toPascal(name: String): String = name.replaceFirstChar { char -> char.uppercaseChar() }
  +    }
  +
  +    // Тип варианта открытого интерфейса — рядом с ним, а не внутри (KT-CLASS-9): `Event` и `click` — `EventClick`,
  +    // `ColorRole` и `custom` — `ColorRoleCustom`.
  +    fun getVariantTypeName(variant: String): Name = Name(entity = entity, simple = "$simple${toPascal(variant)}")
  +}
  ```
  `ValueLinker.kt`
  ```diff
  -        val type = TypeUse.Declared(name = index.getName(role), variant = Constructs.CUSTOM)
  +        val name = index.getName(role)
  +        val type = TypeUse.Declared(name = name.getVariantTypeName(Constructs.CUSTOM))
  ```
  `KotlinNames.kt`
  ```diff
           const val ENTRY = "UiDesignJson"
  -        const val CUSTOM_CLASS = "Custom"
           const val INTERACTION = "Interaction"
  ```
  ```diff
  -        fun toPascal(name: String): String = name.replaceFirstChar { char -> char.uppercaseChar() }
  +        fun toPascal(name: String): String = Name.toPascal(name)
  ```
  `KotlinOutput.kt`
  ```diff
  -    // Рядом с типом — его сериализатор формата; документация — только у типа, первой из аннотаций.
  +    // Рядом с типом — его сериализатор формата и типы открытого интерфейса; документация контракта — только у типа,
  +    // первой из аннотаций.
       private fun getTypes(declaration: Declaration): List<TypeSpec> {
           val builder = getType(declaration).toBuilder()
           builder.annotations
               .addAll(index = 0, elements = documentation.getAnnotations(declaration.documentation))
  -        return listOfNotNull(builder.build(), findSerializer(declaration))
  +        return listOfNotNull(builder.build(), findSerializer(declaration)) + getOuterTypes(declaration)
  +    }
  +
  +    private fun getOuterTypes(declaration: Declaration): List<TypeSpec> = when (declaration) {
  +        is Declaration.OpenType -> opens.getVariants(declaration)
  +        is Declaration.RoleType -> listOfNotNull(roles.findCustom(declaration))
  +        else -> emptyList()
       }
  ```
  `OpenEmitter.kt`
  ```diff
  -// Открытый `oneOf` → `interface` с общими полями и вложенным интерфейсом на вариант (format.md, «Композиция типов»,
  +// Открытый `oneOf` → `interface` с общими полями и рядом — интерфейс на вариант (format.md, «Композиция типов»,
   // правило 8): классы вариантов задают наборы компонентов и продукта, поэтому своего сериализатора нет.
  ```
  ```diff
       fun getType(declaration: Declaration.OpenType): TypeSpec {
  -        val open = names.getClassName(declaration.name)
  -        val builder = TypeSpec.interfaceBuilder(open)
  +        val builder = TypeSpec.interfaceBuilder(names.getClassName(declaration.name))
           declaration.fields.forEach { field -> builder.addProperty(fields.getProperty(field, isAbstract = true)) }
  -        declaration.variants.forEach { variant ->
  -            val type = TypeSpec.interfaceBuilder(KotlinNames.toPascal(variant.name))
  -                .addAnnotations(documentation.getAnnotations(variant.documentation))
  -                .addSuperinterface(open)
  -                .build()
  -            builder.addType(type)
  -        }
           return builder.build()
       }
  +
  +    fun getVariants(declaration: Declaration.OpenType): List<TypeSpec> {
  +        val open = declaration.name
  +        return declaration.variants
  +            .map { variant ->
  +                TypeSpec.interfaceBuilder(names.getClassName(open.getVariantTypeName(variant.name)))
  +                    .addAnnotations(documentation.getAnnotations(variant.documentation))
  +                    .addSuperinterface(names.getClassName(open))
  +                    .build()
  +            }
  +    }
   }
  ```
  `RegistrationEmitter.kt`
  ```diff
   import io.github.nakulov.uidesign.generator.linking.Name
  +import io.github.nakulov.uidesign.generator.reading.Constructs
  ```
  ```diff
           val role = names.getClassName(declaration.name)
  +        val customName = declaration.name
  +            .getVariantTypeName(Constructs.CUSTOM)
           val custom = if (declaration.isCustom) {
  ```
  ```diff
                   types.getTypeName(declaration.valueType),
  -                role.nestedClass(KotlinNames.CUSTOM_CLASS),
  +                names.getClassName(customName),
               )
  ```
  `RoleEmitter.kt` — удалить импорты `com.squareup.kotlinpoet.ClassName` и `com.squareup.kotlinpoet.TypeName`
  ```diff
  -// `role` → `interface : Role` с `value` (format.md, «Типы в коде»), `custom` — `data class Custom`; в JSON роль —
  -// её имя, разбор — по ролям продукта из `UiDesignJson`.
  +// `role` → `interface : Role` с `value` (format.md, «Типы в коде»), `custom` — рядом `data class <Роль>Custom`; в JSON
  +// роль — её имя, разбор — по ролям продукта из `UiDesignJson`.
  ```
  ```diff
       fun getType(declaration: Declaration.RoleType): TypeSpec {
  -        val role = names.getClassName(declaration.name)
  -        val valueType = types.getTypeName(declaration.valueType)
  -        val builder = TypeSpec.interfaceBuilder(role)
  +        val value = PropertySpec.builder(Constructs.VALUE, types.getTypeName(declaration.valueType))
  +            .build()
  +        return TypeSpec.interfaceBuilder(names.getClassName(declaration.name))
               .addAnnotation(annotations.getSerializableWith(declaration.name))
               .addSuperinterface(names.getRuntimeClass(ROLE))
  -            .addProperty(
  -                PropertySpec.builder(Constructs.VALUE, valueType)
  -                    .build(),
  -            )
  -        if (declaration.isCustom) {
  -            builder.addType(makeCustom(role, valueType))
  -        }
  -        return builder.build()
  +            .addProperty(value)
  +            .build()
       }

  -    private fun makeCustom(role: ClassName, valueType: TypeName): TypeSpec {
  +    fun findCustom(declaration: Declaration.RoleType): TypeSpec? {
  +        if (!declaration.isCustom) return null
  +        val valueType = types.getTypeName(declaration.valueType)
           val constructor = FunSpec.constructorBuilder()
  ```
  ```diff
  -        return TypeSpec.classBuilder(KotlinNames.CUSTOM_CLASS)
  +        val customName = declaration.name
  +            .getVariantTypeName(Constructs.CUSTOM)
  +        return TypeSpec.classBuilder(names.getClassName(customName))
               .addModifiers(KModifier.DATA)
               .primaryConstructor(constructor)
               .addProperty(value)
               .addProperty(name)
  -            .addSuperinterface(role)
  +            .addSuperinterface(names.getClassName(declaration.name))
               .build()
  ```
  `UnionEmitter.kt`
  ```diff
   import io.github.nakulov.uidesign.generator.linking.Declaration
  +import io.github.nakulov.uidesign.generator.linking.Name
   import io.github.nakulov.uidesign.generator.linking.TypeUse
  ```
  ```diff
  -        val parent = declaration.parent?.let { name -> names.getClassName(name) }
  +        val parent = declaration.parent
  ```
  ```diff
  -        parent?.let { type -> builder.addSuperinterface(type) }
  +        parent?.let { name -> builder.addSuperinterface(names.getClassName(name)) }
  ```
  ```diff
  -    // Вариант набора открытого `oneOf` реализует и интерфейс варианта (`TextEvent.Click : TextEvent, Event.Click`).
  +    // Вариант набора открытого `oneOf` реализует и интерфейс варианта (`TextEvent.Click : TextEvent, EventClick`).
       private fun getVariant(
           union: ClassName,
  -        parent: ClassName?,
  +        parent: Name?,
  ```
  ```diff
  -        parent?.let { type -> builder.addSuperinterface(type.nestedClass(KotlinNames.toPascal(variant.name))) }
  +        parent?.let { name -> builder.addSuperinterface(names.getClassName(name.getVariantTypeName(variant.name))) }
  ```
- [x] 4. Использование: рукописные тесты `models`

  `BannerEvent.kt`
  ```diff
   import io.github.nakulov.uidesign.core.event.Event
  +import io.github.nakulov.uidesign.core.event.EventClick
  ```
  ```diff
       ) : BannerEvent,
  -        Event.Click
  +        EventClick
  ```
  `UiDesignJsonSpecData.kt`
  ```diff
  -import io.github.nakulov.uidesign.core.event.Event
  +import io.github.nakulov.uidesign.core.event.EventClick
   import io.github.nakulov.uidesign.foundation.color.ColorRole
  +import io.github.nakulov.uidesign.foundation.color.ColorRoleCustom
  ```
  ```diff
   fun makeCustomColor(): ColorRole {
  -    return ColorRole.Custom(value = makeBlackOnWhite())
  +    return ColorRoleCustom(value = makeBlackOnWhite())
   }
  ```
  ```diff
  -// Тип результата — интерфейс варианта `Event`: функция компилируется, только если `ContainerEvent.Click : Event.Click`.
  -fun makeAnyClick(): Event.Click {
  +// Тип результата — интерфейс варианта `Event`: функция компилируется, только если `ContainerEvent.Click : EventClick`.
  +fun makeAnyClick(): EventClick {
  ```
  `ColorRoleSpec.kt`
  ```diff
  -        ColorRole.Custom(value = makeThemedColor()).name
  +        ColorRoleCustom(value = makeThemedColor()).name
  ```
- [x] 5. Документация: `docs/project/contracts/format.md`, «Типы в коде»
  ```diff
   Открытый `oneOf` ([Композиция типов](#композиция-типов), правило 8) становится интерфейсом с общими полями, вариант —
  -вложенным интерфейсом. Набор реализации — `sealed`-тип `<Реализация><Открытый oneOf>` в её пакете, его варианты
  -реализуют интерфейсы вариантов; поле — набор:
  +интерфейсом рядом, `<Открытый oneOf><Вариант>`: вложенные типы — только у `sealed` (KT-CLASS-9 стандарта). Набор
  +реализации — `sealed`-тип `<Реализация><Открытый oneOf>` в её пакете, его варианты реализуют интерфейсы вариантов;
  +поле — набор:
  ```
  ```diff
   interface Event {
       val payload: Payload
  -
  -    interface Click : Event
   }

  +interface EventClick : Event
  +
   sealed interface TextEvent : Event {
  -    data class Click(override val payload: Payload) : TextEvent, Event.Click
  +    data class Click(override val payload: Payload) : TextEvent, EventClick
   }
  ```
  ```diff
  -«Любое нажатие» — `event is Event.Click`. Набор без вариантов (`Badge`) — пустой `sealed interface BadgeEvent : Event`.
  +«Любое нажатие» — `event is EventClick`. Набор без вариантов (`Badge`) — пустой `sealed interface BadgeEvent : Event`.
  ```
  В строке `Kotlin` таблицы открытой шкалы заменить «вложенный `data class Custom(override val value: ThemedColor) : ColorRole`» на «рядом `data class ColorRoleCustom(override val value: ThemedColor) : ColorRole`».
- [x] 6. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*' --tests '*ValueLinkerSpec*'` — `BUILD SUCCESSFUL`
- [x] 7. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; в `kotlin/models/api/` `Event$Click` и `ColorRole$Custom` стали `EventClick` и `ColorRoleCustom`, `kotlin/renderers/api/` не изменился
- [x] 8. Запустить `kotlin/gradlew -p kotlin :generator:check :models:check` — `BUILD SUCCESSFUL`
- [x] 9. Коммит — тест, код, документация и эталоны вместе

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: в `kotlin/models/build/generated/` вложенные типы есть только у `sealed interface`
- [x] Крайние случаи: роль без `custom` файла `<Роль>Custom.kt` не даёт; описание варианта остаётся аннотацией его интерфейса
- [x] Документация: `docs/project/contracts/format.md` — «Типы в коде»

## PR 4: вывод генератора отформатирован по `.editorconfig`
**Объём:** пакет `formatting` — форматтер и правило; `Generator`, `Main`, `launch/` — шаг и аргумент; `ValueCode` — аргументы столбиком; спеки; сборка трёх модулей и каталог версий; `architecture/README.md` — правило; ≈ 20 файлов

### Задача 5: шаг форматирования ktlint
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/formatting/`: `KotlinFormatter.kt` — граница форматирования; `KtlintFormatter.kt` — движок ktlint; `BlankFirstLineRule.kt` — правило KT-FMT-3
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/`: `Generator.kt`, `Main.kt`, `launch/ArgumentReader.kt`, `launch/GeneratorArguments.kt`
- Изменить: `kotlin/gradle/libs.versions.toml`, `kotlin/generator/build.gradle.kts`, `kotlin/models/build.gradle.kts`, `kotlin/renderers/build.gradle.kts`
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/formatting/`: `KtlintFormatterSpec.kt`, `KtlintFormatterSpecData.kt` — форматирование на настоящем `.editorconfig`
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/`: `GeneratorSpec.kt`, `GeneratorSpecData.kt`, `launch/ArgumentReaderSpecData.kt`
- Изменить: `docs/project/architecture/README.md:67` — правило

- [x] 1. Зависимости и путь к `.editorconfig` для тестов

  `kotlin/gradle/libs.versions.toml`
  ```diff
   kotlinx-serialization = "1.12.0"
  +ktlint = "1.8.0"
   mockk = "1.14.9"
  +slf4j = "2.0.17"
  ```
  ```diff
   kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "kotlinx-serialization" }
  +ktlint-rule-engine = { module = "com.pinterest.ktlint:ktlint-rule-engine", version.ref = "ktlint" }
  +ktlint-ruleset-standard = { module = "com.pinterest.ktlint:ktlint-ruleset-standard", version.ref = "ktlint" }
   mockk = { module = "io.mockk:mockk", version.ref = "mockk" }
  +slf4j-nop = { module = "org.slf4j:slf4j-nop", version.ref = "slf4j" }
  ```
  `kotlin/generator/build.gradle.kts`
  ```diff
       implementation(libs.kotlinpoet)
  +    // Стиль вывода — тот же ktlint, что в detekt стандарта; без реализации slf4j он печатает предупреждение в stderr.
  +    implementation(libs.ktlint.rule.engine)
  +    implementation(libs.ktlint.ruleset.standard)
  +    runtimeOnly(libs.slf4j.nop)
       testImplementation(libs.kotestkit)
  ```
  ```diff
  -// DiskFilesSpec читает настоящие папки: путь к данным тестов — свойством.
  +// DiskFilesSpec читает настоящие папки, KtlintFormatterSpec — настоящий .editorconfig: пути — свойствами.
  +val editorConfig = rootProject.layout
  +    .projectDirectory
  +    .file(/* path = */ "../.editorconfig")
  +
   tasks.test {
       useJUnitPlatform()
  +    inputs.file(editorConfig)
  +    systemProperty(
  +        /* name = */ "generator.editorconfig",
  +        /* value = */ editorConfig.asFile
  +            .path,
  +    )
       systemProperty(
           /* name = */ "generator.fixtures",
  ```
- [x] 2. Тест форматтера

  `KtlintFormatterSpec.kt`
  ```kotlin
  package io.github.nakulov.uidesign.generator.formatting

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlin.io.path.Path

  class KtlintFormatterSpec : BehaviorSpec({
      val formatter = KtlintFormatter(Path(System.getProperty(/* key = */ "generator.editorconfig")))

      withGivens(
          nameFn = { case -> "форматирование: ${case.arg1}" },
          case(
              arg1 = "тело класса начинается с пустой строки",
              arg2 = CLASS_CODE,
              arg3 = CLASS_FORMATTED,
          ),
          case(
              arg1 = "тело enum — без пустой строки",
              arg2 = ENUM_CODE,
              arg3 = ENUM_CODE,
          ),
          case(
              arg1 = "пустое тело остаётся пустым",
              arg2 = EMPTY_BODY_CODE,
              arg3 = EMPTY_BODY_CODE,
          ),
          case(
              arg1 = "два параметра функции — одной строкой",
              arg2 = TWO_PARAMETERS_CODE,
              arg3 = TWO_PARAMETERS_CODE,
          ),
          case(
              arg1 = "три параметра функции — столбиком",
              arg2 = THREE_PARAMETERS_CODE,
              arg3 = THREE_PARAMETERS_FORMATTED,
          ),
          case(
              arg1 = "строка, которая помещается после правки отступа, не переносится",
              arg2 = SHIFTED_CODE,
              arg3 = SHIFTED_FORMATTED,
          ),
          case(
              arg1 = "супертип спеки не переносится",
              arg2 = SPEC_CODE,
              arg3 = SPEC_CODE,
          ),
      ) { _, code, expected ->
          shouldReturnTest(makeKotlinFiles(expected)) {
              formatter.format(makeKotlinFiles(code))
          }
      }

      shouldReturnTest(makeOrderedFiles(), options = TestOptions(name = "порядок и пути файлов не меняются")) {
          formatter.format(makeOrderedFiles())
      }

      shouldThrowWithMessageTest<IllegalStateException>(
          message = BROKEN_CODE_MESSAGE,
          options = TestOptions(name = "неразобранный код — ошибка с путём файла и причиной"),
      ) {
          formatter.format(makeKotlinFiles(BROKEN_CODE))
      }

      shouldThrowWithMessageTest<IllegalArgumentException>(
          message = NO_CONFIG_MESSAGE,
          options = TestOptions(name = "нет файла настроек — ошибка при создании"),
      ) {
          KtlintFormatter(Path(NO_CONFIG_PATH))
      }
  })
  ```
  `KtlintFormatterSpecData.kt`
  ```kotlin
  package io.github.nakulov.uidesign.generator.formatting

  import io.github.nakulov.uidesign.generator.files.TextFile

  const val KOTLIN_PATH = "io/example/Sample.kt"
  const val NO_CONFIG_PATH = "missing/.editorconfig"
  const val NO_CONFIG_MESSAGE = "нет файла настроек форматирования: missing/.editorconfig"
  const val BROKEN_CODE = "package io.example\n\npublic interface {\n"
  const val BROKEN_CODE_MESSAGE = "$KOTLIN_PATH: вывод генератора не разобран — 3:17 Name expected"
  const val CLASS_CODE = """package io.example

  public interface Sample {
      public val name: String
  }
  """
  const val CLASS_FORMATTED = """package io.example

  public interface Sample {

      public val name: String
  }
  """
  const val ENUM_CODE = """package io.example

  public enum class Sample {
      First,
      Second,
  }
  """
  const val EMPTY_BODY_CODE = """package io.example

  public val sample: Any = object : Any() {}
  """
  const val TWO_PARAMETERS_CODE = """package io.example

  public fun sample(first: Int, second: Int): Int = first + second
  """
  const val THREE_PARAMETERS_CODE = """package io.example

  public fun sample(first: Int, second: Int, third: Int): Int = first + second + third
  """
  const val THREE_PARAMETERS_FORMATTED = """package io.example

  public fun sample(
      first: Int,
      second: Int,
      third: Int,
  ): Int = first + second + third
  """
  const val SHIFTED_CODE = """package io.example

  public val sample: Sample = Sample(
                                          value = Colors(light = Color(argb = "0x00000000"), dark = Color(argb = "0x00000000")),
  )
  """
  const val SHIFTED_FORMATTED = """package io.example

  public val sample: Sample = Sample(
      value = Colors(light = Color(argb = "0x00000000"), dark = Color(argb = "0x00000000")),
  )
  """
  const val SPEC_CODE = """package io.example

  public class SampleSpec : BehaviorSpec({
      sampleTest()
  })
  """

  internal fun makeKotlinFiles(text: String): List<TextFile> {
      return listOf(TextFile(path = KOTLIN_PATH, text = text))
  }

  internal fun makeOrderedFiles(): List<TextFile> {
      return listOf(
          TextFile(path = "io/example/B.kt", text = "package io.example\n\npublic interface B\n"),
          TextFile(path = "io/example/A.kt", text = "package io.example\n\npublic interface A\n"),
      )
  }
  ```
  Отступ в два пробела у блоков — от списка плана: в файле строки сырых литералов начинаются с первой колонки, у строки `value = Colors(…)` в `SHIFTED_CODE` — 40 пробелов.
- [x] 3. Тест шага в `Generator` и аргумента

  `GeneratorSpec.kt`
  ```diff
   import io.github.nakulov.uidesign.generator.files.GeneratorFiles
  +import io.github.nakulov.uidesign.generator.formatting.KotlinFormatter
   import io.github.nakulov.uidesign.generator.launch.GeneratorTarget
  ```
  ```diff
           justRun { replaceTestOutput(any()) }
       }
  +    val formatter = mockk<KotlinFormatter>()
       val generator = Generator(
           files = files,
  +        formatter = formatter,
           basePackage = OUTPUT_PACKAGE,
  ```
  ```diff
  -    given(name = "контракты верны: вывод заменён файлами Kotlin") {
  +    given(name = "контракты верны: вывод заменён отформатированными файлами Kotlin") {
           every { files.readContracts() } returns makeSampleContracts()
  +        every { formatter.format(makeSampleOutput()) } returns makeFormattedOutput()
  +        every { formatter.format(makeSampleTestOutput()) } returns makeFormattedTestOutput()
  ```
  ```diff
                       files.readThemes()
  -                    files.replaceOutput(makeSampleOutput())
  -                    files.replaceTestOutput(makeSampleTestOutput())
  +                    formatter.format(makeSampleOutput())
  +                    formatter.format(makeSampleTestOutput())
  +                    files.replaceOutput(makeFormattedOutput())
  +                    files.replaceTestOutput(makeFormattedTestOutput())
  ```
  ```diff
           every { files.readContracts() } returns makeRenderedContracts()
  +        every { formatter.format(makeRenderersOutput()) } returns makeFormattedOutput()
  +        every { formatter.format(makeRenderersTestOutput()) } returns makeFormattedTestOutput()
           val rendering = Generator(
               files = files,
  +            formatter = formatter,
               basePackage = OUTPUT_PACKAGE,
  ```
  ```diff
                       files.readThemes()
  -                    files.replaceOutput(makeRenderersOutput())
  -                    files.replaceTestOutput(makeRenderersTestOutput())
  +                    formatter.format(makeRenderersOutput())
  +                    formatter.format(makeRenderersTestOutput())
  +                    files.replaceOutput(makeFormattedOutput())
  +                    files.replaceTestOutput(makeFormattedTestOutput())
  ```
  В обоих `val checking = Generator(` ниже:
  ```diff
               files = files,
  +            formatter = formatter,
               basePackage = OUTPUT_PACKAGE,
  ```
  `GeneratorSpecData.kt`, перед `makeRoleContracts`
  ```diff
  +internal fun makeFormattedOutput(): List<TextFile> {
  +    return listOf(TextFile(path = "io/example/Formatted.kt", text = "interface Formatted\n"))
  +}
  +
  +internal fun makeFormattedTestOutput(): List<TextFile> {
  +    return listOf(TextFile(path = "io/example/FormattedSpec.kt", text = "class FormattedSpec\n"))
  +}
  +
   internal fun makeRoleContracts(): List<TextFile> {
  ```
  `ArgumentReaderSpecData.kt`
  ```diff
   const val THEMES_DIR = "repo/themes/default"
  +const val EDITOR_CONFIG_FILE = "repo/.editorconfig"
   const val OUTPUT_DIR = "build/generated/main"
  ```
  ```diff
   const val THEMES_ARG = "--themes"
  +const val EDITOR_CONFIG_ARG = "--editorconfig"
   const val OUTPUT_ARG = "--output"
  ```
  В `makeReorderedArgs`, `makeNoPrefixArgs`, `makeNoValueArgs`, `makeRepeatedArgs`, `makeNoPackageArgs`, `makeArgs` — после пары `THEMES_ARG`, `THEMES_DIR`, в `makeUnknownNameArgs` — после пары `"--theme"`, `THEMES_DIR`:
  ```diff
           THEMES_DIR,
  +        EDITOR_CONFIG_ARG,
  +        EDITOR_CONFIG_FILE,
  ```
  `makeArguments`
  ```diff
           themes = THEMES_DIR,
  +        editorConfig = EDITOR_CONFIG_FILE,
           output = OUTPUT_DIR,
  ```
- [x] 4. Код: пакет `formatting`

  `KotlinFormatter.kt`
  ```kotlin
  package io.github.nakulov.uidesign.generator.formatting

  import io.github.nakulov.uidesign.generator.files.TextFile

  internal interface KotlinFormatter {

      // Порядок и пути файлов не меняются.
      fun format(files: List<TextFile>): List<TextFile>
  }
  ```
  `BlankFirstLineRule.kt`
  ```kotlin
  package io.github.nakulov.uidesign.generator.formatting

  import com.pinterest.ktlint.rule.engine.core.api.AutocorrectDecision
  import com.pinterest.ktlint.rule.engine.core.api.ElementType
  import com.pinterest.ktlint.rule.engine.core.api.Rule
  import com.pinterest.ktlint.rule.engine.core.api.RuleAutocorrectApproveHandler
  import com.pinterest.ktlint.rule.engine.core.api.RuleId
  import org.jetbrains.kotlin.com.intellij.lang.ASTNode
  import org.jetbrains.kotlin.com.intellij.psi.impl.source.tree.LeafElement

  private const val RULE_ID = "uidesign:blank-first-line"
  private const val MESSAGE = "KT-FMT-3: тело класса начинается с пустой строки"
  private const val LINE_BREAK = "\n"

  // Тело класса, кроме enum, начинается с пустой строки (KT-FMT-3): в наборе ktlint такого правила нет, KotlinPoet
  // пустую строку не пишет.
  internal class BlankFirstLineRule :
      Rule(ruleId = RuleId(RULE_ID), about = About()),
      RuleAutocorrectApproveHandler {

      override fun beforeVisitChildNodes(
          node: ASTNode,
          emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> AutocorrectDecision,
      ) {
          val space = findFirstBreak(node) ?: return
          val decision = emit(
              space.startOffset,
              MESSAGE,
              /* canBeAutoCorrected = */ true,
          )
          if (decision == AutocorrectDecision.ALLOW_AUTOCORRECT) {
              space.rawReplaceWithText(/* newText = */ "$LINE_BREAK${space.text}")
          }
      }

      // Перенос после `{` без пустой строки; у пустого тела и у enum — null.
      private fun findFirstBreak(node: ASTNode): LeafElement? {
          val isEnum = node.findChildByType(ElementType.ENUM_ENTRY) != null
          if (node.elementType != ElementType.CLASS_BODY || isEnum) return null
          return node.firstChildNode
              .treeNext
              .takeIf { next -> next.treeNext != null && next.isSingleBreak() } as? LeafElement
      }
  }

  private fun ASTNode.isSingleBreak(): Boolean = text.isBlank() && text.count { char -> char == LINE_BREAK.single() } == 1
  ```
  `KtlintFormatter.kt`
  ```kotlin
  package io.github.nakulov.uidesign.generator.formatting

  import com.pinterest.ktlint.rule.engine.api.Code
  import com.pinterest.ktlint.rule.engine.api.EditorConfigDefaults
  import com.pinterest.ktlint.rule.engine.api.EditorConfigOverride
  import com.pinterest.ktlint.rule.engine.api.KtLintParseException
  import com.pinterest.ktlint.rule.engine.api.KtLintRuleEngine
  import com.pinterest.ktlint.rule.engine.core.api.AutocorrectDecision
  import com.pinterest.ktlint.rule.engine.core.api.RuleId
  import com.pinterest.ktlint.rule.engine.core.api.RuleProvider
  import com.pinterest.ktlint.rule.engine.core.api.propertyTypes
  import com.pinterest.ktlint.ruleset.standard.StandardRuleSetProvider
  import com.pinterest.ktlint.ruleset.standard.rules.FunctionSignatureRule
  import io.github.nakulov.uidesign.generator.files.TextFile
  import java.nio.file.Path
  import kotlin.io.path.isRegularFile

  private const val MULTILINE_PARAMETERS = 3
  private val CLASS_SIGNATURE = RuleId(value = "standard:class-signature")
  private val INDENT = RuleId(value = "standard:indent")

  // Стиль вывода — `.editorconfig` репозитория. Порога KT-FMT-10 в нём нет, он задан здесь; `class-signature` выключен:
  // параметры конструктора столбиком пишет KotlinPoet, а у спек правило переносит супертип.
  // Нарушение, которое ktlint не исправляет сам, генерацию не останавливает: его находит detekt.
  internal class KtlintFormatter(
      editorConfig: Path,
  ) : KotlinFormatter {

      private val engine = makeEngine(editorConfig)

      override fun format(files: List<TextFile>): List<TextFile> = files.map { file ->
          file.copy(text = formatText(file))
      }

      // Сначала — только отступы: KotlinPoet сдвигает инициализатор свойства глубже, и ktlint перенёс бы аргументы
      // строки, которая после правки отступа помещается.
      private fun formatText(file: TextFile): String = try {
          val indented = engine.format(Code.fromSnippet(file.text)) { error ->
              if (error.ruleId == INDENT) {
                  AutocorrectDecision.ALLOW_AUTOCORRECT
              } else {
                  AutocorrectDecision.NO_AUTOCORRECT
              }
          }
          engine.format(Code.fromSnippet(indented)) { _ -> AutocorrectDecision.ALLOW_AUTOCORRECT }
      } catch (exception: KtLintParseException) {
          val message = "${file.path}: вывод генератора не разобран — ${exception.message}"
          throw IllegalStateException(message, exception)
      }

      // Без проверки файла ktlint молча берёт свои настройки.
      private fun makeEngine(editorConfig: Path): KtLintRuleEngine {
          require(editorConfig.isRegularFile()) { "нет файла настроек форматирования: $editorConfig" }
          val providers = StandardRuleSetProvider().getRuleProviders()
              .filterNot { provider -> provider.ruleId == CLASS_SIGNATURE }
              .toSet() + RuleProvider { BlankFirstLineRule() }
          val threshold = FunctionSignatureRule.FORCE_MULTILINE_WHEN_PARAMETER_COUNT_GREATER_OR_EQUAL_THAN_PROPERTY
          return KtLintRuleEngine(
              ruleProviders = providers,
              editorConfigDefaults = EditorConfigDefaults.load(
                  path = editorConfig,
                  propertyTypes = providers.propertyTypes(),
              ),
              editorConfigOverride = EditorConfigOverride.from(threshold to MULTILINE_PARAMETERS),
          )
      }
  }
  ```
- [x] 5. Код: шаг в `Generator` и аргумент `--editorconfig`

  `Generator.kt`
  ```diff
   import io.github.nakulov.uidesign.generator.files.TextFile
  +import io.github.nakulov.uidesign.generator.formatting.KotlinFormatter
   import io.github.nakulov.uidesign.generator.launch.GeneratorTarget
  ```
  ```diff
  -// и спека `Render`; при ошибках вывод не трогается.
  +// и спека `Render`; при ошибках вывод не трогается. Стиль — перед записью: сбой форматирования вывод не портит.
   internal class Generator(
       private val files: GeneratorFiles,
  +    private val formatter: KotlinFormatter,
       private val basePackage: String,
  ```
  ```diff
  -        files.replaceOutput(KotlinOutput(basePackage, declarations).makeFiles())
           val samples = SamplesSpecOutput(
  ```
  ```diff
  -        files.replaceTestOutput(samples.makeFiles())
  +        replaceOutputs(KotlinOutput(basePackage, declarations).makeFiles(), samples.makeFiles())
       }
  ```
  ```diff
  -        files.replaceOutput(RenderersOutput(basePackage, declarations).makeFiles())
           val spec = RenderersSpecOutput(
  ```
  ```diff
  -        files.replaceTestOutput(spec.makeFiles())
  +        replaceOutputs(RenderersOutput(basePackage, declarations).makeFiles(), spec.makeFiles())
  +    }
  +
  +    private fun replaceOutputs(output: List<TextFile>, testOutput: List<TextFile>) {
  +        val formatted = formatter.format(output)
  +        val formattedTest = formatter.format(testOutput)
  +        files.replaceOutput(formatted)
  +        files.replaceTestOutput(formattedTest)
       }
   }
  ```
  `Main.kt`
  ```diff
   import io.github.nakulov.uidesign.generator.files.DiskFiles
  +import io.github.nakulov.uidesign.generator.formatting.KtlintFormatter
  ```
  ```diff
  -    "--schema <contract.schema.json> --themes <папка темы> --output <папка вывода> " +
  -    "--test-output <папка тестового вывода> --package <пакет>"
  +    "--schema <contract.schema.json> --themes <папка темы> --editorconfig <файл .editorconfig> " +
  +    "--output <папка вывода> --test-output <папка тестового вывода> --package <пакет>"
  ```
  ```diff
           files = files,
  +        formatter = KtlintFormatter(Path(arguments.editorConfig)),
           basePackage = arguments.basePackage,
  ```
  `ArgumentReader.kt`
  ```diff
   private const val THEMES = "themes"
  +private const val EDITOR_CONFIG = "editorconfig"
   private const val OUTPUT = "output"
  ```
  ```diff
       THEMES,
  +    EDITOR_CONFIG,
       OUTPUT,
  ```
  ```diff
               themes = values.getValue(THEMES),
  +            editorConfig = values.getValue(EDITOR_CONFIG),
               output = values.getValue(OUTPUT),
  ```
  `GeneratorArguments.kt`
  ```diff
       val themes: String,
  +    val editorConfig: String,
       val output: String,
  ```
- [x] 6. Код: запуск генератора — одинаково в `kotlin/models/build.gradle.kts:36` (`generateModels`) и `kotlin/renderers/build.gradle.kts:37` (`generateRenderers`)
  ```diff
       .dir(/* path = */ "../themes/default")
  +// Стиль вывода: генератор форматирует код по настройкам репозитория.
  +val editorConfig = rootProject.layout
  +    .projectDirectory
  +    .file(/* path = */ "../.editorconfig")
   val basePackage = "io.github.nakulov.uidesign"
  ```
  ```diff
       inputs.dir(themes)
  +    inputs.file(editorConfig)
       outputs.dir(generatedDir)
  ```
  ```diff
                   themes.asFile
                       .path,
  +                "--editorconfig",
  +                editorConfig.asFile
  +                    .path,
                   "--output",
  ```
- [x] 7. Документация: `docs/project/architecture/README.md`, «Правила», после пункта о `kotlin/`
  ```diff
  +- Сгенерированный код Kotlin перед записью форматирует ktlint по `.editorconfig` репозитория — пакет `formatting` генератора. Порога KT-FMT-10 в `.editorconfig` нет, его задаёт `KtlintFormatter`; правила KT-FMT-3 нет в наборе ktlint, его добавляет `BlankFirstLineRule`. Эмиттеры отвечают за содержание вывода и за перенос, который ktlint сам не делает.
   - `Json` моделей — `UiDesignJson`: строгий разбор до #354 (`ignoreUnknownKeys = false`, `coerceInputValues = false`).
  ```
- [x] 8. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KtlintFormatterSpec*' --tests '*GeneratorSpec*' --tests '*ArgumentReaderSpec*'` — `BUILD SUCCESSFUL`
- [x] 9. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` ничего не выводит
- [x] 10. Запустить `kotlin/gradlew -p kotlin :generator:check :models:check :renderers:check` — `BUILD SUCCESSFUL`
- [x] 11. Коммит — тест, код и документация вместе

### Задача 6: аргументы значений — столбиком
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/ValueCode.kt:8`, `:23` — перенос аргументов
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `ValueCodeSpec.kt:64`, `ValueCodeSpecData.kt` — три аргумента и длинный вызов

- [ ] 1. Падающий тест: три аргумента и длинный вызов — столбиком

  `ValueCodeSpec.kt`, после случая «вариант с булевым полем — имя с is»
  ```diff
               arg3 = CLIPPED_CODE,
           ),
  +        case(
  +            arg1 = "вариант с тремя полями — столбиком",
  +            arg2 = makeOutlinedValue(),
  +            arg3 = OUTLINED_CODE,
  +        ),
  +        case(
  +            arg1 = "вызов длиннее строки — столбиком, вложенный помещается",
  +            arg2 = makeShadowValue(),
  +            arg3 = SHADOW_CODE,
  +        ),
  ```
  `ValueCodeSpecData.kt`
  ```diff
   const val OUTPUT_PACKAGE = "io.github.nakulov.uidesign"
  +const val COLOR_ROLE_ENTITY = "foundation/color"
  ```
  ```diff
   const val CLIPPED_CODE = "io.github.nakulov.uidesign.core.appearance.Appearance.Plain(isClip = true)"
  +const val OUTLINED_CODE = "io.github.nakulov.uidesign.core.appearance.Appearance.Plain(\n  top = 1,\n" +
  +    "  side = 2,\n  bottom = 3,\n)"
  +const val SHADOW_CODE = "io.github.nakulov.uidesign.foundation.color.ColorRoleCustom(\n  `value` = " +
  +    "io.github.nakulov.uidesign.foundation.color.ThemedColor(" +
  +    "light = io.github.nakulov.uidesign.runtime.ColorValue(argb = 0x141E2B44L), " +
  +    "dark = io.github.nakulov.uidesign.runtime.ColorValue(argb = 0x141E2B44L)),\n)"
  ```
  ```diff
  +internal fun makeOutlinedValue(): Value {
  +    return makeAppearanceValue(
  +        arguments = listOf(
  +            "top" to makeLiteral(Constructs.INTEGER, JsonPrimitive(value = 1)),
  +            "side" to makeLiteral(Constructs.INTEGER, JsonPrimitive(value = 2)),
  +            "bottom" to makeLiteral(Constructs.INTEGER, JsonPrimitive(value = 3)),
  +        ),
  +    )
  +}
  +
  +internal fun makeShadowValue(): Value {
  +    val color = makeLiteral(Constructs.COLOR, JsonPrimitive(value = "#1E2B4414"))
  +    val themed = Value.Construct(
  +        type = TypeUse.Declared(name = Name(entity = COLOR_ROLE_ENTITY, simple = "ThemedColor")),
  +        arguments = listOf("light" to color, "dark" to color),
  +    )
  +    return Value.Construct(
  +        type = TypeUse.Declared(name = Name(entity = COLOR_ROLE_ENTITY, simple = "ColorRoleCustom")),
  +        arguments = listOf(Constructs.VALUE to themed),
  +    )
  +}
  +
   private fun makeAppearanceValue(arguments: List<Pair<String, Value>>): Value {
  ```
- [ ] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ValueCodeSpec*'` — падают два новых случая, `AssertionFailedError`: аргументы в одну строку
- [ ] 3. Минимальный код: `ValueCode.kt`
  ```diff
   private const val CALL_FORMAT = "%T(%L)"
  +private const val COLUMN_FORMAT = "%T(\n⇥%L,\n⇤)"
   private const val COLOR_FORMAT = "%T(argb·=·%L)"
   private const val LITERAL_FORMAT = "%L"
   private const val SEPARATOR = ",·"
  +private const val COLUMN_SEPARATOR = ",\n"
  +private const val COLUMN_SIZE = 3
  +
  +// 120 символов строки без отступа и имени поля перед вызовом.
  +private const val LINE_LENGTH = 90
  +private val PACKAGE = Regex(pattern = "(?:[a-z0-9]+\\.)+(?=[A-Z])")
   private const val RGB_END = 7
  ```
  ```diff
           is Value.Literal -> getLiteral(value)
  -
           is Value.Single -> CodeBlock.of(TYPE_FORMAT, types.getClassName(value.type))
  -
  -        is Value.Construct -> CodeBlock.of(
  -            CALL_FORMAT,
  -            types.getClassName(value.type),
  -            value.arguments.map { (name, argument) -> getArgument(name, argument) }
  -                .joinToCode(separator = SEPARATOR),
  -        )
  +        is Value.Construct -> getCall(value)
       }
  ```
  ```diff
  +    // Столбиком — три аргумента и больше или вызов, который не поместится в строку (KT-FMT-11): ktlint перенёс бы и
  +    // вложенные вызовы, которым места хватает. Длина — без имён пакетов: в файле вместо них импорт.
  +    private fun getCall(value: Value.Construct): CodeBlock {
  +        val type = types.getClassName(value.type)
  +        val arguments = value.arguments
  +            .map { (name, argument) -> getArgument(name, argument) }
  +        val line = CodeBlock.of(
  +            CALL_FORMAT,
  +            type,
  +            arguments.joinToCode(separator = SEPARATOR),
  +        )
  +        val length = PACKAGE.replace(line.toString(), replacement = "")
  +            .length
  +        return if (arguments.size < COLUMN_SIZE && length <= LINE_LENGTH) {
  +            line
  +        } else {
  +            CodeBlock.of(
  +                COLUMN_FORMAT,
  +                type,
  +                arguments.joinToCode(separator = COLUMN_SEPARATOR),
  +            )
  +        }
  +    }
  +
       private fun getArgument(name: String, argument: Value): CodeBlock = CodeBlock.of(
  ```
- [ ] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ValueCodeSpec*'` — `BUILD SUCCESSFUL`
- [ ] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` ничего не выводит
- [ ] 6. Запустить `kotlin/gradlew -p kotlin :generator:check :models:check` — `BUILD SUCCESSFUL`
- [ ] 7. Коммит — тест и код вместе

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: в `kotlin/models/build/generated/` тело класса начинается с пустой строки, три параметра и аргумента и больше — столбиком
- [ ] Крайние случаи: enum и пустое тело без лишней строки; нет `.editorconfig` или код не разобран — ошибка, прежний вывод на месте
- [ ] Документация: `docs/project/architecture/README.md` — «Правила»

## PR 5: сгенерированные модели проверяет detekt
**Объём:** `BoundKind`, `BoundLimit`, `BoundCode` — константы границ; девять файлов `emitting/` — вид вывода; их спеки; `kotlin/detekt-project.yml` и `kotlin/models/build.gradle.kts` — detekt без исключения; `format.md` — правило; ≈ 20 файлов

### Задача 7: границы чисел — константами
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `BoundKind.kt` — вид границы; `BoundLimit.kt` — граница одного поля; `BoundCode.kt` — условия и константы границ
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `RequireCode.kt` — без границ; `KotlinOutput.kt` — константы над типом; `NamedEmitter.kt` — `getFields`; `UnionEmitter.kt:66` — имя варианта; `KotlinNames.kt` — `toConstant`; `DocumentationAnnotations.kt` — `toConstant` вместо своей функции
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt`, `RequireCodeSpec.kt`, `RequireCodeSpecData.kt` — константы границ
- Изменить: `docs/project/contracts/format.md:372` — правило

- [ ] 1. Тест: граница больше двух — константа, у вариантов имена не совпадают

  `KotlinOutputSpec.kt`, перед случаем «перечисление»
  ```diff
  +        case(
  +            arg1 = "граница больше двух — константа над классом, ноль — в условии",
  +            arg2 = listOf(makePercentDeclaration()),
  +            arg3 = listOf(makeEntryFile(), makePercentFile()),
  +        ),
  +        case(
  +            arg1 = "границы одноимённых полей вариантов — константы с именем варианта",
  +            arg2 = listOf(makePeriodDeclaration()),
  +            arg3 = listOf(
  +                makeEntryFile(),
  +                makePeriodFile(),
  +                makePeriodSerializerFile(),
  +            ),
  +        ),
           case(
               arg1 = "перечисление",
  ```
  `KotlinOutputSpecData.kt`, перед `SIZING_TEXT`
  ```kotlin
  const val PERCENT_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.text

  import kotlin.jvm.JvmInline
  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  private const val VALUE_MAX: Int = 100

  @JvmInline
  @Serializable
  public value class Percent(
      @SerialName("value")
      public val `value`: Int,
  ) {
      init {
          require(`value` >= 0) { "value: меньше 0" }
          require(`value` <= VALUE_MAX) { "value: больше 100" }
      }
  }
  """
  const val PERIOD_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.period

  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  private const val DAY_VALUE_MAX: Int = 31

  private const val WORK_HOUR_VALUE_MAX: Int = 24

  @Serializable(with = PeriodSerializer::class)
  public sealed interface Period {
      @Serializable
      public data class Day(
          @SerialName("value")
          public val `value`: Int,
      ) : Period {
          init {
              require(`value` <= DAY_VALUE_MAX) { "value: больше 31" }
          }
      }

      @Serializable
      public data class WorkHour(
          @SerialName("value")
          public val `value`: Int,
      ) : Period {
          init {
              require(`value` <= WORK_HOUR_VALUE_MAX) { "value: больше 24" }
          }
      }
  }
  """
  const val PERIOD_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.period

  import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
  import io.github.nakulov.uidesign.runtime.json.OneOfVariant
  import kotlinx.serialization.serializer

  public object PeriodSerializer : OneOfSerializer<Period>(
      serialName = "core/period/Period",
      variants = listOf(
          OneOfVariant.Data(
              name = "day",
              type = Period.Day::class,
              serializer = serializer<Period.Day>(),
          ),
          OneOfVariant.Data(
              name = "workHour",
              type = Period.WorkHour::class,
              serializer = serializer<Period.WorkHour>(),
          ),
      ),
  )
  """
  ```
  `KotlinOutputSpecData.kt`, перед `makeSizingDeclaration`
  ```kotlin
  internal fun makePercentDeclaration(): Declaration {
      return Declaration.NamedType(
          name = Name(entity = "core/text", simple = "Percent"),
          kind = Constructs.INTEGER,
          bounds = Bounds(min = 0.0, max = 100.0),
      )
  }

  internal fun makePercentFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/core/text/Percent.kt", text = PERCENT_TEXT)
  }

  internal fun makePeriodDeclaration(): Declaration {
      return Declaration.UnionType(
          name = Name(entity = "core/period", simple = "Period"),
          variants = listOf(
              makePeriodVariant(name = "day", max = 31.0),
              makePeriodVariant(name = "workHour", max = 24.0),
          ),
      )
  }

  internal fun makePeriodFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/core/period/Period.kt", text = PERIOD_TEXT)
  }

  internal fun makePeriodSerializerFile(): TextFile {
      return TextFile(path = "io/github/nakulov/uidesign/core/period/PeriodSerializer.kt", text = PERIOD_SERIALIZER_TEXT)
  }

  private fun makePeriodVariant(name: String, max: Double): Variant {
      return Variant.Data(
          name = name,
          fields = listOf(
              Field(
                  name = Constructs.VALUE,
                  type = TypeUse.Primitive(kind = Constructs.INTEGER),
                  isRequired = true,
                  bounds = Bounds(max = max),
              ),
          ),
      )
  }
  ```
  `RequireCodeSpec.kt`
  ```diff
           types,
  -        ValueCode(names, types),
  +        BoundCode(types, ValueCode(names, types)),
       )
  ```
  ```diff
  -            arg1 = "дробная граница",
  +            arg1 = "дробная граница — константой",
  ```
  `RequireCodeSpecData.kt`
  ```diff
  -const val FRACTION_MIN_CODE = "require(ratio >= 0.5f) { \"ratio: меньше 0.5\" }\n"
  +const val FRACTION_MIN_CODE = "require(ratio >= RATIO_MIN) { \"ratio: меньше 0.5\" }\n"
  ```
- [ ] 2. Код: граница и её вид

  `BoundKind.kt`
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.uidesign.generator.linking.Bounds

  // Вид границы числа: оператор условия и слова сообщения; имя — окончание константы (`FONT_WEIGHT_MIN`).
  internal enum class BoundKind(
      val operator: String,
      val problem: String,
  ) {
      MIN(operator = ">=", problem = "меньше"),
      EXCLUSIVE_MIN(operator = ">", problem = "должно быть больше"),
      MAX(operator = "<=", problem = "больше"),
      ;

      fun findLimit(bounds: Bounds): Double? = when (this) {
          MIN -> bounds.min
          EXCLUSIVE_MIN -> bounds.exclusiveMin
          MAX -> bounds.max
      }
  }
  ```
  `BoundLimit.kt`
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  // Граница числового поля: `code` — литерал Kotlin по типу поля (`100`, `0.5f`).
  internal data class BoundLimit(
      val kind: BoundKind,
      val value: Double,
      val code: String,
  )
  ```
  `BoundCode.kt`
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.PropertySpec
  import io.github.nakulov.uidesign.generator.linking.Field
  import io.github.nakulov.uidesign.generator.linking.TypeUse

  private const val COMPARISON_FORMAT = "%N·%L·%L"
  private const val OPTIONAL_FORMAT = "%N·==·null·||·%L"
  private const val LITERAL_FORMAT = "%L"
  private const val NAME_SEPARATOR = "_"

  // Числа, понятные без имени: их пропускает и `MagicNumber` (KT-CLASS-3).
  private val PLAIN_LIMITS = setOf(
      -1.0,
      0.0,
      1.0,
      2.0,
  )

  // Границы числа (docs/project/contracts/format.md, «Границы чисел»): условие для `require` и константа над классом —
  // `FONT_WEIGHT_MIN`. `owner` — вариант `oneOf`: варианты лежат в одном файле, имена их полей могут совпасть.
  internal class BoundCode(
      private val types: TypeNames,
      private val values: ValueCode,
  ) {

      fun getChecks(field: Field, owner: String?): List<Pair<CodeBlock, String>> = getLimits(field).map { limit ->
          val condition = getCondition(
              field,
              limit,
              owner,
          )
          val kind = limit.kind
          condition to "${field.name}: ${kind.problem} ${values.getShortNumber(limit.value)}"
      }

      fun getConstants(fields: List<Field>, owner: String?): List<PropertySpec> = fields.flatMap { field ->
          getLimits(field).filter { limit -> limit.value !in PLAIN_LIMITS }
              .map { limit ->
                  val name = getConstantName(
                      field,
                      limit,
                      owner,
                  )
                  PropertySpec.builder(name, types.getTypeName(field.type))
                      .addModifiers(KModifier.PRIVATE, KModifier.CONST)
                      .initializer(LITERAL_FORMAT, limit.code)
                      .build()
              }
      }

      private fun getLimits(field: Field): List<BoundLimit> {
          val type = field.type as? TypeUse.Primitive ?: return emptyList()
          return BoundKind.entries
              .mapNotNull { kind ->
                  kind.findLimit(field.bounds)
                      ?.let { value ->
                          BoundLimit(
                              kind = kind,
                              value = value,
                              code = values.getNumber(value, type.kind),
                          )
                      }
              }
      }

      private fun getCondition(
          field: Field,
          limit: BoundLimit,
          owner: String?,
      ): CodeBlock {
          val operand = if (limit.value in PLAIN_LIMITS) {
              limit.code
          } else {
              getConstantName(
                  field,
                  limit,
                  owner,
              )
          }
          val comparison = CodeBlock.of(
              COMPARISON_FORMAT,
              field.name,
              limit.kind
                  .operator,
              operand,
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

      private fun getConstantName(
          field: Field,
          limit: BoundLimit,
          owner: String?,
      ): String = listOfNotNull(
          owner?.let { variant -> KotlinNames.toConstant(variant) },
          KotlinNames.toConstant(field.name),
          limit.kind
              .name,
      ).joinToString(NAME_SEPARATOR)
  }
  ```
- [ ] 3. Код: имя константы

  `KotlinNames.kt`
  ```diff
   private const val BOOLEAN_PREFIX = "is"
  +private const val WORD_FORMAT = "_$0"
  +private val WORD_START = Regex(pattern = "[A-Z]")
  ```
  ```diff
           fun toCamel(name: String): String = name.replaceFirstChar { char -> char.lowercaseChar() }

  +        // Имя формата — константа перечисления или часть имени константы: `notReleased` → `NOT_RELEASED`.
  +        fun toConstant(name: String): String = name.replace(WORD_START, WORD_FORMAT)
  +            .uppercase()
  +
           // Булево поле — с `is` (KT-NAME-7): `enabled` → `isEnabled`; ключ JSON — имя из контракта.
  ```
  `DocumentationAnnotations.kt` — удалить `WORD_FORMAT`, `WORD_START` и функцию `getConstant` с её комментарием; в `getRelease`:
  ```diff
  -                getConstant(release.platform),
  +                KotlinNames.toConstant(release.platform),
  ```
  ```diff
  -                getConstant(release.status),
  +                KotlinNames.toConstant(release.status),
  ```
- [ ] 4. Код: `RequireCode.kt` берёт условия границ у `BoundCode`

  Удалить константы `COMPARISON_FORMAT`, `OPTIONAL_FORMAT`, `AT_LEAST`, `ABOVE`, `AT_MOST` и функции `getBoundChecks`, `getBoundCheck`, `getBound`.
  ```diff
  -// Границы чисел — `require` в конструкторе (docs/project/contracts/format.md, «Границы чисел», правило 6). У
  +// Проверки полей — `require` в конструкторе (docs/project/contracts/format.md, «Границы чисел», правило 6). У
  ```
  ```diff
       private val types: TypeNames,
  -    private val values: ValueCode,
  +    private val bounds: BoundCode,
   ) {

  -    fun getCode(fields: List<Field>): CodeBlock {
  +    // `owner` — вариант `oneOf`, поля которого проверяются: его имя входит в имя константы границы.
  +    fun getCode(fields: List<Field>, owner: String? = null): CodeBlock {
           val builder = CodeBlock.builder()
  -        fields.flatMap { field -> getChecks(field, fields) }
  +        fields.flatMap { field -> bounds.getChecks(field, owner) + getChecks(field, fields) }
  ```
  ```diff
  -        return getBoundChecks(field) + listOfNotNull(order, sameImplementation, notEmpty)
  +        return listOfNotNull(
  +            order,
  +            sameImplementation,
  +            notEmpty,
  +        )
       }
  ```
- [ ] 5. Код: константы в файле типа

  `NamedEmitter.kt`
  ```diff
       fun getType(declaration: Declaration.NamedType): TypeSpec {
  -        val value = listOf(
  -            Field(
  -                name = Constructs.VALUE,
  -                type = TypeUse.Primitive(kind = declaration.kind),
  -                isRequired = true,
  -                bounds = declaration.bounds,
  -            ),
  -        )
  +        val value = getFields(declaration)
           return fields.makeWithFields(
  ```
  ```diff
               .build()
       }
  +
  +    // Поле одно — `value`; границы типа — его границы.
  +    fun getFields(declaration: Declaration.NamedType): List<Field> = listOf(
  +        Field(
  +            name = Constructs.VALUE,
  +            type = TypeUse.Primitive(kind = declaration.kind),
  +            isRequired = true,
  +            bounds = declaration.bounds,
  +        ),
  +    )
   }
  ```
  `UnionEmitter.kt`
  ```diff
  -                requires = requires.getCode(data),
  +                requires = requires.getCode(data, variant.name),
  ```
  `KotlinOutput.kt`
  ```diff
   import com.squareup.kotlinpoet.FileSpec
  +import com.squareup.kotlinpoet.PropertySpec
   import com.squareup.kotlinpoet.TypeSpec
  ```
  ```diff
   import io.github.nakulov.uidesign.generator.linking.TypeUse
  +import io.github.nakulov.uidesign.generator.linking.Variant
  ```
  ```diff
       private val annotations = SerialAnnotations(names)
  +    private val bounds = BoundCode(types, values)
       private val requires = RequireCode(
           declarations = declarations.associateBy { declaration -> declaration.name },
           types,
  -        values,
  +        bounds,
       )
  ```
  ```diff
       fun makeFiles(): List<TextFile> {
  -        val own = declarations.flatMap { declaration ->
  -            getTypes(declaration).map { type -> makeTypeFile(declaration.name, type) }
  +        val own = declarations.map { declaration -> makeDeclarationFile(declaration) }
  +        val outer = declarations.flatMap { declaration ->
  +            getOuterTypes(declaration).map { type -> makeTypeFile(declaration.name, type) }
           }
           val narrowed = getNarrowedTypes().map { (union, type) -> makeTypeFile(union, type) }
           val registrations = declarations.mapNotNull { declaration -> findRegistrationFile(declaration) }
  -        return (own + narrowed + registrations + makeEntryFile()).map { spec -> files.toTextFile(spec) }
  +        return (own + outer + narrowed + registrations + makeEntryFile()).map { spec -> files.toTextFile(spec) }
               .sortedBy { file -> file.path }
       }
  ```
  Функции `getTypes` и `getOuterTypes` с комментариями заменить на:
  ```kotlin
      // Константы границ — над типом; документация контракта — первой из его аннотаций.
      private fun makeDeclarationFile(declaration: Declaration): FileSpec {
          val builder = getType(declaration).toBuilder()
          builder.annotations
              .addAll(index = 0, elements = documentation.getAnnotations(declaration.documentation))
          val type = builder.build()
          return files.makeSpec(names.getPackage(declaration.name), requireNotNull(type.name))
              .addProperties(getConstants(declaration))
              .addType(type)
              .build()
      }

      private fun getConstants(declaration: Declaration): List<PropertySpec> = when (declaration) {
          is Declaration.ObjectType -> bounds.getConstants(declaration.fields, owner = null)

          is Declaration.NamedType -> bounds.getConstants(named.getFields(declaration), owner = null)

          is Declaration.UnionType ->
              declaration.variants
                  .filterIsInstance<Variant.Data>()
                  .flatMap { variant -> bounds.getConstants(variant.fields, variant.name) }

          else -> emptyList()
      }

      // Рядом с типом — его сериализатор формата и типы открытого интерфейса или роли.
      private fun getOuterTypes(declaration: Declaration): List<TypeSpec> {
          val variants = when (declaration) {
              is Declaration.OpenType -> opens.getVariants(declaration)
              is Declaration.RoleType -> listOfNotNull(roles.findCustom(declaration))
              else -> emptyList()
          }
          return listOfNotNull(findSerializer(declaration)) + variants
      }
  ```
- [ ] 6. Документация: `docs/project/contracts/format.md`, «Границы чисел», пункт 6
  ```diff
   6. В Kotlin границы становятся `require` в конструкторе модели. У `notLessThan` между шкалами сравниваются их поля
  -   `value`: `require(max.value >= min.value)`.
  +   `value`: `require(max.value >= min.value)`. Граница, кроме −1, 0, 1 и 2, — константа над классом (KT-CLASS-3
  +   стандарта): `private const val VALUE_MAX: Int = 100`; у варианта `oneOf` имя начинается с варианта —
  +   `DAY_VALUE_MAX`.
  ```
- [ ] 7. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*' --tests '*RequireCodeSpec*'` — `BUILD SUCCESSFUL`
- [ ] 8. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` ничего не выводит: константы закрытые
- [ ] 9. Запустить `kotlin/gradlew -p kotlin :generator:check :models:check` — `BUILD SUCCESSFUL`
- [ ] 10. Коммит — тест, код и документация вместе

### Задача 8: описания и `@Release` помещаются в строку
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/DocumentationAnnotations.kt` — разбивка описания, `@Release` без версии
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt` — длинное описание, `@Release` одной строкой

- [ ] 1. Падающий тест: описание длиннее строки — по частям, два аргумента `@Release` — одной строкой

  `KotlinOutputSpec.kt`
  ```diff
  -            arg1 = "документация — аннотация типа и поля, текст в ней совпадает с исходным",
  +            arg1 = "документация — аннотация типа и поля, текст в ней совпадает с исходным, длинный — по частям",
  ```
  `KotlinOutputSpecData.kt`
  ```diff
   const val NOTE_BEHAVIOR = "### Цена\n\nПоказывает ${'$'}5 · 100 % в \"\"\"кавычках\"\"\"."
  +const val TITLE_DESCRIPTION = "Текст заметки: одна строка без переносов и разметки. Длинный текст обрезается " +
  +    "многоточием в конце строки"
   const val NOTE_TEXT = """// Сгенерировано из contracts/: не править.
  ```
  ```diff
   public data class Note(
  -    @Documentation(description = "Текст заметки")
  +    @Documentation(description = "Текст заметки: одна строка без переносов и разметки. Длинный текст обрезается " +
  +    "многоточием в конце строки")
       @Release(
  ```
  ```diff
           version = "1.5",
       )
  -    @Release(
  -        platform = Platform.FIGMA,
  -        status = ReleaseStatus.WILL_NOT_BE_RELEASED,
  -    )
  +    @Release(platform = Platform.FIGMA, status = ReleaseStatus.WILL_NOT_BE_RELEASED)
       @SerialName("title")
  ```
  ```diff
                   documentation = Documentation(
  -                    description = "Текст заметки",
  +                    description = TITLE_DESCRIPTION,
                       releases = listOf(
  ```
- [ ] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — падает «вывод: документация — …», `AssertionFailedError`: описание одной строкой
- [ ] 3. Минимальный код: `DocumentationAnnotations.kt`
  ```diff
   import com.squareup.kotlinpoet.AnnotationSpec
  +import com.squareup.kotlinpoet.CodeBlock
  +import com.squareup.kotlinpoet.joinToCode
   import io.github.nakulov.uidesign.generator.linking.Documentation
  ```
  ```diff
  -private const val DESCRIPTION_FORMAT = "description·=·%S"
  +private const val DESCRIPTION_FORMAT = "description·=·%L"
  ```
  ```diff
   private const val VERSION_FORMAT = "version·=·%S"
  +private const val MEMBER_SEPARATOR = ",·"
  +private const val PART_SEPARATOR = "·+\n"
   private const val DOLLAR = "$"
  ```
  ```diff
   private const val RAW_QUOTES_CODE = "\${\"\\\"\\\"\\\"\"}"
  +
  +// Часть описания вместе с отступом, `description = `, кавычками и ` +` помещается в 120 символов (KT-FMT-12). Разрыв —
  +// после пробела; слово длиннее части остаётся целым.
  +private val DESCRIPTION_PART = Regex(pattern = "[\\s\\S]{1,88}(?:\\s|$)|\\s*\\S+\\s?")
  ```
  ```diff
  -            .addMember(DESCRIPTION_FORMAT, description)
  +            .addMember(DESCRIPTION_FORMAT, getDescription(description))
  ```
  ```diff
  +    private fun getDescription(text: String): CodeBlock = DESCRIPTION_PART.findAll(text)
  +        .map { part -> CodeBlock.of(KotlinNames.STRING_FORMAT, part.value) }
  +        .toList()
  +        .joinToCode(separator = PART_SEPARATOR)
  +
       // В сырой строке `\` не экранирует: `$` и `"""` — вставкой константы; `·` KotlinPoet заменил бы пробелом.
  ```
  Функция `getRelease` — целиком:
  ```kotlin
      private fun getRelease(release: Release): AnnotationSpec {
          val platform = CodeBlock.of(
              PLATFORM_FORMAT,
              names.getDocumentationClass(PLATFORM_CLASS),
              KotlinNames.toConstant(release.platform),
          )
          val status = CodeBlock.of(
              STATUS_FORMAT,
              names.getDocumentationClass(STATUS_CLASS),
              KotlinNames.toConstant(release.status),
          )
          val builder = AnnotationSpec.builder(names.getDocumentationClass(RELEASE_CLASS))
          val version = release.version
          // Каждый член аннотации KotlinPoet пишет с новой строки; два аргумента — одной строкой (KT-FMT-11), поэтому
          // без версии член один.
          if (version == null) {
              builder.addMember(listOf(platform, status).joinToCode(separator = MEMBER_SEPARATOR))
          } else {
              builder.addMember(platform)
                  .addMember(status)
                  .addMember(VERSION_FORMAT, version)
          }
          return builder.build()
      }
  ```
- [ ] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — `BUILD SUCCESSFUL`
- [ ] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` ничего не выводит
- [ ] 6. Запустить `kotlin/gradlew -p kotlin :generator:check :models:check` — `BUILD SUCCESSFUL`
- [ ] 7. Коммит — тест и код вместе

### Задача 9: перенос звеньев и аргументов
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `RequireCode.kt` — звено с новой строки; `RegistrationEmitter.kt:21`, `SerializerEmitter.kt:19` — аргументы; `SampleRoles.kt:19`, `:90` — тестовая роль
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `RequireCodeSpecData.kt`, `KotlinOutputSpecData.kt`, `SamplesSpecOutputSpecData.kt` — новый вид вывода

- [ ] 1. Падающий тест: одно звено в строке, три аргумента — столбиком, два — одной строкой

  `RequireCodeSpecData.kt`
  ```diff
  -const val SHARED_ORDER_CODE =
  -    "require((max?.value?.toDouble() ?: Double.POSITIVE_INFINITY) >= min.value.toDouble()) { \"max: меньше min\" }\n"
  +const val SHARED_ORDER_CODE = "require((max?.value\n    ?.toDouble() ?: Double.POSITIVE_INFINITY) >= min.value\n" +
  +    "    .toDouble()) { \"max: меньше min\" }\n"
   const val VARIANT_ORDER_CODE = "require(((max as? io.github.nakulov.uidesign.components.text.MaxLines.Count)" +
  -    "?.value?.toDouble() ?: Double.POSITIVE_INFINITY) >= ((min as? " +
  -    "io.github.nakulov.uidesign.components.text.MaxLines.Count)?.value?.toDouble() ?: Double.NEGATIVE_INFINITY))" +
  -    " { \"max: меньше min\" }\n"
  +    "?.value\n    ?.toDouble() ?: Double.POSITIVE_INFINITY) >= ((min as? " +
  +    "io.github.nakulov.uidesign.components.text.MaxLines.Count)?.value\n    ?.toDouble() ?: " +
  +    "Double.NEGATIVE_INFINITY)) { \"max: меньше min\" }\n"
  ```
  ```diff
  -const val NAMED_ORDER_CODE = "require(high.value.toDouble() >= low.value.toDouble()) { \"high: меньше low\" }\n"
  +const val NAMED_ORDER_CODE =
  +    "require(high.value\n    .toDouble() >= low.value\n    .toDouble()) { \"high: меньше low\" }\n"
  ```
  ```diff
   const val SEVERAL_VARIANTS_ORDER_CODE = "require(((max as? io.github.nakulov.uidesign.components.text.Length.Count)" +
  -    "?.value?.toDouble() ?: (max as? io.github.nakulov.uidesign.components.text.Length.Share)?.value?.value?" +
  -    ".toDouble() ?: (max as? io.github.nakulov.uidesign.components.text.Length.Box)?.value?.toDouble() ?: " +
  -    "Double.POSITIVE_INFINITY) >= min.toDouble()) { \"max: меньше min\" }\n"
  +    "?.value\n    ?.toDouble() ?: (max as? io.github.nakulov.uidesign.components.text.Length.Share)?.value\n" +
  +    "    ?.value\n    ?.toDouble() ?: (max as? io.github.nakulov.uidesign.components.text.Length.Box)?.value\n" +
  +    "    ?.toDouble() ?: Double.POSITIVE_INFINITY) >= min.toDouble()) { \"max: меньше min\" }\n"
  ```
  `KotlinOutputSpecData.kt`
  ```diff
  -public object TintSerializer : RoleSerializer<Tint>(
  -    serialName = "foundation/color/Tint",
  -    roleClass = Tint::class,
  -)
  +public object TintSerializer : RoleSerializer<Tint>(serialName = "foundation/color/Tint", roleClass = Tint::class)
   """
  ```
  ```diff
  -public object ComponentSerializer : BaseSerializer<Component>(
  -    serialName = "core/component/Component",
  -    baseClass = Component::class,
  -)
  +public object ComponentSerializer : BaseSerializer<Component>(serialName = "core/component/Component", baseClass = Component::class)
   """
  ```
  ```diff
   public inline fun <reified T : Component> UiDesignJsonBuilder.component() {
  -    implementation(base = Component::class, type = T::class, serializer = serializer<T>())
  +    implementation(
  +        base = Component::class,
  +        type = T::class,
  +        serializer = serializer<T>(),
  +    )
   }
  ```
  `SamplesSpecOutputSpecData.kt`
  ```diff
  -public data class SampleTint(
  +internal data class SampleTint(
       override val name: String,
   ) : Tint {
       override val `value`: ColorValue
  -        get() = throw UnsupportedOperationException("образцы проверяют только имена ролей")
  +        get() = throw UnsupportedOperationException(/* message = */ "образцы проверяют только имена ролей")
   }
  ```
- [ ] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*RequireCodeSpec*' --tests '*KotlinOutputSpec*' --tests '*SamplesSpecOutputSpec*'` — падают случаи с этими текстами в трёх спеках, `AssertionFailedError`: прежний перенос
- [ ] 3. Минимальный код

  `RequireCode.kt`
  ```diff
  -private const val VALUE_FORMAT = "%N%Lvalue%LtoDouble()"
  -private const val VARIANT_FORMAT = "(%N·as?·%T)%L?.toDouble()"
  +private const val VALUE_FORMAT = "%N%Lvalue\n%LtoDouble()"
  +private const val VARIANT_FORMAT = "(%N·as?·%T)%L\n?.toDouble()"
   private const val VALUE_STEP = "?.value"
  +private const val WRAPPED_VALUE_STEP = "?.value\n?.value"
  ```
  ```diff
               type in NUMBERS -> VALUE_STEP
  -            type is TypeUse.Declared && isNumberWrapper(type) -> VALUE_STEP + VALUE_STEP
  +            type is TypeUse.Declared && isNumberWrapper(type) -> WRAPPED_VALUE_STEP
               else -> return null
  ```
  `RegistrationEmitter.kt`
  ```diff
   private const val IMPLEMENTATION_FORMAT =
  -    "implementation(base·=·%T::class,·type·=·%T::class,·serializer·=·%M<%T>())"
  +    "implementation(\n⇥base·=·%T::class,\ntype·=·%T::class,\nserializer·=·%M<%T>(),\n⇤)\n"
  ```
  ```diff
               .receiver(names.getJsonClass(BUILDER))
  -            .addStatement(
  +            .addCode(
                   IMPLEMENTATION_FORMAT,
  ```
  `SerializerEmitter.kt`
  ```diff
  -private const val REGISTERED_FORMAT = "\n⇥serialName·=·%S,\n%N·=·%T::class,\n⇤"
  +private const val REGISTERED_FORMAT = "serialName·=·%S,·%N·=·%T::class"
  ```
  `SampleRoles.kt`
  ```diff
  -private const val THROW_FORMAT = "throw·%T(%S)"
  +private const val THROW_FORMAT = "throw·%T(/*·message·=·*/·%S)"
  ```
  ```diff
           return TypeSpec.classBuilder(getSampleRoleClass(role))
  -            .addModifiers(KModifier.DATA)
  +            .addModifiers(KModifier.INTERNAL, KModifier.DATA)
  ```
- [ ] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*RequireCodeSpec*' --tests '*KotlinOutputSpec*' --tests '*SamplesSpecOutputSpec*'` — `BUILD SUCCESSFUL`
- [ ] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` ничего не выводит
- [ ] 6. Запустить `kotlin/gradlew -p kotlin :generator:check :models:check` — `BUILD SUCCESSFUL`
- [ ] 7. Коммит — тест и код вместе

### Задача 10: detekt по коду `models`
- Создать: `kotlin/detekt-project.yml` — настройки detekt проекта поверх стандарта
- Изменить: `kotlin/models/build.gradle.kts:136` — конфиг вместо исключения

Тест: не применим — настройка сборки; проверка — сам detekt.

- [ ] 1. Создать `kotlin/detekt-project.yml`
  ```yaml
  # Настройки detekt проекта — поверх стандарта (standards.kotlin): подключены в :models, где detekt проверяет и
  # сгенерированный код.
  # Список масок заменяет список стандарта, поэтому первые две маски — его testFiles, третья — сгенерированные спеки.

  complexity:
    TooManyFunctions:
      excludes: &testFiles ['**/src/test/**', '**/src/*Test/**', '**/build/generated/**/*Test/**']

  ktlint:
    ClassSignature:
      excludes: *testFiles

  standards:
    BehaviorSpecOnly:
      includes: *testFiles
    SpecDataContent:
      includes: *testFiles
    StubsInMockBlock:
      includes: *testFiles
  ```
- [ ] 2. Снять исключение в `kotlin/models/build.gradle.kts`
  ```diff
  -// Сгенерированный код detekt не проверяет: его вид задаёт KotlinPoet, правила вывода — генератор и его тесты.
  -tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
  -    exclude { element ->
  -        listOf(generatedDir, generatedTestDir).any { dir ->
  -            element.file
  -                .startsWith(
  -                    dir.get()
  -                        .asFile,
  -                )
  -        }
  -    }
  +// Сгенерированный код detekt проверяет наравне с рукописным: находка в build/ правится в генераторе.
  +detekt {
  +    config.from(
  +        rootProject.layout
  +            .projectDirectory
  +            .file(/* path = */ "detekt-project.yml"),
  +    )
   }
  ```
- [ ] 3. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`, находок detekt нет; падение назовёт правило и файл в `kotlin/models/build/generated/` — правится эмиттер
- [ ] 4. Коммит

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: временно заменить в `DESCRIPTION_PART` `{1,88}` на `{1,200}` — `kotlin/gradlew -p kotlin :models:check` падает на detekt: строка длиннее 120 символов в файле из `kotlin/models/build/generated/`; правку отменить
- [ ] Крайние случаи: границы 0 и 1 остаются числом в условии; у одноимённых полей вариантов разные константы; описание короче строки не разбивается
- [ ] Документация: `docs/project/contracts/format.md` — «Границы чисел»

## PR 6: сгенерированную отрисовку проверяет detekt
**Объём:** `RenderEmitter` — функция `Render`; шесть файлов `emitting/` — интерфейс, спека, тестовые роли; их спеки; `kotlin/detekt-project.yml` и `kotlin/renderers/build.gradle.kts` — detekt без исключения; `architecture/README.md`, `format.md`; `check.yml`, `docs/project/README.md` — вход сборки в CI; ≈ 16 файлов

### Задача 11: `Render` — ветка в одну строку
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/RenderEmitter.kt` — `Render`, функции реализаций и `<База>RenderContext`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `RenderersEmitter.kt` — только интерфейс; `RenderersOutput.kt` — два файла на базу; `KotlinNames.kt` — `getRenderContextClass`; `RenderersSpecOutput.kt:143` — константа `RENDER`
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/`: `GeneratorSpecData.kt`, `emitting/RenderersOutputSpecData.kt` — ожидаемый `Render` и файл контекста
- Изменить: `docs/project/contracts/format.md:699` — пример `Render`

- [ ] 1. Падающий тест: `Render` вызывает функцию реализации, общие аргументы — в контексте

  `RenderersOutputSpecData.kt`
  ```diff
   const val RENDERERS_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderers.kt"
  +const val RENDER_CONTEXT_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderContext.kt"
  ```
  `COMPONENT_RENDERERS_TEXT`, тело `Render` и всё после него; за ним — `RENDER_CONTEXT_TEXT`
  ```diff
   ) {
  +    val context = ComponentRenderContext(modifier = modifier, interactionConsumer = interactionConsumer)
       when (component) {
  -        is Box -> Box(
  -            component,
  -            modifier,
  -            interactionConsumer,
  -        )
  -        is Card -> Card(
  -            component,
  -            modifier,
  -            interactionConsumer,
  -        )
  -        else -> Other(
  -            component,
  -            modifier,
  -            interactionConsumer,
  -        )
  +        is Box -> RenderBox(component, context)
  +        is Card -> RenderCard(component, context)
  +        else -> RenderOther(component, context)
       }
   }
  +
  +@Composable
  +private fun ComponentRenderers.RenderBox(component: Box, context: ComponentRenderContext) {
  +    Box(
  +        component,
  +        context.modifier,
  +        context.interactionConsumer,
  +    )
  +}
  +
  +@Composable
  +private fun ComponentRenderers.RenderCard(component: Card, context: ComponentRenderContext) {
  +    Card(
  +        component,
  +        context.modifier,
  +        context.interactionConsumer,
  +    )
  +}
  +
  +@Composable
  +private fun ComponentRenderers.RenderOther(component: Component, context: ComponentRenderContext) {
  +    Other(
  +        component,
  +        context.modifier,
  +        context.interactionConsumer,
  +    )
  +}
  +"""
  +const val RENDER_CONTEXT_TEXT = """// Сгенерировано из contracts/: не править.
  +package io.github.nakulov.uidesign.core.component
  +
  +import androidx.compose.ui.Modifier
  +import io.github.nakulov.uidesign.runtime.Interaction
  +
  +internal data class ComponentRenderContext(
  +    public val modifier: Modifier,
  +    public val interactionConsumer: (Interaction) -> Unit,
  +)
   """
  ```
  `OTHER_RENDERERS_TEXT`
  ```diff
   ) {
  +    val context = ComponentRenderContext(modifier = modifier, interactionConsumer = interactionConsumer)
       when (component) {
  -        else -> Other(
  -            component,
  -            modifier,
  -            interactionConsumer,
  -        )
  +        else -> RenderOther(component, context)
       }
   }
  +
  +@Composable
  +private fun ComponentRenderers.RenderOther(component: Component, context: ComponentRenderContext) {
  +    Other(
  +        component,
  +        context.modifier,
  +        context.interactionConsumer,
  +    )
  +}
   """
  ```
  ```diff
   internal fun makeComponentRenderersFiles(): List<TextFile> {
  -    return listOf(TextFile(path = RENDERERS_PATH, text = COMPONENT_RENDERERS_TEXT))
  +    return listOf(
  +        TextFile(path = RENDER_CONTEXT_PATH, text = RENDER_CONTEXT_TEXT),
  +        TextFile(path = RENDERERS_PATH, text = COMPONENT_RENDERERS_TEXT),
  +    )
   }

   internal fun makeOtherRenderersFiles(): List<TextFile> {
  -    return listOf(TextFile(path = RENDERERS_PATH, text = OTHER_RENDERERS_TEXT))
  +    return listOf(
  +        TextFile(path = RENDER_CONTEXT_PATH, text = RENDER_CONTEXT_TEXT),
  +        TextFile(path = RENDERERS_PATH, text = OTHER_RENDERERS_TEXT),
  +    )
   }
  ```
  `GeneratorSpecData.kt`, текст `ComponentRenderers.kt` для `Box`; за ним — `BOX_RENDER_CONTEXT_KOTLIN`
  ```diff
   ) {
  +    val context = ComponentRenderContext(modifier = modifier, interactionConsumer = interactionConsumer)
       when (component) {
  -        is Box -> Box(
  -            component,
  -            modifier,
  -            interactionConsumer,
  -        )
  -        else -> Other(
  -            component,
  -            modifier,
  -            interactionConsumer,
  -        )
  +        is Box -> RenderBox(component, context)
  +        else -> RenderOther(component, context)
       }
   }
  +
  +@Composable
  +private fun ComponentRenderers.RenderBox(component: Box, context: ComponentRenderContext) {
  +    Box(
  +        component,
  +        context.modifier,
  +        context.interactionConsumer,
  +    )
  +}
  +
  +@Composable
  +private fun ComponentRenderers.RenderOther(component: Component, context: ComponentRenderContext) {
  +    Other(
  +        component,
  +        context.modifier,
  +        context.interactionConsumer,
  +    )
  +}
  +"""
  +const val BOX_RENDER_CONTEXT_KOTLIN = """// Сгенерировано из contracts/: не править.
  +package io.github.nakulov.uidesign.core.component
  +
  +import androidx.compose.ui.Modifier
  +import io.github.nakulov.uidesign.runtime.Interaction
  +
  +internal data class ComponentRenderContext(
  +    public val modifier: Modifier,
  +    public val interactionConsumer: (Interaction) -> Unit,
  +)
   """
  ```
  ```diff
   internal fun makeRenderersOutput(): List<TextFile> {
       return listOf(
  +        TextFile(
  +            path = "io/github/nakulov/uidesign/core/component/ComponentRenderContext.kt",
  +            text = BOX_RENDER_CONTEXT_KOTLIN,
  +        ),
           TextFile(
               path = "io/github/nakulov/uidesign/core/component/ComponentRenderers.kt",
  ```
- [ ] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*RenderersOutputSpec*' --tests '*GeneratorSpec*'` — падают случаи с базовой моделью в `RenderersOutputSpec` (`AssertionFailedError`: нет файла контекста) и случай отрисовки в `GeneratorSpec` (`MockKException`: форматтер вызван с другим выводом)
- [ ] 3. Код: `RenderEmitter.kt`
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.FunSpec
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.PropertySpec
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration

  private const val CONTEXT_PARAMETER = "context"
  private const val CONTEXT_FORMAT = "val·%N·=·%T(%N·=·%N,·%N·=·%N)\n"
  private const val WHEN_FORMAT = "when·(%N)·{\n⇥"
  private const val BRANCH_FORMAT = "is·%T·->·%N(%N,·%N)\n"
  private const val ELSE_FORMAT = "else·->·%N(%N,·%N)\n"
  private const val END_FORMAT = "⇤}\n"
  private const val CALL_FORMAT = "%N(\n⇥%N,\n%N.%N,\n%N.%N,\n⇤)\n"

  // Выбор функции отрисовки по классу модели (docs/project/contracts/format.md, «Типы в коде»). `Render` — расширение,
  // а не метод интерфейса: выбор нельзя переопределить и потерять компонент. На реализацию — ветка в одну строку и своя
  // функция: `Render` не растёт на шесть строк с каждым компонентом (KT-FUN-7). Общие аргументы — в
  // `<База>RenderContext`.
  internal class RenderEmitter(
      private val names: KotlinNames,
      private val renderers: RenderersEmitter,
  ) {

      companion object {

          const val RENDER = "Render"
      }

      fun getContext(base: Declaration.BaseType): TypeSpec {
          val parameters = renderers.getContextParameters()
          val constructor = FunSpec.constructorBuilder()
              .addParameters(parameters)
              .build()
          val properties = parameters.map { parameter ->
              PropertySpec.builder(parameter.name, parameter.type)
                  .initializer(KotlinNames.NAME_FORMAT, parameter.name)
                  .build()
          }
          return TypeSpec.classBuilder(names.getRenderContextClass(base.name))
              .addModifiers(KModifier.INTERNAL, KModifier.DATA)
              .primaryConstructor(constructor)
              .addProperties(properties)
              .build()
      }

      // `Render` и функции реализаций, которые он вызывает, — в порядке веток.
      fun getFunctions(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): List<FunSpec> {
          val branches = implementations.map { implementation ->
              val name = implementation.name
              getBranch(
                  base,
                  name.simple,
                  names.getClassName(name),
              )
          }
          val other = getBranch(
              base,
              RenderersEmitter.OTHER,
              names.getClassName(base.name),
          )
          return listOf(getRender(base, implementations)) + branches + other
      }

      private fun getRender(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): FunSpec {
          val component = renderers.getComponentParameter(base)
          val modifier = RenderersEmitter.MODIFIER_PARAMETER
          val consumer = RenderersEmitter.CONSUMER_PARAMETER
          val code = CodeBlock.builder()
              .add(
                  CONTEXT_FORMAT,
                  CONTEXT_PARAMETER,
                  names.getRenderContextClass(base.name),
                  modifier,
                  modifier,
                  consumer,
                  consumer,
              )
              .add(WHEN_FORMAT, component)
          implementations.forEach { implementation ->
              val name = implementation.name
              code.add(
                  BRANCH_FORMAT,
                  names.getClassName(name),
                  getBranchName(name.simple),
                  component,
                  CONTEXT_PARAMETER,
              )
          }
          code.add(
              ELSE_FORMAT,
              getBranchName(RenderersEmitter.OTHER),
              component,
              CONTEXT_PARAMETER,
          )
              .add(END_FORMAT)
          return FunSpec.builder(RENDER)
              .addAnnotation(KotlinNames.COMPOSABLE)
              .receiver(names.getRenderersClass(base.name))
              .addParameters(renderers.getParameters(base, names.getClassName(base.name)))
              .addCode(code.build())
              .build()
      }

      private fun getBranch(
          base: Declaration.BaseType,
          simple: String,
          type: ClassName,
      ): FunSpec {
          val component = renderers.getComponentParameter(base)
          return FunSpec.builder(getBranchName(simple))
              .addModifiers(KModifier.PRIVATE)
              .addAnnotation(KotlinNames.COMPOSABLE)
              .receiver(names.getRenderersClass(base.name))
              .addParameter(component, type)
              .addParameter(CONTEXT_PARAMETER, names.getRenderContextClass(base.name))
              .addCode(
                  CALL_FORMAT,
                  simple,
                  component,
                  CONTEXT_PARAMETER,
                  RenderersEmitter.MODIFIER_PARAMETER,
                  CONTEXT_PARAMETER,
                  RenderersEmitter.CONSUMER_PARAMETER,
              )
              .build()
      }

      // `Box` → `RenderBox`.
      private fun getBranchName(simple: String): String = "$RENDER$simple"
  }
  ```
- [ ] 4. Код: интерфейс отдельно от `Render`

  `KotlinNames.kt`
  ```diff
   private const val RENDERERS_SUFFIX = "Renderers"
  +private const val CONTEXT_SUFFIX = "RenderContext"
  ```
  ```diff
       fun getRenderersClass(name: Name): ClassName = ClassName(getPackage(name), "${name.simple}$RENDERERS_SUFFIX")

  +    // Общие аргументы функций отрисовки: `Component` → `ComponentRenderContext` в пакете `Component`.
  +    fun getRenderContextClass(name: Name): ClassName = ClassName(getPackage(name), "${name.simple}$CONTEXT_SUFFIX")
  +
  ```
  `RenderersEmitter.kt` — удалить импорт `com.squareup.kotlinpoet.CodeBlock`, константы `WHEN_FORMAT`, `BRANCH_FORMAT`, `ELSE_FORMAT`, `END_FORMAT`, `RENDER` и функцию `getRender`
  ```diff
   // реализацию и `Other` для реализаций продукта. Значений по умолчанию у параметров нет: забытый `modifier` или
  -// обработчик не компилируется. `Render` — расширение, а не метод интерфейса: выбор нельзя переопределить и потерять
  -// компонент.
  +// обработчик не компилируется.
   internal class RenderersEmitter(
  ```
  Функцию `getParameters` заменить; тело `listOf` со строк `MODIFIER_PARAMETER` и ниже остаётся у `getContextParameters`:
  ```diff
       // Модель, `modifier` от родителя (`weight` из `RowScope`) и обработчик взаимодействий — в этом порядке.
  -    fun getParameters(base: Declaration.BaseType, type: ClassName): List<ParameterSpec> = listOf(
  -        ParameterSpec.builder(getComponentParameter(base), type)
  -            .build(),
  +    fun getParameters(base: Declaration.BaseType, type: ClassName): List<ParameterSpec> {
  +        val component = ParameterSpec.builder(getComponentParameter(base), type)
  +            .build()
  +        return listOf(component) + getContextParameters()
  +    }
  +
  +    // Параметры, одинаковые у функций всех реализаций.
  +    fun getContextParameters(): List<ParameterSpec> = listOf(
           ParameterSpec.builder(MODIFIER_PARAMETER, KotlinNames.MODIFIER)
               .build(),
  ```
  `RenderersOutput.kt`
  ```diff
  -// Вывод для модуля renderers: на базовую модель — файл `<База>Renderers.kt` с интерфейсом отрисовки и `Render`;
  -// файлы — по пути: вывод детерминирован.
  +// Вывод для модуля renderers: на базовую модель — файл `<База>Renderers.kt` с интерфейсом отрисовки и `Render` и файл
  +// `<База>RenderContext.kt` с его общими аргументами; файлы — по пути: вывод детерминирован.
  ```
  ```diff
       private val renderers = RenderersEmitter(names)
  +    private val render = RenderEmitter(names, renderers)
       private val implementations = BaseImplementations(declarations)

       fun makeFiles(): List<TextFile> = declarations.filterIsInstance<Declaration.BaseType>()
  -        .map { base -> makeFile(base) }
  +        .flatMap { base -> listOf(makeRenderersFile(base), makeContextFile(base)) }
           .sortedBy { file -> file.path }

  -    private fun makeFile(base: Declaration.BaseType): TextFile {
  +    private fun makeRenderersFile(base: Declaration.BaseType): TextFile {
           val found = implementations.getImplementations(base)
           val renderersClass = names.getRenderersClass(base.name)
           val spec = files.makeSpec(renderersClass.packageName, renderersClass.simpleName)
               .addType(renderers.getInterface(base, found))
  -            .addFunction(renderers.getRender(base, found))
  +        render.getFunctions(base, found)
  +            .forEach { function -> spec.addFunction(function) }
  +        return files.toTextFile(spec.build())
  +    }
  +
  +    private fun makeContextFile(base: Declaration.BaseType): TextFile {
  +        val contextClass = names.getRenderContextClass(base.name)
  +        val spec = files.makeSpec(contextClass.packageName, contextClass.simpleName)
  +            .addType(render.getContext(base))
               .build()
           return files.toTextFile(spec)
  ```
  `RenderersSpecOutput.kt`
  ```diff
  -        MemberName(names.getPackage(base.name), RenderersEmitter.RENDER),
  +        MemberName(names.getPackage(base.name), RenderEmitter.RENDER),
  ```
- [ ] 5. Документация: `docs/project/contracts/format.md`, «Типы в коде», пример `Render`
  ```diff
   fun ComponentRenderers.Render(component: Component, modifier: Modifier, interactionConsumer: (Interaction) -> Unit) {
  +    val context = ComponentRenderContext(modifier = modifier, interactionConsumer = interactionConsumer)
       when (component) {
  -        is Text -> Text(component, modifier, interactionConsumer)
  -        else -> Other(component, modifier, interactionConsumer)
  +        is Text -> RenderText(component, context)
  +        else -> RenderOther(component, context)
       }
   }
  ```
  После блока кода, перед «Именованный тип становится обёрткой…», — абзац:
  ```markdown
  `RenderText` и `RenderOther` — закрытые функции того же файла: вызывают `Text` и `Other` с аргументами из `context`.
  ```
- [ ] 6. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*RenderersOutputSpec*' --tests '*GeneratorSpec*'` — `BUILD SUCCESSFUL`
- [ ] 7. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` ничего не выводит: новые типы и функции закрытые
- [ ] 8. Запустить `kotlin/gradlew -p kotlin :generator:check :renderers:check` — `BUILD SUCCESSFUL`
- [ ] 9. Коммит — тест, код и документация вместе

### Задача 12: спека отрисовки — один `withGivens`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/`: `RenderersSpecOutput.kt` — случай в одну строку; `SampleRoles.kt` — объект `SampleJson`; `RenderCallsEmitter.kt` — `internal`
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/`: `GeneratorSpecData.kt`, `emitting/RenderersSpecOutputSpecData.kt` — новый вид спеки

- [ ] 1. Падающий тест: случай образца — одна строка, роли — в `SampleJson`

  `RenderersSpecOutputSpecData.kt`
  ```diff
   const val SAMPLE_TINT_PATH = "io/github/nakulov/uidesign/SampleTint.kt"
  +const val SAMPLE_JSON_PATH = "io/github/nakulov/uidesign/SampleJson.kt"
  ```
  Перед `RENDER_CALLS_TEXT`:
  ```kotlin
  const val SAMPLE_JSON_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign

  import io.github.nakulov.uidesign.foundation.color.tints
  import io.github.nakulov.uidesign.runtime.JsonPayload
  import kotlinx.serialization.json.Json

  internal object SampleJson {
      public val json: Json = UiDesignJson {
                  tints(
                      SampleTint(name = "warm"),
                      SampleTint(name = "cold"),
                  )
                  payload<JsonPayload>()
              }
  }
  """
  const val OTHER_SAMPLE_JSON_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign

  import io.github.nakulov.uidesign.runtime.JsonPayload
  import kotlinx.serialization.json.Json

  internal object SampleJson {
      public val json: Json = UiDesignJson {
                  payload<JsonPayload>()
              }
  }
  """
  ```
  В `RENDER_CALLS_TEXT` и `OTHER_RENDER_CALLS_TEXT`:
  ```diff
  -public interface ComponentRenderCalls {
  +internal interface ComponentRenderCalls {
  ```
  В `RENDERERS_BRIDGE_TEXT` и `OTHER_RENDERERS_BRIDGE_TEXT`:
  ```diff
  -public class ComponentRenderersBridge(
  +internal class ComponentRenderersBridge(
  ```
  Текст спеки с `Box` и `Card`:
  ```diff
   import io.github.nakulov.kotestkit.`when`
  +import io.github.nakulov.kotestkit.case
   import io.github.nakulov.kotestkit.then
  -import io.github.nakulov.uidesign.SampleTint
  -import io.github.nakulov.uidesign.UiDesignJson
  +import io.github.nakulov.kotestkit.withGivens
  +import io.github.nakulov.uidesign.SampleJson
   import io.github.nakulov.uidesign.composeOnce
  -import io.github.nakulov.uidesign.foundation.color.tints
   import io.github.nakulov.uidesign.readSample
   import io.github.nakulov.uidesign.runtime.Interaction
  -import io.github.nakulov.uidesign.runtime.JsonPayload
  ```
  ```diff
       isolationMode = IsolationMode.InstancePerRoot

  -    val json = UiDesignJson {
  -        tints(
  -            SampleTint(name = "warm"),
  -            SampleTint(name = "cold"),
  -        )
  -        payload<JsonPayload>()
  -    }
  +    val json = SampleJson.json
       val modifier: Modifier = object : Modifier.Element {}
       val interactionConsumer = mockk<(Interaction) -> Unit>()
       val calls = mockk<ComponentRenderCalls>(relaxUnitFun = true)
       val renderers = ComponentRenderersBridge(calls)
  -
  -    given(name = "components/box/samples/max.json") {
  -        val component = json.readSample<Component>(resource = "components/box/samples/max.json")
  -        `when` {
  -            composeOnce { renderers.Render(component, modifier, interactionConsumer) }
  -            then {
  -                verifySequence { calls.box(component, modifier, interactionConsumer) }
  -            }
  -        }
  +    val boxConsumer = { component: Component ->
  +        calls.box(
  +            component,
  +            modifier,
  +            interactionConsumer,
  +        )
       }
  -
  -    given(name = "components/card/samples/min.json") {
  -        val component = json.readSample<Component>(resource = "components/card/samples/min.json")
  -        `when` {
  -            composeOnce { renderers.Render(component, modifier, interactionConsumer) }
  -            then {
  -                verifySequence { calls.card(component, modifier, interactionConsumer) }
  -            }
  -        }
  +    val cardConsumer = { component: Component ->
  +        calls.card(
  +            component,
  +            modifier,
  +            interactionConsumer,
  +        )
       }

  -    given(name = "components/card/samples/wide.json") {
  -        val component = json.readSample<Component>(resource = "components/card/samples/wide.json")
  +    withGivens(
  +        nameFn = { case -> "Render: ${'$'}{case.arg1}" },
  +        case(arg1 = "components/box/samples/max.json", arg2 = boxConsumer),
  +        case(arg1 = "components/card/samples/min.json", arg2 = cardConsumer),
  +        case(arg1 = "components/card/samples/wide.json", arg2 = cardConsumer),
  +    ) { resource, callConsumer ->
  +        val component = json.readSample<Component>(resource)
           `when` {
  -            composeOnce { renderers.Render(component, modifier, interactionConsumer) }
  +            composeOnce {
  +                renderers.Render(
  +                    component,
  +                    modifier,
  +                    interactionConsumer,
  +                )
  +            }
               then {
  -                verifySequence { calls.card(component, modifier, interactionConsumer) }
  +                verifySequence {
  +                    callConsumer(component)
  +                }
               }
           }
  ```
  ```diff
           val component = object : Component by sample {}
           `when` {
  -            composeOnce { renderers.Render(component, modifier, interactionConsumer) }
  +            composeOnce {
  +                renderers.Render(
  +                    component,
  +                    modifier,
  +                    interactionConsumer,
  +                )
  +            }
               then {
  -                verifySequence { calls.other(component, modifier, interactionConsumer) }
  +                verifySequence {
  +                    calls.other(
  +                        component,
  +                        modifier,
  +                        interactionConsumer,
  +                    )
  +                }
               }
           }
  ```
  Текст спеки без реализаций:
  ```diff
   import androidx.compose.ui.Modifier
  -import io.github.nakulov.uidesign.UiDesignJson
  +import io.github.nakulov.uidesign.SampleJson
   import io.github.nakulov.uidesign.runtime.Interaction
  -import io.github.nakulov.uidesign.runtime.JsonPayload
  ```
  ```diff
  -    val json = UiDesignJson {
  -        payload<JsonPayload>()
  -    }
  +    val json = SampleJson.json
  ```
  `makeRenderSpecFiles`, `makeOtherSpecFiles`
  ```diff
   internal fun makeRenderSpecFiles(): List<TextFile> {
       return listOf(
  +        TextFile(path = SAMPLE_JSON_PATH, text = SAMPLE_JSON_TEXT),
           TextFile(path = SAMPLE_TINT_PATH, text = SAMPLE_TINT_TEXT),
  ```
  ```diff
   internal fun makeOtherSpecFiles(): List<TextFile> {
       return listOf(
  +        TextFile(path = SAMPLE_JSON_PATH, text = OTHER_SAMPLE_JSON_TEXT),
           TextFile(path = RENDER_CALLS_PATH, text = OTHER_RENDER_CALLS_TEXT),
  ```
  `GeneratorSpecData.kt`, перед `BOX_RENDER_CALLS_KOTLIN`
  ```kotlin
  const val BOX_SAMPLE_JSON_KOTLIN = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign

  import io.github.nakulov.uidesign.runtime.JsonPayload
  import kotlinx.serialization.json.Json

  internal object SampleJson {
      public val json: Json = UiDesignJson {
                  payload<JsonPayload>()
              }
  }
  """
  ```
  ```diff
  -public interface ComponentRenderCalls {
  +internal interface ComponentRenderCalls {
  ```
  ```diff
  -public class ComponentRenderersBridge(
  +internal class ComponentRenderersBridge(
  ```
  Текст спеки с `Box`:
  ```diff
   import io.github.nakulov.kotestkit.`when`
  +import io.github.nakulov.kotestkit.case
   import io.github.nakulov.kotestkit.then
  -import io.github.nakulov.uidesign.UiDesignJson
  +import io.github.nakulov.kotestkit.withGivens
  +import io.github.nakulov.uidesign.SampleJson
   import io.github.nakulov.uidesign.composeOnce
   import io.github.nakulov.uidesign.readSample
   import io.github.nakulov.uidesign.runtime.Interaction
  -import io.github.nakulov.uidesign.runtime.JsonPayload
  ```
  ```diff
  -    val json = UiDesignJson {
  -        payload<JsonPayload>()
  -    }
  +    val json = SampleJson.json
       val modifier: Modifier = object : Modifier.Element {}
       val interactionConsumer = mockk<(Interaction) -> Unit>()
       val calls = mockk<ComponentRenderCalls>(relaxUnitFun = true)
       val renderers = ComponentRenderersBridge(calls)
  +    val boxConsumer = { component: Component ->
  +        calls.box(
  +            component,
  +            modifier,
  +            interactionConsumer,
  +        )
  +    }

  -    given(name = "components/box/samples/min.json") {
  -        val component = json.readSample<Component>(resource = "components/box/samples/min.json")
  +    withGivens(
  +        nameFn = { case -> "Render: ${'$'}{case.arg1}" },
  +        case(arg1 = "components/box/samples/min.json", arg2 = boxConsumer),
  +    ) { resource, callConsumer ->
  +        val component = json.readSample<Component>(resource)
           `when` {
  -            composeOnce { renderers.Render(component, modifier, interactionConsumer) }
  +            composeOnce {
  +                renderers.Render(
  +                    component,
  +                    modifier,
  +                    interactionConsumer,
  +                )
  +            }
               then {
  -                verifySequence { calls.box(component, modifier, interactionConsumer) }
  +                verifySequence {
  +                    callConsumer(component)
  +                }
               }
           }
  ```
  Случай компонента продукта (`val component = object : Component by sample {}`) — та же замена `composeOnce` и `verifySequence { calls.other(…) }`, что в `RenderersSpecOutputSpecData.kt` выше.
  ```diff
   internal fun makeRenderersTestOutput(): List<TextFile> {
       return listOf(
  +        TextFile(path = "io/github/nakulov/uidesign/SampleJson.kt", text = BOX_SAMPLE_JSON_KOTLIN),
           TextFile(
               path = "io/github/nakulov/uidesign/core/component/ComponentRenderCalls.kt",
  ```
- [ ] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*RenderersSpecOutputSpec*' --tests '*GeneratorSpec*'` — падают случаи с базовой моделью в `RenderersSpecOutputSpec` (`AssertionFailedError`: нет `SampleJson.kt`) и случай отрисовки в `GeneratorSpec` (`MockKException`)
- [ ] 3. Код: тестовые роли и видимость

  `RenderCallsEmitter.kt`
  ```diff
           val builder = TypeSpec.interfaceBuilder(names.getCallsClass(base.name))
  +            .addModifiers(KModifier.INTERNAL)
  ```
  ```diff
           val builder = TypeSpec.classBuilder(names.getBridgeClass(base.name))
  +            .addModifiers(KModifier.INTERNAL)
               .primaryConstructor(constructor)
  ```
  `SampleRoles.kt`
  ```diff
   private const val JSON_PAYLOAD = "JsonPayload"
  +private const val JSON_OBJECT = "SampleJson"
  +private const val JSON_PROPERTY = "json"
  ```
  ```diff
       private val roles = declarations.filterIsInstance<Declaration.RoleType>()

  +    // Объект с `json` — для спеки, которой список ролей не помещается в 250 строк (KT-CLASS-10). Не функция данных
  +    // спеки: одна шкала цвета длиннее 40 строк (KT-FUN-7).
  +    fun getJsonClass(): ClassName = names.getRootClass(JSON_OBJECT)
  +
  +    fun getJsonObject(): TypeSpec {
  +        val json = PropertySpec.builder(JSON_PROPERTY, KotlinNames.JSON)
  +            .initializer(getJson())
  +            .build()
  +        return TypeSpec.objectBuilder(getJsonClass())
  +            .addModifiers(KModifier.INTERNAL)
  +            .addProperty(json)
  +            .build()
  +    }
  +
       fun getTypes(): List<TypeSpec> = roles.map { role -> getSampleRole(role) }
  ```
- [ ] 4. Код: `RenderersSpecOutput.kt`

  Константы формата
  ```diff
   private const val ELEMENT_CLASS = "Element"
  -private const val SPEC_FORMAT = "{\n⇥isolationMode·=·%T.InstancePerRoot\n\nval·json·=·%L\n" +
  +private const val CALL_CONSUMER = "callConsumer"
  +private const val CONSUMER_SUFFIX = "Consumer"
  +private const val SPEC_FORMAT = "{\n⇥isolationMode·=·%T.InstancePerRoot\n\nval·json·=·%T.json\n" +
       "val·modifier:·%T·=·object·:·%T·{}\nval·interactionConsumer·=·%M<%T>()\n" +
       "val·calls·=·%M<%T>(relaxUnitFun·=·true)\nval·renderers·=·%T(calls)\n%L⇤}"
  -private const val SAMPLE_FORMAT = "\ngiven(name·=·%S)·{\n⇥val·component·=·json.%M<%T>(resource·=·%S)\n%L"
  +private const val CONSUMER_FORMAT = "val·%N·=·{·component:·%T·->\n⇥%L⇤}\n"
  +private const val CALL_FORMAT = "calls.%N(\n⇥component,\nmodifier,\ninteractionConsumer,\n⇤)\n"
  +private const val SAMPLES_FORMAT = "\n%M(\n⇥nameFn·=·{·case·->·\"Render: \${case.arg1}\"·},\n%L⇤)·{·" +
  +    "resource,·%N·->\n⇥val·component·=·json.%M<%T>(resource)\n%L⇤}\n"
  +private const val CASE_FORMAT = "%M(arg1·=·%S,·arg2·=·%N),\n"
   private const val PRODUCT_FORMAT = "\ngiven(name·=·%S)·{\n⇥val·sample·=·json.%M<%T>(resource·=·%S)\n" +
  -    "val·component·=·object·:·%T·by·sample·{}\n%L"
  -private const val RENDER_FORMAT = "%M·{\n⇥%M·{·renderers.%M(component,·modifier,·interactionConsumer)·}\n" +
  -    "%M·{\n⇥%M·{·calls.%N(component,·modifier,·interactionConsumer)·}\n⇤}\n⇤}\n⇤}\n"
  +    "val·component·=·object·:·%T·by·sample·{}\n%L⇤}\n"
  +private const val RENDER_FORMAT = "%M·{\n⇥%M·{\n⇥renderers.%M(\n⇥component,\nmodifier,\n" +
  +    "interactionConsumer,\n⇤)\n⇤}\n%M·{\n⇥%M·{\n⇥%L⇤}\n⇤}\n⇤}\n"
  +private const val CALL_CONSUMER_FORMAT = "%N(component)\n"
  ```
  ```diff
   private const val ISOLATION_MODE_CLASS = "IsolationMode"
  +private const val WITH_GIVENS_FUNCTION = "withGivens"
  +private const val CASE_FUNCTION = "case"
   private const val WHEN_FUNCTION = "when"
  ```
  ```diff
   private val ISOLATION_MODE = ClassName(SPEC_PACKAGE, ISOLATION_MODE_CLASS)
  +private val WITH_GIVENS = MemberName(KOTESTKIT_PACKAGE, WITH_GIVENS_FUNCTION)
  +private val CASE = MemberName(KOTESTKIT_PACKAGE, CASE_FUNCTION)
   private val WHEN = MemberName(KOTESTKIT_PACKAGE, WHEN_FUNCTION)
  ```
  ```diff
  -// `readSample` и `composeOnce` — рукописные функции desktopTest, роли — тестовые, как в спеке образцов.
  +// Случай образца — одна строка: ожидаемый вызов — лямбда на реализацию. `readSample` и `composeOnce` — рукописные
  +// функции desktopTest, `json` с тестовыми ролями — объект `SampleJson`.
   internal class RenderersSpecOutput(
  ```
  Файлы и спека
  ```diff
           if (bases.isEmpty()) return emptyList()
  -        val roleFiles = roles.getTypes()
  -            .map { type -> makeFile(basePackage, type) }
  +        val roleTypes = roles.getTypes() + roles.getJsonObject()
  +        val roleFiles = roleTypes.map { type -> makeFile(basePackage, type) }
           val baseFiles = bases.flatMap { base -> makeBaseFiles(base) }
  ```
  ```diff
       private fun getSpec(base: Declaration.BaseType, found: List<Declaration.ObjectType>): TypeSpec {
  -        val baseClass = names.getClassName(base.name)
           val paths = getSamplePaths(found)
           val tests = CodeBlock.builder()
  -        paths.forEach { (path, implementation) ->
  -            tests.add(
  -                SAMPLE_FORMAT,
  -                path,
  -                readSample,
  -                baseClass,
  -                path,
  -                getRenderCheck(base, calls.getCallName(implementation.simple)),
  -            )
  +        if (paths.isNotEmpty()) {
  +            val (path, _) = paths.first()
  +            tests.add(getSampleCases(base, paths))
  +                .add(getProductCase(base, path))
           }
  -        paths.firstOrNull()?.let { (path, _) -> tests.add(getProductCase(base, path)) }
           return TypeSpec.classBuilder(names.getRenderersSpecClass(base.name))
  ```
  ```diff
                   ISOLATION_MODE,
  -                roles.getJson(),
  +                roles.getJsonClass(),
                   KotlinNames.MODIFIER,
  ```
  Перед комментарием «Класс объекта — не из библиотеки…» добавить:
  ```kotlin
      private fun getSampleCases(base: Declaration.BaseType, paths: List<Pair<String, Name>>): CodeBlock {
          val baseClass = names.getClassName(base.name)
          val consumers = CodeBlock.builder()
          paths.map { (_, implementation) -> implementation.simple }
              .distinct()
              .forEach { simple ->
                  consumers.add(
                      CONSUMER_FORMAT,
                      getConsumerName(simple),
                      baseClass,
                      getCall(simple),
                  )
              }
          val cases = CodeBlock.builder()
          paths.forEach { (path, implementation) ->
              cases.add(
                  CASE_FORMAT,
                  CASE,
                  path,
                  getConsumerName(implementation.simple),
              )
          }
          val test = CodeBlock.of(
              SAMPLES_FORMAT,
              WITH_GIVENS,
              cases.build(),
              CALL_CONSUMER,
              readSample,
              baseClass,
              getRenderCheck(base, CodeBlock.of(CALL_CONSUMER_FORMAT, CALL_CONSUMER)),
          )
          return consumers.add(test)
              .build()
      }
  ```
  ```diff
               baseClass,
  -            getRenderCheck(base, calls.getCallName(RenderersEmitter.OTHER)),
  +            getRenderCheck(base, getCall(RenderersEmitter.OTHER)),
           )
       }

  -    private fun getRenderCheck(base: Declaration.BaseType, call: String): CodeBlock = CodeBlock.of(
  +    private fun getCall(simple: String): CodeBlock = CodeBlock.of(CALL_FORMAT, calls.getCallName(simple))
  +
  +    // Ожидаемый вызов реализации `Box` — `boxConsumer` (KT-NAME-11).
  +    private fun getConsumerName(simple: String): String = "${calls.getCallName(simple)}$CONSUMER_SUFFIX"
  +
  +    private fun getRenderCheck(base: Declaration.BaseType, call: CodeBlock): CodeBlock = CodeBlock.of(
           RENDER_FORMAT,
  ```
- [ ] 5. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*RenderersSpecOutputSpec*' --tests '*GeneratorSpec*'` — `BUILD SUCCESSFUL`
- [ ] 6. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` ничего не выводит
- [ ] 7. Запустить `kotlin/gradlew -p kotlin :generator:check :renderers:check` — `BUILD SUCCESSFUL`: сгенерированная спека проверяет каждый образец
- [ ] 8. Коммит — тест и код вместе

### Задача 13: detekt и явный `public` в `renderers`
- Изменить: `kotlin/renderers/build.gradle.kts:91`, `:140` — `explicitApi()`, конфиг вместо исключения
- Изменить: `kotlin/detekt-project.yml` — имена `@Composable`-функций
- Изменить: `docs/project/architecture/README.md` — правило и отступление

Тест: не применим — настройка сборки; проверка — компилятор и detekt.

- [ ] 1. `kotlin/detekt-project.yml`
  ```diff
  -# Настройки detekt проекта — поверх стандарта (standards.kotlin): подключены в :models, где detekt проверяет и
  -# сгенерированный код.
  +# Настройки detekt проекта — поверх стандарта (standards.kotlin): подключены в :models и :renderers, где detekt
  +# проверяет и сгенерированный код. Причины — docs/project/architecture/README.md, «Правила».
   # Список масок заменяет список стандарта, поэтому первые две маски — его testFiles, третья — сгенерированные спеки.
  ```
  ```diff
       excludes: &testFiles ['**/src/test/**', '**/src/*Test/**', '**/build/generated/**/*Test/**']

  +naming:
  +  FunctionNaming: # Отступление KT-NAME-6: @Composable-функция без результата — PascalCase, как в правилах API Compose
  +    ignoreAnnotated: ['Composable']
  +
   ktlint:
  ```
- [ ] 2. `kotlin/renderers/build.gradle.kts`
  ```diff
   kotlin {
  +    // Видимость API библиотеки — явная: объявление без `public` не компилируется и не попадает в API случайно.
  +    explicitApi()
       // Эталон публичного API — api/<цель>/renderers.api в git: изменение API видно в диффе PR, а checkKotlinAbi в
  ```
  ```diff
  -// Сгенерированный код detekt не проверяет: его вид задаёт KotlinPoet, правила вывода — генератор и его тесты.
  -tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
  -    exclude { element ->
  -        listOf(generatedDir, generatedTestDir).any { dir ->
  -            element.file
  -                .startsWith(
  -                    dir.get()
  -                        .asFile,
  -                )
  -        }
  -    }
  +// Сгенерированный код detekt проверяет наравне с рукописным: находка в build/ правится в генераторе.
  +detekt {
  +    config.from(
  +        rootProject.layout
  +            .projectDirectory
  +            .file(/* path = */ "detekt-project.yml"),
  +    )
   }
  ```
- [ ] 3. Документация: `docs/project/architecture/README.md`, «Правила», перед пунктом о спеке `Render`
  ```markdown
  - Сгенерированный код Kotlin detekt проверяет наравне с рукописным, без исключения `build/`. Поверх стандарта — `kotlin/detekt-project.yml`: маска тестов узнаёт сгенерированные спеки, `@Composable`-функции пишутся в `PascalCase`. Последнее — отступление от KT-NAME-6 банка: так называют функции интерфейса правила API Compose.
  ```
  В конец пункта о спеке `Render`:
  ```markdown
  Тестовые роли спеки — `val json` сгенерированного объекта `SampleJson`. Это отступление от KT-TEST-2, KT-TEST-3 и KT-TEST-5 банка, только для этого файла: функция `make…` со всеми ролями цвета длиннее 40 строк (KT-FUN-7), вторая регистрация той же шкалы — ошибка, а список через spread запрещает `SpreadOperator`.
  ```
- [ ] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin/models/api kotlin/renderers/api` ничего не выводит
- [ ] 5. Запустить `kotlin/gradlew -p kotlin :models:check :renderers:check` — `BUILD SUCCESSFUL`, находок detekt нет; падение назовёт правило и файл в `build/generated/` — правится эмиттер
- [ ] 6. Коммит — настройка и документация вместе

### Задача 14: CI собирает Kotlin при правке `.editorconfig`
- Изменить: `.github/workflows/check.yml:38` — фильтр путей
- Изменить: `docs/project/README.md:48`, `docs/project/architecture/README.md:8`, `:25`, `:67` — `.editorconfig` как вход

Тест: не применим — настройка CI и текст.

- [ ] 1. `.github/workflows/check.yml`, шаг «Нужны ли модели Kotlin»: в списке путей `git diff --name-only` заменить `contracts schemas themes kotlin .github/workflows/check.yml` на `contracts schemas themes kotlin .editorconfig .github/workflows/check.yml`
- [ ] 2. `docs/project/README.md`, «Команды»: «`contracts/`, `schemas/`, `themes/`, `kotlin/` или `check.yml`» заменить на «`contracts/`, `schemas/`, `themes/`, `kotlin/`, `.editorconfig` или `check.yml`»
- [ ] 3. `docs/project/architecture/README.md`
  - Схема, обе строки с `kotlin/generator`: `contracts/ + schemas/ + themes/default →` заменить на `contracts/ + schemas/ + themes/default + .editorconfig →`
  - «Каталоги», строка `kotlin/`, последняя колонка: «`contracts/`, `schemas/`, имена ролей `themes/default/*.values.json`» дополнить «, `.editorconfig`»
  - «Правила», пункт о `kotlin/`: «читает `contracts/`, `schemas/` и имена ролей `themes/default/*.values.json` и ничего в них не пишет» заменить на «читает `contracts/`, `schemas/`, имена ролей `themes/default/*.values.json` и `.editorconfig` и ничего в них не пишет»
- [ ] 4. Запустить `grep -q "themes kotlin .editorconfig" .github/workflows/check.yml` — код выхода 0
- [ ] 5. Коммит

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: в `kotlin/renderers/build/generated/` ветка `Render` — одна строка, `ComponentRenderersSpec.kt` короче 250 строк
- [ ] Крайние случаи: компонент продукта уходит в `Other`; базовая модель без реализаций даёт `Render` с одной веткой `else`
- [ ] Критерии цели — по пунктам:
  - [ ] detekt без исключений: в `kotlin/models/build.gradle.kts` и `kotlin/renderers/build.gradle.kts` нет `exclude` для задач detekt, `build` зелёный
  - [ ] сверка вывода: в `kotlin/{models,renderers}/build/generated/` прочитать по файлу каждого вида — модель (`Pressable.kt`), открытый интерфейс и вариант (`Event.kt`, `EventClick.kt`), роль (`ColorRole.kt`, `ColorRoleCustom.kt`), сериализатор, регистрация, `ComponentRenderers.kt`, обе спеки; нарушений KT-FMT-2, KT-FMT-3, KT-FMT-10, KT-FMT-11, KT-NAME-7, KT-CLASS-7, KT-CLASS-9 нет
  - [ ] `explicitApi()` стоит в `models` и `renderers`
  - [ ] JSON прежний: `git diff --stat origin/dev -- contracts schemas` ничего не выводит, спека образцов зелёная
- [ ] Запустить `grep -q "themes kotlin .editorconfig" .github/workflows/check.yml` — код выхода 0
- [ ] Документация: `docs/project/architecture/README.md` — схема, «Каталоги», «Правила»; `docs/project/README.md` — когда CI собирает Kotlin; `docs/project/contracts/format.md` — пример `Render`

## Открыто
- Нет.

## После завершения
- Выпуск `0.3.0`: PR 2 и PR 3 меняют публичный API моделей — порядок «Публикация» в `docs/project/architecture/README.md`; в заметках — новый порядок параметров, `is` у булевых полей, `EventClick` и `ColorRoleCustom`.
- Ручная проверка: в приложении, которое берёт `uidesign-models`, поднять версию до сборки `dev` — компилятор называет только места с переименованными полями и типами, JSON разбирается без правок.
