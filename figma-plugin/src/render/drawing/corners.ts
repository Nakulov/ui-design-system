// Геометрия индикаторов: точка угла носителя, вырез и область маски (docs/project/figma/render.md, «Слои индикаторов»).
import type { Anchor } from "../core/model.ts";

/** Размер слоя. */
export type Size = { width: number; height: number };
/** Точка в координатах обёртки. */
export type Point = { x: number; y: number };
/** Прямоугольник: левый верхний угол и размер. */
export type Rectangle = Point & Size;
/** Скругления углов по часовой стрелке от левого верхнего. */
export type Radii = [topLeft: number, topRight: number, bottomRight: number, bottomLeft: number];
/** Вырез под индикатором: прямоугольник и скругления. */
export type Cut = Rectangle & { radii: Radii };
/** Область маски: края по осям. */
export type Area = { left: number; top: number; right: number; bottom: number };

/** Угол у конца строки — правый: Figma рисует только слева направо. */
function isEnd(anchor: Anchor): boolean {
    return anchor === "topEnd" || anchor === "bottomEnd";
}

function isBottom(anchor: Anchor): boolean {
    return anchor === "bottomStart" || anchor === "bottomEnd";
}

/** Поле скругления угла носителя под индикатором. */
export function cornerField(
    anchor: Anchor,
): "topLeftRadius" | "topRightRadius" | "bottomLeftRadius" | "bottomRightRadius" {
    if (isBottom(anchor)) return isEnd(anchor) ? "bottomRightRadius" : "bottomLeftRadius";
    return isEnd(anchor) ? "topRightRadius" : "topLeftRadius";
}

/** Констрейнты фрейма-якоря и выреза: `end` — MAX, `start` — MIN, `top` — MIN, `bottom` — MAX. */
export function cornerConstraints(anchor: Anchor): { horizontal: "MIN" | "MAX"; vertical: "MIN" | "MAX" } {
    return { horizontal: isEnd(anchor) ? "MAX" : "MIN", vertical: isBottom(anchor) ? "MAX" : "MIN" };
}

/**
 * Точка угла носителя: вершина прямого угла или середина дуги скругления под 45°; скругление не больше половины
 * стороны носителя.
 */
export function cornerPoint(anchor: Anchor, carrier: Size, radius: number): Point {
    const inset = Math.min(radius, carrier.width / 2, carrier.height / 2) * (1 - Math.SQRT1_2);
    return {
        x: isEnd(anchor) ? carrier.width - inset : inset,
        y: isBottom(anchor) ? carrier.height - inset : inset,
    };
}

/** Вырез: индикатор с центром в `center`, расширенный на `gap` во все стороны, скругления увеличены на `gap`. */
export function cutAround(center: Point, indicator: Size, radii: Radii, gap: number): Cut {
    return {
        x: center.x - indicator.width / 2 - gap,
        y: center.y - indicator.height / 2 - gap,
        width: indicator.width + 2 * gap,
        height: indicator.height + 2 * gap,
        radii: [radii[0] + gap, radii[1] + gap, radii[2] + gap, radii[3] + gap],
    };
}

/** Область маски в координатах обёртки с началом `origin`: все прямоугольники с запасом 1 со всех сторон. */
export function maskArea(boxes: readonly Rectangle[], origin: Point): Area {
    return {
        left: Math.min(...boxes.map((b) => b.x)) - origin.x - 1,
        top: Math.min(...boxes.map((b) => b.y)) - origin.y - 1,
        right: Math.max(...boxes.map((b) => b.x + b.width)) - origin.x + 1,
        bottom: Math.max(...boxes.map((b) => b.y + b.height)) - origin.y + 1,
    };
}
