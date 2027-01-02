// Отрисовка `Container`: фрейм с раскладкой детей — Auto Layout строкой, колонкой, с переносом или наложение без него
// (docs/project/figma/render.md, «Контейнер»; docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
import { SPACING } from "../../../ids.ts";
import { resizeKeepingFill, type Box } from "../../core/layout.ts";
import { isRecord, type Base, type Layout } from "../../core/model.ts";
import type { Placed } from "../../core/pinned.ts";
import type { ComponentRenderer, RenderContext } from "../../drawing/component.ts";
import { assignScale } from "../../foundation/scale.ts";
import type { Token } from "../../foundation/token.ts";
import {
    CONSTRAINT,
    inFlow,
    layoutOf,
    overlayAxis,
    overlayHug,
    placedLayout,
    type Align,
    type OverlayAlignment,
} from "./containerForm.ts";

/** Выравнивание поперёк оси (`alignment`): как положение, `baseline` — BASELINE, в том числе с переносом. */
const ALIGNMENT = { ...CONSTRAINT, baseline: "BASELINE" } as const;

/** Распределение вдоль оси (ContainerHorizontalDistribution.json, ContainerVerticalDistribution.json). */
type Distribution = { packed: { gap: Token; position: Align } } | "spaceBetween";
/** Распределение строк или колонок (ContainerLineDistribution.json). */
type LineDistribution = { packed: { gap: Token } } | "spaceBetween";
/** Строка или колонка (ContainerHorizontal.json, ContainerVertical.json). */
type Line = { alignment: keyof typeof ALIGNMENT; distribution: Distribution };
/** Строка или колонка с переносом (ContainerHorizontalWrap.json, ContainerVerticalWrap.json). */
type Wrapped = Line & { lineDistribution: LineDistribution };
/** Способ расположения детей (ContainerArrangement.json). */
type Arrangement =
    | { horizontal: Line }
    | { vertical: Line }
    | { horizontalWrap: Wrapped }
    | { verticalWrap: Wrapped }
    | { overlay: OverlayAlignment };
/** Модель `Container` (contracts/components/container/Container.json). */
type ContainerModel = Base & { arrangement: Arrangement; children?: unknown[] };

/** Нарисованный ребёнок и его `layout`; у вложенного пресета `layout` может не быть (docs/project/figma/presets.md). */
type Child = { node: Box; layout: Layout | undefined };

/** Ось фрейма наложения: поле размера и поля отступов у ближнего и дальнего края. */
type Side = {
    readonly horizontal: boolean;
    readonly size: "width" | "height";
    readonly near: "paddingLeft" | "paddingTop";
    readonly far: "paddingRight" | "paddingBottom";
};

const HORIZONTAL: Side = { horizontal: true, size: "width", near: "paddingLeft", far: "paddingRight" };
const VERTICAL: Side = { horizontal: false, size: "height", near: "paddingTop", far: "paddingBottom" };

function isContainerModel(model: Base): model is ContainerModel {
    return isRecord(model.arrangement) && (model.children === undefined || Array.isArray(model.children));
}

function containerModel(model: Base): ContainerModel {
    if (!isContainerModel(model)) throw new TypeError("модель Container без arrangement");
    return model;
}

/** Строка или колонка без переноса: направление, выравнивание поперёк оси, распределение вдоль оси. */
function setupLine(frame: FrameNode | ComponentNode, mode: "HORIZONTAL" | "VERTICAL", line: Line, ctx: RenderContext) {
    frame.layoutMode = mode;
    frame.layoutWrap = "NO_WRAP";
    frame.counterAxisAlignItems = ALIGNMENT[line.alignment];
    if (line.distribution === "spaceBetween") {
        frame.itemSpacing = 0;
        frame.primaryAxisAlignItems = "SPACE_BETWEEN";
    } else {
        assignScale(ctx, frame, "itemSpacing", SPACING, line.distribution.packed.gap);
        frame.primaryAxisAlignItems = CONSTRAINT[line.distribution.packed.position];
    }
}

/** С переносом: как строка или колонка, `WRAP` и распределение строк (колонок); запасных путей нет (п. 5). */
function setupWrap(
    frame: FrameNode | ComponentNode,
    mode: "HORIZONTAL" | "VERTICAL",
    wrapped: Wrapped,
    ctx: RenderContext,
) {
    setupLine(frame, mode, wrapped, ctx);
    frame.layoutWrap = "WRAP";
    if (wrapped.lineDistribution === "spaceBetween") {
        frame.counterAxisAlignContent = "SPACE_BETWEEN";
    } else {
        frame.counterAxisAlignContent = "AUTO";
        assignScale(ctx, frame, "counterAxisSpacing", SPACING, wrapped.lineDistribution.packed.gap);
    }
}

/** Растянутый слой с Auto Layout возвращает HUG по осям `hug`: изменение размера фиксирует оба измерения. */
function keepHug({ node, layout }: Child): void {
    if (layout === undefined || node.layoutMode === "NONE") return;
    if (layout.width.sizing === "hug") node.layoutSizingHorizontal = "HUG";
    if (layout.height.sizing === "hug") node.layoutSizingVertical = "HUG";
}

/** Ребёнок на месте по оси: растянутый получает длину по этой оси, затем координата и констрейнт оси. */
function placeChild(child: Child, placed: Placed, side: Side): void {
    const { node } = child;
    if (placed.constraint === "STRETCH") {
        if (side.horizontal) node.resize(placed.length, node.height);
        else node.resize(node.width, placed.length);
        keepHug(child);
    }
    if (side.horizontal) {
        node.x = placed.position;
        node.constraints = { ...node.constraints, horizontal: placed.constraint };
    } else {
        node.y = placed.position;
        node.constraints = { ...node.constraints, vertical: placed.constraint };
    }
}

/**
 * Раскладка наложения по оси: размер `hug` по детям и отступам — полям фрейма (п. 4), только по оси `hug`: ось `fixed`
 * сохраняет размер и привязку к `Size`; затем дети на местах. `hug` без опоры растянут (FILL), поэтому размер фрейма
 * читается после изменения: в родителе со свободным местом он больше размера по детям. Размеры детей читаются заново на
 * каждой оси.
 */
function layoutAlong(frame: Box, layout: Layout, side: Side, align: Align, flow: readonly Child[]): void {
    const hug = layout[side.size].sizing === "hug";
    const edges = { near: frame[side.near], far: frame[side.far] };
    const items = flow.map((child) => ({
        child,
        length: child.node[side.size],
        fill: child.layout?.[side.size].sizing === "fill",
    }));
    if (hug && side.horizontal) resizeKeepingFill(frame, overlayHug(edges, items), frame.height);
    if (hug && !side.horizontal) resizeKeepingFill(frame, frame.width, overlayHug(edges, items));
    for (const { item, placed } of overlayAxis({ size: frame[side.size], edges }, align, items)) {
        placeChild(item.child, placed, side);
    }
}

/**
 * Раскладка наложения после обхода (п. 3): сначала ширина, затем высота — растянутый по ширине ребёнок (текст с
 * `fill`) меняет высоту. Дети в потоке — с `position = flow` и вложенные пресеты без `layout`. Слой, удалённый после
 * сбоя, не размещается.
 */
function layoutOverlay(frame: Box, layout: Layout, alignment: OverlayAlignment, children: readonly Child[]): void {
    if (frame.removed) return;
    const flow = children.filter((child) => !child.node.removed && inFlow(child.layout));
    layoutAlong(frame, layout, HORIZONTAL, alignment.horizontal, flow);
    layoutAlong(frame, layout, VERTICAL, alignment.vertical, flow);
}

/** `Container`: всегда тело — фрейм с раскладкой по `arrangement`, дети в порядке модели (первый — нижний слой). */
export const container: ComponentRenderer = {
    name: "Container",

    /** `hug` без опоры занимает всё доступное место (docs/project/figma/render.md, «Контейнер», п. 6). */
    layout(base) {
        const { layout, arrangement, children } = containerModel(base);
        return placedLayout(layout, arrangement, children);
    },

    /** Раскладка по таблице «Контейнер»: наложение — фрейм без Auto Layout. */
    setup(frame, base, ctx) {
        const { arrangement } = containerModel(base);
        if ("overlay" in arrangement) frame.layoutMode = "NONE";
        else if ("horizontal" in arrangement) setupLine(frame, "HORIZONTAL", arrangement.horizontal, ctx);
        else if ("vertical" in arrangement) setupLine(frame, "VERTICAL", arrangement.vertical, ctx);
        else if ("horizontalWrap" in arrangement) setupWrap(frame, "HORIZONTAL", arrangement.horizontalWrap, ctx);
        else setupWrap(frame, "VERTICAL", arrangement.verticalWrap, ctx);
    },

    async content(root, base, kept, ctx) {
        const model = containerModel(base);
        const children: Child[] = [];
        for (const [index, entry] of (model.children ?? []).entries()) {
            const slot = `children[${index}]`;
            // oxlint-disable-next-line no-await-in-loop -- дети рисуются по порядку модели: порядок слоёв — порядок модели
            const node = await ctx.draw(entry, root, kept, `${ctx.at}.${slot}`, slot);
            if (node !== undefined) children.push({ node, layout: layoutOf(entry) });
        }
        const { arrangement } = model;
        if (!("overlay" in arrangement)) return;
        const { overlay } = arrangement;
        ctx.arrange(() => {
            layoutOverlay(root, model.layout, overlay, children);
        });
    },
};
