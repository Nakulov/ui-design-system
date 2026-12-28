// Обход дерева модели: узел — пресет или компонент реестра, экземпляр или тело
// (docs/project/figma/render.md, «Общие правила»).
import type { Box } from "../core/layout.ts";
import { firstEntry, isBase } from "../core/model.ts";
import { drawBody } from "./body.ts";
import type { RenderContext } from "./component.ts";
import { drawIndicated } from "./indicators.ts";
import { DRAWN_AS_BODY, drawInstance } from "./instance.ts";
import { attach, claim, keptOf, removeLeftovers, resetBody, take } from "./layers.ts";
import { drawPreset } from "./preset.ts";
import type { Drawn, Run, Spot } from "./run.ts";

/** Контекст отрисовщика для узла с путём `at`; `instance` — корень узла рисуется экземпляром. */
function context(run: Run, at: string, instance: boolean): RenderContext {
    return {
        ...run.env(at),
        tokens: run.tokens,
        fonts: run.fonts,
        library: run.library,
        instance,
        at,
        draw: (entry, parent, kept, path, slot) => drawNode(entry, { parent, kept, path, slot }, run),
        take,
        attach,
        withInstances: (step) => run.withInstances(step),
        layers: (frame) => (instance ? Promise.resolve(keptOf(frame)) : resetBody(frame)),
        drop: (kept) => {
            if (instance) {
                for (const leftover of kept.values()) leftover.visible = false;
            } else {
                removeLeftovers(kept);
            }
        },
        arrange: (step) => {
            run.arrange(at, step);
        },
        active: (model) => run.active(model),
    };
}

/** Экземпляр нужен: вложенные рисуются экземплярами, у компонента есть Figma-компонент, корень — не сам компонент. */
function wantsInstance(node: Drawn, run: Run): boolean {
    return run.instances && !run.tokens.frame(node.contract) && node.old?.type !== "COMPONENT";
}

/** Компонент реестра: экземпляр, если можно (иначе причина — в отчёт), или тело. */
async function drawComponent(node: Drawn, run: Run): Promise<Box> {
    const ctx = context(run, node.at, false);
    if (wantsInstance(node, run)) {
        const refusal = node.renderer.refuseInstance?.(node.model, ctx);
        if (refusal === undefined) {
            const instance = await drawInstance(node, context(run, node.at, true));
            if (instance) return instance;
        } else if (refusal.reason !== undefined) {
            ctx.warn(`${refusal.reason}, ${DRAWN_AS_BODY}`);
        }
    }
    return drawBody(node, ctx);
}

/** Узел компонента реестра с прежним слоем места `id ?? slot`; компонента нет в реестре — сообщение. */
function registered(name: string, data: unknown, at: string, spot: Spot, run: Run): Drawn | undefined {
    const renderer = run.registry.get(name);
    const contract = run.tokens.component(name);
    if (renderer === undefined || contract === undefined || !isBase(data)) {
        run.warn(at, "компонент не поддерживается и не отрисован");
        return undefined;
    }
    const key = data.id ?? spot.slot;
    return { renderer, model: data, contract, key, old: claim(spot.kept, key), at, spot };
}

/**
 * Рисует запись модели последним ребёнком `spot.parent`. Слой с местом `id ?? slot` из `spot.kept` обновляется на месте
 * (docs/project/figma/update.md, «Места слоёв»). Компонента нет в реестре — сообщение, узел не рисуется.
 */
export async function drawNode(entry: unknown, spot: Spot, run: Run): Promise<Box | undefined> {
    const pair = firstEntry(entry);
    if (pair === undefined) {
        run.warn(spot.path, "запись модели не по формату, не отрисована");
        return undefined;
    }
    const [name, data] = pair;
    const at = spot.path === "" ? name : `${spot.path}/${name}`;
    if (name === "preset") return drawPreset(data, spot, run, at);
    const node = registered(name, data, at, spot, run);
    if (node === undefined) return undefined;
    const indicated = node.model.indicators !== undefined && node.model.indicators.length > 0;
    const drawn = indicated
        ? await drawIndicated(node, run, (inner, place) => drawNode(inner, place, run))
        : await drawComponent(node, run);
    return drawn;
}
