// Выбор variant Figma-компонента по значениям модели (docs/project/figma/render.md, «Общие правила», п. 2).

/** Значения variant-свойств: имя свойства — значение. */
export type Values = Readonly<Record<string, string>>;

/** Variant подходит: каждое значение модели совпадает со значением его свойства. */
export function matches(properties: Values, values: Values): boolean {
    return Object.entries(values).every(([key, value]) => properties[key] === value);
}

/** Значения для сообщений: `content=text, state=default`. */
export function describe(values: Values): string {
    return Object.entries(values)
        .map(([key, value]) => `${key}=${value}`)
        .join(", ");
}

/** Состояния взаимодействия в статичном макете не показываются: у набора с осью `state` без значения — `default`. */
export function withDefaultState(values: Values, hasState: boolean): Values {
    return hasState && !("state" in values) ? { ...values, state: "default" } : values;
}
