// Модель `ScrollList` (contracts/components/scrollList/ScrollList.json): вид содержимого, элементы и страницы.
import { isRecord, type Base, type Padding } from "../../core/model.ts";
import type { Token } from "../../foundation/token.ts";
import type { Align } from "../container/containerForm.ts";

/** Элемент списка (ScrollListHeader.json, ScrollListItem.json); у заголовка `viewportFraction` нет. */
export type ListCell = { component: unknown; viewportFraction?: number };

/** Элемент списка: заголовок или обычный (ScrollListElement.json). */
export type ListElement = { header: ListCell } | { item: ListCell };

/** Список (ScrollListVertical.json, ScrollListHorizontal.json); `alignment` поперёк оси, `position` вдоль. */
export type ListContent = {
    alignment: Align;
    gap: Token;
    position: Align;
    reversed: boolean;
    snapToItem: boolean;
    children?: ListElement[];
};

/** Ширина элемента сетки в модели (ScrollListGridSpan.json). */
export type GridSpan = { count: number } | "full";

/** Ширина элемента сетки в колонках (строках): число без прижатия или на всю строку (весь столбец). */
export type Span = number | "full";

/** Элемент сетки (ScrollListGridElement.json): заголовок — на всю строку, у него `span` нет. */
export type GridElement = { header: { component: unknown } } | { item: { component: unknown; span: GridSpan } };

/** Колонки (строки) сетки (ScrollListGridTracks.json): число или наименьший размер `Size`. */
export type GridTracks = { fixed: number } | { adaptive: Token };

/** Общее у сеток: промежутки и элементы. */
export type GridContent = { rowGap: Token; columnGap: Token; children?: GridElement[] };

/** Вертикальная сетка (ScrollListVerticalGrid.json). */
export type VerticalGrid = GridContent & { columns: GridTracks };

/** Горизонтальная сетка (ScrollListHorizontalGrid.json). */
export type HorizontalGrid = GridContent & { rows: GridTracks; snapToItem: boolean };

/** Пейджер (ScrollListPager.json): страницы — компоненты. */
export type PagerContent = { gap: Token; initialPage: number; children?: unknown[] };

/** Содержимое (ScrollListContent.json): запись с одним ключом — видом. */
export type ContentEntry =
    | { vertical: ListContent }
    | { horizontal: ListContent }
    | { verticalGrid: VerticalGrid }
    | { horizontalGrid: HorizontalGrid }
    | { verticalPager: PagerContent }
    | { horizontalPager: PagerContent };

/** Модель `ScrollList` (contracts/components/scrollList/ScrollList.json). */
export type ScrollListModel = Base & { contentPadding: Padding; content: ContentEntry };

function isScrollListModel(model: Base): model is ScrollListModel {
    return isRecord(model.content) && isRecord(model.contentPadding);
}

/** Модель с полями `ScrollList`: модель проверена `tools/validate.py` и дополнена `defaults.ts`. */
export function scrollListModel(model: Base): ScrollListModel {
    if (!isScrollListModel(model)) throw new TypeError("модель ScrollList без content или contentPadding");
    return model;
}
