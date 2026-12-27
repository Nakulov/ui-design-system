// Роль типографики в Figma: текстовый стиль `typography/<роль>` и кегль роли
// (docs/project/figma/mapping.md, «Foundation-сущности», п. 9).
import { TYPOGRAPHY } from "../../ids.ts";
import type { Env } from "./tokens.ts";

const DEFAULT_FONT: FontName = { family: "Inter", style: "Regular" };

/** Шрифты, загруженные за отрисовку: Figma меняет текст только с загруженными шрифтами. */
export class Fonts {
    private readonly loaded = new Set<string>();

    /** Загружает шрифт, если он ещё не загружен. */
    async load(font: FontName): Promise<void> {
        const key = `${font.family}/${font.style}`;
        if (this.loaded.has(key)) return;
        await figma.loadFontAsync(font);
        this.loaded.add(key);
    }

    /** Шрифт по умолчанию и шрифты всех фрагментов слоя: нужны до любой правки текста. */
    async loadText(node: TextNode): Promise<void> {
        const fonts = node.characters.length > 0 ? node.getRangeAllFontNames(0, node.characters.length) : [];
        await Promise.all([DEFAULT_FONT, ...fonts].map((font) => this.load(font)));
    }
}

/** Текст слоя со стилем роли на весь слой; стиля нет — сообщение. Шрифты слоя загружены ({@link Fonts.loadText}). */
export async function setText(env: Env, fonts: Fonts, node: TextNode, characters: string, role: string) {
    const style = env.tokens.textStyle(role);
    if (style) await fonts.load(style.fontName);
    node.characters = characters;
    if (style) await node.setTextStyleIdAsync(style.id);
    else env.warn(`нет стиля typography/${role}`);
}

/** Стиль роли на диапазон символов слоя; стиля нет — сообщение. */
export async function setRangeRole(env: Env, fonts: Fonts, node: TextNode, range: [number, number], role: string) {
    const style = env.tokens.textStyle(role);
    if (!style) {
        env.warn(`нет стиля typography/${role}`);
        return;
    }
    await fonts.load(style.fontName);
    await node.setRangeTextStyleIdAsync(range[0], range[1], style.id);
}

/**
 * Размер символа — кегль роли: ширина и высота экземпляра привязаны к переменной `typography/<роль>/fontSize`
 * (docs/project/figma/render.md, «Текст с символами», п. 2).
 */
export function bindIconSize(env: Env, instance: InstanceNode, role: string): void {
    const size = env.tokens.textStyle(role)?.fontSize ?? instance.height;
    instance.resize(size, size);
    const variable = env.tokens.variable(TYPOGRAPHY, `${role}/fontSize`);
    if (!variable) {
        env.warn(`нет переменной typography/${role}/fontSize`);
        return;
    }
    instance.setBoundVariable("width", variable);
    instance.setBoundVariable("height", variable);
}
