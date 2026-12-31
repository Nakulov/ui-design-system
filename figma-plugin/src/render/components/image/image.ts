// Отрисовка `Image` и источника изображения для компонентов, чей контракт ссылается на `ImageSource`
// (docs/project/figma/render.md, «Изображение»; docs/project/figma/mapping.md, «Правила отображения», п. 12).
import type { Id } from "../../../bundle.ts";
import type { Box } from "../../core/layout.ts";
import { isRecord, type Base, type Layout } from "../../core/model.ts";
import type { ComponentRenderer, Kept, RenderContext, Target } from "../../drawing/component.ts";
import type { Size } from "../../drawing/corners.ts";
import { paint } from "../../foundation/color.ts";
import { iconComponent, setIcon } from "../../foundation/icon.ts";
import type { Color } from "../../foundation/token.ts";
import { errorText } from "../../foundation/tokens.ts";
import {
    iconFit,
    imageTransform,
    isUnreachable,
    type Axes,
    type ImageAlignment,
    type ImageScale,
} from "./imageForm.ts";

/** Ресурс темы (contracts/components/image/definitions/resource/ImageResource.json). */
export type ImageResource = { icon: { name: string; color: Color } };
/** Картинка по адресу (contracts/components/image/definitions/remote/ImageRemote.json). */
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
    // Прежний слой мог остаться растянутым (FILL) с прошлой отрисовки: собственный размер, пока fitIcon не впишет.
    instance.layoutSizingHorizontal = "FIXED";
    instance.layoutSizingVertical = "FIXED";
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
