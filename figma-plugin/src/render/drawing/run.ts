// Состояние одной отрисовки: настройки, реестр, отложенные шаги, сообщения.
import type { Id } from "../../bundle.ts";
import type { Report } from "../../report.ts";
import type { LayoutEnv } from "../core/layout.ts";
import type { Base, Layout } from "../core/model.ts";
import { activeState, type Active } from "../core/shown.ts";
import { errorText } from "../foundation/tokens.ts";
import { Fonts } from "../foundation/typography.ts";
import type { ComponentRenderer, Kept } from "./component.ts";
import type { LibraryTokens } from "./library.ts";
import { deepestFirst } from "./nesting.ts";

/** Место узла в обходе: родитель, прежние слои родителя, путь для сообщений и место в модели. */
export type Spot = {
    readonly parent: BaseNode & ChildrenMixin;
    readonly kept: Kept;
    readonly path: string;
    readonly slot: string;
};

/** Узел компонента из реестра: отрисовщик, модель, контракт и место. */
export type Drawn = {
    readonly renderer: ComponentRenderer;
    readonly model: Base;
    /** Размеры на месте в родителе (`ComponentRenderer.layout`); у корня — `layout` модели. */
    readonly layout: Layout;
    readonly contract: Id;
    /** Место слоя: `id` модели или место в родителе. */
    readonly key: string;
    /** Прежний слой с тем же местом. */
    readonly old: SceneNode | undefined;
    /** Путь узла для сообщений: путь родителя и имя компонента. */
    readonly at: string;
    readonly spot: Spot;
};

/** Настройки отрисовки со страницы (`Renderer`). */
export type Settings = { readonly label: string; readonly library: boolean; readonly instances: boolean };

/** Одна отрисовка модели: создаётся на каждый вызов `Renderer`. */
export class Run {
    readonly tokens: LibraryTokens;
    readonly fonts = new Fonts();
    readonly registry: ReadonlyMap<string, ComponentRenderer>;
    readonly library: boolean;
    private instancesOn: boolean;
    private readonly report: Report;
    private readonly label: string;
    private readonly placements: { at: string; step: () => void }[] = [];
    private readonly arrangements: { at: string; step: () => void }[] = [];
    private root: { model: Base; state: string } | undefined;

    constructor(registry: readonly ComponentRenderer[], tokens: LibraryTokens, report: Report, settings: Settings) {
        this.registry = new Map(registry.map((renderer) => [renderer.name, renderer]));
        this.tokens = tokens;
        this.report = report;
        this.label = settings.label;
        this.library = settings.library;
        this.instancesOn = settings.instances;
    }

    /** Вложенные компоненты рисуются экземплярами. */
    get instances(): boolean {
        return this.instancesOn;
    }

    /** Сообщение в отчёт: `<страница> › <путь>: <текст>`. */
    warn(at: string, message: string): void {
        this.report.warn(`${this.label} › ${at}: ${message}`);
    }

    /** Окружение `core/` для узла с путём `at`; отложенный шаг помнит путь для сообщения о сбое. */
    env(at: string): LayoutEnv {
        return {
            tokens: this.tokens,
            warn: (message) => {
                this.warn(at, message);
            },
            defer: (step) => {
                this.placements.push({ at, step });
            },
        };
    }

    /** Корень варианта пресета с осью `state` (docs/project/figma/presets.md, «Ось `state`»): модель и значение оси. */
    setRoot(model: Base, state: string): void {
        this.root = { model, state };
    }

    /** Активное состояние: ось `state` у корня варианта, иначе по `enabled`. */
    active(model: Base): Active {
        return activeState(model.enabled, this.root?.model === model ? this.root.state : undefined);
    }

    /** Вложенные компоненты внутри `step` рисуются экземплярами; после — как было. */
    async withInstances<T>(step: () => Promise<T>): Promise<T> {
        const saved = this.instancesOn;
        this.instancesOn = true;
        try {
            return await step();
        } finally {
            this.instancesOn = saved;
        }
    }

    /** Шаг раскладки узла с путём `at`: после обхода, до отложенных шагов; вложенные узлы — раньше родителей. */
    arrange(at: string, step: () => void): void {
        this.arrangements.push({ at, step });
    }

    /**
     * Выполняет шаги раскладки от вложенных узлов к родителям, затем отложенные шаги в порядке добавления; сбой шага —
     * сообщение, остальные шаги выполняются.
     */
    place(): void {
        for (const { at, step } of [...deepestFirst(this.arrangements), ...this.placements]) {
            try {
                step();
            } catch (error) {
                this.warn(at, `не размещён: ${errorText(error)}`);
            }
        }
    }
}
