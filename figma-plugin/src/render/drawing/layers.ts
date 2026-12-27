// Слои по месту в модели: поиск, сброс, добавление, имя и метки (docs/project/figma/update.md, «Места слоёв»).
import type { Id } from "../../bundle.ts";
import { mark, ref } from "../../ids.ts";
import { resetRoot } from "../core/base.ts";
import type { Box } from "../core/layout.ts";
import type { Kept } from "./component.ts";

/** Имя слоя модели: `<Компонент> · <id>`, без `id` — `<Компонент>` (docs/project/figma/render.md, «Базовая модель»). */
export function layerName(name: string, id: string | undefined): string {
    return id === undefined || id === "" ? name : `${name} · ${id}`;
}

/** Метки корня: контракт (`ref`), `id` модели и место (`slot`). */
export function markPlace(node: SceneNode, contract: Id, id: string | undefined, slot: string): void {
    mark(node, contract);
    mark(node, id ?? "", "id");
    mark(node, slot, "slot");
}

/** Забирает прежний слой места из найденных: оставшиеся после отрисовки — лишние. */
export function claim(kept: Kept, slot: string): SceneNode | undefined {
    const old = kept.get(slot);
    kept.delete(slot);
    return old;
}

/** Удаляет прежний слой места, если на месте теперь другой слой; уже удалённый не трогает. */
export function removeReplaced(old: SceneNode | undefined, node: SceneNode): void {
    if (old !== undefined && old !== node && !old.removed) old.remove();
}

/** Дочерние слои с местом без сброса: у экземпляра слои не удаляются. */
export function keptOf(node: ChildrenMixin): Kept {
    return new Map(node.children.filter((n) => ref(n, "slot") !== "").map((n) => [ref(n, "slot"), n]));
}

function isType<T extends SceneNode>(node: SceneNode | undefined, type: T["type"]): node is T {
    return node?.type === type;
}

/** Слой с местом `slot`: прежний того же вида или новый; прежний другого вида удаляется. */
export function take<T extends SceneNode>(kept: Kept, slot: string, type: T["type"], create: () => T): T {
    const old = claim(kept, slot);
    const node = isType<T>(old, type) ? old : create();
    if (old !== undefined && old !== node) old.remove();
    mark(node, slot, "slot");
    node.visible = true;
    return node;
}

/** Внутри экземпляра: менять состав и порядок его слоёв Figma не даёт. */
function insideInstance(node: BaseNode): boolean {
    for (let at: BaseNode | null = node; at !== null && at.type !== "PAGE"; at = at.parent) {
        if (at.type === "INSTANCE") return true;
    }
    return false;
}

/** Добавляет слой в корень последним, `first` — первым; в экземпляре и внутри него слои уже на месте. */
export function attach(root: Box, node: SceneNode, first = false): void {
    if (insideInstance(root)) return;
    if (first) root.insertChild(0, node);
    else root.appendChild(node);
}

/**
 * Кладёт корень последним ребёнком родителя. Figma-компонент, уже лежащий в родителе, не перекладывается: порядок
 * variant в Component Set не важен, а каждое перекладывание пересчитывает свойства всего набора.
 */
export function place(parent: BaseNode & ChildrenMixin, node: SceneNode): void {
    if (node.type === "COMPONENT" && node.parent === parent) return;
    parent.appendChild(node);
}

/** Сбрасывает фрейм тела: слои с местом возвращает, без места и повторы удаляет, Auto Layout снимает. */
export async function resetBody(frame: FrameNode | ComponentNode): Promise<Kept> {
    const kept: Kept = new Map();
    // Копия: удаление меняет список детей.
    for (const child of frame.children.slice()) {
        const slot = ref(child, "slot");
        if (slot !== "" && !kept.has(slot)) kept.set(slot, child);
        else child.remove();
    }
    await resetRoot(frame);
    frame.layoutMode = "NONE";
    return kept;
}

/** Удаляет оставшиеся слои: их нет в модели. */
export function removeLeftovers(kept: Kept): void {
    for (const leftover of kept.values()) leftover.remove();
}
