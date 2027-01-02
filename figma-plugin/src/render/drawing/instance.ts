// Экземпляр Figma-компонента библиотеки (docs/project/figma/render.md, «Общие правила», п. 1, 4, 7;
// docs/project/figma/update.md, «Правила», п. 8).
import { ref } from "../../ids.ts";
import { applyBase, resetRoot } from "../core/base.ts";
import { collapseEmpty, isAuto } from "../core/layout.ts";
import type { Plain } from "../core/model.ts";
import { errorText } from "../foundation/tokens.ts";
import type { RenderContext, Target } from "./component.ts";
import { keptOf, layerName, markPlace, removeReplaced } from "./layers.ts";
import type { LibraryNode } from "./library.ts";
import { finishRoot, shownOf } from "./root.ts";
import type { Drawn } from "./run.ts";
import { describe, matches, type Values, withDefaultState } from "./variants.ts";

/** Хвост сообщения об отказе от экземпляра: `<причина>, <DRAWN_AS_BODY>`. */
const DRAWN_AS_BODY = "нарисовано телом (docs/project/figma/render.md, «Общие правила»)";

/** Variant набора с этими значениями; у Figma-компонента без набора — он сам. */
export function mainOf(library: LibraryNode, values: Values): ComponentNode | undefined {
    if (library.type === "COMPONENT") return library;
    return library.children.find(
        (n): n is ComponentNode =>
            // oxlint-disable-next-line typescript/no-deprecated -- у variant в Component Set свойство не устарело, только у экземпляра
            n.type === "COMPONENT" && matches(n.variantProperties ?? {}, values),
    );
}

/** Прежний экземпляр, переключённый на `main`, если нужен другой variant (`swapComponent`), или новый. */
export async function instanceOf(main: ComponentNode, old: SceneNode | undefined): Promise<InstanceNode> {
    if (old?.type !== "INSTANCE") return main.createInstance();
    const current = await old.getMainComponentAsync();
    if (current?.id !== main.id) old.swapComponent(main);
    return old;
}

/**
 * Instance swap- и boolean-свойства задаются явно: значение слоя, совпавшее со значением компонента, иначе не
 * закрепляется и после правки образца следует за компонентом. Text-свойство не задаётся: оно сбрасывает стили
 * диапазонов (docs/project/figma/update.md, «Правила», п. 8).
 */
async function fixProperties(node: InstanceNode): Promise<void> {
    const values: Record<string, string | boolean> = {};
    const swaps = node.children.filter(
        (layer): layer is InstanceNode =>
            layer.type === "INSTANCE" && layer.componentPropertyReferences?.mainComponent !== undefined,
    );
    const mains = await Promise.all(swaps.map((layer) => layer.getMainComponentAsync()));
    for (const [index, layer] of swaps.entries()) {
        const key = layer.componentPropertyReferences?.mainComponent;
        const main = mains[index];
        if (key !== undefined && main) values[key] = main.id;
    }
    for (const layer of node.children) {
        const key = layer.componentPropertyReferences?.visible;
        if (key !== undefined) values[key] = layer.visible;
    }
    if (Object.keys(values).length > 0) node.setProperties(values);
}

/** Об отсутствующем Figma-компоненте — один раз за прогон (docs/project/figma/render.md, «Общие правила», п. 1). */
function reportMissing(target: Target, ctx: RenderContext): void {
    if (ctx.tokens.missing.has(target.id)) return;
    ctx.tokens.missing.add(target.id);
    const name = target.label ?? target.id.slice(target.id.lastIndexOf("/") + 1);
    ctx.warn(`нет Figma-компонента ${name} на странице Components, все такие элементы нарисованы телом`);
}

/** Чего нет в Figma-компоненте: variant с этими значениями или слоя наложения; всё есть — `undefined`. */
function refusal(main: ComponentNode | undefined, plain: Plain, values: Values): string | undefined {
    if (main === undefined) return `нет variant ${describe(values)}`;
    if (plain.overlay === undefined || main.children.some((n) => ref(n, "slot") === "overlay")) return undefined;
    return "наложение — нет слоя в компоненте";
}

/** Слои экземпляра по модели: метки, поля базовой модели поверх образца, содержимое, лишние скрыты, свойства явно. */
async function fill(instance: InstanceNode, node: Drawn, plain: Plain, ctx: RenderContext): Promise<void> {
    node.spot.parent.appendChild(instance);
    instance.name = layerName(node.renderer.name, node.model.id);
    markPlace(instance, node.contract, node.model.id, node.key);
    await resetRoot(instance);
    const base = { layout: node.layout, padding: node.model.padding };
    await applyBase(ctx, instance, base, plain, isAuto(node.spot.parent));
    const kept = keptOf(instance);
    await node.renderer.content(instance, node.model, kept, ctx);
    finishRoot(instance, plain, kept, ctx);
    await fixProperties(instance);
    collapseEmpty(instance, node.layout);
    removeReplaced(node.old, instance);
}

/**
 * Экземпляр по модели; `undefined` — рисуется тело: Figma-компонента или variant нет, в компоненте нет слоя
 * наложения или экземпляр не построился. О причине — сообщение.
 */
export async function drawInstance(node: Drawn, ctx: RenderContext): Promise<InstanceNode | undefined> {
    const target = node.renderer.variant?.(node.model, node.contract) ?? { id: node.contract, values: {} };
    const library = ctx.tokens.library(target.id);
    if (library === undefined) {
        reportMissing(target, ctx);
        return undefined;
    }
    const states = library.type === "COMPONENT_SET" && "state" in library.componentPropertyDefinitions;
    const values = withDefaultState(target.values, states);
    const main = mainOf(library, values);
    const plain = shownOf(node.model, ctx);
    const reason = refusal(main, plain, values);
    if (main === undefined || reason !== undefined) {
        ctx.warn(`${reason}, ${DRAWN_AS_BODY}`);
        return undefined;
    }
    const instance = await instanceOf(main, node.old);
    try {
        await fill(instance, node, plain, ctx);
        return instance;
    } catch (error) {
        instance.remove();
        ctx.warn(`экземпляр не построен, нарисовано телом: ${errorText(error)}`);
        return undefined;
    }
}
