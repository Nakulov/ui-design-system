// Отрисовка `ScrollList`: окно с полями базовой модели и содержимое — список, сетка или пейджер
// (docs/project/figma/render.md, «Список»; docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
import type { ComponentRenderer } from "../../drawing/component.ts";
import { writeMarks } from "./frames.ts";
import { drawGrid } from "./grid.ts";
import { drawList } from "./list.ts";
import { windowMarks } from "./marks.ts";
import { scrollListModel, type ContentEntry } from "./model.ts";
import { drawPager } from "./pager.ts";

/** Раскладка окна: пейджер — фрейм без Auto Layout (п. 10), список и сетка — Auto Layout по оси прокрутки. */
function windowMode(content: ContentEntry): "VERTICAL" | "HORIZONTAL" | "NONE" {
    if ("verticalPager" in content || "horizontalPager" in content) return "NONE";
    return "vertical" in content || "verticalGrid" in content ? "VERTICAL" : "HORIZONTAL";
}

/** `ScrollList`: всегда тело — окно с обрезкой и метками, внутри фрейм `content` с ячейками; Figma-компонента нет. */
export const scrollList: ComponentRenderer = {
    name: "ScrollList",

    setup(frame, base) {
        frame.layoutMode = windowMode(scrollListModel(base).content);
    },

    /** Обрезка — после полей базовой модели: `applyBase` ставит её по `appearance`. */
    async content(root, base, kept, ctx) {
        const model = scrollListModel(base);
        const { content } = model;
        root.clipsContent = true;
        writeMarks(root, windowMarks(content));
        if ("vertical" in content) {
            await drawList(root, model, { vertical: true, kind: "vertical", list: content.vertical }, kept, ctx);
        } else if ("horizontal" in content) {
            await drawList(root, model, { vertical: false, kind: "horizontal", list: content.horizontal }, kept, ctx);
        } else if ("verticalGrid" in content) {
            const grid = content.verticalGrid;
            await drawGrid(
                root,
                model,
                { vertical: true, kind: "verticalGrid", grid, tracks: grid.columns },
                kept,
                ctx,
            );
        } else if ("horizontalGrid" in content) {
            const grid = content.horizontalGrid;
            await drawGrid(
                root,
                model,
                { vertical: false, kind: "horizontalGrid", grid, tracks: grid.rows },
                kept,
                ctx,
            );
        } else if ("verticalPager" in content) {
            await drawPager(
                root,
                model,
                { vertical: true, kind: "verticalPager", pager: content.verticalPager },
                kept,
                ctx,
            );
        } else {
            const pager = content.horizontalPager;
            await drawPager(root, model, { vertical: false, kind: "horizontalPager", pager }, kept, ctx);
        }
    },
};
