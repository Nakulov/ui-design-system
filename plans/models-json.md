# Модели Kotlin читаются из JSON и записываются в него

**Цель:** модели Kotlin из `kotlin/models` разбираются из JSON формата контрактов и записываются в него через точку входа `UiDesignJson`; все образцы `contracts/*/*/samples/*.json` проходят разбор и запись.
**Архитектура:** рукописные сериализаторы формата лежат в `runtime` и `runtime.json` модуля `models`: цвет, `payload`, `oneOf`, `base` и роли. Генератор помечает модели `@Serializable` и выпускает наследников этих сериализаторов, функции регистрации и объект `UiDesignJson`. Спеку образцов выпускает тоже генератор: роли для неё он берёт из имён демо-темы `themes/default`.
**Стек:** Kotlin 2.4.21 (KMP: desktop и Android), kotlinx.serialization 1.12.0 (плагин и `kotlinx-serialization-json`), KotlinPoet 2.5.0, KotestKit 2.3.1 (`kotestkit`, `kotestkit-serialization`), Kover и detekt из плагина `standards.kotlin` 1.4.0.

**Подходы:** из груминга — рукописные сериализаторы в `runtime` и точка входа `UiDesignJson`; запасной — свои правила через `serializersModule { … }` построителя.

---

## Ограничения
- Не трогать: сгенерированный код в `kotlin/models/build/`. Модель в коде неверна — правится генератор или контракт (`docs/project/architecture/README.md:47`).
- Не трогать: `contracts/`, `schemas/`, `themes/`. `kotlin/` их только читает. Образец не проходит — ⚠️ остановиться и сообщить, сам образец не править.
- Покрытие считается только в пакетах `runtime` и `runtime.json`, порог 100 (`kotlin/models/build.gradle.kts`, `standards { coverageMinBound = 100 }`). Порог не снижается (KT-TEST-7).
- Отступление от KT-TEST-7 (из подсчёта исключается не только точка входа): Kover не считает геттер с аннотацией `ValueClassGetter` — сейчас это только `getArgb` value class `ColorValue`. Причина: `KotlinValueClassFilter` (intellij-coverage 1.0.765 в Kover 0.9.11) не скрывает геттер value class, когда у класса есть статическое поле `Companion` (его даёт `@Serializable`), а тестом геттер не вызвать: Kotlin читает значение через `unbox-impl`. Исключение снять вместе с аннотацией, когда это исправят в intellij-coverage.
- Разбор строгий до #354: `ignoreUnknownKeys = false`, `coerceInputValues = false`. Флаги `DefaultTestJson` не используются. Это отступление от KT-KIT-11; в `docs/project/architecture/README.md` оно записывается в PR 6.
- Глобального состояния нет: всё, что зарегистрировано, живёт в экземпляре `Json` из `UiDesignJson`.
- Жёсткие: только Kotlin и Gradle Kotlin DSL; файлы — только Edit и Write; одна команда в вызове Bash.
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется:
  - запись в JSON `ColorValue`, `payload`, `oneOf`, `base` и ролей открытых шкал;
  - разбор и запись всех моделей;
  - регистрация продукта — `UiDesignJson { component<Banner>(); colorRoles(…); payload<ShopAction>() }`.
- Какую проблему решает:
  - сейчас модели из JSON не читаются: в `models` нет kotlinx.serialization (`kotlin/models/build.gradle.kts`);
  - образцы контрактов не проверяются на Kotlin.
- Как встраивается:
  - рукописная часть — пакеты `runtime` и `runtime.json` модуля `models`;
  - сгенерированная часть — аннотации моделей, объекты `<Тип>Serializer`, функции `<Тип>Registration`, объект `UiDesignJson` и спека образцов `SamplesSpec` в `desktopTest`.
- Критерии цели:
  - `kotlin/gradlew -p kotlin build` проходит, `SamplesSpec` выполняет `shouldRoundTripTest` на каждый из 57 `contracts/*/*/samples/*.json`, все тесты зелёные. Тип, через который разбирается образец: 48 компонентов — `Component`, 7 событий — `Event`, 2 раскладки — `Layout`;
  - каждое нарушение формата — ошибка разбора: незнакомое имя реализации, варианта или роли, вариант без данных объектом, вариант с данными строкой, цвет не `#RRGGBB(AA)` в верхнем регистре, пустой необязательный массив, смешение реализаций в `PressableStates`, `payload` без регистрации;
  - каждое нарушение регистрации — `IllegalArgumentException`: повтор реализации, повтор шкалы ролей, повтор имени роли, роль с именем `custom`, повтор `payload`.

## Контекст
- Задействованные файлы:
  - `kotlin/gradle/libs.versions.toml` — каталог версий: есть `kotlinx-serialization-json`; нет плагина сериализации и `kotestkit-serialization`;
  - `kotlin/build.gradle.kts` — плагины с `apply false`;
  - `kotlin/models/build.gradle.kts`:
    - задача `generateModels` запускает генератор;
    - в `commonMain` подключён `srcDir(generateModels)`;
    - в `desktopTest` подключён `kotestkit`;
    - detekt не проверяет `generatedDir`;
    - Kover считает только пакет `runtime`;
  - `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/ColorValue.kt` — `value class ColorValue(val argb: Long)` с `require`;
  - `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/Payload.kt` — `interface Payload`;
  - `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/`:
    - `Generator.kt` — порядок: чтение, связывание, вывод;
    - `Main.kt` — 4 аргумента;
    - `files/DiskFiles.kt`, `files/GeneratorFiles.kt` — работа с диском;
    - `linking/` — описания `Declaration`, `Field`, `Variant`, `TypeUse`;
    - `emitting/` — KotlinPoet: `KotlinOutput`, эмиттеры, `FieldCode`, `RequireCode`, `TypeNames`, `KotlinNames`;
  - `kotlin/generator/src/test/kotlin/.../emitting/KotlinOutputSpecData.kt` — ожидаемые тексты вывода;
  - `kotlin/generator/src/test/kotlin/.../linking/LinkerSpecData.kt` — ожидаемые описания связывания;
  - `docs/project/contracts/format.md`:
    - `:85-86` — `payload`;
    - `:407-408` — разбор `base`;
    - `:457` — смешение реализаций;
    - `:617`, `:621-623` — роли в коде;
  - `docs/project/architecture/README.md:8,24,47` — что читает `kotlin/`;
  - `themes/default/{ColorRole,TypographyRole,Icon}.values.json` — `modes[0].values`: 44, 18 и 9 имён ролей;
  - `contracts/*/*/samples/*.json` — 57 образцов:
    - 48 в `components/*/samples`, вида `{"Text": {…}}`;
    - 7 в `core/event/samples` — `oneOf`, вида `{"click": {…}}`;
    - 2 в `core/layout/samples` — объект без `extends`;
  - `.github/workflows/check.yml:38` — `kotlin build` в PR запускается только при изменениях в `contracts schemas kotlin check.yml`;
  - `docs/project/README.md:42` — то же правило словами.
- Паттерны:
  - эмиттеры внутренние, их проверяет `KotlinOutputSpec` целыми текстами файлов (`KotlinOutputSpecData.kt`);
  - зависимости — через конструктор, как в `KotlinOutput`;
  - спеки — `BehaviorSpec` с `withGivens` и `shouldReturnTest`, данные — в `<Имя>SpecData.kt`.
- Зависимости:
  - `kotlinx-serialization-json` 1.12.0 — уже в каталоге;
  - плагин `org.jetbrains.kotlin.plugin.serialization` версии `kotlin`;
  - `io.github.nakulov:kotestkit-serialization` 2.3.1 — в кеше Gradle, репозиторий тот же, что у `kotestkit`.
- Проверено опытом в scratchpad: `exp365v2` и `exp365v3` на Kotlin 2.4.21 и serialization 1.12.0 с `allWarningsAsErrors`, 18 проверок — код `runtime` ниже взят оттуда. Также проверено:
  - `KClass.cast` есть в общей stdlib (`kotlin-stdlib-2.4.21-common-sources.jar`, `commonMain/kotlin/reflect/KClasses.kt`): помощник `castChecked` из опыта не нужен;
  - KotlinPoet печатает параметры суперкласса как `%T(%L)` из одного блока (`TypeSpec.kt:246-249` исходников 2.5.0): переносы строк задаёт сам блок.

## Структура файлов
Карта пакетов `kotlin/models`:
- `io.github.nakulov.uidesign.runtime` — значения моделей и их запись: `ColorValue`, `Payload`, `JsonPayload`, `Role` и их сериализаторы.
- `io.github.nakulov.uidesign.runtime.json` — машинерия формата JSON: `oneOf`, `base`, роли и построитель `UiDesignJson`. Зависимость идёт только в сторону `runtime.json → runtime`.
- `io.github.nakulov.uidesign` — точка входа `UiDesignJson`, её код генерируется.
- Источник структуры: `COM-PKG` (COM-PKG-1, COM-PKG-3). В документации проекта раскладки пакетов `models` нет.

Сборка:
- Изменить: `kotlin/gradle/libs.versions.toml` — плагин `kotlin-serialization`, библиотека `kotestkit-serialization`.
- Изменить: `kotlin/build.gradle.kts` — плагин сериализации с `apply false`.
- Изменить: `kotlin/models/build.gradle.kts`:
  - плагин сериализации и `api(kotlinx-serialization-json)` — PR 1;
  - Kover не считает геттеры с `ValueClassGetter` — PR 1;
  - покрытие `runtime.json` — PR 2;
  - вход `themes/default`, тестовый вывод и ресурсы образцов — PR 6.

`runtime` (commonMain, `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/`):
- Изменить: `ColorValue.kt` — конструктор из строки и `toHex`; в JSON — строка.
- Создать: `ColorValueSerializer.kt` — цвет в JSON строкой; вход `ColorValue(hex: String)`.
- Создать: `ValueClassGetter.kt` — внутренняя аннотация геттера value class, который Kover не считает.
- Изменить: `Payload.kt` — `@Serializable(with = PayloadSerializer::class)`.
- Создать: `PayloadSerializer.kt` — `payload` сериализатором зарегистрированного типа.
- Создать: `RegisteredPayload.kt` — тип приложения под общим типом `Payload`; вход `RegisteredPayload(type: KClass<P>, serializer: KSerializer<P>)`.
- Создать: `JsonPayload.kt` — `payload` без своего типа, дерево JSON.
- Создать: `JsonPayloadSerializer.kt` — дерево JSON как есть.
- Создать: `Role.kt` — роль открытой шкалы с `name`.

`runtime.json` (commonMain, `.../runtime/json/`):
- Создать: `JsonWrapper.kt` — запись с именем: строка или объект с одним ключом; вход `readWrapper(element: JsonElement, owner: String): Pair<String, JsonElement?>`.
- Создать: `OneOfVariant.kt` — вариант `oneOf`: имя и вид записи.
- Создать: `OneOfSerializer.kt` — запись `oneOf`; вход `OneOfSerializer(serialName: String, variants: List<OneOfVariant<T>>)`.
- Создать: `BaseSerializer.kt` — ссылка на базовую модель; вход `BaseSerializer(serialName: String, baseClass: KClass<B>)`.
- Создать: `RoleSerializer.kt` — ссылка на открытую шкалу; вход `RoleSerializer(serialName: String, roleClass: KClass<R>)`.
- Создать: `RegisteredRoles.kt` — роли продукта одной шкалы.
- Создать: `CustomRole.kt` — величина вне ролей; вход `CustomRole(serializer: KSerializer<I>, roleFunction: (I) -> R, valueFunction: (R) -> I)`.
- Создать: `UiDesignJsonBuilder.kt` — регистрация продукта. Входы:
  - `implementation(base, type, serializer)`;
  - `roles(type, scale, roles, custom)`;
  - `payload<P>()`;
  - `serializersModule { … }`.

Тесты `runtime` (`kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/runtime/`):
- Изменить: `ColorValueSpec.kt`, `ColorValueSpecData.kt` — конструктор из строки и `toHex`.
- Создать: `ColorValueSerializerSpec.kt`, `ColorValueSerializerSpecData.kt` — цвет в JSON.
- Создать: `PayloadSerializerSpec.kt`, `PayloadSerializerSpecData.kt` — регистрация `payload`, её отсутствие и чужой тип.
- Создать: `JsonPayloadSpec.kt`, `JsonPayloadSpecData.kt` — `null` запрещён.
- Создать: `JsonPayloadSerializerSpec.kt`, `JsonPayloadSerializerSpecData.kt` — дерево JSON как есть.

Тесты `runtime.json` (`.../desktopTest/.../runtime/json/`):
- Создать: `Shape.kt` — модель для спек: варианты трёх видов и реализация базовой модели.
- Создать: `Tone.kt` — роль для спек.
- Создать: `OneOfSerializerSpec.kt`, `OneOfSerializerSpecData.kt` — разбор, запись и ошибки `oneOf`.
- Создать: `BaseSerializerSpec.kt`, `BaseSerializerSpecData.kt` — разбор, запись и ошибки `base`.
- Создать: `RoleSerializerSpec.kt`, `RoleSerializerSpecData.kt` — разбор, запись и ошибки ролей.
- Создать: `UiDesignJsonBuilderSpec.kt`, `UiDesignJsonBuilderSpecData.kt` — ошибки регистрации, `payload<P>()`, `serializersModule`.

Генератор, связывание (`kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/linking/`):
- Изменить: `Variant.kt` — `Data.isValue`: вариант с одним значением.
- Изменить: `Field.kt` — `isNarrowed`: поле базовой модели сужено до варианта.
- Изменить: `DeclarationLinker.kt` — вычисляет `isValue`.
- Изменить: `FieldLinker.kt` — вычисляет `isNarrowed`.
- Изменить: `kotlin/generator/src/test/.../linking/LinkerSpecData.kt` — ожидаемые флаги.

Генератор, вывод (`.../generator/emitting/`):
- Изменить: `KotlinNames.kt` — имена kotlinx.serialization, `runtime.json`, сериализаторов, функций регистрации и корневого пакета.
- Создать: `SerialAnnotations.kt` — аннотации `@Serializable` и `@SerialName`.
- Создать: `KotlinFiles.kt` — файл вывода: комментарий, импорты, отступ, путь.
- Изменить: `FieldCode.kt` — `@SerialName` у свойства, `with` у суженного поля.
- Изменить: `ObjectEmitter.kt`, `EnumEmitter.kt`, `NamedEmitter.kt`, `UnionEmitter.kt`, `BaseEmitter.kt`, `RoleEmitter.kt` — аннотации типов.
- Создать: `SerializerEmitter.kt` — объекты `<Тип>Serializer`.
- Изменить: `KotlinOutput.kt` — файлы сериализаторов и регистрации, `UiDesignJson`.
- Изменить: `RequireCode.kt` — смешение реализаций, пустой необязательный массив.
- Создать: `RegistrationEmitter.kt` — `component<T>()`, `colorRoles(…)`, `UiDesignJson`.
- Создать: `SamplesSpecOutput.kt` — спека образцов и тестовые роли.
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt` — ожидаемые тексты.
- Изменить: `kotlin/generator/src/test/.../emitting/RequireCodeSpec.kt`, `RequireCodeSpecData.kt` — новые проверки.
- Создать: `kotlin/generator/src/test/.../emitting/SamplesSpecOutputSpec.kt`, `SamplesSpecOutputSpecData.kt` — спека образцов.

Генератор, чтение и файлы:
- Создать: `.../generator/reading/ThemeReader.kt` — имена ролей демо-темы; вход `read(themes: List<TextFile>, roles: List<String>): Checked<Map<String, List<String>>>`.
- Создать: `kotlin/generator/src/test/.../reading/ThemeReaderSpec.kt`, `ThemeReaderSpecData.kt`.
- Изменить: `.../generator/files/GeneratorFiles.kt` — `readThemes`, `replaceTestOutput`.
- Изменить: `.../generator/files/DiskFiles.kt` — папка темы, папка тестового вывода.
- Изменить: `kotlin/generator/src/test/.../files/DiskFilesSpec.kt`, `DiskFilesSpecData.kt`, `DiskFilesSpecTree.kt`.
- Создать: `kotlin/generator/src/test/fixtures/input/themes/default/Tint.values.json`, `Palette.json` — фикстуры темы.
- Изменить: `.../generator/Generator.kt` — чтение темы, спека образцов.
- Изменить: `.../generator/Main.kt` — 6 аргументов.
- Изменить: `kotlin/generator/src/test/.../GeneratorSpec.kt`, `GeneratorSpecData.kt`.

Тесты моделей:
- Изменить: `kotlin/models/src/desktopTest/.../components/pressable/PressableSpec.kt`, `PressableSpecData.kt` — смешение реализаций.
- Создать: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/UiDesignJsonSpec.kt`, `UiDesignJsonSpecData.kt`, `ProductBanner.kt` — регистрация продукта через сгенерированный `UiDesignJson`.

Документация:
- Изменить: `docs/project/contracts/format.md:85-86,407-408,457,617,623` — разбор `payload`, `base` и ролей; смешение реализаций.
- Изменить: `docs/project/architecture/README.md:8,24,47` — `kotlin/` читает имена ролей `themes/default`; отступление от KT-KIT-11.
- Изменить: `.github/workflows/check.yml:38` — `kotlin build` в PR и при изменении `themes`.
- Изменить: `docs/project/README.md:42` — то же правило словами.

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.
- Ожидаемые тексты KotlinPoet в `KotlinOutputSpecData`, `GeneratorSpecData` и `SamplesSpecOutputSpecData` можно выровнять по фактическому выводу. Разрешены только переносы строк и порядок импортов. Любое другое расхождение — ⚠️, сначала разобраться.

## Обзор решения
- Подход и архитектура:
  - вид записи `oneOf`, `base` и ролей не совпадает с полиморфизмом kotlinx.serialization по умолчанию (`format.md`, «Запись значений»):
    - вариант без данных — строка;
    - вариант с данными — объект с одним ключом;
    - реализация `base` — объект с ключом-именем;
    - роль — строка или `{"custom": …}`;
  - поэтому сериализаторы рукописные, в `runtime.json`;
  - генератор выпускает только их наследников-объекты с перечнем вариантов.
- Решения:
  - **Точка входа — `UiDesignJson { … }`, а не глобальный реестр.** Регистрация живёт в экземпляре `Json`: два приложения в одном процессе не мешают друг другу (решение груминга).
  - **Ошибки регистрации и разбора — `IllegalArgumentException`.**
    - Регистрация — `require` в построителе.
    - Разбор — `SerializationException`, наследник `IllegalArgumentException`.
    - Продукту достаточно одного `catch`.
  - **Сериализаторы `runtime` и сгенерированные объекты — `public`.** Интринсик `serializer<T>()` в модуле продукта обращается к объекту из `@Serializable(with = …)` напрямую. Внутренний объект на этом сломался бы между модулями (опыт `exp365v3`).
  - **`KClass.cast` вместо помощника `castChecked` с `@Suppress("UNCHECKED_CAST")` из опыта.** Функция есть в общей stdlib с 1.4, подавление не нужно.
  - **Вариант с одним значением (`Variant.Data.isValue`) пишется значением: `{ "fixed": "m" }`.** Класс варианта при этом хранит его в поле `value`. Отличить такой вариант от объекта с одним полем `value` может только связывание, поэтому флаг ставит `DeclarationLinker`.
  - **Поле, суженное до варианта (`Field.isNarrowed`), пишется с обёрткой варианта: `"appearance": {"plain": {}}`.**
    - У поля свой `with`-сериализатор `<Union><Вариант>Serializer` — один на пару «`oneOf`, вариант».
    - Ссылка на класс варианта без сужения (`AppearanceControl.default: Appearance.Plain`) пишется самим классом.
  - **Роль — `interface … : Role`.** Роли реализует продукт классом, а не `enum`: у `enum` `name` занят именем константы (опыт `exp365v2`). Регистрация — `UiDesignJson { colorRoles(Primary, OnPrimary) }`.
  - **`PressableStates`: смешение реализаций — `require(pressed::class == default::class)`.** Проверка работает и при разборе, и в конструкторе (`format.md:457`).
  - **Спеку образцов выпускает генератор.**
    - `SamplesSpec` в `desktopTest` вызывает `shouldRoundTripTest` на каждый образец — KT-KIT-12: ожидаемых моделей нет, эталон — сам образец.
    - Образец разбирается через публичный тип своей сущности `<слой>/<сущность>`, то есть тип с именем `toPascal(<сущность>)`. Если этот тип реализует базовую модель, разбор идёт через неё. Примеры: `components/text` → `Component`, `core/event` → `Event`, `core/layout` → `Layout`.
    - Роли — тестовые классы `Sample<Роль>(name)` с именами из `themes/default/<Роль>.values.json`, первый режим (решение пользователя на плане).
    - Величина тестовой роли `value` бросает `UnsupportedOperationException`: образцы проверяют только имена ролей, библиотека ролей не содержит. Это осознанное исключение: класс, у которого свойство бросает исключение, живёт только в тестовом выводе.
- Как вписывается в систему: `models` остаётся библиотекой без ролей и без глобального состояния. Продукт получает `UiDesignJson` и функции регистрации из того же модуля.
- Обратная совместимость: не нужна. Моделями ещё никто не пользуется (`releaseVersions.android: notReleased` у контрактов).
- Запасной: свои правила продукта через `UiDesignJsonBuilder.serializersModule { … }`. Переходим, если рукописный сериализатор не покрывает вид записи продукта.
- Отклонено:
  - полиморфизм kotlinx.serialization с дискриминатором `type` — пишет `{"type": "Text", …}`, а не формат контрактов;
  - `polymorphic(Payload::class)` у приложения (`format.md:85-86` до правки) — без признака типа в JSON подкласс не выбрать;
  - глобальный реестр реализаций и ролей — состояние на процесс, тесты и приложения мешают друг другу;
  - внутренние (`internal`) сериализаторы — интринсик `serializer<T>()` продукта падает при обращении из другого модуля;
  - `enum` ролей у продукта — `name` константы совпадает с `Role.name` только при именах в lowerCamel, Kotlin это не проверяет;
  - рукописная `SamplesSpec`, которая обходит ресурсы при запуске — логика в тесте (KT-TEST-6);
  - роли образцов в коде библиотеки — библиотека ролей не содержит, роли задаёт продукт (`format.md:621`).
- Изменено при плане (дополняет решения груминга):
  - образцы сравниваются в JSON: образец — подмножество записи (`shouldRoundTripTest`, KT-KIT-12). В груминге было «сравниваются модели». Повторного разбора и сравнения моделей нет. Тихую потерю поля это не пропускает:
    - разбор строгий (`ignoreUnknownKeys = false`): каждый ключ образца должен попасть в свойство, иначе ошибка;
    - запись — с `encodeDefaults = true`: каждое свойство пишется, в том числе равное значению по умолчанию;
    - поле, неверно разобранное или записанное, даёт расхождение подмножества с путём поля в отчёте;
  - регистрация `payload` — `payload<ShopAction>()` (KT-CLASS-12), в груминге было `payload(ShopAction.serializer())`. Явный вариант `payload(type, serializer)` остаётся;
  - `kotlin/` читает имена ролей `themes/default` — решение пользователя на плане, правило `architecture/README.md:47` правится в PR 6; CI запускает `kotlin build` и при изменении `themes/` (замечание ревью плана: иначе PR темы пройдёт CI, а `SamplesSpec` упадёт после слияния).

## Технические детали
- Флаги `Json` из `UiDesignJson`:
  - `ignoreUnknownKeys = false`;
  - `coerceInputValues = false`;
  - `explicitNulls = false` — пришедший `null` значит «не передано», запись идёт без `null`;
  - `encodeDefaults = true` — запись не зависит от значений по умолчанию читателя.
- Имена в ошибках — путь контракта: `core/component/Component: «Banner» не зарегистрирован`.
- Сгенерированный вывод на примерах:
  - `Spacing.kt` — `@Serializable(with = SpacingSerializer::class) sealed interface Spacing`, варианты с данными помечены `@Serializable`;
  - `SpacingSerializer.kt` — `object SpacingSerializer : OneOfSerializer<Spacing>(serialName = "foundation/spacing/Spacing", variants = listOf(…))`;
  - `AppearancePlainSerializer.kt` — сужение поля `Text.appearance` до `plain`;
  - `ComponentSerializer.kt` — `object ComponentSerializer : BaseSerializer<Component>(…)`;
  - `ComponentRegistration.kt` — `inline fun <reified T : Component> UiDesignJsonBuilder.component()`;
  - `ColorRoleSerializer.kt`, `ColorRoleRegistration.kt` — `fun UiDesignJsonBuilder.colorRoles(vararg roles: ColorRole)`, с `CustomRole` для `custom: true`;
  - `UiDesignJson.kt` в `io.github.nakulov.uidesign` — `object UiDesignJson { operator fun invoke(configureConsumer: UiDesignJsonBuilder.() -> Unit = {}): Json }`, регистрирует все реализации `base` из контрактов.
- Спека образцов: `build/generated/contracts/desktopTest/io/github/nakulov/uidesign/SamplesSpec.kt` и `Sample<Роль>.kt`. Ресурсы `desktopTest` — папка `contracts/` с фильтром `**/samples/**`; путь ресурса — от `contracts/`.
- Генератор запускается с 6 аргументами: `<contracts> <contract.schema.json> <themes/default> <вывод commonMain> <вывод desktopTest> <пакет>`.
- Поток обработки:
  1. Проверка схемы и чтение контрактов.
  2. Связывание: ставятся флаги `isValue` и `isNarrowed`.
  3. Чтение имён ролей темы: роли без имён дают ошибку, вывод не трогается.
  4. Вывод моделей в `commonMain`.
  5. Вывод спеки образцов в `desktopTest`.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: значения моделей записываются в JSON
  - [x] Задача 1: сборка знает kotlinx.serialization
  - [x] Задача 2: цвет читается из строки и пишется в неё
  - [x] Задача 3: цвет в JSON — строка
  - [x] Задача 4: `payload` без своего типа — дерево JSON
  - [x] Задача 5: `payload` — тип, зарегистрированный приложением
  - [x] Приёмка
- PR 2: формат `oneOf`, `base` и ролей разбирают рукописные сериализаторы
  - [x] Задача 6: запись `oneOf`
  - [x] Задача 7: регистрация продукта — реализации `base`, роли, `payload`
  - [x] Приёмка
- PR 3: генератор выпускает модели, готовые к записи в JSON
  - [x] Задача 8: связывание отмечает вариант-значение и суженное поле
  - [x] Задача 9: модели помечены для kotlinx.serialization
  - [x] Задача 10: свои сериализаторы `oneOf`, `base`, ролей и суженных полей
  - [x] Приёмка
- PR 4: нарушения формата — ошибки, продукт регистрирует свои модели
  - [x] Задача 11: смешение реализаций и пустой массив — ошибки
  - [x] Задача 12: функции регистрации и точка входа `UiDesignJson`
  - [ ] Задача 13: правила формата описывают регистрацию
  - [ ] Приёмка
- PR 5: генератор собирает спеку образцов
  - [ ] Задача 14: имена ролей демо-темы
  - [ ] Задача 15: спека образцов
  - [ ] Приёмка
- PR 6: образцы контрактов проходят разбор и запись
  - [ ] Задача 16: генератор читает тему и пишет спеку образцов
  - [ ] Задача 17: CI и устройство репозитория описывают чтение темы
  - [ ] Приёмка
- PR 7: long-ветка содержит свежий `dev`
  - [ ] Задача 18: свежий `dev` влит в long-ветку
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Задача #365 — критерии готовности сверены, задача закрыта слиянием long-ветки.
- Эпик #353 — отметить, что модели читаются из JSON; устойчивость разбора — #354.

## PR 1: значения моделей записываются в JSON
**Объём:**
- сборка: каталог версий, корневой `build.gradle.kts`, `models/build.gradle.kts` — 3 файла;
- `runtime`: `ColorValue`, `ColorValueSerializer`, `ValueClassGetter`, `Payload`, `PayloadSerializer`, `RegisteredPayload`, `JsonPayload`, `JsonPayloadSerializer` — 8 файлов;
- спеки и данные — 10 файлов;
- итого ≈ 21 файл.

### Задача 1: сборка знает kotlinx.serialization
- Изменить: `kotlin/gradle/libs.versions.toml:12,17-21` — библиотека `kotestkit-serialization`, плагин `kotlin-serialization`.
- Изменить: `kotlin/build.gradle.kts:4-9` — плагин с `apply false`.
- Изменить: `kotlin/models/build.gradle.kts:1-5,60-69` — плагин, `api(kotlinx-serialization-json)`, `kotestkit-serialization` в `desktopTest`.

Тест: не применим — настройка сборки без логики; проверка — сборка.

- [x] 1. Каталог версий: после строки `kotestkit = { module = "io.github.nakulov:kotestkit", version.ref = "kotestkit" }` добавить
  ```toml
  kotestkit-serialization = { module = "io.github.nakulov:kotestkit-serialization", version.ref = "kotestkit" }
  ```
  в `[plugins]` после `kotlin-multiplatform = …` добавить
  ```toml
  kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
  ```
- [x] 2. `kotlin/build.gradle.kts`: после `alias(libs.plugins.kotlin.multiplatform) apply false` добавить
  ```kotlin
      alias(libs.plugins.kotlin.serialization) apply false
  ```
- [x] 3. `kotlin/models/build.gradle.kts`: в `plugins { … }` после `alias(libs.plugins.android.kotlin.multiplatform.library)` добавить
  ```kotlin
      alias(libs.plugins.kotlin.serialization)
  ```
  блок `sourceSets` заменить на
  ```kotlin
      sourceSets {
          commonMain {
              kotlin.srcDir(generateModels)
              // Модели — в API модуля: продукт разбирает их тем же kotlinx.serialization.
              dependencies {
                  api(libs.kotlinx.serialization.json)
              }
          }
          named(/* name = */ "desktopTest") {
              dependencies {
                  implementation(libs.kotestkit)
                  implementation(libs.kotestkit.serialization)
              }
          }
      }
  ```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 5. Коммит «Сборка моделей знает kotlinx.serialization»

### Задача 2: цвет читается из строки и пишется в неё
- Изменить: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/ColorValue.kt` — конструктор из строки, `toHex`.
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/runtime/ColorValueSpec.kt`, `ColorValueSpecData.kt` — случаи записи.

- [x] 1. Тест: `ColorValue(hex = …)` у `#RRGGBB` и `#RRGGBBAA`, ошибка у нижнего регистра и короткой записи, кратчайшая запись `toHex`.
  `ColorValueSpecData.kt` — добавить в конец:
  ```kotlin
  const val OPAQUE_ARGB = 0xFF112233L
  const val TRANSLUCENT_ARGB = 0x80112233L
  const val OPAQUE_HEX = "#112233"
  const val TRANSLUCENT_HEX = "#11223380"
  const val TRANSPARENT_HEX = "#00000000"
  const val LOWERCASE_HEX = "#abcdef"
  const val SHORT_HEX = "#12345"
  const val LOWERCASE_MESSAGE = "цвет «#abcdef»: ожидается #RRGGBB или #RRGGBBAA в верхнем регистре"
  const val SHORT_MESSAGE = "цвет «#12345»: ожидается #RRGGBB или #RRGGBBAA в верхнем регистре"

  fun makeOpaqueColor(): ColorValue {
      return ColorValue(argb = OPAQUE_ARGB)
  }

  fun makeTranslucentColor(): ColorValue {
      return ColorValue(argb = TRANSLUCENT_ARGB)
  }
  ```
  `ColorValueSpec.kt` — после второго `withGivens` добавить:
  ```kotlin
      withGivens(
          nameFn = { case -> "запись цвета: ${case.arg1}" },
          case(arg1 = OPAQUE_HEX, arg2 = makeOpaqueColor()),
          case(arg1 = TRANSLUCENT_HEX, arg2 = makeTranslucentColor()),
      ) { hex, expected ->
          shouldReturnTest(expected) {
              ColorValue(hex)
          }
      }

      withGivens(
          nameFn = { case -> "запись не по формату: ${case.arg1}" },
          case(arg1 = LOWERCASE_HEX, arg2 = LOWERCASE_MESSAGE),
          case(arg1 = SHORT_HEX, arg2 = SHORT_MESSAGE),
      ) { hex, message ->
          shouldThrowWithMessageTest<IllegalArgumentException>(message = message) {
              ColorValue(hex)
          }
      }

      withGivens(
          nameFn = { case -> "кратчайшая запись: ${case.arg2}" },
          case(arg1 = makeOpaqueColor(), arg2 = OPAQUE_HEX),
          case(arg1 = makeTranslucentColor(), arg2 = TRANSLUCENT_HEX),
          case(arg1 = makeLowestColor(), arg2 = TRANSPARENT_HEX),
      ) { color, expected ->
          shouldReturnTest(expected) {
              color.toHex()
          }
      }
  ```
- [x] 2. Минимальный код — `ColorValue.kt` целиком:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import kotlin.jvm.JvmInline

  private const val MAX_ARGB = 0xFFFFFFFFL
  private const val HEX_RADIX = 16
  private const val ARGB_DIGITS = 8
  private const val ALPHA_DIGITS = 2
  private const val RGB_END = 7
  private const val OPAQUE = "FF"
  private val HEX = Regex(pattern = "#[0-9A-F]{6}([0-9A-F]{2})?")

  /**
   * Цвет sRGB с прозрачностью `0xAARRGGBB` (docs/project/contracts/format.md, «Запись значений», правило 6). В JSON —
   * строка `#RRGGBB` или `#RRGGBBAA`.
   */
  @JvmInline
  value class ColorValue(
      val argb: Long,
  ) {

      init {
          require(argb in 0..MAX_ARGB) { "argb: вне 0x00000000..0xFFFFFFFF" }
      }

      /** Разбирает `#RRGGBB` (прозрачность `FF`) или `#RRGGBBAA` в верхнем регистре; другая запись — ошибка. */
      constructor(hex: String) : this(argb = parseArgb(hex = hex))

      /** Кратчайшая запись: `#RRGGBB` у непрозрачного цвета, иначе `#RRGGBBAA`. */
      fun toHex(): String {
          val digits = argb.toString(radix = HEX_RADIX)
              .uppercase()
              .padStart(length = ARGB_DIGITS, padChar = '0')
          val alpha = digits.take(n = ALPHA_DIGITS)
          val rgb = digits.drop(n = ALPHA_DIGITS)
          return if (alpha == OPAQUE) {
              "#$rgb"
          } else {
              "#$rgb$alpha"
          }
      }
  }

  private fun parseArgb(hex: String): Long {
      require(HEX.matches(hex)) { "цвет «$hex»: ожидается #RRGGBB или #RRGGBBAA в верхнем регистре" }
      val alpha = hex.drop(n = RGB_END)
          .ifEmpty { OPAQUE }
      val rgb = hex.substring(startIndex = 1, endIndex = RGB_END)
      return (alpha + rgb).toLong(radix = HEX_RADIX)
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*ColorValueSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 5. Коммит «Цвет читается из строки #RRGGBB(AA) и пишется в неё» — тест и код вместе

### Задача 3: цвет в JSON — строка
- Создать: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/ColorValueSerializer.kt`.
- Изменить: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/ColorValue.kt` — `@Serializable(with = ColorValueSerializer::class)`, `@get:ValueClassGetter` у `argb`.
- Создать: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/ValueClassGetter.kt`.
- Изменить: `kotlin/models/build.gradle.kts` — Kover не считает геттеры с `ValueClassGetter` (отступление от KT-TEST-7, «Ограничения»).
- Создать: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/runtime/ColorValueSerializerSpec.kt`, `ColorValueSerializerSpecData.kt`.

- [x] 1. Тест: запись и разбор `#11223380`, нижний регистр — ошибка.
  `ColorValueSerializerSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  const val SERIALIZED_ARGB = 0x80112233L
  const val SERIALIZED_COLOR_JSON = "\"#11223380\""
  const val LOWERCASE_COLOR_JSON = "\"#abcdef\""

  fun makeSerializedColor(): ColorValue {
      return ColorValue(argb = SERIALIZED_ARGB)
  }
  ```
  `ColorValueSerializerSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowTest
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.json.Json
  import kotlinx.serialization.serializer

  class ColorValueSerializerSpec : BehaviorSpec({
      shouldReturnTest(SERIALIZED_COLOR_JSON, options = TestOptions(name = "запись: строка #RRGGBBAA")) {
          Json.encodeToString(serializer<ColorValue>(), makeSerializedColor())
      }

      shouldReturnTest(makeSerializedColor(), options = TestOptions(name = "разбор: строка #RRGGBBAA")) {
          Json.decodeFromString(serializer<ColorValue>(), SERIALIZED_COLOR_JSON)
      }

      // Ошибку разбора строки kotlinx.serialization оборачивает в JsonDecodingException —
      // наследника IllegalArgumentException.
      shouldThrowTest<IllegalArgumentException>(options = TestOptions(name = "разбор: нижний регистр — ошибка")) {
          Json.decodeFromString(serializer<ColorValue>(), LOWERCASE_COLOR_JSON)
      }
  })
  ```
- [x] 2. Минимальный код. `ColorValueSerializer.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.descriptors.PrimitiveKind
  import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
  import kotlinx.serialization.descriptors.SerialDescriptor
  import kotlinx.serialization.encoding.Decoder
  import kotlinx.serialization.encoding.Encoder

  /** Цвет в JSON — строка `#RRGGBB` или `#RRGGBBAA`: разбирает конструктор [ColorValue], пишет [ColorValue.toHex]. */
  object ColorValueSerializer : KSerializer<ColorValue> {

      override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(
          serialName = "io.github.nakulov.uidesign.runtime.ColorValue",
          kind = PrimitiveKind.STRING,
      )

      override fun serialize(encoder: Encoder, value: ColorValue) {
          encoder.encodeString(value.toHex())
      }

      override fun deserialize(decoder: Decoder): ColorValue = ColorValue(hex = decoder.decodeString())
  }
  ```
  `ColorValue.kt`: добавить импорт `kotlinx.serialization.Serializable` перед `kotlin.jvm.JvmInline`, между `@JvmInline` и `value class` — строку `@Serializable(with = ColorValueSerializer::class)`, у параметра `argb` — аннотацию:
  ```kotlin
  @JvmInline
  @Serializable(with = ColorValueSerializer::class)
  value class ColorValue(
      @get:ValueClassGetter
      val argb: Long,
  ) {
  ```
  `ValueClassGetter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  /**
   * Геттер value class с `Companion` (его даёт `@Serializable`): Kover такой геттер не отфильтровывает, а тестом его не
   * вызвать. Помеченный геттер исключён из покрытия в `models/build.gradle.kts`.
   */
  @Retention(AnnotationRetention.BINARY)
  @Target(AnnotationTarget.PROPERTY_GETTER)
  internal annotation class ValueClassGetter
  ```
  `kotlin/models/build.gradle.kts`, блок `kover` — после `includes`:
  ```kotlin
  kover {
      reports {
          filters {
              includes {
                  packages("$basePackage.runtime")
              }
              excludes {
                  // KotlinValueClassFilter (intellij-coverage) не скрывает геттер value class, когда у класса есть
                  // статическое поле Companion (его даёт @Serializable). Снять, когда это исправят в intellij-coverage.
                  annotatedBy("$basePackage.runtime.ValueClassGetter")
              }
          }
      }
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*ColorValue*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 5. Коммит «Цвет в JSON записывается строкой» — тест и код вместе

### Задача 4: `payload` без своего типа — дерево JSON
- Создать: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/JsonPayload.kt`, `JsonPayloadSerializer.kt`.
- Создать: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/runtime/JsonPayloadSpec.kt`, `JsonPayloadSpecData.kt`, `JsonPayloadSerializerSpec.kt`, `JsonPayloadSerializerSpecData.kt`.

- [x] 1. Тест: `null` запрещён; дерево разбирается и пишется как есть.
  `JsonPayloadSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  const val NULL_PAYLOAD_MESSAGE = "payload: null не используется"
  ```
  `JsonPayloadSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.json.JsonNull

  class JsonPayloadSpec : BehaviorSpec({
      shouldThrowWithMessageTest<IllegalArgumentException>(message = NULL_PAYLOAD_MESSAGE) {
          JsonPayload(json = JsonNull)
      }
  })
  ```
  `JsonPayloadSerializerSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import kotlinx.serialization.json.add
  import kotlinx.serialization.json.addJsonObject
  import kotlinx.serialization.json.buildJsonObject
  import kotlinx.serialization.json.put
  import kotlinx.serialization.json.putJsonArray

  const val TREE_JSON = """{"items":[1,"два",{"три":true}]}"""

  fun makeTreePayload(): JsonPayload {
      return JsonPayload(
          json = buildJsonObject {
              putJsonArray(key = "items") {
                  add(value = 1)
                  add(value = "два")
                  addJsonObject { put(key = "три", value = true) }
              }
          },
      )
  }
  ```
  Параметр `value` у расширений `JsonArrayBuilder.add` — `JsonElementBuilders.kt` в `kotlinx-serialization-json-jvm-1.12.0-sources.jar`.
  `JsonPayloadSerializerSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.json.Json
  import kotlinx.serialization.serializer

  class JsonPayloadSerializerSpec : BehaviorSpec({
      shouldReturnTest(makeTreePayload(), options = TestOptions(name = "разбор: дерево JSON как есть")) {
          Json.decodeFromString(serializer<JsonPayload>(), TREE_JSON)
      }

      shouldReturnTest(TREE_JSON, options = TestOptions(name = "запись: дерево JSON как есть")) {
          Json.encodeToString(serializer<JsonPayload>(), makeTreePayload())
      }
  })
  ```
- [x] 2. Минимальный код. `JsonPayload.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import kotlinx.serialization.Serializable
  import kotlinx.serialization.json.JsonElement
  import kotlinx.serialization.json.JsonNull

  /**
   * Данные приложения без своего типа — дерево JSON как есть: для образцов и приложений без моделей `payload`
   * (docs/project/contracts/format.md, «Примитивные типы»). `null` не используется: необязательное поле без данных
   * не указывается.
   */
  @Serializable(with = JsonPayloadSerializer::class)
  data class JsonPayload(
      val json: JsonElement,
  ) : Payload {

      init {
          require(json != JsonNull) { "payload: null не используется" }
      }
  }
  ```
  `JsonPayloadSerializer.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.descriptors.SerialDescriptor
  import kotlinx.serialization.descriptors.buildClassSerialDescriptor
  import kotlinx.serialization.encoding.Decoder
  import kotlinx.serialization.encoding.Encoder
  import kotlinx.serialization.json.JsonDecoder
  import kotlinx.serialization.json.JsonEncoder

  /** [JsonPayload] в JSON — его дерево без обёртки. Модели пишутся только в JSON: другой формат — ClassCastException. */
  object JsonPayloadSerializer : KSerializer<JsonPayload> {

      override val descriptor: SerialDescriptor = buildClassSerialDescriptor(
          serialName = "io.github.nakulov.uidesign.runtime.JsonPayload",
      )

      override fun serialize(encoder: Encoder, value: JsonPayload) {
          (encoder as JsonEncoder).encodeJsonElement(value.json)
      }

      override fun deserialize(decoder: Decoder): JsonPayload =
          JsonPayload(json = (decoder as JsonDecoder).decodeJsonElement())
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*JsonPayload*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 5. Коммит «Payload без своего типа — дерево JSON» — тест и код вместе

### Задача 5: `payload` — тип, зарегистрированный приложением
- Создать: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/PayloadSerializer.kt`, `RegisteredPayload.kt`.
- Изменить: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/Payload.kt` — `@Serializable(with = PayloadSerializer::class)`.
- Создать: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/runtime/PayloadSerializerSpec.kt`, `PayloadSerializerSpecData.kt`.

- [x] 1. Тест:
  - зарегистрированный тип разбирается и пишется;
  - без регистрации — ошибка с подсказкой;
  - чужой тип при записи — ошибка.

  `PayloadSerializerSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import kotlinx.serialization.json.Json
  import kotlinx.serialization.json.buildJsonObject
  import kotlinx.serialization.json.put
  import kotlinx.serialization.modules.SerializersModule
  import kotlinx.serialization.serializer

  const val REGISTERED_PAYLOAD_JSON = """{"sku":"A1"}"""
  const val NOT_REGISTERED_MESSAGE =
      "payload: тип данных приложения не зарегистрирован — UiDesignJson { payload<…>() }"

  fun makeRegisteredJson(): Json {
      return Json {
          serializersModule = SerializersModule {
              contextual(
                  kClass = Payload::class,
                  serializer = RegisteredPayload(type = JsonPayload::class, serializer = serializer<JsonPayload>()),
              )
          }
      }
  }

  fun makeRegisteredPayload(): Payload {
      return JsonPayload(json = buildJsonObject { put(key = "sku", value = "A1") })
  }

  fun makeForeignPayload(): Payload {
      return object : Payload {}
  }
  ```
  `PayloadSerializerSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.json.Json
  import kotlinx.serialization.serializer

  class PayloadSerializerSpec : BehaviorSpec({
      val json = makeRegisteredJson()

      shouldReturnTest(makeRegisteredPayload(), options = TestOptions(name = "разбор: тип из регистрации")) {
          json.decodeFromString(serializer<Payload>(), REGISTERED_PAYLOAD_JSON)
      }

      shouldReturnTest(REGISTERED_PAYLOAD_JSON, options = TestOptions(name = "запись: тип из регистрации")) {
          json.encodeToString(serializer<Payload>(), makeRegisteredPayload())
      }

      shouldThrowWithMessageTest<SerializationException>(
          message = NOT_REGISTERED_MESSAGE,
          options = TestOptions(name = "разбор без регистрации — ошибка с подсказкой"),
      ) {
          Json.decodeFromString(serializer<Payload>(), REGISTERED_PAYLOAD_JSON)
      }

      // `require` в сериализаторе kotlinx.serialization оборачивает в JsonEncodingException — наследника
      // IllegalArgumentException.
      shouldThrowTest<IllegalArgumentException>(options = TestOptions(name = "запись чужого типа — ошибка")) {
          json.encodeToString(serializer<Payload>(), makeForeignPayload())
      }
  })
  ```
- [x] 2. Минимальный код. `PayloadSerializer.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.descriptors.SerialDescriptor
  import kotlinx.serialization.descriptors.buildClassSerialDescriptor
  import kotlinx.serialization.encoding.Decoder
  import kotlinx.serialization.encoding.Encoder
  import kotlinx.serialization.modules.SerializersModule

  private const val NOT_REGISTERED =
      "payload: тип данных приложения не зарегистрирован — UiDesignJson { payload<…>() }"

  /**
   * `payload` в JSON — сериализатором типа приложения из `UiDesignJson { payload<…>() }`: признака типа в JSON нет
   * (docs/project/contracts/format.md, «Примитивные типы»).
   */
  object PayloadSerializer : KSerializer<Payload> {

      override val descriptor: SerialDescriptor = buildClassSerialDescriptor(
          serialName = "io.github.nakulov.uidesign.runtime.Payload",
      )

      override fun serialize(encoder: Encoder, value: Payload) {
          encoder.encodeSerializableValue(findSerializer(encoder.serializersModule), value)
      }

      override fun deserialize(decoder: Decoder): Payload =
          decoder.decodeSerializableValue(findSerializer(decoder.serializersModule))

      private fun findSerializer(module: SerializersModule): KSerializer<Payload> =
          module.getContextual(Payload::class) ?: throw SerializationException(NOT_REGISTERED)
  }
  ```
  `RegisteredPayload.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.descriptors.SerialDescriptor
  import kotlinx.serialization.encoding.Decoder
  import kotlinx.serialization.encoding.Encoder
  import kotlin.reflect.KClass
  import kotlin.reflect.cast

  // Сериализатор типа приложения под общим типом Payload: так его находит PayloadSerializer.
  internal class RegisteredPayload<P : Payload>(
      private val type: KClass<P>,
      private val serializer: KSerializer<P>,
  ) : KSerializer<Payload> {

      override val descriptor: SerialDescriptor = serializer.descriptor

      override fun serialize(encoder: Encoder, value: Payload) {
          require(type.isInstance(value)) {
              "payload: ${value::class.simpleName} — не зарегистрированный тип ${type.simpleName}"
          }
          encoder.encodeSerializableValue(serializer, type.cast(value))
      }

      override fun deserialize(decoder: Decoder): P = decoder.decodeSerializableValue(serializer)
  }
  ```
  `Payload.kt` целиком:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  import kotlinx.serialization.Serializable

  /**
   * Данные приложения: реализуют модели приложения (docs/project/contracts/format.md, «Примитивные типы»). В JSON —
   * сериализатором типа, зарегистрированного в `UiDesignJson { payload<…>() }`.
   */
  @Serializable(with = PayloadSerializer::class)
  interface Payload
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*PayloadSerializerSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 5. Коммит «Payload разбирается типом, зарегистрированным приложением» — тест и код вместе

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — BUILD SUCCESSFUL
- [x] Что даёт этот PR — проверено: `ColorValue` и `payload` пишутся и читаются в формате контрактов.
- [x] Крайние случаи обработаны:
  - цвет в нижнем регистре и короткая запись;
  - полностью прозрачный цвет;
  - `payload` без регистрации;
  - `payload` чужого типа;
  - `JsonPayload(JsonNull)`.

## PR 2: формат `oneOf`, `base` и ролей разбирают рукописные сериализаторы
**Объём:**
- `runtime` и `runtime.json` — 9 файлов кода;
- `models/build.gradle.kts` — покрытие;
- 4 спеки с данными — 8 файлов;
- 2 модели для спек;
- итого ≈ 20 файлов.

### Задача 6: запись `oneOf`
- Создать: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/json/JsonWrapper.kt`, `OneOfVariant.kt`, `OneOfSerializer.kt`.
- Изменить: `kotlin/models/build.gradle.kts:106-114` — покрытие `runtime.json`.
- Создать: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/runtime/json/Shape.kt`, `OneOfSerializerSpec.kt`, `OneOfSerializerSpecData.kt`.

- [x] 1. Тест:
  - три вида вариантов разбираются и пишутся;
  - ошибки формы записи, незнакомого варианта и не-обёртки.

  `Shape.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  // Модель для спек runtime.json: варианты oneOf трёх видов записи и реализация базовой модели (Box).
  sealed interface Shape {

      data object Dot : Shape

      @Serializable
      @SerialName("Box")
      data class Box(
          @SerialName("side")
          val side: Int,
          @SerialName("label")
          val label: String? = null,
      ) : Shape

      data class Label(
          val value: String,
      ) : Shape
  }
  ```
  `OneOfSerializerSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import kotlinx.serialization.serializer

  const val SHAPE_NAME = "test/Shape"
  const val BOX_SIDE = 2
  const val CORNER = "угол"
  const val DOT_JSON = "\"dot\""
  const val BOX_JSON = """{"box":{"side":2}}"""
  const val LABEL_JSON = """{"label":"угол"}"""
  const val DOT_AS_OBJECT_JSON = """{"dot":{}}"""
  const val BOX_AS_STRING_JSON = "\"box\""
  const val CIRCLE_JSON = "\"circle\""
  const val NUMBER_JSON = "1"
  const val TWO_KEYS_JSON = """{"box":{"side":2},"dot":{}}"""
  const val DOT_AS_OBJECT_MESSAGE = "«dot»: вариант без данных записывается строкой"
  const val BOX_AS_STRING_MESSAGE = "«box»: вариант с данными записывается объектом"
  const val CIRCLE_MESSAGE = "test/Shape: незнакомый вариант «circle»"
  const val NUMBER_MESSAGE = "test/Shape: ожидается строка или объект с одним ключом, а не 1"
  const val TWO_KEYS_MESSAGE =
      """test/Shape: ожидается строка или объект с одним ключом, а не {"box":{"side":2},"dot":{}}"""

  fun makeShapeSerializer(): OneOfSerializer<Shape> {
      return OneOfSerializer(
          serialName = SHAPE_NAME,
          variants = listOf(
              OneOfVariant.Empty(name = "dot", value = Shape.Dot),
              OneOfVariant.Data(name = "box", type = Shape.Box::class, serializer = serializer<Shape.Box>()),
              OneOfVariant.Value(
                  name = "label",
                  type = Shape.Label::class,
                  serializer = serializer<String>(),
                  variantFunction = { value -> Shape.Label(value = value) },
                  valueFunction = { variant -> variant.value },
              ),
          ),
      )
  }

  fun makeDot(): Shape {
      return Shape.Dot
  }

  fun makeBox(): Shape {
      return Shape.Box(side = BOX_SIDE)
  }

  fun makeLabel(): Shape {
      return Shape.Label(value = CORNER)
  }
  ```
  `OneOfSerializerSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.json.Json

  class OneOfSerializerSpec : BehaviorSpec({
      val serializer = makeShapeSerializer()

      withGivens(
          nameFn = { case -> "разбор: ${case.arg1}" },
          case(arg1 = DOT_JSON, arg2 = makeDot()),
          case(arg1 = BOX_JSON, arg2 = makeBox()),
          case(arg1 = LABEL_JSON, arg2 = makeLabel()),
      ) { text, expected ->
          shouldReturnTest(expected) {
              Json.decodeFromString(serializer, text)
          }
      }

      withGivens(
          nameFn = { case -> "запись: ${case.arg2}" },
          case(arg1 = makeDot(), arg2 = DOT_JSON),
          case(arg1 = makeBox(), arg2 = BOX_JSON),
          case(arg1 = makeLabel(), arg2 = LABEL_JSON),
      ) { shape, expected ->
          shouldReturnTest(expected) {
              Json.encodeToString(serializer, shape)
          }
      }

      withGivens(
          nameFn = { case -> "ошибка разбора: ${case.arg1}" },
          case(arg1 = DOT_AS_OBJECT_JSON, arg2 = DOT_AS_OBJECT_MESSAGE),
          case(arg1 = BOX_AS_STRING_JSON, arg2 = BOX_AS_STRING_MESSAGE),
          case(arg1 = CIRCLE_JSON, arg2 = CIRCLE_MESSAGE),
          case(arg1 = NUMBER_JSON, arg2 = NUMBER_MESSAGE),
          case(arg1 = TWO_KEYS_JSON, arg2 = TWO_KEYS_MESSAGE),
      ) { text, message ->
          shouldThrowWithMessageTest<SerializationException>(message = message) {
              Json.decodeFromString(serializer, text)
          }
      }
  })
  ```
- [x] 2. Минимальный код. `JsonWrapper.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.json.JsonElement
  import kotlinx.serialization.json.JsonObject
  import kotlinx.serialization.json.JsonPrimitive

  // Запись с именем (format.md, «Запись значений»): строка — имя без данных, объект с одним ключом — имя и данные.
  internal fun readWrapper(element: JsonElement, owner: String): Pair<String, JsonElement?> = when {
      element is JsonPrimitive && element.isString -> element.content to null

      element is JsonObject && element.size == 1 ->
          element.entries
              .single()
              .toPair()

      else -> throw SerializationException(
          message = "$owner: ожидается строка или объект с одним ключом, а не $element",
      )
  }
  ```
  `OneOfVariant.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.json.Json
  import kotlinx.serialization.json.JsonElement
  import kotlinx.serialization.json.JsonPrimitive
  import kotlinx.serialization.json.buildJsonObject
  import kotlin.reflect.KClass
  import kotlin.reflect.cast

  /**
   * Вариант `oneOf` для [OneOfSerializer]: имя в JSON и вид записи (docs/project/contracts/format.md, «Запись
   * значений»).
   */
  sealed class OneOfVariant<T : Any>(
      val name: String,
  ) {

      internal abstract fun isChosen(value: T): Boolean

      internal abstract fun read(json: Json, data: JsonElement?): T

      internal abstract fun write(json: Json, value: T): JsonElement

      protected fun requireData(data: JsonElement?): JsonElement =
          data ?: throw SerializationException(message = "«$name»: вариант с данными записывается объектом")

      /** Вариант без данных — строка с именем: `"xs2"`. */
      class Empty<T : Any>(
          name: String,
          private val value: T,
      ) : OneOfVariant<T>(name) {

          override fun isChosen(value: T): Boolean = value == this.value

          override fun read(json: Json, data: JsonElement?): T {
              if (data != null) {
                  throw SerializationException(message = "«$name»: вариант без данных записывается строкой")
              }
              return value
          }

          override fun write(json: Json, value: T): JsonElement = JsonPrimitive(value = name)
      }

      /** Вариант-объект — `{ "custom": { "value": 6 } }`: поля пишет сериализатор класса варианта. */
      class Data<T : Any, V : T>(
          name: String,
          private val type: KClass<V>,
          private val serializer: KSerializer<V>,
      ) : OneOfVariant<T>(name) {

          override fun isChosen(value: T): Boolean = type.isInstance(value)

          override fun read(json: Json, data: JsonElement?): T = json.decodeFromJsonElement(serializer, requireData(data))

          override fun write(json: Json, value: T): JsonElement = buildJsonObject {
              put(key = name, element = json.encodeToJsonElement(serializer, type.cast(value)))
          }
      }

      /** Вариант с одним значением — `{ "fixed": "m" }`: класс варианта хранит его в поле `value`. */
      class Value<T : Any, V : T, I>(
          name: String,
          private val type: KClass<V>,
          private val serializer: KSerializer<I>,
          private val variantFunction: (I) -> V,
          private val valueFunction: (V) -> I,
      ) : OneOfVariant<T>(name) {

          override fun isChosen(value: T): Boolean = type.isInstance(value)

          override fun read(json: Json, data: JsonElement?): T =
              variantFunction(json.decodeFromJsonElement(serializer, requireData(data)))

          override fun write(json: Json, value: T): JsonElement = buildJsonObject {
              put(key = name, element = json.encodeToJsonElement(serializer, valueFunction(type.cast(value))))
          }
      }
  }
  ```
  `OneOfSerializer.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.descriptors.SerialDescriptor
  import kotlinx.serialization.descriptors.buildClassSerialDescriptor
  import kotlinx.serialization.encoding.Decoder
  import kotlinx.serialization.encoding.Encoder
  import kotlinx.serialization.json.JsonDecoder
  import kotlinx.serialization.json.JsonEncoder

  /**
   * Запись `oneOf` (docs/project/contracts/format.md, «Запись значений»): вариант без данных — строкой, с данными —
   * объектом с одним ключом. Генератор выпускает наследника на каждый `oneOf` и на каждое сужение поля до варианта.
   */
  open class OneOfSerializer<T : Any>(
      serialName: String,
      private val variants: List<OneOfVariant<T>>,
  ) : KSerializer<T> {

      override val descriptor: SerialDescriptor = buildClassSerialDescriptor(serialName)

      // Модели записываются только в JSON: другой формат — ClassCastException на приведении.
      override fun serialize(encoder: Encoder, value: T) {
          val json = encoder as JsonEncoder
          val variant = variants.first { variant -> variant.isChosen(value) }
          json.encodeJsonElement(variant.write(json.json, value))
      }

      override fun deserialize(decoder: Decoder): T {
          val json = decoder as JsonDecoder
          val owner = descriptor.serialName
          val (name, data) = readWrapper(json.decodeJsonElement(), owner)
          val variant = variants.firstOrNull { variant -> variant.name == name }
              ?: throw SerializationException(message = "$owner: незнакомый вариант «$name»")
          return variant.read(json.json, data)
      }
  }
  ```
  `kotlin/models/build.gradle.kts`: блок `kover` заменить на
  ```kotlin
  // Покрытие — только рукописного runtime: сгенерированные модели — данные, их поведение проверяют спеки desktopTest.
  kover {
      reports {
          filters {
              includes {
                  packages("$basePackage.runtime", "$basePackage.runtime.json")
              }
              excludes {
                  // KotlinValueClassFilter (intellij-coverage) не скрывает геттер value class, когда у класса есть
                  // статическое поле Companion (его даёт @Serializable). Снять, когда это исправят в intellij-coverage.
                  annotatedBy("$basePackage.runtime.ValueClassGetter")
              }
          }
      }
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*OneOfSerializerSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 5. Коммит «oneOf записывается строкой или объектом с одним ключом» — тест и код вместе

### Задача 7: регистрация продукта — реализации `base`, роли, `payload`
Одна задача: построитель регистрирует сразу реализации, роли и `payload`, а покрытие 100 проверяется на каждом `check`. Код без спеки этот порог не прошёл бы.
- Создать: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/Role.kt`.
- Создать: `kotlin/models/src/commonMain/kotlin/io/github/nakulov/uidesign/runtime/json/BaseSerializer.kt`, `RoleSerializer.kt`, `RegisteredRoles.kt`, `CustomRole.kt`, `UiDesignJsonBuilder.kt`.
- Создать: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/runtime/json/Tone.kt`.
- Создать спеки с данными: `BaseSerializerSpec.kt`, `BaseSerializerSpecData.kt`, `RoleSerializerSpec.kt`, `RoleSerializerSpecData.kt`, `UiDesignJsonBuilderSpec.kt`, `UiDesignJsonBuilderSpecData.kt`.

У `OneOfVariant` и `CustomRole` публичны только конструкторы. Их поведение (`internal`) проверяют спеки сериализаторов (KT-TEST-1 — спека на файл с публичным вызовом).

- [x] 1. Тест. `Tone.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import io.github.nakulov.uidesign.runtime.Role

  // Роль для спек runtime.json: роли продукта по имени и величина вне ролей (`custom`).
  sealed interface Tone : Role {

      val level: Int

      data class Named(
          override val name: String,
          override val level: Int,
      ) : Tone

      data class Custom(
          override val level: Int,
      ) : Tone {

          override val name: String = CustomRole.NAME
      }
  }
  ```
  `BaseSerializerSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import kotlinx.serialization.json.Json
  import kotlinx.serialization.serializer

  const val BASE_NAME = "test/Shape"
  const val REGISTERED_SIDE = 3
  const val REGISTERED_BOX_JSON = """{"Box":{"side":3}}"""
  const val CIRCLE_BASE_JSON = """{"Circle":{"side":3}}"""
  const val BOX_NAME_JSON = "\"Box\""
  const val CIRCLE_NOT_REGISTERED_MESSAGE = "test/Shape: «Circle» не зарегистрирован"
  const val BOX_NAME_MESSAGE = "test/Shape: «Box» записывается объектом"
  const val DOT_NOT_REGISTERED_MESSAGE = "test/Shape: Dot не зарегистрирован"

  fun makeShapeBaseSerializer(): BaseSerializer<Shape> {
      return BaseSerializer(serialName = BASE_NAME, baseClass = Shape::class)
  }

  fun makeShapeJson(): Json {
      val builder = UiDesignJsonBuilder()
      builder.implementation(
          base = Shape::class,
          type = Shape.Box::class,
          serializer = serializer<Shape.Box>(),
      )
      return builder.build()
  }

  fun makeRegisteredBox(): Shape {
      return Shape.Box(side = REGISTERED_SIDE)
  }

  fun makeUnregisteredDot(): Shape {
      return Shape.Dot
  }
  ```
  `BaseSerializerSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.SerializationException

  class BaseSerializerSpec : BehaviorSpec({
      val serializer = makeShapeBaseSerializer()
      val json = makeShapeJson()

      shouldReturnTest(makeRegisteredBox(), options = TestOptions(name = "разбор: ключ — имя реализации")) {
          json.decodeFromString(serializer, REGISTERED_BOX_JSON)
      }

      shouldReturnTest(REGISTERED_BOX_JSON, options = TestOptions(name = "запись: ключ — имя реализации")) {
          json.encodeToString(serializer, makeRegisteredBox())
      }

      withGivens(
          nameFn = { case -> "ошибка разбора: ${case.arg1}" },
          case(arg1 = CIRCLE_BASE_JSON, arg2 = CIRCLE_NOT_REGISTERED_MESSAGE),
          case(arg1 = BOX_NAME_JSON, arg2 = BOX_NAME_MESSAGE),
      ) { text, message ->
          shouldThrowWithMessageTest<SerializationException>(message = message) {
              json.decodeFromString(serializer, text)
          }
      }

      shouldThrowWithMessageTest<SerializationException>(
          message = DOT_NOT_REGISTERED_MESSAGE,
          options = TestOptions(name = "запись незарегистрированной реализации — ошибка"),
      ) {
          json.encodeToString(serializer, makeUnregisteredDot())
      }
  })
  ```
  `RoleSerializerSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import kotlinx.serialization.json.Json
  import kotlinx.serialization.serializer

  const val TONE_NAME = "test/Tone"
  const val TONE_SCALE = "Tone"
  const val WARM = "warm"
  const val WARM_LEVEL = 1
  const val CUSTOM_LEVEL = 5
  const val WARM_JSON = "\"warm\""
  const val CUSTOM_TONE_JSON = """{"custom":5}"""
  const val COLD_JSON = "\"cold\""
  const val WARM_AS_OBJECT_JSON = """{"warm":1}"""
  const val COLD_MESSAGE = "Tone: незнакомая роль «cold»"
  const val WARM_AS_OBJECT_MESSAGE = "Tone: роль «warm» записывается строкой"
  const val CUSTOM_NOT_ALLOWED_MESSAGE = "Tone: роль «custom» записывается строкой"
  const val OTHER_MESSAGE = "Tone: роль «other» не зарегистрирована"
  const val NO_ROLES_MESSAGE = "test/Tone: роли не зарегистрированы"

  fun makeToneSerializer(): RoleSerializer<Tone> {
      return RoleSerializer(serialName = TONE_NAME, roleClass = Tone::class)
  }

  fun makeToneJson(): Json {
      val builder = UiDesignJsonBuilder()
      builder.roles(
          type = Tone::class,
          scale = TONE_SCALE,
          roles = listOf(makeWarm()),
          custom = makeToneCustom(),
      )
      return builder.build()
  }

  fun makePlainToneJson(): Json {
      val builder = UiDesignJsonBuilder()
      builder.roles(
          type = Tone::class,
          scale = TONE_SCALE,
          roles = listOf(makeWarm()),
      )
      return builder.build()
  }

  fun makeToneCustom(): CustomRole<Tone, Int> {
      return CustomRole(
          serializer = serializer<Int>(),
          roleFunction = { level -> Tone.Custom(level = level) },
          valueFunction = { role -> role.level },
      )
  }

  fun makeWarm(): Tone {
      return Tone.Named(name = WARM, level = WARM_LEVEL)
  }

  fun makeCustomTone(): Tone {
      return Tone.Custom(level = CUSTOM_LEVEL)
  }

  fun makeOtherTone(): Tone {
      return Tone.Named(name = "other", level = WARM_LEVEL)
  }
  ```
  `RoleSerializerSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.json.Json

  class RoleSerializerSpec : BehaviorSpec({
      val serializer = makeToneSerializer()
      val json = makeToneJson()

      withGivens(
          nameFn = { case -> "разбор: ${case.arg1}" },
          case(arg1 = WARM_JSON, arg2 = makeWarm()),
          case(arg1 = CUSTOM_TONE_JSON, arg2 = makeCustomTone()),
      ) { text, expected ->
          shouldReturnTest(expected) {
              json.decodeFromString(serializer, text)
          }
      }

      withGivens(
          nameFn = { case -> "запись: ${case.arg2}" },
          case(arg1 = makeWarm(), arg2 = WARM_JSON),
          case(arg1 = makeCustomTone(), arg2 = CUSTOM_TONE_JSON),
      ) { tone, expected ->
          shouldReturnTest(expected) {
              json.encodeToString(serializer, tone)
          }
      }

      withGivens(
          nameFn = { case -> "ошибка разбора: ${case.arg1}" },
          case(arg1 = COLD_JSON, arg2 = COLD_MESSAGE),
          case(arg1 = WARM_AS_OBJECT_JSON, arg2 = WARM_AS_OBJECT_MESSAGE),
      ) { text, message ->
          shouldThrowWithMessageTest<SerializationException>(message = message) {
              json.decodeFromString(serializer, text)
          }
      }

      shouldThrowWithMessageTest<SerializationException>(
          message = CUSTOM_NOT_ALLOWED_MESSAGE,
          options = TestOptions(name = "custom у шкалы без величин вне ролей — ошибка"),
      ) {
          makePlainToneJson().decodeFromString(serializer, CUSTOM_TONE_JSON)
      }

      shouldThrowWithMessageTest<SerializationException>(
          message = OTHER_MESSAGE,
          options = TestOptions(name = "запись незарегистрированной роли — ошибка"),
      ) {
          json.encodeToString(serializer, makeOtherTone())
      }

      shouldThrowWithMessageTest<SerializationException>(
          message = NO_ROLES_MESSAGE,
          options = TestOptions(name = "разбор без ролей — ошибка"),
      ) {
          Json.decodeFromString(serializer, WARM_JSON)
      }

      shouldThrowWithMessageTest<SerializationException>(
          message = NO_ROLES_MESSAGE,
          options = TestOptions(name = "запись без ролей — ошибка"),
      ) {
          Json.encodeToString(serializer, makeWarm())
      }
  })
  ```
  `UiDesignJsonBuilderSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import io.github.nakulov.uidesign.runtime.ColorValue
  import io.github.nakulov.uidesign.runtime.ColorValueSerializer
  import io.github.nakulov.uidesign.runtime.JsonPayload
  import io.github.nakulov.uidesign.runtime.Payload
  import kotlinx.serialization.json.Json
  import kotlinx.serialization.json.buildJsonObject
  import kotlinx.serialization.json.put
  import kotlinx.serialization.serializer

  const val BUILDER_SCALE = "Tone"
  const val BUILDER_WARM = "warm"
  const val BUILDER_LEVEL = 1
  const val BUILDER_PAYLOAD_JSON = """{"sku":"A1"}"""
  const val REPEATED_IMPLEMENTATION_MESSAGE = "реализация «Box» уже зарегистрирована"
  const val REPEATED_SCALE_MESSAGE = "Tone: роли уже зарегистрированы"
  const val REPEATED_NAMES_MESSAGE = "Tone: имена ролей повторяются — warm"
  const val CUSTOM_NAME_MESSAGE = "Tone: имя роли «custom» занято"
  const val REPEATED_PAYLOAD_MESSAGE = "payload: тип уже зарегистрирован"

  fun makeBoxBuilder(): UiDesignJsonBuilder {
      val builder = UiDesignJsonBuilder()
      builder.implementation(
          base = Shape::class,
          type = Shape.Box::class,
          serializer = serializer<Shape.Box>(),
      )
      return builder
  }

  fun makeToneBuilder(): UiDesignJsonBuilder {
      val builder = UiDesignJsonBuilder()
      builder.roles(
          type = Tone::class,
          scale = BUILDER_SCALE,
          roles = listOf(makeBuilderWarm()),
      )
      return builder
  }

  fun makePayloadBuilder(): UiDesignJsonBuilder {
      val builder = UiDesignJsonBuilder()
      builder.payload<JsonPayload>()
      return builder
  }

  fun makeExtendedJson(): Json {
      val builder = UiDesignJsonBuilder()
      builder.serializersModule { contextual(kClass = ColorValue::class, serializer = ColorValueSerializer) }
      return builder.build()
  }

  fun makeBuilderWarm(): Tone {
      return Tone.Named(name = BUILDER_WARM, level = BUILDER_LEVEL)
  }

  fun makeBuilderCustomName(): Tone {
      return Tone.Named(name = CustomRole.NAME, level = BUILDER_LEVEL)
  }

  fun makeBuilderPayload(): Payload {
      return JsonPayload(json = buildJsonObject { put(key = "sku", value = "A1") })
  }
  ```
  `UiDesignJsonBuilderSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.github.nakulov.kotestkit.withGivens
  import io.github.nakulov.uidesign.runtime.ColorValue
  import io.github.nakulov.uidesign.runtime.ColorValueSerializer
  import io.github.nakulov.uidesign.runtime.JsonPayload
  import io.github.nakulov.uidesign.runtime.Payload
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.serializer

  class UiDesignJsonBuilderSpec : BehaviorSpec({
      shouldThrowWithMessageTest<IllegalArgumentException>(message = REPEATED_IMPLEMENTATION_MESSAGE) {
          makeBoxBuilder().implementation(
              base = Shape::class,
              type = Shape.Box::class,
              serializer = serializer<Shape.Box>(),
          )
      }

      shouldThrowWithMessageTest<IllegalArgumentException>(message = REPEATED_SCALE_MESSAGE) {
          makeToneBuilder().roles(
              type = Tone::class,
              scale = BUILDER_SCALE,
              roles = listOf(makeBuilderWarm()),
          )
      }

      withGivens(
          nameFn = { case -> "ошибка регистрации ролей: ${case.arg2}" },
          case(arg1 = listOf(makeBuilderWarm(), makeBuilderWarm()), arg2 = REPEATED_NAMES_MESSAGE),
          case(arg1 = listOf(makeBuilderCustomName()), arg2 = CUSTOM_NAME_MESSAGE),
      ) { roles, message ->
          shouldThrowWithMessageTest<IllegalArgumentException>(message = message) {
              UiDesignJsonBuilder().roles(
                  type = Tone::class,
                  scale = BUILDER_SCALE,
                  roles = roles,
              )
          }
      }

      shouldThrowWithMessageTest<IllegalArgumentException>(message = REPEATED_PAYLOAD_MESSAGE) {
          makePayloadBuilder().payload<JsonPayload>()
      }

      shouldReturnTest(
          makeBuilderPayload(),
          options = TestOptions(name = "payload<P>(): поле payload разбирается типом P"),
      ) {
          makePayloadBuilder().build()
              .decodeFromString(serializer<Payload>(), BUILDER_PAYLOAD_JSON)
      }

      shouldReturnTest(
          ColorValueSerializer,
          options = TestOptions(name = "serializersModule: свои правила попадают в Json"),
      ) {
          makeExtendedJson().serializersModule
              .getContextual(ColorValue::class)
      }
  })
  ```
- [x] 2. Минимальный код. `Role.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime

  /** Роль открытой шкалы (docs/project/contracts/format.md, «Типы в коде»): в JSON — её [name]. */
  interface Role {

      /** Имя роли в JSON; `custom` занято величиной вне ролей. */
      val name: String
  }
  ```
  `BaseSerializer.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.descriptors.SerialDescriptor
  import kotlinx.serialization.descriptors.buildClassSerialDescriptor
  import kotlinx.serialization.encoding.Decoder
  import kotlinx.serialization.encoding.Encoder
  import kotlinx.serialization.json.JsonDecoder
  import kotlinx.serialization.json.JsonEncoder
  import kotlinx.serialization.json.buildJsonObject
  import kotlin.reflect.KClass

  /**
   * Ссылка на базовую модель (docs/project/contracts/format.md, «Запись значений»): объект с одним ключом — именем
   * реализации. Реализации берутся из зарегистрированных в `UiDesignJson`; генератор выпускает наследника на `base`.
   */
  open class BaseSerializer<B : Any>(
      serialName: String,
      private val baseClass: KClass<B>,
  ) : KSerializer<B> {

      override val descriptor: SerialDescriptor = buildClassSerialDescriptor(serialName)

      // Модели записываются только в JSON: другой формат — ClassCastException на приведении.
      override fun serialize(encoder: Encoder, value: B) {
          val json = encoder as JsonEncoder
          val serializer = json.serializersModule.getPolymorphic(baseClass, value)
              ?: throw SerializationException(
                  message = "${descriptor.serialName}: ${value::class.simpleName} не зарегистрирован",
              )
          val data = json.json.encodeToJsonElement(serializer, value)
          json.encodeJsonElement(buildJsonObject { put(key = serializer.descriptor.serialName, element = data) })
      }

      override fun deserialize(decoder: Decoder): B {
          val json = decoder as JsonDecoder
          val owner = descriptor.serialName
          val (name, data) = readWrapper(json.decodeJsonElement(), owner)
          val serializer = json.serializersModule.getPolymorphic(baseClass, name)
              ?: throw SerializationException(message = "$owner: «$name» не зарегистрирован")
          val fields = data ?: throw SerializationException(message = "$owner: «$name» записывается объектом")
          return json.json.decodeFromJsonElement(serializer, fields)
      }
  }
  ```
  `RoleSerializer.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import io.github.nakulov.uidesign.runtime.Role
  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.descriptors.SerialDescriptor
  import kotlinx.serialization.descriptors.buildClassSerialDescriptor
  import kotlinx.serialization.encoding.Decoder
  import kotlinx.serialization.encoding.Encoder
  import kotlinx.serialization.modules.SerializersModule
  import kotlin.reflect.KClass

  /**
   * Ссылка на открытую шкалу (docs/project/contracts/format.md, «Типы в коде»): роли берутся из зарегистрированных в
   * `UiDesignJson`. Генератор выпускает наследника на каждый контракт `role`.
   */
  open class RoleSerializer<R : Role>(
      serialName: String,
      private val roleClass: KClass<R>,
  ) : KSerializer<R> {

      override val descriptor: SerialDescriptor = buildClassSerialDescriptor(serialName)

      override fun serialize(encoder: Encoder, value: R) {
          encoder.encodeSerializableValue(findRoles(encoder.serializersModule), value)
      }

      override fun deserialize(decoder: Decoder): R =
          decoder.decodeSerializableValue(findRoles(decoder.serializersModule))

      private fun findRoles(module: SerializersModule): KSerializer<R> = module.getContextual(roleClass)
          ?: throw SerializationException(message = "${descriptor.serialName}: роли не зарегистрированы")
  }
  ```
  `RegisteredRoles.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import io.github.nakulov.uidesign.runtime.Role
  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.descriptors.SerialDescriptor
  import kotlinx.serialization.descriptors.buildClassSerialDescriptor
  import kotlinx.serialization.encoding.Decoder
  import kotlinx.serialization.encoding.Encoder
  import kotlinx.serialization.json.JsonDecoder
  import kotlinx.serialization.json.JsonElement
  import kotlinx.serialization.json.JsonEncoder
  import kotlinx.serialization.json.JsonPrimitive
  import kotlinx.serialization.json.buildJsonObject

  // Роли продукта одной шкалы: имя в JSON ↔ роль; величина вне ролей — объектом `custom`, если шкала её разрешает.
  internal class RegisteredRoles<R : Role>(
      private val scale: String,
      roles: List<R>,
      private val custom: CustomRole<R, *>?,
  ) : KSerializer<R> {

      override val descriptor: SerialDescriptor = buildClassSerialDescriptor(serialName = "roles.$scale")

      private val byName = roles.associateBy { role -> role.name }

      // Модели записываются только в JSON: другой формат — ClassCastException на приведении.
      override fun serialize(encoder: Encoder, value: R) {
          val json = encoder as JsonEncoder
          json.encodeJsonElement(write(json, value))
      }

      override fun deserialize(decoder: Decoder): R {
          val json = decoder as JsonDecoder
          val (name, data) = readWrapper(json.decodeJsonElement(), owner = scale)
          return when {
              data == null -> byName[name] ?: throw SerializationException(message = "$scale: незнакомая роль «$name»")
              name == CustomRole.NAME && custom != null -> custom.read(json.json, data)
              else -> throw SerializationException(message = "$scale: роль «$name» записывается строкой")
          }
      }

      private fun write(json: JsonEncoder, value: R): JsonElement {
          val name = value.name
          return when {
              name == CustomRole.NAME && custom != null -> buildJsonObject {
                  put(key = name, element = custom.write(json.json, value))
              }

              byName[name] == value -> JsonPrimitive(value = name)

              else -> throw SerializationException(message = "$scale: роль «$name» не зарегистрирована")
          }
      }
  }
  ```
  `CustomRole.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import io.github.nakulov.uidesign.runtime.Role
  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.json.Json
  import kotlinx.serialization.json.JsonElement

  /**
   * Величина вне ролей у шкалы с `"custom": true` (docs/project/contracts/format.md, «Открытые шкалы»): в JSON —
   * `{ "custom": <величина> }`. Её передаёт сгенерированная функция регистрации ролей шкалы.
   */
  class CustomRole<R : Role, I>(
      private val serializer: KSerializer<I>,
      private val roleFunction: (I) -> R,
      private val valueFunction: (R) -> I,
  ) {

      companion object {

          const val NAME = "custom"
      }

      internal fun read(json: Json, data: JsonElement): R = roleFunction(json.decodeFromJsonElement(serializer, data))

      internal fun write(json: Json, role: R): JsonElement = json.encodeToJsonElement(serializer, valueFunction(role))
  }
  ```
  `UiDesignJsonBuilder.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.runtime.json

  import io.github.nakulov.uidesign.runtime.Payload
  import io.github.nakulov.uidesign.runtime.RegisteredPayload
  import io.github.nakulov.uidesign.runtime.Role
  import kotlinx.serialization.KSerializer
  import kotlinx.serialization.json.Json
  import kotlinx.serialization.modules.SerializersModule
  import kotlinx.serialization.modules.SerializersModuleBuilder
  import kotlinx.serialization.modules.polymorphic
  import kotlinx.serialization.serializer
  import kotlin.reflect.KClass

  /**
   * Регистрация продукта для разбора моделей из JSON: реализации базовой модели, роли открытых шкал, тип `payload`.
   * Повтор и занятое имя — [IllegalArgumentException] при сборке `UiDesignJson`. Ошибки разбора и записи —
   * `SerializationException`, наследник [IllegalArgumentException]: достаточно одного `catch`.
   */
  class UiDesignJsonBuilder internal constructor() {

      private val implementations = mutableSetOf<String>()
      private val scales = mutableSetOf<KClass<*>>()
      private val moduleConsumers = mutableListOf<(SerializersModuleBuilder) -> Unit>()

      private var hasPayload = false

      /** Реализация базовой модели [base]: имя в JSON — `serialName` сериализатора, `@SerialName` класса. */
      fun <B : Any, T : B> implementation(
          base: KClass<B>,
          type: KClass<T>,
          serializer: KSerializer<T>,
      ) {
          val name = serializer.descriptor.serialName
          require(name !in implementations) { "реализация «$name» уже зарегистрирована" }
          implementations.add(name)
          moduleConsumers.add { module -> module.polymorphic(base) { subclass(type, serializer) } }
      }

      /** Роли открытой шкалы [type] с именем [scale]; [custom] — величина вне ролей, если шкала её разрешает. */
      fun <R : Role> roles(
          type: KClass<R>,
          scale: String,
          roles: List<R>,
          custom: CustomRole<R, *>? = null,
      ) {
          val names = roles.map { role -> role.name }
          val repeated = names.groupingBy { name -> name }
              .eachCount()
              .filterValues { count -> count > 1 }
              .keys
          require(type !in scales) { "$scale: роли уже зарегистрированы" }
          require(repeated.isEmpty()) { "$scale: имена ролей повторяются — ${repeated.joinToString()}" }
          require(CustomRole.NAME !in names) { "$scale: имя роли «${CustomRole.NAME}» занято" }
          scales.add(type)
          val registered = RegisteredRoles(
              scale = scale,
              roles = roles,
              custom = custom,
          )
          moduleConsumers.add { module -> module.contextual(type, registered) }
      }

      /** Тип данных приложения в полях `payload`: без регистрации `payload` в JSON — ошибка разбора. */
      inline fun <reified P : Payload> payload() {
          payload(P::class, serializer<P>())
      }

      /** То же, что `payload<P>()`, с явным сериализатором. */
      fun <P : Payload> payload(type: KClass<P>, serializer: KSerializer<P>) {
          require(!hasPayload) { "payload: тип уже зарегистрирован" }
          hasPayload = true
          moduleConsumers.add { module -> module.contextual(Payload::class, RegisteredPayload(type, serializer)) }
      }

      /** Запасной выход: свои правила `SerializersModule` поверх регистрации. */
      fun serializersModule(moduleConsumer: SerializersModuleBuilder.() -> Unit) {
          val module = SerializersModule(moduleConsumer)
          moduleConsumers.add { builder -> builder.include(module) }
      }

      internal fun build(): Json {
          val module = SerializersModule {
              moduleConsumers.forEach { consumer -> consumer(this) }
          }
          return Json {
              // Строгий разбор до #354: незнакомый ключ и неверное значение — ошибки, а не значения по умолчанию.
              ignoreUnknownKeys = false
              coerceInputValues = false
              // Пришедший null у необязательного поля — «не передано»; запись — без null (format.md, «Запись значений»).
              explicitNulls = false
              // Запись не зависит от значений по умолчанию читателя другой версии.
              encodeDefaults = true
              serializersModule = module
          }
      }
  }
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :models:desktopTest --tests '*SerializerSpec*' --tests '*UiDesignJsonBuilderSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`. Kover может не засчитать тело `inline payload<P>()`. Тогда ⚠️: сообщить пользователю, порог не снижать.
- [x] 5. Коммит «Продукт регистрирует реализации base, роли и payload» — тест и код вместе

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — BUILD SUCCESSFUL
- [x] Что даёт этот PR — проверено: `oneOf`, `base` и роли пишутся и читаются в формате контрактов, ошибки называют путь контракта.
- [x] Крайние случаи обработаны:
  - вариант не в той форме;
  - объект из двух ключей;
  - число вместо обёртки;
  - реализация без регистрации;
  - роль без регистрации и шкала без ролей;
  - `custom` у шкалы без величин вне ролей;
  - повторы регистрации.

## PR 3: генератор выпускает модели, готовые к записи в JSON
**Объём:**
- связывание: 4 файла и `LinkerSpecData`;
- эмиттеры и имена: 12 файлов;
- `KotlinOutputSpec`, `KotlinOutputSpecData`, `GeneratorSpecData`;
- итого ≈ 20 файлов.

Внутри блока промежуточный коммит может оставить `:models` несобранным: модели уже ссылаются на сериализаторы, которых ещё нет. Задачи проверяют `:generator`; блок целиком проверяет «Приёмка».

### Задача 8: связывание отмечает вариант-значение и суженное поле
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/linking/Variant.kt` — `Data.isValue`.
- Изменить: `.../linking/Field.kt` — `isNarrowed`.
- Изменить: `.../linking/DeclarationLinker.kt:114-138` — `makeVariants`.
- Изменить: `.../linking/FieldLinker.kt:56-73` — `makeNarrowed`.
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/linking/LinkerSpecData.kt:236,290,405,600` — ожидаемые флаги.

- [x] 1. Тест — правки `LinkerSpecData.kt`:
  - `makePressableDeclaration`, поле `APPEARANCE_PROP` с `type = plain`: после `isOverride = true,` добавить `isNarrowed = true,`;
  - `Variant.Data(name = FILL_VARIANT, fields = listOf(fill))` → `Variant.Data(name = FILL_VARIANT, fields = listOf(fill), isValue = true)`;
  - объявление `core/f/F`: `Variant.Data(name = KEPT, fields = listOf(integer))` → `Variant.Data(name = KEPT, fields = listOf(integer), isValue = true)`;
  - `makeLeftDeclaration`: `Variant.Data(name = "alpha", fields = listOf(alpha))` → `Variant.Data(name = "alpha", fields = listOf(alpha), isValue = true)`.

  Варианты-объекты (`PLAIN`, `SIZE`, `BORDER`, `OFFSET`, `custom` у Spacing) остаются без флага. Поле-ссылка на класс варианта `makeBorderField` остаётся без `isNarrowed`.
- [x] 2. Минимальный код. `Variant.kt` — `Data`:
  ```kotlin
      // `isValue` — вариант с одним значением без своего объекта (`{ "fixed": "m" }`): в JSON — значение поля `value`.
      data class Data(
          override val name: String,
          val fields: List<Field>,
          val isValue: Boolean = false,
      ) : Variant
  ```
  `Field.kt` — после `val notLessThan: String? = null,` добавить
  ```kotlin
      // Поле базовой модели сужено до одного варианта oneOf: в JSON остаётся обёртка варианта.
      val isNarrowed: Boolean = false,
  ```
  `DeclarationLinker.kt` — конец `makeVariants`: `return listOf(Variant.Data(name = index.getVariantName(union, element), fields = variantFields))` заменить на
  ```kotlin
          return listOf(
              Variant.Data(
                  name = index.getVariantName(union, element),
                  fields = variantFields,
                  isValue = kind != null || !isVariantObject(union, element),
              ),
          )
      }

      private fun isVariantObject(union: ContractSource, element: Node): Boolean =
          index.isVariantObject(index.getSource(union, element.getText(Constructs.REF)))
  ```
  Закрывающая `}` прежней `makeVariants` уходит в этот фрагмент: правка заменяет строку `return …` и следующую за ней `}`.

  `FieldLinker.kt` — в `makeNarrowed` вызов `field.copy(…)` заменить на
  ```kotlin
          return field.copy(
              type = narrowed,
              isOverride = true,
              default = findDefault(override, type) ?: field.default,
              isNarrowed = narrowed != type,
          )
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*LinkerSpec*'` — `BUILD SUCCESSFUL`
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 5. Коммит «Связывание отмечает вариант-значение и суженное поле» — тест и код вместе

### Задача 9: модели помечены для kotlinx.serialization
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/KotlinNames.kt` — имена kotlinx.serialization и сериализаторов.
- Создать: `.../emitting/SerialAnnotations.kt`, `.../emitting/KotlinFiles.kt`.
- Изменить: `.../emitting/FieldCode.kt`, `ObjectEmitter.kt`, `EnumEmitter.kt`, `NamedEmitter.kt`, `KotlinOutput.kt`.
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpecData.kt` — тексты `SPACING_TEXT`, `COUNT_TEXT`, `SIZING_TEXT`, `BOX_TEXT`, `WEIGHT_TEXT`, `DIVIDER_TEXT`, `FEED_TEXT`.
- Изменить: `kotlin/generator/src/test/.../GeneratorSpecData.kt` — `SAMPLE_KOTLIN`.

- [x] 1. Падающий тест — в `KotlinOutputSpecData.kt` заменить константы (`SPACING_TEXT` — промежуточный вариант: `FieldCode` уже ставит `@SerialName` свойству варианта `oneOf`, `@Serializable` добавит задача 10):
  ````kotlin
  const val SPACING_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.foundation.spacing

  import kotlinx.serialization.SerialName

  public sealed interface Spacing {
      public val `value`: Int

      public data object Zero : Spacing {
          override val `value`: Int = 0
      }

      public data class Custom(
          @SerialName("value")
          override val `value`: Int,
      ) : Spacing {
          init {
              require(`value` >= 0) { "value: меньше 0" }
          }
      }
  }
  """
  const val COUNT_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.text

  import kotlin.jvm.JvmInline
  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @JvmInline
  @Serializable
  public value class Count(
      @SerialName("value")
      public val `value`: Int,
  ) {
      init {
          require(`value` >= 1) { "value: меньше 1" }
      }
  }
  """
  const val SIZING_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.layout

  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @Serializable
  public enum class LayoutSizing {
      @SerialName("hug")
      Hug,
      @SerialName("fill")
      Fill,
  }
  """
  const val BOX_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.components.box

  import io.github.nakulov.uidesign.core.component.Component
  import io.github.nakulov.uidesign.core.component.ComponentId
  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @Serializable
  @SerialName("Box")
  public data class Box(
      @SerialName("id")
      override val id: ComponentId? = null,
      @SerialName("width")
      public val width: Int,
      @SerialName("enabled")
      public val enabled: Boolean = true,
  ) : Component {
      init {
          require(width >= 0) { "width: меньше 0" }
      }
  }
  """
  const val WEIGHT_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.text

  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @Serializable
  public enum class Weight(
      public val `value`: Int,
  ) {
      @SerialName("regular")
      Regular(`value` = 400),
      @SerialName("bold")
      Bold(`value` = 700),
      ;
  }
  """
  const val DIVIDER_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.components.divider

  import kotlinx.serialization.Serializable

  @Serializable
  public data object Divider
  """
  const val FEED_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.components.feed

  import io.github.nakulov.uidesign.components.banner.Banner
  import io.github.nakulov.uidesign.core.component.Component
  import io.github.nakulov.uidesign.runtime.Payload
  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @Serializable
  public data class Feed<T : Component>(
      @SerialName("items")
      public val items: List<T>,
      @SerialName("tags")
      public val tags: Set<String>,
      @SerialName("payload")
      public val payload: Payload? = null,
      @SerialName("banner")
      public val banner: Banner<out Component>? = null,
  )
  """
  ````
  `GeneratorSpecData.kt` — `SAMPLE_KOTLIN`:
  ````kotlin
  const val SAMPLE_KOTLIN = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.sample

  import kotlin.jvm.JvmInline
  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @JvmInline
  @Serializable
  public value class Sample(
      @SerialName("value")
      public val `value`: Int,
  ) {
      init {
          require(`value` >= 0) { "value: меньше 0" }
      }
  }
  """
  ````
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*' --tests '*GeneratorSpec*'` — падает: `expected:<[TextFile(path=io/github/nakulov/uidesign/core/text/Count.kt, text=// Сгенерировано… import kotlin.jvm.JvmInline\nimport kotlinx.serialization.SerialName…` but was без `kotlinx.serialization`.
- [x] 3. Минимальный код. `KotlinNames.kt` целиком:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.MemberName
  import io.github.nakulov.uidesign.generator.linking.Name

  private const val RUNTIME = "runtime"
  private const val JSON_RUNTIME = "json"
  private const val SERIALIZATION = "kotlinx.serialization"
  private const val SERIALIZABLE_CLASS = "Serializable"
  private const val SERIAL_NAME_CLASS = "SerialName"
  private const val SERIALIZER_FUNCTION = "serializer"
  private const val SERIALIZER_SUFFIX = "Serializer"

  // Пакет на сущность: `<база>.<слой>.<сущность в нижнем регистре>`, рукописные типы — в `<база>.runtime`, машинерия
  // формата JSON — в `<база>.runtime.json`; свой сериализатор типа — объект `<Тип>Serializer` рядом с типом.
  internal class KotlinNames(
      private val basePackage: String,
  ) {

      companion object {

          const val COLOR_VALUE = "ColorValue"
          const val PARAMETER = "T"
          const val NAME_FORMAT = "%N"
          const val STRING_FORMAT = "%S"
          const val ARGUMENT_FORMAT = "%N·=·%L"

          val SERIALIZABLE = ClassName(SERIALIZATION, SERIALIZABLE_CLASS)
          val SERIAL_NAME = ClassName(SERIALIZATION, SERIAL_NAME_CLASS)
          val SERIALIZER = MemberName(SERIALIZATION, SERIALIZER_FUNCTION)

          fun toPascal(name: String): String = name.replaceFirstChar { char -> char.uppercaseChar() }
      }

      private val runtimePackage = "$basePackage.$RUNTIME"
      private val jsonPackage = "$runtimePackage.$JSON_RUNTIME"

      fun getPackage(name: Name): String {
          val entityPackage = name.entity
              .lowercase()
              .replace(oldChar = '/', newChar = '.')
          return "$basePackage.$entityPackage"
      }

      fun getClassName(name: Name): ClassName = ClassName(getPackage(name), name.simple)

      fun getRuntimeClass(simple: String): ClassName = ClassName(runtimePackage, simple)

      fun getJsonClass(simple: String): ClassName = ClassName(jsonPackage, simple)

      // `Appearance` и вариант `plain` — `AppearancePlainSerializer`: сериализатор поля, суженного до варианта.
      fun getSerializerName(name: Name, variant: String? = null): ClassName {
          val suffix = variant?.let { value -> toPascal(value) }
              .orEmpty()
          val simple = "${name.simple}$suffix$SERIALIZER_SUFFIX"
          return ClassName(getPackage(name), simple)
      }

      // Имя типа в ошибках разбора — путь контракта: `core/component/Component`.
      fun getSerialName(name: Name): String = "${name.entity}/${name.simple}"
  }
  ```
  `SerialAnnotations.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.AnnotationSpec
  import io.github.nakulov.uidesign.generator.linking.Name

  private const val WITH_FORMAT = "with·=·%T::class"

  // Аннотации kotlinx.serialization в выводе: ключ JSON — имя из контракта (KT-CLASS-11), свой сериализатор — `with`.
  internal class SerialAnnotations(
      private val names: KotlinNames,
  ) {

      fun getSerialName(name: String): AnnotationSpec = AnnotationSpec.builder(KotlinNames.SERIAL_NAME)
          .addMember(KotlinNames.STRING_FORMAT, name)
          .build()

      fun getSerializable(): AnnotationSpec = AnnotationSpec.builder(KotlinNames.SERIALIZABLE)
          .build()

      fun getSerializableWith(name: Name, variant: String? = null): AnnotationSpec =
          AnnotationSpec.builder(KotlinNames.SERIALIZABLE)
              .addMember(WITH_FORMAT, names.getSerializerName(name, variant))
              .build()
  }
  ```
  `KotlinFiles.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.FileSpec
  import io.github.nakulov.uidesign.generator.files.TextFile

  private const val COMMENT = "Сгенерировано из contracts/: не править."
  private const val INDENT = "    "

  // Файл вывода: комментарий «не править», импорты без kotlin.*, отступ 4 пробела; путь — пакет папками.
  internal class KotlinFiles {

      fun makeSpec(packageName: String, simple: String): FileSpec.Builder = FileSpec.builder(packageName, simple)
          .addFileComment(COMMENT)
          .addKotlinDefaultImports(includeJvm = false, includeJs = false)
          .indent(INDENT)

      fun toTextFile(spec: FileSpec): TextFile = TextFile(
          path = "${spec.packageName.replace(oldChar = '.', newChar = '/')}/${spec.name}.kt",
          text = spec.toString(),
      )
  }
  ```
  `FieldCode.kt` — конструктор и `getProperty`:
  ```kotlin
  // Поле в коде (format.md, «Свойства»): необязательное — `T? = null`, `default` и `defaultsTo` — значение; ключ JSON —
  // `@SerialName`, поле, суженное до варианта, — сериализатор варианта.
  internal class FieldCode(
      private val types: TypeNames,
      private val values: ValueCode,
      private val annotations: SerialAnnotations,
  ) {

      fun getProperty(field: Field, isAbstract: Boolean = false): PropertySpec {
          val builder = PropertySpec.builder(field.name, types.getFieldType(field))
          if (field.isOverride) {
              builder.addModifiers(KModifier.OVERRIDE)
          }
          if (!isAbstract) {
              builder.initializer(KotlinNames.NAME_FORMAT, field.name)
                  .addAnnotation(annotations.getSerialName(field.name))
          }
          val type = field.type
          if (field.isNarrowed && type is TypeUse.Declared) {
              builder.addAnnotation(annotations.getSerializableWith(type.name, type.variant))
          }
          return builder.build()
      }
  ```
  Остальное в `FieldCode.kt` без изменений; добавить импорт `io.github.nakulov.uidesign.generator.linking.TypeUse`.

  `ObjectEmitter.kt` целиком:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.TypeSpec
  import com.squareup.kotlinpoet.TypeVariableName
  import io.github.nakulov.uidesign.generator.linking.Declaration

  // `object` → `@Serializable data class`; без полей — `data object`; обобщённый — `<T : Base>`; реализация — `: Base`
  // и `@SerialName` с именем реализации: ключ обёртки в JSON (format.md, «Запись значений»).
  internal class ObjectEmitter(
      private val names: KotlinNames,
      private val fields: FieldCode,
      private val requires: RequireCode,
      private val annotations: SerialAnnotations,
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
          builder.addAnnotation(annotations.getSerializable())
          declaration.bound?.let { bound ->
              builder.addTypeVariable(TypeVariableName(KotlinNames.PARAMETER, names.getClassName(bound)))
          }
          declaration.parent?.let { parent ->
              builder.addAnnotation(annotations.getSerialName(simple))
                  .addSuperinterface(names.getClassName(parent))
          }
          return builder.addModifiers(KModifier.DATA)
              .build()
      }
  }
  ```
  `EnumEmitter.kt`:
  - конструктор — добавить `private val annotations: SerialAnnotations,` третьим параметром;
  - в `getType` первую строку заменить на
    ```kotlin
            val builder = TypeSpec.enumBuilder(declaration.name.simple)
                .addAnnotation(annotations.getSerializable())
    ```
  - в `makeConstant` первую строку заменить на
    ```kotlin
            val constant = TypeSpec.anonymousClassBuilder()
                .addAnnotation(annotations.getSerialName(entry.name))
    ```
  - комментарий класса: `// `enum` → `@Serializable enum class`, в JSON — имя значения; с `valueType` — величина в поле `value` каждого значения.`

  `NamedEmitter.kt`:
  - конструктор — добавить `private val annotations: SerialAnnotations,` третьим параметром;
  - `.addAnnotation(JvmInline::class)` заменить на
    ```kotlin
              .addAnnotation(JvmInline::class)
              .addAnnotation(annotations.getSerializable())
    ```

  `KotlinOutput.kt` целиком:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.FileSpec
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Name

  // Файлы — по пути: вывод детерминирован.
  internal class KotlinOutput(
      basePackage: String,
      private val declarations: List<Declaration>,
  ) {

      private val names = KotlinNames(basePackage)
      private val files = KotlinFiles()
      private val types = TypeNames(names)
      private val values = ValueCode(names, types)
      private val annotations = SerialAnnotations(names)
      private val requires = RequireCode(
          declarations = declarations.associateBy { declaration -> declaration.name },
          types,
          values,
      )
      private val fields = FieldCode(
          types,
          values,
          annotations,
      )
      private val objects = ObjectEmitter(
          names = names,
          fields = fields,
          requires = requires,
          annotations = annotations,
      )
      private val bases = BaseEmitter(fields)
      private val enums = EnumEmitter(
          types,
          values,
          annotations,
      )
      private val unions = UnionEmitter(
          names = names,
          types = types,
          values = values,
          fields = fields,
          requires = requires,
      )
      private val roles = RoleEmitter(names, types)
      private val named = NamedEmitter(
          fields,
          requires,
          annotations,
      )

      fun makeFiles(): List<TextFile> = declarations.flatMap { declaration ->
          getTypes(declaration).map { type -> makeTypeFile(declaration.name, type) }
      }
          .map { spec -> files.toTextFile(spec) }
          .sortedBy { file -> file.path }

      private fun getTypes(declaration: Declaration): List<TypeSpec> = when (declaration) {
          is Declaration.ObjectType -> listOf(objects.getType(declaration))
          is Declaration.BaseType -> listOf(bases.getType(declaration))
          is Declaration.EnumType -> listOf(enums.getType(declaration))
          is Declaration.UnionType -> listOf(unions.getType(declaration))
          is Declaration.RoleType -> listOf(roles.getType(declaration))
          is Declaration.NamedType -> listOf(named.getType(declaration))
      }

      private fun makeTypeFile(name: Name, type: TypeSpec): FileSpec =
          files.makeSpec(names.getPackage(name), requireNotNull(type.name))
              .addType(type)
              .build()
  }
  ```
  `UnionEmitter`, `BaseEmitter` и `RoleEmitter` получают аннотации в задаче 10.
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*' --tests '*GeneratorSpec*'` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 6. Коммит «Модели помечены @Serializable и @SerialName» — тест и код вместе

### Задача 10: свои сериализаторы `oneOf`, `base`, ролей и суженных полей
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/UnionEmitter.kt`, `BaseEmitter.kt`, `RoleEmitter.kt` — `@Serializable(with = …)`, `Role`.
- Создать: `.../emitting/SerializerEmitter.kt`.
- Изменить: `.../emitting/KotlinOutput.kt` — файлы сериализаторов.
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt`:
  - тексты `SPACING_TEXT`, `TINT_TEXT`, `COMPONENT_TEXT`;
  - файлы сериализаторов;
  - случай «шкала с вариантом-значением и суженное поле».

- [x] 1. Падающий тест. `KotlinOutputSpecData.kt`:
  - заменить `SPACING_TEXT`, `TINT_TEXT`, `COMPONENT_TEXT`;
  - добавить константы и функции ниже;
  - добавить импорт `io.github.nakulov.uidesign.generator.linking.Field`, если его нет.

  ````kotlin
  const val SPACING_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.foundation.spacing

  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @Serializable(with = SpacingSerializer::class)
  public sealed interface Spacing {
      public val `value`: Int

      public data object Zero : Spacing {
          override val `value`: Int = 0
      }

      @Serializable
      public data class Custom(
          @SerialName("value")
          override val `value`: Int,
      ) : Spacing {
          init {
              require(`value` >= 0) { "value: меньше 0" }
          }
      }
  }
  """
  const val SPACING_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.foundation.spacing

  import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
  import io.github.nakulov.uidesign.runtime.json.OneOfVariant
  import kotlinx.serialization.serializer

  public object SpacingSerializer : OneOfSerializer<Spacing>(
      serialName = "foundation/spacing/Spacing",
      variants = listOf(
          OneOfVariant.Empty(name = "zero", value = Spacing.Zero),
          OneOfVariant.Data(
              name = "custom",
              type = Spacing.Custom::class,
              serializer = serializer<Spacing.Custom>(),
          ),
      ),
  )
  """
  const val TINT_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.foundation.colorrole

  import io.github.nakulov.uidesign.runtime.ColorValue
  import io.github.nakulov.uidesign.runtime.Role
  import kotlinx.serialization.Serializable

  @Serializable(with = TintSerializer::class)
  public interface Tint : Role {
      public val `value`: ColorValue

      public data class Custom(
          override val `value`: ColorValue,
      ) : Tint {
          override val name: String = "custom"
      }
  }
  """
  const val TINT_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.foundation.colorrole

  import io.github.nakulov.uidesign.runtime.json.RoleSerializer

  public object TintSerializer : RoleSerializer<Tint>(
      serialName = "foundation/colorRole/Tint",
      roleClass = Tint::class,
  )
  """
  const val COMPONENT_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import kotlinx.serialization.Serializable

  @Serializable(with = ComponentSerializer::class)
  public interface Component {
      public val id: ComponentId?
  }
  """
  const val COMPONENT_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import io.github.nakulov.uidesign.runtime.json.BaseSerializer

  public object ComponentSerializer : BaseSerializer<Component>(
      serialName = "core/component/Component",
      baseClass = Component::class,
  )
  """
  const val SIZE_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.size

  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @Serializable(with = SizeSerializer::class)
  public sealed interface Size {
      public data object Hug : Size

      public data class Fixed(
          @SerialName("value")
          public val `value`: Int,
      ) : Size
  }
  """
  const val SIZE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.size

  import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
  import io.github.nakulov.uidesign.runtime.json.OneOfVariant
  import kotlinx.serialization.serializer

  public object SizeSerializer : OneOfSerializer<Size>(
      serialName = "core/size/Size",
      variants = listOf(
          OneOfVariant.Empty(name = "hug", value = Size.Hug),
          OneOfVariant.Value(
              name = "fixed",
              type = Size.Fixed::class,
              serializer = serializer<Int>(),
              variantFunction = { value -> Size.Fixed(value = value) },
              valueFunction = { variant -> variant.value },
          ),
      ),
  )
  """
  const val SIZE_FIXED_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.size

  import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
  import io.github.nakulov.uidesign.runtime.json.OneOfVariant
  import kotlinx.serialization.serializer

  public object SizeFixedSerializer : OneOfSerializer<Size.Fixed>(
      serialName = "core/size/Size",
      variants = listOf(
          OneOfVariant.Value(
              name = "fixed",
              type = Size.Fixed::class,
              serializer = serializer<Int>(),
              variantFunction = { value -> Size.Fixed(value = value) },
              valueFunction = { variant -> variant.value },
          ),
      ),
  )
  """
  const val FRAME_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.frame

  import io.github.nakulov.uidesign.core.size.Size
  import io.github.nakulov.uidesign.core.size.SizeFixedSerializer
  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  @Serializable
  public data class Frame(
      @SerialName("size")
      @Serializable(with = SizeFixedSerializer::class)
      public val size: Size.Fixed,
  )
  """

  internal fun makeSpacingSerializerFile(): TextFile {
      return TextFile(
          path = "io/github/nakulov/uidesign/foundation/spacing/SpacingSerializer.kt",
          text = SPACING_SERIALIZER_TEXT,
      )
  }

  internal fun makeTintSerializerFile(): TextFile {
      return TextFile(
          path = "io/github/nakulov/uidesign/foundation/colorrole/TintSerializer.kt",
          text = TINT_SERIALIZER_TEXT,
      )
  }

  internal fun makeComponentSerializerFile(): TextFile {
      return TextFile(
          path = "io/github/nakulov/uidesign/core/component/ComponentSerializer.kt",
          text = COMPONENT_SERIALIZER_TEXT,
      )
  }

  internal fun makeSizeDeclaration(): Declaration {
      return Declaration.UnionType(
          name = makeSizeTypeName(),
          variants = listOf(
              Variant.Empty(name = "hug"),
              Variant.Data(
                  name = "fixed",
                  fields = listOf(
                      Field(
                          name = Constructs.VALUE,
                          type = TypeUse.Primitive(kind = Constructs.INTEGER),
                          isRequired = true,
                      ),
                  ),
                  isValue = true,
              ),
          ),
      )
  }

  internal fun makeFrameDeclaration(): Declaration {
      return Declaration.ObjectType(
          name = Name(entity = "core/frame", simple = "Frame"),
          fields = listOf(
              Field(
                  name = "size",
                  type = TypeUse.Declared(name = makeSizeTypeName(), variant = "fixed"),
                  isRequired = true,
                  isNarrowed = true,
              ),
          ),
      )
  }

  internal fun makeFrameFiles(): List<TextFile> {
      return listOf(
          TextFile(path = "io/github/nakulov/uidesign/core/frame/Frame.kt", text = FRAME_TEXT),
          TextFile(path = "io/github/nakulov/uidesign/core/size/Size.kt", text = SIZE_TEXT),
          TextFile(
              path = "io/github/nakulov/uidesign/core/size/SizeFixedSerializer.kt",
              text = SIZE_FIXED_SERIALIZER_TEXT,
          ),
          TextFile(path = "io/github/nakulov/uidesign/core/size/SizeSerializer.kt", text = SIZE_SERIALIZER_TEXT),
      )
  }

  private fun makeSizeTypeName(): Name {
      return Name(entity = "core/size", simple = "Size")
  }
  ````

  `KotlinOutputSpec.kt` — ожидаемые списки:
  ```kotlin
          case(
              arg1 = "шкала с общей величиной",
              arg2 = listOf(makeSpacingDeclaration()),
              arg3 = listOf(makeSpacingFile(), makeSpacingSerializerFile()),
          ),
          case(
              arg1 = "роль с custom",
              arg2 = listOf(makeTintDeclaration()),
              arg3 = listOf(makeTintFile(), makeTintSerializerFile()),
          ),
          …
          case(
              arg1 = "базовая модель",
              arg2 = listOf(makeComponentDeclaration()),
              arg3 = listOf(makeComponentFile(), makeComponentSerializerFile()),
          ),
          …
          case(
              arg1 = "вариант-значение и поле, суженное до него",
              arg2 = listOf(makeSizeDeclaration(), makeFrameDeclaration()),
              arg3 = makeFrameFiles(),
          ),
          case(
              arg1 = "файлы — по пути, не по порядку описаний",
              arg2 = listOf(makeSpacingDeclaration(), makeCountDeclaration()),
              arg3 = listOf(
                  makeCountFile(),
                  makeSpacingFile(),
                  makeSpacingSerializerFile(),
              ),
          ),
  ```
  Случай «вариант-значение…» ставится перед последним. Список из трёх и больше файлов — каждый файл на своей строке (KT-FMT-11).
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*'` — падает: `expected:<[TextFile(path=…/Spacing.kt, text=…@Serializable(with = SpacingSerializer::class)…), TextFile(path=…/SpacingSerializer.kt…` but was один файл без `with`.
- [x] 3. Минимальный код. `SerializerEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Name
  import io.github.nakulov.uidesign.generator.linking.Variant

  private const val ONE_OF_SERIALIZER = "OneOfSerializer"
  private const val ONE_OF_VARIANT = "OneOfVariant"
  private const val BASE_SERIALIZER = "BaseSerializer"
  private const val ROLE_SERIALIZER = "RoleSerializer"
  private const val BASE_CLASS = "baseClass"
  private const val ROLE_CLASS = "roleClass"
  private const val ONE_OF_FORMAT = "\n⇥serialName·=·%S,\nvariants·=·listOf(\n⇥%L⇤),\n⇤"
  private const val REGISTERED_FORMAT = "\n⇥serialName·=·%S,\n%N·=·%T::class,\n⇤"
  private const val ITEM_FORMAT = "%L,\n"
  private const val EMPTY_FORMAT = "%T.Empty(name·=·%S,·value·=·%T)"
  private const val DATA_FORMAT = "%T.Data(\n⇥name·=·%S,\ntype·=·%T::class,\nserializer·=·%M<%T>(),\n⇤)"
  private const val VALUE_FORMAT = "%T.Value(\n⇥name·=·%S,\ntype·=·%T::class,\nserializer·=·%M<%T>(),\n" +
      "variantFunction·=·{·value·->·%T(value·=·value)·},\nvalueFunction·=·{·variant·->·variant.value·},\n⇤)"

  // Свои сериализаторы формата (docs/project/contracts/format.md, «Запись значений») — наследники рукописных
  // `OneOfSerializer`, `BaseSerializer`, `RoleSerializer` из `runtime.json`: объект на тип и на сужение поля до варианта.
  // Параметры суперкласса — один блок: KotlinPoet печатает его как есть, переносы задают форматы.
  internal class SerializerEmitter(
      private val names: KotlinNames,
      private val types: TypeNames,
  ) {

      fun getUnion(declaration: Declaration.UnionType): TypeSpec = getOneOf(
          serializer = names.getSerializerName(declaration.name),
          union = declaration.name,
          type = names.getClassName(declaration.name),
          variants = declaration.variants,
      )

      // Сужение `Appearance` до `plain`: запись та же — `{ "plain": {} }`, другой вариант — ошибка разбора.
      fun getNarrowed(declaration: Declaration.UnionType, variant: Variant): TypeSpec = getOneOf(
          serializer = names.getSerializerName(declaration.name, variant.name),
          union = declaration.name,
          type = getVariantClass(declaration.name, variant),
          variants = listOf(variant),
      )

      fun getBase(declaration: Declaration.BaseType): TypeSpec = getRegistered(
          superclass = BASE_SERIALIZER,
          classParameter = BASE_CLASS,
          name = declaration.name,
      )

      fun getRole(declaration: Declaration.RoleType): TypeSpec = getRegistered(
          superclass = ROLE_SERIALIZER,
          classParameter = ROLE_CLASS,
          name = declaration.name,
      )

      private fun getOneOf(
          serializer: ClassName,
          union: Name,
          type: ClassName,
          variants: List<Variant>,
      ): TypeSpec {
          val items = CodeBlock.builder()
          variants.forEach { variant -> items.add(ITEM_FORMAT, getVariant(union, variant)) }
          return TypeSpec.objectBuilder(serializer)
              .superclass(names.getJsonClass(ONE_OF_SERIALIZER).parameterizedBy(type))
              .addSuperclassConstructorParameter(
                  ONE_OF_FORMAT,
                  names.getSerialName(union),
                  items.build(),
              )
              .build()
      }

      private fun getRegistered(
          superclass: String,
          classParameter: String,
          name: Name,
      ): TypeSpec {
          val type = names.getClassName(name)
          return TypeSpec.objectBuilder(names.getSerializerName(name))
              .superclass(names.getJsonClass(superclass).parameterizedBy(type))
              .addSuperclassConstructorParameter(
                  REGISTERED_FORMAT,
                  names.getSerialName(name),
                  classParameter,
                  type,
              )
              .build()
      }

      private fun getVariant(union: Name, variant: Variant): CodeBlock {
          val oneOfVariant = names.getJsonClass(ONE_OF_VARIANT)
          val type = getVariantClass(union, variant)
          return when (variant) {
              is Variant.Empty -> CodeBlock.of(
                  EMPTY_FORMAT,
                  oneOfVariant,
                  variant.name,
                  type,
              )

              is Variant.Data -> if (variant.isValue) {
                  CodeBlock.of(
                      VALUE_FORMAT,
                      oneOfVariant,
                      variant.name,
                      type,
                      KotlinNames.SERIALIZER,
                      types.getTypeName(variant.fields.single().type),
                      type,
                  )
              } else {
                  CodeBlock.of(
                      DATA_FORMAT,
                      oneOfVariant,
                      variant.name,
                      type,
                      KotlinNames.SERIALIZER,
                      type,
                  )
              }
          }
      }

      private fun getVariantClass(union: Name, variant: Variant): ClassName = names.getClassName(union)
          .nestedClass(KotlinNames.toPascal(variant.name))
  }
  ```
  `UnionEmitter.kt`:
  - конструктор — добавить `private val annotations: SerialAnnotations,` последним параметром;
  - в `getType` после `.addModifiers(KModifier.SEALED)` добавить `.addAnnotation(annotations.getSerializableWith(declaration.name))`;
  - в `getVariant` после блока `val builder = if (data.isEmpty()) { … } else { … }` добавить
    ```kotlin
            // Вариант-объект пишет сериализатор класса; у варианта-значения класс — только контейнер `value`.
            if (variant is Variant.Data && !variant.isValue) {
                builder.addAnnotation(annotations.getSerializable())
            }
    ```

  `BaseEmitter.kt` целиком:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.linking.Declaration

  // `base` → `interface` с полями без значений: реализации — и библиотека, и продукт; в JSON — `<Base>Serializer`.
  internal class BaseEmitter(
      private val fields: FieldCode,
      private val annotations: SerialAnnotations,
  ) {

      fun getType(declaration: Declaration.BaseType): TypeSpec {
          val builder = TypeSpec.interfaceBuilder(declaration.name.simple)
              .addAnnotation(annotations.getSerializableWith(declaration.name))
          declaration.fields.forEach { field -> builder.addProperty(fields.getProperty(field, isAbstract = true)) }
          return builder.build()
      }
  }
  ```
  `RoleEmitter.kt` — `getType` и шапка:
  ```kotlin
  private const val CUSTOM_CLASS = "Custom"
  private const val ROLE = "Role"

  // `role` → `interface : Role` с `value` (format.md, «Типы в коде»), `custom` — `data class Custom`; в JSON роль —
  // её имя, разбор — по ролям продукта из `UiDesignJson`.
  internal class RoleEmitter(
      private val names: KotlinNames,
      private val types: TypeNames,
      private val annotations: SerialAnnotations,
  ) {

      fun getType(declaration: Declaration.RoleType): TypeSpec {
          val role = names.getClassName(declaration.name)
          val valueType = types.getTypeName(declaration.valueType)
          val builder = TypeSpec.interfaceBuilder(role)
              .addAnnotation(annotations.getSerializableWith(declaration.name))
              .addSuperinterface(names.getRuntimeClass(ROLE))
              .addProperty(
                  PropertySpec.builder(Constructs.VALUE, valueType)
                      .build(),
              )
          if (declaration.isCustom) {
              builder.addType(makeCustom(role, valueType))
          }
          return builder.build()
      }
  ```
  `makeCustom` без изменений.

  `KotlinOutput.kt`:
  - эмиттеры:
    ```kotlin
        private val bases = BaseEmitter(fields, annotations)
        private val unions = UnionEmitter(
            names = names,
            types = types,
            values = values,
            fields = fields,
            requires = requires,
            annotations = annotations,
        )
        private val roles = RoleEmitter(
            names,
            types,
            annotations,
        )
        private val serializers = SerializerEmitter(names, types)
    ```
  - `makeFiles`, `getTypes` и новый `getNarrowedTypes`:
    ```kotlin
        fun makeFiles(): List<TextFile> {
            val own = declarations.flatMap { declaration ->
                getTypes(declaration).map { type -> makeTypeFile(declaration.name, type) }
            }
            val narrowed = getNarrowedTypes().map { (union, type) -> makeTypeFile(union, type) }
            return (own + narrowed).map { spec -> files.toTextFile(spec) }
                .sortedBy { file -> file.path }
        }

        // Рядом с типом — его сериализатор формата: у `oneOf`, `base` и роли.
        private fun getTypes(declaration: Declaration): List<TypeSpec> = when (declaration) {
            is Declaration.ObjectType -> listOf(objects.getType(declaration))
            is Declaration.BaseType -> listOf(bases.getType(declaration), serializers.getBase(declaration))
            is Declaration.EnumType -> listOf(enums.getType(declaration))
            is Declaration.UnionType -> listOf(unions.getType(declaration), serializers.getUnion(declaration))
            is Declaration.RoleType -> listOf(roles.getType(declaration), serializers.getRole(declaration))
            is Declaration.NamedType -> listOf(named.getType(declaration))
        }

        // Сериализатор — на пару «oneOf, вариант», сколько бы полей ни сужали тип до неё; лежит рядом с oneOf.
        private fun getNarrowedTypes(): List<Pair<Name, TypeSpec>> {
            val unionsByName = declarations.filterIsInstance<Declaration.UnionType>()
                .associateBy { union -> union.name }
            return declarations.filterIsInstance<Declaration.ObjectType>()
                .flatMap { declaration -> declaration.fields }
                .filter { field -> field.isNarrowed }
                .map { field -> field.type }
                .filterIsInstance<TypeUse.Declared>()
                .distinct()
                .map { type ->
                    val union = unionsByName.getValue(type.name)
                    val variant = union.variants.first { variant -> variant.name == type.variant }
                    type.name to serializers.getNarrowed(union, variant)
                }
        }
    ```
  - добавить импорт `io.github.nakulov.uidesign.generator.linking.TypeUse`.
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 6. Коммит «Генератор выпускает сериализаторы oneOf, base, ролей и суженных полей» — тест и код вместе

### Приёмка
- [x] Запустить `kotlin/gradlew -p kotlin build` — BUILD SUCCESSFUL
- [x] Что даёт этот PR — проверено:
  - сгенерированные модели `kotlin/models/build/generated/contracts/commonMain` компилируются с плагином сериализации;
  - есть `AppearancePlainSerializer.kt` и `AppearanceControlSerializer.kt`;
  - у `Text.appearance` стоит `@Serializable(with = AppearancePlainSerializer::class)`.
- [x] Крайние случаи обработаны:
  - вариант-объект без полей (`data object` с `@Serializable`);
  - вариант-значение без `@Serializable`;
  - одно сужение на несколько полей — один сериализатор;
  - ссылка на класс варианта без сужения — без `with`.

## PR 4: нарушения формата — ошибки, продукт регистрирует свои модели
**Объём:**
- `RequireCode` и спека — 3 файла;
- `RegistrationEmitter`, `KotlinOutput`, `KotlinNames` — 3 файла;
- `KotlinOutputSpec` с данными и `GeneratorSpecData` — 3 файла;
- спеки моделей и `ProductBanner` — 5 файлов;
- `format.md`;
- итого ≈ 15 файлов.

### Задача 11: смешение реализаций и пустой массив — ошибки
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/RequireCode.kt:11-12,53-57` — две проверки.
- Изменить: `kotlin/generator/src/test/.../emitting/RequireCodeSpec.kt`, `RequireCodeSpecData.kt` — случаи.
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/components/pressable/PressableSpec.kt`, `PressableSpecData.kt` — смешение в модели.

- [x] 1. Падающий тест. `RequireCodeSpecData.kt` — добавить:
  ```kotlin
  const val SAME_IMPLEMENTATION_CODE =
      "require(pressed::class == default::class) { \"pressed: другая реализация, чем default\" }\n"
  const val NOT_EMPTY_CODE = "require(items == null || items.isNotEmpty()) { \"items: пустой массив\" }\n"
  const val NO_CHECK_CODE = ""

  internal fun makeStatesFields(): List<Field> {
      return listOf(
          Field(
              name = "default",
              type = TypeUse.Parameter,
              isRequired = true,
          ),
          Field(
              name = "pressed",
              type = TypeUse.Parameter,
              isRequired = true,
              defaultsTo = "default",
          ),
      )
  }

  internal fun makeOptionalItemsFields(): List<Field> {
      return listOf(
          Field(
              name = "items",
              type = TypeUse.Items(item = TypeUse.Primitive(kind = Constructs.STRING), isUnique = false),
              isRequired = false,
          ),
      )
  }

  internal fun makeRequiredItemsFields(): List<Field> {
      return listOf(
          Field(
              name = "items",
              type = TypeUse.Items(item = TypeUse.Primitive(kind = Constructs.STRING), isUnique = false),
              isRequired = true,
          ),
      )
  }
  ```
  `RequireCodeSpec.kt` — в `withGivens` после последнего `case` добавить:
  ```kotlin
          case(
              arg1 = "defaultsTo у параметра — та же реализация",
              arg2 = makeStatesFields(),
              arg3 = SAME_IMPLEMENTATION_CODE,
          ),
          case(
              arg1 = "необязательный массив — не пустой",
              arg2 = makeOptionalItemsFields(),
              arg3 = NOT_EMPTY_CODE,
          ),
          case(
              arg1 = "обязательный массив — без проверки",
              arg2 = makeRequiredItemsFields(),
              arg3 = NO_CHECK_CODE,
          ),
  ```
  `PressableSpecData.kt` — добавить:
  ```kotlin
  const val MIXED_MESSAGE = "pressed: другая реализация, чем default"

  fun makeOtherLeaf(): Component {
      return object : Component {
          override val id: ComponentId? = null
          override val layout: Layout = makeHugLayout()
          override val padding: Padding = Padding.All(value = Spacing.Zero)
          override val appearance: Appearance = Appearance.Plain()
          override val indicators: List<ComponentIndicator>? = null
          override val events: Set<Event>? = null
      }
  }
  ```
  `PressableSpec.kt` — в конец спеки добавить (с импортом `io.github.nakulov.kotestkit.shouldThrowWithMessageTest`):
  ```kotlin
      shouldThrowWithMessageTest<IllegalArgumentException>(
          message = MIXED_MESSAGE,
          options = TestOptions(name = "pressed другой реализации, чем default, — ошибка"),
      ) {
          PressableStates(default = leaf, pressed = makeOtherLeaf())
      }
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*RequireCodeSpec*'` — падает: `expected:<require(pressed::class == default::class) {…}> but was:<>`
- [x] 3. Минимальный код — `RequireCode.kt`:
  - константы после `REQUIRE_FORMAT`:
    ```kotlin
    private const val SAME_CLASS_FORMAT = "%N::class·==·%N::class"
    private const val NOT_EMPTY_FORMAT = "%N·==·null·||·%N.isNotEmpty()"
    ```
  - комментарий класса дополнить строками:
    ```kotlin
    // `defaultsTo` у параметра — та же реализация, что у поля по умолчанию (format.md:457); необязательный массив —
    // не пустой (правило 5 «Записи значений»).
    ```
  - `getChecks` целиком:
    ```kotlin
        private fun getChecks(field: Field, fields: List<Field>): List<Pair<CodeBlock, String>> {
            val order = fields.firstOrNull { sibling -> sibling.name == field.notLessThan }
                ?.let { lower -> getOrder(field, lower) to "${field.name}: меньше ${lower.name}" }
            val sameImplementation = fields.firstOrNull { sibling ->
                field.type == TypeUse.Parameter && sibling.name == field.defaultsTo
            }
                ?.let { default ->
                    CodeBlock.of(SAME_CLASS_FORMAT, field.name, default.name) to
                        "${field.name}: другая реализация, чем ${default.name}"
                }
            val notEmpty = if (!field.isRequired && field.type is TypeUse.Items) {
                CodeBlock.of(NOT_EMPTY_FORMAT, field.name, field.name) to "${field.name}: пустой массив"
            } else {
                null
            }
            return getBoundChecks(field) + listOfNotNull(order, sameImplementation, notEmpty)
        }
    ```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*RequireCodeSpec*'` — `BUILD SUCCESSFUL`. Затем `kotlin/gradlew -p kotlin :models:desktopTest --tests '*PressableSpec*'` — `BUILD SUCCESSFUL`.
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:check` и `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 6. Коммит «Смешение реализаций и пустой массив — ошибки разбора» — тест и код вместе

### Задача 12: функции регистрации и точка входа `UiDesignJson`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/KotlinNames.kt` — `toCamel`, корневой пакет, функции регистрации, `ENTRY`, `JSON`.
- Создать: `.../emitting/RegistrationEmitter.kt`.
- Изменить: `.../emitting/KotlinOutput.kt` — файлы регистрации, `UiDesignJson.kt`.
- Изменить: `kotlin/generator/src/test/.../emitting/KotlinOutputSpec.kt`, `KotlinOutputSpecData.kt` — файлы регистрации и точки входа.
- Изменить: `kotlin/generator/src/test/.../GeneratorSpecData.kt` — точка входа в выводе.
- Создать: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/ProductBanner.kt`, `UiDesignJsonSpec.kt`, `UiDesignJsonSpecData.kt` — регистрация продукта на сгенерированном коде.

- [x] 1. Падающий тест. `KotlinOutputSpecData.kt` — добавить:
  ````kotlin
  const val ENTRY_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign

  import io.github.nakulov.uidesign.runtime.json.UiDesignJsonBuilder
  import kotlinx.serialization.json.Json

  /**
   * Json моделей дизайн-системы: реализации библиотеки уже зарегистрированы, продукт добавляет
   * свои в [configureConsumer] — `component<…>()`, роли шкал, `payload<…>()`. Повтор регистрации —
   * [IllegalArgumentException]; ошибки разбора и записи — `SerializationException`, наследник
   * [IllegalArgumentException].
   */
  public object UiDesignJson {
      public operator fun invoke(configureConsumer: UiDesignJsonBuilder.() -> Unit = {}): Json {
          val builder = UiDesignJsonBuilder()
          configureConsumer(builder)
          return builder.build()
      }
  }
  """
  const val BOX_ENTRY_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign

  import io.github.nakulov.uidesign.components.box.Box
  import io.github.nakulov.uidesign.core.component.component
  import io.github.nakulov.uidesign.runtime.json.UiDesignJsonBuilder
  import kotlinx.serialization.json.Json

  /**
   * Json моделей дизайн-системы: реализации библиотеки уже зарегистрированы, продукт добавляет
   * свои в [configureConsumer] — `component<…>()`, роли шкал, `payload<…>()`. Повтор регистрации —
   * [IllegalArgumentException]; ошибки разбора и записи — `SerializationException`, наследник
   * [IllegalArgumentException].
   */
  public object UiDesignJson {
      public operator fun invoke(configureConsumer: UiDesignJsonBuilder.() -> Unit = {}): Json {
          val builder = UiDesignJsonBuilder()
          builder.component<Box>()
          configureConsumer(builder)
          return builder.build()
      }
  }
  """
  const val COMPONENT_REGISTRATION_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.core.component

  import io.github.nakulov.uidesign.runtime.json.UiDesignJsonBuilder
  import kotlinx.serialization.serializer

  public inline fun <reified T : Component> UiDesignJsonBuilder.component() {
      implementation(base = Component::class, type = T::class, serializer = serializer<T>())
  }
  """
  const val TINT_REGISTRATION_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign.foundation.colorrole

  import io.github.nakulov.uidesign.runtime.ColorValue
  import io.github.nakulov.uidesign.runtime.json.CustomRole
  import io.github.nakulov.uidesign.runtime.json.UiDesignJsonBuilder
  import kotlinx.serialization.serializer

  public fun UiDesignJsonBuilder.tints(vararg roles: Tint) {
      roles(
          type = Tint::class,
          scale = "Tint",
          roles = roles.toList(),
          custom = CustomRole(
              serializer = serializer<ColorValue>(),
              roleFunction = { value -> Tint.Custom(value = value) },
              valueFunction = { role -> role.value },
          ),
      )
  }
  """

  internal fun makeEntryFile(): TextFile {
      return TextFile(path = ENTRY_PATH, text = ENTRY_TEXT)
  }

  internal fun makeBoxEntryFile(): TextFile {
      return TextFile(path = ENTRY_PATH, text = BOX_ENTRY_TEXT)
  }

  internal fun makeComponentRegistrationFile(): TextFile {
      return TextFile(
          path = "io/github/nakulov/uidesign/core/component/ComponentRegistration.kt",
          text = COMPONENT_REGISTRATION_TEXT,
      )
  }

  internal fun makeTintRegistrationFile(): TextFile {
      return TextFile(
          path = "io/github/nakulov/uidesign/foundation/colorrole/TintRegistration.kt",
          text = TINT_REGISTRATION_TEXT,
      )
  }
  ````
  и константу `const val ENTRY_PATH = "io/github/nakulov/uidesign/UiDesignJson.kt"`.

  `KotlinOutputSpec.kt` — каждый ожидаемый список начинается с `makeEntryFile()`: путь `…/uidesign/UiDesignJson.kt` идёт раньше `…/uidesign/components/…`, `core/…` и `foundation/…`. Кроме того:
  - «реализация базовой модели» — `listOf(makeBoxEntryFile(), makeBoxFile())`;
  - «роль с custom» и «базовая модель» — каждый файл на своей строке (KT-FMT-11):
    ```kotlin
              arg3 = listOf(
                  makeEntryFile(),
                  makeTintFile(),
                  makeTintRegistrationFile(),
                  makeTintSerializerFile(),
              ),
    ```
    ```kotlin
              arg3 = listOf(
                  makeEntryFile(),
                  makeComponentFile(),
                  makeComponentRegistrationFile(),
                  makeComponentSerializerFile(),
              ),
    ```
  - остальные списки из трёх и больше файлов — так же;
  - «вариант-значение…» — `listOf(makeEntryFile()) + makeFrameFiles()`.

  `GeneratorSpecData.kt` — в `makeSampleOutput()`:
  - первым элементом добавить `TextFile(path = "io/github/nakulov/uidesign/UiDesignJson.kt", text = SAMPLE_ENTRY_KOTLIN)`;
  - добавить константу `SAMPLE_ENTRY_KOTLIN` с текстом, равным `ENTRY_TEXT` (дословная копия: данные спек не ссылаются друг на друга).

  `ProductBanner.kt` (desktopTest):
  ```kotlin
  package io.github.nakulov.uidesign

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
  import kotlinx.serialization.SerialName
  import kotlinx.serialization.Serializable

  // Компонент продукта для спеки UiDesignJson: реализует базовую модель вне библиотеки.
  @Serializable
  @SerialName("ProductBanner")
  data class ProductBanner(
      @SerialName("title")
      val title: String,
      @SerialName("id")
      override val id: ComponentId? = null,
      @SerialName("layout")
      override val layout: Layout = Layout(
          width = LayoutDimension(sizing = LayoutSizing.Hug),
          height = LayoutDimension(sizing = LayoutSizing.Hug),
      ),
      @SerialName("padding")
      override val padding: Padding = Padding.All(value = Spacing.Zero),
      @SerialName("appearance")
      override val appearance: Appearance = Appearance.Plain(),
      @SerialName("indicators")
      override val indicators: List<ComponentIndicator>? = null,
      @SerialName("events")
      override val events: Set<Event>? = null,
  ) : Component
  ```
  `UiDesignJsonSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign

  import io.github.nakulov.uidesign.foundation.colorrole.ColorRole
  import io.github.nakulov.uidesign.foundation.colorrole.ThemedColor
  import io.github.nakulov.uidesign.runtime.ColorValue

  const val SALE = "Скидка"
  const val BANNER_JSON = """{"ProductBanner":{"title":"Скидка"}}"""
  const val CUSTOM_COLOR_JSON = """{"custom":{"light":"#000000","dark":"#FFFFFF"}}"""
  const val BANNER_NOT_REGISTERED_MESSAGE = "core/component/Component: «ProductBanner» не зарегистрирован"
  const val REPEATED_BANNER_MESSAGE = "реализация «ProductBanner» уже зарегистрирована"
  const val CUSTOM_ROLE_NAME_MESSAGE = "ColorRole: имя роли «custom» занято"
  const val BLACK_ARGB = 0xFF000000L
  const val WHITE_ARGB = 0xFFFFFFFFL

  fun makeBanner(): ProductBanner {
      return ProductBanner(title = SALE)
  }

  fun makeCustomColor(): ColorRole {
      return ColorRole.Custom(value = makeBlackOnWhite())
  }

  fun makeBlackOnWhite(): ThemedColor {
      return ThemedColor(light = ColorValue(argb = BLACK_ARGB), dark = ColorValue(argb = WHITE_ARGB))
  }
  ```
  `UiDesignJsonSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
  import io.github.nakulov.uidesign.core.component.Component
  import io.github.nakulov.uidesign.core.component.component
  import io.github.nakulov.uidesign.foundation.colorrole.ColorRole
  import io.github.nakulov.uidesign.foundation.colorrole.colorRoles
  import io.kotest.core.spec.style.BehaviorSpec
  import kotlinx.serialization.SerializationException
  import kotlinx.serialization.serializer

  class UiDesignJsonSpec : BehaviorSpec({
      shouldReturnTest(makeBanner(), options = TestOptions(name = "компонент продукта после component<T>()")) {
          UiDesignJson { component<ProductBanner>() }
              .decodeFromString(serializer<Component>(), BANNER_JSON)
      }

      shouldThrowWithMessageTest<SerializationException>(
          message = BANNER_NOT_REGISTERED_MESSAGE,
          options = TestOptions(name = "компонент продукта без регистрации — ошибка"),
      ) {
          UiDesignJson().decodeFromString(serializer<Component>(), BANNER_JSON)
      }

      shouldThrowWithMessageTest<IllegalArgumentException>(message = REPEATED_BANNER_MESSAGE) {
          UiDesignJson {
              component<ProductBanner>()
              component<ProductBanner>()
          }
      }

      shouldReturnTest(makeCustomColor(), options = TestOptions(name = "custom у ColorRole после colorRoles()")) {
          UiDesignJson { colorRoles() }
              .decodeFromString(serializer<ColorRole>(), CUSTOM_COLOR_JSON)
      }

      shouldThrowWithMessageTest<IllegalArgumentException>(message = CUSTOM_ROLE_NAME_MESSAGE) {
          UiDesignJson { colorRoles(makeCustomColor()) }
      }
  })
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*' --tests '*GeneratorSpec*'` — падает: `expected:<[TextFile(path=io/github/nakulov/uidesign/UiDesignJson.kt, …` but was список без `UiDesignJson.kt`.
- [x] 3. Минимальный код. `KotlinNames.kt`:
  - после `private const val SERIALIZER_SUFFIX = "Serializer"` добавить
    ```kotlin
    private const val PLURAL = "s"
    private const val JSON_PACKAGE = "kotlinx.serialization.json"
    private const val JSON_CLASS = "Json"
    ```
  - в `companion object` добавить
    ```kotlin
            const val ENTRY = "UiDesignJson"

            val JSON = ClassName(JSON_PACKAGE, JSON_CLASS)

            fun toCamel(name: String): String = name.replaceFirstChar { char -> char.lowercaseChar() }
    ```
  - в класс добавить
    ```kotlin
        fun getRootClass(simple: String): ClassName = ClassName(basePackage, simple)

        // `component<T>()` у базовой модели `Component`.
        fun getBaseFunction(name: Name): MemberName = MemberName(getPackage(name), toCamel(name.simple))

        // `colorRoles(…)` у роли `ColorRole`, `icons(…)` у `Icon`.
        fun getRolesFunction(name: Name): MemberName {
            val simple = "${toCamel(name.simple)}$PLURAL"
            return MemberName(getPackage(name), simple)
        }
    ```

  `RegistrationEmitter.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.FunSpec
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.LambdaTypeName
  import com.squareup.kotlinpoet.ParameterSpec
  import com.squareup.kotlinpoet.TypeSpec
  import com.squareup.kotlinpoet.TypeVariableName
  import com.squareup.kotlinpoet.UNIT
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Name

  private const val BUILDER = "UiDesignJsonBuilder"
  private const val CUSTOM_ROLE = "CustomRole"
  private const val CUSTOM_CLASS = "Custom"
  private const val ROLES = "roles"
  private const val CONFIGURE = "configureConsumer"
  private const val INVOKE = "invoke"
  private const val EMPTY_LAMBDA = "{}"
  private const val IMPLEMENTATION_FORMAT =
      "implementation(base·=·%T::class,·type·=·%T::class,·serializer·=·%M<%T>())"
  private const val ROLES_FORMAT = "roles(\n⇥type·=·%T::class,\nscale·=·%S,\nroles·=·roles.toList(),\n%L⇤)\n"
  private const val CUSTOM_FORMAT = "custom·=·%T(\n⇥serializer·=·%M<%T>(),\n" +
      "roleFunction·=·{·value·->·%T(value·=·value)·},\nvalueFunction·=·{·role·->·role.value·},\n⇤),\n"
  private const val BUILDER_FORMAT = "val·builder·=·%T()"
  private const val REGISTER_FORMAT = "builder.%M<%T>()"
  private const val CONFIGURE_FORMAT = "configureConsumer(builder)"
  private const val BUILD_FORMAT = "return·builder.build()"
  private const val ENTRY_KDOC = "Json моделей дизайн-системы: реализации библиотеки уже зарегистрированы, продукт " +
      "добавляет\nсвои в [configureConsumer] — `component<…>()`, роли шкал, `payload<…>()`. Повтор регистрации —\n" +
      "[IllegalArgumentException]; ошибки разбора и записи — `SerializationException`, наследник\n" +
      "[IllegalArgumentException].\n"

  // Регистрация в `UiDesignJson` (docs/project/contracts/format.md, «Типы в коде»): функция на базовую модель — для
  // реализаций продукта, функция на роль — для ролей продукта; точка входа регистрирует реализации библиотеки.
  internal class RegistrationEmitter(
      private val names: KotlinNames,
      private val types: TypeNames,
  ) {

      // `component<Banner>()`: имя функции — базовая модель с маленькой буквы.
      fun getBase(declaration: Declaration.BaseType): FunSpec {
          val base = names.getClassName(declaration.name)
          val implementation = TypeVariableName(KotlinNames.PARAMETER, base)
              .copy(reified = true)
          return FunSpec.builder(names.getBaseFunction(declaration.name).simpleName)
              .addModifiers(KModifier.INLINE)
              .addTypeVariable(implementation)
              .receiver(names.getJsonClass(BUILDER))
              .addStatement(
                  IMPLEMENTATION_FORMAT,
                  base,
                  implementation,
                  KotlinNames.SERIALIZER,
                  implementation,
              )
              .build()
      }

      // `colorRoles(primary, onPrimary)`: роли продукта списком; `custom` шкалы — `CustomRole` с типом величины.
      fun getRole(declaration: Declaration.RoleType): FunSpec {
          val role = names.getClassName(declaration.name)
          val custom = if (declaration.isCustom) {
              CodeBlock.of(
                  CUSTOM_FORMAT,
                  names.getJsonClass(CUSTOM_ROLE),
                  KotlinNames.SERIALIZER,
                  types.getTypeName(declaration.valueType),
                  role.nestedClass(CUSTOM_CLASS),
              )
          } else {
              CodeBlock.builder()
                  .build()
          }
          return FunSpec.builder(names.getRolesFunction(declaration.name).simpleName)
              .receiver(names.getJsonClass(BUILDER))
              .addParameter(
                  ROLES,
                  role,
                  KModifier.VARARG,
              )
              .addCode(
                  ROLES_FORMAT,
                  role,
                  declaration.name.simple,
                  custom,
              )
              .build()
      }

      // Точка входа: `UiDesignJson { component<Banner>() }`; реализации — пары «реализация, базовая модель».
      fun getEntry(implementations: List<Pair<Name, Name>>): TypeSpec {
          val builder = names.getJsonClass(BUILDER)
          val body = CodeBlock.builder()
              .addStatement(BUILDER_FORMAT, builder)
          implementations.forEach { (implementation, base) ->
              body.addStatement(
                  REGISTER_FORMAT,
                  names.getBaseFunction(base),
                  names.getClassName(implementation),
              )
          }
          body.addStatement(CONFIGURE_FORMAT)
              .addStatement(BUILD_FORMAT)
          val consumer = ParameterSpec.builder(CONFIGURE, LambdaTypeName.get(receiver = builder, returnType = UNIT))
              .defaultValue(EMPTY_LAMBDA)
              .build()
          val invoke = FunSpec.builder(INVOKE)
              .addModifiers(KModifier.OPERATOR)
              .addParameter(consumer)
              .returns(KotlinNames.JSON)
              .addCode(body.build())
              .build()
          return TypeSpec.objectBuilder(KotlinNames.ENTRY)
              .addKdoc(ENTRY_KDOC)
              .addFunction(invoke)
              .build()
      }
  }
  ```
  `KotlinOutput.kt`:
  - после `private const val`-ов нет; в класс добавить `private val registration = RegistrationEmitter(names, types)`;
  - вверху файла — `private const val REGISTRATION = "Registration"`;
  - `makeFiles` и новые функции:
    ```kotlin
        fun makeFiles(): List<TextFile> {
            val own = declarations.flatMap { declaration ->
                getTypes(declaration).map { type -> makeTypeFile(declaration.name, type) }
            }
            val narrowed = getNarrowedTypes().map { (union, type) -> makeTypeFile(union, type) }
            val registrations = declarations.mapNotNull { declaration -> findRegistrationFile(declaration) }
            return (own + narrowed + registrations + makeEntryFile()).map { spec -> files.toTextFile(spec) }
                .sortedBy { file -> file.path }
        }

        // Функция регистрации — у базовой модели и у роли: `ComponentRegistration.kt`, `ColorRoleRegistration.kt`.
        private fun findRegistrationFile(declaration: Declaration): FileSpec? {
            val function = when (declaration) {
                is Declaration.BaseType -> registration.getBase(declaration)
                is Declaration.RoleType -> registration.getRole(declaration)
                else -> return null
            }
            val simple = "${declaration.name.simple}$REGISTRATION"
            return files.makeSpec(names.getPackage(declaration.name), simple)
                .addFunction(function)
                .build()
        }

        // `UiDesignJson` в корневом пакете: регистрирует каждую реализацию базовой модели — `Text` → `Component`.
        private fun makeEntryFile(): FileSpec {
            val implementations = declarations.filterIsInstance<Declaration.ObjectType>()
                .mapNotNull { declaration -> declaration.parent?.let { parent -> declaration.name to parent } }
            val entry = names.getRootClass(KotlinNames.ENTRY)
            return files.makeSpec(entry.packageName, entry.simpleName)
                .addType(registration.getEntry(implementations))
                .build()
        }
    ```
  - добавить импорт `com.squareup.kotlinpoet.FileSpec`, если его нет.
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test` — `BUILD SUCCESSFUL`. Затем `kotlin/gradlew -p kotlin :models:desktopTest --tests '*UiDesignJsonSpec*'` — `BUILD SUCCESSFUL`.
- [x] 5. Запустить `kotlin/gradlew -p kotlin :generator:check` и `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`
- [x] 6. Коммит «Продукт регистрирует компоненты и роли в UiDesignJson» — тест и код вместе

### Задача 13: правила формата описывают регистрацию
- Изменить: `docs/project/contracts/format.md:85-86,407-408,457,617,623`.

Тест: не применим — текст правил без логики.

- [ ] 1. `format.md:85-86` — пункт 2 заменить на
  ```markdown
  2. Разбор `payload` из JSON выполняет приложение: регистрирует сериализатор своего типа —
     `UiDesignJson { payload<ShopAction>() }` в Kotlin. Данные без своего типа — `JsonPayload` с деревом JSON. `payload`
     в JSON без регистрации — ошибка разбора. Дизайн-система формат данных не ограничивает.
  ```
- [ ] 2. `format.md:407-408` — абзац «Разбор реализаций — регистрацией…» заменить на
  ```markdown
  Разбор реализаций — регистрацией: реализации библиотеки регистрирует сгенерированный код, реализации продукта —
  продукт (`UiDesignJson { component<Banner>() }` в Kotlin). Незнакомое имя реализации в JSON и повтор регистрации —
  ошибки.
  ```
- [ ] 3. `format.md:457` — фразу «основная гарантия — валидатор деревьев.» заменить на «в Kotlin `PressableStates` проверяет `require(pressed::class == default::class)` при создании и разборе; основная гарантия — валидатор деревьев.»
- [ ] 4. `format.md:617` — в строке Kotlin `` `interface ColorRole { val name: String; val value: ThemedColor }` `` заменить на `` `interface ColorRole : Role { val value: ThemedColor }` (`name` — из `Role`) ``.
- [ ] 5. `format.md:623` — предложение «Для разбора продукт регистрирует роли списком;» заменить на «Для разбора продукт регистрирует роли списком (`UiDesignJson { colorRoles(Primary, OnPrimary) }` в Kotlin);».
- [ ] 6. Коммит «Правила формата описывают регистрацию в UiDesignJson»

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — BUILD SUCCESSFUL
- [ ] Что даёт этот PR — проверено:
  - продукт регистрирует свой компонент и роли;
  - смешение реализаций и пустой массив — ошибки;
  - сгенерированный `UiDesignJson.kt` регистрирует все реализации `Component`.
- [ ] Крайние случаи обработаны:
  - компонент продукта без регистрации;
  - повтор регистрации;
  - роль с именем `custom`;
  - обязательный массив без проверки.
- [ ] Документация: `docs/project/contracts/format.md` — регистрация `payload`, `base` и ролей.

## PR 5: генератор собирает спеку образцов
**Объём:**
- `ThemeReader` и спека — 3 файла;
- `SamplesSpecOutput` и спека — 3 файла;
- итого ≈ 6 файлов.

Блок отделён от PR 6 по лимиту: с CI и описанием правила PR 6 был бы на 21 файл. Здесь только внутренние классы генератора и их спеки. Генератор начнёт ими пользоваться в PR 6.

### Задача 14: имена ролей демо-темы
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/reading/ThemeReader.kt`.
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/reading/ThemeReaderSpec.kt`, `ThemeReaderSpecData.kt`.

- [ ] 1. Тест. `ThemeReaderSpecData.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import io.github.nakulov.uidesign.generator.files.TextFile

  const val TINT_ROLE = "Tint"
  const val TINT_VALUES_PATH = "Tint.values.json"
  const val TINT_VALUES =
      """{"modes": [{"name": "light", "values": {"warm": "#FF0000", "cold": "#0000FF"}}, {"name": "dark", "values": {}}]}"""
  const val BROKEN_VALUES = "{"
  const val MODELESS_VALUES = """{"values": {"warm": "#FF0000"}}"""

  internal fun makeTintThemes(): List<TextFile> {
      return listOf(TextFile(path = TINT_VALUES_PATH, text = TINT_VALUES))
  }

  internal fun makeNoThemes(): List<TextFile> {
      return emptyList()
  }

  internal fun makeBrokenThemes(): List<TextFile> {
      return listOf(TextFile(path = TINT_VALUES_PATH, text = BROKEN_VALUES))
  }

  internal fun makeModelessThemes(): List<TextFile> {
      return listOf(TextFile(path = TINT_VALUES_PATH, text = MODELESS_VALUES))
  }

  internal fun makeTintNames(): Checked<Map<String, List<String>>> {
      return Checked(value = mapOf(TINT_ROLE to listOf("warm", "cold")), problems = emptyList())
  }

  internal fun makeMissingNames(): Checked<Map<String, List<String>>> {
      return Checked(
          value = emptyMap(),
          problems = listOf(
              Problem(
                  file = "themes/default/Tint.values.json",
                  place = "",
                  message = "нет имён ролей: ожидается modes[0].values",
              ),
          ),
      )
  }
  ```
  `ThemeReaderSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class ThemeReaderSpec : BehaviorSpec({
      val reader = ThemeReader()

      shouldReturnTest(makeTintNames(), options = TestOptions(name = "имена ролей — ключи values первого режима")) {
          reader.read(themes = makeTintThemes(), roles = listOf(TINT_ROLE))
      }

      withGivens(
          nameFn = { case -> "нет имён ролей: ${case.arg1}" },
          case(arg1 = "файла нет", arg2 = makeNoThemes()),
          case(arg1 = "не JSON", arg2 = makeBrokenThemes()),
          case(arg1 = "нет modes", arg2 = makeModelessThemes()),
      ) { _, themes ->
          shouldReturnTest(makeMissingNames()) {
              reader.read(themes = themes, roles = listOf(TINT_ROLE))
          }
      }
  })
  ```
- [ ] 2. Минимальный код. `ThemeReader.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.reading

  import io.github.nakulov.uidesign.generator.files.TextFile
  import kotlinx.serialization.json.Json
  import kotlinx.serialization.json.JsonArray
  import kotlinx.serialization.json.JsonObject

  private const val VALUES_SUFFIX = ".values.json"
  private const val THEME_FOLDER = "themes/default/"
  private const val MODES = "modes"
  private const val MISSING_NAMES = "нет имён ролей: ожидается modes[0].values"

  // Имена ролей демо-темы для спеки образцов: ключи `values` первого режима `themes/default/<Роль>.values.json`
  // (docs/project/architecture/README.md). Величины не читаются: образцы проверяют только имена.
  internal class ThemeReader {

      fun read(themes: List<TextFile>, roles: List<String>): Checked<Map<String, List<String>>> {
          val files = themes.associateBy { file -> file.path }
          val found = roles.associateWith { role -> files["$role$VALUES_SUFFIX"]?.let { file -> findNames(file) } }
          val problems = found.filterValues { names -> names == null }
              .keys
              .map { role ->
                  Problem(
                      file = "$THEME_FOLDER$role$VALUES_SUFFIX",
                      place = "",
                      message = MISSING_NAMES,
                  )
              }
          val names = found.mapNotNull { (role, names) -> names?.let { list -> role to list } }
              .toMap()
          return Checked(value = names, problems = problems)
      }

      // Не JSON, нет `modes` или `values` первого режима — null: роль без имён спеку образцов не собирает.
      private fun findNames(file: TextFile): List<String>? {
          val root = runCatching { Json.parseToJsonElement(file.text) }
              .getOrNull() as? JsonObject
          val mode = (root?.get(MODES) as? JsonArray)?.firstOrNull() as? JsonObject
          return (mode?.get(Constructs.VALUES) as? JsonObject)?.keys
              ?.toList()
      }
  }
  ```
- [ ] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ThemeReaderSpec*'` — `BUILD SUCCESSFUL`
- [ ] 4. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [ ] 5. Коммит «Генератор читает имена ролей демо-темы» — тест и код вместе

### Задача 15: спека образцов
- Создать: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/emitting/SamplesSpecOutput.kt`.
- Создать: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/SamplesSpecOutputSpec.kt`, `SamplesSpecOutputSpecData.kt`.

- [ ] 1. Тест. `SamplesSpecOutputSpecData.kt`:
  ````kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.linking.COMPONENT_ENTITY
  import io.github.nakulov.uidesign.generator.linking.COMPONENT_TYPE
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Name
  import io.github.nakulov.uidesign.generator.linking.TypeUse
  import io.github.nakulov.uidesign.generator.linking.Variant
  import io.github.nakulov.uidesign.generator.reading.Constructs

  const val SAMPLE_TINT_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign

  import io.github.nakulov.uidesign.foundation.colorrole.Tint
  import io.github.nakulov.uidesign.runtime.ColorValue

  public data class SampleTint(
      override val name: String,
  ) : Tint {
      override val `value`: ColorValue
          get() {
              throw UnsupportedOperationException("образцы проверяют только имена ролей")
          }
  }
  """
  const val SAMPLES_SPEC_TEXT = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign

  import io.github.nakulov.kotestkit.serialization.withJson
  import io.github.nakulov.uidesign.core.component.Component
  import io.github.nakulov.uidesign.core.event.Event
  import io.github.nakulov.uidesign.core.layout.Layout
  import io.github.nakulov.uidesign.foundation.colorrole.tints
  import io.github.nakulov.uidesign.runtime.JsonPayload
  import io.kotest.core.spec.style.BehaviorSpec

  public class SamplesSpec : BehaviorSpec({
      withJson(
          json = UiDesignJson {
              tints(
                  SampleTint(name = "warm"),
                  SampleTint(name = "cold"),
              )
              payload<JsonPayload>()
          },
      ) {
          shouldRoundTripTest<Component>(resource = "components/box/samples/max.json")
          shouldRoundTripTest<Event>(resource = "core/event/samples/click.json")
          shouldRoundTripTest<Layout>(resource = "core/layout/samples/min.json")
      }
  })
  """

  // Три вида корня разбора: реализация базовой модели (Box → Component), oneOf (Event), объект без extends (Layout);
  // описание `Helper` в той же сущности `core/event` — не корень: его имя не совпадает с именем сущности.
  internal fun makeSampleDeclarations(): List<Declaration> {
      return listOf(
          Declaration.RoleType(
              name = Name(entity = "foundation/colorRole", simple = "Tint"),
              valueType = TypeUse.Primitive(kind = Constructs.COLOR),
              isCustom = false,
          ),
          Declaration.ObjectType(
              name = Name(entity = "components/box", simple = "Box"),
              fields = emptyList(),
              parent = Name(entity = COMPONENT_ENTITY, simple = COMPONENT_TYPE),
          ),
          Declaration.ObjectType(
              name = Name(entity = "core/event", simple = "Helper"),
              fields = emptyList(),
          ),
          Declaration.UnionType(
              name = Name(entity = "core/event", simple = "Event"),
              variants = listOf(Variant.Empty(name = "click")),
          ),
          Declaration.ObjectType(
              name = Name(entity = "core/layout", simple = "Layout"),
              fields = emptyList(),
          ),
      )
  }

  internal fun makeSampleRoleNames(): Map<String, List<String>> {
      return mapOf("Tint" to listOf("warm", "cold"))
  }

  internal fun makeSampleContractPaths(): List<String> {
      return listOf(
          "components/box/Box.json",
          "components/box/samples/max.json",
          "core/event/Event.json",
          "core/event/definitions/Helper.json",
          "core/event/samples/click.json",
          "core/layout/Layout.json",
          "core/layout/samples/min.json",
          "foundation/colorRole/Tint.json",
      )
  }

  internal fun makeSampleFiles(): List<TextFile> {
      return listOf(
          TextFile(path = "io/github/nakulov/uidesign/SampleTint.kt", text = SAMPLE_TINT_TEXT),
          TextFile(path = "io/github/nakulov/uidesign/SamplesSpec.kt", text = SAMPLES_SPEC_TEXT),
      )
  }
  ````
  `SamplesSpecOutputSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import io.github.nakulov.kotestkit.TestOptions
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.kotest.core.spec.style.BehaviorSpec

  class SamplesSpecOutputSpec : BehaviorSpec({
      shouldReturnTest(
          makeSampleFiles(),
          options = TestOptions(name = "тестовая роль на роль контрактов, образец — shouldRoundTripTest типа сущности"),
      ) {
          SamplesSpecOutput(
              basePackage = OUTPUT_PACKAGE,
              declarations = makeSampleDeclarations(),
              roleNames = makeSampleRoleNames(),
              contractPaths = makeSampleContractPaths(),
          ).makeFiles()
      }
  })
  ```
- [ ] 2. Минимальный код. `SamplesSpecOutput.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.emitting

  import com.squareup.kotlinpoet.ClassName
  import com.squareup.kotlinpoet.CodeBlock
  import com.squareup.kotlinpoet.FunSpec
  import com.squareup.kotlinpoet.KModifier
  import com.squareup.kotlinpoet.MemberName
  import com.squareup.kotlinpoet.PropertySpec
  import com.squareup.kotlinpoet.STRING
  import com.squareup.kotlinpoet.TypeSpec
  import io.github.nakulov.uidesign.generator.files.TextFile
  import io.github.nakulov.uidesign.generator.linking.Declaration
  import io.github.nakulov.uidesign.generator.linking.Name
  import io.github.nakulov.uidesign.generator.reading.Constructs

  private const val SPEC = "SamplesSpec"
  private const val SAMPLE_PREFIX = "Sample"
  private const val SAMPLES = "samples"
  private const val SAMPLE_DEPTH = 4
  private const val SAMPLES_INDEX = 2
  private const val PATH_SEPARATOR = "/"
  private const val JSON_PAYLOAD = "JsonPayload"
  private const val VALUE_MESSAGE = "образцы проверяют только имена ролей"
  private const val SPEC_FORMAT = "{\n⇥%M(\n⇥json·=·%L,\n⇤)·{\n⇥%L⇤}\n⇤}"
  private const val JSON_FORMAT = "%T·{\n⇥%Lpayload<%T>()\n⇤}"
  private const val ROLES_FORMAT = "%M(\n⇥%L⇤)\n"
  private const val ROLE_FORMAT = "%T(name·=·%S),\n"
  private const val TEST_FORMAT = "shouldRoundTripTest<%T>(resource·=·%S)\n"
  private const val THROW_FORMAT = "throw·%T(%S)"
  private const val KOTEST_PACKAGE = "io.kotest.core.spec.style"
  private const val BEHAVIOR_SPEC_CLASS = "BehaviorSpec"
  private const val KIT_PACKAGE = "io.github.nakulov.kotestkit.serialization"
  private const val WITH_JSON_FUNCTION = "withJson"
  private const val KOTLIN_PACKAGE = "kotlin"
  private const val UNSUPPORTED_CLASS = "UnsupportedOperationException"
  private val BEHAVIOR_SPEC = ClassName(KOTEST_PACKAGE, BEHAVIOR_SPEC_CLASS)
  private val WITH_JSON = MemberName(KIT_PACKAGE, WITH_JSON_FUNCTION)
  private val UNSUPPORTED = ClassName(KOTLIN_PACKAGE, UNSUPPORTED_CLASS)

  // Спека образцов для desktopTest (docs/project/architecture/README.md): каждый `<слой>/<сущность>/samples/*.json`
  // разбирается и записывается через `UiDesignJson` с ролями демо-темы. Роли — тестовые классы с одним именем:
  // образцы проверяют имена ролей, величины ролей задаёт тема продукта.
  internal class SamplesSpecOutput(
      basePackage: String,
      private val declarations: List<Declaration>,
      private val roleNames: Map<String, List<String>>,
      private val contractPaths: List<String>,
  ) {

      private val names = KotlinNames(basePackage)
      private val files = KotlinFiles()
      private val types = TypeNames(names)

      fun makeFiles(): List<TextFile> {
          val roles = declarations.filterIsInstance<Declaration.RoleType>()
          return (roles.map { role -> getSampleRole(role) } + getSpec(roles)).map { type -> makeFile(type) }
              .sortedBy { file -> file.path }
      }

      private fun getSpec(roles: List<Declaration.RoleType>): TypeSpec {
          val registrations = CodeBlock.builder()
          roles.forEach { role -> registrations.add(getRolesCall(role)) }
          val json = CodeBlock.of(
              JSON_FORMAT,
              names.getRootClass(KotlinNames.ENTRY),
              registrations.build(),
              names.getRuntimeClass(JSON_PAYLOAD),
          )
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
                  json,
                  tests.build(),
              )
              .build()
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

      // Образец — `<слой>/<сущность>/samples/<имя>.json`; путь ресурса — путь образца от contracts/.
      private fun getSamples(): List<Pair<String, Name>> {
          val roots = declarations.filter { declaration -> isEntityType(declaration) }
              .associate { declaration -> declaration.name.entity to getRoot(declaration) }
          return contractPaths.map { path -> path.split(PATH_SEPARATOR) }
              .filter { parts -> parts.size == SAMPLE_DEPTH && parts[SAMPLES_INDEX] == SAMPLES }
              .map { parts ->
                  val entity = parts.take(n = SAMPLES_INDEX)
                      .joinToString(separator = PATH_SEPARATOR)
                  parts.joinToString(separator = PATH_SEPARATOR) to roots.getValue(key = entity)
              }
      }

      // Публичный тип сущности — с именем сущности: `components/textField` → `TextField`, `core/event` → `Event`.
      private fun isEntityType(declaration: Declaration): Boolean {
          val entity = declaration.name.entity.substringAfterLast(delimiter = PATH_SEPARATOR)
          return declaration.name.simple == KotlinNames.toPascal(entity)
      }

      // Корень разбора: у реализации — её базовая модель (`Text` → `Component`), иначе — сам тип (`Event`, `Layout`).
      private fun getRoot(declaration: Declaration): Name =
          (declaration as? Declaration.ObjectType)?.parent ?: declaration.name

      // Роль только с именем: величину образцы не читают, обращение к ней — ошибка теста, а не тихое значение.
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

      private fun makeFile(type: TypeSpec): TextFile {
          val root = names.getRootClass(KotlinNames.ENTRY)
          val spec = files.makeSpec(root.packageName, requireNotNull(type.name))
              .addType(type)
              .build()
          return files.toTextFile(spec)
      }
  }
  ```
- [ ] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*SamplesSpecOutputSpec*'` — `BUILD SUCCESSFUL`
- [ ] 4. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [ ] 5. Коммит «Генератор выпускает спеку образцов» — тест и код вместе

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — BUILD SUCCESSFUL
- [ ] Что даёт этот PR — проверено: по описаниям, именам ролей и путям контрактов генератор собирает `SamplesSpec` и тестовые роли.
- [ ] Крайние случаи обработаны:
  - файла темы нет, файл не JSON, нет `modes`;
  - корень разбора — базовая модель, `oneOf` или объект без `extends`;
  - описание из `definitions/` той же сущности не становится корнем.

## PR 6: образцы контрактов проходят разбор и запись
**Объём:**
- файлы генератора, их спеки и 2 фикстуры — 7 файлов;
- `Generator`, `Main`, `GeneratorSpec` с данными — 4 файла;
- `models/build.gradle.kts`;
- `architecture/README.md`, `docs/project/README.md`, `.github/workflows/check.yml` — 3 файла;
- итого ≈ 15 файлов.

### Задача 16: генератор читает тему и пишет спеку образцов
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/files/GeneratorFiles.kt`, `DiskFiles.kt`.
- Изменить: `.../generator/Generator.kt`, `.../generator/Main.kt`.
- Изменить: `kotlin/generator/src/test/.../files/DiskFilesSpec.kt`, `DiskFilesSpecData.kt`, `DiskFilesSpecTree.kt`.
- Изменить: `kotlin/generator/src/test/.../GeneratorSpec.kt`, `GeneratorSpecData.kt`.
- Создать: `kotlin/generator/src/test/fixtures/input/themes/default/Tint.values.json`, `Palette.json` — по одной строке `{}`.
- Изменить: `kotlin/models/build.gradle.kts` — вход темы, тестовый вывод, ресурсы образцов.

- [ ] 1. Тест.
  Фикстуры `Tint.values.json` и `Palette.json` — текст `{}` и перевод строки.

  `DiskFilesSpecData.kt` — добавить:
  ```kotlin
  internal fun makeFixtureThemes(): List<TextFile> {
      return listOf(TextFile(path = "Tint.values.json", text = FIXTURE_TEXT))
  }
  ```
  `DiskFilesSpecTree.kt` — `makeDiskFiles`:
  ```kotlin
  internal fun makeDiskFiles(output: Path, testOutput: Path): DiskFiles {
      val input = Path(System.getProperty(FIXTURES_PROPERTY)).resolve(/* other = */ "input")
      return DiskFiles(
          contracts = input.resolve(/* other = */ "contracts"),
          schema = input.resolve(/* other = */ SCHEMA_FILE_NAME),
          themes = input.resolve(/* other = */ "themes/default"),
          output = output,
          testOutput = testOutput,
      )
  }
  ```
  `DiskFilesSpec.kt`:
  - вверху:
    ```kotlin
        val output = tempdir().toPath()
        val testOutput = tempdir().toPath()
        val files = makeDiskFiles(output, testOutput)
    ```
  - после теста схемы:
    ```kotlin
        shouldReturnTest(
            makeFixtureThemes(),
            options = TestOptions(name = "папка темы: только файлы <Роль>.values.json"),
        ) {
            files.readThemes()
        }
    ```
  - в конец:
    ```kotlin
        given(name = "в папке тестового вывода старый файл") {
            writeStaleFile(testOutput)
            `when` {
                files.replaceTestOutput(makeOutputFiles())
                then {
                    readTree(testOutput) shouldBe makeReplacedTree()
                }
            }
        }
    ```
  `GeneratorSpecData.kt` — добавить:
  ````kotlin
  const val ROLE_PATH = "foundation/tint/Tint.json"
  const val ROLE_CONTRACT = """{"name": "Tint", "type": "role", "valueType": "color"}"""
  const val SAMPLE_SPEC_KOTLIN = """// Сгенерировано из contracts/: не править.
  package io.github.nakulov.uidesign

  import io.github.nakulov.kotestkit.serialization.withJson
  import io.github.nakulov.uidesign.runtime.JsonPayload
  import io.kotest.core.spec.style.BehaviorSpec

  public class SamplesSpec : BehaviorSpec({
      withJson(
          json = UiDesignJson {
              payload<JsonPayload>()
          },
      ) {
      }
  })
  """

  internal fun makeSampleTestOutput(): List<TextFile> {
      return listOf(TextFile(path = "io/github/nakulov/uidesign/SamplesSpec.kt", text = SAMPLE_SPEC_KOTLIN))
  }

  internal fun makeRoleContracts(): List<TextFile> {
      return listOf(TextFile(path = ROLE_PATH, text = ROLE_CONTRACT))
  }

  internal fun makeThemeProblems(): List<Problem> {
      return listOf(
          Problem(
              file = "themes/default/Tint.values.json",
              place = "",
              message = "нет имён ролей: ожидается modes[0].values",
          ),
      )
  }
  ````
  `GeneratorSpec.kt`:
  - мок:
    ```kotlin
        val files = mockk<GeneratorFiles> {
            every { readSchema() } returns makeGeneratorSchema()
            every { readThemes() } returns emptyList()
            justRun { replaceOutput(any()) }
            justRun { replaceTestOutput(any()) }
        }
    ```
  - первый случай — `verifySequence`:
    ```kotlin
                    verifySequence {
                        files.readSchema()
                        files.readContracts()
                        files.readThemes()
                        files.replaceOutput(makeSampleOutput())
                        files.replaceTestOutput(makeSampleTestOutput())
                    }
    ```
  - новый случай в конец:
    ```kotlin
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
    ```
- [ ] 2. Минимальный код. `GeneratorFiles.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.files

  internal interface GeneratorFiles {

      fun readContracts(): List<TextFile>

      fun readSchema(): TextFile

      // Файлы `<Роль>.values.json` демо-темы: имена ролей для спеки образцов.
      fun readThemes(): List<TextFile>

      fun replaceOutput(files: List<TextFile>)

      fun replaceTestOutput(files: List<TextFile>)
  }
  ```
  `DiskFiles.kt`:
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
  private const val THEME_VALUES = ".values.json"

  internal class DiskFiles(
      private val contracts: Path,
      private val schema: Path,
      private val themes: Path,
      private val output: Path,
      private val testOutput: Path,
  ) : GeneratorFiles {

      override fun readContracts(): List<TextFile> = readJson(contracts)

      override fun readSchema(): TextFile = TextFile(
          path = schema.fileName
              .toString(),
          text = schema.readText(),
      )

      // Шрифты, символы и палитры темы генератору не нужны: имена ролей — только в `<Роль>.values.json`.
      override fun readThemes(): List<TextFile> = readJson(themes).filter { file -> file.path.endsWith(THEME_VALUES) }

      override fun replaceOutput(files: List<TextFile>) {
          replace(output, files)
      }

      override fun replaceTestOutput(files: List<TextFile>) {
          replace(testOutput, files)
      }

      private fun readJson(root: Path): List<TextFile> = Files.walk(root).use { paths ->
          paths.filter { path -> path.isRegularFile() && path.extension == JSON }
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

      private fun replace(root: Path, files: List<TextFile>) {
          root.toFile()
              .deleteRecursively()
          files.forEach { file ->
              val target = root.resolve(file.path)
              target.parent
                  .createDirectories()
              target.writeText(file.text)
          }
      }
  }
  ```
  `Generator.kt` — `generate` целиком и новая `write`. Два `return` в функции, как в прежней `generate` (KT-FUN-8):
  ```kotlin
      fun generate(): List<Problem> {
          val schemaProblems = SchemaCheck(sections).findProblems(files.readSchema())
          val contracts = files.readContracts()
          val read = ContractReader().read(contracts)
          if (schemaProblems.isNotEmpty() || read.problems.isNotEmpty()) {
              return schemaProblems + read.problems
          }
          val linked = Linker().makeDeclarations(read.value)
          return if (linked.problems.isEmpty()) {
              write(linked.value, contracts)
          } else {
              linked.problems
          }
      }

      // Имена ролей темы → модели и спека образцов; роль без имён в теме — ошибка, вывод не трогается.
      private fun write(declarations: List<Declaration>, contracts: List<TextFile>): List<Problem> {
          val roles = declarations.filterIsInstance<Declaration.RoleType>()
              .map { role -> role.name.simple }
          val themes = ThemeReader().read(files.readThemes(), roles)
          if (themes.problems.isEmpty()) {
              files.replaceOutput(KotlinOutput(basePackage, declarations).makeFiles())
              val samples = SamplesSpecOutput(
                  basePackage = basePackage,
                  declarations = declarations,
                  roleNames = themes.value,
                  contractPaths = contracts.map { file -> file.path },
              )
              files.replaceTestOutput(samples.makeFiles())
          }
          return themes.problems
      }
  ```
  - импорты: `emitting.SamplesSpecOutput`, `files.TextFile`, `linking.Declaration`, `reading.ThemeReader`;
  - комментарий класса: `// Чтение → связывание → имена ролей темы → вывод моделей и спеки образцов; при ошибках вывод не трогается.`

  `Main.kt`:
  ```kotlin
  private const val ARGUMENT_COUNT = 6
  private const val CONTRACTS_INDEX = 0
  private const val SCHEMA_INDEX = 1
  private const val THEMES_INDEX = 2
  private const val OUTPUT_INDEX = 3
  private const val TEST_OUTPUT_INDEX = 4
  private const val PACKAGE_INDEX = 5
  private const val USAGE = "Запуск: generator <папка contracts> <contract.schema.json> <папка темы> <папка вывода> " +
      "<папка тестового вывода> <пакет>"

  /**
   * Генератор моделей Kotlin: контракты, схема и имена ролей темы → модели в папке вывода и спека образцов в папке
   * тестового вывода; ошибки — в stderr и код 1.
   */
  fun main(args: Array<String>) {
      if (args.size != ARGUMENT_COUNT) {
          System.err.println(USAGE)
          exitProcess(status = 1)
      }
      val basePackage = args[PACKAGE_INDEX]
      val files = DiskFiles(
          contracts = Path(args[CONTRACTS_INDEX]),
          schema = Path(args[SCHEMA_INDEX]),
          themes = Path(args[THEMES_INDEX]),
          output = Path(args[OUTPUT_INDEX]),
          testOutput = Path(args[TEST_OUTPUT_INDEX]),
      )
  ```
  Остальное в `main` без изменений. Аргументы — по индексам: detekt `DestructuringDeclarationWithTooManyEntries` разрешает не больше трёх переменных.

  `kotlin/models/build.gradle.kts`:
  - после `val schema = …`:
    ```kotlin
    // Имена ролей демо-темы — только для спеки образцов: библиотека ролей не содержит.
    val themes = rootProject.layout
        .projectDirectory
        .dir(/* path = */ "../themes/default")
    ```
  - после `val generatedDir = …`:
    ```kotlin
    val generatedTestDir = layout.buildDirectory.dir(/* path = */ "generated/contracts/desktopTest")
    ```
  - `generateModels` целиком:
    ```kotlin
    val generateModels = tasks.register<JavaExec>(name = "generateModels") {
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
                    contracts.asFile
                        .path,
                    schema.asFile
                        .path,
                    themes.asFile
                        .path,
                    generatedDir.get()
                        .asFile
                        .path,
                    generatedTestDir.get()
                        .asFile
                        .path,
                    basePackage,
                )
            },
        )
    }
    ```
  - `sourceSets` целиком:
    ```kotlin
        sourceSets {
            commonMain {
                // Только модели: спека образцов из того же запуска генератора — в desktopTest.
                kotlin.srcDir(generateModels.map { _ -> generatedDir.get() })
                dependencies {
                    api(libs.kotlinx.serialization.json)
                }
            }
            named(/* name = */ "desktopTest") {
                kotlin.srcDir(generateModels.map { _ -> generatedTestDir.get() })
                // Образцы — ресурсы спеки образцов: путь ресурса — от contracts/, как в shouldRoundTripTest.
                resources.srcDir(contracts)
                resources.include("**/samples/**")
                dependencies {
                    implementation(libs.kotestkit)
                    implementation(libs.kotestkit.serialization)
                }
            }
        }
    ```
  - detekt:
    ```kotlin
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
    ```
- [ ] 3. Запустить `kotlin/gradlew -p kotlin :generator:test` — `BUILD SUCCESSFUL`
- [ ] 4. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`. Затем `kotlin/gradlew -p kotlin :models:desktopTest --tests '*SamplesSpec*'` — `BUILD SUCCESSFUL`, 57 тестов: 48 с `Component`, 7 с `Event`, 2 с `Layout`. Если образец падает — ⚠️ стоп: показать путь поля из отчёта пользователю. Это ошибка генератора или образца; образец не править. Если генерация падает на `getValue` в `SamplesSpecOutput`, значит, у сущности с образцами публичный тип назван не по имени сущности — ⚠️ стоп, сообщить пользователю.
- [ ] 5. Коммит «Образцы контрактов проходят разбор и запись» — тест и код вместе

### Задача 17: CI и устройство репозитория описывают чтение темы
- Изменить: `docs/project/architecture/README.md:8,24,47`.
- Изменить: `.github/workflows/check.yml:38` — `themes` в фильтре путей.
- Изменить: `docs/project/README.md:42` — то же словами.

Тест: не применим — текст правил и фильтр путей без логики. Фильтр проверит CI этого PR: в PR меняется `check.yml`, поэтому `kotlin build` запустится.

- [ ] 1. Строка 8:
  ```
  contracts/ + schemas/ + themes/default → kotlin/generator → kotlin/models (модели Kotlin, KMP, и спека образцов)
  ```
- [ ] 2. Строка 24, колонка «От чего зависит»: `` `contracts/`, `schemas/`, имена ролей `themes/default/*.values.json` ``. В колонке «Что в нём» после «и в git не хранится» добавить «; там же — спека образцов `desktopTest`».
- [ ] 3. Строка 47 — правило:
  ```markdown
  - `kotlin/` читает `contracts/`, `schemas/` и имена ролей `themes/default/*.values.json` и ничего в них не пишет. Имена ролей нужны только спеке образцов: библиотека ролей не содержит, роли задаёт продукт. Модель в коде неверна — правится генератор или контракт, а не вывод в `build/`. Новая конструкция формата — сначала генератор (`Constructs` и таблица конструкций), иначе генерация падает с ошибкой «генератор не знает».
  - `Json` моделей — `UiDesignJson`: строгий разбор до #354 (`ignoreUnknownKeys = false`, `coerceInputValues = false`). Это отступление от KT-KIT-11 банка: формат контрактов закрыт, незнакомый ключ — ошибка контракта, а не поле нового сервера. Спека образцов берёт этот же `Json` в `withJson`.
  ```
- [ ] 4. `.github/workflows/check.yml:38` — в `git diff` после `schemas` добавить `themes`:
  ```yaml
            if [ "$EVENT" != "pull_request" ] || git diff --name-only "origin/$BASE...HEAD" -- contracts schemas themes kotlin .github/workflows/check.yml | grep -q .; then
  ```
- [ ] 5. `docs/project/README.md:42` — «в PR, который меняет `contracts/`, `schemas/`, `kotlin/` или `check.yml`» заменить на «в PR, который меняет `contracts/`, `schemas/`, `themes/`, `kotlin/` или `check.yml`».
- [ ] 6. Коммит «CI и устройство репозитория: kotlin читает имена ролей темы»

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — BUILD SUCCESSFUL
- [ ] Что даёт этот PR — проверено: `SamplesSpec` выполняет 57 тестов, все зелёные: 48 компонентов (`Component`), 7 событий (`Event`), 2 раскладки (`Layout`).
- [ ] Крайние случаи обработаны:
  - роль без имён в теме — ошибка генератора, вывод не тронут;
  - файлы темы кроме `*.values.json` не читаются;
  - старый тестовый вывод удаляется.
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам:
  - образцы проходят разбор и запись;
  - каждое нарушение формата — ошибка разбора: спеки PR 1, 2 и 4;
  - каждое нарушение регистрации — `IllegalArgumentException`: `UiDesignJsonBuilderSpec`, `UiDesignJsonSpec`.
- [ ] Документация:
  - `docs/project/architecture/README.md` — чтение темы и отступление от KT-KIT-11;
  - `docs/project/README.md` — CI запускает `kotlin build` и при изменении `themes/`.

## PR 7: long-ветка содержит свежий `dev`
**Объём:**
- слияние `origin/dev` в ветку блока — один коммит слияния;
- правки кода ветки — только если без них не проходит сборка на свежем `dev` (правила detekt, версии стандарта).

### Задача 18: свежий `dev` влит в long-ветку
- [ ] 1. Запустить `git fetch origin dev`.
- [ ] 2. Запустить `git merge --no-ff --no-commit origin/dev`. Если есть конфликты, разрешить их так, чтобы сохранились изменения обеих сторон. Если неясно, как совместить, — ⚠️ стоп: показать пользователю файлы и куски с конфликтом.
- [ ] 3. Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`. Если сборка падает из-за изменений `dev`, поправить код ветки под них. Если причина другая — ⚠️ стоп, сообщить пользователю.
- [ ] 4. Коммит слияния «Свежий dev влит в long-ветку» вместе с правками из шага 3.

### Приёмка
- [ ] Запустить `git merge-base --is-ancestor origin/dev HEAD` — код 0
- [ ] Запустить `kotlin/gradlew -p kotlin build` — BUILD SUCCESSFUL
- [ ] Что даёт этот PR — проверено: итоговый PR `task/365-final` → `dev` не конфликтует; `SamplesSpec` после слияния выполняет 57 тестов, все зелёные.

## Открыто
- Нет.

## После завершения
- Ручная проверка:
  1. Открыть `kotlin/models/build/generated/contracts/commonMain/io/github/nakulov/uidesign/UiDesignJson.kt`.
  2. Убедиться, что там зарегистрированы все компоненты из `contracts/components/`.
  3. Открыть `kotlin/models/build/generated/contracts/desktopTest/io/github/nakulov/uidesign/SamplesSpec.kt`.
  4. Убедиться, что в нём 57 вызовов `shouldRoundTripTest` и роли трёх шкал.
