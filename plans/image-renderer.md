# Image рисуется отрисовщиком из реестра

**Цель:** плагин Figma снова рисует `Image` — отрисовщиком `image` в реестре новой отрисовки.
**Архитектура:** `components/image.ts` — отрисовщик для `REGISTRY` и экспорт `drawSource` (источник изображения для компонентов, чей контракт ссылается на `ImageSource`, — Badge #459). Чистые расчёты — `components/imageForm.ts` без Figma API с тестом `node --test`. Перенос прежней отрисовки из `figma-plugin/src/render.ts` (`2cc55c2`, :81-118, :1399-1413, :1691-1780) на интерфейсы `ComponentRenderer` и `RenderContext`.
**Стек:** TypeScript, Figma Plugin API, `node:test`, oxlint, oxfmt.

---

## Ограничения
- Не трогать: `docs/project/figma/render.md` «Изображение» и `docs/project/figma/mapping.md` п. 12 — смысл Image переносится как есть (журнал груминга, «Проектные решения»).
- Не трогать: `contracts/` — новый образец ради проверки смещения не добавляется: смещение не по центру проверяется автотестами расчёта (журнал груминга).
- `components/` берёт из `drawing/` только типы, другой компонент — только по `$ref` контракта (`docs/project/architecture/figma-plugin.md`, «Правила»).

## Обзор
- Что реализуется: отрисовщик `image` — variant `resource` (символ) и `remote` (картинка по адресу), заглушки `error`/`placeholder`, адрес `.invalid`, кеш картинок на сборку; экспорт `drawSource` для Badge.
- Какую проблему решает, что даёт: на страницах `Samples`, `Screens`, `Components` вместо Image сейчас сообщение «компонент не поддерживается и не отрисован».
- Как встраивается: строка `image` в `REGISTRY` (`render/index.ts:9`); `RENDERED` и страница `Components` подхватывают её сами.
- Критерии цели:
  - Image рисуется на `Components`, `Samples`, `Screens` без сообщения «не поддерживается»;
  - тесты расчётов (`imageForm.test.ts`) зелёные;
  - ручная проверка в Figma по шести пунктам «После завершения» проходит.

## Контекст
- Задействованные файлы:
  - `figma-plugin/src/render/index.ts:9` — `REGISTRY = [text]`
  - `figma-plugin/src/render/drawing/component.ts` — `ComponentRenderer`, `RenderContext`, `Kept`, `Target`
  - `figma-plugin/src/render/drawing/root.ts:20` — `finishRoot`: в экземпляре лишние слои скрывает, в теле удаляет
  - `figma-plugin/src/render/components/text.ts` — образец отрисовщика; `textForm.ts` — образец файла расчётов
  - `figma-plugin/src/render/foundation/icon.ts` — `iconComponent`, `setIcon`; `foundation/color.ts:7` — `paint`
  - `figma-plugin/src/render/foundation/tokens.ts:17` — `errorText`
  - `contracts/components/image/definitions/*.json` — `ImageSource`, `ImageRemote`, `ImageAlignment`, `ImageScale`
- Паттерны: отрисовщик — объект `ComponentRenderer` с `variant` и `content`, проверка модели guard-функцией (`text.ts:38`); отложенные шаги — `ctx.defer` (прежде `placements`); слой места — `ctx.take`, в корень — `ctx.attach`.
- Зависимости: `foundation/` (`icon.ts`, `color.ts`, `tokens.ts`, `token.ts`), `core/` (`layout.ts` — `Box`, `model.ts` — `Base`, `Layout`, `isRecord`), типы `drawing/component.ts`.

## Структура файлов
- Создать: `figma-plugin/src/render/components/imageForm.ts` — расчёты Image без Figma API: недоступный адрес, вписывание символа, смещение картинки
- Создать: `figma-plugin/src/render/components/imageForm.test.ts` — случаи трёх расчётов
- Создать: `figma-plugin/src/render/components/image.ts` — отрисовка источника изображения: отрисовщик `image` и `drawSource`; вход: `drawSource(root: Box, source: ImageSource, layout: Layout, fit: boolean, kept: Kept, ctx: RenderContext): Promise<void>`
- Изменить: `figma-plugin/src/render/index.ts:3,9` — импорт `image`, строка в `REGISTRY`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — «отрисовка источника — экспорт `image.ts`» (вариант А).
- Решения:
  - `drawSource` экспортируется из `image.ts` — `ImageSource` определение контракта Image, `$ref` Badge ведёт в него (груминг);
  - кеш `url → Promise<{ image, size }>` — словарь модуля в `image.ts`, на сборку, как прежде (`render.ts:111` в `2cc55c2`);
  - картинка не загрузилась в экземпляре — `kept.delete("image")`: `finishRoot` не скрывает слой, остаётся нейтральная заглушка компонента (render.md «Изображение», п. 1);
  - экземпляр определяется по `root.type === "INSTANCE"`, а не `ctx.instance`: `drawSource` получит и корень Badge (#459), как прежде (`render.ts:1718`);
  - адрес `.invalid` не загружается и не даёт сообщения — проверка до загрузки, без исключения ради ветвления;
  - растяжение слоя картинки у оси `hug` с `min`/`max` — условием в `image.ts`, как `sizeText` в `text.ts` (груминг).
- Как вписывается в систему: строка реестра; `Image` без `setup` — раскладка по умолчанию (строка, по центру), как прежде (`render.ts:358`).
- Обратная совместимость: не нужна — Image сейчас не рисуется; смысл в Figma прежний.
- Отклонено: отдельный файл `components/imageSource.ts` — у компонента два файла кода ради одного потребителя (груминг).

## Технические детали
- Модель: `{ Image: Base & { source: { resource: { icon: { name, color } } } | { remote: { origin: { url }, scale: "fit" | "crop", alignment, placeholder?, error? } } } }`.
- variant: `{ id: contract, values: { source: "resource" | "remote" } }`.
- Места слоёв: `icon` — экземпляр `icon/<имя>`; `image` — прямоугольник с заливкой-картинкой.
- Поток `remote`: библиотека (`ctx.library`) → заглушка `surface2`; `.invalid` → неудача без сообщения; загрузка (кеш) → неудача с сообщением или картинка; картинка: размер картинки, FILL по осям, `scaleMode` FIT/FILL, при `alignment ≠ center` — `imageTransform` с `scaleMode: "CROP"` в `ctx.defer`.
- Поток `resource`: экземпляр символа в собственном размере; при `fit` и оси не `hug` — `ctx.defer` → `iconFit` по области корня без отступов: квадратная — FILL по обеим осям, иначе масштаб.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: плагин рисует Image
  - [x] Задача 1: расчёты Image без Figma API
  - [x] Задача 2: отрисовщик Image в реестре
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Проверка в Figma в открытом PR по `docs/project/figma/check.md` — сценарий в «После завершения».

## PR 1: плагин рисует Image
**Объём:** `figma-plugin/src/render/components/imageForm.ts`, `imageForm.test.ts`, `image.ts`, `figma-plugin/src/render/index.ts` — Image в реестре новой отрисовки; ≈ 4 файла

### Задача 1: расчёты Image без Figma API
- Создать: `figma-plugin/src/render/components/imageForm.ts` — недоступный адрес, вписывание символа, смещение картинки
- Создать: `figma-plugin/src/render/components/imageForm.test.ts` — случаи трёх расчётов

- [x] 1. Тест: `figma-plugin/src/render/components/imageForm.test.ts`
  ```ts
  import assert from "node:assert/strict";
  import { test } from "node:test";
  import { iconFit, imageTransform, isUnreachable } from "./imageForm.ts";

  test("хост в домене .invalid — недоступен", () => {
      assert.equal(isUnreachable("https://cdn.example.invalid/items/42.jpg"), true);
      assert.equal(isUnreachable("https://CDN.EXAMPLE.INVALID/items/42.jpg"), true);
      assert.equal(isUnreachable("https://cdn.example.invalid:8080/items/42.jpg"), true);
  });

  test("хост invalid целиком — недоступен", () => {
      assert.equal(isUnreachable("https://invalid/42.jpg"), true);
  });

  test("invalid не в конце хоста или в пути — адрес обычный", () => {
      assert.equal(isUnreachable("https://invalid.example.com/42.jpg"), false);
      assert.equal(isUnreachable("https://example.com/invalid/42.invalid"), false);
      assert.equal(isUnreachable("https://example.invalidx/42.jpg"), false);
  });

  test("не адрес — не недоступен", () => {
      assert.equal(isUnreachable("product.invalid"), false);
  });

  test("квадратная область при осях не hug — символ растягивается", () => {
      const fit = iconFit({ width: 48, height: 48 }, { width: 16, height: 16 }, { width: false, height: false });
      assert.equal(fit, "fill");
  });

  test("неквадратная область — масштаб по меньшей оси", () => {
      const fit = iconFit({ width: 48, height: 32 }, { width: 16, height: 16 }, { width: false, height: false });
      assert.deepEqual(fit, { width: 32, height: 32 });
  });

  test("ось hug не ограничивает масштаб", () => {
      const fit = iconFit({ width: 48, height: 10 }, { width: 16, height: 16 }, { width: false, height: true });
      assert.deepEqual(fit, { width: 48, height: 48 });
  });

  test("обе оси hug — собственный размер", () => {
      const fit = iconFit({ width: 48, height: 32 }, { width: 16, height: 16 }, { width: true, height: true });
      assert.deepEqual(fit, { width: 16, height: 16 });
  });

  test("пустая область — масштаб не меньше 0,01", () => {
      const fit = iconFit({ width: 0, height: 10 }, { width: 100, height: 100 }, { width: false, height: false });
      assert.deepEqual(fit, { width: 1, height: 1 });
  });

  test("crop: видна доля картинки по широкой оси, сдвиг по alignment", () => {
      const layer = { width: 100, height: 100 };
      const picture = { width: 200, height: 100 };
      assert.deepEqual(imageTransform(layer, picture, "crop", "topStart"), [
          [0.5, 0, 0],
          [0, 1, 0],
      ]);
      assert.deepEqual(imageTransform(layer, picture, "crop", "center"), [
          [0.5, 0, 0.25],
          [0, 1, 0],
      ]);
      assert.deepEqual(imageTransform(layer, picture, "crop", "bottomEnd"), [
          [0.5, 0, 0.5],
          [0, 1, 0],
      ]);
  });

  test("fit: поля по узкой оси, сдвиг по alignment", () => {
      const layer = { width: 100, height: 100 };
      const picture = { width: 200, height: 100 };
      assert.deepEqual(imageTransform(layer, picture, "fit", "bottomCenter"), [
          [1, 0, 0],
          [0, 2, -1],
      ]);
      assert.deepEqual(imageTransform(layer, picture, "fit", "centerStart"), [
          [1, 0, 0],
          [0, 2, -0.5],
      ]);
  });
  ```
- [x] 2. Минимальный код: `figma-plugin/src/render/components/imageForm.ts`
  ```ts
  // Расчёты Image без Figma API: недоступный адрес, вписывание символа, смещение картинки
  // (docs/project/figma/render.md, «Изображение»).

  /** Размер слоя, символа или картинки. */
  export type Size = { width: number; height: number };
  /** Оси с размером `hug`: по ним символ не вписывается. */
  export type Axes = { width: boolean; height: boolean };
  /** Как картинка заполняет слой (contracts/components/image/definitions/ImageScale.json). */
  export type ImageScale = "fit" | "crop";
  /** Положение картинки в слое (contracts/components/image/definitions/ImageAlignment.json). */
  export type ImageAlignment =
      | "topStart"
      | "topCenter"
      | "topEnd"
      | "centerStart"
      | "center"
      | "centerEnd"
      | "bottomStart"
      | "bottomCenter"
      | "bottomEnd";
  /** `imageTransform` заливки-картинки: видимая доля картинки и её сдвиг по осям. */
  export type ImageMatrix = [[number, number, number], [number, number, number]];
  /** Символ растягивается по области (`fill`) или получает размер. */
  export type IconFit = "fill" | Size;

  /** Доли сдвига картинки по осям для положения. */
  const SHARES: Record<ImageAlignment, [number, number]> = {
      topStart: [0, 0],
      topCenter: [0.5, 0],
      topEnd: [1, 0],
      centerStart: [0, 0.5],
      center: [0.5, 0.5],
      centerEnd: [1, 0.5],
      bottomStart: [0, 1],
      bottomCenter: [0.5, 1],
      bottomEnd: [1, 1],
  };

  const HOST = /^[a-z][a-z0-9+.-]*:\/\/([^/?#:]+)/iu;

  /** Область квадратная с точностью до полпикселя: размеры слоёв Figma дробные. */
  const SQUARE_TOLERANCE = 0.5;

  /** Хост адреса в зарезервированном домене `.invalid` (RFC 2606): картинка заведомо недоступна (п. 4). */
  export function isUnreachable(url: string): boolean {
      const host = HOST.exec(url)?.[1].toLowerCase();
      return host !== undefined && (host === "invalid" || host.endsWith(".invalid"));
  }

  /**
   * Вписывание символа `icon` в область корня без отступов `area` (п. 2): квадратная область при осях не `hug` —
   * `fill`; иначе масштаб с сохранением пропорций по осям не `hug`, не меньше 0,01; обе оси `hug` — собственный размер.
   */
  export function iconFit(area: Size, icon: Size, hug: Axes): IconFit {
      if (hug.width && hug.height) return icon;
      if (!hug.width && !hug.height && Math.abs(area.width - area.height) < SQUARE_TOLERANCE) return "fill";
      const byWidth = hug.width ? Infinity : area.width / icon.width;
      const byHeight = hug.height ? Infinity : area.height / icon.height;
      const scale = Math.max(Math.min(byWidth, byHeight), 0.01);
      return { width: icon.width * scale, height: icon.height * scale };
  }

  /** Смещение картинки `picture` в слое `layer` по `scale` и `alignment` (строка `remote.alignment`). */
  export function imageTransform(layer: Size, picture: Size, scale: ImageScale, alignment: ImageAlignment): ImageMatrix {
      const byWidth = layer.width / picture.width;
      const byHeight = layer.height / picture.height;
      const factor = scale === "fit" ? Math.min(byWidth, byHeight) : Math.max(byWidth, byHeight);
      const fractionX = layer.width / (picture.width * factor);
      const fractionY = layer.height / (picture.height * factor);
      const [shareX, shareY] = SHARES[alignment];
      return [
          [fractionX, 0, (1 - fractionX) * shareX],
          [0, fractionY, (1 - fractionY) * shareY],
      ];
  }
  ```
- [x] 3. Запустить `npm --prefix figma-plugin run format` — код выхода 0 (после правки: форматирует новые файлы)
- [x] 4. Запустить `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`
- [x] 5. Запустить проверки языка: `npm --prefix figma-plugin run typecheck` — код выхода 0, вывода нет; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0, вывода нет
- [x] 6. Коммит — тест и код вместе

### Задача 2: отрисовщик Image в реестре
- Создать: `figma-plugin/src/render/components/image.ts` — отрисовка источника изображения
- Изменить: `figma-plugin/src/render/index.ts:3,9` — импорт `image`, строка `REGISTRY`

Тест: не применим — код вызывает Figma API, подставного API нет (TS-TEST-2); расчёты покрыты в задаче 1, отрисовка проверяется в Figma («После завершения»).

- [x] 1. Код: `figma-plugin/src/render/components/image.ts`
  ```ts
  // Отрисовка `Image` и источника изображения для компонентов, чей контракт ссылается на `ImageSource`
  // (docs/project/figma/render.md, «Изображение»; docs/project/figma/mapping.md, «Правила отображения», п. 12).
  import type { Id } from "../../bundle.ts";
  import type { Box } from "../core/layout.ts";
  import { isRecord, type Base, type Layout } from "../core/model.ts";
  import type { ComponentRenderer, Kept, RenderContext, Target } from "../drawing/component.ts";
  import { paint } from "../foundation/color.ts";
  import { iconComponent, setIcon } from "../foundation/icon.ts";
  import type { Color } from "../foundation/token.ts";
  import { errorText } from "../foundation/tokens.ts";
  import {
      iconFit,
      imageTransform,
      isUnreachable,
      type Axes,
      type ImageAlignment,
      type ImageScale,
      type Size,
  } from "./imageForm.ts";

  /** Ресурс темы (contracts/components/image/definitions/ImageResource.json). */
  export type ImageResource = { icon: { name: string; color: Color } };
  /** Картинка по адресу (contracts/components/image/definitions/ImageRemote.json). */
  export type ImageRemote = {
      origin: { url: string };
      scale: ImageScale;
      alignment: ImageAlignment;
      placeholder?: ImageResource;
      error?: ImageResource;
  };
  /** Источник изображения (contracts/components/image/definitions/ImageSource.json). */
  export type ImageSource = { resource: ImageResource } | { remote: ImageRemote };

  /** Модель `Image` (contracts/components/image/Image.json). */
  type ImageModel = Base & { source: ImageSource };
  /** Загруженная картинка и её собственный размер. */
  type Loaded = { image: Image; size: Size };

  /** Загруженные картинки по адресу за сборку: пресет рисует одну картинку в сотнях вариантов. */
  const images = new Map<string, Promise<Loaded>>();

  async function fetchImage(url: string): Promise<Loaded> {
      const image = await figma.createImageAsync(url);
      return { image, size: await image.getSizeAsync() };
  }

  function loadImage(url: string): Promise<Loaded> {
      let loaded = images.get(url);
      if (loaded === undefined) {
          loaded = fetchImage(url);
          images.set(url, loaded);
      }
      return loaded;
  }

  /** Модель с полем `source`: модель проверена `tools/validate.py` и дополнена `defaults.ts`. */
  function isImageModel(model: Base): model is ImageModel {
      return isRecord(model.source);
  }

  function imageModel(model: Base): ImageModel {
      if (!isImageModel(model)) throw new TypeError("модель Image без source");
      return model;
  }

  /** Символ растягивается по квадратной области корня или масштабируется (п. 2); после обхода — размеры готовы. */
  function fitIcon(root: Box, instance: InstanceNode, hug: Axes): void {
      const area = {
          width: root.width - root.paddingLeft - root.paddingRight,
          height: root.height - root.paddingTop - root.paddingBottom,
      };
      const fit = iconFit(area, { width: instance.width, height: instance.height }, hug);
      if (fit === "fill") {
          instance.layoutSizingHorizontal = "FILL";
          instance.layoutSizingVertical = "FILL";
      } else {
          instance.resize(fit.width, fit.height);
      }
  }

  /** Символ ресурса в слое `icon`; `fitTo` — вписать в корень по осям не `hug` (п. 2), без него — собственный размер. */
  async function drawResource(
      root: Box,
      resource: ImageResource,
      fitTo: Layout | undefined,
      kept: Kept,
      ctx: RenderContext,
  ): Promise<void> {
      const component = iconComponent(ctx, resource.icon.name);
      if (component === undefined) return;
      const instance = ctx.take(kept, "icon", "INSTANCE", () => component.createInstance());
      await setIcon(ctx, instance, component, resource.icon.color);
      ctx.attach(root, instance);
      if (fitTo === undefined) return;
      const hug = { width: fitTo.width.sizing === "hug", height: fitTo.height.sizing === "hug" };
      if (hug.width && hug.height) return;
      ctx.defer(() => {
          fitIcon(root, instance, hug);
      });
  }

  /** Слой картинки `image` в корне. */
  function imageLayer(root: Box, kept: Kept, ctx: RenderContext): RectangleNode {
      const layer = ctx.take(kept, "image", "RECTANGLE", () => figma.createRectangle());
      ctx.attach(root, layer);
      layer.name = "image";
      return layer;
  }

  /** В библиотеке вместо картинки по адресу — нейтральная заливка (docs/project/figma/mapping.md, п. 12). */
  function drawStub(root: Box, layout: Layout, kept: Kept, ctx: RenderContext): void {
      const layer = imageLayer(root, kept, ctx);
      if (layout.width.sizing !== "hug") layer.layoutSizingHorizontal = "FILL";
      if (layout.height.sizing !== "hug") layer.layoutSizingVertical = "FILL";
      layer.fills = [paint(ctx, "surface2")];
  }

  /**
   * Загруженная картинка в собственном размере; ось не `hug` и ось `hug` с `min` или `max` растягивают слой: корень
   * обнимает картинку в пределах `min` и `max` (п. 3). Смещение не по центру — после обхода, по размеру слоя.
   */
  function drawPicture(root: Box, remote: ImageRemote, loaded: Loaded, layout: Layout, kept: Kept, ctx: RenderContext) {
      const layer = imageLayer(root, kept, ctx);
      layer.resize(loaded.size.width, loaded.size.height);
      if (layout.width.sizing !== "hug" || root.minWidth !== null || root.maxWidth !== null) {
          layer.layoutSizingHorizontal = "FILL";
      }
      if (layout.height.sizing !== "hug" || root.minHeight !== null || root.maxHeight !== null) {
          layer.layoutSizingVertical = "FILL";
      }
      const imageHash = loaded.image.hash;
      layer.fills = [{ type: "IMAGE", imageHash, scaleMode: remote.scale === "fit" ? "FIT" : "FILL" }];
      if (remote.alignment === "center") return;
      ctx.defer(() => {
          const size = { width: layer.width, height: layer.height };
          const matrix = imageTransform(size, loaded.size, remote.scale, remote.alignment);
          layer.fills = [{ type: "IMAGE", imageHash, scaleMode: "CROP", imageTransform: matrix }];
      });
  }

  /**
   * Картинка не загрузилась (п. 1, 4): в экземпляре — заглушка компонента, в теле — символ `error`, иначе `placeholder`.
   * `reason` — причина для сообщения; без неё (адрес `.invalid`) — без сообщения.
   */
  async function drawFailed(
      root: Box,
      remote: ImageRemote,
      reason: string | undefined,
      kept: Kept,
      ctx: RenderContext,
  ): Promise<void> {
      const { url } = remote.origin;
      if (root.type === "INSTANCE") {
          // В экземпляре variant remote нет слоя символа: слой картинки с заглушкой не скрывается как лишний.
          kept.delete("image");
          if (reason !== undefined) ctx.warn(`картинка ${url} не загрузилась, показана заглушка: ${reason}`);
          return;
      }
      const fallback = remote.error ?? remote.placeholder;
      if (reason !== undefined) {
          const shown = fallback === undefined ? "" : `, показан символ ${fallback.icon.name}`;
          ctx.warn(`картинка ${url} не загрузилась${shown}: ${reason}`);
      }
      if (fallback !== undefined) await drawResource(root, fallback, undefined, kept, ctx);
  }

  /** Картинка по адресу: в библиотеке — заглушка, адрес `.invalid` не загружается, загруженная — из кеша сборки. */
  async function drawRemote(root: Box, remote: ImageRemote, layout: Layout, kept: Kept, ctx: RenderContext) {
      if (ctx.library) {
          drawStub(root, layout, kept, ctx);
          return;
      }
      const { url } = remote.origin;
      if (isUnreachable(url)) {
          await drawFailed(root, remote, undefined, kept, ctx);
          return;
      }
      let loaded: Loaded;
      try {
          loaded = await loadImage(url);
      } catch (error) {
          await drawFailed(root, remote, errorText(error), kept, ctx);
          return;
      }
      drawPicture(root, remote, loaded, layout, kept, ctx);
  }

  /**
   * Источник изображения в корне `root`: символ `resource` или картинка `remote`. `fit` — вписывать символ в размер
   * корня по `layout` (п. 2), иначе собственный размер. Для компонентов, чей контракт ссылается на `ImageSource`.
   */
  export async function drawSource(
      root: Box,
      source: ImageSource,
      layout: Layout,
      fit: boolean,
      kept: Kept,
      ctx: RenderContext,
  ): Promise<void> {
      if ("resource" in source) await drawResource(root, source.resource, fit ? layout : undefined, kept, ctx);
      else await drawRemote(root, source.remote, layout, kept, ctx);
  }

  /** `Image`: variant `resource` — символ, вписанный в размер; `remote` — картинка по адресу. */
  export const image: ComponentRenderer = {
      name: "Image",

      variant(model: Base, contract: Id): Target {
          const remote = isImageModel(model) && "remote" in model.source;
          return { id: contract, values: { source: remote ? "remote" : "resource" } };
      },

      async content(root, base, kept, ctx) {
          const model = imageModel(base);
          await drawSource(root, model.source, model.layout, true, kept, ctx);
      },
  };
  ```
- [x] 2. Изменить `figma-plugin/src/render/index.ts`: импорт и строка реестра
  ```ts
  // было
  import type { Report } from "../report.ts";
  import { text } from "./components/text.ts";
  …
  const REGISTRY: readonly ComponentRenderer[] = [text];

  // стало
  import type { Report } from "../report.ts";
  import { image } from "./components/image.ts";
  import { text } from "./components/text.ts";
  …
  const REGISTRY: readonly ComponentRenderer[] = [text, image];
  ```
- [x] 3. Запустить `npm --prefix figma-plugin run format` — код выхода 0 (после правки)
- [x] 4. Запустить проверки языка: `npm --prefix figma-plugin run typecheck` — код выхода 0, вывода нет; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0, вывода нет
- [x] 5. Запустить `npm --prefix figma-plugin run build` — код выхода 0 (до коммита: плагин собирается)
- [x] 6. Коммит — `image.ts` и строка реестра вместе

### Приёмка
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `Image` в `REGISTRY`, `RENDERED` содержит `Image`
- [x] Крайние случаи обработаны: нет символа (`iconComponent` — сообщение), адрес `.invalid` (без сообщения), неудачная загрузка в экземпляре (заглушка) и в теле (`error` → `placeholder` → пусто), библиотека (заглушка `surface2`), обе оси `hug` (символ в собственном размере)
- [x] Последний блок: критерии цели из «Обзора» — по пунктам

## Открыто
Нет.

## После завершения
- Ручная проверка в Figma по `docs/project/figma/check.md` в открытом PR: ассистент собирает `python3 tools/bundle.py` и `npm --prefix figma-plugin run build`, пользователь открывает `build/bundle.json` и выполняет «Построить foundation», «Построить компоненты», «Отрисовать образцы», «Отрисовать экраны». Что смотреть:
  1. `Components` — Component Set `Image` с variant `resource` и `remote`, в `remote` нейтральная заглушка;
  2. `Image#icon` — экземпляр, символ нужного цвета в собственном размере; `Image#appIcon` — экземпляр, символ растянут по квадратной области — `xl` × `xl` без отступов `s` (FILL по обеим осям, render.md «Изображение», п. 2), цвет `onPrimaryContainer`;
  3. `Image#avatarOnline` — картинка загружена, `crop` по центру;
  4. `Image#max` — корень обнимает картинку в пределах `max`, `fit` по центру;
  5. `Image#productPhoto` — адрес `.invalid`, заглушка, без сообщения в отчёте;
  6. повторная отрисовка не множит слои.
