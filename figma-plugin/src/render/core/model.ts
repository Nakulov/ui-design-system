// Базовая модель компонента (contracts/core): типы полей и чтение записи компонента.
import type { Color, Shadow, Token } from "../foundation/token.ts";

/** Размер по оси: по содержимому, растянут или величина `Size`. */
export type Sizing = "hug" | "fill" | { fixed: Token };
/** Размер по оси с пределами `Size` (contracts/core/layout/definitions/dimension/LayoutDimension.json). */
export type Dimension = { sizing: Sizing; min?: Token; max?: Token };
/**
 * Смещение от края или центра величиной `Spacing`
 * (contracts/core/layout/definitions/position/pinned/LayoutPinOffset.json).
 */
export type PinOffset = { offset: Token };
/**
 * Закрепление по горизонтали
 * (contracts/core/layout/definitions/position/pinned/horizontal/LayoutPinHorizontal.json).
 */
export type PinHorizontal =
    | { start: PinOffset }
    | { end: PinOffset }
    | { center: PinOffset }
    | { stretch: { start: Token; end: Token } };
/** Закрепление по вертикали (contracts/core/layout/definitions/position/pinned/vertical/LayoutPinVertical.json). */
export type PinVertical =
    | { top: PinOffset }
    | { bottom: PinOffset }
    | { center: PinOffset }
    | { stretch: { top: Token; bottom: Token } };
/** Закреплённое положение по краям родителя (contracts/core/layout/definitions/position/pinned/LayoutPinned.json). */
export type Pinned = { horizontal: PinHorizontal; vertical: PinVertical; relativeTo: "edge" | "content" };
/** Размеры и положение (contracts/core/layout/Layout.json). */
export type Layout = { width: Dimension; height: Dimension; position: "flow" | { pinned: Pinned } };
/** Отступы содержимого (contracts/core/padding/Padding.json). */
export type Padding =
    | { all: Token }
    | { symmetric: { horizontal: Token; vertical: Token } }
    | { sides: { start: Token; top: Token; end: Token; bottom: Token } };
/** Заливка цветом (contracts/core/appearance/definitions/plain/AppearanceFill.json). */
export type Fill = { solid: Color };
/** Оформление одного состояния (contracts/core/appearance/definitions/plain/AppearancePlain.json). */
export type Plain = {
    background?: Fill;
    shadow?: Shadow;
    cornerRadius?: Token;
    stroke?: { width: Token; color: Color };
    overlay?: Fill;
    clip: boolean;
};
/** Оформление элемента управления по состояниям (contracts/core/appearance/definitions/AppearanceControl.json). */
export type Control = { default: Plain; pressed: Plain; disabled: Plain };
/** Оформление: вариант по поведению компонента (contracts/core/appearance/Appearance.json). */
export type Appearance =
    | { plain: Plain }
    | { control: Control }
    | { selectable: { unselected: Control; selected: Control } }
    | { focusable: { default: Plain; focused: Plain; disabled: Plain } };
/** Угол носителя у индикатора (contracts/core/component/definitions/indicator/ComponentIndicatorAnchor.json). */
export type Anchor = "topStart" | "topEnd" | "bottomStart" | "bottomEnd";
/**
 * Индикатор: запись компонента у угла носителя
 * (contracts/core/component/definitions/indicator/ComponentIndicator.json).
 */
export type Indicator = { anchor: Anchor; content: unknown; gap?: Token };
/** Поля базовой модели и поля компонента. */
export type Base = {
    id?: string;
    layout: Layout;
    padding: Padding;
    appearance: Appearance;
    indicators?: Indicator[];
    selected?: boolean;
    enabled?: boolean;
    [field: string]: unknown;
};

/** Объект JSON. */
export function isRecord(value: unknown): value is Record<string, unknown> {
    return typeof value === "object" && value !== null && !Array.isArray(value);
}

/** Запись компонента — объект с одним ключом, именем компонента (docs/project/contracts/format.md, «Запись значений»). */
export function firstEntry(value: unknown): [string, unknown] | undefined {
    return isRecord(value) ? Object.entries(value)[0] : undefined;
}

/**
 * Модель с полями базовой модели. Модель проверена `tools/validate.py` и дополнена значениями по умолчанию
 * (`defaults.ts`), поэтому проверяется только наличие полей базовой модели.
 */
export function isBase(value: unknown): value is Base {
    return isRecord(value) && isRecord(value.layout) && isRecord(value.padding) && isRecord(value.appearance);
}
