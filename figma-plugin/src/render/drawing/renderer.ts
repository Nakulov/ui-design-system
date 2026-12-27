// Отрисовка одной модели со страницы плагина (docs/project/figma/render.md).
import type { Report } from "../../report.ts";
import type { Box } from "../core/layout.ts";
import { firstEntry, isBase } from "../core/model.ts";
import { resolvePaints } from "../foundation/color.ts";
import type { ComponentRenderer, Kept } from "./component.ts";
import type { LibraryTokens } from "./library.ts";
import { drawNode } from "./node.ts";
import { Run } from "./run.ts";

/**
 * Отрисовка одной модели. Слои строятся сразу; координаты `pinned` и слой наложения требуют готовых размеров и
 * выполняются после обхода. Каждый слой помечен местом в модели: повторная отрисовка обновляет его, а не пересоздаёт —
 * правки в экземплярах Figma-компонентов привязаны к слоям (docs/project/figma/update.md, «Места слоёв»).
 */
export class Renderer {
    private readonly run: Run;

    /**
     * `registry` — отрисовщики компонентов; `label` — начало сообщений.
     * `library` — тело Figma-компонента библиотеки: картинки по адресу не загружаются
     *   (docs/project/figma/mapping.md, «Правила отображения»); у пресета загружаются
     *   (docs/project/figma/presets.md, «Правила пресета»).
     * `instances` — вложенные компоненты рисуются экземплярами; у образца библиотеки — нет, у пресета — да
     *   (docs/project/figma/presets.md, «Правила пресета», «Тело читаемо»). Корень, который рисуется в сам
     *   Figma-компонент, всегда тело.
     */
    constructor(
        registry: readonly ComponentRenderer[],
        tokens: LibraryTokens,
        report: Report,
        label: string,
        library = false,
        instances = !library,
    ) {
        this.run = new Run(registry, tokens, report, { label, library, instances });
    }

    /**
     * Рисует модель последним ребёнком `parent`. Корень из `reuse` с местом `slot` (или `id` модели) обновляется на
     * месте; у образца библиотеки это сам Figma-компонент. `state` — значение оси `state` варианта пресета или variant:
     * корень рисуется в этом состоянии (docs/project/figma/render.md, «Pressable»).
     */
    async draw(
        entry: unknown,
        parent: BaseNode & ChildrenMixin,
        reuse: Kept,
        slot = "root",
        state?: string,
    ): Promise<Box | undefined> {
        const root = firstEntry(entry)?.[1];
        if (state !== undefined && isBase(root)) this.run.setRoot(root, state);
        const node = await drawNode(entry, { parent, kept: reuse, path: "", slot }, this.run);
        this.run.place();
        if (node) await resolvePaints(node);
        return node;
    }
}
