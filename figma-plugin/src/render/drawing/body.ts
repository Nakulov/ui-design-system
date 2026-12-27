// Тело компонента: фрейм с полями базовой модели и содержимым (docs/project/figma/render.md, «Общие правила», п. 1).
import { ref } from "../../ids.ts";
import { applyBase } from "../core/base.ts";
import { collapseEmpty, isAuto } from "../core/layout.ts";
import { shownPlain } from "../core/shown.ts";
import { errorText } from "../foundation/tokens.ts";
import type { RenderContext } from "./component.ts";
import { layerName, markPlace, place, resetBody } from "./layers.ts";
import { finishRoot } from "./root.ts";
import type { Drawn } from "./run.ts";

/**
 * Фрейм тела: Figma-компонент — корень своего образца (docs/project/figma/figma-json.md, «Образцы»), в том числе
 * `text/icon` с другим `ref`; прежний фрейм того же контракта; иначе новый.
 */
function bodyFrame(node: Drawn): FrameNode | ComponentNode {
    const { old } = node;
    if (old?.type === "COMPONENT") return old;
    if (old?.type === "FRAME" && ref(old) === node.contract) return old;
    if (old !== undefined && !old.removed) old.remove();
    return figma.createFrame();
}

/** Раскладка корня по умолчанию: строка, содержимое по центру. */
function defaultSetup(frame: FrameNode | ComponentNode): void {
    frame.layoutMode = "HORIZONTAL";
    frame.primaryAxisAlignItems = "CENTER";
    frame.counterAxisAlignItems = "CENTER";
}

/**
 * Рисует тело: фрейм на месте, метки, раскладка, поля базовой модели, содержимое, наложение, лишние слои, сжатие
 * пустого. Исключение в полях базовой модели или содержимом оставляет фрейм недорисованным с меткой места и
 * сообщением: соседи рисуются дальше.
 */
export async function drawBody(node: Drawn, ctx: RenderContext): Promise<FrameNode | ComponentNode> {
    const frame = bodyFrame(node);
    const kept = await resetBody(frame);
    place(node.spot.parent, frame);
    if (frame.type === "FRAME") frame.name = layerName(node.renderer.name, node.model.id);
    markPlace(frame, node.contract, node.model.id, node.key);
    if (node.renderer.setup) node.renderer.setup(frame, node.model);
    else defaultSetup(frame);
    const plain = shownPlain(node.model.appearance, node.model.selected === true, ctx.active(node.model));
    try {
        await applyBase(ctx, frame, node.model, plain, isAuto(node.spot.parent));
        await node.renderer.content(frame, node.model, kept, ctx);
    } catch (error) {
        ctx.warn(`не отрисован до конца: ${errorText(error)}`);
        return frame;
    }
    finishRoot(frame, plain, kept, ctx);
    collapseEmpty(frame, node.model.layout);
    return frame;
}
