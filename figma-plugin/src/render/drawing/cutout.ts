// Положение индикаторов у углов носителя и маска выреза (docs/project/figma/render.md, «Слои индикаторов»).
import { SPACING } from "../../ids.ts";
import type { Box } from "../core/layout.ts";
import type { Anchor, Indicator } from "../core/model.ts";
import { MIN_SIZE } from "../core/pinned.ts";
import { errorText, type Env } from "../foundation/tokens.ts";
import {
    type Area,
    type Cut,
    type Point,
    type Radii,
    cornerConstraints,
    cornerField,
    cornerPoint,
    cutAround,
    maskArea,
} from "./corners.ts";

/** Нарисованный индикатор: фрейм-якорь, корень содержимого и модель индикатора. */
export type PlacedIndicator = { holder: FrameNode; node: Box; indicator: Indicator };

/** Вырез у своего угла. */
type AnchoredCut = Cut & { anchor: Anchor };

/** Центр фрейма-якоря — в точке угла носителя, констрейнты — по углу. */
function placeHolder(item: PlacedIndicator, carrier: Box): Point {
    const { anchor } = item.indicator;
    const center = cornerPoint(anchor, carrier, carrier[cornerField(anchor)]);
    item.holder.x = center.x - item.holder.width / 2;
    item.holder.y = center.y - item.holder.height / 2;
    item.holder.constraints = cornerConstraints(anchor);
    return center;
}

function rectangle(x: number, y: number, width: number, height: number): RectangleNode {
    const rect = figma.createRectangle();
    rect.x = x;
    rect.y = y;
    rect.resize(Math.max(width, MIN_SIZE), Math.max(height, MIN_SIZE));
    rect.fills = [{ type: "SOLID", color: { r: 0, g: 0, b: 0 } }];
    return rect;
}

/** Фигуры маски: область минус вырезы; вырез едет вместе с углом, как индикатор. */
function shapes(area: Area, cuts: readonly AnchoredCut[], made: RectangleNode[]): void {
    const base = rectangle(area.left, area.top, area.right - area.left, area.bottom - area.top);
    made.push(base);
    base.name = "area";
    base.constraints = { horizontal: "STRETCH", vertical: "STRETCH" };
    for (const cut of cuts) {
        const rect = rectangle(cut.x, cut.y, cut.width, cut.height);
        made.push(rect);
        rect.name = "cut";
        [rect.topLeftRadius, rect.topRightRadius, rect.bottomRightRadius, rect.bottomLeftRadius] = cut.radii;
        rect.constraints = cornerConstraints(cut.anchor);
    }
}

/**
 * Маска — фрейм с булевой операцией Subtract: у булевой операции нет констрейнтов, а фрейм растягивается вместе с
 * обёрткой, и вырезы внутри едут за своими углами. Не вышло — созданные фигуры удаляются, ошибка уходит выше.
 */
function buildMask(wrapper: FrameNode | ComponentNode, area: Area, cuts: readonly AnchoredCut[], index: number) {
    const made: RectangleNode[] = [];
    try {
        shapes(area, cuts, made);
        const mask = figma.createFrame();
        wrapper.insertChild(index, mask);
        mask.layoutPositioning = "ABSOLUTE";
        mask.name = "cutout";
        mask.fills = [];
        mask.clipsContent = false;
        mask.x = area.left;
        mask.y = area.top;
        mask.resize(area.right - area.left, area.bottom - area.top);
        for (const rect of made) {
            mask.appendChild(rect);
            rect.x -= area.left;
            rect.y -= area.top;
        }
        figma.subtract(made, mask).name = "shape";
        mask.constraints = { horizontal: "STRETCH", vertical: "STRETCH" };
        mask.isMask = true;
    } catch (error) {
        for (const rect of made) if (!rect.removed) rect.remove();
        throw error;
    }
}

function bounds(node: Box): Rect | null {
    return node.absoluteRenderBounds ?? node.absoluteBoundingBox;
}

/**
 * Фреймы-якоря — у углов носителя; индикаторы с `gap` — под маской и видны сквозь вырез, без `gap` — над носителем.
 * Маска не построилась — индикаторы поверх носителя без выреза и сообщение.
 */
export function cutout(
    env: Env,
    wrapper: FrameNode | ComponentNode,
    carrier: Box,
    placed: readonly PlacedIndicator[],
): void {
    const cuts: AnchoredCut[] = [];
    const below: FrameNode[] = [];
    for (const item of placed) {
        const center = placeHolder(item, carrier);
        if (item.indicator.gap === undefined) {
            wrapper.appendChild(item.holder);
            continue;
        }
        const gap = env.tokens.number(SPACING, item.indicator.gap);
        const { node } = item;
        const radii: Radii = [node.topLeftRadius, node.topRightRadius, node.bottomRightRadius, node.bottomLeftRadius];
        cuts.push({ ...cutAround(center, node, radii, gap), anchor: item.indicator.anchor });
        wrapper.insertChild(below.length, item.holder);
        below.push(item.holder);
    }
    if (cuts.length === 0) return;
    // Запас маски — всё, что рисуют носитель и индикаторы, включая тень.
    const boxes = [carrier, ...placed.map((item) => item.node)].map((n) => bounds(n)).filter((b) => b !== null);
    const origin = { x: wrapper.absoluteTransform[0][2], y: wrapper.absoluteTransform[1][2] };
    try {
        buildMask(wrapper, maskArea(boxes, origin), cuts, below.length);
    } catch (error) {
        wrapper.findChild((n) => n.name === "cutout")?.remove();
        for (const holder of below) wrapper.appendChild(holder);
        env.warn(`вырез не построен, индикаторы нарисованы поверх носителя: ${errorText(error)}`);
    }
}
