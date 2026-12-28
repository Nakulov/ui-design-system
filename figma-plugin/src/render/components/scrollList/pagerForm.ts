// Расчёты пейджера без Figma API: показанная страница, начало содержимого, размер окна `hug`
// (docs/project/figma/render.md, «Список», п. 9, 10).
import { MIN_SIZE, type Edges } from "../../core/pinned.ts";

/** Показанная страница: `initialPage`, прижатая к `0…count − 1`; без страниц — 0. */
export function shownPage(initialPage: number, count: number): number {
    return Math.min(Math.max(initialPage, 0), Math.max(count - 1, 0));
}

/**
 * Сообщение о прижатой `initialPage` (п. 10): меньше 0 — всегда, больше последней страницы — если страницы есть; в
 * пределах — `undefined`.
 */
export function initialPageIssue(initialPage: number, count: number): string | undefined {
    if (initialPage < 0) return `initialPage ${initialPage} меньше 0, показана первая страница`;
    if (count > 0 && initialPage > count - 1) {
        return `initialPage ${initialPage} больше числа страниц, показана последняя`;
    }
    return undefined;
}

/**
 * Начало содержимого вдоль оси (п. 10): отступ окна у начала минус `shown` страниц с промежутками — страница `shown`
 * стоит с отступом `contentPadding` от края окна.
 */
export function pagerStart(near: number, shown: number, page: number, gap: number): number {
    return near - shown * (page + gap);
}

/** Размер окна по оси `hug`: содержимое и отступы окна, не меньше `MIN_SIZE`. */
export function hugSize(content: number, padding: Edges): number {
    return Math.max(content + padding.near + padding.far, MIN_SIZE);
}
