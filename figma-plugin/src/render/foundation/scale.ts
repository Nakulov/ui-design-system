// Величины шкал `Spacing`, `Size`, `CornerRadius`, `BorderWidth` в Figma: число и привязка к переменной
// (docs/project/figma/render.md, «Общие правила», п. 3).
import type { Id } from "../../bundle.ts";
import { CORNER_RADIUS } from "../../ids.ts";
import type { Token } from "./token.ts";
import type { Env } from "./tokens.ts";

/** Поля слоя, которые принимают величину шкалы. */
export type ScaleField =
    | "width"
    | "height"
    | "itemSpacing"
    | "counterAxisSpacing"
    | "paddingLeft"
    | "paddingRight"
    | "paddingTop"
    | "paddingBottom"
    | "topLeftRadius"
    | "topRightRadius"
    | "bottomLeftRadius"
    | "bottomRightRadius"
    | "minWidth"
    | "maxWidth"
    | "minHeight"
    | "maxHeight"
    | "strokeWeight";

/** Все поля шкал: их привязки снимаются при сбросе корня. */
export const SCALE_FIELDS: readonly ScaleField[] = [
    "width",
    "height",
    "itemSpacing",
    "counterAxisSpacing",
    "paddingLeft",
    "paddingRight",
    "paddingTop",
    "paddingBottom",
    "topLeftRadius",
    "topRightRadius",
    "bottomLeftRadius",
    "bottomRightRadius",
    "minWidth",
    "maxWidth",
    "minHeight",
    "maxHeight",
    "strokeWeight",
];

/** Слой, который принимает величины шкал. */
export type Scaled = FrameNode | ComponentNode | InstanceNode | RectangleNode;

/**
 * Число величины в поле слоя и привязка поля к переменной варианта; `custom` — число без привязки, переменной нет —
 * число без привязки и сообщение.
 */
export function assignScale(env: Env, node: Scaled, field: ScaleField, contract: Id, token: Token): void {
    const value = env.tokens.number(contract, token);
    if (field === "width") node.resize(value, node.height);
    else if (field === "height") node.resize(node.width, value);
    else Reflect.set(node, field, value);
    if (typeof token !== "string") return;
    const variable = env.tokens.variable(contract, token);
    if (variable) node.setBoundVariable(field, variable);
    else env.warn(`нет переменной ${contract.slice(contract.lastIndexOf("/") + 1)}#${token}`);
}

/** Скругление всех четырёх углов величиной `CornerRadius`. */
export function assignRadius(env: Env, node: Scaled, token: Token): void {
    for (const field of ["topLeftRadius", "topRightRadius", "bottomLeftRadius", "bottomRightRadius"] as const) {
        assignScale(env, node, field, CORNER_RADIUS, token);
    }
}
