// Расчёты Badge без Figma API: вид содержимого, отказ от экземпляра, минимальная ширина
// (docs/project/figma/mapping.md, «Правила отображения», п. 13).
import { isRecord, type Layout } from "../../core/model.ts";
import type { Token } from "../../foundation/token.ts";

/** Вид содержимого — значение variant-свойства `content` Figma-компонента. */
export type BadgeKind = "none" | "text" | "image";

/**
 * Минимальная ширина корня: величина `Size` высоты `fixed`, текущая высота (`hug`, `fill`) или `none` — у модели своя
 * `layout.width.min`.
 */
export type MinWidthRule = { token: Token } | "height" | "none";

/** Вид содержимого бейджа (contracts/components/badge/definitions/BadgeContent.json); не задано — `none`. */
export function badgeKind(content?: unknown): BadgeKind {
    if (!isRecord(content)) return "none";
    return "text" in content ? "text" : "image";
}

/** Картинка по адресу: в variant `image` Figma-компонента её нет, бейдж рисуется телом (п. 13). */
export function needsBody(content?: unknown): boolean {
    return isRecord(content) && isRecord(content.image) && "remote" in content.image;
}

/** Ширина не меньше высоты (п. 13); своя `layout.width.min` модели действует вместо правила. */
export function minWidthRule(layout: Layout): MinWidthRule {
    if (layout.width.min !== undefined) return "none";
    const { sizing } = layout.height;
    return typeof sizing === "object" ? { token: sizing.fixed } : "height";
}
