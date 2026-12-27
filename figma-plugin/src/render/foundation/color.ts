// Цвет `ColorRole` в Figma: заливка с переменной роли (docs/project/figma/render.md, «Общие правила», п. 3).
import { COLOR, rgba } from "../../ids.ts";
import type { Color } from "./token.ts";
import type { Env } from "./tokens.ts";

/** Заливка цветом: роль — переменная роли, `custom` — цвет режима `light` без привязки. */
export function paint(env: Env, color: Color): SolidPaint {
    if (typeof color !== "string") {
        const { r, g, b, a } = rgba(color.custom.light);
        return { type: "SOLID", color: { r, g, b }, opacity: a };
    }
    const fallback: SolidPaint = { type: "SOLID", color: { r: 0.5, g: 0.5, b: 0.5 } };
    const variable = env.tokens.variable(COLOR, color);
    if (variable) return figma.variables.setBoundVariableForPaint(fallback, "color", variable);
    env.warn(`нет переменной color/${color}`);
    return fallback;
}

/** Слой, чьи заливки перепривязываются: не экземпляр и не фигура внутри булевой операции. */
function isRebound(node: SceneNode): boolean {
    return node.type !== "INSTANCE" && node.parent?.type !== "BOOLEAN_OPERATION";
}

/** Заливки слоя: у текста — по фрагментам. */
function fillsOf(node: SceneNode): readonly (readonly Paint[])[] {
    if (node.type === "TEXT") return node.getStyledTextSegments(["fills"]).map((segment) => segment.fills);
    if ("fills" in node && typeof node.fills !== "symbol") return [node.fills];
    return [];
}

function boundColor(item: Paint): string | undefined {
    return item.type === "SOLID" ? item.boundVariables?.color?.id : undefined;
}

/** Заливки со значением переменной для слоя `node`; без переменных цвета — `undefined`. */
function resolved(paints: readonly Paint[], node: SceneNode, variables: Map<string, Variable>): Paint[] | undefined {
    let changed = false;
    const result = paints.map((item): Paint => {
        const id = boundColor(item);
        const variable = id === undefined ? undefined : variables.get(id);
        if (variable === undefined) return item;
        const { value } = variable.resolveForConsumer(node);
        if (typeof value !== "object" || !("r" in value)) return item;
        changed = true;
        const solid: SolidPaint = {
            type: "SOLID",
            color: { r: value.r, g: value.g, b: value.b },
            opacity: "a" in value ? value.a : 1,
        };
        return figma.variables.setBoundVariableForPaint(solid, "color", variable);
    });
    return changed ? result : undefined;
}

function rebind(node: SceneNode, variables: Map<string, Variable>): void {
    if (node.type === "TEXT") {
        for (const segment of node.getStyledTextSegments(["fills"])) {
            const paints = resolved(segment.fills, node, variables);
            if (paints) node.setRangeFills(segment.start, segment.end, paints);
        }
        return;
    }
    if (!("fills" in node) || typeof node.fills === "symbol") return;
    const paints = resolved(node.fills, node, variables);
    if (paints) node.fills = paints;
}

/**
 * Заливки с переменными цвета получают значение переменной для своего слоя и привязываются заново: Figma Desktop не
 * пересчитывает значение у текстов и фигур, привязанных через API внутри фрейма с явным режимом коллекции, и рисует
 * заглушку (docs/project/figma/render.md, «Общие правила», п. 3).
 */
export async function resolvePaints(root: SceneNode): Promise<void> {
    const nodes = ("findAll" in root ? [root, ...root.findAll()] : [root]).filter((node) => isRebound(node));
    const ids = new Set<string>();
    for (const node of nodes) {
        for (const paints of fillsOf(node)) {
            for (const item of paints) {
                const id = boundColor(item);
                if (id !== undefined) ids.add(id);
            }
        }
    }
    const found = await Promise.all([...ids].map((id) => figma.variables.getVariableByIdAsync(id)));
    const variables = new Map<string, Variable>();
    for (const variable of found) if (variable) variables.set(variable.id, variable);
    for (const node of nodes) rebind(node, variables);
}
