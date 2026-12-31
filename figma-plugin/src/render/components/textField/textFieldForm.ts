// Расчёты TextField без Figma API: способ отрисовки, variant, текст, подсказка, кнопка очистки, курсор
// (docs/project/figma/render.md, «Поле ввода»).
import { firstEntry, isRecord } from "../../core/model.ts";
import type { Active } from "../../core/shown.ts";
import type { Color } from "../../foundation/token.ts";
import type { SpanText, TextContent, TextPart } from "../text/textForm.ts";

/** Состояние поля в статичном макете: нажатия у поля нет. */
export type FieldState = "default" | "focused" | "disabled";
/** Когда видна кнопка очистки (contracts/components/textField/definitions/clearButton/ClearButtonVisibility.json). */
export type ClearVisibility = "always" | "whileEditing" | "whileNotEmpty";
/**
 * Символ кнопки очистки: имя и цвет `resource.icon`
 * (contracts/components/image/definitions/resource/ImageResource.json).
 */
export type ClearIcon = { name: string; color: Color };
/** Куски текстового слоя подсказки и имена символов, заменённых пробелом. */
export type PlaceholderForm = { parts: TextPart[]; replaced: string[] };
/** Высота строки стиля роли — как `TextStyle.lineHeight` Figma. */
export type RoleLine = { readonly unit: "PIXELS" | "PERCENT"; readonly value: number } | { readonly unit: "AUTO" };

/** Дерево кнопки — один `Image` с символом. */
type IconTree = { Image: { source: { resource: { icon: ClearIcon } } } };

const DEFAULT_FONT_SIZE = 16;
const AUTO_LINE = 1.2;
const PERCENT = 100;

/** Текст поля: `value.plain` (contracts/components/textField/definitions/TextFieldValue.json); нет — пусто. */
export function fieldText(value?: unknown): string {
    return isRecord(value) && typeof value.plain === "string" ? value.plain : "";
}

/** Поле заполнено: текст `value` не пуст — variant `filled`, кнопка очистки, текст или подсказка. */
export function fieldFilled(value?: unknown): boolean {
    return fieldText(value) !== "";
}

/** Variant экземпляра (п. 1): `filled` — по пустоте текста `value`, `state` — `disabled` при `enabled = false`. */
export function fieldValues(value: unknown, enabled?: boolean): Record<string, string> {
    return { filled: String(fieldFilled(value)), state: enabled === false ? "disabled" : "default" };
}

/** Состояние поля по активному состоянию модели: нажатие у поля — `default`. */
export function fieldState(active: Active): FieldState {
    return active === "pressed" ? "default" : active;
}

/** Показанный текст (п. 3): при `secure` — `•` на каждый код Unicode, как у суррогатной пары в тесте. */
export function shownText(text: string, secure: boolean): string {
    return secure ? "•".repeat(Array.from(text).length) : text;
}

function isIconTree(tree: unknown): tree is IconTree {
    const entry = firstEntry(tree);
    if (entry === undefined || entry[0] !== "Image" || !isRecord(entry[1])) return false;
    const { source } = entry[1];
    return isRecord(source) && isRecord(source.resource) && isRecord(source.resource.icon);
}

/**
 * Символ кнопки очистки, если все её состояния — одно дерево `default` с `Image`-символом, как в Figma-компоненте;
 * иначе `undefined`. Состояния без своего дерева `defaults.ts` дополнил копией `default`.
 */
export function clearIcon(states: Readonly<Record<string, unknown>>): ClearIcon | undefined {
    const tree = states.default;
    if (!isIconTree(tree)) return undefined;
    const same = JSON.stringify(tree);
    return Object.values(states).every((other) => JSON.stringify(other) === same)
        ? tree.Image.source.resource.icon
        : undefined;
}

/** Рисовать телом (п. 1): есть край или кнопка очистки — не одно дерево `default` с `Image`-символом. */
export function needsBody(model: Readonly<Record<string, unknown>>): boolean {
    if (model.leading !== undefined || model.trailing !== undefined) return true;
    const clear = model.clearButton;
    if (!isRecord(clear)) return false;
    const { button } = clear;
    return !isRecord(button) || !isRecord(button.states) || clearIcon(button.states) === undefined;
}

function withoutColor(text: SpanText): SpanText {
    const style: SpanText = { value: text.value };
    if (text.typography !== undefined) style.typography = text.typography;
    if (text.decoration !== undefined) style.decoration = text.decoration;
    return style;
}

/**
 * Куски подсказки (п. 3): символ, в том числе по краю, — пробел: подсказка в Figma-компоненте — один текстовый слой;
 * `colors = false` (`disabled`) — без цветов фрагментов.
 */
export function placeholderParts(content: TextContent, colors: boolean): PlaceholderForm {
    if ("plain" in content) return { parts: [{ value: content.plain }], replaced: [] };
    const parts: TextPart[] = [];
    const replaced: string[] = [];
    for (const span of content.rich.spans) {
        if ("icon" in span) {
            replaced.push(span.icon.name);
            parts.push({ value: " " });
        } else {
            parts.push({ value: span.text.value, style: colors ? span.text : withoutColor(span.text) });
        }
    }
    return { parts, replaced };
}

/** Кнопка очистки видна (п. 5): `whileEditing` — только в `focused`, `whileNotEmpty` — только с текстом. */
export function clearShown(visibility: ClearVisibility, state: FieldState, filled: boolean): boolean {
    if (visibility === "whileEditing") return state === "focused";
    if (visibility === "whileNotEmpty") return filled;
    return true;
}

/** `enabled` кнопки очистки (п. 5): `false`, если поле выключено или пусто. */
export function clearEnabled(state: FieldState, filled: boolean): boolean {
    return state !== "disabled" && filled;
}

/** Высота курсора — высота строки роли (п. 4); стиля нет — кегль по умолчанию. */
export function cursorHeight(line?: RoleLine, fontSize = DEFAULT_FONT_SIZE): number {
    if (line?.unit === "PIXELS") return line.value;
    if (line?.unit === "PERCENT") return (fontSize * line.value) / PERCENT;
    return fontSize * AUTO_LINE;
}
