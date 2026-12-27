// Носитель и индикаторы во фрейме-обёртке (docs/project/figma/render.md, «Слои индикаторов»).
import { mark, ref } from "../../ids.ts";
import { applyLayout, type Box, isAuto, type LayoutEnv } from "../core/layout.ts";
import { firstEntry, type Indicator, isRecord, type Layout } from "../core/model.ts";
import { errorText } from "../foundation/tokens.ts";
import type { Kept } from "./component.ts";
import { cutout, type PlacedIndicator } from "./cutout.ts";
import { claim, place, removeLeftovers, resetBody, take } from "./layers.ts";
import type { Drawn, Run, Spot } from "./run.ts";

/** Рисует запись модели в месте `spot` — обход (`drawNode`), переданный узлом: индикаторы рисуют через него. */
export type DrawEntry = (entry: unknown, spot: Spot) => Promise<Box | undefined>;

/**
 * Обёртка: корень варианта пресета с индикаторами — сам Figma-компонент; прежняя обёртка; иначе новая. Носитель,
 * нарисованный раньше без индикаторов, переносится во фрейм `carrier` новой обёртки.
 */
function wrapperOf(node: Drawn): FrameNode | ComponentNode {
    const { old } = node;
    if (old?.type === "COMPONENT") return old;
    if (old?.type === "FRAME" && ref(old, "role") === "indicators") return old;
    const wrapper = figma.createFrame();
    if (old !== undefined) {
        const carrier = figma.createFrame();
        wrapper.appendChild(carrier);
        mark(carrier, "carrier", "slot");
        carrier.appendChild(old);
    }
    return wrapper;
}

/** Строка Auto Layout без промежутков и отступов с размерами `layout`. */
function row(env: LayoutEnv, frame: FrameNode | ComponentNode, layout: Layout, parentAuto: boolean): void {
    frame.layoutMode = "HORIZONTAL";
    frame.itemSpacing = 0;
    frame.paddingLeft = 0;
    frame.paddingRight = 0;
    frame.paddingTop = 0;
    frame.paddingBottom = 0;
    applyLayout(env, frame, layout, parentAuto);
}

/**
 * Фрейм-якорь — Auto Layout 0×0 с выравниванием по центру: держит центр индикатора на точке угла, когда содержимое
 * индикатора меняется. Индикатор обёртки, нарисованной без фреймов-якорей, переносится во фрейм-якорь.
 */
async function anchorFrame(wrapper: FrameNode | ComponentNode, kept: Kept, key: string) {
    const old = claim(kept, key);
    const reused = old?.type === "FRAME" && ref(old, "role") === "anchor";
    const frame = reused ? old : figma.createFrame();
    const inner: Kept = reused ? await resetBody(frame) : new Map();
    if (!reused && old !== undefined) inner.set(key, old);
    wrapper.appendChild(frame);
    frame.name = "anchor";
    mark(frame, "anchor", "role");
    mark(frame, key, "slot");
    frame.fills = [];
    frame.clipsContent = false;
    frame.layoutMode = "HORIZONTAL";
    frame.primaryAxisAlignItems = "CENTER";
    frame.counterAxisAlignItems = "CENTER";
    frame.primaryAxisSizingMode = "FIXED";
    frame.counterAxisSizingMode = "FIXED";
    frame.itemSpacing = 0;
    // Figma хранит нулевой размер как 0.0001.
    frame.resize(0, 0);
    frame.layoutPositioning = "ABSOLUTE";
    return { frame, kept: inner };
}

/** Место индикатора: `id` его содержимого или путь `indicators[<номер>]`. */
function indicatorKey(indicator: Indicator, slot: string): string {
    const model = firstEntry(indicator.content)?.[1];
    return isRecord(model) && typeof model.id === "string" ? model.id : slot;
}

/** Индикаторы во фреймах-якорях по порядку модели; ненарисованное содержимое — без якоря (о нём сообщил обход). */
async function drawIndicators(node: Drawn, wrapper: FrameNode | ComponentNode, kept: Kept, draw: DrawEntry) {
    const placed: PlacedIndicator[] = [];
    for (const [index, indicator] of (node.model.indicators ?? []).entries()) {
        const slot = `indicators[${index}]`;
        // oxlint-disable-next-line no-await-in-loop -- слои индикаторов создаются по порядку модели: порядок слоёв — порядок модели
        const anchor = await anchorFrame(wrapper, kept, indicatorKey(indicator, slot));
        const spot: Spot = { parent: anchor.frame, kept: anchor.kept, path: `${node.at}.${slot}`, slot };
        // oxlint-disable-next-line no-await-in-loop -- то же: индикатор рисуется в свой фрейм-якорь до следующего
        const drawn = await draw(indicator.content, spot);
        removeLeftovers(anchor.kept);
        if (drawn === undefined) {
            anchor.frame.remove();
            continue;
        }
        drawn.layoutPositioning = "AUTO";
        placed.push({ holder: anchor.frame, node: drawn, indicator });
    }
    return placed;
}

/**
 * Обёртка с Auto Layout занимает место носителя у родителя и повторяет его размер; носитель — во фрейме `carrier` без
 * обрезки: маска Figma не режет фрейм с `clipsContent`. Фреймы-якоря и маска выреза — в обёртке, вырез — отложенным
 * шагом, когда размеры готовы. Исключение в размерах `layout` оставляет обёртку недорисованной с сообщением: соседи
 * рисуются дальше.
 */
export async function drawIndicated(node: Drawn, run: Run, draw: DrawEntry): Promise<FrameNode | ComponentNode> {
    const env = run.env(node.at);
    const wrapper = wrapperOf(node);
    const kept = await resetBody(wrapper);
    place(node.spot.parent, wrapper);
    // Имя варианта пресета задаёт сборка пресетов: вариант с именем не по осям ломает Component Set.
    if (wrapper.type !== "COMPONENT") wrapper.name = `${node.renderer.name} indicators`;
    mark(wrapper, "indicators", "role");
    mark(wrapper, node.model.id ?? "", "id");
    mark(wrapper, node.key, "slot");
    const holder = take(kept, "carrier", "FRAME", () => figma.createFrame());
    const carrierKept = await resetBody(holder);
    wrapper.appendChild(holder);
    holder.name = "carrier";
    mark(holder, "carrier", "role");
    const flow: Layout = { ...node.model.layout, position: "flow" };
    try {
        row(env, wrapper, node.model.layout, isAuto(node.spot.parent));
        row(env, holder, flow, true);
    } catch (error) {
        env.warn(`не отрисован до конца: ${errorText(error)}`);
        return wrapper;
    }
    const carrierEntry = { [node.renderer.name]: { ...node.model, indicators: undefined, layout: flow } };
    const carrier = await draw(carrierEntry, {
        parent: holder,
        kept: carrierKept,
        path: node.spot.path,
        slot: node.key,
    });
    removeLeftovers(carrierKept);
    const placed = await drawIndicators(node, wrapper, kept, draw);
    removeLeftovers(kept);
    if (carrier !== undefined) {
        env.defer(() => {
            cutout(env, wrapper, carrier, placed);
        });
    }
    return wrapper;
}
