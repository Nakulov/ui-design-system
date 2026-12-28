// Расчёты списка без Figma API: порядок ячеек, доля окна, положение содержимого (docs/project/figma/render.md,
// «Список», п. 4, 5). Расчёты окна, общие для всех видов, — `windowForm.ts`.
import { MIN_SIZE } from "../../core/pinned.ts";
import { CONSTRAINT, type Align } from "../container/containerForm.ts";

/** Номера элементов в порядке слоёв: у `reversed` — с конца, первый элемент модели — у конца оси. */
export function listOrder(count: number, reversed: boolean): number[] {
    return Array.from({ length: count }, (_, step) => (reversed ? count - 1 - step : step));
}

/** Доля окна в пределах контракта: `0 < значение ≤ 1`. */
export function fractionValid(fraction: number): boolean {
    return fraction > 0 && fraction <= 1;
}

/** Длина ячейки с `viewportFraction`: доля места для ячеек, не меньше `MIN_SIZE`. */
export function fractionLength(space: number, fraction: number): number {
    return Math.max(space * fraction, MIN_SIZE);
}

/** Содержимое вдоль оси окна: `hug` окна, длины содержимого и окна без отступов, `reversed`, `position`. */
export type ListPosition = {
    readonly hug: boolean;
    readonly content: number;
    readonly inner: number;
    readonly reversed: boolean;
    readonly position: Align;
};

/**
 * Выравнивание окна вдоль оси (п. 4): содержимое длиннее окна — к началу, у `reversed` — к концу; короче или у окна
 * `hug` — по `position`.
 */
export function listAlign(list: ListPosition): "MIN" | "CENTER" | "MAX" {
    if (!list.hug && list.content > list.inner) return list.reversed ? "MAX" : "MIN";
    return CONSTRAINT[list.position];
}
