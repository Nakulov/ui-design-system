// Отрисовка `Badge` (docs/project/figma/mapping.md, «Правила отображения», п. 13).
import type { Id } from "../../../bundle.ts";
import { SIZE } from "../../../ids.ts";
import type { Box } from "../../core/layout.ts";
import { isRecord, type Base } from "../../core/model.ts";
import type { ComponentRenderer, Kept, Refusal, RenderContext, Target } from "../../drawing/component.ts";
import { paint } from "../../foundation/color.ts";
import { assignScale } from "../../foundation/scale.ts";
import type { Color } from "../../foundation/token.ts";
import { setText } from "../../foundation/typography.ts";
import { drawSource, type ImageSource } from "../image/image.ts";
import { badgeKind, minWidthRule, needsBody } from "./badgeForm.ts";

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
        // До содержимого: картинка по адресу растягивается по ширине, только если у корня уже есть `minWidth`
        // (render.md, «Изображение», п. 3).
        keepMinWidth(root, model, ctx);
        const { content } = model;
        if (isBadgeContent(content)) {
            if ("text" in content) await drawText(root, content.text, kept, ctx);
            else await drawSource(root, content.image, model.layout, false, kept, ctx);
        }
    },
};
