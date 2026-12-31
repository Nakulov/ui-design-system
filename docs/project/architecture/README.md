# Устройство репозитория

Контракты описывают дизайн-систему один раз. `tools/` проверяет их и собирает в набор, плагин строит по набору библиотеку в Figma.

```
contracts/ + themes/ + figma/ + screens/
  → tools/bundle.py → build/bundle.json → figma-plugin/ → Figma
contracts/ + schemas/ + themes/default + .editorconfig → kotlin/generator → kotlin/models (модели Kotlin, KMP, и спека образцов)
contracts/ + schemas/ + themes/default + .editorconfig → kotlin/generator → kotlin/renderers (интерфейс отрисовки на Compose, KMP, и спека Render)
```

## Каталоги

| Каталог | Что в нём | От чего зависит |
|---------|-----------|-----------------|
| `schemas/` | JSON-схемы контрактов, значений, пресетов, чеклиста, `figma.json`, `docs.json` и шаблонов документации | — |
| `contracts/` | сущности по слоям `foundation/`, `core/`, `components/`: контракт, README, образцы | `schemas/` |
| `themes/` | величины foundation по темам, шрифты и символы | `contracts/foundation/` |
| `figma/` | описания пресетов, элементы документации, пункты чеклиста | `contracts/` |
| `screens/` | демо-экраны: деревья моделей | `contracts/` |
| `assets/images/` | картинки для образцов | — |
| `tools/` | проверка, генерация образцов и пресетов, сборка набора | `schemas/` и все данные выше |
| `tests/` | тесты Python | `tools/`, `schemas/` |
| `figma-plugin/` | плагин Figma — [figma-plugin.md](figma-plugin.md) | только набор `build/bundle.json` и `spec-versions.json` при сборке |
| `kotlin/` | проект Gradle: генератор `generator/` (JVM), модели `models/` и интерфейс отрисовки `renderers/` (KMP: Android и desktop); код моделей и интерфейса генерируется при сборке в `build/` своего модуля и в git не хранится, кроме эталонов ABI `api/<цель>/<модуль>.api`; там же — спеки `desktopTest`: образцов в `models`, `Render` в `renderers` | `contracts/`, `schemas/`, имена ролей `themes/default/*.values.json`, `.editorconfig` |
| `docs/project/` | правила проекта | — |

## Скрипты

| Скрипт | Что делает |
|--------|------------|
| `tools/validate.py` | проверяет репозиторий: читает его через `tools/validation/load.py`, запускает проверки из `CHECKS`, печатает ошибки |
| `tools/validation/` | проверки `check_*.py` и их общий код, сами не запускаются; диск читает только `load.py` |
| `tools/sync.py` | обновляет сгенерированные образцы `<Контракт>SampleMin.json` и `<Контракт>SampleMax.json`, `.idea/jsonSchemas.xml` |
| `tools/presets.py` | записывает описания пресетов, которые строит `tools/generation/presets.py` |
| `tools/bundle.py` | проверяет репозиторий и собирает набор для плагина |
| `tools/bundling/` | сборка набора из прочитанного репозитория: разделы, источник из Git, проверка ссылок; сам код не запускается |
| `tools/validate_model.py` | проверяет одну модель по контрактам |
| `tools/generation/` | содержимое производных файлов: образцов, описаний пресетов, сопоставления схем в IDE; сам код не запускается, на диск пишут команды |
| `tools/registry/` | чтение контрактов: разрешение ссылок, варианты, запись значений; сам код не запускается |
| `kotlin/gradlew -p kotlin build` | собирает генератор, генерирует из `contracts/` модели (`:models:generateModels`) и интерфейс отрисовки (`:renderers:generateRenderers`), компилирует их для Android и desktop и проверяет, в том числе API по эталонам ABI (`checkKotlinAbi`) |
| `kotlin/gradlew -p kotlin updateKotlinAbi` | перезаписывает эталоны ABI `kotlin/models/api/` и `kotlin/renderers/api/` по текущему коду |

## Публикация

`kotlin/models` и `kotlin/renderers` публикуются в GitHub Packages этого репозитория (`https://maven.pkg.github.com/Nakulov/ui-design-system`); генератор не публикуется.

| Модуль | Артефакт | Части целей |
|--------|----------|-------------|
| `models` | `io.github.nakulov:uidesign-models` | `uidesign-models-android`, `uidesign-models-desktop` |
| `renderers` | `io.github.nakulov:uidesign-renderers` | `uidesign-renderers-android`, `uidesign-renderers-desktop` |

Номер — только из `-Pversion`: файлы сборки его не хранят. Локальная сборка — `0.0.0-SNAPSHOT` из `kotlin/gradle.properties`, младше любой опубликованной.

Каналы:
- сборка `dev` — задание `publish-kotlin` в `.github/workflows/check.yml` после `check` на каждом слиянии в `dev`: номер `<patch+1 после последнего тега>-dev.<число коммитов>` даёт action `dev-version` стандарта. До первого тега `v*` номер считается, но не публикуется — причина в сводке задания.
- выпуск — тег `vX.Y.Z` через `/release`: `.github/workflows/release.yml` публикует оба модуля с номером из тега и создаёт Release с заметками из текста тега. Первый выпуск — `0.1.0`; до `1.0.0` ломающее изменение API повышает второе число.

Публикация упала после одного из модулей — повтор задания падает на уже выложенной версии: GitHub Packages её не перезаписывает. Удалить эту версию выложенного артефакта в Packages репозитория (все его части) и перезапустить задание; у выпуска Release создастся тем же запуском.

## Правила

- Плагин не читает файлы репозитория: всё, что ему нужно, попадает в набор. Исключение — `bundleFormat` из `spec-versions.json`: версия вшивается при сборке плагина. Новые данные — сначала [bundle.md](bundle.md) и `tools/bundling/`, затем плагин.
- `build/` и `figma-plugin/dist/` в git не хранятся.
- Эталоны ABI `kotlin/models/api/` и `kotlin/renderers/api/` хранятся в git — исключение из «сгенерированное в git не хранится»: без них изменение публичного API не видно в диффе PR. Пишет их только `updateKotlinAbi`, руками не правятся; `checkKotlinAbi` в `kotlin build` валит сборку с необновлённым эталоном. Ломающее ли изменение, решает ревьюер по диффу эталона; до `1.0.0` ломающее изменение повышает второе число версии.
- В корне `tools/` — только команды: файл в корне запускается, файл в папке только импортируется. Из корня импортируют только тесты. Папка — одна зона ответственности, без `__init__.py`. Зависимости — только вниз: команды → `bundling/` → `validation/` → `generation/` → `registry/`.
- `kotlin/` читает `contracts/`, `schemas/`, имена ролей `themes/default/*.values.json` и `.editorconfig` и ничего в них не пишет. Описания, раздел «Поведение» README сущностей и релизные версии генератор переносит в аннотации моделей ([Типы в коде](../contracts/format.md#типы-в-коде)). Имена ролей нужны только спекам на образцах: спеке образцов в `models` и спеке `Render` в `renderers`: библиотека ролей не содержит, роли задаёт продукт. Модель в коде неверна — правится генератор или контракт, а не вывод в `build/`. Новая конструкция формата — сначала генератор (`Constructs` и таблица конструкций), иначе генерация падает с ошибкой «генератор не знает».
- Сгенерированный код Kotlin перед записью форматирует ktlint по `.editorconfig` репозитория — пакет `formatting` генератора. Порога KT-FMT-10 в `.editorconfig` нет, его задаёт `KtlintFormatter`; правила KT-FMT-3 нет в наборе ktlint, его добавляет `BlankFirstLineRule`. Эмиттеры отвечают за содержание вывода и за перенос, который ktlint сам не делает.
- `Json` моделей — `UiDesignJson`: строгий разбор до #354 (`ignoreUnknownKeys = false`, `coerceInputValues = false`). Это отступление от KT-KIT-11 банка: формат контрактов закрыт, незнакомый ключ — ошибка контракта, а не поле нового сервера. Спека образцов берёт этот же `Json` в `withJson`.
- Сгенерированный код Kotlin detekt проверяет наравне с рукописным, без исключения `build/`. Поверх стандарта — `kotlin/detekt-project.yml`: маска тестов узнаёт сгенерированные спеки, `@Composable`-функции пишутся в `PascalCase`. Последнее — отступление от KT-NAME-6 банка: так называют функции интерфейса правила API Compose.
- Спека `Render` в `kotlin/renderers` генерируется по образцам `contracts/components/*/samples/`. Модель образца читает `readSample`, композицию даёт `composeOnce` — рукописные функции `renderers/src/desktopTest` с комментарием «Исключение KT-TEST-6». Это отступление от KT-TEST-6 банка: в KotestKit нет разбора ресурса в значение вне проверок формата, а `@Composable` вызывается только в композиции. `mockk` не подменяет `@Composable`-функции, поэтому спека мокает сгенерированный мост `ComponentRenderCalls`, а не `ComponentRenderers` (KT-KIT-3). Тестовые роли спеки — `val json` сгенерированного объекта `SampleJson`. Это отступление от KT-TEST-2, KT-TEST-3 и KT-TEST-5 банка, только для этого файла: функция `make…` со всеми ролями цвета длиннее 40 строк (KT-FUN-7), вторая регистрация той же шкалы — ошибка, а список через spread запрещает `SpreadOperator`.
