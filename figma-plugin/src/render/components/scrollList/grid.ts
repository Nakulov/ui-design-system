// Сетка `verticalGrid`, `horizontalGrid`: `content` — Auto Layout `GRID` с явной расстановкой ячеек
// (docs/project/figma/render.md, «Список», п. 6–8).
import { SIZE, SPACING } from "../../../ids.ts";
import type { Box } from "../../core/layout.ts";
import { applyPadding } from "../../core/padding.ts";
import { NO_EDGES } from "../../core/pinned.ts";
import type { Kept, RenderContext } from "../../drawing/component.ts";
import { assignScale } from "../../foundation/scale.ts";
import { axisEdges, axisLength, drawCell, drawContent, finishContent, sizeAxes } from "./frames.ts";
import { cellSpan, gridPlan, trackCount, type GridPlan, type Tracks } from "./gridForm.ts";
import { hugs, room } from "./listForm.ts";
import { cellMarks } from "./marks.ts";
import type { GridContent, GridElement, GridTracks, ScrollListModel, Span } from "./model.ts";

/** Вид сетки, её значение и колонки (у `horizontalGrid` — строки). */
export type GridSpec = {
    readonly vertical: boolean;
    readonly kind: "verticalGrid" | "horizontalGrid";
    readonly grid: GridContent;
    readonly tracks: GridTracks;
};

/** Нарисованная ячейка и её ширина в колонках (строках). */
type GridCell = { readonly cell: FrameNode; readonly span: Span };

function gridElementOf(element: GridElement) {
    return "header" in element
        ? { name: "header" as const, component: element.header.component, span: undefined }
        : { name: "item" as const, component: element.item.component, span: element.item.span };
}

/** Ячейки в порядке модели; до расстановки — по одной в строке (столбце), `span` меньше 1 — с сообщением (п. 7). */
async function drawGridCells(content: FrameNode, cells: Kept, spec: GridSpec, ctx: RenderContext) {
    const drawn: GridCell[] = [];
    for (const [index, element] of (spec.grid.children ?? []).entries()) {
        const { name, component, span: modelSpan } = gridElementOf(element);
        const span = cellSpan(name, modelSpan);
        if (typeof span === "number" && span < 1)
            ctx.warn(`children[${index}]: span ${span} меньше 1, нарисован как 1`);
        // oxlint-disable-next-line no-await-in-loop -- ячейки рисуются по порядку: порядок слоёв — порядок модели
        const cell = await drawCell(
            cells,
            {
                index,
                marks: cellMarks(name, { span }),
                vertical: spec.vertical,
                counter: "MIN",
                component,
                path: `${ctx.at}.content.${spec.kind}.children[${index}].${name}.component`,
                insert: (node) => {
                    content.appendChildAt(node, spec.vertical ? index : 0, spec.vertical ? 0 : index);
                },
            },
            ctx,
        );
        drawn.push({ cell, span });
    }
    return drawn;
}

/** Колонки (строки) для расчёта: `adaptive` — величина `Size` в пунктах; `fixed` меньше 1 — с сообщением (п. 7). */
function tracksOf(spec: GridSpec, ctx: RenderContext): Tracks {
    const { tracks } = spec;
    if ("adaptive" in tracks) return { adaptive: ctx.tokens.number(SIZE, tracks.adaptive) };
    if (tracks.fixed < 1) ctx.warn(`${spec.vertical ? "columns" : "rows"} ${tracks.fixed} меньше 1, нарисовано как 1`);
    return { fixed: tracks.fixed };
}

/**
 * Прежние ячейки стоят на старых местах со старыми `span`, а Figma не ставит ячейку на занятое место: до вставки их
 * `span` сбрасывается в 1, а сами они уходят по одной за первые `count` линий вдоль оси.
 */
function parkKept(content: FrameNode, cells: Kept, vertical: boolean, count: number): void {
    const kept = [...cells.values()].filter((node): node is FrameNode => node.type === "FRAME");
    for (const node of kept) {
        node.gridRowSpan = 1;
        node.gridColumnSpan = 1;
    }
    const lines = Math.max(vertical ? content.gridRowCount : content.gridColumnCount, count);
    if (vertical) content.gridRowCount = lines + kept.length;
    else content.gridColumnCount = lines + kept.length;
    for (const [index, node] of kept.entries()) {
        node.setGridChildPosition(vertical ? lines + index : 0, vertical ? 0 : lines + index);
    }
}

/** Дорожки вдоль оси — HUG: у `content` с HUG вдоль оси дорожки FLEX недопустимы (`GridTrackSize.type`). */
function hugTracksAlong(content: FrameNode, vertical: boolean): void {
    for (const track of vertical ? content.gridRowSizes : content.gridColumnSizes) track.type = "HUG";
}

/** Figma не ставит ячейку на занятое место: сначала все ячейки уходят в свободные строки ниже сетки. */
function parkCells(content: FrameNode, plan: GridPlan<GridCell>): void {
    const parking = Math.max(content.gridRowCount, plan.rows);
    content.gridRowCount = parking + plan.items.length;
    if (content.gridColumnCount < plan.columns) content.gridColumnCount = plan.columns;
    for (const [index, { item }] of plan.items.entries()) {
        item.cell.gridRowSpan = 1;
        item.cell.gridColumnSpan = 1;
        item.cell.setGridChildPosition(parking + index, 0);
    }
}

/**
 * Расстановка после обхода (п. 6–8): число колонок — заданное или по размеру `content` поперёк оси без отступов;
 * ячейки на местах; дорожки поперёк оси — FLEX (у `hug` — HUG), вдоль — HUG.
 */
function placeGrid(content: FrameNode, drawn: readonly GridCell[], vertical: boolean, tracks: Tracks): void {
    if (content.removed || drawn.length === 0) return;
    const space = room(axisLength(content, !vertical), axisEdges(content, !vertical), NO_EDGES);
    const gap = vertical ? content.gridColumnGap : content.gridRowGap;
    const plan = gridPlan(drawn, trackCount(tracks, space, gap), vertical);
    const acrossHug = (vertical ? content.layoutSizingHorizontal : content.layoutSizingVertical) === "HUG";
    if (vertical) content.layoutSizingVertical = "FIXED";
    else content.layoutSizingHorizontal = "FIXED";
    parkCells(content, plan);
    for (const { item, place } of plan.items) {
        item.cell.setGridChildPosition(place.row, place.column);
        item.cell.gridRowSpan = place.rowSpan;
        item.cell.gridColumnSpan = place.columnSpan;
    }
    content.gridRowCount = plan.rows;
    content.gridColumnCount = plan.columns;
    for (const track of vertical ? content.gridColumnSizes : content.gridRowSizes)
        track.type = acrossHug ? "HUG" : "FLEX";
    hugTracksAlong(content, vertical);
    if (vertical) content.layoutSizingVertical = "HUG";
    else content.layoutSizingHorizontal = "HUG";
}

/** Сетка: окно у начала, `content` — `GRID` `MANUAL` с `contentPadding`, промежутками `Spacing` и ячейками. */
export async function drawGrid(root: Box, model: ScrollListModel, spec: GridSpec, kept: Kept, ctx: RenderContext) {
    const { vertical, grid } = spec;
    root.primaryAxisAlignItems = "MIN";
    root.counterAxisAlignItems = "MIN";
    const { content, cells } = await drawContent(root, kept, ctx);
    content.layoutMode = "GRID";
    content.gridAutoTracks = "NONE";
    content.gridItemsPositioning = "MANUAL";
    applyPadding(ctx, content, model.contentPadding);
    assignScale(ctx, content, "gridRowGap", SPACING, grid.rowGap);
    assignScale(ctx, content, "gridColumnGap", SPACING, grid.columnGap);
    content.layoutPositioning = "AUTO";
    parkKept(content, cells, vertical, Math.max(grid.children?.length ?? 0, 1));
    const drawn = await drawGridCells(content, cells, spec, ctx);
    hugTracksAlong(content, vertical);
    sizeAxes(content, vertical, "HUG", hugs(model.layout, vertical).across ? "HUG" : "FILL");
    finishContent(content, cells, ctx);
    const tracks = tracksOf(spec, ctx);
    ctx.arrange(() => {
        placeGrid(content, drawn, vertical, tracks);
    });
}
