// Список `vertical`, `horizontal`: `content` — Auto Layout по оси, ячейки элементов, доля окна и положение
// (docs/project/figma/render.md, «Список», п. 3–5).
import { SPACING } from "../../../ids.ts";
import type { Box } from "../../core/layout.ts";
import { applyPadding } from "../../core/padding.ts";
import { NO_EDGES } from "../../core/pinned.ts";
import type { Kept, RenderContext } from "../../drawing/component.ts";
import { assignScale } from "../../foundation/scale.ts";
import { CONSTRAINT } from "../containerForm.ts";
import { axisEdges, axisLength, drawCell, drawContent, finishContent, fixAxis, sizeAxes } from "./frames.ts";
import { fractionLength, fractionValid, hugs, listAlign, listOrder, room } from "./listForm.ts";
import { cellMarks } from "./marks.ts";
import type { ListCell, ListContent, ListElement, ScrollListModel } from "./model.ts";

/** Вид списка и его значение. */
export type ListSpec = {
    readonly vertical: boolean;
    readonly kind: "vertical" | "horizontal";
    readonly list: ListContent;
};

/** Ячейка с `viewportFraction`: размер считается после обхода (п. 5). */
type Fraction = { readonly cell: FrameNode; readonly fraction: number };

function elementOf(element: ListElement): ["header" | "item", ListCell] {
    return "header" in element ? ["header", element.header] : ["item", element.item];
}

/** Ячейки в порядке слоёв (у `reversed` — обратном); ячейки с долей окна — для раскладки. */
async function drawCells(content: FrameNode, cells: Kept, spec: ListSpec, ctx: RenderContext): Promise<Fraction[]> {
    const children = spec.list.children ?? [];
    const fractions: Fraction[] = [];
    for (const index of listOrder(children.length, spec.list.reversed)) {
        const [element, data] = elementOf(children[index]);
        const { viewportFraction } = data;
        // oxlint-disable-next-line no-await-in-loop -- ячейки рисуются по порядку: порядок слоёв — порядок модели
        const cell = await drawCell(
            cells,
            {
                index,
                marks: cellMarks(element, { viewportFraction }),
                vertical: spec.vertical,
                counter: CONSTRAINT[spec.list.alignment],
                component: data.component,
                path: `${ctx.at}.content.${spec.kind}.children[${index}].${element}.component`,
                insert: (node) => {
                    ctx.attach(content, node);
                },
            },
            ctx,
        );
        if (viewportFraction !== undefined) fractions.push({ cell, fraction: viewportFraction });
    }
    return fractions;
}

/**
 * Раскладка после обхода: ячейки с долей окна — доля места окна без отступов и `contentPadding` (у окна `hug` вдоль
 * оси — по компоненту), затем положение содержимого вдоль оси окна (п. 4, 5). Удалённое после сбоя окно не трогается.
 */
function placeList(
    root: Box,
    content: FrameNode,
    fractions: readonly Fraction[],
    spec: ListSpec,
    hug: boolean,
    ctx: RenderContext,
) {
    if (root.removed) return;
    const { vertical } = spec;
    const window = axisLength(root, vertical);
    const padding = axisEdges(root, vertical);
    if (!hug) {
        const space = room(window, padding, axisEdges(content, vertical));
        for (const { cell, fraction } of fractions) {
            if (!fractionValid(fraction)) ctx.warn(`viewportFraction ${fraction} вне 0 < значение ≤ 1`);
            fixAxis(cell, vertical, fractionLength(space, fraction));
        }
    }
    root.primaryAxisAlignItems = listAlign({
        hug,
        content: axisLength(content, vertical),
        inner: room(window, padding, NO_EDGES),
        reversed: spec.list.reversed,
        position: spec.list.position,
    });
}

/** Список: окно по `position`, `content` с `contentPadding` и `gap` — поперёк FILL (у окна `hug` — HUG), вдоль HUG. */
export async function drawList(root: Box, model: ScrollListModel, spec: ListSpec, kept: Kept, ctx: RenderContext) {
    const { vertical, list } = spec;
    root.primaryAxisAlignItems = CONSTRAINT[list.position];
    root.counterAxisAlignItems = "MIN";
    const { content, cells } = await drawContent(root, kept, ctx);
    content.layoutMode = vertical ? "VERTICAL" : "HORIZONTAL";
    content.primaryAxisAlignItems = "MIN";
    content.counterAxisAlignItems = "MIN";
    applyPadding(ctx, content, model.contentPadding);
    assignScale(ctx, content, "itemSpacing", SPACING, list.gap);
    content.layoutPositioning = "AUTO";
    const hug = hugs(model.layout, vertical);
    sizeAxes(content, vertical, "HUG", hug.across ? "HUG" : "FILL");
    const fractions = await drawCells(content, cells, spec, ctx);
    finishContent(content, cells, ctx);
    ctx.arrange(() => {
        placeList(root, content, fractions, spec, hug.along, ctx);
    });
}
