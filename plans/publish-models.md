# Публикация моделей

**Цель:** `kotlin/models` и `kotlin/renderers` публикуются из CI в GitHub Packages — сборкой `dev` после каждого слияния и выпуском по тегу, а изменение их публичного API видно в диффе PR.
**Архитектура:** встроенная проверка ABI Kotlin (`abiValidation()`) пишет эталоны `api/<цель>/<модуль>.api` в git, `checkKotlinAbi` в `check` валит сборку с необновлённым эталоном. `maven-publish` в обоих модулях с артефактами `io.github.nakulov:uidesign-*`; сборку `dev` публикует задание `publish-kotlin` в `check.yml` после `check`, выпуск — `release.yml` по договору стандарта.
**Стек:** Gradle 9.8, Kotlin Multiplatform 2.4.21 (Android + desktop), `maven-publish`, GitHub Actions, action `dev-version` стандарта `@v2.0.0`.

---

## Ограничения
- Не трогать: `dev-version.sh` и action `dev-version` стандарта — вызываются как есть, формула одна на все проекты (журнал груминга, 2026-12-24).
- Не трогать: код генератора `kotlin/generator/` — публикация его не касается, генератор не публикуется.
- `release.yml` — по договору `docs/commands/release.md` стандарта: шаги «Общее» как есть, публикация только с `VERSION`, без повторных тестов и проверок, Release — только после публикации.
- Учётные данные плагинов и зависимостей — `-Pgpr.user` / `-Pgpr.key`, как в задании `check`; репозиторий публикации — `credentials(PasswordCredentials::class)`, свойства `GitHubPackagesUsername` / `GitHubPackagesPassword` (образец — KotestKit).
- Выпуск `0.1.0` в задачу не входит: после слияния — `/release 0.1.0` (журнал груминга, 2026-12-24).
- Настройка публикации повторяется в двух модулях, без общего плагина — как уже повторена настройка генератора (решено в плане, 2026-12-24).

## Обзор
- Что реализуется: эталоны ABI в git и их проверка в `build`; публикация `models` и `renderers` с координатами `io.github.nakulov:uidesign-models` и `io.github.nakulov:uidesign-renderers`; задание `publish-kotlin` для сборки `dev`; workflow «Выпуск».
- Какую проблему решает, что даёт: библиотека на Compose в другом репозитории подключает модели готовым артефактом, а не копирует код и не запускает генератор; изменение контракта, ломающее API, видно в PR этого репозитория.
- Как встраивается: `publish-kotlin` — по образцу задания `publish` (Pages): `needs: check`, только `push` в `dev`; `release.yml` запускает тег, который ставит `task release`.
- Критерии цели:
  - `kotlin/models/api/` и `kotlin/renderers/api/` в git, `checkKotlinAbi` входит в `check` и валит сборку с необновлённым эталоном;
  - `publishToMavenLocal` даёт `uidesign-models`, `uidesign-models-android`, `uidesign-models-desktop`, `uidesign-renderers`, `uidesign-renderers-android`, `uidesign-renderers-desktop`, и `uidesign-renderers` зависит от `io.github.nakulov:uidesign-models`;
  - локальная сборка — `0.0.0-SNAPSHOT`, номер публикации — только из `-Pversion`;
  - `check.yml` на слиянии в `dev` считает номер action'ом стандарта и публикует сборку; до первого тега `v*` — не публикует и пишет причину в сводку;
  - `.github/workflows/release.yml` есть в `dev`, по тегу `vX.Y.Z` публикует оба модуля с номером из тега;
  - правила проекта говорят, когда запускать `updateKotlinAbi`, и записывают исключение для эталонов ABI.

## Контекст
- Задействованные файлы:
  - `kotlin/models/build.gradle.kts`, `kotlin/renderers/build.gradle.kts` — KMP-модули, генерация в `build/`; `group`, версии и `maven-publish` нет;
  - `.github/workflows/check.yml` — задание `check` (собирает Kotlin на каждом слиянии в `dev`) и `publish` (Pages, образец `needs: check`);
  - `docs/project/architecture/README.md:25` — строка `kotlin/` «генерируется … и в git не хранится», `:46` — правило про `build/`;
  - `docs/project/README.md:9`, `:10`, `:16` — колонка «Запусти», `:39` — команды, `:42` — что запускает CI.
- Паттерны:
  - `release.yml` — образец из `docs/commands/release.md` стандарта; окружение и публикация — как в `release.yml` KotestKit (`ORG_GRADLE_PROJECT_GitHubPackages*`, `-Pversion`);
  - repo `GitHubPackages` + `credentials(PasswordCredentials::class)` — `build.gradle.kts` KotestKit;
  - Java-вызов с литералом — `uri(/* path = */ …)`, как в `kotlin/settings.gradle.kts`.
- Зависимости: action `Nakulov/engineering-standards/.github/actions/dev-version@v2.0.0` (репозиторий публичный, action есть в выпуске `v2.0.0`; без тегов даёт `1.1.0-dev.<N>`).
- Проверено опытом на копии проекта (2026-12-24):
  - `kotlin { abiValidation() }` с `@OptIn(ExperimentalAbiValidation::class)`; свойства `enabled` в 2.4 нет (удалено с `DeprecationLevel.ERROR`);
  - эталоны — `models/api/desktop/models.api`, `models/api/android/models.api` (у `renderers` так же);
  - `:models:check --dry-run` содержит `:models:checkKotlinAbi`; нет эталона — `ABI check failed for project models … Expected file with ABI declarations 'models/api/android/models.api' does not exist`;
  - `targets.configureEach { mavenPublication { artifactId = … } }` переименовывает части целей, `publishing.publications.named<MavenPublication>("kotlinMultiplatform")` — корень; `publications.withType<MavenPublication>().configureEach` часть `desktop` не переименовывает (груминг);
  - репозиторий с `credentials(PasswordCredentials::class)` без свойств не мешает `publishToMavenLocal` и `build`;
  - `uidesign-renderers-desktop-0.1.0-dev.1.module` ссылается на `"module": "uidesign-models"` (корень, не часть цели), корневой `uidesign-models-….module` — на `uidesign-models-android` и `uidesign-models-desktop`.

## Структура файлов
- Изменить: `kotlin/models/build.gradle.kts` — проверка ABI; `maven-publish`, имена артефактов, репозиторий
- Изменить: `kotlin/renderers/build.gradle.kts` — то же для `renderers`
- Создать: `kotlin/models/api/desktop/models.api`, `kotlin/models/api/android/models.api` — эталоны ABI `models` (порождённые `updateKotlinAbi`)
- Создать: `kotlin/renderers/api/desktop/renderers.api`, `kotlin/renderers/api/android/renderers.api` — эталоны ABI `renderers` (порождённые)
- Создать: `kotlin/gradle.properties` — группа и локальная версия всех модулей
- Изменить: `.github/workflows/check.yml` — задание `publish-kotlin`
- Создать: `.github/workflows/release.yml` — выпуск по тегу
- Изменить: `docs/project/architecture/README.md:25`, `:41`, `:46` — эталоны ABI, раздел «Публикация»
- Изменить: `docs/project/README.md:9`, `:10`, `:16`, `:39`, `:42` — `updateKotlinAbi` в «Запусти», командах и CI; задание `publish-kotlin`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: эталон ABI в git — изменение API видно в диффе PR, своего кода в CI нет (журнал груминга). Ломающее ли изменение — решает человек по диффу; CI валит только необновлённый эталон. До `1.0.0` ломающее изменение повышает второе число.
- Решения:
  - `checkKotlinAbi` — в `check` как есть (подключает KGP), отдельного шага CI нет — открытый вопрос груминга закрыт опытом;
  - переименование: части целей — `targets.configureEach { mavenPublication {} }`, корень — `publishing.publications.named("kotlinMultiplatform")` — открытый вопрос груминга закрыт опытом; цель `metadata` своей публикации не даёт;
  - `group` и `version` — в `kotlin/gradle.properties`: одно место на модули; генератору `group` не мешает — он не публикуется;
  - `publish-kotlin` считает номер на каждом слиянии, а без тега пропускает только публикацию: action стандарта проверяется с первого слияния, а не после выпуска (уточнено в плане: в груминге пропуск стоял до action);
  - `updateKotlinAbi` — в «Запусти» строк про `contracts/`, компонент и `kotlin/`: правка контракта меняет сгенерированный API, без строки PR падает неожиданно.
- Как вписывается в систему: `kotlin build` в CI уже идёт в PR с изменениями в `contracts/`, `schemas/`, `themes/`, `kotlin/`; эталоны лежат в `kotlin/`, проверка входит в тот же `build`.
- Обратная совместимость: не нужна — публикаций ещё не было.
- Частичная публикация не обрабатывается: `./gradlew publish` выкладывает модули по очереди, и при сбое на втором повтор задания упадёт на уже выложенной версии (GitHub Packages не принимает её повторно). Сбой редкий (сеть, 5xx), автоматика ради него — лишний код в CI; восстановление ручное — строка в разделе «Публикация» (задача 4).
- Запасной: эталон с базовой ветки в CI — переходим, если встроенная проверка ABI (экспериментальная) сломается при обновлении Kotlin.
- Отклонено:
  - эталон с базовой ветки в CI — двойная сборка Kotlin в PR, свой сценарий, сводку задания никто не смотрит;
  - сравнение с опубликованной сборкой — то же, плюс скачивание из GitHub Packages;
  - отдельный workflow сборки `dev` с фильтром путей — не ждёт `check`, вторая копия списка путей;
  - копия `dev-version.sh` с основой `0.1.0` — вторая формула номера;
  - вход `base` в action стандарта — лишняя задача, блокирует #367;
  - имена артефактов по модулям (`io.github.nakulov:models`) — не говорит, чьи модели;
  - общий плагин публикации в `build-logic` — +3–4 файла и своя сборка ради ~15 строк;
  - выпуск `0.1.0` последним шагом задачи — PR не включает того, что делается после его слияния.

## Технические детали
- Координаты: `io.github.nakulov:uidesign-models` (`-android`, `-desktop`), `io.github.nakulov:uidesign-renderers` (`-android`, `-desktop`); репозиторий `https://maven.pkg.github.com/Nakulov/ui-design-system`.
- Номер: локально `0.0.0-SNAPSHOT` (`kotlin/gradle.properties`); сборка `dev` — `<patch+1 после последнего тега>-dev.<число коммитов>`; выпуск — `X.Y.Z` из тега. Порядок: слияние #367 → `/release 0.1.0` → сборки `0.1.1-dev.<N>`.
- Учётные данные в CI: `-Pgpr.user` / `-Pgpr.key` — плагин `standards.kotlin` и KotestKit; `ORG_GRADLE_PROJECT_GitHubPackagesUsername` / `…Password` — репозиторий публикации; права задания — `packages: write`.
- Поток `publish-kotlin`: checkout с историей → номер action'ом → есть тег `v*` в истории `HEAD`? нет — строка в сводку, конец; да — Java, Gradle, `./gradlew publish -Pversion=…`, строка в сводку.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: библиотека получает `models` и `renderers` готовым артефактом из CI
  - [x] Задача 1: эталоны ABI в git
  - [x] Задача 2: публикация артефактов `uidesign-*`
  - [x] Задача 3: сборка `dev` в CI
  - [x] Задача 4: выпуск по тегу
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- проверка заданий на GitHub после слияния, `/release 0.1.0` — раздел «После завершения».

## PR 1: библиотека получает `models` и `renderers` готовым артефактом из CI
**Объём:** 2 сборочных скрипта, 4 эталона ABI, `kotlin/gradle.properties`, 2 workflow, 2 документа проекта; ≈ 11 файлов

### Задача 1: эталоны ABI в git — изменение API видно в PR
- Изменить: `kotlin/models/build.gradle.kts:1`, `:74` — импорт, `abiValidation()`
- Изменить: `kotlin/renderers/build.gradle.kts:1`, `:77` — то же
- Создать: `kotlin/models/api/desktop/models.api`, `kotlin/models/api/android/models.api`, `kotlin/renderers/api/desktop/renderers.api`, `kotlin/renderers/api/android/renderers.api` — порождённые
- Изменить: `docs/project/architecture/README.md:25`, `:41`, `:46` — исключение для эталонов, команда `updateKotlinAbi`
- Изменить: `docs/project/README.md:9`, `:10`, `:16`, `:39`, абзац «CI запускает …» — `updateKotlinAbi`

Тест: не применим — настройка сборки без логики; проверка — сама `checkKotlinAbi` и её место в `check`.

- [x] 1. Проверка ABI в `kotlin/models/build.gradle.kts`. Первой строкой файла, над `plugins {`:
  ```kotlin
  import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

  ```
  Начало блока `kotlin {` (строка 74) — было:
  ```kotlin
  kotlin {
      jvm(name = "desktop")
  ```
  стало:
  ```kotlin
  kotlin {
      // Эталон публичного API — api/<цель>/models.api в git: изменение API видно в диффе PR, а checkKotlinAbi в check
      // валит сборку с необновлённым эталоном. DSL экспериментальный, без opt-in не компилируется.
      @OptIn(ExperimentalAbiValidation::class)
      abiValidation()
      jvm(name = "desktop")
  ```
- [x] 2. То же в `kotlin/renderers/build.gradle.kts`: импорт первой строкой, над `plugins {`:
  ```kotlin
  import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

  ```
  Начало блока `kotlin {` (строка 77) — стало:
  ```kotlin
  kotlin {
      // Эталон публичного API — api/<цель>/renderers.api в git: изменение API видно в диффе PR, а checkKotlinAbi в
      // check валит сборку с необновлённым эталоном. DSL экспериментальный, без opt-in не компилируется.
      @OptIn(ExperimentalAbiValidation::class)
      abiValidation()
      jvm(name = "desktop")
  ```
- [x] 3. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` (после правки) — `BUILD SUCCESSFUL`; появились ровно четыре файла: `git -C . status --short --untracked-files=all kotlin/models/api kotlin/renderers/api` — ровно 4 строки `?? kotlin/models/api/desktop/models.api`, `?? kotlin/models/api/android/models.api`, `?? kotlin/renderers/api/desktop/renderers.api`, `?? kotlin/renderers/api/android/renderers.api`.
- [x] 4. Запустить `kotlin/gradlew -p kotlin :models:checkKotlinAbi :renderers:checkKotlinAbi` — `BUILD SUCCESSFUL`.
- [x] 5. Запустить `kotlin/gradlew -p kotlin check --dry-run --console=plain | grep -c 'checkKotlinAbi SKIPPED'` — `2` (`:models:checkKotlinAbi`, `:renderers:checkKotlinAbi` входят в `check`).
- [x] 6. `docs/project/architecture/README.md`, строка 25 (`kotlin/`) — было:
  ```
  код моделей и интерфейса генерируется при сборке в `build/` своего модуля и в git не хранится; там же — спеки
  ```
  стало:
  ```
  код моделей и интерфейса генерируется при сборке в `build/` своего модуля и в git не хранится, кроме эталонов ABI `api/<цель>/<модуль>.api`; там же — спеки
  ```
  Строка 41 (таблица «Скрипты», `kotlin/gradlew -p kotlin build`) — было:
  ```
  компилирует их для Android и desktop и проверяет |
  ```
  стало:
  ```
  компилирует их для Android и desktop и проверяет, в том числе API по эталонам ABI (`checkKotlinAbi`) |
  | `kotlin/gradlew -p kotlin updateKotlinAbi` | перезаписывает эталоны ABI `kotlin/models/api/` и `kotlin/renderers/api/` по текущему коду |
  ```
  После строки 46 (`- \`build/\` и \`figma-plugin/dist/\` в git не хранятся.`) — новый пункт:
  ```
  - Эталоны ABI `kotlin/models/api/` и `kotlin/renderers/api/` хранятся в git — исключение из «сгенерированное в git не хранится»: без них изменение публичного API не видно в диффе PR. Пишет их только `updateKotlinAbi`, руками не правятся; `checkKotlinAbi` в `kotlin build` валит сборку с необновлённым эталоном. Ломающее ли изменение, решает ревьюер по диффу эталона; до `1.0.0` ломающее изменение повышает второе число версии.
  ```
- [x] 7. `docs/project/README.md`: строка 9 — `| \`sync.py\`, \`validate.py\` |` в конце → `| \`sync.py\`, \`validate.py\`, \`updateKotlinAbi\` |`; строка 10 — `| \`sync.py\`, \`validate.py\`, \`typecheck\`, \`build\` |` → `| \`sync.py\`, \`validate.py\`, \`updateKotlinAbi\`, \`typecheck\`, \`build\` |`; строка 16 — `| \`kotlin build\` |` → `| \`updateKotlinAbi\`, \`kotlin build\` |`. После строки 39 — новая строка:
  ```sh
  kotlin/gradlew -p kotlin updateKotlinAbi           # эталоны ABI — после правки контрактов или kotlin/
  ```
  Абзац «CI запускает …» под блоком команд — было:
  ```
  CI запускает то же в задании `check`, кроме `sync.py`, `presets.py` и `validate_model.py`; `kotlin build` — в PR, который меняет `contracts/`, `schemas/`, `themes/`, `kotlin/` или `check.yml`, и на каждом слиянии в `dev`. Забытый запуск первых двух ловит `validate.py`.
  ```
  стало:
  ```
  CI запускает то же в задании `check`, кроме `sync.py`, `presets.py`, `validate_model.py` и `updateKotlinAbi`; `kotlin build` — в PR, который меняет `contracts/`, `schemas/`, `themes/`, `kotlin/` или `check.yml`, и на каждом слиянии в `dev`. Забытый запуск первых двух ловит `validate.py`, забытый `updateKotlinAbi` — `checkKotlinAbi` в `kotlin build`.
  ```
- [x] 8. Запустить проверки языка: `kotlin/gradlew -p kotlin :models:check :renderers:check` — `BUILD SUCCESSFUL`; падение — имя правила detekt или упавший случай спеки.
- [x] 9. Запустить `kotlin/gradlew -p kotlin build` (до коммита, команда строки `kotlin/`) — `BUILD SUCCESSFUL`.
- [x] 10. Коммит — сборочные скрипты, четыре эталона и документы вместе: «Эталоны ABI моделей и интерфейса отрисовки в git».

### Задача 2: публикация артефактов `uidesign-*`
- Создать: `kotlin/gradle.properties` — группа и локальная версия
- Изменить: `kotlin/models/build.gradle.kts` — `plugins {`, после `val basePackage`, блок `kotlin {`, конец файла — `maven-publish`, имена, репозиторий
- Изменить: `kotlin/renderers/build.gradle.kts` — те же места
- Изменить: `docs/project/architecture/README.md` — раздел «Публикация» перед «Правилами»

Тест: не применим — настройка сборки без логики; проверка — состав публикации в локальном Maven.

- [x] 1. Создать `kotlin/gradle.properties`:
  ```properties
  # Группа и версия на все модули. Версия — локальная сборка, младше любой опубликованной: CI перебивает её номером
  # сборки dev или выпуска через -Pversion (check.yml, release.yml), номер в файлах не пишется.
  group=io.github.nakulov
  version=0.0.0-SNAPSHOT
  ```
- [x] 2. `kotlin/models/build.gradle.kts`: в `plugins {` после `alias(libs.plugins.standards.kotlin)` — строка
  ```kotlin
      `maven-publish`
  ```
  После `val basePackage = "io.github.nakulov.uidesign"` — строка:
  ```kotlin
  // Имя артефакта — с префиксом uidesign: по имени модуля (io.github.nakulov:models) не видно, чьи это модели.
  val artifactName = "uidesign-models"
  ```
  В блоке `kotlin {` сразу после `abiValidation()` из задачи 1:
  ```kotlin
      // Части целей — uidesign-models-android и -desktop. Имя цели — в переменную: внутри mavenPublication {} name —
      // уже имя публикации. Цель metadata своей публикации не даёт: корень называет publishing {} ниже.
      targets.configureEach {
          val targetName = name
          mavenPublication {
              artifactId = "$artifactName-$targetName"
          }
      }
  ```
  В конец файла, после блока `standards {`:
  ```kotlin

  // Корень KMP — артефакт, который подключает библиотека: части целей он находит по своему файлу .module.
  publishing {
      publications.named<MavenPublication>(name = "kotlinMultiplatform") {
          artifactId = artifactName
      }
      repositories {
          // Учётные данные — свойства GitHubPackagesUsername и GitHubPackagesPassword; в CI — переменные
          // ORG_GRADLE_PROJECT_GitHubPackages*.
          maven {
              name = "GitHubPackages"
              url = uri(/* path = */ "https://maven.pkg.github.com/Nakulov/ui-design-system")
              credentials(PasswordCredentials::class)
          }
      }
  }
  ```
- [x] 3. То же в `kotlin/renderers/build.gradle.kts`: `` `maven-publish` `` после `alias(libs.plugins.standards.kotlin)`; после `val basePackage = "io.github.nakulov.uidesign"`:
  ```kotlin
  // Имя артефакта — с префиксом uidesign: по имени модуля (io.github.nakulov:renderers) не видно, чей это интерфейс.
  val artifactName = "uidesign-renderers"
  ```
  в `kotlin {` после `abiValidation()`:
  ```kotlin
      // Части целей — uidesign-renderers-android и -desktop. Имя цели — в переменную: внутри mavenPublication {}
      // name — уже имя публикации. Цель metadata своей публикации не даёт: корень называет publishing {} ниже.
      targets.configureEach {
          val targetName = name
          mavenPublication {
              artifactId = "$artifactName-$targetName"
          }
      }
  ```
  в конец файла — блок `publishing {` как в шаге 2, слово в слово.
- [x] 4. Запустить `kotlin/gradlew -p kotlin publishToMavenLocal -Pversion=0.1.0-dev.1 -Dmaven.repo.local="$TMPDIR/publish-models-m2"` — `BUILD SUCCESSFUL`.
- [x] 5. Запустить `ls "$TMPDIR/publish-models-m2/io/github/nakulov"` — ровно `uidesign-models uidesign-models-android uidesign-models-desktop uidesign-renderers uidesign-renderers-android uidesign-renderers-desktop`; `models` или `*-metadata` — ошибка переименования.
- [x] 6. Запустить `grep -c '"module": "uidesign-models"' "$TMPDIR/publish-models-m2/io/github/nakulov/uidesign-renderers-desktop/0.1.0-dev.1/uidesign-renderers-desktop-0.1.0-dev.1.module"` — не `0`: `renderers` зависит от `io.github.nakulov:uidesign-models`.
- [x] 7. Запустить `kotlin/gradlew -p kotlin properties -q --console=plain | grep '^version:'` — `version: 0.0.0-SNAPSHOT`.
- [x] 8. `docs/project/architecture/README.md`: перед `## Правила` — раздел:
  ```markdown
  ## Публикация

  `kotlin/models` и `kotlin/renderers` публикуются в GitHub Packages этого репозитория (`https://maven.pkg.github.com/Nakulov/ui-design-system`); генератор не публикуется.

  | Модуль | Артефакт | Части целей |
  |--------|----------|-------------|
  | `models` | `io.github.nakulov:uidesign-models` | `uidesign-models-android`, `uidesign-models-desktop` |
  | `renderers` | `io.github.nakulov:uidesign-renderers` | `uidesign-renderers-android`, `uidesign-renderers-desktop` |

  Номер — только из `-Pversion`: файлы сборки его не хранят. Локальная сборка — `0.0.0-SNAPSHOT` из `kotlin/gradle.properties`, младше любой опубликованной.

  ```
- [x] 9. Запустить проверки языка: `kotlin/gradlew -p kotlin :models:check :renderers:check` — `BUILD SUCCESSFUL`.
- [x] 10. Запустить `kotlin/gradlew -p kotlin build` (до коммита) — `BUILD SUCCESSFUL`; эталоны ABI не изменились: `git -C . status --short kotlin/models/api kotlin/renderers/api` пусто.
- [x] 11. Коммит — `kotlin/gradle.properties`, оба скрипта и документ: «Публикация моделей и интерфейса отрисовки артефактами uidesign».

### Задача 3: сборка `dev` в CI
- Изменить: `.github/workflows/check.yml` — задание `publish-kotlin` в конце файла
- Изменить: `docs/project/architecture/README.md` — раздел «Публикация», каналы
- Изменить: `docs/project/README.md` — абзац «CI запускает …»: `publish-kotlin`

Тест: не применим — workflow GitHub Actions запускается только на GitHub; проверка — после слияния, раздел «После завершения».

- [x] 1. В конец `.github/workflows/check.yml`, после задания `publish`:
  ```yaml

    # Сборка dev моделей Kotlin — после check на том же коммите, как Pages: публикуется только проверенное. Тесты здесь
    # не запускаются: их прогнал check.
    publish-kotlin:
      if: github.event_name == 'push' && github.ref == 'refs/heads/dev'
      needs: check
      runs-on: ubuntu-latest
      permissions:
        contents: read
        packages: write
      steps:
        # Вся история и теги: номер сборки считается от последнего тега выпуска.
        - uses: actions/checkout@v7
          with:
            fetch-depth: 0
        # Номер — формула стандарта на все проекты, ссылка закреплена на выпуск. Считается и до первого тега: так
        # action проверяется с первого слияния, а не после выпуска.
        - id: version
          uses: Nakulov/engineering-standards/.github/actions/dev-version@v2.0.0
        # Без тегов v* action даёт основу стандарта 1.1.0-dev.<N> — старше будущего первого выпуска 0.1.0; такой номер
        # не публикуем. Первый выпуск — /release 0.1.0 после слияния.
        - name: Есть ли выпуск
          id: release
          env:
            VERSION: ${{ steps.version.outputs.version }}
          run: |
            if git tag --list 'v[0-9]*' --merged HEAD | grep -q .; then
              echo "exists=true" >> "$GITHUB_OUTPUT"
            else
              echo "Сборка $VERSION не опубликована: выпусков v* ещё нет, первый — /release 0.1.0." >> "$GITHUB_STEP_SUMMARY"
            fi
        - uses: actions/setup-java@v6
          if: steps.release.outputs.exists == 'true'
          with:
            distribution: corretto
            java-version: |
              17
              21
        - uses: gradle/actions/setup-gradle@v4
          if: steps.release.outputs.exists == 'true'
        # Учётные данные: gpr.* — плагин standards.kotlin и KotestKit, GitHubPackages* — репозиторий публикации.
        - name: Публикация моделей Kotlin
          if: steps.release.outputs.exists == 'true'
          working-directory: kotlin
          env:
            VERSION: ${{ steps.version.outputs.version }}
            GPR_USER: ${{ github.actor }}
            GPR_KEY: ${{ secrets.GITHUB_TOKEN }}
            ORG_GRADLE_PROJECT_GitHubPackagesUsername: ${{ github.actor }}
            ORG_GRADLE_PROJECT_GitHubPackagesPassword: ${{ secrets.GITHUB_TOKEN }}
          run: |
            ./gradlew publish -Pversion="$VERSION" -Pgpr.user="$GPR_USER" -Pgpr.key="$GPR_KEY"
            echo "Опубликована сборка $VERSION: uidesign-models, uidesign-renderers." >> "$GITHUB_STEP_SUMMARY"
  ```
- [x] 2. Проверить отступы: `grep -n -e '^  [a-z-]*:$' .github/workflows/check.yml` — три задания: `check:`, `publish:`, `publish-kotlin:`.
- [x] 3. `docs/project/architecture/README.md`, раздел «Публикация» — в конец раздела, после абзаца о номере:
  ```markdown
  Каналы:
  - сборка `dev` — задание `publish-kotlin` в `.github/workflows/check.yml` после `check` на каждом слиянии в `dev`: номер `<patch+1 после последнего тега>-dev.<число коммитов>` даёт action `dev-version` стандарта. До первого тега `v*` номер считается, но не публикуется — причина в сводке задания.
  ```
- [x] 4. `docs/project/README.md`, абзац «CI запускает …» — в конец абзаца после «… — `checkKotlinAbi` в `kotlin build`.» дописать: « На слиянии в `dev` после `check` задание `publish-kotlin` публикует сборку `dev` моделей Kotlin — [Публикация](architecture/README.md#публикация).»
- [x] 5. Проверки языка: не применимы — Kotlin не менялся.
- [x] 6. Коммит — workflow и документы: «Сборка dev моделей Kotlin публикуется после check».

### Задача 4: выпуск по тегу
- Создать: `.github/workflows/release.yml` — выпуск по тегу `vX.Y.Z`
- Изменить: `docs/project/architecture/README.md` — раздел «Публикация», канал выпуска

Тест: не применим — workflow запускается только тегом на GitHub; проверка — `/release 0.1.0` после слияния.

- [x] 1. Создать `.github/workflows/release.yml`:
  ```yaml
  # Выпуск по тегу vX.Y.Z: тег ставит task release, в его тексте — заметки выпуска. Шаги «Общее» — для всех проектов,
  # «Проектное» — свои; договор — docs/commands/release.md стандарта, «Общее и проектное». Тесты не запускаются:
  # task release ставит тег только при зелёном check на этом коммите.
  name: Выпуск

  on:
    push:
      tags: ["v*"]

  permissions:
    contents: write
    # Проектное: публикация моделей Kotlin в GitHub Packages.
    packages: write

  jobs:
    release:
      runs-on: ubuntu-latest
      env:
        TAG: ${{ github.ref_name }}
      steps:
        - uses: actions/checkout@v7
          with:
            fetch-depth: 0
        # Общее: выпуск — только с коммита dev; номер — из тега.
        - name: Тег на коммите dev
          run: |
            git fetch --quiet origin dev
            git merge-base --is-ancestor "$GITHUB_SHA" origin/dev
            echo "VERSION=${TAG#v}" >> "$GITHUB_ENV"
        # Общее: заметки — текст аннотированного тега; checkout мог сделать тег лёгким — забираем заново.
        - name: Заметки из тега
          run: |
            git fetch --quiet --force origin "refs/tags/$TAG:refs/tags/$TAG"
            test "$(git cat-file -t "$TAG")" = tag
            git tag --list --format='%(contents)' "$TAG" > "$RUNNER_TEMP/notes.md"
            test -s "$RUNNER_TEMP/notes.md"
        # Проектное: окружение сборки — как в задании check.
        - uses: actions/setup-java@v6
          with:
            distribution: corretto
            java-version: |
              17
              21
        - uses: gradle/actions/setup-gradle@v4
        # Проектное: публикация только с VERSION — -Pversion перебивает 0.0.0-SNAPSHOT из kotlin/gradle.properties.
        # gpr.* — плагин standards.kotlin и KotestKit, GitHubPackages* — репозиторий публикации.
        - name: Публикация моделей Kotlin
          working-directory: kotlin
          env:
            GPR_USER: ${{ github.actor }}
            GPR_KEY: ${{ secrets.GITHUB_TOKEN }}
            ORG_GRADLE_PROJECT_GitHubPackagesUsername: ${{ github.actor }}
            ORG_GRADLE_PROJECT_GitHubPackagesPassword: ${{ secrets.GITHUB_TOKEN }}
          run: ./gradlew publish -Pversion="$VERSION" -Pgpr.user="$GPR_USER" -Pgpr.key="$GPR_KEY"
        # Общее: Release — только после успешной публикации.
        - name: Release
          env:
            GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}
          run: gh release create "$TAG" --verify-tag --title "$TAG" --notes-file "$RUNNER_TEMP/notes.md"
  ```
- [x] 2. Сверить шаги «Общее» с образцом `docs/commands/release.md` стандарта (корень плагина): «Тег на коммите dev», «Заметки из тега», «Release» — команды совпадают построчно; отличие — только `actions/checkout@v7` (версия проекта, как в `check.yml`).
- [x] 3. `docs/project/architecture/README.md`, раздел «Публикация» — в список «Каналы» вторым пунктом:
  ```markdown
  - выпуск — тег `vX.Y.Z` через `/release`: `.github/workflows/release.yml` публикует оба модуля с номером из тега и создаёт Release с заметками из текста тега. Первый выпуск — `0.1.0`; до `1.0.0` ломающее изменение API повышает второе число.

  Публикация упала после одного из модулей — повтор задания падает на уже выложенной версии: GitHub Packages её не перезаписывает. Удалить эту версию выложенного артефакта в Packages репозитория (все его части) и перезапустить задание; у выпуска Release создастся тем же запуском.
  ```
- [x] 4. Проверки языка: не применимы — Kotlin не менялся.
- [x] 5. Коммит — workflow и документ: «Выпуск моделей Kotlin по тегу».

### Приёмка
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Что даёт этот PR — проверено: `publishToMavenLocal` из задачи 2 дал шесть артефактов `uidesign-*`, `renderers` зависит от `uidesign-models`
- [ ] Крайние случаи: без тега `publish-kotlin` не публикует и пишет причину в сводку (задача 3, шаг 1); необновлённый эталон валит `check` (задача 1, шаг 5 — `checkKotlinAbi` в `check`)
- [ ] Критерии цели из «Обзора» — по пунктам: эталоны и проверка — задача 1; артефакты и `0.0.0-SNAPSHOT` — задача 2; сборка `dev` — задача 3; `release.yml` — задача 4; правила проекта — задачи 1–4
- [ ] Документация: `docs/project/architecture/README.md` (раздел «Публикация», исключение для эталонов), `docs/project/README.md` (`updateKotlinAbi`, `publish-kotlin`) — обновлены в задачах 1–4

## Открыто
- нет

## После завершения
- Сборка `dev` до выпуска: после слияния — в Actions на `dev` задание `publish-kotlin` зелёное, в сводке «Сборка 1.1.0-dev.<N> не опубликована: выпусков v* ещё нет…» — action `dev-version` стандарта отработал из чужого репозитория.
- Выпуск: `/release 0.1.0` → workflow «Выпуск» зелёный, Release `v0.1.0` создан, в Packages репозитория — `io.github.nakulov.uidesign-models` и `io.github.nakulov.uidesign-renderers` версии `0.1.0` (с частями `-android`, `-desktop`).
- Сборка `dev` после выпуска: следующее слияние в `dev` → `publish-kotlin` публикует `0.1.1-dev.<N>`, в сводке «Опубликована сборка 0.1.1-dev.<N>…».
- Эпик #353: выпуск `0.1.0` — критерий готовности эпика; решение «сгенерированное в git не попадает» получило исключение — эталоны ABI.
