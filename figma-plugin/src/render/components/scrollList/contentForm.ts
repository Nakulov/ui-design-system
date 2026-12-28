// Разбор содержимого `ScrollList` без Figma API: вид, ось прокрутки, раскладка и значение — из одного места
// (docs/project/figma/render.md, «Список»).
import type { ContentEntry, GridContent, GridTracks, ListContent, PagerContent } from "./model.ts";

/** Ключ вида и ось прокрутки — только согласованной парой: вертикальный ключ — `vertical: true`. */
type Axis<V extends string, H extends string> =
    | { readonly kind: V; readonly vertical: true }
    | { readonly kind: H; readonly vertical: false };

/** Список `vertical`, `horizontal` и его значение. */
export type ListView = Axis<"vertical", "horizontal"> & { readonly type: "list"; readonly list: ListContent };

/** Сетка: значение, колонки (у `horizontalGrid` — строки) и `snapToItem` (только у `horizontalGrid`). */
export type GridView = Axis<"verticalGrid", "horizontalGrid"> & {
    readonly type: "grid";
    readonly grid: GridContent;
    readonly tracks: GridTracks;
    readonly snapToItem: boolean;
};

/** Пейджер `verticalPager`, `horizontalPager` и его значение. */
export type PagerView = Axis<"verticalPager", "horizontalPager"> & {
    readonly type: "pager";
    readonly pager: PagerContent;
};

/** Содержимое, разобранное один раз: раскладка (`type`), ключ вида, ось и значение. */
export type ContentView = ListView | GridView | PagerView;

/** Разбирает запись `content` с одним ключом в описание вида; из него строятся режим окна, метки и отрисовка. */
export function contentView(content: ContentEntry): ContentView {
    if ("vertical" in content) return { type: "list", kind: "vertical", vertical: true, list: content.vertical };
    if ("horizontal" in content) return { type: "list", kind: "horizontal", vertical: false, list: content.horizontal };
    if ("verticalGrid" in content) {
        const grid = content.verticalGrid;
        return { type: "grid", kind: "verticalGrid", vertical: true, grid, tracks: grid.columns, snapToItem: false };
    }
    if ("horizontalGrid" in content) {
        const grid = content.horizontalGrid;
        return {
            type: "grid",
            kind: "horizontalGrid",
            vertical: false,
            grid,
            tracks: grid.rows,
            snapToItem: grid.snapToItem,
        };
    }
    if ("verticalPager" in content) {
        return { type: "pager", kind: "verticalPager", vertical: true, pager: content.verticalPager };
    }
    return { type: "pager", kind: "horizontalPager", vertical: false, pager: content.horizontalPager };
}
