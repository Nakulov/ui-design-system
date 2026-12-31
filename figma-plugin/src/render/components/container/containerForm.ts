// Расчёты Container без Figma API: дети наложения в потоке, размер `hug` и положение детей по одной оси
// (docs/project/figma/render.md, «Контейнер», п. 3).
import { firstEntry, isRecord, type Layout } from "../../core/model.ts";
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

/** Ось фрейма наложения: текущий размер, `hug` и отступы с ближнего и дальнего края. */
export type OverlayAxis = { readonly size: number; readonly hug: boolean; readonly edges: Edges };

/** Ребёнок в потоке по оси: длина и растяжение `fill`. */
export type OverlayItem = { readonly length: number; readonly fill: boolean };

/** Ось наложения: размер фрейма и дети с положением в том же порядке. */
export type OverlayLine<T> = { readonly size: number; readonly items: { readonly item: T; readonly placed: Placed }[] };

function isLayout(value: unknown): value is Layout {
    return isRecord(value) && isRecord(value.width) && isRecord(value.height);
}

/** `layout` записи ребёнка: у компонента — всегда, у вложенного пресета — если задан. */
export function layoutOf(entry: unknown): Layout | undefined {
    const data = firstEntry(entry)?.[1];
    return isRecord(data) && isLayout(data.layout) ? data.layout : undefined;
}

/** Ребёнок наложения в потоке: с `position = flow` или вложенный пресет без `layout` (docs/project/figma/presets.md). */
export function inFlow(layout: Layout | undefined): boolean {
    return layout === undefined || layout.position === "flow";
}

/** Доля свободного места перед ребёнком. */
const SHARE = { MIN: 0, CENTER: 0.5, MAX: 1 } as const;

/**
 * Раскладка наложения по оси: у `hug` размер — самый длинный ребёнок без `fill` и отступы, не меньше `MIN_SIZE`, иначе
 * текущий; ребёнок с `fill` растянут на область внутри отступов (STRETCH), остальные стоят в ней по `align`.
 */
export function overlayAxis<T extends OverlayItem>(
    axis: OverlayAxis,
    align: Align,
    items: readonly T[],
): OverlayLine<T> {
    const { near, far } = axis.edges;
    const longest = Math.max(0, ...items.filter((item) => !item.fill).map((item) => item.length));
    const size = axis.hug ? Math.max(longest + near + far, MIN_SIZE) : axis.size;
    const inner = Math.max(size - near - far, MIN_SIZE);
    const constraint = CONSTRAINT[align];
    return {
        size,
        items: items.map((item) => ({
            item,
            placed: item.fill
                ? { position: near, length: inner, constraint: "STRETCH" }
                : { position: near + (inner - item.length) * SHARE[constraint], length: item.length, constraint },
        })),
    };
}
