# Container в реестре

**Цель:** плагин Figma рисует `Container` отрисовщиком из реестра новой отрисовки: строка, колонка и перенос — Auto Layout, наложение — фрейм без Auto Layout, раскладку которого считает плагин.
**Архитектура:** отрисовщик `components/container.ts` (`frame: true`) ставит раскладку в `setup` и рисует детей в `content`; у наложения он регистрирует шаг общего прохода раскладки. Проход (`drawing/run.ts`) выполняет шаги от вложенных узлов к родителям, до отложенных шагов `defer`. Раскладка наложения идёт по осям — сначала ширина, затем высота; расчёт одной оси — чистая функция `components/overlay.ts` с тестом.
**Стек:** TypeScript, Figma Plugin API, `node --test`, oxfmt, Oxlint.

---

## Ограничения
- Не трогать: `docs/project/figma/update.md` — метки `padding` нет, метки слоёв не меняются (журнал груминга, «Проектные решения»).
- Не трогать: `figma-plugin/src/render/core/padding.ts` — ветки для `NONE` нет: отступы наложения — поля фрейма с привязкой к `Spacing` (журнал груминга).
- Запасных путей нет: перенос и `BASELINE` ставятся по таблице «Контейнер» без перехвата; ветки `render.ts:956-976` из `2cc55c2` не переносятся (журнал груминга).
- Badge, TextField, ScrollList остаются «не поддерживается» до своих подзадач эпика #451.

## Обзор
- Что реализуется: строка `container` в `REGISTRY`; раскладка Container по таблице `render.md` «Контейнер»; раскладка наложения после обхода; общий проход раскладки «вложенные раньше родителей»; `setup` получает контекст и выполняется внутри `try`.
- Какую проблему решает, что даёт: после первого среза эпика #451 вместо Container выходит сообщение «компонент не поддерживается и не отрисован», а Container — основа большинства образцов и экранов. Теперь Container рисуется, наложение — так, как в Figma кладут слои друг на друга.
- Как встраивается: отрисовщик — по образцу `components/pressable.ts`; шаг раскладки — новый метод `arrange` контекста `RenderContext` рядом с `defer`; им же воспользуется ScrollList (#461).
- Критерии цели:
  - Container на всех страницах рисуется без «не поддерживается»;
  - строка, колонка, перенос — фреймы Auto Layout по таблице «Контейнер», `gap` и отступы привязаны к `spacing/*`;
  - наложение — фрейм `layoutMode = NONE`: дети в потоке на констрейнтах MIN/CENTER/MAX, с `fill` — STRETCH внутри отступов; размер `hug` — по детям и отступам, вложенное наложение раскладывается раньше родителя; высота считается после растяжения по ширине;
  - вложенный пресет в наложении стоит по `horizontal` и `vertical` (без `layout` — в потоке в размере экземпляра);
  - размер наложения меняется только по оси `hug`: ось `fixed` сохраняет размер и привязку к `size/*`;
  - отступы наложения — поля фрейма с привязкой к `Spacing`; `pinned` с `relativeTo: content` их учитывает;
  - неожиданный отказ Figma в раскладке строки, колонки или переноса (`setup`) даёт «<путь>: не отрисован до конца: <ошибка>», в раскладке наложения — «<путь>: не размещён: <ошибка>»; соседи рисуются дальше;
  - `render.md` и `mapping.md` описывают новое отображение;
  - тесты расчёта наложения и порядка прохода зелёные.

## Контекст
- Задействованные файлы:
  - `figma-plugin/src/render/index.ts:11` — `REGISTRY`
  - `figma-plugin/src/render/drawing/component.ts:19-38,46-47` — `RenderContext`, `setup`
  - `figma-plugin/src/render/drawing/body.ts:31-55` — `drawBody`: `setup` сейчас вне `try` (:42-43)
  - `figma-plugin/src/render/drawing/run.ts:46,68-79,102-111` — очередь `placements`, `env`, `place`
  - `figma-plugin/src/render/drawing/node.ts:14-28` — `context`
  - `figma-plugin/src/render/drawing/preset.ts:13,46` — вложенный пресет: `layout` необязателен, экземпляр без `padding` и `appearance`
  - `figma-plugin/src/render/core/layout.ts:52-68,87-105` — `pin` читает `paddingLeft…` родителя; `collapseEmpty` с сохранением FILL
  - `figma-plugin/src/render/core/pinned.ts` — `Placed`, `Edges`, `Constraint`, `MIN_SIZE`
  - `figma-plugin/src/render/components/text.ts:69-77` — `Text` с шириной `fill`: высота зависит от ширины
  - `figma-plugin/src/render/foundation/scale.ts:39` — `assignScale`
  - `figma-plugin/src/render/drawing/layers.ts:76-87` — `resetBody` снимает Auto Layout перед `setup`
  - `docs/project/figma/render.md:67-69,117-133`, `docs/project/figma/mapping.md:145-148`, `docs/project/figma/presets.md:72` («Вложенный пресет»)
- Паттерны: отрисовщик-фрейм — `components/pressable.ts` (модель с проверкой, `ctx.draw` с путём `${ctx.at}.…` и местом); чистый расчёт с тестом — `components/textForm.ts`, `core/pinned.ts`; `no-await-in-loop` с причиной — `drawing/indicators.ts:82`.
- Зависимости: слои `foundation/ ← core/ ← drawing/ ← components/`, `components/` берёт из `drawing/` только типы (`docs/project/architecture/figma-plugin.md:31`).

## Структура файлов
- Создать: `figma-plugin/src/render/drawing/nesting.ts` — порядок шагов раскладки по глубине узла; вход: `deepestFirst<T extends Nested>(steps: readonly T[]): T[]`
- Создать: `figma-plugin/src/render/drawing/nesting.test.ts` — вложенные раньше родителей, одна глубина — по порядку добавления
- Изменить: `figma-plugin/src/render/drawing/run.ts:46,102-111` — очередь шагов раскладки `arrange(at, step)`, проход до `placements`
- Изменить: `figma-plugin/src/render/drawing/component.ts:34-35,46-47` — `RenderContext.arrange(step)`; `setup(frame, model, ctx)`
- Изменить: `figma-plugin/src/render/drawing/node.ts:25` — `context` передаёт `arrange`
- Изменить: `figma-plugin/src/render/drawing/body.ts:31-55` — `setup` внутри `try`
- Создать: `figma-plugin/src/render/components/overlay.ts` — раскладка наложения по одной оси; вход: `overlayAxis<T extends OverlayItem>(axis: OverlayAxis, align: Align, items: readonly T[]): OverlayLine<T>`; таблица `CONSTRAINT`
- Создать: `figma-plugin/src/render/components/overlay.test.ts` — размер `hug`, `fill` → STRETCH, MIN/CENTER/MAX внутри отступов
- Изменить: `figma-plugin/src/render/core/layout.ts:52,87-105` — `resizeKeepingFill(frame, width, height)`, им пользуется `collapseEmpty`; комментарий `pin` — «поля фрейма»
- Создать: `figma-plugin/src/render/components/container.ts` — отрисовщик `Container`
- Изменить: `figma-plugin/src/render/index.ts:3-11` — строка `container` в `REGISTRY`
- Изменить: `docs/project/figma/render.md:67-69,128,133` — отступы наложения, строка `overlay`, пункты 3–5 «Контейнера»
- Изменить: `docs/project/figma/mapping.md:147-148` — причина, по которой у Container нет Figma-компонента

Итого 13 файлов (кроме плана) → 1 PR.

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.
- ⚠️ Задача 3, шаг 1: ради Oxlint `unicorn/consistent-function-scoping` два локальных хелпера `at` в тесте заменены одним `function at(align: Align): Placed[]` уровня модуля, в тест добавлен импорт типов `Align` и `Placed`; проверки (assert) не изменились. Блок теста в плане исправлен после выполнения, без остановки «⚠️ ошибка в плане» — отступление записано по правке П1 (журнал, находка В1).

## Обзор решения
- Подход и архитектура: подходы из груминга — «фрейм» (вариант А): строка, колонка, перенос — Auto Layout через `setup` в `container.ts`; `overlay` — фрейм `layoutMode = NONE`, дети на констрейнтах, координаты и `hug` считает плагин.
- Решения:
  - Порядок прохода — по глубине пути узла `at` (число `/`), а не по моменту регистрации: порядок не зависит от того, когда отрисовщик зарегистрировал шаг (до или после детей). Чистая функция `deepestFirst` проверяется тестом (решение плана, вопрос груминга «как тестировать порядок»).
  - Шаги раскладки выполняются до отложенных шагов `defer`: `pin`, слою наложения, сдвигу картинки и вырезу индикаторов нужен окончательный размер родителя.
  - Ребёнок с `fill`, который сам наложение, раскладывается раньше родителя: родитель растягивает его через `resize`, и внуки едут за своими констрейнтами. Второй проход сверху вниз не нужен.
  - Раскладка наложения — по осям по очереди: ширина (размер `hug`, растяжение, координаты), затем высота по заново прочитанным размерам детей. `Text` с шириной `fill` меняет высоту при растяжении (`components/text.ts:69-77`): иначе подпись `promoBanner` у нижнего края встала бы по высоте до растяжения (ревью плана, 2026-12-28).
  - Чистый расчёт — одна ось (`overlayAxis`): порядок осей задаёт код с Figma API в `container.ts`, тестом его не проверить (TS-TEST-2) — проверка в Figma, п. 4 «После завершения».
  - Центр в наложении — середина области внутри отступов: `(near + (size − far)) / 2`. Поэтому `placeHorizontal` из `core/pinned.ts` не переиспользуется: там центр считается от края фрейма. Переиспользуются его типы `Placed`, `Edges` и `MIN_SIZE`.
  - Таблица «положение → констрейнт» (`start`/`top` — MIN, `center` — CENTER, `end`/`bottom` — MAX) одна: `CONSTRAINT` из `overlay.ts`; `container.ts` строит из неё `primaryAxisAlignItems` и `counterAxisAlignItems` (ревью плана, 2026-12-28).
  - Размер фрейма наложения меняется только по оси `hug`: ось `fixed` задала модель (`assignScale` с привязкой к `Size`), её не трогаем. Сохраняет ли `resize` привязку другой оси — проверка в Figma, п. 7 (ревью плана, 2026-12-28).
  - Дети наложения — все нарисованные узлы: `layout` берётся у любой записи, где он есть; вложенный пресет без `layout` стоит в потоке в размере экземпляра (`presets.md`, «Вложенный пресет»; ревью плана, 2026-12-28).
  - Отступы наложения читаются из полей фрейма (`paddingLeft…`): `applyPadding` пишет их и у `NONE`, и `pin` уже читает именно их (`core/layout.ts:60-61`) — кода для этого менять не нужно (журнал груминга).
  - `resizeKeepingFill` выносится из `collapseEmpty` в `core/layout.ts`: правило «растянутое возвращается к FILL» живёт в одном месте (решено в плане, 2026-12-28).
  - `setup` получает `RenderContext`: привязке `gap` к `Spacing` (`assignScale`) нужны величины и канал сообщений.
- Как вписывается в систему: строка реестра; `drawing/` даёт общий шаг раскладки, ScrollList (#461) регистрирует в нём размеры страниц, адаптивные колонки и `viewportFraction`, своей очереди не заводит.
- Обратная совместимость: не нужна — Container сейчас не рисуется; `text.setup(frame)` с новым параметром совместим (лишний аргумент TypeScript допускает).
- Запасной: нет — подход проверен опытами груминга в PluginTest (слоты, отступы у `NONE`, перенос и `baseline`).
- Отклонено:
  - наложение — Auto Layout с детьми `ABSOLUTE`: нужна метка, чтобы отличать его от колонки с одними `pinned`; отступы детей не двигают, а `hug` всё равно считает плагин (журнал груминга);
  - Figma-компонент `Container` со слотом: в экземпляре не меняются раскладка, перенос и размер слота, получился бы variant на каждое сочетание и два слоя на модель (журнал груминга);
  - метка `padding` с числами у наложения: дублирует значение без привязки, требует двух веток в `padding.ts` и `pin`, новой метки в `render.md` и `update.md` (журнал груминга);
  - порядок прохода по моменту регистрации (FIFO): держится только на соглашении «регистрируй после детей», тестом не проверяется (в плане);
  - раскладка обеих осей за один проход: высота ребёнка, растянутого по ширине, читается до растяжения (ревью плана).

## Технические детали
- Структуры данных:
  - `Nested = { readonly at: string }`; очередь `arrangements: { at: string; step: () => void }[]` в `Run`.
  - `CONSTRAINT = { start: "MIN", top: "MIN", center: "CENTER", end: "MAX", bottom: "MAX" }`, `Align = keyof typeof CONSTRAINT`; `OverlayAxis = { size; hug; edges: Edges }`, `OverlayItem = { length; fill }`, `OverlayLine<T> = { size; items: { item: T; placed: Placed }[] }`, `OverlayAlignment = { horizontal: "start"|"center"|"end"; vertical: "top"|"center"|"bottom" }`.
  - В `container.ts`: `Child = { node: Box; layout: Layout | undefined }`, `Side` — ось фрейма: `horizontal`, поле размера, поля отступов.
- Параметры и форматы: глубина узла — `at.split("/").length` (`Container` — 1, `Container.children[0]/Image` — 2); место ребёнка — `children[<номер>]` (`update.md`, «Места слоёв»).
- Поток обработки: `drawBody` → `resetBody` (NONE) → `setup` (раскладка) → `applyBase` (размер, отступы, оформление) → `content` (дети по порядку; наложение регистрирует `arrange`) → `finishRoot`. После обхода `Run.place`: шаги раскладки `deepestFirst`, затем `placements` в порядке добавления. Шаг наложения: ось ширины (`overlayAxis` → размер фрейма по `hug` → дети: растяжение, `x`, констрейнт), затем ось высоты так же по новым размерам детей.
- Размер `hug` по оси: `max(самый длинный ребёнок в потоке без fill + near + far, MIN_SIZE)`; пустой — сумма отступов (как `collapseEmpty`). Положение: `fill` — `near`, длина `max(size − near − far, MIN_SIZE)`, STRETCH; иначе `near + (inner − length) × доля` (MIN — 0, CENTER — 0.5, MAX — 1).

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: плагин рисует Container из реестра
  - [x] Задача 1: порядок шагов раскладки — вложенные раньше родителей
  - [x] Задача 2: шаг раскладки в контексте и `setup` с контекстом внутри `try`
  - [x] Задача 3: расчёт раскладки наложения по оси
  - [x] Задача 4: отрисовщик Container в реестре
  - [x] Задача 5: отображение Container в `render.md` и `mapping.md`
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Проверка в Figma по `docs/project/figma/check.md` в открытом PR — сценарий в разделе «После завершения» ниже.

## PR 1: плагин рисует Container из реестра
**Объём:** `figma-plugin/src/render/drawing/` — проход раскладки и `setup` с контекстом; `figma-plugin/src/render/components/` — отрисовщик и расчёт наложения; `figma-plugin/src/render/core/layout.ts` — `resizeKeepingFill`; `figma-plugin/src/render/index.ts` — реестр; `docs/project/figma/` — отображение; ≈ 13 файлов

### Задача 1: порядок шагов раскладки — вложенные раньше родителей
- Создать: `figma-plugin/src/render/drawing/nesting.ts` — порядок шагов по глубине узла
- Создать: `figma-plugin/src/render/drawing/nesting.test.ts` — порядок по глубине и при равной глубине

- [x] 1. Тест: вложенные раньше родителей; одна глубина — в порядке добавления; пусто — пусто
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import { deepestFirst } from "./nesting.ts";

  const ROOT = { at: "Container" };
  const CHILD = { at: "Container.children[0]/Container" };
  const GRANDCHILD = { at: "Container.children[0]/Container.children[1]/Container" };
  const SIBLING = { at: "Container.children[1]/Pressable" };

  test("вложенные раньше родителей", () => {
      assert.deepEqual(deepestFirst([ROOT, CHILD, GRANDCHILD]), [GRANDCHILD, CHILD, ROOT]);
  });

  test("одна глубина — в порядке добавления", () => {
      assert.deepEqual(deepestFirst([SIBLING, ROOT, CHILD]), [SIBLING, CHILD, ROOT]);
  });

  test("без шагов — пусто", () => {
      assert.deepEqual(deepestFirst([]), []);
  });
  ```
- [x] 2. Минимальный код: группы по глубине от самой большой к 1, без `sort` (`unicorn/no-array-sort`; `toSorted` нет в `lib: es2020`)
  ```ts
  // Порядок шагов раскладки: вложенные узлы раньше родителей (docs/project/figma/render.md, «Контейнер», п. 3).

  /** Шаг с путём узла в модели, например `Container.children[0]/Image`. */
  export type Nested = { readonly at: string };

  /** Глубина узла: число компонентов в пути, разделённых `/`. */
  function depth(at: string): number {
      return at.split("/").length;
  }

  /** Шаги от самых вложенных узлов к корню; шаги одной глубины — в порядке добавления. */
  export function deepestFirst<T extends Nested>(steps: readonly T[]): T[] {
      const deepest = Math.max(0, ...steps.map((step) => depth(step.at)));
      const ordered: T[] = [];
      for (let level = deepest; level > 0; level -= 1) {
          ordered.push(...steps.filter((step) => depth(step.at) === level));
      }
      return ordered;
  }
  ```
- [x] 3. Запустить `npm --prefix figma-plugin run format` — код выхода 0
- [x] 4. Запустить `node --test figma-plugin/src/render/drawing/nesting.test.ts` — `ℹ fail 0`
- [x] 5. Запустить проверки языка: `npm --prefix figma-plugin run typecheck` — без вывода `tsc`; `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0, без вывода
- [x] 6. Коммит — тест и код вместе: «Порядок шагов раскладки: вложенные раньше родителей»

### Задача 2: шаг раскладки в контексте и `setup` с контекстом внутри `try`
- Изменить: `figma-plugin/src/render/drawing/run.ts:46,102-111` — очередь `arrangements`, метод `arrange`, проход до `placements`
- Изменить: `figma-plugin/src/render/drawing/component.ts:34-35,46-47` — `arrange` в `RenderContext`, `ctx` в `setup`
- Изменить: `figma-plugin/src/render/drawing/node.ts:25` — `arrange` в `context`
- Изменить: `figma-plugin/src/render/drawing/body.ts:31-55` — `setup` внутри `try`

Тест: не применим — код обращается к Figma API и состоянию обхода (TS-TEST-2); порядок проверяет тест задачи 1, поведение — проверка в Figma. Пока шагов раскладки никто не регистрирует, поведение не меняется.

- [x] 1. `run.ts`: импорт и очередь шагов раскладки
  ```ts
  import { deepestFirst } from "./nesting.ts";
  ```
  (рядом с импортом `./library.ts`, по алфавиту — после него), и после строки 46:
  ```ts
      private readonly arrangements: { at: string; step: () => void }[] = [];
  ```
- [x] 2. `run.ts`: метод `arrange` перед `place` и проход раскладки в `place` (замена строк 102-111)
  ```ts
      /** Шаг раскладки узла с путём `at`: после обхода, до отложенных шагов; вложенные узлы — раньше родителей. */
      arrange(at: string, step: () => void): void {
          this.arrangements.push({ at, step });
      }

      /**
       * Выполняет шаги раскладки от вложенных узлов к родителям, затем отложенные шаги в порядке добавления; сбой шага —
       * сообщение, остальные шаги выполняются.
       */
      place(): void {
          for (const { at, step } of [...deepestFirst(this.arrangements), ...this.placements]) {
              try {
                  step();
              } catch (error) {
                  this.warn(at, `не размещён: ${errorText(error)}`);
              }
          }
      }
  ```
- [x] 3. `component.ts`: метод контекста после `withInstances` (строки 34-35) и новая сигнатура `setup` (замена строк 46-47)
  ```ts
      /** Шаг раскладки корня: после обхода, до отложенных шагов `defer`; шаги вложенных узлов — раньше родителей. */
      arrange(step: () => void): void;
  ```
  ```ts
      /**
       * Раскладка корня тела до полей базовой модели; без неё — строка с содержимым по центру. Исключение оставляет тело
       * недорисованным с сообщением.
       */
      setup?(frame: FrameNode | ComponentNode, model: Base, ctx: RenderContext): void;
  ```
- [x] 4. `node.ts`: в `context` после `withInstances` (строка 25)
  ```ts
          arrange: (step) => {
              run.arrange(at, step);
          },
  ```
- [x] 5. `body.ts`: `setup` внутри `try` (замена строк 31-55 — комментарий и вся функция `drawBody`)
  ```ts
  /**
   * Рисует тело: фрейм на месте, метки, раскладка, поля базовой модели, содержимое, наложение, лишние слои, сжатие
   * пустого. Исключение в раскладке, полях базовой модели или содержимом оставляет фрейм недорисованным с меткой места и
   * сообщением: соседи рисуются дальше.
   */
  export async function drawBody(node: Drawn, ctx: RenderContext): Promise<FrameNode | ComponentNode> {
      const frame = bodyFrame(node);
      const kept = await resetBody(frame);
      place(node.spot.parent, frame);
      if (frame.type === "FRAME") frame.name = layerName(node.renderer.name, node.model.id);
      markPlace(frame, node.contract, node.model.id, node.key);
      const plain = shownOf(node.model, ctx);
      try {
          if (node.renderer.setup) node.renderer.setup(frame, node.model, ctx);
          else defaultSetup(frame);
          await applyBase(ctx, frame, node.model, plain, isAuto(node.spot.parent));
          await node.renderer.content(frame, node.model, kept, ctx);
      } catch (error) {
          ctx.warn(`не отрисован до конца: ${errorText(error)}`);
          return frame;
      }
      finishRoot(frame, plain, kept, ctx);
      collapseEmpty(frame, node.model.layout);
      return frame;
  }
  ```
- [x] 6. Запустить `npm --prefix figma-plugin run format` — код выхода 0
- [x] 7. Запустить проверки языка: `npm --prefix figma-plugin run typecheck` — без вывода `tsc`; `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0, без вывода
- [x] 8. Коммит: «Шаг раскладки в контексте отрисовщика, setup с контекстом внутри try»

### Задача 3: расчёт раскладки наложения по оси
- Создать: `figma-plugin/src/render/components/overlay.ts` — размер `hug` и положение детей по одной оси, таблица `CONSTRAINT`
- Создать: `figma-plugin/src/render/components/overlay.test.ts` — `hug`, `fill`, MIN/CENTER/MAX

- [x] 1. Тест
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import { MIN_SIZE, type Placed } from "../core/pinned.ts";
  import { overlayAxis, type Align, type OverlayAxis, type OverlayItem } from "./overlay.ts";

  const FIXED: OverlayAxis = { size: 100, hug: false, edges: { near: 10, far: 20 } };
  const HUG: OverlayAxis = { size: 1, hug: true, edges: { near: 4, far: 6 } };

  function item(length: number, fill = false): OverlayItem {
      return { length, fill };
  }

  test("hug — самый длинный ребёнок без fill и отступы", () => {
      assert.equal(overlayAxis(HUG, "start", [item(30), item(50), item(200, true)]).size, 60);
  });

  test("hug без детей — сумма отступов, без отступов — наименьший размер", () => {
      assert.equal(overlayAxis(HUG, "start", []).size, 10);
      const bare: OverlayAxis = { size: 1, hug: true, edges: { near: 0, far: 0 } };
      assert.equal(overlayAxis(bare, "top", []).size, MIN_SIZE);
  });

  test("не hug — размер фрейма не меняется", () => {
      assert.equal(overlayAxis(FIXED, "start", [item(300)]).size, 100);
  });

  test("fill — растянут на область внутри отступов, STRETCH", () => {
      const line = overlayAxis(FIXED, "end", [item(5, true)]);
      assert.deepEqual(
          line.items.map((entry) => entry.placed),
          [{ position: 10, length: 70, constraint: "STRETCH" }],
      );
  });

  test("fill в фрейме меньше отступов — наименьшая длина", () => {
      const tight: OverlayAxis = { size: 20, hug: false, edges: { near: 10, far: 20 } };
      const line = overlayAxis(tight, "start", [item(5, true)]);
      assert.deepEqual(
          line.items.map((entry) => entry.placed.length),
          [MIN_SIZE],
      );
  });

  function at(align: Align): Placed[] {
      return overlayAxis(FIXED, align, [item(30)]).items.map((entry) => entry.placed);
  }

  test("start, center, end — MIN, CENTER, MAX внутри отступов", () => {
      assert.deepEqual(at("start"), [{ position: 10, length: 30, constraint: "MIN" }]);
      assert.deepEqual(at("center"), [{ position: 30, length: 30, constraint: "CENTER" }]);
      assert.deepEqual(at("end"), [{ position: 50, length: 30, constraint: "MAX" }]);
  });

  test("top и bottom — как start и end", () => {
      assert.deepEqual(at("top"), [{ position: 10, length: 30, constraint: "MIN" }]);
      assert.deepEqual(at("bottom"), [{ position: 50, length: 30, constraint: "MAX" }]);
  });

  test("hug у центра — ребёнок по центру нового размера", () => {
      const line = overlayAxis(HUG, "center", [item(20), item(40)]);
      assert.equal(line.size, 50);
      assert.deepEqual(
          line.items.map((entry) => entry.placed.position),
          [14, 4],
      );
  });

  test("ребёнок возвращается вместе с положением, порядок сохраняется", () => {
      const first = { ...item(10), name: "first" };
      const second = { ...item(20), name: "second" };
      assert.deepEqual(
          overlayAxis(FIXED, "start", [first, second]).items.map((entry) => entry.item.name),
          ["first", "second"],
      );
  });
  ```
- [x] 2. Минимальный код
  ```ts
  // Раскладка наложения по одной оси: размер `hug` и положение детей в потоке
  // (docs/project/figma/render.md, «Контейнер», п. 3).
  import { MIN_SIZE, type Edges, type Placed } from "../core/pinned.ts";

  /** Констрейнт по положению у края или центра: `start`/`top` — MIN, `center` — CENTER, `end`/`bottom` — MAX. */
  export const CONSTRAINT = { start: "MIN", top: "MIN", center: "CENTER", end: "MAX", bottom: "MAX" } as const;

  /** Положение у края или центра (ContainerHorizontalAlignment.json, ContainerVerticalAlignment.json). */
  export type Align = keyof typeof CONSTRAINT;

  /** Положение детей наложения (contracts/components/container/definitions/ContainerOverlay.json). */
  export type OverlayAlignment = {
      readonly horizontal: "start" | "center" | "end";
      readonly vertical: "top" | "center" | "bottom";
  };

  /** Ось фрейма наложения: текущий размер, `hug` и отступы с ближнего и дальнего края. */
  export type OverlayAxis = { readonly size: number; readonly hug: boolean; readonly edges: Edges };

  /** Ребёнок в потоке по оси: длина и растяжение `fill`. */
  export type OverlayItem = { readonly length: number; readonly fill: boolean };

  /** Ось наложения: размер фрейма и дети с положением в том же порядке. */
  export type OverlayLine<T> = { readonly size: number; readonly items: { readonly item: T; readonly placed: Placed }[] };

  /** Доля свободного места перед ребёнком. */
  const SHARE = { MIN: 0, CENTER: 0.5, MAX: 1 } as const;

  /**
   * Раскладка наложения по оси: у `hug` размер — самый длинный ребёнок без `fill` и отступы, не меньше `MIN_SIZE`, иначе
   * текущий; ребёнок с `fill` растянут на область внутри отступов (STRETCH), остальные стоят в ней по `align`.
   */
  export function overlayAxis<T extends OverlayItem>(
      axis: OverlayAxis,
      align: Align,
      items: readonly T[],
  ): OverlayLine<T> {
      const { near, far } = axis.edges;
      const longest = Math.max(0, ...items.filter((item) => !item.fill).map((item) => item.length));
      const size = axis.hug ? Math.max(longest + near + far, MIN_SIZE) : axis.size;
      const inner = Math.max(size - near - far, MIN_SIZE);
      const constraint = CONSTRAINT[align];
      return {
          size,
          items: items.map((item) => ({
              item,
              placed: item.fill
                  ? { position: near, length: inner, constraint: "STRETCH" }
                  : { position: near + (inner - item.length) * SHARE[constraint], length: item.length, constraint },
          })),
      };
  }
  ```
- [x] 3. Запустить `npm --prefix figma-plugin run format` — код выхода 0
- [x] 4. Запустить `node --test figma-plugin/src/render/components/overlay.test.ts` — `ℹ fail 0`
- [x] 5. Запустить проверки языка: `npm --prefix figma-plugin run typecheck` — без вывода `tsc`; `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0, без вывода
- [x] 6. Коммит — тест и код вместе: «Расчёт раскладки наложения Container по оси»

### Задача 4: отрисовщик Container в реестре
- Изменить: `figma-plugin/src/render/core/layout.ts:52,87-105` — `resizeKeepingFill`, `collapseEmpty` через него, комментарий `pin`
- Создать: `figma-plugin/src/render/components/container.ts` — отрисовщик `Container`
- Изменить: `figma-plugin/src/render/index.ts:3-11` — строка `container` в `REGISTRY`

Тест: не применим — `container.ts` и `resizeKeepingFill` работают с узлами Figma (TS-TEST-2); расчёт оси проверен в задаче 3, порядок осей и остальное — проверка в Figma («После завершения»). `collapseEmpty` меняется без изменения поведения.

- [x] 1. `core/layout.ts`: комментарий `pin` (строка 52)
  ```ts
  /** Координаты и констрейнты закреплённого слоя; отступы родителя — из его полей при `relativeTo: content`. */
  ```
- [x] 2. `core/layout.ts`: `resizeKeepingFill` перед `collapseEmpty` и `collapseEmpty` через него (замена строк 87-105)
  ```ts
  /** Новый размер корня; растянутое по оси (FILL) остаётся растянутым: изменение размера фиксирует оба измерения. */
  export function resizeKeepingFill(frame: Box, width: number, height: number): void {
      if (width === frame.width && height === frame.height) return;
      const horizontal = frame.layoutSizingHorizontal;
      const vertical = frame.layoutSizingVertical;
      frame.resize(width, height);
      if (horizontal === "FILL") frame.layoutSizingHorizontal = "FILL";
      if (vertical === "FILL") frame.layoutSizingVertical = "FILL";
  }

  /**
   * Пустой фрейм с Auto Layout в Figma не сжимается по содержимому: при `hug` его размер по оси — сумма отступов, как на
   * платформах (docs/project/figma/render.md, «Базовая модель», п. 4).
   */
  export function collapseEmpty(frame: Box, layout: Layout): void {
      const flowing = frame.children.some((n) => !("layoutPositioning" in n) || n.layoutPositioning === "AUTO");
      if (frame.layoutMode === "NONE" || flowing) return;
      const width =
          layout.width.sizing === "hug" ? Math.max(frame.paddingLeft + frame.paddingRight, MIN_SIZE) : frame.width;
      const height =
          layout.height.sizing === "hug" ? Math.max(frame.paddingTop + frame.paddingBottom, MIN_SIZE) : frame.height;
      resizeKeepingFill(frame, width, height);
  }
  ```
- [x] 3. Создать `components/container.ts`
  ```ts
  // Отрисовка `Container`: фрейм с раскладкой детей — Auto Layout строкой, колонкой, с переносом или наложение без него
  // (docs/project/figma/render.md, «Контейнер»; docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
  import { SPACING } from "../../ids.ts";
  import { resizeKeepingFill, type Box } from "../core/layout.ts";
  import { firstEntry, isRecord, type Base, type Layout } from "../core/model.ts";
  import type { Placed } from "../core/pinned.ts";
  import type { ComponentRenderer, RenderContext } from "../drawing/component.ts";
  import { assignScale } from "../foundation/scale.ts";
  import type { Token } from "../foundation/token.ts";
  import { CONSTRAINT, overlayAxis, type Align, type OverlayAlignment } from "./overlay.ts";

  /** Выравнивание поперёк оси (`alignment`): как положение, `baseline` — BASELINE, в том числе с переносом. */
  const ALIGNMENT = { ...CONSTRAINT, baseline: "BASELINE" } as const;

  /** Распределение вдоль оси (ContainerHorizontalDistribution.json, ContainerVerticalDistribution.json). */
  type Distribution = { packed: { gap: Token; position: Align } } | "spaceBetween";
  /** Распределение строк или колонок (ContainerLineDistribution.json). */
  type LineDistribution = { packed: { gap: Token } } | "spaceBetween";
  /** Строка или колонка (ContainerHorizontal.json, ContainerVertical.json). */
  type Line = { alignment: keyof typeof ALIGNMENT; distribution: Distribution };
  /** Строка или колонка с переносом (ContainerHorizontalWrap.json, ContainerVerticalWrap.json). */
  type Wrapped = Line & { lineDistribution: LineDistribution };
  /** Способ расположения детей (ContainerArrangement.json). */
  type Arrangement =
      | { horizontal: Line }
      | { vertical: Line }
      | { horizontalWrap: Wrapped }
      | { verticalWrap: Wrapped }
      | { overlay: OverlayAlignment };
  /** Модель `Container` (contracts/components/container/Container.json). */
  type ContainerModel = Base & { arrangement: Arrangement; children?: unknown[] };

  /** Нарисованный ребёнок и его `layout`; у вложенного пресета `layout` может не быть (docs/project/figma/presets.md). */
  type Child = { node: Box; layout: Layout | undefined };

  /** Ось фрейма наложения: поле размера и поля отступов у ближнего и дальнего края. */
  type Side = {
      readonly horizontal: boolean;
      readonly size: "width" | "height";
      readonly near: "paddingLeft" | "paddingTop";
      readonly far: "paddingRight" | "paddingBottom";
  };

  const HORIZONTAL: Side = { horizontal: true, size: "width", near: "paddingLeft", far: "paddingRight" };
  const VERTICAL: Side = { horizontal: false, size: "height", near: "paddingTop", far: "paddingBottom" };

  function isContainerModel(model: Base): model is ContainerModel {
      return isRecord(model.arrangement) && (model.children === undefined || Array.isArray(model.children));
  }

  function containerModel(model: Base): ContainerModel {
      if (!isContainerModel(model)) throw new TypeError("модель Container без arrangement");
      return model;
  }

  function isLayout(value: unknown): value is Layout {
      return isRecord(value) && isRecord(value.width) && isRecord(value.height);
  }

  /** `layout` записи ребёнка: у компонента — всегда, у вложенного пресета — если задан. */
  function layoutOf(entry: unknown): Layout | undefined {
      const data = firstEntry(entry)?.[1];
      return isRecord(data) && isLayout(data.layout) ? data.layout : undefined;
  }

  /** Строка или колонка без переноса: направление, выравнивание поперёк оси, распределение вдоль оси. */
  function setupLine(frame: FrameNode | ComponentNode, mode: "HORIZONTAL" | "VERTICAL", line: Line, ctx: RenderContext) {
      frame.layoutMode = mode;
      frame.layoutWrap = "NO_WRAP";
      frame.counterAxisAlignItems = ALIGNMENT[line.alignment];
      if (line.distribution === "spaceBetween") {
          frame.itemSpacing = 0;
          frame.primaryAxisAlignItems = "SPACE_BETWEEN";
      } else {
          assignScale(ctx, frame, "itemSpacing", SPACING, line.distribution.packed.gap);
          frame.primaryAxisAlignItems = CONSTRAINT[line.distribution.packed.position];
      }
  }

  /** С переносом: как строка или колонка, `WRAP` и распределение строк (колонок); запасных путей нет (п. 5). */
  function setupWrap(
      frame: FrameNode | ComponentNode,
      mode: "HORIZONTAL" | "VERTICAL",
      wrapped: Wrapped,
      ctx: RenderContext,
  ) {
      setupLine(frame, mode, wrapped, ctx);
      frame.layoutWrap = "WRAP";
      if (wrapped.lineDistribution === "spaceBetween") {
          frame.counterAxisAlignContent = "SPACE_BETWEEN";
      } else {
          frame.counterAxisAlignContent = "AUTO";
          assignScale(ctx, frame, "counterAxisSpacing", SPACING, wrapped.lineDistribution.packed.gap);
      }
  }

  /** Растянутый слой с Auto Layout возвращает HUG по осям `hug`: изменение размера фиксирует оба измерения. */
  function keepHug({ node, layout }: Child): void {
      if (layout === undefined || node.layoutMode === "NONE") return;
      if (layout.width.sizing === "hug") node.layoutSizingHorizontal = "HUG";
      if (layout.height.sizing === "hug") node.layoutSizingVertical = "HUG";
  }

  /** Ребёнок на месте по оси: растянутый получает длину по этой оси, затем координата и констрейнт оси. */
  function placeChild(child: Child, placed: Placed, side: Side): void {
      const { node } = child;
      if (placed.constraint === "STRETCH") {
          if (side.horizontal) node.resize(placed.length, node.height);
          else node.resize(node.width, placed.length);
          keepHug(child);
      }
      if (side.horizontal) {
          node.x = placed.position;
          node.constraints = { ...node.constraints, horizontal: placed.constraint };
      } else {
          node.y = placed.position;
          node.constraints = { ...node.constraints, vertical: placed.constraint };
      }
  }

  /**
   * Раскладка наложения по оси: размер `hug` по детям и отступам — полям фрейма (п. 4), только по оси `hug`: ось `fixed`
   * сохраняет размер и привязку к `Size`; затем дети на местах. Размеры детей читаются заново на каждой оси.
   */
  function layoutAlong(frame: Box, layout: Layout, side: Side, align: Align, flow: readonly Child[]): void {
      const hug = layout[side.size].sizing === "hug";
      const edges = { near: frame[side.near], far: frame[side.far] };
      const items = flow.map((child) => ({
          child,
          length: child.node[side.size],
          fill: child.layout?.[side.size].sizing === "fill",
      }));
      const line = overlayAxis({ size: frame[side.size], hug, edges }, align, items);
      if (hug && side.horizontal) resizeKeepingFill(frame, line.size, frame.height);
      if (hug && !side.horizontal) resizeKeepingFill(frame, frame.width, line.size);
      for (const { item, placed } of line.items) placeChild(item.child, placed, side);
  }

  /**
   * Раскладка наложения после обхода (п. 3): сначала ширина, затем высота — растянутый по ширине ребёнок (текст с
   * `fill`) меняет высоту. Дети в потоке — с `position = flow` и вложенные пресеты без `layout`. Слой, удалённый после
   * сбоя, не размещается.
   */
  function layoutOverlay(frame: Box, layout: Layout, alignment: OverlayAlignment, children: readonly Child[]): void {
      if (frame.removed) return;
      const flow = children.filter(
          (child) => !child.node.removed && (child.layout === undefined || child.layout.position === "flow"),
      );
      layoutAlong(frame, layout, HORIZONTAL, alignment.horizontal, flow);
      layoutAlong(frame, layout, VERTICAL, alignment.vertical, flow);
  }

  /** `Container`: всегда тело — фрейм с раскладкой по `arrangement`, дети в порядке модели (первый — нижний слой). */
  export const container: ComponentRenderer = {
      name: "Container",
      frame: true,

      /** Раскладка по таблице «Контейнер»: наложение — фрейм без Auto Layout. */
      setup(frame, base, ctx) {
          const { arrangement } = containerModel(base);
          if ("overlay" in arrangement) frame.layoutMode = "NONE";
          else if ("horizontal" in arrangement) setupLine(frame, "HORIZONTAL", arrangement.horizontal, ctx);
          else if ("vertical" in arrangement) setupLine(frame, "VERTICAL", arrangement.vertical, ctx);
          else if ("horizontalWrap" in arrangement) setupWrap(frame, "HORIZONTAL", arrangement.horizontalWrap, ctx);
          else setupWrap(frame, "VERTICAL", arrangement.verticalWrap, ctx);
      },

      async content(root, base, kept, ctx) {
          const model = containerModel(base);
          const children: Child[] = [];
          for (const [index, entry] of (model.children ?? []).entries()) {
              const slot = `children[${index}]`;
              // oxlint-disable-next-line no-await-in-loop -- дети рисуются по порядку модели: порядок слоёв — порядок модели
              const node = await ctx.draw(entry, root, kept, `${ctx.at}.${slot}`, slot);
              if (node !== undefined) children.push({ node, layout: layoutOf(entry) });
          }
          const { arrangement } = model;
          if (!("overlay" in arrangement)) return;
          const { overlay } = arrangement;
          ctx.arrange(() => {
              layoutOverlay(root, model.layout, overlay, children);
          });
      },
  };
  ```
- [x] 4. `index.ts`: импорт после строки 2 и строка реестра (строка 11)
  ```ts
  import { container } from "./components/container.ts";
  ```
  ```ts
  const REGISTRY: readonly ComponentRenderer[] = [text, image, pressable, container];
  ```
- [x] 5. Запустить `npm --prefix figma-plugin run format` — код выхода 0
- [x] 6. Запустить проверки языка: `npm --prefix figma-plugin run typecheck` — без вывода `tsc`; `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0, без вывода
- [x] 7. Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] 8. Коммит: «Плагин Figma рисует Container отрисовщиком из реестра»

### Задача 5: отображение Container в `render.md` и `mapping.md`
- Изменить: `docs/project/figma/render.md:67-69,128,133` — отступы наложения, строка `overlay`, пункты 3–5
- Изменить: `docs/project/figma/mapping.md:147-148` — причина без Figma-компонента

Тест: не применим — текст документации; проверка формата — `validate.py`.

- [x] 1. `render.md`, «Базовая модель», п. 1 (строки 67-69) — заменить на:
  ```markdown
  1. При `relativeTo: content` плагин прибавляет к смещению `padding` родителя: в Figma абсолютные дети отсчитываются от
     края фрейма. Отступы родителя берутся из его полей `paddingLeft…`, в том числе у раскладки `overlay` (фрейм без
     Auto Layout, [Контейнер](#контейнер)).
  ```
- [x] 2. `render.md`, «Контейнер», строка таблицы `overlay` (строка 128) — заменить на:
  ```markdown
  | `overlay` | `layoutMode = NONE`. Дети с `position = flow` получают констрейнты по `horizontal` и `vertical` (MIN, CENTER, MAX), с `fill` по оси — STRETCH на область внутри отступов; координаты и размер `hug` рассчитывает плагин (п. 3). |
  ```
- [x] 3. `render.md`, «Контейнер», п. 2 (строка 133) — заменить, и добавить после него пункты 3–5:
  ```markdown
  2. `gap` распределения и строк (`itemSpacing`, `counterAxisSpacing`) привязывается к переменной `Spacing`, как и
     `padding`.
  3. **Наложение.** Своего наложения с размером по содержимому в Figma нет: сетка Auto Layout не даёт детям
     перекрываться, а в экземпляре со слотом не меняются раскладка и размер слота. Поэтому наложение — фрейм без Auto
     Layout: так в Figma кладут слои друг на друга. Размер `hug` — самый большой ребёнок в потоке без `fill` по этой оси
     плюс отступы, без детей — сумма отступов; размер меняется только по оси `hug`. Ребёнок в потоке стоит внутри
     отступов по `horizontal` и `vertical`, с `fill` — растянут на эту область; вложенный пресет без `layout` стоит в
     потоке в размере экземпляра. Раскладку плагин считает после обхода, от вложенных контейнеров к родителям, до
     координат `pinned`, по осям: сначала ширина, затем высота — ребёнок, растянутый по ширине (текст с `fill`), меняет
     высоту. При ресайзе в Figma дети едут за констрейнтами; `hug` пересчитывает только повторная отрисовка
     ([Общие правила](#общие-правила)).
  4. **Отступы наложения** — поля `paddingLeft…` фрейма с привязкой к `Spacing`, как у Auto Layout. Figma хранит их и у
     фрейма без Auto Layout, но детей по ним не сдвигает: их учитывает плагин — в раскладке наложения и при
     `relativeTo: content`.
  5. **Без запасных путей.** Перенос (`WRAP`, `counterAxisAlignContent`, `counterAxisSpacing`) и `BASELINE` ставятся по
     таблице: Figma их держит. Неожиданный отказ Figma оставляет контейнер недорисованным с сообщением
     ([Общие правила](#общие-правила)), соседи рисуются дальше.
  ```
- [x] 4. `mapping.md`, «Контейнер, Pressable и ScrollList» (строки 147-148) — заменить на:
  ```markdown
  `Container` не отображается в Figma-компонент. Его дети — произвольные компоненты, а слот Figma их не вмещает: в
  экземпляре не переопределяются раскладка слота (`layoutMode`, `layoutWrap`) и его размер — понадобился бы variant на
  каждое сочетание `arrangement`, `alignment` и `distribution`, а наложению размер не задать; корень компонента сам
  слотом быть не может, и на модель приходилось бы два слоя. Контейнер создаётся только при отрисовке модели — как фрейм
  ([Контейнер](render.md#контейнер)).
  ```
- [x] 5. Запустить `python3 tools/validate.py` — код выхода 0
- [x] 6. Коммит: «Отображение Container в Figma: наложение без Auto Layout, отступы в полях фрейма»

### Приёмка
- [x] Запустить `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — плагин рисует Container из реестра: проверено в Figma по сценарию «После завершения» — ✋ вручную: не автоматизируется, проверяет человек
- [x] Крайние случаи: пустой `hug` (`Container#min`), наложение в наложении с `hug`, `fill` в наложении, текст `fill` у нижнего края, вложенный пресет в наложении, `fixed` по одной оси и `hug` по другой, `pinned` с `relativeTo: content` в наложении — ✋ вручную: не автоматизируется, проверяет человек
- [x] Критерии цели из «Обзора» — по пунктам
- [x] Документация: `render.md`, `mapping.md` — задача 5

## Открыто
- нет

## После завершения
- Ручная проверка в Figma по `docs/project/figma/check.md` в открытом PR (ассистент собирает набор и плагин, пользователь рисует foundation, компоненты, образцы, экраны и документацию):
  1. `Components` — у Container нет «не поддерживается», Figma-компонента Container нет.
  2. `Container#max` — фреймы строки и колонки с `ref` `components/container/Container`; `gap` и отступы привязаны к `spacing/*`; `spaceBetween` — `SPACE_BETWEEN`; наложение — `NONE`.
  3. `Container#tagCloud` — `layoutWrap = WRAP`, `counterAxisSpacing` привязан к `spacing/*` (Badge внутри — «не поддерживается»).
  4. `Container#promoBanner` — `NONE`; картинка с `fill` растянута на весь фрейм (STRETCH); текст с шириной `fill` — STRETCH по ширине и MAX по высоте, нижний край текста у нижнего края фрейма (высота прочитана после растяжения по ширине); поля отступов привязаны к `spacing/zero`. Видны ли поля в панели — смотрит пользователь. Ресайз копии во временном фрейме `… (temp)` — дети едут за констрейнтами.
  5. `Container#productCard` — смещение `pinned` с `relativeTo: content` учитывает отступы родителя.
  6. `Container#min` — пустой `hug` сжат до суммы отступов.
  7. Временный образец `samples/<случай>.json` (удаляется до коммита): `verticalWrap`; строка с `baseline`; наложение с ненулевыми отступами; `hug` внутри наложения с `hug` — вложенное разложено раньше родителя; наложение с `hug` по ширине и `fixed` по высоте — привязка `height` к `size/*` сохранилась после раскладки; ребёнок наложения с `fill` по ширине и `fixed` по высоте (и наоборот) — привязка `fixed`-оси ребёнка к `size/*` сохранилась после растяжения; вложенный пресет в наложении стоит по `horizontal` и `vertical`.
  8. Повторная отрисовка не множит слои; смена `arrangement` (`overlay` ↔ `vertical`) во временном образце обновляет тот же фрейм, привязки отступов сохраняются.
  9. `Screens` (`androidMessages`), `Presets`, документация Layout (демо `pinned*`) — Container нарисован, страницы дорисованы; Badge, TextField, ScrollList — «не поддерживается» до своих подзадач.
