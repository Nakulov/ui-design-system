// Радиусы углов из записи `cornerRadius` (contracts/core/appearance/docs/README.md, «Полное скругление»).
import type { Token } from "../foundation/token.ts";
import type { CornerRadius } from "./model.ts";

/** Радиусы по углам; `start` — левая сторона: Figma рисует только слева направо. */
export type Corners = { topStart: Token; topEnd: Token; bottomStart: Token; bottomEnd: Token };

/** Радиус заведомо больше половины меньшей стороны: Figma сама ограничивает его половиной. */
const FULL_RADIUS: Token = { custom: { value: 9999 } };

/** Радиусы углов: `full` — полное скругление, `all` — все одинаковые, `corners` — как заданы. */
export function cornerRadii(cornerRadius: CornerRadius): Corners {
    if (cornerRadius === "full") return sameCorners(FULL_RADIUS);
    // Прежняя запись: величина шкалы без `all`.
    if (typeof cornerRadius === "string") return sameCorners(cornerRadius);
    return "all" in cornerRadius ? sameCorners(cornerRadius.all) : cornerRadius.corners;
}

function sameCorners(radius: Token): Corners {
    return { topStart: radius, topEnd: radius, bottomStart: radius, bottomEnd: radius };
}
