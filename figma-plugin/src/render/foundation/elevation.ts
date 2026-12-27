// Тень `Elevation` в Figma: стиль эффекта уровня или тень `custom` (docs/project/figma/render.md, «Общие правила», п. 3).
import { COLOR, rgba } from "../../ids.ts";
import type { Shadow } from "./token.ts";
import type { Env } from "./tokens.ts";

/** Цвет тени `custom` с ролью — переменная роли; переменной нет — чёрный и сообщение. */
function roleColor(env: Env, effect: DropShadowEffect, role: string): Effect {
    const variable = env.tokens.variable(COLOR, role);
    if (variable) return figma.variables.setBoundVariableForEffect(effect, "color", variable);
    env.warn(`нет переменной color/${role}`);
    return effect;
}

/** Тень слоя: уровень — стиль эффекта `elevation/<уровень>`, `custom` — Drop shadow по параметрам. */
export async function applyShadow(env: Env, node: BlendMixin, shadow: Shadow): Promise<void> {
    if (typeof shadow === "string") {
        const style = env.tokens.effectStyle(shadow);
        if (style) await node.setEffectStyleIdAsync(style.id);
        else env.warn(`нет стиля elevation/${shadow}`);
        return;
    }
    const { value } = shadow.custom;
    const effect: DropShadowEffect = {
        type: "DROP_SHADOW",
        visible: true,
        blendMode: "NORMAL",
        showShadowBehindNode: false,
        color: typeof value.color === "string" ? { r: 0, g: 0, b: 0, a: 1 } : rgba(value.color.custom.light),
        offset: { x: value.offsetX, y: value.offsetY },
        radius: value.blur,
        spread: value.spread ?? 0,
    };
    node.effects = [typeof value.color === "string" ? roleColor(env, effect, value.color) : effect];
}
