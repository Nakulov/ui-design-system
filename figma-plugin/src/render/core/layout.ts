// Размеры и положение корня по `layout` (docs/project/figma/render.md, «Базовая модель»).
import { SIZE, SPACING } from "../../ids.ts";
import { assignScale } from "../foundation/scale.ts";
import type { Token } from "../foundation/token.ts";
import { errorText, type Env } from "../foundation/tokens.ts";
import type { Dimension, Layout, Pinned } from "./model.ts";
import { MIN_SIZE, NO_EDGES, placeHorizontal, placeVertical } from "./pinned.ts";

/** Корень компонента: фрейм тела, Figma-компонент или экземпляр. */
export type Box = FrameNode | ComponentNode | InstanceNode;

/** Отложенный шаг: выполняется после обхода, когда размеры готовы. */
export type Defer = (step: () => void) => void;

/** Применению полей базовой модели нужны величины, канал сообщений и отложенные шаги. */
export type LayoutEnv = Env & { readonly defer: Defer };

/** Родитель с Auto Layout: дети в потоке. */
export function isAuto(parent: BaseNode | null): boolean {
    return parent !== null && "layoutMode" in parent && parent.layoutMode !== "NONE";
}

type Axis = { sizing: "layoutSizingHorizontal" | "layoutSizingVertical"; size: "width" | "height" };

const HORIZONTAL: Axis = { sizing: "layoutSizingHorizontal", size: "width" };
const VERTICAL: Axis = { sizing: "layoutSizingVertical", size: "height" };

function applyBound(env: Env, frame: Box, axis: Axis, bound: "min" | "max", token: Token): void {
    const field = axis === HORIZONTAL ? (`${bound}Width` as const) : (`${bound}Height` as const);
    try {
        assignScale(env, frame, field, SIZE, token);
    } catch (error) {
        env.warn(`${field} не задан: ${errorText(error)}`);
    }
}

/** Размер по оси: `hug` — HUG, `fill` в потоке Auto Layout — FILL, `fixed` — FIXED с величиной `Size`; `min`, `max`. */
function applyDimension(env: Env, frame: Box, axis: Axis, dimension: Dimension, parentAuto: boolean, flow: boolean) {
    const { sizing } = dimension;
    if (typeof sizing === "object") {
        if (frame.layoutMode !== "NONE" || parentAuto) frame[axis.sizing] = "FIXED";
        assignScale(env, frame, axis.size, SIZE, sizing.fixed);
    } else if (sizing === "hug") {
        if (frame.layoutMode !== "NONE") frame[axis.sizing] = "HUG";
    } else if (parentAuto && flow) {
        frame[axis.sizing] = "FILL";
    }
    if (dimension.min !== undefined) applyBound(env, frame, axis, "min", dimension.min);
    if (dimension.max !== undefined) applyBound(env, frame, axis, "max", dimension.max);
}

/** Координаты и констрейнты закреплённого слоя; отступы родителя — из его полей при `relativeTo: content`. */
function pin(env: Env, frame: Box, pinned: Pinned): void {
    // Экземпляр, удалённый после сбоя (нарисован телом), не размещается.
    if (frame.removed) return;
    const { parent } = frame;
    if (parent === null || !("paddingLeft" in parent)) return;
    const content = pinned.relativeTo === "content";
    const offset = (token: Token) => env.tokens.number(SPACING, token);
    const horizontal = content ? { near: parent.paddingLeft, far: parent.paddingRight } : NO_EDGES;
    const vertical = content ? { near: parent.paddingTop, far: parent.paddingBottom } : NO_EDGES;
    const h = placeHorizontal(pinned.horizontal, parent.width, frame.width, horizontal, offset);
    const v = placeVertical(pinned.vertical, parent.height, frame.height, vertical, offset);
    if (h.constraint === "STRETCH" || v.constraint === "STRETCH") frame.resize(h.length, v.length);
    frame.x = h.position;
    frame.y = v.position;
    frame.constraints = { horizontal: h.constraint, vertical: v.constraint };
}

/**
 * Размеры, `min`, `max` и положение корня; координаты `pinned` — отложенным шагом: им нужен готовый размер родителя.
 * `parentAuto` — родитель с Auto Layout.
 */
export function applyLayout(env: LayoutEnv, frame: Box, layout: Layout, parentAuto: boolean): void {
    const flow = layout.position === "flow";
    applyDimension(env, frame, HORIZONTAL, layout.width, parentAuto, flow);
    applyDimension(env, frame, VERTICAL, layout.height, parentAuto, flow);
    if (parentAuto) frame.layoutPositioning = flow ? "AUTO" : "ABSOLUTE";
    if (typeof layout.position === "object") {
        const { pinned } = layout.position;
        env.defer(() => {
            pin(env, frame, pinned);
        });
    }
}

/** Новый размер корня; растянутое по оси (FILL) остаётся растянутым: изменение размера фиксирует оба измерения. */
export function resizeKeepingFill(frame: Box, width: number, height: number): void {
    if (width === frame.width && height === frame.height) return;
    const horizontal = frame.layoutSizingHorizontal;
    const vertical = frame.layoutSizingVertical;
    frame.resize(width, height);
    if (horizontal === "FILL") frame.layoutSizingHorizontal = "FILL";
    if (vertical === "FILL") frame.layoutSizingVertical = "FILL";
}

/**
 * Пустой фрейм с Auto Layout в Figma не сжимается по содержимому: при `hug` его размер по оси — сумма отступов, как на
 * платформах (docs/project/figma/render.md, «Базовая модель», п. 4).
 */
export function collapseEmpty(frame: Box, layout: Layout): void {
    const flowing = frame.children.some((n) => !("layoutPositioning" in n) || n.layoutPositioning === "AUTO");
    if (frame.layoutMode === "NONE" || flowing) return;
    const width =
        layout.width.sizing === "hug" ? Math.max(frame.paddingLeft + frame.paddingRight, MIN_SIZE) : frame.width;
    const height =
        layout.height.sizing === "hug" ? Math.max(frame.paddingTop + frame.paddingBottom, MIN_SIZE) : frame.height;
    resizeKeepingFill(frame, width, height);
}
