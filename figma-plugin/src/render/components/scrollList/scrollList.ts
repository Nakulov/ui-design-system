// Отрисовка `ScrollList`: окно с полями базовой модели и содержимое — список, сетка или пейджер
// (docs/project/figma/render.md, «Список»; docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
import type { ComponentRenderer } from "../../drawing/component.ts";
import { contentView, type ContentView } from "./contentForm.ts";
import { writeMarks } from "./frames.ts";
import { drawGrid } from "./grid.ts";
import { drawList } from "./list.ts";
import { windowMarks } from "./marks.ts";
import { scrollListModel } from "./model.ts";
import { drawPager } from "./pager.ts";

/** Раскладка окна: пейджер — фрейм без Auto Layout (п. 10), список и сетка — Auto Layout по оси прокрутки. */
function windowMode(view: ContentView): "VERTICAL" | "HORIZONTAL" | "NONE" {
    if (view.type === "pager") return "NONE";
    return view.vertical ? "VERTICAL" : "HORIZONTAL";
}

/** `ScrollList`: всегда тело — окно с обрезкой и метками, внутри фрейм `content` с ячейками; Figma-компонента нет. */
export const scrollList: ComponentRenderer = {
    name: "ScrollList",

    setup(frame, base) {
        frame.layoutMode = windowMode(contentView(scrollListModel(base).content));
    },

    /** Обрезка — после полей базовой модели: `applyBase` ставит её по `appearance`. */
    async content(root, base, kept, ctx) {
        const model = scrollListModel(base);
        const view = contentView(model.content);
        root.clipsContent = true;
        writeMarks(root, windowMarks(view));
        if (view.type === "list") await drawList(root, model, view, kept, ctx);
        else if (view.type === "grid") await drawGrid(root, model, view, kept, ctx);
        else await drawPager(root, model, view, kept, ctx);
    },
};
