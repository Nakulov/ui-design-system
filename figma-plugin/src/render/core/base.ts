// Корень по базовой модели: сброс прежних значений и поля модели
// (docs/project/figma/render.md, «Базовая модель», «Общие правила», п. 7).
import { SCALE_FIELDS } from "../foundation/scale.ts";
import { applyAppearance } from "./appearance.ts";
import { applyLayout, type Box, type LayoutEnv } from "./layout.ts";
import type { Base, Plain } from "./model.ts";
import { applyPadding } from "./padding.ts";

/** Сбрасывает оформление, привязки и ограничения размера корня: значения задаёт модель, в экземпляре — поверх образца. */
export async function resetRoot(frame: Box): Promise<void> {
    for (const field of SCALE_FIELDS) {
        // oxlint-disable-next-line typescript/no-deprecated -- `null` снимает привязку, typings относят его к устаревшей перегрузке с id
        if (frame.boundVariables?.[field] !== undefined) frame.setBoundVariable(field, null);
    }
    await frame.setEffectStyleIdAsync("");
    frame.fills = [];
    frame.strokes = [];
    frame.effects = [];
    frame.cornerRadius = 0;
    frame.clipsContent = false;
    if (frame.layoutMode !== "NONE") {
        frame.minWidth = null;
        frame.maxWidth = null;
        frame.minHeight = null;
        frame.maxHeight = null;
    }
}

/** Поля базовой модели на корне: размеры и положение, отступы, оформление показанного состояния `plain`. */
export async function applyBase(
    env: LayoutEnv,
    frame: Box,
    model: Pick<Base, "layout" | "padding">,
    plain: Plain,
    parentAuto: boolean,
) {
    applyLayout(env, frame, model.layout, parentAuto);
    applyPadding(env, frame, model.padding);
    await applyAppearance(env, frame, plain);
}
