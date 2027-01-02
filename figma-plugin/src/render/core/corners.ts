// Радиусы углов из записи `cornerRadius` (contracts/core/appearance/docs/README.md, «Полное скругление»).
import type { Token } from "../foundation/token.ts";
import type { CornerRadius } from "./model.ts";

/** Радиусы по углам; `start` — левая сторона: Figma рисует только слева направо. */
export type Corners = { topStart: Token; topEnd: Token; bottomStart: Token; bottomEnd: Token };

/** Радиус заведомо больше половины меньшей стороны: Figma сама ограничивает его половиной. */
const FULL_RADIUS = 9999;
/** Прямой угол — число без переменной: скругления у него нет. */
const NO_RADIUS: Token = { custom: { value: 0 } };

/**
 * Радиусы углов: `full` — полное скругление, `all` — все одинаковые, `corners` — у каждого угла свой.
 * `zero` у любого угла становится числом 0 без переменной.
 */
export function cornerRadii(cornerRadius: CornerRadius): Corners {
    if (cornerRadius === "full") return sameCorners({ custom: { value: FULL_RADIUS } });
    const radii = "all" in cornerRadius ? sameCorners(cornerRadius.all) : cornerRadius.corners;
    return {
        topStart: withoutZero(radii.topStart),
        topEnd: withoutZero(radii.topEnd),
        bottomStart: withoutZero(radii.bottomStart),
        bottomEnd: withoutZero(radii.bottomEnd),
    };
}

/** Число в поле угла — полное скругление: переменной у него нет. */
export function isFullRadius(radius: number): boolean {
    return radius === FULL_RADIUS;
}

function sameCorners(radius: Token): Corners {
    return { topStart: radius, topEnd: radius, bottomStart: radius, bottomEnd: radius };
}

function withoutZero(radius: Token): Token {
    return radius === "zero" ? NO_RADIUS : radius;
}
