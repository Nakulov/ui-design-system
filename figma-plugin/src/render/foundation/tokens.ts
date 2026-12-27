// Переменные, стили и символы foundation в файле (docs/project/figma/mapping.md, «Foundation-сущности»).
import type { Bundle, Id } from "../../bundle.ts";
import { COLOR, ELEVATION, ICON, TYPOGRAPHY, ref } from "../../ids.ts";
import type { Token } from "./token.ts";

/** Канал сообщений отрисовки: текст без пути, путь добавляет обход. */
export type Warn = (message: string) => void;

type Tagged = { getSharedPluginData(namespace: string, key: string): string };

/** Объекты по идентификатору плагина (docs/project/figma/update.md, «Идентификация объектов»); без него — пропускаются. */
export function byRef<T extends Tagged>(items: readonly T[]): Map<Id, T> {
    return new Map(items.filter((item) => ref(item) !== "").map((item) => [ref(item), item]));
}

/** Текст ошибки для сообщения. */
export function errorText(error: unknown): string {
    return error instanceof Error ? error.message : String(error);
}

/** Найденное в файле: переменные, стили и компоненты символов по идентификатору. */
export type Found = {
    bundle: Bundle;
    variables: Map<Id, Variable>;
    textStyles: Map<Id, TextStyle>;
    effectStyles: Map<Id, EffectStyle>;
    icons: Map<Id, ComponentNode>;
};

/** Величины foundation, построенные плагином, на один прогон. */
export class Tokens {
    private readonly found: Found;

    protected constructor(found: Found) {
        this.found = found;
    }

    /** Переменные, стили и символы файла; если foundation не построен — ошибка. */
    protected static async read(bundle: Bundle): Promise<Found> {
        const variables = byRef(await figma.variables.getLocalVariablesAsync());
        if (![...variables.keys()].some((id) => id.startsWith(`${COLOR}#`))) {
            throw new Error("В файле нет переменных foundation: сначала постройте foundation");
        }
        await figma.loadAllPagesAsync();
        const iconPage = figma.root.children.find((page) => ref(page) === ICON);
        return {
            bundle,
            variables,
            textStyles: byRef(await figma.getLocalTextStylesAsync()),
            effectStyles: byRef(await figma.getLocalEffectStylesAsync()),
            icons: byRef(iconPage?.findAllWithCriteria({ types: ["COMPONENT"] }) ?? []),
        };
    }

    /** Набор, из которого рисуется прогон. */
    get bundle(): Bundle {
        return this.found.bundle;
    }

    /** Переменная варианта: `<контракт>#<вариант>`. */
    variable(contract: Id, name: string): Variable | undefined {
        return this.found.variables.get(`${contract}#${name}`);
    }

    /** Текстовый стиль роли типографики. */
    textStyle(role: string): TextStyle | undefined {
        return this.found.textStyles.get(`${TYPOGRAPHY}#${role}`);
    }

    /** Стиль эффекта уровня тени. */
    effectStyle(level: string): EffectStyle | undefined {
        return this.found.effectStyles.get(`${ELEVATION}#${level}`);
    }

    /** Компонент символа `icon/<имя>`. */
    icon(name: string): ComponentNode | undefined {
        return this.found.icons.get(`${ICON}#${name}`);
    }

    /** Число величины: вариант шкалы — из первого режима темы, `custom` — его значение; нет величины — ошибка. */
    number(contract: Id, token: Token): number {
        if (typeof token !== "string") return token.custom.value;
        const value = this.found.bundle.values[contract].modes[0].values[token];
        if (typeof value !== "number") throw new TypeError(`нет величины ${contract}#${token}`);
        return value;
    }
}

/** Величины и канал сообщений: всё, что нужно применению foundation-сущности к слою. */
export type Env = { readonly tokens: Tokens; readonly warn: Warn };
