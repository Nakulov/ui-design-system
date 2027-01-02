// Интерфейс отрисовщика компонента и контекст, который ему даёт обход (docs/project/architecture/figma-plugin.md).
import type { Id } from "../../bundle.ts";
import type { Box, LayoutEnv } from "../core/layout.ts";
import type { Base, Layout } from "../core/model.ts";
import type { Active } from "../core/shown.ts";
import type { Fonts } from "../foundation/typography.ts";
import type { LibraryTokens } from "./library.ts";

/** Дочерние слои по месту в модели (`slot`, docs/project/figma/update.md, «Места слоёв»). */
export type Kept = Map<string, SceneNode>;

/** Figma-компонент библиотеки и значения его variant-свойств; `label` — имя в сообщениях, без него — имя контракта. */
export type Target = { id: Id; values: Record<string, string>; label?: string };

/** Что отрисовщик получает от обхода; `tokens`, `warn`, `defer` — те же, что нужны `core/`. */
export type RenderContext = LayoutEnv & {
    readonly tokens: LibraryTokens;
    readonly fonts: Fonts;
    /** Тело Figma-компонента библиотеки: картинки по адресу не загружаются (docs/project/figma/mapping.md, п. 12). */
    readonly library: boolean;
    /** Корень — экземпляр: слои уже на месте, состав и порядок не меняются, лишние скрываются. */
    readonly instance: boolean;
    /** Путь узла в модели для сообщений. */
    readonly at: string;
    /** Рисует вложенную запись компонента в `parent`; место — `slot`, путь для сообщений — `path`. */
    draw(entry: unknown, parent: Box, kept: Kept, path: string, slot: string): Promise<Box | undefined>;
    /** Слой с местом `slot`: прежний того же вида или новый. */
    take<T extends SceneNode>(kept: Kept, slot: string, type: T["type"], create: () => T): T;
    /** Добавляет слой в корень; в экземпляре и внутри него — не трогает: слои уже на месте. */
    attach(root: Box, node: SceneNode, first?: boolean): void;
    /** Вложенные компоненты внутри `step` рисуются экземплярами. */
    withInstances<T>(step: () => Promise<T>): Promise<T>;
    /**
     * Прежние слои с местом во вложенном фрейме отрисовщика (`field`, `clearButton`): в теле фрейм сброшен — слои без
     * места удалены, Auto Layout снят; в экземпляре — слои как есть.
     */
    layers(frame: FrameNode): Promise<Kept>;
    /** Слои, которых нет в модели: в теле удаляются, в экземпляре скрываются — менять его состав Figma не даёт. */
    drop(kept: Kept): void;
    /** Шаг раскладки корня: после обхода, до отложенных шагов `defer`; шаги вложенных узлов — раньше родителей. */
    arrange(step: () => void): void;
    /** Активное состояние модели (docs/project/figma/render.md, «Pressable», п. 1). */
    active(model: Base): Active;
};

/** Отрисовщик компонента — строка реестра `render/index.ts`. */
export type ComponentRenderer = {
    /** Имя компонента — ключ записи модели. */
    readonly name: string;
    /**
     * Text-свойство Figma у слоя с местом `text` (docs/project/figma/mapping.md, «Правила отображения», п. 11); без
     * него слой не привязан, а страница Components предупреждает в отчёте.
     */
    readonly textProperty?: string;
    /** Размеры вложенного узла на месте в родителе, если они зависят от содержимого; без неё — `layout` модели. */
    layout?(model: Base): Layout;
    /**
     * Раскладка корня тела до полей базовой модели; без неё — строка с содержимым по центру. Исключение оставляет тело
     * недорисованным с сообщением.
     */
    setup?(frame: FrameNode | ComponentNode, model: Base, ctx: RenderContext): void;
    /** Figma-компонент и значения variant для модели; без неё — Figma-компонент контракта без variant. */
    variant?(model: Base, contract: Id): Target;
    /** Модель требует того, чего в Figma-компоненте нет: `true` — тело без сообщения; без неё — экземпляр. */
    refuseInstance?(model: Base, ctx: RenderContext): boolean;
    /** Содержимое корня — общее для тела и экземпляра. Исключение оставляет тело недорисованным с сообщением. */
    content(root: Box, model: Base, kept: Kept, ctx: RenderContext): Promise<void>;
};
