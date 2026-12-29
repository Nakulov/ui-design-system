// Стороны отступа из записи `Padding` (contracts/core/padding/docs/README.md).
import type { Token } from "../foundation/token.ts";
import type { Padding } from "./model.ts";

/** Отступ по сторонам; `start` — левая сторона: Figma рисует только слева направо. */
export type Sides = { start: Token; top: Token; end: Token; bottom: Token };

/** Стороны отступа: `all` — все одинаковые, `symmetric` — по осям, `sides` — как заданы. */
export function paddingSides(padding: Padding): Sides {
    if ("all" in padding) return { start: padding.all, top: padding.all, end: padding.all, bottom: padding.all };
    if ("symmetric" in padding) {
        const { horizontal, vertical } = padding.symmetric;
        return { start: horizontal, top: vertical, end: horizontal, bottom: vertical };
    }
    return padding.sides;
}
