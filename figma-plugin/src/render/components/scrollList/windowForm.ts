// Расчёты окна без Figma API, общие для списка, сетки и пейджера: оси с `hug` и место для ячеек
// (docs/project/figma/render.md, «Список», п. 5, 8, 9).
import type { Layout } from "../../core/model.ts";
import { MIN_SIZE, type Edges } from "../../core/pinned.ts";

/** Оси окна с `hug`: вдоль оси прокрутки и поперёк. */
export type Hugs = { readonly along: boolean; readonly across: boolean };

/** Оси окна с `hug` по `layout`; `vertical` — прокрутка по вертикали. */
export function hugs(layout: Layout, vertical: boolean): Hugs {
    const width = layout.width.sizing === "hug";
    const height = layout.height.sizing === "hug";
    return vertical ? { along: height, across: width } : { along: width, across: height };
}

/** Место по оси: окно за вычетом отступов окна и `contentPadding`, не меньше `MIN_SIZE`. */
export function room(window: number, padding: Edges, contentPadding: Edges): number {
    return Math.max(window - padding.near - padding.far - contentPadding.near - contentPadding.far, MIN_SIZE);
}
