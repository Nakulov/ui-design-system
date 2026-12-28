// Figma-компоненты библиотеки на прогон: страницы `Components` и `Presets`
// (docs/project/figma/update.md, «Идентификация объектов»; docs/project/figma/presets.md, «Сборка плагином»).
import type { Bundle, Id } from "../../bundle.ts";
import { ref } from "../../ids.ts";
import { byRef, type Found, Tokens } from "../foundation/tokens.ts";

/** Метки `role` страниц с Figma-компонентами библиотеки. */
const LIBRARY_PAGES: ReadonlySet<string> = new Set(["components", "presets"]);

/** Figma-компонент или Component Set библиотеки. */
export type LibraryNode = ComponentNode | ComponentSetNode;

/** Величины foundation и Figma-компоненты библиотеки, построенные плагином, на один прогон. */
export class LibraryTokens extends Tokens {
    /** Figma-компоненты, о которых уже сообщили за прогон, что их нет. */
    readonly missing = new Set<Id>();
    private readonly components: Map<Id, LibraryNode>;

    private constructor(found: Found, components: Map<Id, LibraryNode>) {
        super(found);
        this.components = components;
    }

    /** Величины и Figma-компоненты из файла; если foundation не построен — ошибка. */
    static async load(bundle: Bundle): Promise<LibraryTokens> {
        const found = await super.read(bundle);
        // Пресеты — тоже Figma-компоненты библиотеки: вложенные пресеты и значения swap (docs/project/figma/presets.md).
        const pages = figma.root.children.filter((page) => LIBRARY_PAGES.has(ref(page, "role")));
        const nodes = pages
            .flatMap((page) => page.children)
            .filter((n): n is LibraryNode => n.type === "COMPONENT" || n.type === "COMPONENT_SET");
        return new LibraryTokens(found, byRef(nodes));
    }

    /** Figma-компонент по идентификатору; удалённый вручную не учитывается. */
    library(id: Id): LibraryNode | undefined {
        const node = this.components.get(id);
        return node !== undefined && !node.removed ? node : undefined;
    }

    /**
     * Компонент рисуется фреймом, всегда телом: Figma-компонента у него нет
     * (docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»; список — `bundle.frames`).
     */
    frame(id: Id): boolean {
        return this.bundle.frames.includes(id);
    }

    /** Figma-компонент, построенный в этом прогоне: следующие компоненты и пресеты рисуют его экземплярами. */
    register(id: Id, node: LibraryNode): void {
        this.components.set(id, node);
    }

    /** Идентификатор публичного контракта компонента по имени. */
    component(name: string): Id | undefined {
        const { contracts } = this.bundle;
        return Object.keys(contracts).find((id) => id.startsWith("components/") && contracts[id].name === name);
    }
}
