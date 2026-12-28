# Badge из реестра

**Цель:** плагин Figma рисует `Badge` отрисовщиком из реестра — экземпляром Figma-компонента или телом — вместо сообщения «компонент не поддерживается и не отрисован».
**Архитектура:** отрисовщик `components/badge.ts` — строка `REGISTRY` в `render/index.ts`: variant по виду содержимого, отказ от экземпляра для картинки по адресу, содержимое — текстовый слой или `drawSource` из `image.ts`, затем правило минимальной ширины. Чистые расчёты (вид содержимого, отказ, правило ширины) — в `badgeForm.ts` с тестами. Правило `layout.width.min` записывается в `mapping.md`, п. 13.
**Стек:** TypeScript, Figma Plugin API, `node --test`, oxlint, oxfmt.

---

## Ограничения
- Не трогать: `figma-plugin/src/render/drawing/` — особый случай Badge живёт в `refuseInstance` его файла, общий отказ по наложению уже есть (решение эпика #451, «Интерфейс»).
- `badgeForm.ts` не импортирует `image.ts` даже типами: тот обращается к `figma`, и тестовая программа не компилируется (TS-TEST-2).
- Из `components/` Badge импортирует только `image.ts` — по `$ref` контракта (`contracts/components/badge/definitions/BadgeContent.json:11`; `docs/project/architecture/figma-plugin.md`, «Правила»).

## Обзор
- Что реализуется: отрисовщик `Badge` и его чистые расчёты; правило минимальной ширины в документации.
- Какую проблему решает, что даёт: после первого среза новой отрисовки (#469) Badge и индикаторы с бейджем не рисуются; теперь — рисуются, в том числе вырез и якоря индикаторов (#454).
- Как встраивается: строка `badge` в `REGISTRY` — обход (`drawing/node.ts`) сам выбирает экземпляр или тело, `RENDERED` и `TEXT_PROPERTY` берутся из реестра.
- Критерии цели:
  - образцы `Badge#dot`, `#count`, `#icon`, `#min`, `#max` на странице `Samples` отрисованы без «не поддерживается»;
  - индикаторы с бейджем в `Text#max` и `Image#avatarOnline` отрисованы с вырезом и якорями;
  - Component Set `Badge` на странице `Components` — variant `content` = `none`, `text`, `image`, слой `text` привязан к text-свойству `text` без предупреждения;
  - ширина бейджа не меньше высоты: высота `fixed` — `minWidth` привязан к той же переменной `Size`; `hug`/`fill` — `minWidth` = высота; у модели задан `layout.width.min` — действует он;
  - картинка по адресу в бейдже — тело с сообщением «картинка по адресу в бейдже, нарисовано телом…»;
  - тесты `badgeForm.test.ts` зелёные.

## Контекст
- Задействованные файлы:
  - `figma-plugin/src/render/drawing/component.ts` — `ComponentRenderer`: `textProperty`, `variant`, `refuseInstance`, `content`
  - `figma-plugin/src/render/index.ts:11` — `REGISTRY`
  - `figma-plugin/src/render/components/image.ts:195` — `drawSource(root, source, layout, fit, kept, ctx)`, тип `ImageSource`, кеш картинок
  - `figma-plugin/src/render/foundation/typography.ts:28` — `setText`; `foundation/color.ts:7` — `paint`; `foundation/scale.ts:39` — `assignScale`; `ids.ts:8` — `SIZE`
  - `figma-plugin/src/render/drawing/instance.ts:80-83` — `resetRoot` (снимает `minWidth` образца, `core/base.ts:22`), затем `content`; `drawing/node.ts:42` — вызов `refuseInstance`
  - `docs/project/figma/mapping.md:277` — п. 13, смысл Badge в Figma
- Паттерны: `components/text.ts` (текстовый слой `text`: `take` → `loadText` → `setText` → `paint` → `attach`), `components/image.ts` (`variant` по виду источника), `imageForm.ts` + `imageForm.test.ts` (чистые расчёты без Figma API).
- Зависимости: прежняя отрисовка — `git show 99872d1^:figma-plugin/src/render.ts`, `badge()` на :1782, отказ на :402, variant на :499.

## Структура файлов
- Создать: `figma-plugin/src/render/components/badgeForm.ts` — расчёты Badge без Figma API; вход: `badgeKind(content: unknown): BadgeKind`, `needsBody(content: unknown): boolean`, `minWidthRule(layout: Layout): MinWidthRule`
- Создать: `figma-plugin/src/render/components/badgeForm.test.ts` — вид содержимого, отказ, правило ширины
- Создать: `figma-plugin/src/render/components/badge.ts` — отрисовщик `Badge`; вход: `badge: ComponentRenderer`
- Изменить: `figma-plugin/src/render/index.ts:2-11` — импорт и строка `badge` в `REGISTRY`
- Изменить: `docs/project/figma/mapping.md:277` — п. 13: правило минимальной ширины и `layout.width.min`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: подходы — из груминга: минимальная ширина — свой `layout.width.min` модели заменяет правило «ширина не меньше высоты» (вариант А).
- Решения:
  - variant `content` = `none` / `text` / `image` по первому ключу содержимого — как в прежней отрисовке (`render.ts:499`) и `mapping.md`, п. 13;
  - отказ от экземпляра — только картинка по адресу (`image.remote`): в variant `image` Figma-компонента слой символа, картинки нет (`render.md`, «Общие правила», п. 1); причина — «картинка по адресу в бейдже», окончание «нарисовано телом» добавляет `drawing/node.ts`;
  - текст — помощниками foundation (`setText`, `paint`), не через `text.ts`: у бейджа нет фрагментов, символов и обрезки; слой `text` с `textAutoResize = WIDTH_AND_HEIGHT` — в одну строку, бейдж растёт по тексту (`BadgeText.json`);
  - картинка — `drawSource(…, fit = false, …)`: символ в собственном размере, не вписывается в слой (прежняя отрисовка `render.ts:1791`);
  - правило ширины ставит `content` — и в теле, и в экземпляре: `resetRoot` снимает `minWidth` образца (вызов — `instance.ts:80`, сброс — `core/base.ts:22`); высота `fixed` — `assignScale(…, "minWidth", SIZE, token)` с привязкой к переменной; `hug`/`fill` — `minWidth = height` шагом `ctx.arrange` (до геометрии индикаторов в `defer` и раскладки родителей); задан `layout.width.min` — правило не ставится, `minWidth` уже задан полями базовой модели;
  - `textProperty: "text"` — text-свойство слоя `text` (`mapping.md`, п. 13; из груминга #458).
- Как вписывается в систему: строка реестра; обход, экземпляр, тело, индикаторы — общий код без правок.
- Обратная совместимость: не нужна — Badge сейчас не рисуется вовсе.
- Запасной: нет — подход согласован на груминге, отклонённый вариант нарушает `render.md`, «Общие правила», п. 3.
- Отклонено: «большее из `width.min` и высоты» — теряет привязку к переменной (`render.md`, «Общие правила», п. 3) и всегда требует расчёта после раскладки.

## Технические детали
- Структуры данных: `BadgeKind = "none" | "text" | "image"`; `MinWidthRule = { token: Token } | "height" | "none"`; в `badge.ts` — `BadgeText = { value; typography; color }`, `BadgeContent = { text: BadgeText } | { image: ImageSource }`.
- Параметры и форматы: модель проверена `tools/validate.py` и дополнена `defaults.ts` — расчёты проверяют только форму ключей.
- Поток обработки: `drawComponent` → `refuseInstance` (картинка по адресу — тело с сообщением) → экземпляр с `variant` или тело → `content`: текст / источник → правило ширины (`assignScale` сразу или шаг `arrange`).

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: плагин рисует Badge отрисовщиком из реестра
  - [ ] Задача 1: Расчёты Badge без Figma API
  - [ ] Задача 2: Отрисовщик Badge в реестре
  - [ ] Задача 3: Правило минимальной ширины в `mapping.md`
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Проверка в Figma по `docs/project/figma/check.md` — сценарий в разделе «После завершения».

## PR 1: плагин рисует Badge отрисовщиком из реестра
**Объём:** `figma-plugin/src/render/components/badgeForm.ts`, `badgeForm.test.ts`, `badge.ts` — отрисовщик и расчёты; `figma-plugin/src/render/index.ts` — строка реестра; `docs/project/figma/mapping.md` — правило ширины; ≈ 5 файлов

### Задача 1: Расчёты Badge без Figma API
- Создать: `figma-plugin/src/render/components/badgeForm.ts` — вид содержимого, отказ от экземпляра, правило минимальной ширины
- Создать: `figma-plugin/src/render/components/badgeForm.test.ts` — эти расчёты

- [ ] 1. Тест: вид содержимого, картинка по адресу, правило ширины по высоте и `width.min`
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import type { Layout } from "../core/model.ts";
  import type { Token } from "../foundation/token.ts";
  import { badgeKind, minWidthRule, needsBody } from "./badgeForm.ts";

  const TEXT = { text: { value: "99+", typography: "labelSmall", color: "onError" } };
  const ICON = { image: { resource: { icon: { name: "check", color: "onPrimary" } } } };
  const REMOTE = {
      image: { remote: { origin: { url: "https://cdn.example.com/a.png" }, scale: "crop", alignment: "center" } },
  };

  /** Раскладка бейджа: ширина `hug`, с `min` — если задан. */
  function layout(height: Layout["height"]["sizing"], widthMin?: Token): Layout {
      const width = widthMin === undefined ? { sizing: "hug" as const } : { sizing: "hug" as const, min: widthMin };
      return { width, height: { sizing: height }, position: "flow" };
  }

  test("без содержимого — variant none", () => {
      assert.equal(badgeKind(undefined), "none");
  });

  test("текст — variant text", () => {
      assert.equal(badgeKind(TEXT), "text");
  });

  test("символ и картинка по адресу — variant image", () => {
      assert.equal(badgeKind(ICON), "image");
      assert.equal(badgeKind(REMOTE), "image");
  });

  test("картинка по адресу — рисуется телом", () => {
      assert.equal(needsBody(REMOTE), true);
  });

  test("символ, текст и пустой бейдж — экземпляр", () => {
      assert.equal(needsBody(ICON), false);
      assert.equal(needsBody(TEXT), false);
      assert.equal(needsBody(undefined), false);
  });

  test("высота fixed — минимальная ширина той же величиной Size", () => {
      assert.deepEqual(minWidthRule(layout({ fixed: "xs" })), { token: "xs" });
      assert.deepEqual(minWidthRule(layout({ fixed: { custom: { value: 20 } } })), {
          token: { custom: { value: 20 } },
      });
  });

  test("высота hug и fill — минимальная ширина по высоте", () => {
      assert.equal(minWidthRule(layout("hug")), "height");
      assert.equal(minWidthRule(layout("fill")), "height");
  });

  test("своя width.min модели — правило не ставится", () => {
      assert.equal(minWidthRule(layout({ fixed: "xs" }, "xs")), "none");
      assert.equal(minWidthRule(layout("hug", "xs")), "none");
  });
  ```
- [ ] 2. Минимальный код: `badgeForm.ts`
  ```ts
  // Расчёты Badge без Figma API: вид содержимого, отказ от экземпляра, минимальная ширина
  // (docs/project/figma/mapping.md, «Правила отображения», п. 13).
  import { isRecord, type Layout } from "../core/model.ts";
  import type { Token } from "../foundation/token.ts";

  /** Вид содержимого — значение variant-свойства `content` Figma-компонента. */
  export type BadgeKind = "none" | "text" | "image";

  /**
   * Минимальная ширина корня: величина `Size` высоты `fixed`, текущая высота (`hug`, `fill`) или `none` — у модели своя
   * `layout.width.min`.
   */
  export type MinWidthRule = { token: Token } | "height" | "none";

  /** Вид содержимого бейджа (contracts/components/badge/definitions/BadgeContent.json); не задано — `none`. */
  export function badgeKind(content: unknown): BadgeKind {
      if (!isRecord(content)) return "none";
      return "text" in content ? "text" : "image";
  }

  /** Картинка по адресу: в variant `image` Figma-компонента её нет, бейдж рисуется телом (п. 13). */
  export function needsBody(content: unknown): boolean {
      return isRecord(content) && isRecord(content.image) && "remote" in content.image;
  }

  /** Ширина не меньше высоты (п. 13); своя `layout.width.min` модели действует вместо правила. */
  export function minWidthRule(layout: Layout): MinWidthRule {
      if (layout.width.min !== undefined) return "none";
      const { sizing } = layout.height;
      return typeof sizing === "object" ? { token: sizing.fixed } : "height";
  }
  ```
- [ ] 3. Запустить `npm --prefix figma-plugin run format` — код выхода 0
- [ ] 4. Запустить `node --test figma-plugin/src/render/components/badgeForm.test.ts` — `ℹ fail 0`
- [ ] 5. Запустить проверки языка: `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] 6. Коммит — тест и код вместе: «Расчёты Badge без Figma API»

### Задача 2: Отрисовщик Badge в реестре
- Создать: `figma-plugin/src/render/components/badge.ts` — отрисовщик `Badge`
- Изменить: `figma-plugin/src/render/index.ts:2-11` — импорт и строка `badge` в `REGISTRY`

Тест: не применим — код обращается к Figma API (TS-TEST-2), его расчёты покрыты в задаче 1; проверка — в Figma («После завершения»).

- [ ] 1. Код: `badge.ts`
  ```ts
  // Отрисовка `Badge` (docs/project/figma/mapping.md, «Правила отображения», п. 13).
  import type { Id } from "../../bundle.ts";
  import { SIZE } from "../../ids.ts";
  import type { Box } from "../core/layout.ts";
  import { isRecord, type Base } from "../core/model.ts";
  import type { ComponentRenderer, Kept, Refusal, RenderContext, Target } from "../drawing/component.ts";
  import { paint } from "../foundation/color.ts";
  import { assignScale } from "../foundation/scale.ts";
  import type { Color } from "../foundation/token.ts";
  import { setText } from "../foundation/typography.ts";
  import { badgeKind, minWidthRule, needsBody } from "./badgeForm.ts";
  import { drawSource, type ImageSource } from "./image.ts";

  /** Текст бейджа (contracts/components/badge/definitions/BadgeText.json). */
  type BadgeText = { value: string; typography: string; color: Color };
  /** Содержимое бейджа (contracts/components/badge/definitions/BadgeContent.json). */
  type BadgeContent = { text: BadgeText } | { image: ImageSource };

  /** Содержимое модели: модель проверена `tools/validate.py` и дополнена `defaults.ts`. */
  function isBadgeContent(value: unknown): value is BadgeContent {
      return isRecord(value) && (isRecord(value.text) || isRecord(value.image));
  }

  /** Текстовый слой `text` в одну строку: бейдж растёт по тексту. */
  async function drawText(root: Box, text: BadgeText, kept: Kept, ctx: RenderContext): Promise<void> {
      const node = ctx.take(kept, "text", "TEXT", () => figma.createText());
      // Прежний слой: шрифты всех фрагментов нужны до замены текста.
      await ctx.fonts.loadText(node);
      await setText(ctx, ctx.fonts, node, text.value, text.typography);
      node.fills = [paint(ctx, text.color)];
      ctx.attach(root, node);
      node.name = "text";
      node.textAutoResize = "WIDTH_AND_HEIGHT";
  }

  /**
   * Ширина не меньше высоты (п. 13): высота `fixed` — `minWidth` привязан к той же переменной `Size`; `hug` и `fill` —
   * `minWidth` равен высоте после раскладки корня; своя `layout.width.min` модели уже задана полями базовой модели.
   */
  function keepMinWidth(root: Box, model: Base, ctx: RenderContext): void {
      const rule = minWidthRule(model.layout);
      if (rule === "none") return;
      if (rule === "height") {
          ctx.arrange(() => {
              root.minWidth = root.height;
          });
          return;
      }
      assignScale(ctx, root, "minWidth", SIZE, rule.token);
  }

  /** `Badge`: variant `content` по виду содержимого; картинка по адресу — тело. */
  export const badge: ComponentRenderer = {
      name: "Badge",
      textProperty: "text",

      variant(model: Base, contract: Id): Target {
          return { id: contract, values: { content: badgeKind(model.content) } };
      },

      refuseInstance(model: Base): Refusal | undefined {
          return needsBody(model.content) ? { reason: "картинка по адресу в бейдже" } : undefined;
      },

      async content(root, model, kept, ctx) {
          const { content } = model;
          if (isBadgeContent(content)) {
              if ("text" in content) await drawText(root, content.text, kept, ctx);
              else await drawSource(root, content.image, model.layout, false, kept, ctx);
          }
          keepMinWidth(root, model, ctx);
      },
  };
  ```
- [ ] 2. Код: строка реестра в `index.ts`
  ```ts
  // было
  import type { Report } from "../report.ts";
  import { container } from "./components/container.ts";
  …
  const REGISTRY: readonly ComponentRenderer[] = [text, image, pressable, container];

  // стало
  import type { Report } from "../report.ts";
  import { badge } from "./components/badge.ts";
  import { container } from "./components/container.ts";
  …
  const REGISTRY: readonly ComponentRenderer[] = [text, image, badge, pressable, container];
  ```
- [ ] 3. Запустить `npm --prefix figma-plugin run format` — код выхода 0
- [ ] 4. Запустить проверки языка: `npm --prefix figma-plugin run typecheck` — код выхода 0; `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] 5. Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] 6. Коммит: «Отрисовщик Badge в реестре»

### Задача 3: Правило минимальной ширины в `mapping.md`
- Изменить: `docs/project/figma/mapping.md:277-282` — п. 13

Тест: не применим — текст документации без логики.

- [ ] 1. Правка п. 13:
  ```markdown
  было:
  13. **Содержимое бейджа.** `Badge.content` отображается в variant с образцами ([Образцы](figma-json.md#образцы)) со
      значениями `none`, `text`, `image`: корень — Auto Layout с минимальной шириной, равной высоте, содержимое по
      центру. В variant `text` — …

  стало:
  13. **Содержимое бейджа.** `Badge.content` отображается в variant с образцами ([Образцы](figma-json.md#образцы)) со
      значениями `none`, `text`, `image`: корень — Auto Layout с минимальной шириной, равной высоте, содержимое по
      центру. При высоте `fixed` минимальная ширина привязана к той же переменной `Size`, при `hug` и `fill` плагин
      задаёт её высотой после раскладки. Если у модели задан `layout.width.min`, действует он, а не высота. В variant
      `text` — …
  ```
  Остаток пункта — без изменений.
- [ ] 2. Запустить `python3 tools/validate.py` — код выхода 0 (строка проекта «меняешь `figma.json` или отображение в Figma»)
- [ ] 3. Коммит: «Правило минимальной ширины Badge в mapping.md»

### Приёмка
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [ ] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [ ] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] Запустить `python3 tools/validate.py` — код выхода 0
- [ ] Что даёт этот PR — Badge в `RENDERED`, обход находит отрисовщик в реестре
- [ ] Крайние случаи: пустой бейдж (`min`, `dot`), картинка по адресу — тело с сообщением, своя `width.min` (`max`)
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам; пункты про Figma — в проверке «После завершения»
- [ ] Документация: `docs/project/figma/mapping.md`, п. 13 — задача 3

## Открыто
- нет

## После завершения
- Ручная проверка по `docs/project/figma/check.md`: ассистент собирает `python3 tools/bundle.py` и `npm --prefix figma-plugin run build` из ветки PR; пользователь открывает `build/bundle.json` и жмёт «Построить foundation», «Построить компоненты», «Отрисовать образцы», «Отрисовать экраны», «Построить документацию».
  - Страница `Components`: Component Set `Badge` — variant `content` = `none`, `text`, `image`; слой `text` привязан к text-свойству `text`, предупреждения о слое `text` без text-свойства нет.
  - Страница `Samples`: `Badge#dot`, `#count`, `#icon`, `#min`, `#max` — без «не поддерживается»; у `#count` `minWidth` привязан к переменной `Size#xs`, у `#icon` `minWidth` равен высоте, у `#max` — `minWidth` от `layout.width.min`; текст `99+` в одну строку, символ `check` в собственном размере.
  - `Text#max` и `Image#avatarOnline`: индикатор-бейдж нарисован, вырез и якоря на углах (из #454).
  - `max` остальных компонентов (`TextField`, `ScrollList`, `Container`, `Pressable`, `Image`) и `Container#tagCloud`: бейдж нарисован без «не поддерживается».
  - Страница `Presets`: витрина пресета `ImageIndicator` — бейдж-индикатор в каждом сочетании.
  - Страница `Screens`: экран `androidMessages` — бейджи нарисованы экземплярами.
  - Страница документации Badge: примеры из `contracts/components/badge/docs.json` нарисованы.
  - Временный образец с картинкой по адресу в бейдже (`samples/<случай>.json`, удалить до коммита) — тело и сообщение «картинка по адресу в бейдже, нарисовано телом…».
