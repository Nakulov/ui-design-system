// Запись величин foundation-сущностей в модели (docs/project/contracts/format.md, «Запись значений»).

/** Величина шкалы: вариант или вариант со свойствами `custom`. */
export type Token = string | { custom: { value: number } };

/**
 * Цвет: роль или пара цветов режимов `custom`
 * (contracts/foundation/colorRole/docs/README.md, «Светлый и тёмный режим»).
 */
export type Color = string | { custom: { light: string; dark: string } };

/** Параметры тени `custom` (contracts/foundation/elevation/docs/README.md). */
export type ElevationStyle = { offsetX: number; offsetY: number; blur: number; spread?: number; color: Color };

/** Тень: уровень `Elevation` или `custom`. */
export type Shadow = string | { custom: { value: ElevationStyle } };
