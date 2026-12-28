// Метки окна и ячеек `ScrollList` в `sharedPluginData` (docs/project/figma/render.md, «Список», п. 1).
import type { ContentView, GridView, ListView, PagerView } from "./contentForm.ts";
import type { Span } from "./model.ts";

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

function listMarks({ kind, list }: ListView): WindowMarks {
    return { ...EMPTY, content: kind, reversed: flag(list.reversed), snapToItem: flag(list.snapToItem) };
}

function gridMarks({ kind, tracks, snapToItem }: GridView): WindowMarks {
    const adaptive = "adaptive" in tracks ? JSON.stringify(tracks.adaptive) : "";
    return { ...EMPTY, content: kind, snapToItem: flag(snapToItem), adaptive };
}

function pagerMarks({ kind, pager }: PagerView): WindowMarks {
    return { ...EMPTY, content: kind, initialPage: pager.initialPage === 0 ? "" : String(pager.initialPage) };
}

/**
 * Метки окна по виду содержимого: список — `reversed`, `snapToItem`; сетка — `adaptive` (значение `Size` в JSON),
 * `snapToItem` у `horizontalGrid`; пейджер — `initialPage`, если не 0. Флаги — `true` только у включённых.
 */
export function windowMarks(view: ContentView): WindowMarks {
    if (view.type === "list") return listMarks(view);
    if (view.type === "grid") return gridMarks(view);
    return pagerMarks(view);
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
