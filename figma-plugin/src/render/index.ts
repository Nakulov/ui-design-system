// Отрисовка модели слоями Figma (docs/project/figma/render.md): реестр отрисовщиков компонентов и вход для страниц.
import type { Report } from "../report.ts";
import { badge } from "./components/badge/badge.ts";
import { container } from "./components/container/container.ts";
import { image } from "./components/image/image.ts";
import { pressable } from "./components/pressable/pressable.ts";
import { scrollList } from "./components/scrollList/scrollList.ts";
import { text } from "./components/text/text.ts";
import { textField } from "./components/textField/textField.ts";
import type { ComponentRenderer } from "./drawing/component.ts";
import { LibraryTokens } from "./drawing/library.ts";
import { Renderer as DrawingRenderer } from "./drawing/renderer.ts";

/** Отрисовщики компонентов: компонент без строки плагин не рисует и сообщает об этом. */
const REGISTRY: readonly ComponentRenderer[] = [text, image, badge, pressable, container, textField, scrollList];

/** Компоненты, которые плагин умеет рисовать; остальные пропускаются с сообщением — и в модели, и на странице Components. */
export const RENDERED: readonly string[] = REGISTRY.map((renderer) => renderer.name);

/**
 * Text-свойство Figma слоя `text` по имени компонента (`ComponentRenderer.textProperty`); компонента нет — слой не
 * привязан.
 */
export const TEXT_PROPERTY: ReadonlyMap<string, string> = new Map(
    REGISTRY.flatMap((renderer): [string, string][] =>
        renderer.textProperty === undefined ? [] : [[renderer.name, renderer.textProperty]],
    ),
);

/** Величины foundation и Figma-компоненты библиотеки на прогон. */
export { LibraryTokens as Tokens };

/** Отрисовка одной модели со страницы с реестром плагина; параметры — как у `drawing/renderer.ts`. */
export class Renderer extends DrawingRenderer {
    constructor(tokens: LibraryTokens, report: Report, label: string, library = false, instances = !library) {
        super(REGISTRY, tokens, report, label, library, instances);
    }
}
