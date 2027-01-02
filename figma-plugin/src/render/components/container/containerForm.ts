// Расчёты Container без Figma API: `hug` без опоры, дети наложения в потоке, размер наложения и положение детей по
// одной оси (docs/project/figma/render.md, «Контейнер», п. 3, 6).
import { firstEntry, isRecord, type Dimension, type Layout } from "../../core/model.ts";
import { MIN_SIZE, type Edges, type Placed } from "../../core/pinned.ts";

/** Констрейнт по положению у края или центра: `start`/`top` — MIN, `center` — CENTER, `end`/`bottom` — MAX. */
export const CONSTRAINT = { start: "MIN", top: "MIN", center: "CENTER", end: "MAX", bottom: "MAX" } as const;

/** Положение у края или центра (ContainerHorizontalAlignment.json, ContainerVerticalAlignment.json). */
export type Align = keyof typeof CONSTRAINT;

/** Положение детей наложения (contracts/components/container/definitions/arrangement/ContainerOverlay.json). */
export type OverlayAlignment = {
    readonly horizontal: "start" | "center" | "end";
    readonly vertical: "top" | "center" | "bottom";
};

/** Ось фрейма наложения: размер и отступы с ближнего и дальнего края. */
export type OverlayAxis = { readonly size: number; readonly edges: Edges };

/** Ребёнок в потоке по оси: длина и растяжение `fill`. */
export type OverlayItem = { readonly length: number; readonly fill: boolean };

/** Ребёнок наложения и его положение по оси. */
export type OverlayChild<T> = { readonly item: T; readonly placed: Placed };

/** Размер по модели и размер на месте в родителе ({@link placedLayout}). */
type Child = { readonly own: Layout; readonly placed: Layout };

function isLayout(value: unknown): value is Layout {
    return isRecord(value) && isRecord(value.width) && isRecord(value.height);
}

function childOf(entry: unknown): Child | undefined {
    const [name, data] = firstEntry(entry) ?? [];
    if (!isRecord(data) || !isLayout(data.layout)) return undefined;
    const own = data.layout;
    return { own, placed: name === "Container" ? placedLayout(own, data.arrangement, data.children) : own };
}

/** Размеры записи ребёнка на месте в родителе: у компонента — всегда, у вложенного пресета — если задан `layout`. */
export function layoutOf(entry: unknown): Layout | undefined {
    return childOf(entry)?.placed;
}

/** Ребёнок наложения в потоке: с `position = flow` или вложенный пресет без `layout` (docs/project/figma/presets.md). */
export function inFlow(layout: Layout | undefined): boolean {
    return layout === undefined || layout.position === "flow";
}

/** Ось, вдоль которой стоят дети; у наложения такой оси нет. */
const ALONG: Readonly<Record<string, "width" | "height">> = {
    horizontal: "width",
    horizontalWrap: "width",
    vertical: "height",
    verticalWrap: "height",
};

/**
 * Размер `hug` по оси не на что опереть: вдоль оси детей есть `fill`, поперёк неё и в наложении все дети с `fill`, или
 * среди детей есть контейнер, который сам без опоры.
 */
function unsupported(axis: "width" | "height", along: boolean, flow: readonly (Child | undefined)[]): boolean {
    const fills = flow.map((child) => child?.placed[axis].sizing === "fill");
    if (flow.some((child) => child?.own[axis].sizing === "hug" && child.placed[axis].sizing === "fill")) return true;
    return along ? fills.includes(true) : fills.length > 0 && !fills.includes(false);
}

/**
 * Размеры контейнера на месте в родителе: `hug` без опоры занимает всё доступное место, как `fill`
 * (contracts/components/container/docs/README.md, «Размер по содержимому»). Закреплённый контейнер в потоке не стоит,
 * его размеры не меняются.
 */
export function placedLayout(layout: Layout, arrangement: unknown, children: unknown): Layout {
    if (!inFlow(layout) || !Array.isArray(children)) return layout;
    const flow = children.map((entry) => childOf(entry)).filter((child) => inFlow(child?.own));
    const along = ALONG[firstEntry(arrangement)?.[0] ?? ""];
    const placed = (axis: "width" | "height"): Dimension =>
        layout[axis].sizing === "hug" && unsupported(axis, axis === along, flow)
            ? { ...layout[axis], sizing: "fill" }
            : layout[axis];
    return { ...layout, width: placed("width"), height: placed("height") };
}

/** Доля свободного места перед ребёнком. */
const SHARE = { MIN: 0, CENTER: 0.5, MAX: 1 } as const;

/**
 * Размер наложения с `hug` по содержимому: самый длинный ребёнок без `fill` и отступы, не меньше `MIN_SIZE`. Все дети с
 * `fill` — самый длинный из них: этот размер остаётся там, где доступное место не ограничено.
 */
export function overlayHug({ near, far }: Edges, items: readonly OverlayItem[]): number {
    const own = items.filter((item) => !item.fill);
    const longest = Math.max(0, ...(own.length > 0 ? own : items).map((item) => item.length));
    return Math.max(longest + near + far, MIN_SIZE);
}

/**
 * Раскладка наложения по оси в готовом размере: ребёнок с `fill` растянут на область внутри отступов (STRETCH),
 * остальные стоят в ней по `align`.
 */
export function overlayAxis<T extends OverlayItem>(
    axis: OverlayAxis,
    align: Align,
    items: readonly T[],
): OverlayChild<T>[] {
    const { size } = axis;
    const { near, far } = axis.edges;
    const inner = Math.max(size - near - far, MIN_SIZE);
    const constraint = CONSTRAINT[align];
    return items.map((item) => ({
        item,
        placed: item.fill
            ? { position: near, length: inner, constraint: "STRETCH" }
            : { position: near + (inner - item.length) * SHARE[constraint], length: item.length, constraint },
    }));
}
