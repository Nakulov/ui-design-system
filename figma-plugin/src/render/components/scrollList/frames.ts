// Фреймы `ScrollList`: содержимое `content`, ячейки с компонентом, отступы и длины по оси
// (docs/project/figma/render.md, «Список», п. 1, 2).
import { mark } from "../../../ids.ts";
import { collapseEmpty, resizeKeepingFill, type Box } from "../../core/layout.ts";
import type { Layout } from "../../core/model.ts";
import type { Edges } from "../../core/pinned.ts";
import type { Kept, RenderContext } from "../../drawing/component.ts";
import type { CellMarks, WindowMarks } from "./marks.ts";

type Sizing = "HUG" | "FILL" | "FIXED";

/** `content` без элементов при сжатии: обнимает свои отступы по обеим осям (render.md, «Базовая модель», п. 4). */
const HUG: Layout = { width: { sizing: "hug" }, height: { sizing: "hug" }, position: "flow" };

/** Пишет метки слоя; пустое значение стирает прежнюю: `resetBody` метки не сбрасывает. */
export function writeMarks(node: SceneNode, marks: Readonly<WindowMarks | CellMarks>): void {
    for (const [key, value] of Object.entries(marks)) mark(node, value, key);
}

/** Отступы слоя у начала и конца оси; `vertical` — ось по вертикали. */
export function axisEdges(node: Box, vertical: boolean): Edges {
    return vertical
        ? { near: node.paddingTop, far: node.paddingBottom }
        : { near: node.paddingLeft, far: node.paddingRight };
}

/** Длина слоя по оси. */
export function axisLength(node: Box, vertical: boolean): number {
    return vertical ? node.height : node.width;
}

/** Размеры слоя по оси `vertical` (`along`) и поперёк (`across`). */
export function sizeAxes(node: FrameNode, vertical: boolean, along: Sizing, across: Sizing): void {
    node.layoutSizingVertical = vertical ? along : across;
    node.layoutSizingHorizontal = vertical ? across : along;
}

/** Размер слоя только по оси `vertical`; поперёк не меняется. */
export function sizeAxis(node: FrameNode, vertical: boolean, sizing: Sizing): void {
    if (vertical) node.layoutSizingVertical = sizing;
    else node.layoutSizingHorizontal = sizing;
}

/** Длина слоя по оси FIXED; растянутое поперёк остаётся растянутым. */
export function fixAxis(node: FrameNode, vertical: boolean, length: number): void {
    resizeKeepingFill(node, vertical ? node.width : length, vertical ? length : node.height);
    sizeAxis(node, vertical, "FIXED");
}

/** Фрейм `content` в окне: прежний или новый, сброшенный, без заливки; прежние ячейки — по местам. */
export async function drawContent(root: Box, kept: Kept, ctx: RenderContext) {
    const content = ctx.take(kept, "content", "FRAME", () => figma.createFrame());
    const cells = await ctx.layers(content);
    ctx.attach(root, content);
    content.name = "content";
    content.fills = [];
    return { content, cells };
}

/** Лишние ячейки удаляются; `content` без элементов обнимает свои отступы. */
export function finishContent(content: FrameNode, cells: Kept, ctx: RenderContext): void {
    ctx.drop(cells);
    collapseEmpty(content, HUG);
}

/** Ячейка: номер в модели, метки, ось, выравнивание компонента поперёк оси, компонент, путь и вставка в `content`. */
export type CellSpec = {
    readonly index: number;
    readonly marks: CellMarks;
    readonly vertical: boolean;
    readonly counter: "MIN" | "CENTER" | "MAX";
    readonly component: unknown;
    readonly path: string;
    /** Вставляет ячейку в `content`: в список — последней, в сетку — на место до расстановки. */
    readonly insert: (cell: FrameNode) => void;
};

/**
 * Ячейка с местом `children[<номер>]` (п. 2): имя и метки элемента, Auto Layout по оси, вдоль оси HUG, поперёк FILL;
 * внутри компонент с местом `component`, прежние слои ячейки без места в модели удаляются.
 */
export async function drawCell(cells: Kept, spec: CellSpec, ctx: RenderContext): Promise<FrameNode> {
    const cell = ctx.take(cells, `children[${spec.index}]`, "FRAME", () => figma.createFrame());
    const inner = await ctx.layers(cell);
    spec.insert(cell);
    cell.name = spec.marks.element;
    cell.fills = [];
    writeMarks(cell, spec.marks);
    cell.layoutMode = spec.vertical ? "VERTICAL" : "HORIZONTAL";
    cell.primaryAxisAlignItems = "MIN";
    cell.counterAxisAlignItems = spec.counter;
    cell.layoutPositioning = "AUTO";
    sizeAxes(cell, spec.vertical, "HUG", "FILL");
    await ctx.draw(spec.component, cell, inner, spec.path, "component");
    ctx.drop(inner);
    return cell;
}
