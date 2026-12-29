// Отступы корня — поля Auto Layout с привязкой к `Spacing` (docs/project/figma/render.md, «Базовая модель»;
// contracts/core/padding/docs/README.md).
import { SPACING } from "../../ids.ts";
import { assignScale } from "../foundation/scale.ts";
import type { Env } from "../foundation/tokens.ts";
import type { Box } from "./layout.ts";
import type { Padding } from "./model.ts";
import { paddingSides } from "./sides.ts";

/** Отступы корня: `start` — `paddingLeft`, `end` — `paddingRight`. */
export function applyPadding(env: Env, frame: Box, padding: Padding): void {
    const sides = paddingSides(padding);
    assignScale(env, frame, "paddingLeft", SPACING, sides.start);
    assignScale(env, frame, "paddingRight", SPACING, sides.end);
    assignScale(env, frame, "paddingTop", SPACING, sides.top);
    assignScale(env, frame, "paddingBottom", SPACING, sides.bottom);
}
