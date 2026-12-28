# Отрисовщик TextField

**Цель:** плагин Figma снова рисует `TextField` — отрисовщиком `components/textField.ts` из реестра вместо сообщения «компонент не поддерживается».
**Архитектура:** отрисовщик по интерфейсу `ComponentRenderer`: variant `filled` × `state`, отказ от экземпляра без `reason` (края или кнопка очистки не одним `Image` с символом), содержимое — края, текстовая область, кнопка очистки. Чистые расчёты — `textFieldForm.ts` с тестами. Вложенные фреймы поля получают прежние слои и убирают лишние новыми методами контекста `layers` и `drop`: компоненту из `drawing/` можно брать только типы.
**Стек:** TypeScript, Figma Plugin API, `node --test`, Oxlint, oxfmt.

---

## Ограничения
- Из `drawing/` в `components/` — только типы; другой компонент — только по `$ref` контракта (`docs/project/architecture/figma-plugin.md`, «Правила»): Pressable не импортируется, кнопка очистки и края рисуются `ctx.draw`; от Text — типы и `styleRanges`.
- Тесты — только к чистым расчётам без Figma API (TS-TEST-2): `textFieldForm.ts` не импортирует файлы, обращающиеся к `figma`.
- Файл — не больше 300 строк кода, функция — 50, `complexity` — 20 (TS-LINT-3, TS-LINT-4); бейзлайн не пополняется (TS-LINT-2).
- JSDoc у каждого экспорта (TS-FMT-3).

## Обзор
- Что реализуется: отрисовщик `TextField` и его строка в `REGISTRY`; методы `layers` и `drop` в `RenderContext`; экспорт `styleRanges` из `text.ts`; дополнение `render.md`, «Поле ввода», п. 3.
- Какую проблему решает, что даёт: после первого среза эпика #451 поле не рисуется ни в образцах, ни на странице Components; теперь рисуется экземпляром или телом по `render.md`, «Поле ввода».
- Как встраивается: строка реестра `render/index.ts` — `RENDERED` и `TEXT_PROPERTY` подхватывают её сами; страница Components строит Component Set `filled` × `state` из образцов `emailEmpty`, `email`.
- Критерии цели:
  - `TextField` в `REGISTRY`, `textProperty: "value"`;
  - тесты `textFieldForm.test.ts` зелёные: отказ, variant, `secure`, подсказка, кнопка очистки, курсор;
  - `typecheck`, `test`, `lint`, `format:check` проходят;
  - `render.md`, «Поле ввода», п. 3 — про символ в подсказке;
  - ручная проверка в Figma по 8 пунктам — «После завершения».

## Контекст
- Задействованные файлы:
  - `figma-plugin/src/render/drawing/component.ts:21` — `RenderContext`, `ComponentRenderer`
  - `figma-plugin/src/render/drawing/node.ts:13` — `context()`: реализация контекста
  - `figma-plugin/src/render/drawing/root.ts:20` — `finishRoot`: лишние слои корня скрыть или удалить
  - `figma-plugin/src/render/drawing/layers.ts:33,79,90` — `keptOf`, `resetBody`, `removeLeftovers`
  - `figma-plugin/src/render/components/text.ts:48` — `styleRanges` (не экспортирован)
  - `figma-plugin/src/render/components/textForm.ts` — типы `TextContent`, `TextPart`, `SpanText`
  - `figma-plugin/src/render/index.ts:13` — `REGISTRY`
  - `figma-plugin/src/components.ts:284` — `widen`: общая ширина по метке `fill`; `:423` — `isExposedInstance`
  - старая отрисовка — `git show 99872d1^:figma-plugin/src/render.ts`, строки 1503–1686
- Паттерны: `badge.ts` + `badgeForm.ts` — отрисовщик и чистые расчёты; `pressable.ts` — вложенная запись через `ctx.draw`.
- Зависимости: `core/shown.ts` (`Active`), `core/layout.ts` (`isAuto`, `Box`), `core/model.ts` (`isRecord`, `firstEntry`, `Base`), `foundation/*` (`paint`, `setText`, `assignScale`, `iconComponent`, `setIcon`), `ids.ts` (`mark`, `ref`, `SPACING`).

## Структура файлов
- Изменить: `figma-plugin/src/render/drawing/component.ts:35` — методы `layers(frame)`, `drop(kept)` в `RenderContext`
- Изменить: `figma-plugin/src/render/drawing/node.ts:13` — реализация `layers`, `drop`
- Изменить: `figma-plugin/src/render/drawing/root.ts:27` — `finishRoot` вызывает `ctx.drop(kept)`
- Создать: `figma-plugin/src/render/components/textFieldForm.ts` — расчёты поля без Figma API
- Создать: `figma-plugin/src/render/components/textFieldForm.test.ts` — тесты расчётов поля
- Изменить: `figma-plugin/src/render/components/text.ts:48` — экспорт `styleRanges`
- Создать: `figma-plugin/src/render/components/textField.ts` — отрисовщик `TextField`
- Изменить: `figma-plugin/src/render/index.ts:13` — `textField` в `REGISTRY`
- Изменить: `docs/project/figma/render.md:261` — п. 3: символ в подсказке

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — отрисовщик из реестра (решение эпика #451); `refuseInstance` без `reason` — тело без сообщения.
- Решения:
  - Pressable не импортируется: кнопка очистки — `ctx.draw({ Pressable: { ...button, enabled } })` внутри `ctx.withInstances`, края — `ctx.draw` дерева состояния — граница слоёв `components/`.
  - Подсказка — свой расчёт `placeholderParts` (каждый символ → пробел): `textForm` выносит крайние символы, а в подсказке их рисовать некуда (журнал груминга).
  - Вложенные фреймы (`field`, `clearButton`, `leading`, `trailing`) — `ctx.layers`/`ctx.drop`: в теле фрейм сбрасывается, в экземпляре слои остаются на месте — согласовано в плане, 2026-12-28.
  - `finishRoot` вызывает `ctx.drop` — правило «скрыть или удалить» в одном месте (абстракция вместо дублирования) — согласовано в плане, 2026-12-28.
  - Символ кнопки очистки в экземпляре: Image-экземпляр находится по `ref` контракта Image, символ меняет `setIcon` — `ctx.draw` внутри экземпляра не работает (`appendChild` в слой экземпляра Figma запрещает).
  - Высота курсора — `cursorHeight` по `lineHeight` роли: пиксели — как есть, проценты — от кегля, `AUTO` — кегль × 1,2.
  - Пустое поле без подсказки в теле — пустой слой `text`: иначе область — пустой фрейм с Auto Layout размером 100×100 (образец `min`) — замечание ревью В2, принято в плане, 2026-12-28.
- Как вписывается в систему: строка реестра; `RENDERED` и `TEXT_PROPERTY` — из реестра; `widen` в `components.ts` растягивает область по метке `fill`.
- Обратная совместимость: не нужна — до задачи поле не рисовалось.
- Запасной: нет — подход согласован в эпике и сверен на груминге.
- Отклонено: шаблонный метод — TextField ломает общий порядок шагов тела и экземпляра (журнал эпика #451); дублирование `keptOf`/`resetBody` в `textField.ts` — функции уже есть в `drawing/`.

## Технические детали
- Структуры данных и изменения: модель `TextFieldModel` (contracts/components/textField/TextField.json) — `value: { plain }`, `typography`, `color` и `placeholder.color` по состояниям (`focused` дополнен `defaults.ts`), `alignment`, `cursorColor`, `secure`, `lines`, `clearButton?`, `leading?`, `trailing?`.
- Параметры и форматы: variant `{ filled: "true" | "false", state: "default" | "disabled" }`; места слоёв — `leading`, `field`, `clearButton`, `trailing`; в `field` — `text`, `placeholder`, `cursor`; в `clearButton` — `button`; в крае — `content`.
- Поток обработки: `refuseInstance` → `variant` (экземпляр) или `setup` (тело) → `content`: край `leading`, область `field` (текст или подсказка, курсор в `focused`), кнопка очистки по `visibility`, край `trailing`; лишние слои — `ctx.drop` в области и кнопке, `finishRoot` в корне.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: плагин рисует TextField отрисовщиком из реестра
  - [x] Задача 1: слои вложенного фрейма в контексте отрисовщика
  - [x] Задача 2: расчёты поля без Figma API
  - [x] Задача 3: отрисовщик TextField в реестре
  - [x] Задача 4: символ в подсказке — в `render.md`
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Проверка в Figma по `docs/project/figma/check.md` — сценарий в «После завершения» ниже.

## PR 1: плагин рисует TextField отрисовщиком из реестра
**Объём:** `drawing/component.ts`, `drawing/node.ts`, `drawing/root.ts` — слои вложенного фрейма; `components/textFieldForm.ts` + тест — расчёты; `components/text.ts` — экспорт; `components/textField.ts` — отрисовщик; `render/index.ts` — реестр; `render.md` — п. 3; ≈ 9 файлов

### Задача 1: слои вложенного фрейма в контексте отрисовщика
- Изменить: `figma-plugin/src/render/drawing/component.ts:35` — `layers`, `drop`
- Изменить: `figma-plugin/src/render/drawing/node.ts:13` — реализация
- Изменить: `figma-plugin/src/render/drawing/root.ts:27` — `finishRoot` через `ctx.drop`

Рефакторинг без изменения поведения корня и новый метод контекста — код Figma API, тест: не применим — подставного Figma API нет (TS-TEST-2); поведение проверяется прогоном всех тестов и ручной проверкой в Figma.

- [x] 1. `component.ts` — после `withInstances` в `RenderContext`:
  ```ts
      /** Вложенные компоненты внутри `step` рисуются экземплярами. */
      withInstances<T>(step: () => Promise<T>): Promise<T>;
      /**
       * Прежние слои с местом во вложенном фрейме отрисовщика (`field`, `clearButton`): в теле фрейм сброшен — слои без
       * места удалены, Auto Layout снят; в экземпляре — слои как есть.
       */
      layers(frame: FrameNode): Promise<Kept>;
      /** Слои, которых нет в модели: в теле удаляются, в экземпляре скрываются — менять его состав Figma не даёт. */
      drop(kept: Kept): void;
  ```
- [x] 2. `node.ts` — импорт и реализация в `context()`:
  ```ts
  import { attach, claim, keptOf, removeLeftovers, resetBody, take } from "./layers.ts";
  ```
  ```ts
          withInstances: (step) => run.withInstances(step),
          layers: (frame) => (instance ? Promise.resolve(keptOf(frame)) : resetBody(frame)),
          drop: (kept) => {
              if (instance) {
                  for (const leftover of kept.values()) leftover.visible = false;
              } else {
                  removeLeftovers(kept);
              }
          },
  ```
- [x] 3. `root.ts` — `finishRoot` вызывает контекст; импорт без `removeLeftovers`:
  ```ts
  import { attach, take } from "./layers.ts";
  ```
  ```ts
  /**
   * Наложение — верхний слой корня поверх детей, метка `role` = `overlay`. Слои, которых нет в модели, у тела удаляются,
   * у экземпляра скрываются ({@link RenderContext.drop}).
   */
  export function finishRoot(root: Box, plain: Plain, kept: Kept, ctx: RenderContext): void {
      if (plain.overlay !== undefined) {
          const layer = take(kept, "overlay", "RECTANGLE", () => figma.createRectangle());
          attach(root, layer);
          mark(layer, "overlay", "role");
          styleOverlay(ctx, root, layer, plain);
      }
      ctx.drop(kept);
  }
  ```
- [x] 4. Запустить `npm --prefix figma-plugin run format` — код выхода 0
- [x] 5. Запустить проверки:
  - `npm --prefix figma-plugin run typecheck` — код выхода 0, вывода `tsc` нет
  - `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`
  - `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
  - `npm --prefix figma-plugin run lint` — код выхода 0, вывода oxlint нет
- [x] 6. Коммит «Слои вложенного фрейма в контексте отрисовщика»

### Задача 2: расчёты поля без Figma API
- Создать: `figma-plugin/src/render/components/textFieldForm.ts` — отказ, variant, состояние, текст, подсказка, кнопка очистки, высота курсора
- Создать: `figma-plugin/src/render/components/textFieldForm.test.ts` — случаи каждого расчёта

Новый код.

- [x] 1. Тест `textFieldForm.test.ts`:
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import {
      clearEnabled,
      clearIcon,
      clearShown,
      cursorHeight,
      fieldState,
      fieldText,
      fieldValues,
      needsBody,
      placeholderParts,
      shownText,
  } from "./textFieldForm.ts";

  const ICON = { Image: { source: { resource: { icon: { name: "close", color: "onSurfaceVariant" } } } } };
  const REMOTE = { Image: { source: { remote: { origin: { url: "https://cdn.example.com/x.png" } } } } };
  const TEXT = { Text: { content: { plain: "×" } } };
  const EDGE = { content: { default: ICON, focused: ICON, disabled: ICON }, gap: "s", verticalAlignment: "center" };

  /** Кнопка очистки с деревьями состояний; без `pressed` и `disabled` — копии `default`, как после `defaults.ts`. */
  function clear(states: Record<string, unknown>): Record<string, unknown> {
      return {
          visibility: "always",
          gap: "s",
          button: { states: { pressed: states.default, disabled: states.default, ...states } },
      };
  }

  test("пустое value и value без plain — пустой текст", () => {
      assert.equal(fieldText({ plain: "" }), "");
      assert.equal(fieldText(), "");
      assert.equal(fieldText({ plain: "anna@example.com" }), "anna@example.com");
  });

  test("variant: filled по пустоте текста, state — disabled при enabled = false", () => {
      assert.deepEqual(fieldValues("", true), { filled: "false", state: "default" });
      assert.deepEqual(fieldValues("a"), { filled: "true", state: "default" });
      assert.deepEqual(fieldValues("a", false), { filled: "true", state: "disabled" });
  });

  test("состояние поля: нажатия у поля нет — default", () => {
      assert.equal(fieldState("pressed"), "default");
      assert.equal(fieldState("focused"), "focused");
      assert.equal(fieldState("disabled"), "disabled");
  });

  test("secure — точка на каждый символ, в том числе составной", () => {
      assert.equal(shownText("пароль", true), "••••••");
      assert.equal(shownText("a😀", true), "••");
      assert.equal(shownText("пароль", false), "пароль");
  });

  test("без краёв и кнопки очистки — экземпляр", () => {
      assert.equal(needsBody({}), false);
  });

  test("край — тело", () => {
      assert.equal(needsBody({ leading: EDGE }), true);
      assert.equal(needsBody({ trailing: EDGE }), true);
  });

  test("кнопка очистки — один Image с символом во всех состояниях — экземпляр", () => {
      assert.equal(needsBody({ clearButton: clear({ default: ICON }) }), false);
  });

  test("кнопка очистки со своим деревом состояния, картинкой по адресу или не Image — тело", () => {
      assert.equal(needsBody({ clearButton: clear({ default: ICON, disabled: TEXT }) }), true);
      assert.equal(needsBody({ clearButton: clear({ default: REMOTE }) }), true);
      assert.equal(needsBody({ clearButton: clear({ default: TEXT }) }), true);
  });

  test("символ кнопки очистки — из дерева default; дерево не символ — нет", () => {
      assert.deepEqual(clearIcon({ default: ICON, pressed: ICON, disabled: ICON }), {
          name: "close",
          color: "onSurfaceVariant",
      });
      assert.equal(clearIcon({ default: REMOTE, pressed: REMOTE, disabled: REMOTE }), undefined);
  });

  test("подсказка plain — один кусок без замен", () => {
      assert.deepEqual(placeholderParts({ plain: "E-mail" }, true), { parts: [{ value: "E-mail" }], replaced: [] });
  });

  test("символ в подсказке, в том числе по краю, — пробел и имя в замененных", () => {
      const form = placeholderParts(
          { rich: { spans: [{ icon: { name: "search" } }, { text: { value: "Найти" } }, { icon: { name: "mic" } }] } },
          true,
      );
      assert.deepEqual(form.parts, [{ value: " " }, { value: "Найти", style: { value: "Найти" } }, { value: " " }]);
      assert.deepEqual(form.replaced, ["search", "mic"]);
  });

  test("в disabled цвета фрагментов подсказки не действуют, остальной стиль остаётся", () => {
      const span = {
          text: { value: "Найти", typography: "labelLarge", color: "primary", decoration: "underline" as const },
      };
      assert.deepEqual(placeholderParts({ rich: { spans: [span] } }, false).parts, [
          { value: "Найти", style: { value: "Найти", typography: "labelLarge", decoration: "underline" } },
      ]);
      assert.deepEqual(placeholderParts({ rich: { spans: [span] } }, true).parts, [{ value: "Найти", style: span.text }]);
  });

  test("видимость кнопки очистки: always, whileEditing — в focused, whileNotEmpty — при тексте", () => {
      assert.equal(clearShown("always", "default", false), true);
      assert.equal(clearShown("whileEditing", "focused", false), true);
      assert.equal(clearShown("whileEditing", "default", true), false);
      assert.equal(clearShown("whileNotEmpty", "focused", true), true);
      assert.equal(clearShown("whileNotEmpty", "focused", false), false);
  });

  test("кнопка очистки выключена у пустого или выключенного поля", () => {
      assert.equal(clearEnabled("default", true), true);
      assert.equal(clearEnabled("default", false), false);
      assert.equal(clearEnabled("disabled", true), false);
  });

  test("высота курсора: пиксели — как есть, проценты — от кегля, AUTO и без стиля — кегль × 1,2", () => {
      assert.equal(cursorHeight({ unit: "PIXELS", value: 24 }, 16), 24);
      assert.equal(cursorHeight({ unit: "PERCENT", value: 150 }, 16), 24);
      assert.equal(cursorHeight({ unit: "AUTO" }, 32), 38.4);
      assert.equal(cursorHeight(), 19.2);
  });
  ```
- [x] 2. Минимальный код `textFieldForm.ts`:
  ```ts
  // Расчёты TextField без Figma API: способ отрисовки, variant, текст, подсказка, кнопка очистки, курсор
  // (docs/project/figma/render.md, «Поле ввода»).
  import { firstEntry, isRecord } from "../core/model.ts";
  import type { Active } from "../core/shown.ts";
  import type { Color } from "../foundation/token.ts";
  import type { SpanText, TextContent, TextPart } from "./textForm.ts";

  /** Состояние поля в статичном макете: нажатия у поля нет. */
  export type FieldState = "default" | "focused" | "disabled";
  /** Когда видна кнопка очистки (contracts/components/textField/definitions/ClearButtonVisibility.json). */
  export type ClearVisibility = "always" | "whileEditing" | "whileNotEmpty";
  /** Символ кнопки очистки: имя и цвет `resource.icon` (contracts/components/image/definitions/ImageResource.json). */
  export type ClearIcon = { name: string; color: Color };
  /** Куски текстового слоя подсказки и имена символов, заменённых пробелом. */
  export type PlaceholderForm = { parts: TextPart[]; replaced: string[] };
  /** Высота строки стиля роли — как `TextStyle.lineHeight` Figma. */
  export type RoleLine = { readonly unit: "PIXELS" | "PERCENT"; readonly value: number } | { readonly unit: "AUTO" };

  /** Дерево кнопки — один `Image` с символом. */
  type IconTree = { Image: { source: { resource: { icon: ClearIcon } } } };

  const DEFAULT_FONT_SIZE = 16;
  const AUTO_LINE = 1.2;
  const PERCENT = 100;

  /** Текст поля: `value.plain` (contracts/components/textField/definitions/TextFieldValue.json); нет — пусто. */
  export function fieldText(value?: unknown): string {
      return isRecord(value) && typeof value.plain === "string" ? value.plain : "";
  }

  /** Variant экземпляра (п. 1): `filled` — по пустоте текста, `state` — `disabled` при `enabled = false`. */
  export function fieldValues(text: string, enabled?: boolean): Record<string, string> {
      return { filled: String(text !== ""), state: enabled === false ? "disabled" : "default" };
  }

  /** Состояние поля по активному состоянию модели: нажатие у поля — `default`. */
  export function fieldState(active: Active): FieldState {
      return active === "pressed" ? "default" : active;
  }

  /** Показанный текст (п. 3): при `secure` — `•` на каждый код Unicode, как у суррогатной пары в тесте. */
  export function shownText(text: string, secure: boolean): string {
      return secure ? "•".repeat(Array.from(text).length) : text;
  }

  function isIconTree(tree: unknown): tree is IconTree {
      const entry = firstEntry(tree);
      if (entry === undefined || entry[0] !== "Image" || !isRecord(entry[1])) return false;
      const { source } = entry[1];
      return isRecord(source) && isRecord(source.resource) && isRecord(source.resource.icon);
  }

  /**
   * Символ кнопки очистки, если все её состояния — одно дерево `default` с `Image`-символом, как в Figma-компоненте;
   * иначе `undefined`. Состояния без своего дерева `defaults.ts` дополнил копией `default`.
   */
  export function clearIcon(states: Readonly<Record<string, unknown>>): ClearIcon | undefined {
      const tree = states.default;
      if (!isIconTree(tree)) return undefined;
      const same = JSON.stringify(tree);
      return Object.values(states).every((other) => JSON.stringify(other) === same)
          ? tree.Image.source.resource.icon
          : undefined;
  }

  /** Рисовать телом (п. 1): есть край или кнопка очистки — не одно дерево `default` с `Image`-символом. */
  export function needsBody(model: Readonly<Record<string, unknown>>): boolean {
      if (model.leading !== undefined || model.trailing !== undefined) return true;
      const clear = model.clearButton;
      if (!isRecord(clear)) return false;
      const { button } = clear;
      return !isRecord(button) || !isRecord(button.states) || clearIcon(button.states) === undefined;
  }

  function withoutColor(text: SpanText): SpanText {
      const style: SpanText = { value: text.value };
      if (text.typography !== undefined) style.typography = text.typography;
      if (text.decoration !== undefined) style.decoration = text.decoration;
      return style;
  }

  /**
   * Куски подсказки (п. 3): символ, в том числе по краю, — пробел: подсказка в Figma-компоненте — один текстовый слой;
   * `colors = false` (`disabled`) — без цветов фрагментов.
   */
  export function placeholderParts(content: TextContent, colors: boolean): PlaceholderForm {
      if ("plain" in content) return { parts: [{ value: content.plain }], replaced: [] };
      const parts: TextPart[] = [];
      const replaced: string[] = [];
      for (const span of content.rich.spans) {
          if ("icon" in span) {
              replaced.push(span.icon.name);
              parts.push({ value: " " });
          } else {
              parts.push({ value: span.text.value, style: colors ? span.text : withoutColor(span.text) });
          }
      }
      return { parts, replaced };
  }

  /** Кнопка очистки видна (п. 5): `whileEditing` — только в `focused`, `whileNotEmpty` — только с текстом. */
  export function clearShown(visibility: ClearVisibility, state: FieldState, filled: boolean): boolean {
      if (visibility === "whileEditing") return state === "focused";
      if (visibility === "whileNotEmpty") return filled;
      return true;
  }

  /** `enabled` кнопки очистки (п. 5): `false`, если поле выключено или пусто. */
  export function clearEnabled(state: FieldState, filled: boolean): boolean {
      return state !== "disabled" && filled;
  }

  /** Высота курсора — высота строки роли (п. 4); стиля нет — кегль по умолчанию. */
  export function cursorHeight(line?: RoleLine, fontSize = DEFAULT_FONT_SIZE): number {
      if (line?.unit === "PIXELS") return line.value;
      if (line?.unit === "PERCENT") return (fontSize * line.value) / PERCENT;
      return fontSize * AUTO_LINE;
  }
  ```
- [x] 3. Запустить `npm --prefix figma-plugin run format` — код выхода 0
- [x] 4. Запустить `node --test 'figma-plugin/src/render/components/textFieldForm.test.ts'` — `ℹ fail 0`
- [x] 5. Запустить проверки:
  - `npm --prefix figma-plugin run typecheck` — код выхода 0, вывода `tsc` нет
  - `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`
  - `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
  - `npm --prefix figma-plugin run lint` — код выхода 0, вывода oxlint нет
- [x] 6. Коммит «Расчёты поля ввода без Figma API» — тест и код вместе

### Задача 3: отрисовщик TextField в реестре
- Изменить: `figma-plugin/src/render/components/text.ts:48` — экспорт `styleRanges`
- Создать: `figma-plugin/src/render/components/textField.ts` — отрисовщик
- Изменить: `figma-plugin/src/render/index.ts:13` — строка реестра

Код Figma API — тест: не применим (TS-TEST-2): расчёты вынесены в задаче 2, отрисовка проверяется в Figma («После завершения»).

- [x] 1. `text.ts:47` — экспорт с JSDoc:
  ```ts
  /** Стили фрагментов — диапазоны текстового слоя: роль, цвет, линия (docs/project/figma/mapping.md, п. 11). */
  export async function styleRanges(node: TextNode, parts: readonly TextPart[], ctx: RenderContext): Promise<void> {
  ```
- [x] 2. `textField.ts`:
  ```ts
  // Отрисовка `TextField` (docs/project/figma/render.md, «Поле ввода»; docs/project/figma/mapping.md,
  // «Правила отображения», п. 14).
  import type { Id } from "../../bundle.ts";
  import { mark, ref, SPACING } from "../../ids.ts";
  import { isAuto, type Box } from "../core/layout.ts";
  import { isRecord, type Base } from "../core/model.ts";
  import type { ComponentRenderer, Kept, Refusal, RenderContext, Target } from "../drawing/component.ts";
  import { paint } from "../foundation/color.ts";
  import { iconComponent, setIcon } from "../foundation/icon.ts";
  import { assignScale } from "../foundation/scale.ts";
  import type { Token } from "../foundation/token.ts";
  import { setText } from "../foundation/typography.ts";
  import { styleRanges } from "./text.ts";
  import type { TextContent } from "./textForm.ts";
  import {
      clearEnabled,
      clearIcon,
      clearShown,
      cursorHeight,
      fieldState,
      fieldText,
      fieldValues,
      needsBody,
      placeholderParts,
      shownText,
      type ClearVisibility,
      type FieldState,
  } from "./textFieldForm.ts";

  /** Цвет текста по состояниям (TextFieldColor.json, PlaceholderColor.json); `focused` дополнен `defaults.ts`. */
  type FieldColor = Record<FieldState, { solid: string }>;
  /** Подсказка поля (contracts/components/textField/definitions/Placeholder.json). */
  type Placeholder = { content: TextContent; typography: string; color: FieldColor };
  /** Край поля (contracts/components/textField/definitions/TextFieldEdge.json). */
  type Edge = { content: Record<FieldState, unknown>; gap: Token; verticalAlignment: "top" | "center" | "bottom" };
  /** Кнопка очистки (contracts/components/textField/definitions/ClearButton.json). */
  type ClearButton = { visibility: ClearVisibility; gap: Token; button: Base & { states: Record<string, unknown> } };
  /** Строки поля (contracts/components/textField/definitions/TextFieldLines.json). */
  type Lines = "single" | { multi: { min: number; max: { count: number } | "unlimited" } };
  type Alignment = "start" | "center" | "end";
  /** Модель `TextField` (contracts/components/textField/TextField.json). */
  type TextFieldModel = Base & {
      value: unknown;
      typography: string;
      color: FieldColor;
      alignment: Alignment;
      cursorColor: string;
      placeholder?: Placeholder;
      secure: boolean;
      lines: Lines;
      clearButton?: ClearButton;
      leading?: Edge;
      trailing?: Edge;
  };

  const AREA_ALIGN: Record<Alignment, "MIN" | "CENTER" | "MAX"> = { start: "MIN", center: "CENTER", end: "MAX" };
  const TEXT_ALIGN: Record<Alignment, "LEFT" | "CENTER" | "RIGHT"> = { start: "LEFT", center: "CENTER", end: "RIGHT" };
  const EDGE_ALIGN: Record<Edge["verticalAlignment"], "MIN" | "CENTER" | "MAX"> = {
      top: "MIN",
      center: "CENTER",
      bottom: "MAX",
  };
  const CURSOR_WIDTH = 2;

  /** Модель с полями `TextField`: модель проверена `tools/validate.py` и дополнена `defaults.ts`. */
  function isFieldModel(model: Base): model is TextFieldModel {
      return typeof model.typography === "string" && isRecord(model.color) && typeof model.cursorColor === "string";
  }

  function fieldModel(model: Base): TextFieldModel {
      if (!isFieldModel(model)) throw new TypeError("модель TextField без typography, color или cursorColor");
      return model;
  }

  /** По вертикали (п. 2): у `single` — по центру, у `multi` — у верха. */
  function crossAlign(model: TextFieldModel): "CENTER" | "MIN" {
      return model.lines === "single" ? "CENTER" : "MIN";
  }

  /** Прежний текстовый слой: шрифты до замены текста, обрезка, перенос и линия сбрасываются. */
  async function resetText(node: TextNode, ctx: RenderContext): Promise<void> {
      await ctx.fonts.loadText(node);
      node.textTruncation = "DISABLED";
      node.maxLines = null;
      node.textDecoration = "NONE";
  }

  /** Строки (п. 3): `single` — по содержимому, `multi` — перенос на всю ширину, `maxLines = count` с многоточием. */
  function setLines(node: TextNode, model: TextFieldModel): void {
      node.textAlignHorizontal = TEXT_ALIGN[model.alignment];
      if (model.lines === "single") {
          node.textAutoResize = "WIDTH_AND_HEIGHT";
          node.layoutSizingHorizontal = "HUG";
          return;
      }
      node.textAutoResize = "HEIGHT";
      node.layoutSizingHorizontal = "FILL";
      const { max } = model.lines.multi;
      if (typeof max === "object") {
          node.textTruncation = "ENDING";
          node.maxLines = max.count;
      }
  }

  /** Текст `text` (п. 3): стиль и цвет состояния, при `secure` — точки. */
  async function drawValue(area: FrameNode, model: TextFieldModel, state: FieldState, inner: Kept, ctx: RenderContext) {
      const node = ctx.take(inner, "text", "TEXT", () => figma.createText());
      await resetText(node, ctx);
      await setText(ctx, ctx.fonts, node, shownText(fieldText(model.value), model.secure), model.typography);
      node.fills = [paint(ctx, model.color[state].solid)];
      ctx.attach(area, node);
      node.name = "text";
      setLines(node, model);
  }

  /** Подсказка `placeholder` (п. 3): стиль и цвет подсказки, фрагменты — диапазоны, в `disabled` — без их цветов. */
  async function drawPlaceholder(
      area: FrameNode,
      model: TextFieldModel,
      state: FieldState,
      inner: Kept,
      ctx: RenderContext,
  ) {
      const { placeholder } = model;
      if (placeholder === undefined) return;
      const form = placeholderParts(placeholder.content, state !== "disabled");
      for (const name of form.replaced) {
          ctx.warn(`символ ${name} в подсказке поля заменён пробелом (docs/project/figma/render.md, «Поле ввода»)`);
      }
      const node = ctx.take(inner, "placeholder", "TEXT", () => figma.createText());
      await resetText(node, ctx);
      await setText(ctx, ctx.fonts, node, form.parts.map((part) => part.value).join(""), placeholder.typography);
      node.fills = [paint(ctx, placeholder.color[state].solid)];
      ctx.attach(area, node);
      node.name = "placeholder";
      await styleRanges(node, form.parts, ctx);
      setLines(node, model);
  }

  /** Курсор (п. 4): прямоугольник шириной 2 и высотой строки роли; в экземпляре — только если он есть в variant. */
  function drawCursor(area: FrameNode, model: TextFieldModel, role: string, inner: Kept, ctx: RenderContext): void {
      if (ctx.instance && !inner.has("cursor")) return;
      const node = ctx.take(inner, "cursor", "RECTANGLE", () => figma.createRectangle());
      ctx.attach(area, node);
      node.name = "cursor";
      const style = ctx.tokens.textStyle(role);
      node.resize(CURSOR_WIDTH, cursorHeight(style?.lineHeight, style?.fontSize));
      node.fills = [paint(ctx, model.cursorColor)];
  }

  /**
   * Раскладка области в теле (п. 2, 6): строка, обрезка, FILL по ширине (у корня `hug` — HUG). Корень Figma-компонента
   * с `fill` растягивать некуда: область обнимает текст, а растягивает её сборка компонентов по метке `fill`.
   */
  function layoutArea(area: FrameNode, root: Box, model: TextFieldModel): void {
      area.layoutMode = "HORIZONTAL";
      area.itemSpacing = 0;
      area.clipsContent = true;
      const hug = model.layout.width.sizing === "hug";
      const deferred = !hug && !isAuto(root.parent);
      area.layoutSizingHorizontal = hug || deferred ? "HUG" : "FILL";
      mark(area, deferred ? "horizontal" : "", "fill");
      area.layoutSizingVertical = "HUG";
  }

  /** Текстовая область `field` (п. 2–4): текст или подсказка, курсор в `focused` — после текста или перед подсказкой. */
  async function drawArea(root: Box, model: TextFieldModel, state: FieldState, kept: Kept, ctx: RenderContext) {
      const area = ctx.take(kept, "field", "FRAME", () => figma.createFrame());
      const inner = await ctx.layers(area);
      ctx.attach(root, area);
      area.name = "field";
      if (!ctx.instance) layoutArea(area, root, model);
      area.primaryAxisAlignItems = AREA_ALIGN[model.alignment];
      area.counterAxisAlignItems = crossAlign(model);
      const focused = state === "focused";
      const filled = fieldText(model.value) !== "";
      if (!filled && model.placeholder !== undefined) {
          if (focused) drawCursor(area, model, model.placeholder.typography, inner, ctx);
          await drawPlaceholder(area, model, state, inner, ctx);
      } else if (filled || !ctx.instance) {
          // Пустое поле без подсказки в теле — пустой слой `text` высотой строки роли: пустой фрейм с Auto Layout
          // Figma не сжимает (render.md, «Базовая модель», п. 4). В variant `filled = false` слоя `text` нет.
          await drawValue(area, model, state, inner, ctx);
          if (focused) drawCursor(area, model, model.typography, inner, ctx);
      }
      ctx.drop(inner);
  }

  /** В экземпляре поля меняется только символ кнопки (п. 5): слой `icon` вложенного экземпляра `Image`. */
  async function swapClearIcon(box: FrameNode, clear: ClearButton, ctx: RenderContext): Promise<void> {
      const icon = clearIcon(clear.button.states);
      const imageId = ctx.tokens.component("Image");
      const image = box.findAllWithCriteria({ types: ["INSTANCE"] }).find((node) => ref(node) === imageId);
      const slot = image?.findAllWithCriteria({ types: ["INSTANCE"] }).find((node) => ref(node, "slot") === "icon");
      if (icon === undefined || slot === undefined) return;
      const component = iconComponent(ctx, icon.name);
      if (component !== undefined) await setIcon(ctx, slot, component, icon.color);
  }

  /** Кнопка очистки (п. 5): фрейм с отступом `gap` слева, внутри `Pressable` с `enabled` от поля; символ — экземпляр. */
  async function drawClear(root: Box, clear: ClearButton, enabled: boolean, kept: Kept, ctx: RenderContext) {
      const box = ctx.take(kept, "clearButton", "FRAME", () => figma.createFrame());
      const inner = await ctx.layers(box);
      ctx.attach(root, box);
      box.name = "clearButton";
      if (ctx.instance) {
          await swapClearIcon(box, clear, ctx);
          return;
      }
      box.layoutMode = "HORIZONTAL";
      box.itemSpacing = 0;
      box.counterAxisAlignItems = "CENTER";
      box.layoutSizingHorizontal = "HUG";
      box.layoutSizingVertical = "HUG";
      assignScale(ctx, box, "paddingLeft", SPACING, clear.gap);
      const entry = { Pressable: { ...clear.button, enabled } };
      await ctx.withInstances(() => ctx.draw(entry, box, inner, `${ctx.at}.clearButton.button`, "button"));
      ctx.drop(inner);
  }

  /** Край (п. 7): фрейм на всю высоту корня с отступом `gap` к тексту и деревом состояния по `verticalAlignment`. */
  async function drawEdge(
      root: Box,
      edge: Edge,
      slot: "leading" | "trailing",
      state: FieldState,
      kept: Kept,
      ctx: RenderContext,
  ) {
      const box = ctx.take(kept, slot, "FRAME", () => figma.createFrame());
      const inner = await ctx.layers(box);
      ctx.attach(root, box);
      box.name = slot;
      box.layoutMode = "VERTICAL";
      box.itemSpacing = 0;
      box.primaryAxisAlignItems = EDGE_ALIGN[edge.verticalAlignment];
      box.counterAxisAlignItems = "CENTER";
      box.layoutSizingHorizontal = "HUG";
      box.layoutSizingVertical = "FILL";
      assignScale(ctx, box, slot === "leading" ? "paddingRight" : "paddingLeft", SPACING, edge.gap);
      await ctx.draw(edge.content[state], box, inner, `${ctx.at}.${slot}.content.${state}`, "content");
      ctx.drop(inner);
  }

  /**
   * `TextField`: экземпляр `filled` × `state`; края или кнопка очистки не одним `Image`-символом — тело без сообщения
   * (п. 1). Слои корня — край `leading`, область `field`, кнопка `clearButton`, край `trailing` (п. 2).
   */
  export const textField: ComponentRenderer = {
      name: "TextField",
      textProperty: "value",

      /** Строка без промежутков, содержимое с начала (п. 2). */
      setup(frame) {
          frame.layoutMode = "HORIZONTAL";
          frame.itemSpacing = 0;
          frame.primaryAxisAlignItems = "MIN";
      },

      variant(model: Base, contract: Id): Target {
          return { id: contract, values: fieldValues(fieldText(model.value), model.enabled) };
      },

      refuseInstance(model: Base): Refusal | undefined {
          return needsBody(model) ? {} : undefined;
      },

      async content(root, base, kept, ctx) {
          const model = fieldModel(base);
          const state = fieldState(ctx.active(model));
          const filled = fieldText(model.value) !== "";
          root.counterAxisAlignItems = crossAlign(model);
          if (model.leading !== undefined) await drawEdge(root, model.leading, "leading", state, kept, ctx);
          await drawArea(root, model, state, kept, ctx);
          const clear = model.clearButton;
          if (clear !== undefined && clearShown(clear.visibility, state, filled)) {
              await drawClear(root, clear, clearEnabled(state, filled), kept, ctx);
          }
          if (model.trailing !== undefined) await drawEdge(root, model.trailing, "trailing", state, kept, ctx);
      },
  };
  ```
- [x] 3. `index.ts` — импорт и строка реестра:
  ```ts
  import { text } from "./components/text.ts";
  import { textField } from "./components/textField.ts";
  ```
  ```ts
  const REGISTRY: readonly ComponentRenderer[] = [text, image, badge, pressable, container, textField];
  ```
- [x] 4. Запустить `npm --prefix figma-plugin run format` — код выхода 0
- [x] 5. Запустить проверки:
  - `npm --prefix figma-plugin run typecheck` — код выхода 0, вывода `tsc` нет
  - `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`
  - `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
  - `npm --prefix figma-plugin run lint` — код выхода 0, вывода oxlint нет
- [x] 6. Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] 7. Коммит «Плагин Figma рисует TextField отрисовщиком из реестра»

### Задача 4: символ в подсказке — в `render.md`
- Изменить: `docs/project/figma/render.md:265` — п. 3 «Поле ввода»

Без логики — тест: не применим, проверки языка не применимы.

- [x] 1. В конец п. 3 («…`multi` — перенос на всю ширину, `maxLines = count` с многоточием.») дописать:
  ```markdown
  Символ в подсказке, в том числе по краю, заменяется пробелом с сообщением: в Figma-компоненте подсказка — один
  текстовый слой.
  ```
  с переносом строк до 120 символов, как соседние строки пункта.
- [x] 2. Коммит «Символ в подсказке поля — пробел с сообщением»

### Приёмка
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin test` — код выхода 0, `ℹ fail 0`
- [ ] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] Что даёт этот PR — `TextField` в `REGISTRY`, `RENDERED` содержит `TextField`, `TEXT_PROPERTY` — `TextField → value`
- [ ] Крайние случаи обработаны: пустое поле без подсказки, `secure` с составными символами, `multi` с `unlimited`, кнопка очистки скрыта по `visibility`, символ в подсказке
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам
- [ ] Документация: `render.md`, «Поле ввода», п. 3 — задача 4

## Открыто
- нет

## После завершения
- Проверка в Figma — в открытом PR, до слияния; сценарий ниже переносится в «Вручную» PR (`docs/project/figma/check.md`, «Шаги»).
- Сборка для проверки: `python3 tools/bundle.py`, `npm --prefix figma-plugin run build`; дальше — по `docs/project/figma/check.md`.
- Ручная проверка в Figma (тестовый файл PluginTest), сценарий:
  1. «Построить компоненты» → Components: Component Set `TextField` — 6 variant `filled` × `state`, общая ширина, область `field` растянута (метка `fill`), символ кнопки очистки выставлен наружу.
  2. «Отрисовать образцы» → `emailEmpty`, `email`, `disabledFilled` — экземпляры; `filled` по пустоте `value`, `disabled` при `enabled = false`.
  3. Поле с краем (`search`) — тело без сообщения, края на всю высоту, отступ `gap`.
  4. `password` — точки; `message` (`multi`) — перенос и многоточие по `maxLines`; длинный `single` — обрезка краем области; `min` (пустое поле без подсказки) — область высотой строки роли, а не 100×100.
  5. Курсор — только в variant и пресете с `state = focused`: после текста или перед подсказкой.
  6. Кнопка очистки: `whileNotEmpty` у пустого поля — слоя нет; `enabled = false` у пустого или выключенного.
  7. Символ в подсказке — пробел и сообщение в отчёте.
  8. Повторный прогон обновляет прежние слои, а не создаёт новые.
  9. Экземпляр поля без `placeholder` — подсказка скрыта и остаётся скрытой после повторного «Построить компоненты» (`hasPlaceholder`: `fixProperties` закрепляет только прямых детей корня, а подсказка лежит в `field`). Не держится — отдельная задача с согласия пользователя.
  Нет образца для 3, 6, 7 — временная модель через `samples/<случай>.json`, удаляется до коммита (`check.md`, «Нашлось расхождение»).
