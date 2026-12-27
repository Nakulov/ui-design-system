// Показанное состояние оформления (docs/project/figma/render.md, «Общие правила», п. 2; «Pressable», п. 1).
import type { Appearance, Plain } from "./model.ts";

/** Активное состояние статичной модели. */
export type Active = "default" | "pressed" | "focused" | "disabled";

const ACTIVE: ReadonlySet<string> = new Set(["default", "pressed", "focused", "disabled"]);

/** Значение оси `state` — активное состояние. */
export function isActive(value: string): value is Active {
    return ACTIVE.has(value);
}

/**
 * Активное состояние: значение оси `state` у корня варианта пресета или variant Figma-компонента, иначе по `enabled`;
 * нажатие и фокус в статичной модели не рисуются.
 */
export function activeState(enabled?: boolean, rootState?: string): Active {
    if (rootState !== undefined && isActive(rootState)) return rootState;
    return enabled === false ? "disabled" : "default";
}

/**
 * Оформление показанного состояния: `plain` — как есть, `selectable` — `default` по `selected`, `control` и
 * `focusable` — активное состояние; состояния, которого у варианта нет, — `default`.
 */
export function shownPlain(appearance: Appearance, selected: boolean, active: Active): Plain {
    if ("plain" in appearance) return appearance.plain;
    if ("selectable" in appearance) {
        return (selected ? appearance.selectable.selected : appearance.selectable.unselected).default;
    }
    if ("control" in appearance) return appearance.control[active === "focused" ? "default" : active];
    return appearance.focusable[active === "pressed" ? "default" : active];
}
