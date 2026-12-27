// Корень тела и экземпляра: показанное оформление, слой наложения и слои, которых нет в модели
// (docs/project/figma/render.md, «Общие правила», п. 2, 7; «Базовая модель», п. 3).
import { mark } from "../../ids.ts";
import { styleOverlay } from "../core/appearance.ts";
import type { Box } from "../core/layout.ts";
import type { Base, Plain } from "../core/model.ts";
import { shownPlain } from "../core/shown.ts";
import type { Kept, RenderContext } from "./component.ts";
import { attach, removeLeftovers, take } from "./layers.ts";

/** Показанное оформление модели: по `appearance`, `selected` и активному состоянию (`RenderContext.active`). */
export function shownOf(model: Base, ctx: RenderContext): Plain {
    return shownPlain(model.appearance, model.selected === true, ctx.active(model));
}

/**
 * Наложение — верхний слой корня поверх детей, метка `role` = `overlay`. Слои, которых нет в модели, у тела удаляются,
 * у экземпляра скрываются: менять состав экземпляра Figma не даёт.
 */
export function finishRoot(root: Box, plain: Plain, kept: Kept, ctx: RenderContext): void {
    if (plain.overlay !== undefined) {
        const layer = take(kept, "overlay", "RECTANGLE", () => figma.createRectangle());
        attach(root, layer);
        mark(layer, "overlay", "role");
        styleOverlay(ctx, root, layer, plain);
    }
    if (ctx.instance) {
        for (const leftover of kept.values()) leftover.visible = false;
    } else {
        removeLeftovers(kept);
    }
}
