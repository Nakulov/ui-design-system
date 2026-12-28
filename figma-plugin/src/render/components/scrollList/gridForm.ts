// Расчёты сетки без Figma API: ширина элемента, число колонок (строк), расстановка ячеек
// (docs/project/figma/render.md, «Список», п. 7, 8).
import { MIN_SIZE } from "../../core/pinned.ts";
import type { GridSpan, Span } from "./model.ts";

/** Ширина элемента (п. 7): заголовок и `full` — на всю строку, иначе `count` без прижатия, без `span` — 1. */
export function cellSpan(element: "header" | "item", span?: GridSpan): Span {
    if (element === "header" || span === "full") return "full";
    return span?.count ?? 1;
}

/** Колонки (строки) для расчёта: `fixed` — число, `adaptive` — наименьший размер дорожки в пунктах. */
export type Tracks = { readonly fixed: number } | { readonly adaptive: number };

/**
 * Число колонок (строк): `fixed` — вниз до целого, не меньше 1; `adaptive` (п. 8) — сколько дорожек не уже наименьшей
 * с промежутками `gap` помещается в `room`, не меньше 1.
 */
export function trackCount(tracks: Tracks, room: number, gap: number): number {
    if ("fixed" in tracks) return Math.max(Math.floor(tracks.fixed), 1);
    return Math.max(Math.floor((room + gap) / (Math.max(tracks.adaptive, MIN_SIZE) + gap)), 1);
}

/** Место ячейки: строка, колонка и сколько строк и колонок она занимает. */
export type GridPlace = {
    readonly row: number;
    readonly column: number;
    readonly rowSpan: number;
    readonly columnSpan: number;
};

/** Расстановка: ячейки с местами в порядке модели и размер сетки в строках и колонках. */
export type GridPlan<T> = {
    readonly items: { readonly item: T; readonly place: GridPlace }[];
    readonly rows: number;
    readonly columns: number;
};

/**
 * Расстановка (п. 7): элементы заполняют строки с начала (у горизонтальной сетки — столбцы сверху вниз), не
 * поместившийся в остаток переносится в новую, `span` прижат к `1…count`, `full` — на всю строку (весь столбец).
 */
export function gridPlan<T extends { readonly span: Span }>(
    items: readonly T[],
    count: number,
    vertical: boolean,
): GridPlan<T> {
    const placed: { item: T; place: GridPlace }[] = [];
    let line = 0;
    let used = 0;
    for (const item of items) {
        const width = item.span === "full" ? count : Math.min(Math.max(item.span, 1), count);
        if (used + width > count) {
            line += 1;
            used = 0;
        }
        const place = vertical
            ? { row: line, column: used, rowSpan: 1, columnSpan: width }
            : { row: used, column: line, rowSpan: width, columnSpan: 1 };
        placed.push({ item, place });
        used += width;
    }
    const lines = items.length === 0 ? 0 : line + 1;
    return vertical ? { items: placed, rows: lines, columns: count } : { items: placed, rows: count, columns: lines };
}
