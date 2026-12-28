// Пейджер `verticalPager`, `horizontalPager`: окно без Auto Layout, `content` — Auto Layout по оси со страницами,
// сдвинутый к показанной странице (docs/project/figma/render.md, «Список», п. 9, 10).
import { SPACING } from "../../../ids.ts";
import { resizeKeepingFill, type Box } from "../../core/layout.ts";
import { applyPadding } from "../../core/padding.ts";
import { NO_EDGES } from "../../core/pinned.ts";
import type { Kept, RenderContext } from "../../drawing/component.ts";
import { assignScale } from "../../foundation/scale.ts";
import { axisEdges, axisLength, drawCell, drawContent, finishContent, fixAxis, sizeAxes } from "./frames.ts";
import { hugs, room, type Hugs } from "./listForm.ts";
import { cellMarks } from "./marks.ts";
import type { PagerContent, ScrollListModel } from "./model.ts";
import { hugSize, initialPageIssue, pagerStart, shownPage } from "./pagerForm.ts";

/** Вид пейджера и его значение. */
export type PagerSpec = {
    readonly vertical: boolean;
    readonly kind: "verticalPager" | "horizontalPager";
    readonly pager: PagerContent;
};

/** Раскладка пейджера: ось, показанная страница, оси окна с `hug`. */
type PagerAxes = { readonly vertical: boolean; readonly shown: number; readonly hug: Hugs };

/** Страницы `page` в порядке модели. */
async function drawPages(content: FrameNode, cells: Kept, spec: PagerSpec, ctx: RenderContext) {
    const pages: FrameNode[] = [];
    for (const [index, component] of (spec.pager.children ?? []).entries()) {
        // oxlint-disable-next-line no-await-in-loop -- страницы рисуются по порядку: порядок слоёв — порядок модели
        const page = await drawCell(
            cells,
            {
                index,
                marks: cellMarks("page"),
                vertical: spec.vertical,
                counter: "MIN",
                component,
                path: `${ctx.at}.content.${spec.kind}.children[${index}]`,
                insert: (node) => {
                    ctx.attach(content, node);
                },
            },
            ctx,
        );
        pages.push(page);
    }
    return pages;
}

/** Окно по осям `hug` — `content` и отступы окна; FILL и FIXED остаются по модели. */
function fitWindow(root: Box, content: FrameNode, axes: PagerAxes): void {
    const widthHug = axes.vertical ? axes.hug.across : axes.hug.along;
    const heightHug = axes.vertical ? axes.hug.along : axes.hug.across;
    const width = widthHug ? hugSize(content.width, axisEdges(root, false)) : root.width;
    const height = heightHug ? hugSize(content.height, axisEdges(root, true)) : root.height;
    resizeKeepingFill(root, width, height);
}

/**
 * Раскладка после обхода (п. 9, 10): страницы вдоль оси — окно без отступов и `contentPadding` (у окна `hug` вдоль
 * оси — по компоненту, без сдвига); `content` поперёк — окно без отступов и STRETCH (у окна `hug` — HUG); размер окна
 * по осям `hug`; `content` сдвинут к показанной странице.
 */
function placePager(root: Box, content: FrameNode, pages: readonly FrameNode[], axes: PagerAxes): void {
    if (root.removed) return;
    const { vertical, hug } = axes;
    const page = room(axisLength(root, vertical), axisEdges(root, vertical), axisEdges(content, vertical));
    if (!hug.along) for (const node of pages) fixAxis(node, vertical, page);
    if (!hug.across)
        fixAxis(content, !vertical, room(axisLength(root, !vertical), axisEdges(root, !vertical), NO_EDGES));
    fitWindow(root, content, axes);
    const start = pagerStart(axisEdges(root, vertical).near, hug.along ? 0 : axes.shown, page, content.itemSpacing);
    content.x = vertical ? root.paddingLeft : start;
    content.y = vertical ? start : root.paddingTop;
    const across = hug.across ? "MIN" : "STRETCH";
    content.constraints = vertical ? { horizontal: across, vertical: "MIN" } : { horizontal: "MIN", vertical: across };
}

/**
 * Пейджер: `content` с `contentPadding` и `gap`, HUG по обеим осям до раскладки; `initialPage` вне страниц — с
 * сообщением.
 */
export async function drawPager(root: Box, model: ScrollListModel, spec: PagerSpec, kept: Kept, ctx: RenderContext) {
    const { vertical, pager } = spec;
    const { content, cells } = await drawContent(root, kept, ctx);
    content.layoutMode = vertical ? "VERTICAL" : "HORIZONTAL";
    content.primaryAxisAlignItems = "MIN";
    content.counterAxisAlignItems = "MIN";
    applyPadding(ctx, content, model.contentPadding);
    assignScale(ctx, content, "itemSpacing", SPACING, pager.gap);
    sizeAxes(content, vertical, "HUG", "HUG");
    const pages = await drawPages(content, cells, spec, ctx);
    finishContent(content, cells, ctx);
    const issue = initialPageIssue(pager.initialPage, pages.length);
    if (issue !== undefined) ctx.warn(issue);
    const axes: PagerAxes = {
        vertical,
        shown: shownPage(pager.initialPage, pages.length),
        hug: hugs(model.layout, vertical),
    };
    ctx.arrange(() => {
        placePager(root, content, pages, axes);
    });
}
