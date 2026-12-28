// Метки окна и ячеек `ScrollList` в `sharedPluginData` (docs/project/figma/render.md, «Список», п. 1).
import type { ContentEntry, GridTracks, ListContent, Span } from "./model.ts";

/** Метки окна; пустое значение стирает прежнюю метку: окно переиспользуется при смене вида. */
export type WindowMarks = {
    content: string;
    reversed: string;
    snapToItem: string;
    adaptive: string;
    initialPage: string;
};

/** Метки ячейки; пустое значение стирает прежнюю метку. */
export type CellMarks = { element: "header" | "item" | "page"; viewportFraction: string; span: string };

const EMPTY: WindowMarks = { content: "", reversed: "", snapToItem: "", adaptive: "", initialPage: "" };

function flag(on: boolean): string {
    return on ? "true" : "";
}

function listMarks(content: string, list: ListContent): WindowMarks {
    return { ...EMPTY, content, reversed: flag(list.reversed), snapToItem: flag(list.snapToItem) };
}

function gridMarks(content: string, tracks: GridTracks, snapToItem: boolean): WindowMarks {
    const adaptive = "adaptive" in tracks ? JSON.stringify(tracks.adaptive) : "";
    return { ...EMPTY, content, snapToItem: flag(snapToItem), adaptive };
}

function pagerMarks(content: string, initialPage: number): WindowMarks {
    return { ...EMPTY, content, initialPage: initialPage === 0 ? "" : String(initialPage) };
}

/**
 * Метки окна по виду содержимого: список — `reversed`, `snapToItem`; сетка — `adaptive` (значение `Size` в JSON),
 * `snapToItem` у `horizontalGrid`; пейджер — `initialPage`, если не 0. Флаги — `true` только у включённых.
 */
export function windowMarks(content: ContentEntry): WindowMarks {
    if ("vertical" in content) return listMarks("vertical", content.vertical);
    if ("horizontal" in content) return listMarks("horizontal", content.horizontal);
    if ("verticalGrid" in content) return gridMarks("verticalGrid", content.verticalGrid.columns, false);
    if ("horizontalGrid" in content) {
        const grid = content.horizontalGrid;
        return gridMarks("horizontalGrid", grid.rows, grid.snapToItem);
    }
    if ("verticalPager" in content) return pagerMarks("verticalPager", content.verticalPager.initialPage);
    return pagerMarks("horizontalPager", content.horizontalPager.initialPage);
}

/** Метки ячейки: вид элемента, `viewportFraction` — если задан, `span` — у элемента сетки, если не 1. */
export function cellMarks(
    element: CellMarks["element"],
    extra: { readonly viewportFraction?: number; readonly span?: Span } = {},
): CellMarks {
    const { viewportFraction, span } = extra;
    return {
        element,
        viewportFraction: viewportFraction === undefined ? "" : String(viewportFraction),
        span: element === "item" && span !== undefined && span !== 1 ? String(span) : "",
    };
}
