// Отрисовка `TextField` (docs/project/figma/render.md, «Поле ввода»; docs/project/figma/mapping.md,
// «Правила отображения», п. 14).
import type { Id } from "../../../bundle.ts";
import { mark, ref, SPACING } from "../../../ids.ts";
import { isAuto, type Box } from "../../core/layout.ts";
import { isRecord, type Base } from "../../core/model.ts";
import type { ComponentRenderer, Kept, Refusal, RenderContext, Target } from "../../drawing/component.ts";
import { paint } from "../../foundation/color.ts";
import { iconComponent, setIcon } from "../../foundation/icon.ts";
import { assignScale } from "../../foundation/scale.ts";
import type { Token } from "../../foundation/token.ts";
import { setText } from "../../foundation/typography.ts";
import { styleRanges } from "../text/text.ts";
import type { TextContent } from "../text/textForm.ts";
import {
    clearEnabled,
    clearIcon,
    clearShown,
    cursorHeight,
    fieldFilled,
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
/** Подсказка поля (contracts/components/textField/definitions/placeholder/Placeholder.json). */
type Placeholder = { content: TextContent; typography: string; color: FieldColor };
/** Край поля (contracts/components/textField/definitions/edge/TextFieldEdge.json). */
type Edge = { content: Record<FieldState, unknown>; gap: Token; verticalAlignment: "top" | "center" | "bottom" };
/** Кнопка очистки (contracts/components/textField/definitions/clearButton/ClearButton.json). */
type ClearButton = { visibility: ClearVisibility; gap: Token; button: Base & { states: Record<string, unknown> } };
/** Строки поля (contracts/components/textField/definitions/lines/TextFieldLines.json). */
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

/** Текстовый слой области (п. 3): прежний слой сброшен, затем текст, стиль роли и цвет. */
async function drawFieldText(
    area: FrameNode,
    layer: { name: "text" | "placeholder"; text: string; typography: string; color: string },
    inner: Kept,
    ctx: RenderContext,
): Promise<TextNode> {
    const node = ctx.take(inner, layer.name, "TEXT", () => figma.createText());
    await resetText(node, ctx);
    await setText(ctx, ctx.fonts, node, layer.text, layer.typography);
    node.fills = [paint(ctx, layer.color)];
    ctx.attach(area, node);
    node.name = layer.name;
    return node;
}

/** Текст `text` (п. 3): стиль и цвет состояния, при `secure` — точки. */
async function drawValue(area: FrameNode, model: TextFieldModel, state: FieldState, inner: Kept, ctx: RenderContext) {
    const text = shownText(fieldText(model.value), model.secure);
    const layer = { name: "text" as const, text, typography: model.typography, color: model.color[state].solid };
    setLines(await drawFieldText(area, layer, inner, ctx), model);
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
    const text = form.parts.map((part) => part.value).join("");
    const { typography } = placeholder;
    const layer = { name: "placeholder" as const, text, typography, color: placeholder.color[state].solid };
    const node = await drawFieldText(area, layer, inner, ctx);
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
async function drawArea(
    root: Box,
    model: TextFieldModel,
    state: FieldState,
    filled: boolean,
    kept: Kept,
    ctx: RenderContext,
) {
    const area = ctx.take(kept, "field", "FRAME", () => figma.createFrame());
    const inner = await ctx.layers(area);
    ctx.attach(root, area);
    area.name = "field";
    if (!ctx.instance) layoutArea(area, root, model);
    area.primaryAxisAlignItems = AREA_ALIGN[model.alignment];
    area.counterAxisAlignItems = crossAlign(model);
    const focused = state === "focused";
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

/**
 * Кнопка очистки (п. 5): фрейм с отступом `gap` слева, внутри `Pressable` с `enabled` от поля; символ — экземпляр.
 * В экземпляре — только если она есть в variant: в variant `filled = false` слоя `clearButton` нет.
 */
async function drawClear(root: Box, clear: ClearButton, enabled: boolean, kept: Kept, ctx: RenderContext) {
    if (ctx.instance && !kept.has("clearButton")) return;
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
        return { id: contract, values: fieldValues(model.value, model.enabled) };
    },

    refuseInstance(model: Base): Refusal | undefined {
        return needsBody(model) ? {} : undefined;
    },

    async content(root, base, kept, ctx) {
        const model = fieldModel(base);
        const state = fieldState(ctx.active(model));
        const filled = fieldFilled(model.value);
        root.counterAxisAlignItems = crossAlign(model);
        if (model.leading !== undefined) await drawEdge(root, model.leading, "leading", state, kept, ctx);
        await drawArea(root, model, state, filled, kept, ctx);
        const clear = model.clearButton;
        if (clear !== undefined && clearShown(clear.visibility, state, filled)) {
            await drawClear(root, clear, clearEnabled(state, filled), kept, ctx);
        }
        if (model.trailing !== undefined) await drawEdge(root, model.trailing, "trailing", state, kept, ctx);
    },
};
