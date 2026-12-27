// Координаты закреплённого слоя по краям родителя (docs/project/figma/render.md, «Базовая модель»).
import type { Token } from "../foundation/token.ts";
import type { PinHorizontal, PinVertical } from "./model.ts";

/** Наименьший размер слоя: нулевой Figma не принимает. */
export const MIN_SIZE = 0.01;

/** Констрейнт оси: `start`/`top` — MIN, `end`/`bottom` — MAX, `center` — CENTER, `stretch` — STRETCH. */
export type Constraint = "MIN" | "MAX" | "CENTER" | "STRETCH";

/** Положение слоя по оси: начало, длина и констрейнт. */
export type Placed = { position: number; length: number; constraint: Constraint };

/** Отступы родителя по оси: у ближнего и дальнего края. */
export type Edges = { near: number; far: number };

/** Отступы родителя при `relativeTo: edge`: от края фрейма. */
export const NO_EDGES: Edges = { near: 0, far: 0 };

function stretch(near: number, far: number, size: number, edges: Edges): Placed {
    const position = edges.near + near;
    return { position, length: Math.max(size - position - edges.far - far, MIN_SIZE), constraint: "STRETCH" };
}

/**
 * Положение по горизонтали в родителе шириной `size`: `length` — ширина слоя, `edges` — отступы родителя,
 * `offset` — число величины `Spacing`.
 */
export function placeHorizontal(
    pin: PinHorizontal,
    size: number,
    length: number,
    edges: Edges,
    offset: (token: Token) => number,
): Placed {
    if ("stretch" in pin) return stretch(offset(pin.stretch.start), offset(pin.stretch.end), size, edges);
    if ("start" in pin) return { position: edges.near + offset(pin.start.offset), length, constraint: "MIN" };
    if ("end" in pin)
        return { position: size - edges.far - offset(pin.end.offset) - length, length, constraint: "MAX" };
    return { position: (size - length) / 2 + offset(pin.center.offset), length, constraint: "CENTER" };
}

/** Положение по вертикали — как {@link placeHorizontal}, края `top` и `bottom`. */
export function placeVertical(
    pin: PinVertical,
    size: number,
    length: number,
    edges: Edges,
    offset: (token: Token) => number,
): Placed {
    if ("stretch" in pin) return stretch(offset(pin.stretch.top), offset(pin.stretch.bottom), size, edges);
    if ("top" in pin) return { position: edges.near + offset(pin.top.offset), length, constraint: "MIN" };
    if ("bottom" in pin) {
        return { position: size - edges.far - offset(pin.bottom.offset) - length, length, constraint: "MAX" };
    }
    return { position: (size - length) / 2 + offset(pin.center.offset), length, constraint: "CENTER" };
}
