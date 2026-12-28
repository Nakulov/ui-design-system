# ScrollList рисуется отрисовщиком из реестра

**Цель:** плагин Figma снова рисует `ScrollList` — список, сетку и пейджер — отрисовщиком из реестра новой отрисовки.
**Архитектура:** папка компонента `figma-plugin/src/render/components/scrollList/`: отрисовщик `scrollList.ts` выбирает вид содержимого и пишет метки окна; список, сетка и пейджер — свои файлы с раскладкой шагом `ctx.arrange`; чистые расчёты — файлы `…Form.ts` и `marks.ts` с тестами. Пейджер — окно без Auto Layout с `content` на координатах плагина.
**Стек:** TypeScript, Figma Plugin API, `node --test`, oxlint, oxfmt.

---

## Ограничения
- Не трогать: отрисовщики `components/text.ts`, `image.ts`, `badge.ts`, `pressable.ts`, `container.ts`, `textField.ts` и `components/containerForm.ts` — перенос в папки делает #476 (журнал груминга #461, «Всплывшие темы»).
- Временный образец `samples/<случай>.json` для ручной проверки удаляется до коммита (`docs/project/figma/check.md`, «Нашлось расхождение», п. 2).
- Поле `frame` в отрисовщике не пишется: фрейм обход берёт из `bundle.frames` (касается из #458).
- Своей очереди раскладки нет: только `ctx.arrange` (касается из #457).

## Обзор
- Что реализуется: отрисовщик `ScrollList` — окно с полями базовой модели, фрейм `content`, ячейки `header`/`item`/`page`; сетка `GRID` с явной расстановкой; пейджер — окно без Auto Layout со сдвигом к `initialPage`.
- Какую проблему решает, что даёт: после первого среза эпика #451 ScrollList не рисуется — «компонент не поддерживается и не отрисован» на страницах `Components`, `Samples`, `Screens`, в документации.
- Как встраивается: строка `scrollList` в `REGISTRY` (`figma-plugin/src/render/index.ts:14`); раскладка после обхода — `ctx.arrange`, от вложенных к родителям.
- Критерии цели:
  - ScrollList всех шести видов рисуется без «не поддерживается»: `Components`, `Samples`, `Screens`, `Presets`, документация.
  - Тесты чистых расчётов — `marks`, `listForm`, `gridForm`, `pagerForm` — зелёные.
  - Правило раскладки `components/<имя>/` записано в `architecture/figma-plugin.md` и `contracts/new-component.md`; `render.md` «Список» описывает пейджер без Auto Layout.
  - Ручная проверка в Figma по сценарию «После завершения» пройдена.

## Контекст
- Задействованные файлы:
  - `figma-plugin/src/render/index.ts:14` — `REGISTRY`
  - `figma-plugin/src/render/drawing/component.ts` — `ComponentRenderer`, `RenderContext` (`take`, `layers`, `attach`, `draw`, `drop`, `arrange`, `warn`)
  - `figma-plugin/src/render/drawing/body.ts:43-48` — порядок `setup` → `applyBase` → `content`: `clipsContent` из `appearance.ts:21` перезаписывается в `content`
  - `figma-plugin/src/render/drawing/layers.ts:76` — `resetBody` не стирает метки `sharedPluginData`: метки окна и ячеек пишутся все, ненужные — пустыми
  - `figma-plugin/src/render/components/containerForm.ts:7` — `CONSTRAINT`, `Align`
  - `figma-plugin/src/render/core/padding.ts:11` — `applyPadding`; `core/layout.ts` — `Box`, `collapseEmpty`, `resizeKeepingFill`; `core/pinned.ts` — `MIN_SIZE`, `NO_EDGES`, `Edges`
  - `figma-plugin/src/render/foundation/scale.ts:9` — `SCALE_FIELDS` без `gridRowGap`, `gridColumnGap`
  - `docs/project/figma/render.md:289-360` — «Список»
  - прежний код: `git show 99872d1^:figma-plugin/src/render.ts`, строки 1020-1310 — `scrollList`, `scrollGrid`, `scrollPager`, `gridLayout`, `scrollLayout`
- Паттерны: отрисовщик — `components/container.ts` (модель через type guard, `ctx.arrange`); вложенные фреймы — `components/textField.ts` (`ctx.take` → `ctx.layers` → `ctx.attach` → `ctx.drop`); расчёт с тестом — `containerForm.ts` + `containerForm.test.ts`.
- Зависимости: `components/` → `drawing/` только типы, `core/`, `foundation/`, `ids.ts`; от Container — только `containerForm.ts` по `$ref` (`ScrollListVertical.json:8`).

## Структура файлов
Карта пакетов `figma-plugin/src/render/components`:
- `scrollList/` — отрисовка компонента `ScrollList`
- Источник структуры: `docs/project/architecture/figma-plugin.md` — правило папки на компонент вносит задача 7 этого плана (решение груминга #461)

- Изменить: `figma-plugin/src/render/foundation/scale.ts:9` — `gridRowGap`, `gridColumnGap` в `SCALE_FIELDS`
- Создать: `figma-plugin/src/render/components/scrollList/model.ts` — модель `ScrollList`; вход: `scrollListModel(model: Base): ScrollListModel`
- Создать: `figma-plugin/src/render/components/scrollList/marks.ts` — метки окна и ячейки; вход: `windowMarks(content: ContentEntry): WindowMarks`, `cellMarks(element, extra): CellMarks`
- Создать: `figma-plugin/src/render/components/scrollList/marks.test.ts` — метки по виду содержимого и элементу
- Создать: `figma-plugin/src/render/components/scrollList/listForm.ts` — расчёты списка; вход: `listOrder`, `hugs`, `room`, `fractionValid`, `fractionLength`, `listAlign`
- Создать: `figma-plugin/src/render/components/scrollList/listForm.test.ts` — порядок, оси `hug`, место, доля окна, положение
- Создать: `figma-plugin/src/render/components/scrollList/gridForm.ts` — расчёты сетки; вход: `cellSpan`, `trackCount`, `gridPlan`
- Создать: `figma-plugin/src/render/components/scrollList/gridForm.test.ts` — ширина элемента, число колонок, расстановка
- Создать: `figma-plugin/src/render/components/scrollList/pagerForm.ts` — расчёты пейджера; вход: `shownPage`, `initialPageIssue`, `pagerStart`, `hugSize`
- Создать: `figma-plugin/src/render/components/scrollList/pagerForm.test.ts` — показанная страница, сообщение, сдвиг, размер `hug`
- Создать: `figma-plugin/src/render/components/scrollList/frames.ts` — фреймы списка: содержимое, ячейки, их оси
- Создать: `figma-plugin/src/render/components/scrollList/list.ts` — раскладка `vertical`, `horizontal`
- Создать: `figma-plugin/src/render/components/scrollList/grid.ts` — раскладка `verticalGrid`, `horizontalGrid`
- Создать: `figma-plugin/src/render/components/scrollList/pager.ts` — раскладка `verticalPager`, `horizontalPager`
- Создать: `figma-plugin/src/render/components/scrollList/scrollList.ts` — отрисовщик `ScrollList`: окно, метки, выбор вида
- Изменить: `figma-plugin/src/render/index.ts:3-14` — импорт и строка `scrollList` в `REGISTRY`
- Изменить: `docs/project/figma/render.md:296-297,309,353-360` — окно пейджера без Auto Layout, п. 9, 10
- Изменить: `docs/project/architecture/figma-plugin.md:16,31` — папка на компонент
- Изменить: `docs/project/contracts/new-component.md:9` — путь отрисовщика `components/<имя>/<имя>.ts`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: папка на компонент (груминг #461, вариант Б); окно списка и сетки — Auto Layout по оси, окно пейджера — без Auto Layout (груминг #461, вариант Б), как наложение Container.
- Решения:
  - главный файл — `scrollList/scrollList.ts`, не `index.ts` — при переносе файлы не переименовываются, `index.ts` в проекте — вход `render/` (груминг)
  - общие фреймы списка, сетки и пейджера — в `frames.ts`: содержимое и ячейка устроены одинаково, различаются вставкой ячейки (сетка — `appendChildAt`)
  - метки — чистая функция `marks.ts`: все ключи пишутся при каждой отрисовке, ненужные — пустыми — фрейм переиспользуется при смене вида (`resetBody` метки не стирает)
  - `clipsContent = true` — в `content`, не в `setup`: `applyBase` после `setup` ставит обрезку по `appearance`
  - пейджер: `content` вдоль оси HUG, поперёк — FIXED (окно − отступы) + констрейнт STRETCH, у окна `hug` — HUG; размер окна по осям `hug` — `content` + отступы окна; сдвиг — `paddingLeft` − `shown` × (страница + `gap`) (груминг, опыт в PluginTest 2026-12-28)
- Как вписывается в систему: строка реестра; шаги раскладки — `ctx.arrange`, выполняются после вложенных; координаты `pinned` — после них (`drawing/run.ts:114`).
- Обратная совместимость: не нужна — прежний ScrollList уже удалён первым срезом; прежние слои в файле переиспользуются по местам (`content`, `children[N]`), метки перезаписываются.
- Запасной: окно пейджера с Auto Layout и `content` `ABSOLUTE` (прежний способ из `99872d1^`) — переходим, если окно `NONE` в Figma не держит FILL в родителе с Auto Layout или `content` не держит HUG по оси.
- Отклонено: плоские файлы `components/scrollList*.ts` — `components/` смешивает зоны компонентов, 9 файлов с префиксом (груминг); окно пейджера Auto Layout с одним `ABSOLUTE`-ребёнком — обход с возвратом режимов размеров, Auto Layout без детей в потоке по смыслу — фрейм без него (груминг, довод #457).

## Технические детали
- Структуры данных: `ContentEntry` — запись варианта `content` из шести ключей; `ListContent`, `GridContent` (`VerticalGrid`, `HorizontalGrid`), `PagerContent`; `Span = number | "full"`; `GridPlan<T>` — ячейки с местами и размер сетки.
- Метки окна: `content`, `reversed`, `snapToItem`, `adaptive`, `initialPage`; ячейки: `element`, `viewportFraction`, `span` — значения по `render.md` «Список», п. 1.
- Места слоёв: `content`, `children[<номер в модели>]`, `component` (`render.md` «Список», п. 2).
- Поток: `setup` — `layoutMode` окна (пейджер — NONE) → `applyBase` → `content`: обрезка, метки окна, фрейм `content`, ячейки по порядку → `ctx.arrange`: доля окна и положение (список), расстановка (сетка), страницы, размер окна и сдвиг (пейджер).
- Сообщения: `viewportFraction <v> вне 0 < значение ≤ 1`; `children[<i>]: span <n> меньше 1, нарисован как 1`; `columns|rows <n> меньше 1, нарисовано как 1`; `initialPage <n> меньше 0, показана первая страница`; `initialPage <n> больше числа страниц, показана последняя`.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: плагин рисует ScrollList отрисовщиком из реестра
  - [ ] Задача 1: промежутки сетки принимают величину `Spacing`
  - [ ] Задача 2: модель и метки ScrollList
  - [ ] Задача 3: расчёты списка
  - [ ] Задача 4: расчёты сетки
  - [ ] Задача 5: расчёты пейджера
  - [ ] Задача 6: отрисовщик ScrollList и строка реестра
  - [ ] Задача 7: правила — папка на компонент и окно пейджера
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- проверка в Figma по `docs/project/figma/check.md` — сценарий в разделе «После завершения»

## PR 1: плагин рисует ScrollList отрисовщиком из реестра
**Объём:** `figma-plugin/src/render/components/scrollList/` — отрисовщик и расчёты (14 файлов); `figma-plugin/src/render/index.ts`, `figma-plugin/src/render/foundation/scale.ts` — реестр и поля шкалы; `docs/project/figma/render.md`, `docs/project/architecture/figma-plugin.md`, `docs/project/contracts/new-component.md` — правила; ≈ 19 файлов

### Задача 1: промежутки сетки принимают величину `Spacing`
- Изменить: `figma-plugin/src/render/foundation/scale.ts:9` — `gridRowGap`, `gridColumnGap` в `SCALE_FIELDS`: `assignScale` принимает их, `resetRoot` (`core/base.ts:11`) снимает их привязки при сбросе

Тест: не применим — список полей Figma без расчёта; поля есть в `VariableBindableNodeField` (`@figma/plugin-typings`, `plugin-api.d.ts:6994-6995`) — несуществующее поле поймает `typecheck` в `core/base.ts:13`; привязка проверяется в Figma (сценарий, п. 5).

- [ ] 1. В `SCALE_FIELDS` после `"counterAxisSpacing",` добавить две строки:
  ```ts
      "counterAxisSpacing",
      "gridRowGap",
      "gridColumnGap",
      "paddingLeft",
  ```
- [ ] 2. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0, вывода `tsc` нет
- [ ] 3. Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [ ] 4. Запустить `npm --prefix figma-plugin run lint` — код выхода 0, вывода нет
- [ ] 5. Коммит «Промежутки сетки принимают величину Spacing»

### Задача 2: модель и метки ScrollList
- Создать: `figma-plugin/src/render/components/scrollList/model.ts` — типы модели и проверка
- Создать: `figma-plugin/src/render/components/scrollList/marks.ts` — метки окна и ячейки (`render.md` «Список», п. 1)
- Создать: `figma-plugin/src/render/components/scrollList/marks.test.ts` — метки по виду содержимого и элементу

- [ ] 1. Тест `marks.test.ts`:
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import { cellMarks, windowMarks } from "./marks.ts";
  import type { HorizontalGrid, ListContent, VerticalGrid } from "./model.ts";

  const LIST: ListContent = { alignment: "start", gap: "zero", position: "top", reversed: false, snapToItem: false };
  const GRID = { rowGap: "zero", columnGap: "zero" } as const;
  const EMPTY = { content: "", reversed: "", snapToItem: "", adaptive: "", initialPage: "" };

  test("список — вид, reversed и snapToItem только включённые", () => {
      assert.deepEqual(windowMarks({ vertical: { ...LIST, reversed: true } }), {
          ...EMPTY,
          content: "vertical",
          reversed: "true",
      });
      assert.deepEqual(windowMarks({ horizontal: { ...LIST, snapToItem: true } }), {
          ...EMPTY,
          content: "horizontal",
          snapToItem: "true",
      });
  });

  test("вертикальная сетка — adaptive значением Size в JSON, без snapToItem", () => {
      const grid: VerticalGrid = { ...GRID, columns: { adaptive: "l" } };
      assert.deepEqual(windowMarks({ verticalGrid: grid }), { ...EMPTY, content: "verticalGrid", adaptive: '"l"' });
  });

  test("горизонтальная сетка — snapToItem; fixed без метки adaptive", () => {
      const grid: HorizontalGrid = { ...GRID, rows: { fixed: 2 }, snapToItem: true };
      assert.deepEqual(windowMarks({ horizontalGrid: grid }), {
          ...EMPTY,
          content: "horizontalGrid",
          snapToItem: "true",
      });
  });

  test("adaptive custom — объект в JSON", () => {
      const grid: VerticalGrid = { ...GRID, columns: { adaptive: { custom: { value: 96 } } } };
      assert.equal(windowMarks({ verticalGrid: grid }).adaptive, '{"custom":{"value":96}}');
  });

  test("пейджер — initialPage, если не 0", () => {
      assert.deepEqual(windowMarks({ verticalPager: { gap: "zero", initialPage: 0 } }), {
          ...EMPTY,
          content: "verticalPager",
      });
      assert.equal(windowMarks({ horizontalPager: { gap: "zero", initialPage: 2 } }).initialPage, "2");
  });

  test("ячейка списка — element и viewportFraction, если задан", () => {
      assert.deepEqual(cellMarks("item", { viewportFraction: 0.4 }), {
          element: "item",
          viewportFraction: "0.4",
          span: "",
      });
      assert.deepEqual(cellMarks("header"), { element: "header", viewportFraction: "", span: "" });
  });

  test("ячейка сетки — span full или число, если не 1; у заголовка метки span нет", () => {
      assert.equal(cellMarks("item", { span: "full" }).span, "full");
      assert.equal(cellMarks("item", { span: 3 }).span, "3");
      assert.equal(cellMarks("item", { span: 1 }).span, "");
      assert.equal(cellMarks("header", { span: "full" }).span, "");
  });

  test("страница пейджера — element page", () => {
      assert.deepEqual(cellMarks("page"), { element: "page", viewportFraction: "", span: "" });
  });
  ```
- [ ] 2. Минимальный код. `model.ts`:
  ```ts
  // Модель `ScrollList` (contracts/components/scrollList/ScrollList.json): вид содержимого, элементы и страницы.
  import { isRecord, type Base, type Padding } from "../../core/model.ts";
  import type { Token } from "../../foundation/token.ts";
  import type { Align } from "../containerForm.ts";

  /** Элемент списка (ScrollListHeader.json, ScrollListItem.json); у заголовка `viewportFraction` нет. */
  export type ListCell = { component: unknown; viewportFraction?: number };

  /** Элемент списка: заголовок или обычный (ScrollListElement.json). */
  export type ListElement = { header: ListCell } | { item: ListCell };

  /** Список (ScrollListVertical.json, ScrollListHorizontal.json); `alignment` поперёк оси, `position` вдоль. */
  export type ListContent = {
      alignment: Align;
      gap: Token;
      position: Align;
      reversed: boolean;
      snapToItem: boolean;
      children?: ListElement[];
  };

  /** Ширина элемента сетки в модели (ScrollListGridSpan.json). */
  export type GridSpan = { count: number } | "full";

  /** Ширина элемента сетки в колонках (строках): число без прижатия или на всю строку (весь столбец). */
  export type Span = number | "full";

  /** Элемент сетки (ScrollListGridElement.json): заголовок — на всю строку, у него `span` нет. */
  export type GridElement = { header: { component: unknown } } | { item: { component: unknown; span: GridSpan } };

  /** Колонки (строки) сетки (ScrollListGridTracks.json): число или наименьший размер `Size`. */
  export type GridTracks = { fixed: number } | { adaptive: Token };

  /** Общее у сеток: промежутки и элементы. */
  export type GridContent = { rowGap: Token; columnGap: Token; children?: GridElement[] };

  /** Вертикальная сетка (ScrollListVerticalGrid.json). */
  export type VerticalGrid = GridContent & { columns: GridTracks };

  /** Горизонтальная сетка (ScrollListHorizontalGrid.json). */
  export type HorizontalGrid = GridContent & { rows: GridTracks; snapToItem: boolean };

  /** Пейджер (ScrollListPager.json): страницы — компоненты. */
  export type PagerContent = { gap: Token; initialPage: number; children?: unknown[] };

  /** Содержимое (ScrollListContent.json): запись с одним ключом — видом. */
  export type ContentEntry =
      | { vertical: ListContent }
      | { horizontal: ListContent }
      | { verticalGrid: VerticalGrid }
      | { horizontalGrid: HorizontalGrid }
      | { verticalPager: PagerContent }
      | { horizontalPager: PagerContent };

  /** Модель `ScrollList` (contracts/components/scrollList/ScrollList.json). */
  export type ScrollListModel = Base & { contentPadding: Padding; content: ContentEntry };

  function isScrollListModel(model: Base): model is ScrollListModel {
      return isRecord(model.content) && isRecord(model.contentPadding);
  }

  /** Модель с полями `ScrollList`: модель проверена `tools/validate.py` и дополнена `defaults.ts`. */
  export function scrollListModel(model: Base): ScrollListModel {
      if (!isScrollListModel(model)) throw new TypeError("модель ScrollList без content или contentPadding");
      return model;
  }
  ```
  `marks.ts`:
  ```ts
  // Метки окна и ячеек `ScrollList` в `sharedPluginData` (docs/project/figma/render.md, «Список», п. 1).
  import type { ContentEntry, GridTracks, ListContent, Span } from "./model.ts";

  /** Метки окна; пустое значение стирает прежнюю метку: окно переиспользуется при смене вида. */
  export type WindowMarks = {
      content: string;
      reversed: string;
      snapToItem: string;
      adaptive: string;
      initialPage: string;
  };

  /** Метки ячейки; пустое значение стирает прежнюю метку. */
  export type CellMarks = { element: "header" | "item" | "page"; viewportFraction: string; span: string };

  const EMPTY: WindowMarks = { content: "", reversed: "", snapToItem: "", adaptive: "", initialPage: "" };

  function flag(on: boolean): string {
      return on ? "true" : "";
  }

  function listMarks(content: string, list: ListContent): WindowMarks {
      return { ...EMPTY, content, reversed: flag(list.reversed), snapToItem: flag(list.snapToItem) };
  }

  function gridMarks(content: string, tracks: GridTracks, snapToItem: boolean): WindowMarks {
      const adaptive = "adaptive" in tracks ? JSON.stringify(tracks.adaptive) : "";
      return { ...EMPTY, content, snapToItem: flag(snapToItem), adaptive };
  }

  function pagerMarks(content: string, initialPage: number): WindowMarks {
      return { ...EMPTY, content, initialPage: initialPage === 0 ? "" : String(initialPage) };
  }

  /**
   * Метки окна по виду содержимого: список — `reversed`, `snapToItem`; сетка — `adaptive` (значение `Size` в JSON),
   * `snapToItem` у `horizontalGrid`; пейджер — `initialPage`, если не 0. Флаги — `true` только у включённых.
   */
  export function windowMarks(content: ContentEntry): WindowMarks {
      if ("vertical" in content) return listMarks("vertical", content.vertical);
      if ("horizontal" in content) return listMarks("horizontal", content.horizontal);
      if ("verticalGrid" in content) return gridMarks("verticalGrid", content.verticalGrid.columns, false);
      if ("horizontalGrid" in content) {
          const grid = content.horizontalGrid;
          return gridMarks("horizontalGrid", grid.rows, grid.snapToItem);
      }
      if ("verticalPager" in content) return pagerMarks("verticalPager", content.verticalPager.initialPage);
      return pagerMarks("horizontalPager", content.horizontalPager.initialPage);
  }

  /** Метки ячейки: вид элемента, `viewportFraction` — если задан, `span` — у элемента сетки, если не 1. */
  export function cellMarks(
      element: CellMarks["element"],
      extra: { readonly viewportFraction?: number; readonly span?: Span } = {},
  ): CellMarks {
      const { viewportFraction, span } = extra;
      return {
          element,
          viewportFraction: viewportFraction === undefined ? "" : String(viewportFraction),
          span: element === "item" && span !== undefined && span !== 1 ? String(span) : "",
      };
  }
  ```
- [ ] 3. Запустить `node --test 'figma-plugin/src/render/components/scrollList/marks.test.ts'` — `ℹ fail 0`
- [ ] 4. Проверки языка: `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run format` (после правки), затем `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] 5. Коммит «Модель и метки ScrollList» — тест и код вместе

### Задача 3: расчёты списка
- Создать: `figma-plugin/src/render/components/scrollList/listForm.ts` — порядок ячеек, оси `hug`, место для ячеек, доля окна, положение (`render.md` «Список», п. 4, 5, 9)
- Создать: `figma-plugin/src/render/components/scrollList/listForm.test.ts`

- [ ] 1. Тест `listForm.test.ts`:
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import type { Layout } from "../../core/model.ts";
  import { MIN_SIZE, NO_EDGES } from "../../core/pinned.ts";
  import { fractionLength, fractionValid, hugs, listAlign, listOrder, room, type ListPosition } from "./listForm.ts";

  test("порядок слоёв — порядок модели, у reversed — с конца", () => {
      assert.deepEqual(listOrder(3, false), [0, 1, 2]);
      assert.deepEqual(listOrder(3, true), [2, 1, 0]);
      assert.deepEqual(listOrder(0, true), []);
  });

  test("оси hug — вдоль оси прокрутки и поперёк", () => {
      const layout: Layout = { width: { sizing: "hug" }, height: { sizing: "fill" }, position: "flow" };
      assert.deepEqual(hugs(layout, true), { along: false, across: true });
      assert.deepEqual(hugs(layout, false), { along: true, across: false });
  });

  test("место для ячеек — окно без отступов окна и contentPadding, не меньше MIN_SIZE", () => {
      assert.equal(room(300, { near: 16, far: 16 }, { near: 8, far: 8 }), 252);
      assert.equal(room(300, NO_EDGES, NO_EDGES), 300);
      assert.equal(room(10, { near: 16, far: 16 }, NO_EDGES), MIN_SIZE);
  });

  test("доля окна — 0 < значение ≤ 1", () => {
      assert.equal(fractionValid(0.4), true);
      assert.equal(fractionValid(1), true);
      assert.equal(fractionValid(0), false);
      assert.equal(fractionValid(1.5), false);
      assert.equal(fractionValid(-0.1), false);
  });

  test("длина ячейки — доля места, не меньше MIN_SIZE", () => {
      assert.equal(fractionLength(200, 0.5), 100);
      assert.equal(fractionLength(200, 0), MIN_SIZE);
  });

  const SHORT: ListPosition = { hug: false, content: 100, inner: 300, reversed: false, position: "center" };

  test("содержимое короче окна — по position", () => {
      assert.equal(listAlign(SHORT), "CENTER");
      assert.equal(listAlign({ ...SHORT, position: "bottom" }), "MAX");
      assert.equal(listAlign({ ...SHORT, reversed: true, position: "top" }), "MIN");
  });

  test("содержимое длиннее окна — к началу, у reversed — к концу", () => {
      const long = { ...SHORT, content: 500 };
      assert.equal(listAlign(long), "MIN");
      assert.equal(listAlign({ ...long, reversed: true }), "MAX");
  });

  test("hug вдоль оси — по position даже у длинного содержимого", () => {
      assert.equal(listAlign({ ...SHORT, hug: true, content: 500, position: "end" }), "MAX");
  });
  ```
- [ ] 2. Минимальный код `listForm.ts`:
  ```ts
  // Расчёты списка без Figma API: порядок ячеек, доля окна, положение содержимого (docs/project/figma/render.md,
  // «Список», п. 4, 5, 9). `hugs` и `room` — расчёты окна, общие для всех видов: их берут и сетка, и пейджер.
  import type { Layout } from "../../core/model.ts";
  import { MIN_SIZE, type Edges } from "../../core/pinned.ts";
  import { CONSTRAINT, type Align } from "../containerForm.ts";

  /** Номера элементов в порядке слоёв: у `reversed` — с конца, первый элемент модели — у конца оси. */
  export function listOrder(count: number, reversed: boolean): number[] {
      return Array.from({ length: count }, (_, step) => (reversed ? count - 1 - step : step));
  }

  /** Оси окна с `hug`: вдоль оси прокрутки и поперёк. */
  export type Hugs = { readonly along: boolean; readonly across: boolean };

  /** Оси окна с `hug` по `layout`; `vertical` — прокрутка по вертикали. */
  export function hugs(layout: Layout, vertical: boolean): Hugs {
      const width = layout.width.sizing === "hug";
      const height = layout.height.sizing === "hug";
      return vertical ? { along: height, across: width } : { along: width, across: height };
  }

  /** Место по оси: окно за вычетом отступов окна и `contentPadding`, не меньше `MIN_SIZE`. */
  export function room(window: number, padding: Edges, contentPadding: Edges): number {
      return Math.max(window - padding.near - padding.far - contentPadding.near - contentPadding.far, MIN_SIZE);
  }

  /** Доля окна в пределах контракта: `0 < значение ≤ 1`. */
  export function fractionValid(fraction: number): boolean {
      return fraction > 0 && fraction <= 1;
  }

  /** Длина ячейки с `viewportFraction`: доля места для ячеек, не меньше `MIN_SIZE`. */
  export function fractionLength(space: number, fraction: number): number {
      return Math.max(space * fraction, MIN_SIZE);
  }

  /** Содержимое вдоль оси окна: `hug` окна, длины содержимого и окна без отступов, `reversed`, `position`. */
  export type ListPosition = {
      readonly hug: boolean;
      readonly content: number;
      readonly inner: number;
      readonly reversed: boolean;
      readonly position: Align;
  };

  /**
   * Выравнивание окна вдоль оси (п. 4): содержимое длиннее окна — к началу, у `reversed` — к концу; короче или у окна
   * `hug` — по `position`.
   */
  export function listAlign(list: ListPosition): "MIN" | "CENTER" | "MAX" {
      if (!list.hug && list.content > list.inner) return list.reversed ? "MAX" : "MIN";
      return CONSTRAINT[list.position];
  }
  ```
- [ ] 3. Запустить `node --test 'figma-plugin/src/render/components/scrollList/listForm.test.ts'` — `ℹ fail 0`
- [ ] 4. Проверки языка — как в задаче 2, шаг 4
- [ ] 5. Коммит «Расчёты списка ScrollList» — тест и код вместе

### Задача 4: расчёты сетки
- Создать: `figma-plugin/src/render/components/scrollList/gridForm.ts` — ширина элемента, число колонок, расстановка (`render.md` «Список», п. 7, 8)
- Создать: `figma-plugin/src/render/components/scrollList/gridForm.test.ts`

- [ ] 1. Тест `gridForm.test.ts`:
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import { cellSpan, gridPlan, trackCount, type GridPlace } from "./gridForm.ts";
  import type { Span } from "./model.ts";

  function places(spans: Span[], count: number, vertical = true): GridPlace[] {
      return gridPlan(
          spans.map((span) => ({ span })),
          count,
          vertical,
      ).items.map((entry) => entry.place);
  }

  test("ширина — заголовок и full на всю строку, без span — 1, число не прижато", () => {
      assert.equal(cellSpan("header", undefined), "full");
      assert.equal(cellSpan("item", "full"), "full");
      assert.equal(cellSpan("item", { count: 2 }), 2);
      assert.equal(cellSpan("item", { count: 0 }), 0);
      assert.equal(cellSpan("item", undefined), 1);
  });

  test("fixed — число, меньше 1 — 1, дробное — вниз", () => {
      assert.equal(trackCount({ fixed: 3 }, 0, 0), 3);
      assert.equal(trackCount({ fixed: 0 }, 0, 0), 1);
      assert.equal(trackCount({ fixed: 2.7 }, 0, 0), 2);
  });

  test("adaptive — сколько дорожек не уже наименьшей помещается с промежутками, не меньше 1", () => {
      assert.equal(trackCount({ adaptive: 100 }, 340, 20), 3);
      assert.equal(trackCount({ adaptive: 100 }, 339, 20), 2);
      assert.equal(trackCount({ adaptive: 500 }, 340, 20), 1);
  });

  test("вертикальная — строки заполняются слева направо", () => {
      assert.deepEqual(places([1, 1, 1], 2), [
          { row: 0, column: 0, rowSpan: 1, columnSpan: 1 },
          { row: 0, column: 1, rowSpan: 1, columnSpan: 1 },
          { row: 1, column: 0, rowSpan: 1, columnSpan: 1 },
      ]);
      const plan = gridPlan([{ span: 1 }, { span: 1 }, { span: 1 }], 2, true);
      assert.deepEqual([plan.rows, plan.columns], [2, 2]);
  });

  test("не поместившийся в остаток строки — в новую строку", () => {
      assert.deepEqual(places([1, 2], 2), [
          { row: 0, column: 0, rowSpan: 1, columnSpan: 1 },
          { row: 1, column: 0, rowSpan: 1, columnSpan: 2 },
      ]);
  });

  test("full — на всю строку", () => {
      assert.deepEqual(places(["full", 1, 1], 3), [
          { row: 0, column: 0, rowSpan: 1, columnSpan: 3 },
          { row: 1, column: 0, rowSpan: 1, columnSpan: 1 },
          { row: 1, column: 1, rowSpan: 1, columnSpan: 1 },
      ]);
  });

  test("span прижат к 1…числу колонок", () => {
      assert.equal(places([5], 3)[0]?.columnSpan, 3);
      assert.equal(places([0], 3)[0]?.columnSpan, 1);
  });

  test("горизонтальная — столбцы сверху вниз, span по строкам", () => {
      assert.deepEqual(places([1, 2, 1], 2, false), [
          { row: 0, column: 0, rowSpan: 1, columnSpan: 1 },
          { row: 0, column: 1, rowSpan: 2, columnSpan: 1 },
          { row: 0, column: 2, rowSpan: 1, columnSpan: 1 },
      ]);
      const plan = gridPlan([{ span: 1 }, { span: 2 }, { span: 1 }], 2, false);
      assert.deepEqual([plan.rows, plan.columns], [2, 3]);
  });

  test("без элементов — ноль линий", () => {
      const plan = gridPlan([], 3, true);
      assert.deepEqual([plan.items.length, plan.rows, plan.columns], [0, 0, 3]);
  });
  ```
- [ ] 2. Минимальный код `gridForm.ts`:
  ```ts
  // Расчёты сетки без Figma API: ширина элемента, число колонок (строк), расстановка ячеек
  // (docs/project/figma/render.md, «Список», п. 7, 8).
  import { MIN_SIZE } from "../../core/pinned.ts";
  import type { GridSpan, Span } from "./model.ts";

  /** Ширина элемента (п. 7): заголовок и `full` — на всю строку, иначе `count` без прижатия, без `span` — 1. */
  export function cellSpan(element: "header" | "item", span: GridSpan | undefined): Span {
      if (element === "header" || span === "full") return "full";
      return span?.count ?? 1;
  }

  /** Колонки (строки) для расчёта: `fixed` — число, `adaptive` — наименьший размер дорожки в пунктах. */
  export type Tracks = { readonly fixed: number } | { readonly adaptive: number };

  /**
   * Число колонок (строк): `fixed` — вниз до целого, не меньше 1; `adaptive` (п. 8) — сколько дорожек не уже наименьшей
   * с промежутками `gap` помещается в `room`, не меньше 1.
   */
  export function trackCount(tracks: Tracks, room: number, gap: number): number {
      if ("fixed" in tracks) return Math.max(Math.floor(tracks.fixed), 1);
      return Math.max(Math.floor((room + gap) / (Math.max(tracks.adaptive, MIN_SIZE) + gap)), 1);
  }

  /** Место ячейки: строка, колонка и сколько строк и колонок она занимает. */
  export type GridPlace = {
      readonly row: number;
      readonly column: number;
      readonly rowSpan: number;
      readonly columnSpan: number;
  };

  /** Расстановка: ячейки с местами в порядке модели и размер сетки в строках и колонках. */
  export type GridPlan<T> = {
      readonly items: { readonly item: T; readonly place: GridPlace }[];
      readonly rows: number;
      readonly columns: number;
  };

  /**
   * Расстановка (п. 7): элементы заполняют строки с начала (у горизонтальной сетки — столбцы сверху вниз), не
   * поместившийся в остаток переносится в новую, `span` прижат к `1…count`, `full` — на всю строку (весь столбец).
   */
  export function gridPlan<T extends { readonly span: Span }>(
      items: readonly T[],
      count: number,
      vertical: boolean,
  ): GridPlan<T> {
      const placed: { item: T; place: GridPlace }[] = [];
      let line = 0;
      let used = 0;
      for (const item of items) {
          const width = item.span === "full" ? count : Math.min(Math.max(item.span, 1), count);
          if (used + width > count) {
              line += 1;
              used = 0;
          }
          const place = vertical
              ? { row: line, column: used, rowSpan: 1, columnSpan: width }
              : { row: used, column: line, rowSpan: width, columnSpan: 1 };
          placed.push({ item, place });
          used += width;
      }
      const lines = items.length === 0 ? 0 : line + 1;
      return vertical
          ? { items: placed, rows: lines, columns: count }
          : { items: placed, rows: count, columns: lines };
  }
  ```
- [ ] 3. Запустить `node --test 'figma-plugin/src/render/components/scrollList/gridForm.test.ts'` — `ℹ fail 0`
- [ ] 4. Проверки языка — как в задаче 2, шаг 4
- [ ] 5. Коммит «Расчёты сетки ScrollList» — тест и код вместе

### Задача 5: расчёты пейджера
- Создать: `figma-plugin/src/render/components/scrollList/pagerForm.ts` — показанная страница, сообщение о прижатии, начало `content`, размер окна `hug` (`render.md` «Список», п. 9, 10)
- Создать: `figma-plugin/src/render/components/scrollList/pagerForm.test.ts`

- [ ] 1. Тест `pagerForm.test.ts`:
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import { MIN_SIZE, NO_EDGES } from "../../core/pinned.ts";
  import { hugSize, initialPageIssue, pagerStart, shownPage } from "./pagerForm.ts";

  test("показанная страница — initialPage, прижатая к 0…числу страниц − 1", () => {
      assert.equal(shownPage(1, 3), 1);
      assert.equal(shownPage(-1, 3), 0);
      assert.equal(shownPage(5, 3), 2);
      assert.equal(shownPage(2, 0), 0);
  });

  test("сообщение — только о прижатой initialPage", () => {
      assert.equal(initialPageIssue(0, 3), undefined);
      assert.equal(initialPageIssue(2, 3), undefined);
      assert.equal(initialPageIssue(-1, 3), "initialPage -1 меньше 0, показана первая страница");
      assert.equal(initialPageIssue(3, 3), "initialPage 3 больше числа страниц, показана последняя");
      assert.equal(initialPageIssue(5, 0), undefined);
  });

  test("начало content — отступ окна минус показанные страницы с промежутками", () => {
      assert.equal(pagerStart(16, 0, 300, 8), 16);
      assert.equal(pagerStart(16, 2, 300, 8), -600);
  });

  test("окно hug — содержимое и отступы окна, не меньше MIN_SIZE", () => {
      assert.equal(hugSize(100, { near: 8, far: 12 }), 120);
      assert.equal(hugSize(0, NO_EDGES), MIN_SIZE);
  });
  ```
- [ ] 2. Минимальный код `pagerForm.ts`:
  ```ts
  // Расчёты пейджера без Figma API: показанная страница, начало содержимого, размер окна `hug`
  // (docs/project/figma/render.md, «Список», п. 9, 10).
  import { MIN_SIZE, type Edges } from "../../core/pinned.ts";

  /** Показанная страница: `initialPage`, прижатая к `0…count − 1`; без страниц — 0. */
  export function shownPage(initialPage: number, count: number): number {
      return Math.min(Math.max(initialPage, 0), Math.max(count - 1, 0));
  }

  /** Сообщение о прижатой `initialPage` (п. 10); в пределах или без страниц — `undefined`. */
  export function initialPageIssue(initialPage: number, count: number): string | undefined {
      if (initialPage < 0) return `initialPage ${initialPage} меньше 0, показана первая страница`;
      if (count > 0 && initialPage > count - 1) {
          return `initialPage ${initialPage} больше числа страниц, показана последняя`;
      }
      return undefined;
  }

  /**
   * Начало содержимого вдоль оси (п. 10): отступ окна у начала минус `shown` страниц с промежутками — страница `shown`
   * стоит с отступом `contentPadding` от края окна.
   */
  export function pagerStart(near: number, shown: number, page: number, gap: number): number {
      return near - shown * (page + gap);
  }

  /** Размер окна по оси `hug`: содержимое и отступы окна, не меньше `MIN_SIZE`. */
  export function hugSize(content: number, padding: Edges): number {
      return Math.max(content + padding.near + padding.far, MIN_SIZE);
  }
  ```
- [ ] 3. Запустить `node --test 'figma-plugin/src/render/components/scrollList/pagerForm.test.ts'` — `ℹ fail 0`
- [ ] 4. Проверки языка — как в задаче 2, шаг 4
- [ ] 5. Коммит «Расчёты пейджера ScrollList» — тест и код вместе

### Задача 6: отрисовщик ScrollList и строка реестра
- Создать: `figma-plugin/src/render/components/scrollList/frames.ts` — фреймы списка: содержимое, ячейки, их оси
- Создать: `figma-plugin/src/render/components/scrollList/list.ts` — список
- Создать: `figma-plugin/src/render/components/scrollList/grid.ts` — сетка
- Создать: `figma-plugin/src/render/components/scrollList/pager.ts` — пейджер
- Создать: `figma-plugin/src/render/components/scrollList/scrollList.ts` — отрисовщик
- Изменить: `figma-plugin/src/render/index.ts:3-14` — импорт и строка реестра

Тест: не применим — код с Figma API, проверяется в Figma (TS-TEST-2, сценарий «После завершения»); расчёты вынесены и покрыты в задачах 2–5.

- [ ] 1. `frames.ts`:
  ```ts
  // Фреймы `ScrollList`: содержимое `content`, ячейки с компонентом, отступы и длины по оси
  // (docs/project/figma/render.md, «Список», п. 1, 2).
  import { mark } from "../../../ids.ts";
  import { collapseEmpty, resizeKeepingFill, type Box } from "../../core/layout.ts";
  import type { Layout } from "../../core/model.ts";
  import type { Edges } from "../../core/pinned.ts";
  import type { Kept, RenderContext } from "../../drawing/component.ts";
  import type { CellMarks, WindowMarks } from "./marks.ts";

  type Sizing = "HUG" | "FILL" | "FIXED";

  /** `content` без элементов при сжатии: обнимает свои отступы по обеим осям (render.md, «Базовая модель», п. 4). */
  const HUG: Layout = { width: { sizing: "hug" }, height: { sizing: "hug" }, position: "flow" };

  /** Пишет метки слоя; пустое значение стирает прежнюю: `resetBody` метки не сбрасывает. */
  export function writeMarks(node: SceneNode, marks: Readonly<WindowMarks | CellMarks>): void {
      for (const [key, value] of Object.entries(marks)) mark(node, value, key);
  }

  /** Отступы слоя у начала и конца оси; `vertical` — ось по вертикали. */
  export function axisEdges(node: Box, vertical: boolean): Edges {
      return vertical
          ? { near: node.paddingTop, far: node.paddingBottom }
          : { near: node.paddingLeft, far: node.paddingRight };
  }

  /** Длина слоя по оси. */
  export function axisLength(node: Box, vertical: boolean): number {
      return vertical ? node.height : node.width;
  }

  /** Размеры слоя по оси `vertical` (`along`) и поперёк (`across`). */
  export function sizeAxes(node: FrameNode, vertical: boolean, along: Sizing, across: Sizing): void {
      node.layoutSizingVertical = vertical ? along : across;
      node.layoutSizingHorizontal = vertical ? across : along;
  }

  /** Длина слоя по оси FIXED; растянутое поперёк остаётся растянутым. */
  export function fixAxis(node: FrameNode, vertical: boolean, length: number): void {
      resizeKeepingFill(node, vertical ? node.width : length, vertical ? length : node.height);
      if (vertical) node.layoutSizingVertical = "FIXED";
      else node.layoutSizingHorizontal = "FIXED";
  }

  /** Фрейм `content` в окне: прежний или новый, сброшенный, без заливки; прежние ячейки — по местам. */
  export async function drawContent(root: Box, kept: Kept, ctx: RenderContext) {
      const content = ctx.take(kept, "content", "FRAME", () => figma.createFrame());
      const cells = await ctx.layers(content);
      ctx.attach(root, content);
      content.name = "content";
      content.fills = [];
      return { content, cells };
  }

  /** Лишние ячейки удаляются; `content` без элементов обнимает свои отступы. */
  export function finishContent(content: FrameNode, cells: Kept, ctx: RenderContext): void {
      ctx.drop(cells);
      collapseEmpty(content, HUG);
  }

  /** Ячейка: номер в модели, метки, ось, выравнивание компонента поперёк оси, компонент, путь и вставка в `content`. */
  export type CellSpec = {
      readonly index: number;
      readonly marks: CellMarks;
      readonly vertical: boolean;
      readonly counter: "MIN" | "CENTER" | "MAX";
      readonly component: unknown;
      readonly path: string;
      /** Вставляет ячейку в `content`: в список — последней, в сетку — на место до расстановки. */
      readonly insert: (cell: FrameNode) => void;
  };

  /**
   * Ячейка с местом `children[<номер>]` (п. 2): имя и метки элемента, Auto Layout по оси, вдоль оси HUG, поперёк FILL;
   * внутри компонент с местом `component`, прежние слои ячейки без места в модели удаляются.
   */
  export async function drawCell(cells: Kept, spec: CellSpec, ctx: RenderContext): Promise<FrameNode> {
      const cell = ctx.take(cells, `children[${spec.index}]`, "FRAME", () => figma.createFrame());
      const inner = await ctx.layers(cell);
      spec.insert(cell);
      cell.name = spec.marks.element;
      cell.fills = [];
      writeMarks(cell, spec.marks);
      cell.layoutMode = spec.vertical ? "VERTICAL" : "HORIZONTAL";
      cell.primaryAxisAlignItems = "MIN";
      cell.counterAxisAlignItems = spec.counter;
      cell.layoutPositioning = "AUTO";
      sizeAxes(cell, spec.vertical, "HUG", "FILL");
      await ctx.draw(spec.component, cell, inner, spec.path, "component");
      ctx.drop(inner);
      return cell;
  }
  ```
- [ ] 2. `list.ts`:
  ```ts
  // Список `vertical`, `horizontal`: `content` — Auto Layout по оси, ячейки элементов, доля окна и положение
  // (docs/project/figma/render.md, «Список», п. 3–5).
  import { SPACING } from "../../../ids.ts";
  import type { Box } from "../../core/layout.ts";
  import { applyPadding } from "../../core/padding.ts";
  import { NO_EDGES } from "../../core/pinned.ts";
  import type { Kept, RenderContext } from "../../drawing/component.ts";
  import { assignScale } from "../../foundation/scale.ts";
  import { CONSTRAINT } from "../containerForm.ts";
  import { axisEdges, axisLength, drawCell, drawContent, finishContent, fixAxis, sizeAxes } from "./frames.ts";
  import { fractionLength, fractionValid, hugs, listAlign, listOrder, room } from "./listForm.ts";
  import { cellMarks } from "./marks.ts";
  import type { ListCell, ListContent, ListElement, ScrollListModel } from "./model.ts";

  /** Вид списка и его значение. */
  export type ListSpec = { readonly vertical: boolean; readonly kind: "vertical" | "horizontal"; readonly list: ListContent };

  /** Ячейка с `viewportFraction`: размер считается после обхода (п. 5). */
  type Fraction = { readonly cell: FrameNode; readonly fraction: number };

  function elementOf(element: ListElement): ["header" | "item", ListCell] {
      return "header" in element ? ["header", element.header] : ["item", element.item];
  }

  /** Ячейки в порядке слоёв (у `reversed` — обратном); ячейки с долей окна — для раскладки. */
  async function drawCells(content: FrameNode, cells: Kept, spec: ListSpec, ctx: RenderContext): Promise<Fraction[]> {
      const children = spec.list.children ?? [];
      const fractions: Fraction[] = [];
      for (const index of listOrder(children.length, spec.list.reversed)) {
          const [element, data] = elementOf(children[index]);
          const { viewportFraction } = data;
          // oxlint-disable-next-line no-await-in-loop -- ячейки рисуются по порядку: порядок слоёв — порядок модели
          const cell = await drawCell(
              cells,
              {
                  index,
                  marks: cellMarks(element, { viewportFraction }),
                  vertical: spec.vertical,
                  counter: CONSTRAINT[spec.list.alignment],
                  component: data.component,
                  path: `${ctx.at}.content.${spec.kind}.children[${index}].${element}.component`,
                  insert: (node) => {
                      ctx.attach(content, node);
                  },
              },
              ctx,
          );
          if (viewportFraction !== undefined) fractions.push({ cell, fraction: viewportFraction });
      }
      return fractions;
  }

  /**
   * Раскладка после обхода: ячейки с долей окна — доля места окна без отступов и `contentPadding` (у окна `hug` вдоль
   * оси — по компоненту), затем положение содержимого вдоль оси окна (п. 4, 5). Удалённое после сбоя окно не трогается.
   */
  function placeList(root: Box, content: FrameNode, fractions: readonly Fraction[], spec: ListSpec, hug: boolean, ctx: RenderContext) {
      if (root.removed) return;
      const { vertical } = spec;
      const window = axisLength(root, vertical);
      const padding = axisEdges(root, vertical);
      if (!hug) {
          const space = room(window, padding, axisEdges(content, vertical));
          for (const { cell, fraction } of fractions) {
              if (!fractionValid(fraction)) ctx.warn(`viewportFraction ${fraction} вне 0 < значение ≤ 1`);
              fixAxis(cell, vertical, fractionLength(space, fraction));
          }
      }
      root.primaryAxisAlignItems = listAlign({
          hug,
          content: axisLength(content, vertical),
          inner: room(window, padding, NO_EDGES),
          reversed: spec.list.reversed,
          position: spec.list.position,
      });
  }

  /** Список: окно по `position`, `content` с `contentPadding` и `gap` — поперёк FILL (у окна `hug` — HUG), вдоль HUG. */
  export async function drawList(root: Box, model: ScrollListModel, spec: ListSpec, kept: Kept, ctx: RenderContext) {
      const { vertical, list } = spec;
      root.primaryAxisAlignItems = CONSTRAINT[list.position];
      root.counterAxisAlignItems = "MIN";
      const { content, cells } = await drawContent(root, kept, ctx);
      content.layoutMode = vertical ? "VERTICAL" : "HORIZONTAL";
      content.primaryAxisAlignItems = "MIN";
      content.counterAxisAlignItems = "MIN";
      applyPadding(ctx, content, model.contentPadding);
      assignScale(ctx, content, "itemSpacing", SPACING, list.gap);
      content.layoutPositioning = "AUTO";
      const hug = hugs(model.layout, vertical);
      sizeAxes(content, vertical, "HUG", hug.across ? "HUG" : "FILL");
      const fractions = await drawCells(content, cells, spec, ctx);
      finishContent(content, cells, ctx);
      ctx.arrange(() => {
          placeList(root, content, fractions, spec, hug.along, ctx);
      });
  }
  ```
- [ ] 3. `grid.ts`:
  ```ts
  // Сетка `verticalGrid`, `horizontalGrid`: `content` — Auto Layout `GRID` с явной расстановкой ячеек
  // (docs/project/figma/render.md, «Список», п. 6–8).
  import { SIZE, SPACING } from "../../../ids.ts";
  import type { Box } from "../../core/layout.ts";
  import { applyPadding } from "../../core/padding.ts";
  import { NO_EDGES } from "../../core/pinned.ts";
  import type { Kept, RenderContext } from "../../drawing/component.ts";
  import { assignScale } from "../../foundation/scale.ts";
  import { axisEdges, axisLength, drawCell, drawContent, finishContent, sizeAxes } from "./frames.ts";
  import { cellSpan, gridPlan, trackCount, type GridPlan, type Tracks } from "./gridForm.ts";
  import { hugs, room } from "./listForm.ts";
  import { cellMarks } from "./marks.ts";
  import type { GridContent, GridElement, GridTracks, ScrollListModel, Span } from "./model.ts";

  /** Вид сетки, её значение и колонки (у `horizontalGrid` — строки). */
  export type GridSpec = {
      readonly vertical: boolean;
      readonly kind: "verticalGrid" | "horizontalGrid";
      readonly grid: GridContent;
      readonly tracks: GridTracks;
  };

  /** Нарисованная ячейка и её ширина в колонках (строках). */
  type GridCell = { readonly cell: FrameNode; readonly span: Span };

  function gridElementOf(element: GridElement) {
      return "header" in element
          ? { name: "header" as const, component: element.header.component, span: undefined }
          : { name: "item" as const, component: element.item.component, span: element.item.span };
  }

  /** Ячейки в порядке модели; до расстановки — по одной в строке (столбце), `span` меньше 1 — с сообщением (п. 7). */
  async function drawGridCells(content: FrameNode, cells: Kept, spec: GridSpec, ctx: RenderContext) {
      const drawn: GridCell[] = [];
      for (const [index, element] of (spec.grid.children ?? []).entries()) {
          const { name, component, span: modelSpan } = gridElementOf(element);
          const span = cellSpan(name, modelSpan);
          if (typeof span === "number" && span < 1) ctx.warn(`children[${index}]: span ${span} меньше 1, нарисован как 1`);
          // oxlint-disable-next-line no-await-in-loop -- ячейки рисуются по порядку: порядок слоёв — порядок модели
          const cell = await drawCell(
              cells,
              {
                  index,
                  marks: cellMarks(name, { span }),
                  vertical: spec.vertical,
                  counter: "MIN",
                  component,
                  path: `${ctx.at}.content.${spec.kind}.children[${index}].${name}.component`,
                  insert: (node) => {
                      content.appendChildAt(node, spec.vertical ? index : 0, spec.vertical ? 0 : index);
                  },
              },
              ctx,
          );
          drawn.push({ cell, span });
      }
      return drawn;
  }

  /** Колонки (строки) для расчёта: `adaptive` — величина `Size` в пунктах; `fixed` меньше 1 — с сообщением (п. 7). */
  function tracksOf(spec: GridSpec, ctx: RenderContext): Tracks {
      const { tracks } = spec;
      if ("adaptive" in tracks) return { adaptive: ctx.tokens.number(SIZE, tracks.adaptive) };
      if (tracks.fixed < 1) ctx.warn(`${spec.vertical ? "columns" : "rows"} ${tracks.fixed} меньше 1, нарисовано как 1`);
      return { fixed: tracks.fixed };
  }

  /**
   * Прежние ячейки стоят на старых местах со старыми `span`, а Figma не ставит ячейку на занятое место: до вставки их
   * `span` сбрасывается в 1, а сами они уходят по одной за первые `count` линий вдоль оси.
   */
  function parkKept(content: FrameNode, cells: Kept, vertical: boolean, count: number): void {
      const kept = [...cells.values()].filter((node): node is FrameNode => node.type === "FRAME");
      for (const node of kept) {
          node.gridRowSpan = 1;
          node.gridColumnSpan = 1;
      }
      const lines = Math.max(vertical ? content.gridRowCount : content.gridColumnCount, count);
      if (vertical) content.gridRowCount = lines + kept.length;
      else content.gridColumnCount = lines + kept.length;
      for (const [index, node] of kept.entries()) {
          node.setGridChildPosition(vertical ? lines + index : 0, vertical ? 0 : lines + index);
      }
  }

  /** Дорожки вдоль оси — HUG: у `content` с HUG вдоль оси дорожки FLEX недопустимы (`GridTrackSize.type`). */
  function hugTracksAlong(content: FrameNode, vertical: boolean): void {
      for (const track of vertical ? content.gridRowSizes : content.gridColumnSizes) track.type = "HUG";
  }

  /** Figma не ставит ячейку на занятое место: сначала все ячейки уходят в свободные строки ниже сетки. */
  function parkCells(content: FrameNode, plan: GridPlan<GridCell>): void {
      const parking = Math.max(content.gridRowCount, plan.rows);
      content.gridRowCount = parking + plan.items.length;
      if (content.gridColumnCount < plan.columns) content.gridColumnCount = plan.columns;
      for (const [index, { item }] of plan.items.entries()) {
          item.cell.gridRowSpan = 1;
          item.cell.gridColumnSpan = 1;
          item.cell.setGridChildPosition(parking + index, 0);
      }
  }

  /**
   * Расстановка после обхода (п. 6–8): число колонок — заданное или по размеру `content` поперёк оси без отступов;
   * ячейки на местах; дорожки поперёк оси — FLEX (у `hug` — HUG), вдоль — HUG.
   */
  function placeGrid(content: FrameNode, drawn: readonly GridCell[], vertical: boolean, tracks: Tracks): void {
      if (content.removed || drawn.length === 0) return;
      const space = room(axisLength(content, !vertical), axisEdges(content, !vertical), NO_EDGES);
      const gap = vertical ? content.gridColumnGap : content.gridRowGap;
      const plan = gridPlan(drawn, trackCount(tracks, space, gap), vertical);
      const acrossHug = (vertical ? content.layoutSizingHorizontal : content.layoutSizingVertical) === "HUG";
      if (vertical) content.layoutSizingVertical = "FIXED";
      else content.layoutSizingHorizontal = "FIXED";
      parkCells(content, plan);
      for (const { item, place } of plan.items) {
          item.cell.setGridChildPosition(place.row, place.column);
          item.cell.gridRowSpan = place.rowSpan;
          item.cell.gridColumnSpan = place.columnSpan;
      }
      content.gridRowCount = plan.rows;
      content.gridColumnCount = plan.columns;
      for (const track of vertical ? content.gridColumnSizes : content.gridRowSizes) track.type = acrossHug ? "HUG" : "FLEX";
      hugTracksAlong(content, vertical);
      if (vertical) content.layoutSizingVertical = "HUG";
      else content.layoutSizingHorizontal = "HUG";
  }

  /** Сетка: окно у начала, `content` — `GRID` `MANUAL` с `contentPadding`, промежутками `Spacing` и ячейками. */
  export async function drawGrid(root: Box, model: ScrollListModel, spec: GridSpec, kept: Kept, ctx: RenderContext) {
      const { vertical, grid } = spec;
      root.primaryAxisAlignItems = "MIN";
      root.counterAxisAlignItems = "MIN";
      const { content, cells } = await drawContent(root, kept, ctx);
      content.layoutMode = "GRID";
      content.gridAutoTracks = "NONE";
      content.gridItemsPositioning = "MANUAL";
      applyPadding(ctx, content, model.contentPadding);
      assignScale(ctx, content, "gridRowGap", SPACING, grid.rowGap);
      assignScale(ctx, content, "gridColumnGap", SPACING, grid.columnGap);
      content.layoutPositioning = "AUTO";
      parkKept(content, cells, vertical, Math.max(grid.children?.length ?? 0, 1));
      const drawn = await drawGridCells(content, cells, spec, ctx);
      hugTracksAlong(content, vertical);
      sizeAxes(content, vertical, "HUG", hugs(model.layout, vertical).across ? "HUG" : "FILL");
      finishContent(content, cells, ctx);
      const tracks = tracksOf(spec, ctx);
      ctx.arrange(() => {
          placeGrid(content, drawn, vertical, tracks);
      });
  }
  ```
- [ ] 4. `pager.ts`:
  ```ts
  // Пейджер `verticalPager`, `horizontalPager`: окно без Auto Layout, `content` — Auto Layout по оси со страницами,
  // сдвинутый к показанной странице (docs/project/figma/render.md, «Список», п. 9, 10).
  import { SPACING } from "../../../ids.ts";
  import { resizeKeepingFill, type Box } from "../../core/layout.ts";
  import { applyPadding } from "../../core/padding.ts";
  import { NO_EDGES } from "../../core/pinned.ts";
  import type { Kept, RenderContext } from "../../drawing/component.ts";
  import { assignScale } from "../../foundation/scale.ts";
  import { axisEdges, axisLength, drawCell, drawContent, finishContent, fixAxis, sizeAxes } from "./frames.ts";
  import { hugs, room, type Hugs } from "./listForm.ts";
  import { cellMarks } from "./marks.ts";
  import type { PagerContent, ScrollListModel } from "./model.ts";
  import { hugSize, initialPageIssue, pagerStart, shownPage } from "./pagerForm.ts";

  /** Вид пейджера и его значение. */
  export type PagerSpec = {
      readonly vertical: boolean;
      readonly kind: "verticalPager" | "horizontalPager";
      readonly pager: PagerContent;
  };

  /** Раскладка пейджера: ось, показанная страница, оси окна с `hug`. */
  type PagerAxes = { readonly vertical: boolean; readonly shown: number; readonly hug: Hugs };

  /** Страницы `page` в порядке модели. */
  async function drawPages(content: FrameNode, cells: Kept, spec: PagerSpec, ctx: RenderContext) {
      const pages: FrameNode[] = [];
      for (const [index, component] of (spec.pager.children ?? []).entries()) {
          // oxlint-disable-next-line no-await-in-loop -- страницы рисуются по порядку: порядок слоёв — порядок модели
          const page = await drawCell(
              cells,
              {
                  index,
                  marks: cellMarks("page"),
                  vertical: spec.vertical,
                  counter: "MIN",
                  component,
                  path: `${ctx.at}.content.${spec.kind}.children[${index}]`,
                  insert: (node) => {
                      ctx.attach(content, node);
                  },
              },
              ctx,
          );
          pages.push(page);
      }
      return pages;
  }

  /** Окно по осям `hug` — `content` и отступы окна; FILL и FIXED остаются по модели. */
  function fitWindow(root: Box, content: FrameNode, axes: PagerAxes): void {
      const widthHug = axes.vertical ? axes.hug.across : axes.hug.along;
      const heightHug = axes.vertical ? axes.hug.along : axes.hug.across;
      const width = widthHug ? hugSize(content.width, axisEdges(root, false)) : root.width;
      const height = heightHug ? hugSize(content.height, axisEdges(root, true)) : root.height;
      resizeKeepingFill(root, width, height);
  }

  /**
   * Раскладка после обхода (п. 9, 10): страницы вдоль оси — окно без отступов и `contentPadding` (у окна `hug` вдоль
   * оси — по компоненту, без сдвига); `content` поперёк — окно без отступов и STRETCH (у окна `hug` — HUG); размер окна
   * по осям `hug`; `content` сдвинут к показанной странице.
   */
  function placePager(root: Box, content: FrameNode, pages: readonly FrameNode[], axes: PagerAxes): void {
      if (root.removed) return;
      const { vertical, hug } = axes;
      const page = room(axisLength(root, vertical), axisEdges(root, vertical), axisEdges(content, vertical));
      if (!hug.along) for (const node of pages) fixAxis(node, vertical, page);
      if (!hug.across) fixAxis(content, !vertical, room(axisLength(root, !vertical), axisEdges(root, !vertical), NO_EDGES));
      fitWindow(root, content, axes);
      const start = pagerStart(axisEdges(root, vertical).near, hug.along ? 0 : axes.shown, page, content.itemSpacing);
      content.x = vertical ? root.paddingLeft : start;
      content.y = vertical ? start : root.paddingTop;
      const across = hug.across ? "MIN" : "STRETCH";
      content.constraints = vertical ? { horizontal: across, vertical: "MIN" } : { horizontal: "MIN", vertical: across };
  }

  /**
   * Пейджер: `content` с `contentPadding` и `gap`, HUG по обеим осям до раскладки; `initialPage` вне страниц — с
   * сообщением.
   */
  export async function drawPager(root: Box, model: ScrollListModel, spec: PagerSpec, kept: Kept, ctx: RenderContext) {
      const { vertical, pager } = spec;
      const { content, cells } = await drawContent(root, kept, ctx);
      content.layoutMode = vertical ? "VERTICAL" : "HORIZONTAL";
      content.primaryAxisAlignItems = "MIN";
      content.counterAxisAlignItems = "MIN";
      applyPadding(ctx, content, model.contentPadding);
      assignScale(ctx, content, "itemSpacing", SPACING, pager.gap);
      sizeAxes(content, vertical, "HUG", "HUG");
      const pages = await drawPages(content, cells, spec, ctx);
      finishContent(content, cells, ctx);
      const issue = initialPageIssue(pager.initialPage, pages.length);
      if (issue !== undefined) ctx.warn(issue);
      const axes: PagerAxes = { vertical, shown: shownPage(pager.initialPage, pages.length), hug: hugs(model.layout, vertical) };
      ctx.arrange(() => {
          placePager(root, content, pages, axes);
      });
  }
  ```
- [ ] 5. `scrollList.ts`:
  ```ts
  // Отрисовка `ScrollList`: окно с полями базовой модели и содержимое — список, сетка или пейджер
  // (docs/project/figma/render.md, «Список»; docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
  import type { ComponentRenderer } from "../../drawing/component.ts";
  import { writeMarks } from "./frames.ts";
  import { drawGrid } from "./grid.ts";
  import { drawList } from "./list.ts";
  import { windowMarks } from "./marks.ts";
  import { scrollListModel, type ContentEntry } from "./model.ts";
  import { drawPager } from "./pager.ts";

  /** Раскладка окна: пейджер — фрейм без Auto Layout (п. 10), список и сетка — Auto Layout по оси прокрутки. */
  function windowMode(content: ContentEntry): "VERTICAL" | "HORIZONTAL" | "NONE" {
      if ("verticalPager" in content || "horizontalPager" in content) return "NONE";
      return "vertical" in content || "verticalGrid" in content ? "VERTICAL" : "HORIZONTAL";
  }

  /** `ScrollList`: всегда тело — окно с обрезкой и метками, внутри фрейм `content` с ячейками; Figma-компонента нет. */
  export const scrollList: ComponentRenderer = {
      name: "ScrollList",

      setup(frame, base) {
          frame.layoutMode = windowMode(scrollListModel(base).content);
      },

      /** Обрезка — после полей базовой модели: `applyBase` ставит её по `appearance`. */
      async content(root, base, kept, ctx) {
          const model = scrollListModel(base);
          const { content } = model;
          root.clipsContent = true;
          writeMarks(root, windowMarks(content));
          if ("vertical" in content) {
              await drawList(root, model, { vertical: true, kind: "vertical", list: content.vertical }, kept, ctx);
          } else if ("horizontal" in content) {
              await drawList(root, model, { vertical: false, kind: "horizontal", list: content.horizontal }, kept, ctx);
          } else if ("verticalGrid" in content) {
              const grid = content.verticalGrid;
              await drawGrid(root, model, { vertical: true, kind: "verticalGrid", grid, tracks: grid.columns }, kept, ctx);
          } else if ("horizontalGrid" in content) {
              const grid = content.horizontalGrid;
              await drawGrid(root, model, { vertical: false, kind: "horizontalGrid", grid, tracks: grid.rows }, kept, ctx);
          } else if ("verticalPager" in content) {
              await drawPager(root, model, { vertical: true, kind: "verticalPager", pager: content.verticalPager }, kept, ctx);
          } else {
              const pager = content.horizontalPager;
              await drawPager(root, model, { vertical: false, kind: "horizontalPager", pager }, kept, ctx);
          }
      },
  };
  ```
- [ ] 6. `index.ts`: после `import { pressable } from "./components/pressable.ts";` добавить `import { scrollList } from "./components/scrollList/scrollList.ts";`; строку 14 заменить:
  ```ts
  const REGISTRY: readonly ComponentRenderer[] = [text, image, badge, pressable, container, textField, scrollList];
  ```
- [ ] 7. Запустить `npm --prefix figma-plugin run format` (после правки) — переносит длинные строки кода шагов 1–5 по ширине 120; комментарии oxfmt не переносит — в коде плана они уже не длиннее 120
- [ ] 8. Проверки языка: `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0. Падение `max-lines-per-function` или `complexity` — вынести ветку в функцию того же файла, не глушить
- [ ] 9. Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [ ] 10. Коммит «Плагин Figma рисует ScrollList отрисовщиком из реестра»

### Задача 7: правила — папка на компонент и окно пейджера
- Изменить: `docs/project/architecture/figma-plugin.md:16,31` — `components/<имя>/`, главный файл `<имя>.ts`
- Изменить: `docs/project/contracts/new-component.md:9` — путь отрисовщика
- Изменить: `docs/project/figma/render.md:296-297,309,353-360` — окно пейджера без Auto Layout

Тест: не применим — документы; проверки языка не применимы.

- [ ] 1. `architecture/figma-plugin.md:16` — в строке `render/` заменить `` `components/` — отрисовщик компонента `` на:
  ```
  `components/<имя>/` — папка компонента: отрисовщик `<имя>.ts`, чистые расчёты и их тесты
  ```
- [ ] 2. `architecture/figma-plugin.md:31` — в конец пункта «Модель рисует только `render/`…» после «Чистые расчёты — отдельными файлами слоя с тестами (TS-TEST-2).» дописать:
  ```
   Компонент — своя папка `components/<имя>/` (COM-PKG-1): главный файл — `<имя>.ts`, не `index.ts` (`index.ts` — вход
    `render/`), расчёты — `<…>Form.ts` рядом; другой компонент импортируется из его папки. Отрисовщики, ещё лежащие в
    `components/` файлами, переносятся в папки отдельной задачей и до переноса импортируются как есть.
  ```
- [ ] 3. `contracts/new-component.md:9` — заменить `` `figma-plugin/src/render/components/<имя>.ts` `` на `` `figma-plugin/src/render/components/<имя>/<имя>.ts` `` и после «отрисовщик компонента (`ComponentRenderer`) и строка реестра.» вставить « Папка компонента — [Устройство плагина](../architecture/figma-plugin.md#правила).»
- [ ] 4. `figma/render.md:296-297` — строка «окно (корень)»: заменить «`layoutMode` по оси: `vertical`, `verticalGrid`, `verticalPager` — VERTICAL, остальные — HORIZONTAL.» на:
  ```
  `layoutMode` по оси: `vertical`, `verticalGrid` — VERTICAL, `horizontal`, `horizontalGrid` — HORIZONTAL; у пейджера — NONE (см. «Показ страницы» ниже).
  ```
  и в строке `contentPadding` (`render.md:297`) после «вдоль оси — HUG.» дописать « У пейджера поперёк оси — см. строку «пейджер».»
- [ ] 5. `figma/render.md:309` — строку «пейджер» заменить целиком:
  ```
  | пейджер | Окно — фрейм без Auto Layout, отступы окна — его поля `paddingLeft…`, привязанные к переменным `Spacing`. Фрейм `content` — Auto Layout по оси: вдоль оси HUG, поперёк — FIXED на окно без отступов и констрейнт STRETCH (у окна `hug` — HUG); сдвинут к странице `initialPage` (см. «Показ страницы» ниже); `gap` — `itemSpacing`. |
  ```
- [ ] 6. `figma/render.md:353-354` — в п. 9 заменить
  ```
     Страницы не следуют за ресайзом окна — нужна повторная отрисовка ([Общие правила](#общие-правила)). При `hug`
     окна вдоль оси окна нет: страницы обнимают компонент, содержимое остаётся в потоке, видны все страницы, сдвига нет.
  ```
  на
  ```
     Вдоль оси страницы не следуют за ресайзом окна — нужна повторная отрисовка ([Общие правила](#общие-правила)),
     поперёк — следуют за `content` (п. 10). При `hug` окна вдоль оси страницы обнимают компонент, видны все страницы,
     сдвига нет.
  ```
- [ ] 7. `figma/render.md:355-360` — п. 10 заменить целиком:
  ```
  10. **Показ страницы.** Окно пейджера — фрейм без Auto Layout, как наложение контейнера ([Контейнер](#контейнер),
      п. 3, 4): `content` стоит в нём на координатах, которые задаёт плагин. Окно показывает страницу `initialPage`,
      прижатую к числу страниц: `content` стоит в (`paddingLeft` − `initialPage` × (страница + `gap`), `paddingTop`), у
      `verticalPager` сдвиг — по y; страница стоит с отступом `contentPadding` от края окна, а при ненулевом
      `contentPadding` видны края соседних страниц. Сдвиг через отступы невозможен: Figma не принимает отрицательный
      `padding`. Вдоль оси констрейнт `content` — MIN; поперёк у окна не `hug` — STRETCH: при ресайзе окна поперёк
      `content` и страницы следуют за ним. Размер окна FILL и FIXED — по модели, по оси `hug` его считает плагин:
      `content` плюс отступы окна. `initialPage` меньше 0 или больше числа страниц плагин прижимает и сообщает о нём.
  ```
- [ ] 8. Проверить: `git grep -n "ABSOLUTE" -- docs/project/figma/render.md` — в разделе «Список» (строки 289–362) совпадений нет
- [ ] 9. Коммит «Правила: папка на компонент, окно пейджера без Auto Layout»

### Приёмка
- [ ] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [ ] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] Запустить `python3 tools/bundle.py` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] Что даёт этот PR — проверено: `REGISTRY` содержит `scrollList`, все шесть видов `content` разобраны в `scrollList.ts`
- [ ] Крайние случаи обработаны: пустой список, сетка, пейджер (`finishContent`, `placeGrid` без ячеек); `viewportFraction`, `span`, `fixed`, `initialPage` вне пределов — сообщения; окно, удалённое после сбоя, — без раскладки
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам
- [ ] Документация: `render.md` «Список», `architecture/figma-plugin.md`, `contracts/new-component.md` — задача 7

## Открыто
- нет

## После завершения
- Ручная проверка в Figma по `docs/project/figma/check.md` в открытом PR (ассистент собирает набор и плагин, пользователь рисует, ассистент сверяет через Figma MCP в PluginTest):
  1. `Components` — ScrollList без «не поддерживается», Figma-компонента нет, чеклист сокращённый; документация ScrollList дорисована.
  2. `#settings`, `#chat` (`vertical`) — окно Auto Layout VERTICAL, `clipsContent`, метка `ref`; отступы и `itemSpacing` `content` привязаны к `spacing/*`; ячейки `header`/`item` с меткой `element` и `slot = children[N]`; `#chat` — обратный порядок, прижато к концу, метка `reversed`.
  3. `#max` — `hug` × `hug`, ячейки поперёк по самой большой.
  4. `#carousel` — ячейка FIXED = (окно − `padding` − `contentPadding`) × доля, метка `viewportFraction`.
  5. `#gallery`, `#search` — `GRID` `MANUAL`, промежутки привязаны к `spacing/*`, колонки по ширине, `header`/`full` на строку, перенос `span`, метки `adaptive`, `span`.
  6. `#shelf` — `gridRowCount = fixed`, дорожки поперёк FLEX.
  7. `#onboarding`, `#videoFeed` — окно `NONE`, поля отступов привязаны, `content` HUG по оси и FIXED + STRETCH поперёк, страницы FIXED, сдвиг к `initialPage`, края соседей при `contentPadding`, ресайз копии во временном фрейме.
  8. Временный `samples/<случай>.json` (удаляется до коммита): пейджер `hug` вдоль оси и поперёк, `viewportFraction` 1.5, `span` 0, `fixed` 0, `initialPage` сверх числа страниц — сообщения в отчёте; сетка `adaptive` в Container-наложении с `hug` — порядок раскладки.
  9. Повторная отрисовка не множит слои; повторная отрисовка `#gallery`, `#search` — без «не отрисован до конца», ячейки на прежних местах со `span`; смена `vertical` ↔ `horizontalPager` обновляет тот же фрейм, метки прежнего вида стёрты, привязки сохраняются.
  10. `Screens`, `Presets`, документация Layout дорисованы, «не поддерживается» нет.
