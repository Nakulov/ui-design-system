// Отрисовка `Pressable`: рамка с полями базовой модели и дерево активного состояния
// (docs/project/figma/render.md, «Pressable»; docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
import { isRecord, type Base } from "../core/model.ts";
import type { ComponentRenderer } from "../drawing/component.ts";

/** Деревья состояний; `pressed` и `disabled` без своих деревьев дополнены копией `default` в `defaults.ts`. */
type PressableStates = { default: unknown; pressed: unknown; disabled: unknown };
/** Модель `Pressable` (contracts/components/pressable/Pressable.json). */
type PressableModel = Base & { states: PressableStates };

function isPressableModel(model: Base): model is PressableModel {
    return isRecord(model.states);
}

function pressableModel(model: Base): PressableModel {
    if (!isPressableModel(model)) throw new TypeError("модель Pressable без states");
    return model;
}

/**
 * `Pressable`: всегда тело — строка с деревом по центру (раскладка тела по умолчанию, п. 2). Рамку по активному
 * состоянию оформляет обход; корень дерева — место `state` при любом состоянии (п. 3).
 */
export const pressable: ComponentRenderer = {
    name: "Pressable",
    frame: true,

    async content(root, base, kept, ctx) {
        const model = pressableModel(base);
        const active = ctx.active(model);
        // Фокуса у Pressable нет: ось `state` пресета его не задаёт, а без неё он не выбирается.
        const state = active === "focused" ? "default" : active;
        await ctx.draw(model.states[state], root, kept, `${ctx.at}.states.${state}`, "state");
    },
};
