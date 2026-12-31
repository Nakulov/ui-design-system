// Форма `Text` в Figma: текстовый слой или `text/icon` с символами по краям
// (docs/project/figma/render.md, «Текст с символами», п. 1).

/** Подчёркивание или зачёркивание (contracts/components/text/definitions/TextDecoration.json). */
export type Decoration = "underline" | "strikethrough";
/** Текстовый фрагмент (contracts/components/text/definitions/content/span/TextSpanText.json). */
export type SpanText = { value: string; typography?: string; color?: string; decoration?: Decoration };
/** Фрагмент-символ (contracts/components/text/definitions/content/span/TextSpanIcon.json). */
export type SpanIcon = { name: string; typography?: string; color?: string };
/** Фрагмент: текст или символ (contracts/components/text/definitions/content/span/TextSpan.json). */
export type TextSpan = { text: SpanText } | { icon: SpanIcon };
/** Содержимое `Text` (contracts/components/text/definitions/content/TextContent.json). */
export type TextContent = { plain: string } | { rich: { spans: TextSpan[] } };

/** Кусок текстового слоя: текст и стиль фрагмента; символ в середине — пробел без стиля. */
export type TextPart = { value: string; style?: SpanText };

/** Слои `Text`: `icon` — `text/icon`, символы по краям, куски текстового слоя и символы, заменённые пробелом. */
export type TextForm = {
    icon: boolean;
    leading?: SpanIcon;
    trailing?: SpanIcon;
    parts: TextPart[];
    replaced: SpanIcon[];
};

function iconOf(span: TextSpan | undefined): SpanIcon | undefined {
    return span !== undefined && "icon" in span ? span.icon : undefined;
}

/**
 * Форма по содержимому: символ первым и (или) последним — `text/icon`, крайние символы — слои символов; только символ —
 * `text/icon` с пустым текстом и символом до текста; без символов по краям — текстовый слой. Символ в середине — пробел.
 */
export function textForm(content: TextContent): TextForm {
    if ("plain" in content) return { icon: false, parts: [{ value: content.plain }], replaced: [] };
    const { spans } = content.rich;
    const leading = iconOf(spans[0]);
    const trailing = iconOf(spans.slice(1).pop());
    const middle = spans.slice(leading === undefined ? 0 : 1, trailing === undefined ? spans.length : -1);
    const parts: TextPart[] = [];
    const replaced: SpanIcon[] = [];
    for (const span of middle) {
        if ("icon" in span) {
            replaced.push(span.icon);
            parts.push({ value: " " });
        } else {
            parts.push({ value: span.text.value, style: span.text });
        }
    }
    return { icon: leading !== undefined || trailing !== undefined, leading, trailing, parts, replaced };
}
