# Компонент в плагине — отрисовщик и строка реестра

**Цель:** убрать из плагина ручные списки `TEXT_PROPERTY` и `FRAMES`: text-свойство слоя `text` объявляет отрисовщик, список компонентов-фреймов приходит в наборе из `tools/registry/contracts.py`.
**Архитектура:** `ComponentRenderer.textProperty` — поле отрисовщика, `render/index.ts` собирает из реестра `TEXT_PROPERTY` рядом с `RENDERED`. `collect()` кладёт `FRAMES` в набор полем `frames`; чеклист и обход берут фреймы из `bundle.frames`, поле `ComponentRenderer.frame` удаляется. Валидатор получает обратное правило: у компонента-фрейма `figma.json` — ошибка.
**Стек:** Python 3 (`tools/`, pytest, ruff), TypeScript плагина Figma (tsc, node --test, oxfmt, oxlint, esbuild).

---

## Ограничения
- Не трогать: `docs/project/architecture/figma-plugin.md` — одно поле отрисовщика, путь данных прежний (журнал груминга, «Проектные решения»).
- Не трогать: сообщения плагина о фреймах — меняется только источник списка (журнал груминга, «`FRAMES`, ошибки»).
- Не трогать: `SECTIONS` в `figma-plugin/src/bundle.ts` — раздел попал бы в сводку окна со счётчиком; старый набор без `frames` не откроется по `bundleFormat` (резюме плана, 2026-12-28).
- Не трогать: `tools/bundling/dangling.py` — опечатку в `FRAMES` ловит валидатор «нет figma.json» (резюме плана, 2026-12-28).
- Автотестов TypeScript нет: `checklist.ts` импортирует `components.ts`, `LibraryTokens` обращается к `figma.root`, предупреждение — рядом с Figma API (TS-TEST-2); проверка — в Figma.

## Обзор
- Что реализуется: поле `textProperty` у отрисовщика и таблица `TEXT_PROPERTY` из реестра; раздел набора `frames` из `FRAMES` Python; `scope()` чеклиста и `wantsInstance` по `bundle.frames`; предупреждение о слое `text` без text-свойства; ошибка валидатора о `figma.json` у компонента-фрейма; сокращённый `new-component.md`.
- Какую проблему решает, что даёт: новый компонент больше не правит ручные списки плагина; забытое видно в отчёте плагина или в `validate.py`, а не только в чеклисте.
- Как встраивается: Python — `tools/bundling/collect.py`, `tools/validation/check_figma.py`; плагин — реестр `render/index.ts`, `LibraryTokens`, `checklist.ts`, `components.ts`.
- Критерии цели:
  - новый компонент в плагине — файл отрисовщика и строка реестра; компонент-фрейм — ещё строка `FRAMES` в `tools/registry/contracts.py`;
  - в наборе есть `frames` — отсортированный `FRAMES`, `bundleFormat` повышен;
  - контракт из `FRAMES` с `figma.json` — ошибка `validate.py`;
  - слой `text` образца без `textProperty` у отрисовщика — предупреждение в отчёте плагина, по одному на Figma-компонент;
  - в Figma: Component Set `Text` и `text/icon` — слой `slot = text` привязан к text-свойству `content`; чеклист Container и Pressable сокращённый, Text и Image — полный; образцы и пресеты с Container и Pressable — телом без «нет Figma-компонента».

## Контекст
- Задействованные файлы:
  - `figma-plugin/src/components.ts:23,343-346` — `TEXT_PROPERTY` и его единственное использование в `properties()`; `properties()` — 49 строк кода из 50 (TS-LINT-4)
  - `figma-plugin/src/render/index.ts:12,15` — `REGISTRY`, `RENDERED`
  - `figma-plugin/src/render/drawing/component.ts:46-47` — `ComponentRenderer.frame`
  - `figma-plugin/src/render/drawing/node.ts:34-36` — `wantsInstance` по `renderer.frame`
  - `figma-plugin/src/render/drawing/library.ts` — `LibraryTokens`, `this.bundle` из `Tokens`
  - `figma-plugin/src/checklist.ts:9-11,46-51,296-299` — `FRAMES`, `scope()`, `view()`
  - `figma-plugin/src/documentation.ts:155,580,605` — вызовы `scope(id)`
  - `figma-plugin/src/bundle.ts:49-71` — тип `Bundle`
  - `tools/registry/contracts.py:47-49` — `FRAMES` Python
  - `tools/validation/check_figma.py:119-155` — `check_figma_components`, `_needs_figma`
  - `tools/bundling/collect.py:26-52` — `collect()`
- Паттерны: `RENDERED` из `REGISTRY` (`render/index.ts:15`); раздел набора — строка `collect()` + `bundle.md` + тип `Bundle` + `bundleFormat` (`bundle.md`, «Совместимость», п. 3); проверка валидатора — сообщение со ссылкой на раздел документа (`WHERE_*` в `check_figma.py`).
- Зависимости: `tools/bundling/` импортирует `registry/` — зависимость вниз (`architecture/README.md`, «Правила»).

## Структура файлов
- Изменить: `tools/bundling/collect.py:6-17,43` — раздел `frames`
- Изменить: `tests/test_collect.py` — `frames` в наборе
- Изменить: `spec-versions.json` — `bundleFormat` 0.19 → 0.20
- Изменить: `docs/project/architecture/bundle.md` — `frames` в «Структуре», подраздел «Компоненты-фреймы»
- Изменить: `figma-plugin/src/bundle.ts:56` — поле `Bundle.frames`
- Изменить: `tools/validation/check_figma.py:47,119-140` — ошибка о `figma.json` у компонента-фрейма
- Изменить: `tests/test_check_figma.py` — фрейм с `figma.json` и без
- Изменить: `.coveragerc` — `fail_under` после замера, если вырос
- Изменить: `figma-plugin/src/render/drawing/library.ts` — `frame(id)` по `bundle.frames`
- Изменить: `figma-plugin/src/render/drawing/node.ts:35` — `wantsInstance` по `tokens.frame`
- Изменить: `figma-plugin/src/render/drawing/component.ts:46-47` — `frame` удаляется, `textProperty` добавляется
- Изменить: `figma-plugin/src/render/components/container.ts:144`, `pressable.ts:26` — `frame: true` удаляется
- Изменить: `figma-plugin/src/checklist.ts:9-11,46-47,296-299` — `scope(id, bundle)`
- Изменить: `figma-plugin/src/documentation.ts:155,580,605` — `scope(id, this.bundle)`
- Изменить: `figma-plugin/src/render/components/text.ts:122` — `textProperty: "content"`
- Изменить: `figma-plugin/src/render/index.ts` — `TEXT_PROPERTY` из реестра
- Изменить: `figma-plugin/src/components.ts:8,19-23,60-66,322-367` — импорт `TEXT_PROPERTY`, `bindText`, предупреждение
- Изменить: `docs/project/contracts/new-component.md` — строки `TEXT_PROPERTY`, `checklist.ts` `FRAMES`, `frame: true` удаляются

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — вариант А для обоих пунктов: `textProperty` — поле отрисовщика (слой `text` создаёт отрисовщик, имя его свойства объявляется там же); `FRAMES` — из `contracts.py` через набор (один список, который уже читает валидатор).
- Решения:
  - `ComponentRenderer.frame` удаляется, фрейм — `LibraryTokens.frame(id)` по `bundle.frames` — иначе третья копия списка, расхождение ничем не ловится («да» пользователя, журнал груминга).
  - Привязка слоя `text` — функция модуля `bindText` в `components.ts`: в `properties()` 49 строк кода из 50 (TS-LINT-4), предупреждение не влезает.
  - Предупреждение — один раз на Figma-компонент после обхода variant: флаг `unbound`.
  - Обратное правило валидатора — до `_needs_figma`: фрейм из него как раз исключён.
- Как вписывается в систему: путь данных прежний — `contracts.py` → `collect()` → набор → плагин; реестр отрисовщиков — единственный список компонентов плагина.
- Обратная совместимость: не нужна — набор старого формата плагин не открывает (`bundleFormat` 0.20), набор всегда собирается из репозитория.
- Отклонено:
  - `TEXT_PROPERTY` из `figma.json` и контракта — у Badge `text` — значение variant с образцами (`mapping.md`, правило 13), у компонента с несколькими `string` неясно, какое на слое `text`; вернуло бы ручное исключение.
  - `FRAMES` как «нет `figma.json` — фрейм» — неверно для компонента `willNotBeReleased` для Figma (`_hidden`); два источника с разной логикой.
  - `FRAMES` из реестра отрисовщиков — компонент-фрейм — факт отображения, не отрисовки; ScrollList вне реестра до #461.

## Технические детали
- Структуры данных и изменения: набор — `"frames": Id[]`, по алфавиту; `Bundle.frames: Id[]`; `ComponentRenderer.textProperty?: string`; `TEXT_PROPERTY: ReadonlyMap<string, string>` — имя компонента → text-свойство.
- Параметры и форматы: сообщение валидатора — `<путь figma.json>: компонент-фрейм без Figma-компонента: figma.json не нужен (docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»)`; предупреждение плагина — `<имя Figma-компонента>: слой text образца без text-свойства — нет textProperty в отрисовщике (docs/project/contracts/new-component.md)`.
- Поток обработки: `collect()` → `frames` → `LibraryTokens.frame` (обход: экземпляр или тело) и `scope(id, bundle)` (вид чеклиста); `REGISTRY` → `TEXT_PROPERTY` → `bindText` в `properties()` страницы Components.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: новый компонент в плагине — отрисовщик и строка реестра
  - [x] Задача 1: раздел набора `frames`
  - [x] Задача 2: ошибка валидатора о `figma.json` у компонента-фрейма
  - [ ] Задача 3: плагин берёт компоненты-фреймы из набора
  - [ ] Задача 4: text-свойство слоя `text` — из отрисовщика
  - [ ] Задача 5: `new-component.md` без ручных списков плагина
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- проверка в Figma по `docs/project/figma/check.md` в открытом PR — сценарий в «После завершения» ниже.

## PR 1: новый компонент в плагине — отрисовщик и строка реестра
**Объём:** `tools/bundling/collect.py`, `tools/validation/check_figma.py`, их тесты, `.coveragerc`, `spec-versions.json`, `docs/project/architecture/bundle.md`, `docs/project/contracts/new-component.md`, 11 файлов `figma-plugin/src/` — ручные списки плагина заменяются реестром и набором; ≈ 19 файлов

### Задача 1: раздел набора `frames`
- Изменить: `tools/bundling/collect.py:6-17,43` — `"frames": sorted(FRAMES)`
- Изменить: `tests/test_collect.py` — тест раздела
- Изменить: `spec-versions.json` — `bundleFormat` 0.20
- Изменить: `docs/project/architecture/bundle.md` — «Структура» и подраздел
- Изменить: `figma-plugin/src/bundle.ts:56` — `Bundle.frames`

- [x] 1. Падающий тест: `frames` — отсортированный список компонентов-фреймов. В `tests/test_collect.py` после `test_sections_copied_as_is`:
  ```python
  def test_frames_sorted() -> None:
      assert bundle()["frames"] == [
          "components/container/Container",
          "components/pressable/Pressable",
          "components/scrollList/ScrollList",
      ]
  ```
- [x] 2. Запустить `pytest tests/test_collect.py --no-cov` — падает: `KeyError: 'frames'` в `test_frames_sorted`
- [x] 3. Минимальный код. `tools/bundling/collect.py` — импорт:
  ```python
  from registry.contracts import (
      COLOR_ROLE,
      DEFAULT_THEME,
      DEMOS,
      FRAMES,
      ICON,
      ROOT,
      SCREENS,
      Contract,
      Registry,
      element_id,
      ref_id,
  )
  ```
  и строка после `"figma": _figma(repo),`:
  ```python
          "frames": sorted(FRAMES),
  ```
  `spec-versions.json`:
  ```json
  {
    "bundleFormat": "0.20"
  }
  ```
  `figma-plugin/src/bundle.ts` — после `figma: Record<Id, FigmaProject>;`:
  ```ts
      /** Компоненты, которые рисуются фреймом, без Figma-компонента (bundle.md, «Компоненты-фреймы»). */
      frames: Id[];
  ```
  `docs/project/architecture/bundle.md` — в блоке «Структура» после строки `"figma": …`:
  ```json
    "frames": ["components/container/Container", "components/pressable/Pressable", "components/scrollList/ScrollList"],
  ```
  строка таблицы после `figma`:
  ```markdown
  | `frames`        | Компоненты, которые рисуются фреймом, без Figma-компонента ([Компоненты-фреймы](#компоненты-фреймы)). |
  ```
  подраздел после «Отображение в Figma» (перед «Элементы оформления документации»):
  ```markdown
  ### Компоненты-фреймы

  1. Массив идентификаторов публичных контрактов компонентов, которые рисуются фреймом, без Figma-компонента и
     `figma.json` ([Контейнер, Pressable и ScrollList](../figma/mapping.md#контейнер-pressable-и-scrolllist)), по алфавиту.
  2. Источник — `FRAMES` в `tools/registry/contracts.py`: по нему же валидатор решает, нужен ли компоненту `figma.json`.
  3. Плагин рисует такие компоненты телом и строит для них сокращённый чеклист — значение `container` в `appliesTo`
     ([Данные чеклиста](../figma/checklist.md#данные-чеклиста)).
  ```
- [x] 4. Запустить `pytest tests/test_collect.py --no-cov` — `N passed`
- [x] 5. Запустить `ruff format` (после правки), затем проверки: `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — `Ошибок нет`; `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0
- [x] 6. Запустить `python3 tools/bundle.py` — код выхода 0; в `build/bundle.json` `frames` — `components/container/Container`, `components/pressable/Pressable`, `components/scrollList/ScrollList`, `specVersions.bundleFormat` — `0.20`
- [x] 7. Коммит — тест и код вместе: «Набор передаёт плагину компоненты-фреймы»

### Задача 2: ошибка валидатора о `figma.json` у компонента-фрейма
- Изменить: `tools/validation/check_figma.py:47,119-140` — обратное правило
- Изменить: `tests/test_check_figma.py` — фрейм с `figma.json` и без
- Изменить: `.coveragerc` — `fail_under`, если замер вырос

- [x] 1. Падающий тест. В `tests/test_check_figma.py` — константы после `HIDDEN = …`:
  ```python
  FRAME_FOLDER = Path("contracts/components/container")
  FRAME_FIGMA = FRAME_FOLDER / "figma.json"
  ```
  и тесты после `test_file_left_out_by_load_is_not_missing`:
  ```python
  def test_frame_with_file() -> None:
      main = contract(FRAME_FOLDER / "Container.json", type="object", extends="Base")
      repo = Repo(files=frozenset({FRAME_FIGMA}), registry=Registry([main]))

      assert [str(problem) for problem in check_figma_components(repo)] == [
          (
              f"{FRAME_FIGMA}: компонент-фрейм без Figma-компонента: figma.json не нужен "
              "(docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»)"
          )
      ]


  def test_frame_without_file() -> None:
      main = contract(FRAME_FOLDER / "Container.json", type="object", extends="Base")

      assert list(check_figma_components(Repo(registry=Registry([main])))) == []
  ```
- [x] 2. Запустить `pytest tests/test_check_figma.py --no-cov` — падает `test_frame_with_file`: `assert [] == ['contracts/components/container/figma.json: компонент-фрейм без Figma-компонента: …']`; `test_frame_without_file` проходит и на старом коде — страхует, что фрейм без файла не получил «нет figma.json»
- [x] 3. Минимальный код. `tools/validation/check_figma.py` — константа после `WHERE_OVERRIDES = …`:
  ```python
  WHERE_FRAMES = "(docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»)"
  ```
  начало `check_figma_components` до `own = …`:
  ```python
  def check_figma_components(repo: Repo) -> Iterator[Problem]:
      """Проверяет figma.json компонентов: наличие, образцы и переопределения свойств.

      Args:
          repo: Содержимое репозитория.

      Yields:
          Ошибки лишнего файла у компонента-фрейма, недостающего файла, образцов и переопределений.
      """
      for contract in repo.registry:
          path = _file(contract)
          if contract.id in FRAMES and path in repo.files:
              yield Problem(path, f"компонент-фрейм без Figma-компонента: {path.name} не нужен {WHERE_FRAMES}")
          if not _needs_figma(contract):
              continue
          if path not in repo.files:
              yield Problem(contract_path(contract), f"нет {path.name}: образец Figma-компонента {WHERE_COMPONENT}")
          if path not in repo.figma:
              continue
  ```
  (прежняя строка `path = _file(contract)` после `_needs_figma` удаляется; остальное тело без изменений)
- [x] 4. Запустить `pytest tests/test_check_figma.py --no-cov` — `N passed`
- [x] 5. Запустить `ruff format` (после правки), затем проверки: `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог пройден; строка `TOTAL` отчёта — процент покрытия: округлённый вниз больше 95 — поставить его в `fail_under` в `.coveragerc` (PY-TEST-2), иначе файл не трогать; `python3 tools/validate.py` — `Ошибок нет`
- [x] 6. Коммит — тест и код вместе: «Валидатор не пускает figma.json у компонента-фрейма»

### Задача 3: плагин берёт компоненты-фреймы из набора
- Изменить: `figma-plugin/src/render/drawing/library.ts` — `frame(id)`
- Изменить: `figma-plugin/src/render/drawing/node.ts:35` — `wantsInstance`
- Изменить: `figma-plugin/src/render/drawing/component.ts:46-47` — поле `frame` удаляется
- Изменить: `figma-plugin/src/render/components/container.ts:144`, `pressable.ts:26` — `frame: true` удаляется
- Изменить: `figma-plugin/src/checklist.ts:9-11,46-47,296-299` — `scope(id, bundle)`
- Изменить: `figma-plugin/src/documentation.ts:155,580,605` — вызовы `scope`

Тест: не применим — `LibraryTokens` обращается к `figma.root`, `checklist.ts` импортирует `components.ts` (TS-TEST-2); проверка — в Figma (Приёмка, «После завершения»).

- [ ] 1. Код. `figma-plugin/src/render/drawing/library.ts` — метод после `library(id)`:
  ```ts
      /**
       * Компонент рисуется фреймом, всегда телом: Figma-компонента у него нет
       * (docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»; список — `bundle.frames`).
       */
      frame(id: Id): boolean {
          return this.bundle.frames.includes(id);
      }
  ```
  `figma-plugin/src/render/drawing/node.ts:35`:
  ```ts
      return run.instances && !run.tokens.frame(node.contract) && node.old?.type !== "COMPONENT";
  ```
  `figma-plugin/src/render/drawing/component.ts` — удалить строки:
  ```ts
      /** Всегда тело: Figma-компонента у компонента нет (docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»). */
      readonly frame?: boolean;
  ```
  `container.ts` и `pressable.ts` — удалить строку `    frame: true,`.
  `figma-plugin/src/checklist.ts` — удалить строки 9-11 (JSDoc `FRAMES`, комментарий бейзлайна `unicorn/prefer-set-has`, `const FRAMES`); `scope`:
  ```ts
  /** Вид чеклиста сущности; без чеклиста — undefined. Компонент из `bundle.frames` всегда рисуется телом: у него
   * сокращённый чеклист (docs/project/figma/checklist.md, «Почему пункты отличаются»). */
  export function scope(id: Id, bundle: Bundle): ChecklistScope | undefined {
      if (id.startsWith("components/")) return bundle.frames.includes(id) ? "container" : "component";
  ```
  начало `view`:
  ```ts
  export function view(bundle: Bundle | undefined, page: PageNode): ChecklistView | null {
      if (!bundle) return null;
      const frame = page.children.find((n) => ref(n, "role") === "checklist");
      const kind = frame && scope(ref(frame), bundle);
      if (!frame || !kind) return null;
  ```
  `figma-plugin/src/documentation.ts:154-155` — строка длиннее 120 после правки, `format` перенёс бы `await`, и комментарий бейзлайна остался бы над `if` (TS-FMT-1, TS-LINT-2); сразу в перенесённом виде, комментарий — над `await` (та же находка, бейзлайн не растёт):
  ```ts
                  if (scope(id, this.bundle))
                      // oxlint-disable-next-line no-await-in-loop -- бейзлайн
                      await this.checklist(page, id, this.report.data().warnings.length - warnings);
  ```
  ```ts
          for (const [number, reason] of Object.entries(await this.checks.run(id, scope(id, this.bundle)!, warnings))) {
  ```
  ```ts
          const items = this.bundle.checklist.items.filter((item) => item.appliesTo.includes(scope(id, this.bundle)!));
  ```
- [ ] 2. Запустить `npm --prefix figma-plugin run format` (после правки) — код выхода 0
- [ ] 3. Запустить проверки языка: `npm --prefix figma-plugin run typecheck` — код выхода 0, вывода нет; `npm --prefix figma-plugin test` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0 (без `Unused oxlint-disable directive`)
- [ ] 4. Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] 5. Запустить `python3 tools/bundle.py` — код выхода 0
- [ ] 6. Коммит: «Плагин берёт компоненты-фреймы из набора»

### Задача 4: text-свойство слоя `text` — из отрисовщика
- Изменить: `figma-plugin/src/render/drawing/component.ts` — `textProperty`
- Изменить: `figma-plugin/src/render/components/text.ts:122` — `textProperty: "content"`
- Изменить: `figma-plugin/src/render/index.ts` — `TEXT_PROPERTY`
- Изменить: `figma-plugin/src/components.ts:8,19-23,60-66,322-367` — импорт, `bindText`, предупреждение

Тест: не применим — таблица и предупреждение рядом с Figma API, вынос однострочника ради теста не нужен (TS-TEST-2, журнал груминга); проверка — в Figma.

- [ ] 1. Код. `figma-plugin/src/render/drawing/component.ts` — в `ComponentRenderer` после `readonly name: string;`:
  ```ts
      /**
       * Text-свойство Figma у слоя с местом `text` (docs/project/figma/mapping.md, «Правила отображения», п. 11); без
       * него слой не привязан, а страница Components предупреждает в отчёте.
       */
      readonly textProperty?: string;
  ```
  `figma-plugin/src/render/components/text.ts` — после `name: "Text",`:
  ```ts
      textProperty: "content",
  ```
  `figma-plugin/src/render/index.ts` — после `RENDERED`:
  ```ts
  /**
   * Text-свойство Figma слоя `text` по имени компонента (`ComponentRenderer.textProperty`); компонента нет — слой не
   * привязан.
   */
  export const TEXT_PROPERTY: ReadonlyMap<string, string> = new Map(
      REGISTRY.flatMap((renderer): [string, string][] =>
          renderer.textProperty === undefined ? [] : [[renderer.name, renderer.textProperty]],
      ),
  );
  ```
  `figma-plugin/src/components.ts` — импорт:
  ```ts
  import { RENDERED, Renderer, TEXT_PROPERTY, Tokens } from "./render";
  ```
  строки 19-23 (JSDoc и `const TEXT_PROPERTY`) заменить на:
  ```ts
  /** Предупреждение о слое `text` образца без text-свойства (docs/project/contracts/new-component.md, «Любой компонент»). */
  const UNBOUND_TEXT =
      "слой text образца без text-свойства — нет textProperty в отрисовщике (docs/project/contracts/new-component.md)";
  ```
  функция после `own()`:
  ```ts
  /** Привязывает текстовый слой `text` к text-свойству отрисовщика `property`; нет слоя или свойства — ничего не делает. */
  function bindText(
      text: SceneNode | undefined,
      property: string | undefined,
      define: (name: string, type: "TEXT" | "BOOLEAN" | "INSTANCE_SWAP", value: string | boolean) => string,
  ): void {
      if (text?.type !== "TEXT" || property === undefined) return;
      text.componentPropertyReferences = { characters: define(property, "TEXT", text.characters) };
  }
  ```
  в `properties()` — перед `for (const [index, node] of nodes.entries()) {`:
  ```ts
          const property = TEXT_PROPERTY.get(target.contract);
          let unbound = false;
  ```
  строки
  ```ts
              const text = layer("text");
              if (text?.type === "TEXT" && TEXT_PROPERTY[target.contract]) {
                  text.componentPropertyReferences = {
                      characters: define(TEXT_PROPERTY[target.contract], "TEXT", text.characters),
                  };
              }
  ```
  заменить на:
  ```ts
              const text = layer("text");
              bindText(text, property, define);
              unbound ||= text?.type === "TEXT" && property === undefined;
  ```
  после цикла по variant (перед комментарием «Свойство без слоя Figma не публикует»):
  ```ts
          if (unbound) this.report.warn(`${target.name}: ${UNBOUND_TEXT}`);
  ```
- [ ] 2. Запустить `npm --prefix figma-plugin run format` (после правки) — код выхода 0
- [ ] 3. Запустить проверки языка: `npm --prefix figma-plugin run typecheck` — код выхода 0, вывода нет; `npm --prefix figma-plugin test` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0 (без `max-lines-per-function` у `properties`)
- [ ] 4. Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] 5. Запустить `python3 tools/bundle.py` — код выхода 0
- [ ] 6. Коммит: «Text-свойство слоя text объявляет отрисовщик»

### Задача 5: `new-component.md` без ручных списков плагина
- Изменить: `docs/project/contracts/new-component.md` — таблицы «Любой компонент» и «Компонент-фрейм»

Тест: не применим — текст документа; проверки языка не применимы.

- [ ] 1. Правка. «Любой компонент» — первая строка таблицы:
  ```markdown
  | `figma-plugin/src/render/components/<имя>.ts` и `REGISTRY` в `figma-plugin/src/render/index.ts` | отрисовщик компонента (`ComponentRenderer`) и строка реестра. Без строки плагин пропускает компонент с сообщением. `textProperty` — если в образце есть слой `text` с text-свойством; забытое — предупреждение в отчёте плагина |
  ```
  строка `| `figma-plugin/src/components.ts`, `TEXT_PROPERTY` | добавить свойство с текстом, если оно есть |` удаляется.
  «Компонент-фрейм» — строка `contracts.py`:
  ```markdown
  | `tools/registry/contracts.py`, `FRAMES` | добавить идентификатор контракта: плагин получает список через набор ([Компоненты-фреймы](../architecture/bundle.md#компоненты-фреймы)); забытый фрейм валидатор считает компонентом без `figma.json` |
  ```
  строки `| `figma-plugin/src/checklist.ts`, `FRAMES` | … |` и `| `figma-plugin/src/render/components/<имя>.ts` | `frame: true` в отрисовщике: … |` удаляются; строка `git grep` и вводная — без изменений.
- [ ] 2. Проверить: `git grep -n "TEXT_PROPERTY\|frame: true\|checklist.ts.*FRAMES" -- docs` — вывода нет
- [ ] 3. Коммит: «Новый компонент в плагине — отрисовщик и строка реестра»

### Приёмка
- [ ] Запустить `pytest` — `N passed`, порог покрытия пройден
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `ruff format --check` — `N files already formatted`
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [ ] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [ ] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] Запустить `python3 tools/bundle.py` — код выхода 0
- [ ] Что даёт этот PR — проверено: `git grep -n "TEXT_PROPERTY\[\|const FRAMES\|frame: true\|renderer.frame" -- figma-plugin/src` — вывода нет; в `build/bundle.json` `frames` — три идентификатора по алфавиту, `specVersions.bundleFormat` — `0.20`
- [ ] Крайние случаи обработаны: фрейм без `figma.json` — ошибок нет (`test_frame_without_file`); `text/icon` — контракт Text, предупреждения нет; Badge и TextField вне реестра — «не поддерживается», без нового предупреждения
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам
- [ ] Документация: `docs/project/architecture/bundle.md`, `docs/project/contracts/new-component.md` — обновлены в задачах 1 и 5

## Открыто
- нет

## После завершения
- Ручная проверка в Figma по `docs/project/figma/check.md`, набор `build/bundle.json` из ветки PR:
  1. «Построить компоненты» — Component Set `Text` и `text/icon`: слой с `slot = text` привязан к text-свойству `content`; в отчёте нет предупреждения «слой text образца без text-свойства»; Badge и TextField — «компонент не поддерживается».
  2. «Отрисовать образцы» и «Отрисовать экраны» — образцы и пресеты с Container и Pressable нарисованы телом, без сообщения «нет Figma-компонента».
  3. «Построить документацию» — Release Checklist у Container и Pressable сокращённый (`container`), у Text и Image — полный; ScrollList — сокращённый, если его страница строится; окно плагина показывает ручные пункты.
  4. Предупреждение — на локальной некоммитимой сборке без `textProperty` в `text.ts`: по одному на `Text` и `text/icon`; правку затем откатить.
