// Порядок шагов раскладки: вложенные узлы раньше родителей (docs/project/figma/render.md, «Контейнер», п. 3).

/** Шаг с путём узла в модели, например `Container.children[0]/Image`. */
export type Nested = { readonly at: string };

/** Глубина узла: число компонентов в пути, разделённых `/`. */
function depth(at: string): number {
    return at.split("/").length;
}

/** Шаги от самых вложенных узлов к корню; шаги одной глубины — в порядке добавления. */
export function deepestFirst<T extends Nested>(steps: readonly T[]): T[] {
    const deepest = Math.max(0, ...steps.map((step) => depth(step.at)));
    const ordered: T[] = [];
    for (let level = deepest; level > 0; level -= 1) {
        ordered.push(...steps.filter((step) => depth(step.at) === level));
    }
    return ordered;
}
