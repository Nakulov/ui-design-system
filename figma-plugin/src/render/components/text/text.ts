// Отрисовка `Text` (docs/project/figma/render.md, «Текст с символами»; docs/project/figma/mapping.md,
// «Правила отображения», п. 11).
import type { Id } from "../../../bundle.ts";
import type { Box } from "../../core/layout.ts";
import { isRecord, type Base } from "../../core/model.ts";
import type { ComponentRenderer, Kept, RenderContext, Target } from "../../drawing/component.ts";
import { paint } from "../../foundation/color.ts";
import { iconComponent, setIcon } from "../../foundation/icon.ts";
import { bindIconSize, setRangeRole, setText } from "../../foundation/typography.ts";
import {
    textForm,
    type Decoration,
    type SpanIcon,
    type TextContent,
    type TextForm,
    type TextPart,
} from "./textForm.ts";

/** Модель `Text` (contracts/components/text/Text.json). */
type TextModel = Base & {
    content: TextContent;
    typography: string;
    color: { solid: string };
    decoration?: Decoration;
    alignment: "start" | "center" | "end";
    maxLines: { count: number } | "unlimited";
    truncation?: "start" | "middle" | "end";
};

const DECORATION: Record<Decoration, TextDecoration> = { underline: "UNDERLINE", strikethrough: "STRIKETHROUGH" };
const ALIGNMENT: Record<TextModel["alignment"], "LEFT" | "CENTER" | "RIGHT"> = {
    start: "LEFT",
    center: "CENTER",
    end: "RIGHT",
};

/** Модель с полями `Text`: модель проверена `tools/validate.py` и дополнена `defaults.ts`. */
function isTextModel(model: Base): model is TextModel {
    return isRecord(model.content) && typeof model.typography === "string" && isRecord(model.color);
}

function textModel(model: Base): TextModel {
    if (!isTextModel(model)) throw new TypeError("модель Text без content, typography или color");
    return model;
}

/** Стили фрагментов — диапазоны текстового слоя: роль, цвет, линия (docs/project/figma/mapping.md, п. 11). */
export async function styleRanges(node: TextNode, parts: readonly TextPart[], ctx: RenderContext): Promise<void> {
    let start = 0;
    for (const part of parts) {
        const end = start + part.value.length;
        const { style } = part;
        if (style !== undefined && end > start) {
            if (style.typography !== undefined) {
                // oxlint-disable-next-line no-await-in-loop -- правки одного текстового слоя идут по порядку диапазонов
                await setRangeRole(ctx, ctx.fonts, node, [start, end], style.typography);
            }
            if (style.color !== undefined) node.setRangeFills(start, end, [paint(ctx, style.color)]);
            if (style.decoration !== undefined) node.setRangeTextDecoration(start, end, DECORATION[style.decoration]);
        }
        start = end;
    }
}

/**
 * Ширина текстового слоя: у корня `hug` без `min` и `max` — HUG с автошириной; иначе FILL с автовысотой: корень
 * обнимает текст в пределах `minWidth` и `maxWidth` (docs/project/figma/render.md, «Базовая модель», п. 5).
 */
function sizeText(node: TextNode, model: TextModel, root: Box): void {
    if (model.layout.width.sizing === "hug" && root.minWidth === null && root.maxWidth === null) {
        node.textAutoResize = "WIDTH_AND_HEIGHT";
        node.layoutSizingHorizontal = "HUG";
    } else {
        node.textAutoResize = "HEIGHT";
        node.layoutSizingHorizontal = "FILL";
    }
}

/** Обрезка — после `textAutoResize`: его смена её сбрасывает. Figma умеет только многоточие в конце. */
function truncate(node: TextNode, model: TextModel, ctx: RenderContext): void {
    if (typeof model.maxLines !== "object") return;
    node.textTruncation = "ENDING";
    node.maxLines = model.maxLines.count;
    if (model.truncation !== undefined && model.truncation !== "end") {
        ctx.warn(`обрезка «${model.truncation}» показана многоточием в конце: Figma поддерживает только его`);
    }
}

/** Текстовый слой `text`: текст кусков, стиль роли, цвет, стили фрагментов, линия и выравнивание. */
async function drawText(root: Box, model: TextModel, form: TextForm, kept: Kept, ctx: RenderContext) {
    const node = ctx.take(kept, "text", "TEXT", () => figma.createText());
    // Прежний слой: шрифты всех фрагментов нужны до замены текста, обрезка и перенос сбрасываются.
    await ctx.fonts.loadText(node);
    node.textTruncation = "DISABLED";
    node.maxLines = null;
    // В экземпляре Figma не даёт переопределить maxWidth, даже сбросом: сбрасывается, только если задан.
    if (node.maxWidth !== null) node.maxWidth = null;
    node.textDecoration = "NONE";
    await setText(ctx, ctx.fonts, node, form.parts.map((part) => part.value).join(""), model.typography);
    node.fills = [paint(ctx, model.color.solid)];
    ctx.attach(root, node);
    node.name = "text";
    await styleRanges(node, form.parts, ctx);
    if (model.decoration !== undefined) node.textDecoration = DECORATION[model.decoration];
    node.textAlignHorizontal = ALIGNMENT[model.alignment];
    sizeText(node, model, root);
    truncate(node, model, ctx);
}

/** Символ по краю: экземпляр `icon/<имя>` размером в кегль роли фрагмента или `Text` (п. 2). */
async function drawIcon(root: Box, span: SpanIcon, slot: string, model: TextModel, kept: Kept, ctx: RenderContext) {
    const component = iconComponent(ctx, span.name);
    if (component === undefined) return;
    const instance = ctx.take(kept, slot, "INSTANCE", () => component.createInstance());
    await setIcon(ctx, instance, component, span.color ?? model.color.solid);
    ctx.attach(root, instance, slot === "leadingIcon");
    bindIconSize(ctx, instance, span.typography ?? model.typography);
}

/** `Text`: тело — строка из символа до текста, текстового слоя и символа после; экземпляр — `Text` или `text/icon`. */
export const text: ComponentRenderer = {
    name: "Text",
    textProperty: "content",

    /** Строка, символы прижаты к первой строке текста (п. 3). */
    setup(frame) {
        frame.layoutMode = "HORIZONTAL";
        frame.primaryAxisAlignItems = "MIN";
        frame.counterAxisAlignItems = "MIN";
    },

    variant(model: Base, contract: Id): Target {
        if (isTextModel(model) && textForm(model.content).icon) {
            return { id: `${contract}#icon`, values: {}, label: "text/icon" };
        }
        return { id: contract, values: {} };
    },

    async content(root, base, kept, ctx) {
        const model = textModel(base);
        const form = textForm(model.content);
        for (const icon of form.replaced) {
            ctx.warn(
                `символ ${icon.name} в середине текста заменён пробелом (docs/project/figma/render.md, «Текст с символами»)`,
            );
        }
        await drawText(root, model, form, kept, ctx);
        if (form.leading) await drawIcon(root, form.leading, "leadingIcon", model, kept, ctx);
        if (form.trailing) await drawIcon(root, form.trailing, "trailingIcon", model, kept, ctx);
    },
};
