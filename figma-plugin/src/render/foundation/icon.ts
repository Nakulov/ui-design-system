// Символ `Icon` в Figma: экземпляр компонента `icon/<имя>` с заливкой вектора ролью
// (docs/project/figma/mapping.md, «Foundation-сущности», п. 12; «Правила отображения», п. 12).
import { paint } from "./color.ts";
import type { Color } from "./token.ts";
import type { Env } from "./tokens.ts";

/** Компонент символа; нет — сообщение. */
export function iconComponent(env: Env, name: string): ComponentNode | undefined {
    const component = env.tokens.icon(name);
    if (!component) env.warn(`нет символа icon/${name}`);
    return component;
}

/** Экземпляр показывает символ `component` в собственном размере, заливка вектора — цвет `color`. */
export async function setIcon(env: Env, instance: InstanceNode, component: ComponentNode, color: Color): Promise<void> {
    const main = await instance.getMainComponentAsync();
    if (main?.id !== component.id) instance.swapComponent(component);
    instance.resize(component.width, component.height);
    const vector = instance.findOne((n) => n.name === "vector");
    if (vector && "fills" in vector) vector.fills = [paint(env, color)];
}
