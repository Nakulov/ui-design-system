// Оформление показанного состояния и слой наложения (docs/project/figma/render.md, «Базовая модель»).
import { BORDER_WIDTH } from "../../ids.ts";
import { paint } from "../foundation/color.ts";
import { applyShadow } from "../foundation/elevation.ts";
import { assignRadius, assignScale } from "../foundation/scale.ts";
import type { Env } from "../foundation/tokens.ts";
import type { Box, LayoutEnv } from "./layout.ts";
import type { Plain } from "./model.ts";
import { MIN_SIZE } from "./pinned.ts";

/** Фон, тень, скругление, обводка inside и обрезка корня. */
export async function applyAppearance(env: Env, frame: Box, plain: Plain): Promise<void> {
    if (plain.background) frame.fills = [paint(env, plain.background.solid)];
    if (plain.shadow !== undefined) await applyShadow(env, frame, plain.shadow);
    if (plain.cornerRadius !== undefined) assignRadius(env, frame, plain.cornerRadius);
    if (plain.stroke) {
        frame.strokes = [paint(env, plain.stroke.color)];
        frame.strokeAlign = "INSIDE";
        assignScale(env, frame, "strokeWeight", BORDER_WIDTH, plain.stroke.width);
    }
    frame.clipsContent = plain.clip;
}

/**
 * Слой наложения — верхний слой корня: `ABSOLUTE`, растянут по корню, скругление корня, заливка ролью
 * (docs/project/figma/render.md, «Базовая модель», п. 3). Слой и его место даёт обход; размер — отложенным шагом.
 */
export function styleOverlay(env: LayoutEnv, frame: Box, layer: RectangleNode, plain: Plain): void {
    if (plain.overlay === undefined) return;
    layer.name = "overlay";
    if (frame.layoutMode !== "NONE") layer.layoutPositioning = "ABSOLUTE";
    layer.fills = [paint(env, plain.overlay.solid)];
    if (plain.cornerRadius !== undefined) assignRadius(env, layer, plain.cornerRadius);
    env.defer(() => {
        if (layer.removed) return;
        layer.x = 0;
        layer.y = 0;
        layer.resize(Math.max(frame.width, MIN_SIZE), Math.max(frame.height, MIN_SIZE));
        layer.constraints = { horizontal: "STRETCH", vertical: "STRETCH" };
    });
}
