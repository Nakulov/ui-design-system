# Без журнала изменений до выпуска

**Цель:** убрать журнал изменений `changelog.json`, секцию History, перенос переименованных variant и версию `schemaFormat`; оставить `bundleFormat` и поднять его до 0.16.
**Архитектура:** только удаление, по слоям: повторный импорт плагина, секция History (манифесты, проверка, отрисовка), журнал в проверках, сборке и формате набора, ссылки в README сущностей. Новых механизмов нет; история остаётся в git и задачах.
**Стек:** Python 3 (`tools/`, ruff), TypeScript (плагин Figma, `tsc`, esbuild), JSON-данные со схемами, Markdown-документация.

---

## Ограничения
- Не трогать: `releaseVersions` и секцию Platform Support — решение груминга 1/5: история выпусков по платформам остаётся.
- `bundleFormat` повышается вручную, проверки на забытое повышение нет — решение груминга 5/5.
- Тестов нет ни у Python (`tests/` в репозитории нет, `git ls-files`), ни у плагина (`figma-plugin/package.json` — только `build`, `watch`, `typecheck`): поведение проверяют прогон `tools/validate.py` по репозиторию, сборка набора и `typecheck`/`build` плагина. `pytest` не применим — тестов нет.
- Для TypeScript строки в банке знаний нет — правки по образцам существующего кода плагина.
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: удаление журнала изменений (20 `changelog.json`, схема, проверки, раздел набора `changelogs`), секции History (документация, манифесты, элемент `historyRow`), переноса переименований variant в плагине, `schemaFormat` и флага `--base` у `validate.py`; `bundleFormat` 0.15 → 0.16.
- Какую проблему решает, что даёт: выпусков нет, а `validate.py --base` требует запись в журнал на каждое изменение API; журнал и версия `schemaFormat` растут без выпусков. После задачи правка контракта не требует служебных записей.
- Как встраивается: цепочка «репозиторий → `tools/bundle.py` → `build/bundle.json` → плагин» прежняя; из набора уходит `changelogs`, `specVersions` = `{"bundleFormat": "0.16"}`. Переименованное значение variant — удаление прежнего variant и добавление нового.
- Критерии цели:
  - `python3 tools/validate.py` — «Ошибок нет»; CI `check` зелёный;
  - `python3 tools/bundle.py` собирает набор; `npm --prefix figma-plugin run typecheck` и `build` проходят;
  - `build/bundle.json` совпадает с набором до PR 3, кроме `changelogs`, `specVersions`, `source`;
  - `git grep -nE 'changelog|schemaFormat|historyRow|"history"|renamed' -- . ':!plans'` — пусто; файлов `schemas/changelog.schema.json` и `contracts/**/changelog.json` нет;
  - вручную: сводка плагина — одна версия `bundleFormat 0.16`, без строки «Журналы изменений»; страницы `Text` и `Spacing` без History; повторный импорт без предупреждений «variant … переименован».

## Контекст
- Задействованные файлы:
  - `figma-plugin/src/components.ts:31`–`:34`, `:111`–`:130`, `:192`, `:246`–`:257` — `Rename`, `renames()`, `rename()`;
  - `figma-plugin/src/documentation.ts:2`, `:16`, `:145`, `:168`–`:169`, `:251`–`:252`, `:283`–`:292`, `:301`, `:316` — History и ссылка на формат путей;
  - `figma-plugin/src/checklist.ts:13`–`:17` — обязательные секции манифеста;
  - `figma-plugin/src/bundle.ts:4`, `:63`–`:64`, `:95`–`:104`, `:126` — версия, раздел `changelogs`, типы журнала;
  - `figma-plugin/src/ui.ts:17` — подпись раздела в сводке;
  - `tools/validate.py:4`–`:5`, `:14`, `:62`, `:132`–`:134`, `:144`–`:145`, `:1405`–`:1416`, `:1574`–`:1585`, `:1591`–`:1715`, `:1718`–`:1783`;
  - `tools/contracts.py:30` — `SERVICE_FILES`; `tools/bundle.py:88`–`:94`, `:277`, `:303` — `collect_changelogs`; `tools/idea.py:3`–`:4`, `:44`, `:54` — схема журнала в IDE;
  - `.idea/jsonSchemas.xml:551`–`:566`, `schemas/changelog.schema.json`, `spec-versions.json`, `.github/workflows/check.yml:25`–`:32`;
  - 11 `contracts/*/*/docs.json` — секция `history`; 20 `contracts/*/*/changelog.json`; 20 `contracts/*/*/README.md` — строка таблицы `changelog.json`; `figma/documentation/elements/historyRow.json`;
  - документация: `docs/project/contracts/release.md`, `files.md`, `README.md`; `docs/project/figma/manifest.md`, `documentation.md`, `update.md`, `presets.md`; `docs/project/architecture/bundle.md`, `README.md`; `docs/project/README.md:30`.
- Паттерны: `.idea/jsonSchemas.xml` генерирует `tools/sync.py` из `tools/idea.py`, `validate.py` сверяет его (`check_idea`) — правится через `sync.py`, не руками.
- Зависимости: у `api`/`NOT_API`, `git()` и `import subprocess` в `validate.py` других потребителей нет (`grep -n` — только `check_changelog_entries`); `--base` читает только `check_changelog_entries` (`validate.py:1782`–`:1783`).

## Структура файлов
PR 1 — импорт без переноса переименований:
- Изменить: `figma-plugin/src/components.ts:31` — Figma-компонент без списка переименований; вход: `type Target = { id; name; contract; variants }`
- Изменить: `docs/project/figma/update.md:21`, `:31` — правила импорта без раздела «Переименование значения variant»
- Изменить: `docs/project/architecture/bundle.md:141` — раздел «Журналы изменений» без пункта о переименованиях
- Изменить: `docs/project/contracts/release.md:161` — правило «Переименование» без ссылки на удалённый раздел

PR 2 — страницы документации без History:
- Изменить: `tools/validate.py:1405`, `:1574` — правило секций манифеста: `platformSupport` последней
- Изменить: 11 `contracts/{components/{badge,container,image,pressable,scrollList,text,textField},core/{appearance,component,layout,padding}}/docs.json` — манифест без секции `history`
- Изменить: `figma-plugin/src/checklist.ts:13` — обязательные секции без `history`
- Изменить: `docs/project/figma/manifest.md` — формат манифеста без секции History
- Изменить: `figma-plugin/src/documentation.ts` — страница без секции History
- Удалить: `figma/documentation/elements/historyRow.json`
- Изменить: `docs/project/figma/documentation.md` — страницы без History

PR 3 — проверки, сборка и форматы без журнала:
- Изменить: `tools/validate.py` — проверка без журнала и `--base`
- Изменить: `tools/contracts.py:30` — служебные файлы сущности без `changelog.json`
- Удалить: 20 `contracts/*/*/changelog.json`
- Изменить: `.github/workflows/check.yml:25` — CI зовёт `validate.py` без `--base`
- Изменить: `docs/project/README.md:30`, `docs/project/architecture/README.md:14`, `:28` — команды и каталоги без журнала
- Изменить: `tools/idea.py:3`, `:44`, `:54` — сопоставление схем IDE без журнала
- Изменить: `.idea/jsonSchemas.xml` — порождён `tools/sync.py`
- Удалить: `schemas/changelog.schema.json`
- Изменить: `tools/bundle.py:88`, `:277`, `:303` — набор без раздела `changelogs`
- Изменить: `spec-versions.json` — только `bundleFormat` 0.16
- Изменить: `figma-plugin/src/bundle.ts:4`, `:63`, `:95`, `:126` — формат набора 0.16 без `changelogs`
- Изменить: `figma-plugin/src/ui.ts:17` — сводка без строки журналов
- Изменить: `docs/project/architecture/bundle.md` — формат набора без `changelogs` и `schemaFormat`
- Изменить: `docs/project/contracts/release.md:3`, `:87`–конец — версия формата набора без журнала
- Изменить: `docs/project/contracts/files.md:16`, `:26`, `:61` — структура сущности без `changelog.json`
- Изменить: `docs/project/contracts/README.md:14` — описание `release.md`
- Изменить: `docs/project/figma/presets.md:12`, `:164` — пресеты без упоминания журнала
- Изменить: `docs/project/figma/documentation.md:86`, `:94` — формат путей Platform Support без ссылки на журнал
- Изменить: `figma-plugin/src/documentation.ts:251` — ссылка на формат путей

PR 4 — README сущностей без журнала:
- Изменить: 20 `contracts/*/*/README.md` — таблица файлов сущности без строки `changelog.json`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — убрать журнал, History, перенос переименований и `schemaFormat`; оставить `bundleFormat` (решения 1–5 журнала груминга #284).
- Решения:
  - выпуска нет, проект живёт в канале `dev` — журнал и версии решаем так, будто выпуск не наступит; понадобится — отдельная задача;
  - журнал убирается целиком — записей `renamed` нет ни одной, обязательные записи — исходная проблема;
  - History удаляется без замены — история в git и задачах;
  - перенос переименованных variant убирается — без журнала опоры нет; переименованное значение — новый variant, экземпляры дизайнер переключает вручную;
  - `schemaFormat` убирается — его единственный читатель — пропуск в `check_changelog_entries` (`validate.py:1690`); `bundleFormat` 0.15 → 0.16, путь `specVersions.bundleFormat` прежний;
  - флаг `--base` уходит вместе с `check_changelog_entries` — других читателей нет (изменено при плане: объём дополнен `check.yml` и README);
  - формат путей уровней, который Platform Support брал из «Журнала изменений» `release.md`, переносится в `documentation.md`, «Страницы core» (изменено при плане);
  - удаление `changelog.json` — в PR 3 вместе с `SERVICE_FILES`: иначе `check_files` назовёт их посторонними файлами (`validate.py:249`–`:252`); PR 4 — только README (изменено при плане).
- Как вписывается в систему: старый плагин (0.15) новый набор не откроет и попросит обновиться (`bundle.ts:153`); History на существующих страницах пропадёт при перерисовке — дети фрейма без `slot` удаляются (`documentation.ts:392`–`:397`).
- Обратная совместимость: не нужна — выпусков нет, набор с GitHub всегда из актуального `dev`.
- Отклонено:
  - выпуск — первая реализация Android/iOS (`releaseVersions` с `version`) — пользователь выбрал проще;
  - журнал по желанию (снять только обязательность) — пользователь выбрал убрать;
  - переименования в `figma.json` — новый формат и проверка под ни разу не случавшийся случай;
  - `bundleFormat` константой в `tools/bundle.py` — больше правок, повышение всё равно ручное;
  - оставить `schemaFormat` — версия без читателя;
  - оставить `--base` без действия — мёртвый параметр.

## Технические детали
- Структуры данных и изменения: из набора уходит `changelogs`; `specVersions` = `{"bundleFormat": "0.16"}`; из `ManifestSection.type` уходит значение `history`; у `Target` плагина нет поля `renames`.
- Параметры и форматы: `validate.py` без аргументов (`--help` остаётся); `spec-versions.json` — один ключ.
- Поток обработки: манифест компонента и core — секции до `platformSupport`, она обязательна, одна и последняя.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: повторный импорт не переносит переименованные variant
  - [x] Задача 1: Импорт без переноса переименований
  - [x] Приёмка
- PR 2: страницы документации строятся без History
  - [x] Задача 2: Манифесты без секции history
  - [x] Задача 3: Плагин не рисует History
  - [x] Приёмка
- PR 3: репозиторий не хранит и не проверяет журнал изменений
  - [x] Задача 4: Проверка без журнала и --base
  - [ ] Задача 5: Схемы IDE без журнала
  - [ ] Задача 6: Набор 0.16 без журналов и schemaFormat
  - [ ] Задача 7: Правила проекта без журнала
  - [ ] Приёмка
- PR 4: README сущностей не ссылаются на журнал
  - [ ] Задача 8: README сущностей без строки changelog.json
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Удалить вручную элемент `historyRow` из файла Figma библиотеки: его больше ничто не использует.
- Ручная проверка плагином — раздел «После завершения».

## PR 1: повторный импорт не переносит переименованные variant
**Объём:** `figma-plugin/src/components.ts` — убрать перенос; `docs/project/figma/update.md`, `docs/project/architecture/bundle.md`, `docs/project/contracts/release.md` — правила; ≈ 4 файла

### Задача 1: Импорт без переноса переименований
- Изменить: `figma-plugin/src/components.ts:31`–`:34`, `:111`, `:113`, `:119`–`:130`, `:192`, `:246`–`:257` — Figma-компонент без переименований
- Изменить: `docs/project/figma/update.md:3`–`:22`, `:31`–`:40` — правила без раздела
- Изменить: `docs/project/architecture/bundle.md:141`–`:142` — без пункта о переименованиях
- Изменить: `docs/project/contracts/release.md:161`–`:162` — без ссылки на удалённый раздел

Тест: не применим — у плагина нет тестов (`figma-plugin/package.json`: `build`, `watch`, `typecheck`); проверка — `typecheck` и `build`. Рефакторинг с удалением поведения: тип `Target` без поля `renames` ловит каждое оставшееся использование при `typecheck`.

- [x] 1. `figma-plugin/src/components.ts`: удалить строки `:31`–`:32` (комментарий и `type Rename`), строку `:33`–`:34` заменить на:
  ```ts
  /** Figma-компонент: идентификатор (docs/project/figma/update.md, «Идентификация объектов»), имя, контракт и variant. */
  export type Target = { id: Id; name: string; contract: string; variants: Variant[] };
  ```
  Строки `:111` и `:113` — без `renames`:
  ```ts
      result.push({ id, name: contract.name, contract: contract.name, variants: this.variants(id, contract.name, samples) });
      if (project.iconSample !== undefined) {
        result.push({ id: `${id}#icon`, name: "text/icon", contract: contract.name, variants: this.variants(id, "text/icon", [[[], project.iconSample]]) });
      }
  ```
  Удалить метод `renames` целиком (`:119`–`:130`: докстринг «Записи `renamed` журнала…», тело до закрывающей `}` и пустую строку после), строку `this.rename(old, target);` (`:192`) и метод `rename` целиком (`:246`–`:257`: докстринг «Переименовывает variant по записям `renamed`…», тело и пустую строку после).
- [x] 2. `docs/project/figma/update.md`, правило 3 — в конец, после «…с прежним видом и переопределениями.», добавить предложение:
  ```markdown
     с прежним видом и переопределениями. Переименованное значение variant — тоже удаление прежнего variant и
     добавление нового: экземпляры прежнего дизайнер переключает вручную.
  ```
  Правило 6 — убрать последнее предложение:
  ```markdown
     плагин не видит: удаление variant — несовместимое изменение контракта.
  ```
  (было: «…несовместимое изменение контракта. Что ставить вместо удалённого variant,\n   дизайнеру говорит `description` записи `removed` журнала изменений.»). Раздел `## Переименование значения variant` (`:31`–`:39`) с пустой строкой после — удалить целиком.
- [x] 3. `docs/project/architecture/bundle.md`, раздел «Журналы изменений»: удалить пункт 3 (`:141`–`:142`, «Плагин берёт из журнала переименования…»). `docs/project/contracts/release.md:161`–`:162`, правило 5 «Переименование» — без ссылки на удалённый раздел (весь раздел журнала уходит в задаче 7):
  ```markdown
  5. **Переименование** записывается одной записью `renamed`, а не парой `removed` и `added`.
  ```
  (было: «…а не парой `removed` и `added`: по ней плагин Figma\n   переименовывает узел на месте и сохраняет связь экземпляров с компонентом ([Переименование значения variant](../figma/update.md#переименование-значения-variant)).»).
- [x] 4. Запустить `git grep -n 'переименование-значения-variant\|renames\|Rename\b' -- docs figma-plugin/src` — пусто.
- [x] 5. Запустить `npm --prefix figma-plugin run typecheck` — выход 0, без `error TS`; затем `npm --prefix figma-plugin run build` — выход 0.
- [x] 6. Коммит — «Импорт без переноса переименованных variant».

### Приёмка
- [x] Запустить `npm --prefix figma-plugin run typecheck` — выход 0
- [x] Запустить `npm --prefix figma-plugin run build` — выход 0
- [x] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] Что даёт этот PR — проверено: в `components.ts` нет чтения `changelogs`
- [x] Крайние случаи обработаны: `Component → Component Set` (`:187`–`:191`) не тронут

## PR 2: страницы документации строятся без History
**Объём:** `tools/validate.py`, 11 `docs.json`, `figma-plugin/src/checklist.ts`, `figma-plugin/src/documentation.ts`, `docs/project/figma/manifest.md`, `docs/project/figma/documentation.md`; `historyRow.json` — удаляется; ≈ 16 файлов

### Задача 2: Манифесты без секции history
- Изменить: `tools/validate.py:1405`–`:1416`, `:1574`–`:1585` — правило секций
- Изменить: 11 `contracts/*/*/docs.json` — без секции `history`
- Изменить: `figma-plugin/src/checklist.ts:13`–`:17` — обязательные секции
- Изменить: `docs/project/figma/manifest.md` — формат манифеста

Изменение поведения проверки: тест — прогон `validate.py` по репозиторию (тестов Python в проекте нет).

- [x] 1. «Падающий тест» — данные по новому правилу: в каждом из 11 `docs.json` удалить последнюю секцию и запятую перед ней — было:
  ```json
      {
        "id": "platformSupport",
        "type": "platformSupport",
        "title": "Platform Support"
      },
      {
        "id": "history",
        "type": "history",
        "title": "History"
      }
    ]
  ```
  стало:
  ```json
      {
        "id": "platformSupport",
        "type": "platformSupport",
        "title": "Platform Support"
      }
    ]
  ```
  Файлы: `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/docs.json`, `contracts/core/{appearance,component,layout,padding}/docs.json`.
- [x] 2. Запустить `python3 tools/validate.py` — падает на старом правиле: 11 строк `docs.json: секция history обязательна, одна и последняя` и `секция platformSupport обязательна, одна и стоит перед history`.
- [x] 3. `tools/validate.py`: из `MANIFEST_SECTIONS` (`:1405`–`:1414`) удалить строку `"history",`; `COMPONENT_SECTIONS` (`:1416`):
  ```python
  COMPONENT_SECTIONS = {"overview", "properties", "variants", "usage", "platformSupport"}
  ```
  Проверку порядка (`:1574`–`:1585`) заменить на одну:
  ```python
          kinds = [s.get("type") for s in data["sections"] if isinstance(s, dict)]
          if kinds.count("platformSupport") != 1 or kinds[-1] != "platformSupport":
              error(
                  path,
                  "секция platformSupport обязательна, одна и последняя "
                  "(docs/project/figma/manifest.md, «Секции по видам сущностей»)",
              )
  ```
- [x] 4. `figma-plugin/src/checklist.ts:13`–`:17`:
  ```ts
  const REQUIRED: Record<Exclude<ChecklistScope, "foundation">, string[]> = {
    component: ["overview", "properties", "variants", "usage", "platformSupport"],
    container: ["overview", "properties", "variants", "usage", "platformSupport"],
    core: ["overview", "properties", "usage", "platformSupport"],
  };
  ```
- [x] 5. `docs/project/figma/manifest.md`:
  - пример «Структура» (`:25`–`:26`): строка `{ "id": "platformSupport", "type": "platformSupport", "title": "Platform Support" }` — без запятой в конце, строку `history` удалить;
  - «Источники текстов» (`:74`–`:75`): в строке «Выпуски по платформам» убрать `, [Журнал изменений](../contracts/release.md#журнал-изменений)`; строку «Изменения API» удалить;
  - «Секции по видам сущностей», таблица: `| Overview, Usage, History | да | да | да, без манифеста |` → `| Overview, Usage | да | да | да, без манифеста |`;
  - пункт 4: «`properties`, `usage`, `platformSupport` и\n   `history` не содержат примеров: их содержание берётся из контракта, README и журнала изменений» → «`properties`, `usage` и `platformSupport`\n   не содержат примеров: их содержание берётся из контракта и README»;
  - пункт 6: «`properties`, `usage`, `platformSupport` и `history`.» → «`properties`, `usage` и `platformSupport`.»;
  - пункт 9 (**History**) удалить; пункт 10 стал 9-м, его конец:
    ```markdown
    9. **Platform Support** — выпуски сущности по платформам из итоговых статусов `releaseVersions` контрактов каталога:
       по каждой платформе — статус и версия контракта, ниже — уровни, с которых начинается более поздняя версия
       ([Страницы core](documentation.md#страницы-core)). У компонентов и core секция обязательна, одна и последняя:
       страницы следуют общему шаблону. У foundation-сущностей её нет: сводка по десяткам токенов почти ничего не даёт.
    ```
  - «Именование», пункт 2: убрать `, `history`` из перечня типов.
- [x] 6. Запустить `python3 tools/validate.py` — «Ошибок нет».
- [x] 7. Проверка правила: вернуть секцию `history` в `contracts/components/badge/docs.json` (Edit), запустить `python3 tools/validate.py` — две ошибки `contracts/components/badge/docs.json`: последняя секция — тип не из `COMPONENT_SECTIONS` (`validate.py:1493`) и «секция platformSupport обязательна, одна и последняя»; убрать секцию обратно (Edit), `git diff --stat contracts/components/badge/docs.json` — как после шага 1.
- [x] 8. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `npm --prefix figma-plugin run typecheck` — выход 0.
- [x] 9. Коммит — «Манифесты без секции history».

### Задача 3: Плагин не рисует History
- Изменить: `figma-plugin/src/documentation.ts:2`, `:16`, `:145`, `:168`–`:169`, `:283`–`:292`, `:301`, `:316`
- Удалить: `figma/documentation/elements/historyRow.json`
- Изменить: `docs/project/figma/documentation.md:54`–`:59`, `:106`, `:121`, `:203`–`:204`, `:260`

Тест: не применим — тестов плагина нет; проверка — `typecheck`, `build`, `validate.py` (элементы документации).

- [x] 1. `figma-plugin/src/documentation.ts`:
  - `:2` — убрать `ChangelogEntry, ` из импорта:
    ```ts
    import type { Bundle, Contract, Element, Id, ManifestExample, ManifestSection, Source } from "./bundle";
    ```
  - `:16` — удалить строку `const KINDS: …`;
  - `:145` — докстринг: `/** Страница core или компонента по манифесту: Overview, Properties, примеры, Usage, Platform Support (docs/project/figma/documentation.md, «Страницы core», «Страницы компонентов»). */`;
  - `:168`–`:169` — удалить `case "history":` и `return [this.history(id, title)];`;
  - `:283`–`:292` — удалить метод `history` с докстрингом и пустую строку после;
  - `:301` — докстринг: `/** Страница foundation по правилу: Overview, Values, Usage (docs/project/figma/documentation.md, «Страницы foundation»). */`;
  - `:316` — удалить строку `this.history(id, "History"),`.
  Функция `inline` (`:44`) остаётся: её вызывают `:137`, `:138`, `:456`.
- [x] 2. Удалить `figma/documentation/elements/historyRow.json` (`git rm`).
- [x] 3. `docs/project/figma/documentation.md`:
  - «Страницы foundation», пункт 4 (**History**, `:54`–`:59`) — удалить целиком;
  - «Страницы core» и «Страницы компонентов» — удалить строку `6. **History** — как у foundation ([Страницы foundation](#страницы-foundation)); в манифесте — последней секцией.` (`:106`, `:121`);
  - перечень секций (`:203`–`:204`): строка Platform Support → `| Platform Support | Выпуски по платформам из `releaseVersions`; на страницах компонентов и core, последней. |`; строку History удалить;
  - таблица элементов (`:260`): строку `historyRow` удалить.
- [x] 4. Запустить `git grep -n 'history\|History' -- figma-plugin/src docs/project/figma figma tools` — пусто.
- [x] 5. Запустить `npm --prefix figma-plugin run typecheck` — выход 0; `npm --prefix figma-plugin run build` — выход 0; `python3 tools/validate.py` — «Ошибок нет».
- [x] 6. Коммит — «Плагин не рисует History».

### Приёмка
- [x] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — выход 0
- [x] Запустить `npm --prefix figma-plugin run build` — выход 0
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Что даёт этот PR — проверено: в `build/bundle.json` у `manifests` нет секций `history`
- [x] Крайние случаи обработаны: манифест с `history` отвергается (задача 2, шаг 7)

## PR 3: репозиторий не хранит и не проверяет журнал изменений
**Объём:** `tools/validate.py`, `tools/contracts.py`, `tools/idea.py`, `tools/bundle.py`, `.idea/jsonSchemas.xml`, `spec-versions.json`, `.github/workflows/check.yml`, `figma-plugin/src/{bundle,ui,documentation}.ts`, документация (`release.md`, `files.md`, `contracts/README.md`, `bundle.md`, `architecture/README.md`, `docs/project/README.md`, `presets.md`, `documentation.md`); удаляются 20 `changelog.json` и `schemas/changelog.schema.json`; ≈ 18 файлов

### Задача 4: Проверка без журнала и --base
- Изменить: `tools/validate.py:4`–`:5`, `:14`, `:62`, `:132`–`:134`, `:144`–`:145`, `:1591`–`:1715`, `:1718`–`:1783`
- Изменить: `tools/contracts.py:30`
- Удалить: 20 `contracts/*/*/changelog.json`
- Изменить: `.github/workflows/check.yml:25`–`:32`, `docs/project/README.md:30`, `docs/project/architecture/README.md:28`

Удаление проверки: тест — прогон `validate.py` и отказ на `--base`. Падающего шага нет — поведение удаляется, тестов Python в проекте нет.

- [x] 1. Набор до правок для сравнения в задаче 6: запустить `python3 tools/bundle.py --out build/bundle-before.json` — «Набор собран» (`build/` вне git).
- [x] 2. `tools/validate.py`:
  - докстринг модуля (`:2`–`:7`):
    ```python
    """Проверка контрактов, файлов значений и данных Figma.

    Запуск: python3 tools/validate.py
    Выход 1, если найдены ошибки. Зависимости: pip install -r tools/requirements.txt.
    """  # noqa: EXE001
    ```
  - удалить `import subprocess` (`:14`), строку `CHANGELOG_SCHEMA = …` (`:62`), комментарий и `NOT_API` (`:132`–`:134`), функцию `git` (`:144`–`:145`) с пустыми строками после;
  - удалить блок от `# Журнал изменений (docs/project/contracts/release.md, «Журнал изменений»).` (`:1591`) до конца `check_changelog_entries` (`:1715`): `changelog_targets`, `covers`, `states`, `check_changelogs`, `api`, `check_changelog_entries`;
  - в `main` начало:
    ```python
    def main():  # noqa: ANN201, C901, D103, PLR0912, PLR0915
        argparse.ArgumentParser(description=__doc__.splitlines()[0]).parse_args()

        contracts, values, figma, elements, manifests, presets, referenced = [], {}, {}, {}, {}, {}, set()
    ```
    удалить ветку `elif service and path.name == "changelog.json":` с двумя строками под ней, вызов `check_changelogs(registry, changelogs)` и блок `if args.base: check_changelog_entries(args.base)` с пустой строкой перед ним.
- [x] 3. `tools/contracts.py:30`:
  ```python
  SERVICE_FILES = {"README.md", "figma.json", "docs.json", PREVIEW}
  ```
- [x] 4. Удалить журналы: `git rm contracts/*/*/changelog.json` — 20 файлов (`rm 'contracts/…/changelog.json'` ×20).
- [x] 5. `.github/workflows/check.yml`, весь блок `:25`–`:32` — от комментария «# Журналы изменений в PR…» до строки `fi` включительно — заменить на:
  ```yaml
        - name: Контракты и значения
          run: python3 tools/validate.py
  ```
  `fetch-depth: 0` (`:18`) не трогаем: правка вне объёма, а `tools/bundle.py` берёт из git метку источника набора.
  `docs/project/README.md:30`: `python3 tools/validate.py --base origin/dev` → `python3 tools/validate.py`. `docs/project/architecture/README.md:28`: `| `tools/validate.py` | проверяет репозиторий |`.
- [x] 6. Запустить `python3 tools/validate.py` — «Ошибок нет»; `python3 tools/validate.py --base origin/dev` — выход 2, `error: unrecognized arguments: --base origin/dev`.
- [x] 7. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`. `RUF100` назовёт ненужные коды `noqa` (например, у `main` — `C901`, `PLR0912`, `PLR0915`, если порог больше не превышен) — убрать из комментария ровно названные коды и запустить `ruff check` снова.
- [x] 8. Коммит — «Проверка без журнала изменений и --base».

### Задача 5: Схемы IDE без журнала
- Изменить: `tools/idea.py:3`–`:4`, `:44`, `:54`
- Изменить: `.idea/jsonSchemas.xml` — порождён `tools/sync.py`
- Удалить: `schemas/changelog.schema.json`
- Изменить: `docs/project/architecture/README.md:14`

Тест: не применим — порождённый файл; проверка — `check_idea` в `validate.py` сверяет `.idea/jsonSchemas.xml` с `idea.py`.

- [ ] 1. `tools/idea.py`: докстринг модуля (`:3`–`:4`):
  ```python
  Маски IntelliJ не умеют исключать файлы, поэтому контракты перечисляются поимённо, а файлы значений — маской,
  описания пресетов — каталогом, чеклист — файлом.
  ```
  докстринг `json_schemas` (`:44`): `"""Текст .idea/jsonSchemas.xml: контракты — по файлу, файлы значений — по маске, пресеты — по каталогу."""`; прежний `# noqa: E501` на `:44` снять, если `ruff check` (`RUF100`) назовёт его лишним; новый `noqa` не добавлять (PY-LINT-7) — строка не длиннее 120 (PY-FMT-1); удалить строку `+ entry("Журнал изменений", …)` (`:54`).
- [ ] 2. Запустить `python3 tools/sync.py`; `git status --short` — изменён только `.idea/jsonSchemas.xml` (минус `<entry key="Журнал изменений">` целиком).
- [ ] 3. Удалить `schemas/changelog.schema.json` (`git rm`). `docs/project/architecture/README.md:14`: `| `schemas/` | JSON-схемы контрактов, значений и пресетов | — |`.
- [ ] 4. Запустить `python3 tools/validate.py` — «Ошибок нет»; `ruff format --check`, `ruff check` — успех.
- [ ] 5. Коммит — «Схемы IDE без журнала».

### Задача 6: Набор 0.16 без журналов и schemaFormat
- Изменить: `tools/bundle.py:88`–`:94`, `:277`, `:303`
- Изменить: `spec-versions.json`
- Изменить: `figma-plugin/src/bundle.ts:3`–`:4`, `:63`–`:64`, `:95`–`:104`, `:126`
- Изменить: `figma-plugin/src/ui.ts:17`
- Изменить: `docs/project/architecture/bundle.md:5`, `:25`, `:47`, `:67`, `:136`–`:140`, `:182`–`:183`

Изменение формата набора: тест — сравнение с набором до PR 3 и отказ плагина на неверной версии (`bundle.ts:153`, не меняется). Падающего шага нет — раздел набора удаляется, тестов в проекте нет.

- [ ] 1. `tools/bundle.py`: удалить функцию `collect_changelogs` (`:88`–`:94`) с двумя пустыми строками после; строку `"changelogs": collect_changelogs(),` (`:277`); строку `"changelogs",` в перечне счётчиков (`:303`).
- [ ] 2. `spec-versions.json`:
  ```json
  {
    "bundleFormat": "0.16"
  }
  ```
- [ ] 3. `figma-plugin/src/bundle.ts`: `export const SUPPORTED_FORMAT = "0.16";`; удалить поле `changelogs` с докстрингом (`:63`–`:64`), типы `ChangelogEntry` и `Changelog` с докстрингом и пустыми строками (`:95`–`:104`); `SECTIONS`:
  ```ts
  const SECTIONS = ["contracts", "values", "figma", "samples", "screens", "presets", "icons", "texts", "documentation", "manifests", "checklist"] as const;
  ```
  `figma-plugin/src/ui.ts:17` — удалить строку `changelogs: "Журналы изменений",`.
- [ ] 4. `docs/project/architecture/bundle.md`:
  - `:4`–`:5`: «…элементы оформления,\nманифесты документации и журналы изменений.» → «…элементы оформления,\nманифесты документации и пункты чеклиста.»;
  - `:25`: `  "specVersions": { "bundleFormat": "0.16" },`; строку `"changelogs": …` (`:47`) удалить;
  - таблица полей: строку `changelogs` (`:67`) удалить;
  - раздел `### Журналы изменений` (`:136`–`:140`) с пустой строкой после — удалить;
  - «Совместимость»: пункт 3 (`schemaFormat` плагин только показывает в сводке) удалить, пункт 4 стал 3-м.
- [ ] 5. Запустить `python3 tools/bundle.py` — «Набор собран: build/bundle.json (…, manifests: N)» без `changelogs`.
- [ ] 6. Сравнить с набором до PR 3: `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in sys.argv[1:]); [d.pop(k,None) for d in (a,b) for k in ('changelogs','specVersions','source')]; sys.exit(a!=b)" build/bundle-before.json build/bundle.json` — выход 0.
- [ ] 7. Запустить `npm --prefix figma-plugin run typecheck` — выход 0 (`Summary.counts` и `COUNTS` согласованы); `npm --prefix figma-plugin run build` — выход 0; `ruff format --check`, `ruff check` — успех.
- [ ] 8. Коммит — «Набор 0.16 без журналов и schemaFormat».

### Задача 7: Правила проекта без журнала
- Изменить: `docs/project/contracts/release.md:3`, `:87`–конец
- Изменить: `docs/project/contracts/files.md:16`, `:26`, `:61`
- Изменить: `docs/project/contracts/README.md:14`
- Изменить: `docs/project/figma/presets.md:12`, `:164`–`:165`
- Изменить: `docs/project/figma/documentation.md:84`–`:88`, `:94`–`:95`
- Изменить: `figma-plugin/src/documentation.ts:251`–`:252`

Тест: не применим — документация и комментарий; проверка — поиск ссылок на удалённые разделы.

- [ ] 1. `docs/project/contracts/release.md`: `:3` — «Статусы платформ и версия формата набора.»; от `## Версии форматов` (`:87`) до конца файла заменить на:
  ````markdown
  ## Версия формата набора

  В корне репозитория файл `spec-versions.json` хранит версию формата набора плагина
  ([Совместимость](../architecture/bundle.md#совместимость)):

  ```json
  {
    "bundleFormat": "0.16"
  }
  ```

  1. Других версий форматов нет: заводить версию для файлов репозитория или отдельного документа запрещено.
  2. Отдельные файлы версию формата не указывают.
  3. Версия повышается вручную: забытое повышение проверка не ловит.
  ````
- [ ] 2. `docs/project/contracts/files.md`: удалить строки `      changelog.json` в дереве (`:16`, `:26`) и строку таблицы `changelog.json` (`:61`). `docs/project/contracts/README.md:14`: `| — | [release.md](release.md) | статусы платформ, версия формата набора |`.
- [ ] 3. `docs/project/figma/presets.md:12`: «…своего контракта, README и журнала у пресета нет.» → «…своего контракта и README у пресета нет.»; `:164`–`:165`:
  ```markdown
     - Переименование значения оси или пресета — удаление и создание: экземпляры переименованного отвязываются от
       обновлений.
  ```
- [ ] 4. `docs/project/figma/documentation.md`, «Страницы core», пункт 5: `:86` — «контракта и уровней, к которым ведут пути `target` журнала ([Журнал изменений](../contracts/release.md#журнал-изменений)): свойств,» → «контракта и его уровней: свойств,»; строку «Цели» (`:94`–`:95`):
  ```markdown
     - Цели — пути уровней через запятую: имена через точку от публичного контракта — свойство, вариант `oneOf` после
       разворачивания ([Композиция типов](../contracts/format.md#композиция-типов)) или значение `enum`; путь идёт по
       ссылкам на контракты того же каталога: `truncation`, `truncation.start`. У контракта — его имя; у невыпущенного
       контракта — «не выпущено».
  ```
- [ ] 5. `figma-plugin/src/documentation.ts:251`–`:252`:
  ```ts
    /** Уровни контракта с путями через точку: свойства, варианты `oneOf` и значения по ссылкам внутри каталога
     *  (docs/project/figma/documentation.md, «Страницы core»); статусы — итоговые, `parent` — итоговые статусы родителя. */
  ```
- [ ] 6. Запустить `git grep -nE 'журнал-изменений|версии-форматов|Журнал изменений|schemaFormat' -- docs figma-plugin/src tools .github` — пусто.
- [ ] 7. Запустить `npm --prefix figma-plugin run typecheck` — выход 0.
- [ ] 8. Коммит — «Правила проекта без журнала изменений».

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] Запустить `python3 tools/bundle.py` — «Набор собран»
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — выход 0
- [ ] Запустить `npm --prefix figma-plugin run build` — выход 0
- [ ] Запустить `ruff format --check` — `N files already formatted`
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `! git ls-files | grep -qE 'changelog\.json$|changelog\.schema\.json$'` — выход 0
- [ ] Что даёт этот PR — проверено: `specVersions` в `build/bundle.json` — `{"bundleFormat": "0.16"}`, раздела `changelogs` нет
- [ ] Крайние случаи обработаны: `validate.py --base …` отвергается (задача 4, шаг 6); набор совпадает с прежним вне `changelogs`, `specVersions`, `source` (задача 6, шаг 6)
- [ ] Документация: `bundle.md`, `release.md`, `files.md`, `documentation.md`, `presets.md` — обновлены задачами 6–7

## PR 4: README сущностей не ссылаются на журнал
**Объём:** 20 `contracts/*/*/README.md` — строка таблицы; ≈ 20 файлов

### Задача 8: README сущностей без строки changelog.json
- Изменить: `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/README.md`, `contracts/core/{appearance,component,event,layout,padding}/README.md`, `contracts/foundation/{borderWidth,colorRole,cornerRadius,elevation,icon,size,spacing,typographyRole}/README.md` — таблица файлов сущности

Тест: не применим — текст README; проверка — поиск `changelog` (шаг 2); `validate.py` сверяет только заголовки разделов README (`validate.py:281`–`:289`) и ловит лишь повреждение их структуры.

- [ ] 1. В каждом из 20 README удалить строку таблицы, начинающуюся с `| `changelog.json``, — например `contracts/components/badge/README.md:27`:
  ```markdown
  | `changelog.json`                | Журнал изменений API.                                            |
  ```
  Остальные строки таблицы не трогать: ширина столбцов задана ими.
- [ ] 2. Запустить `git grep -n 'changelog' -- contracts` — пусто.
- [ ] 3. Запустить `python3 tools/validate.py` — «Ошибок нет».
- [ ] 4. Коммит — «README сущностей без журнала изменений».

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — «Ошибок нет»
- [ ] Запустить `python3 tools/bundle.py` — «Набор собран»
- [ ] Запустить `npm --prefix figma-plugin run build` — выход 0
- [ ] Запустить `! git grep -qE 'changelog|schemaFormat|historyRow|"history"|renamed' -- . ':!plans'` — выход 0
- [ ] Что даёт этот PR — проверено: в README сущностей нет строки `changelog.json`
- [ ] Крайние случаи обработаны: таблицы README выровнены (строки той же ширины)
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам; ручные — в «После завершения»

## Открыто
- Нет.
<!-- Дошёл до этого места — остановись и спроси. -->

## После завершения
- Ручная проверка: собрать плагин (`npm --prefix figma-plugin run build`), открыть набор `build/bundle.json` в Figma — сводка показывает одну версию `bundleFormat 0.16`, строки «Журналы изменений» нет; построить документацию — страницы `Text` и `Spacing` без History; повторно импортировать компоненты — в отчёте нет «variant … переименован».
- Удалить вручную элемент `historyRow` из файла Figma библиотеки.
