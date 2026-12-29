// Дополнение моделей набора значениями по умолчанию из контрактов (docs/project/figma/render.md, «Общие правила»).
import type { Bundle, Contract, Element, Id, Preset, Sample } from "./bundle";

/** Тип значения: свойство, элемент массива (`items`) или элемент `oneOf` (docs/project/contracts/format.md, «Свойства»). */
type TypeRef = { type?: string; $ref?: Id; items?: TypeRef };
/** Свойство объекта (docs/project/contracts/format.md, «Свойства»). */
type Property = TypeRef & { name: string; required: boolean; default?: unknown; defaultsTo?: string };
/** Элемент `oneOf` (docs/project/contracts/format.md, «Композиция типов»). */
type Variant = TypeRef & { name?: string; inline?: boolean };
type Json = Record<string, unknown>;

/**
 * Набор, в моделях которого — образцах, демо-экранах, вариантах пресетов и элементах документации — отсутствующие поля
 * взяли `default` и `defaultsTo` своих контрактов, поля базовой модели — `default` из `overrides` компонента
 * (docs/project/contracts/format.md, «Свойства» и «Компоненты и базовая модель»). Исходный набор не меняется.
 */
export function withDefaults(bundle: Bundle): Bundle {
    const filler = new Filler(bundle.contracts);
    // oxlint-disable-next-line unicorn/consistent-function-scoping -- бейзлайн
    const each = <T>(items: Record<string, T>, fill: (item: T) => T): Record<string, T> =>
        Object.fromEntries(Object.entries(items).map(([key, item]) => [key, fill(item)]));
    return {
        ...bundle,
        samples: each(bundle.samples, (sample: Sample) => ({ ...sample, model: filler.entry(sample.model) })),
        screens: each(bundle.screens, (model) => filler.entry(model)),
        presets: each(bundle.presets, (preset: Preset) => ({
            ...preset,
            variants: preset.variants.map((item) => ({ ...item, model: filler.entry(item.model) })),
        })),
        documentation: each(bundle.documentation, (element: Element) => ({
            holes: each(element.holes, (hole) => ({ ...hole, sample: filler.entry(hole.sample) })),
            model: filler.entry(element.model),
        })),
    };
}

/**
 * Дополняет значения по контрактам набора. Незнакомое — обёртка без контракта (в том числе `preset`), чужой вариант,
 * значение не того вида — остаётся как есть; обязательное поле без значения по умолчанию не трогается: его ловит
 * `validate.py`.
 */
class Filler {
    /** Компоненты — реализации базовой модели — по имени: имя — ключ обёртки в модели. */
    private readonly components: Map<string, Contract>;
    private readonly contracts: Record<Id, Contract>;

    constructor(contracts: Record<Id, Contract>) {
        this.contracts = contracts;
        this.components = new Map(
            // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
            Object.values(contracts)
                .filter((contract) => contract.extends)
                .map((contract) => [contract.name, contract]),
        );
    }

    /** Обёртка компонента `{ "<Имя>": { … } }` (docs/project/contracts/format.md, «Запись значений»). */
    entry(value: unknown): unknown {
        if (!isObject(value)) return value;
        const keys = Object.keys(value);
        const contract = keys.length === 1 ? this.components.get(keys[0]) : undefined;
        return contract ? { [keys[0]]: this.component(value[keys[0]], contract) } : value;
    }

    /** Модель компонента без обёртки: поля базовой модели с `default` из `overrides`, затем собственные свойства. */
    private component(value: unknown, contract: Contract): unknown {
        // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
        const base = contract.extends ? this.contracts[contract.extends] : undefined;
        const overrides = new Map((contract.overrides ?? []).map((item) => [item.name, item]));
        // oxlint-disable-next-line oxc/no-map-spread, typescript/no-unsafe-type-assertion -- бейзлайн
        const inherited = ((base?.properties as Property[] | undefined) ?? []).map((prop) => {
            const override = overrides.get(prop.name);
            return override && "default" in override ? { ...prop, default: override.default } : prop;
        });
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        return this.object(value, [...inherited, ...((contract.properties as Property[] | undefined) ?? [])]);
    }

    /** Объект: отсутствующее свойство берёт копию `default`, затем `defaultsTo` — копию соседа; значения дополняются вглубь. */
    private object(value: unknown, properties: Property[]): unknown {
        if (!isObject(value)) return value;
        const result: Json = { ...value };
        for (const prop of properties) {
            if (prop.name in result) result[prop.name] = this.value(result[prop.name], prop);
            else if ("default" in prop) result[prop.name] = this.value(copy(prop.default), prop);
        }
        for (const prop of properties) {
            if (!(prop.name in result) && prop.defaultsTo !== undefined && prop.defaultsTo in result) {
                result[prop.name] = copy(result[prop.defaultsTo]);
            }
        }
        return result;
    }

    /** Значение по типу: массив — по `items`, ссылка — по виду контракта; примитив и перечисление — как есть. */
    private value(value: unknown, type: TypeRef): unknown {
        const items = type.items;
        if (type.type === "array")
            return Array.isArray(value) && items ? value.map((item) => this.value(item, items)) : value;
        // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
        const contract = type.$ref ? this.contracts[type.$ref] : undefined;
        if (!contract) return value;
        if (contract.type === "base") return this.entry(value);
        if (contract.type === "object") {
            // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
            return contract.extends
                ? this.component(value, contract)
                : // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
                  this.object(value, (contract.properties as Property[] | undefined) ?? []);
        }
        if (contract.type === "oneOf") return this.variant(value, contract);
        return value;
    }

    /** Вариант `oneOf`: строка — вариант без данных; объект с одним ключом — данные по типу элемента (docs/project/contracts/format.md, «Композиция типов»). */
    private variant(value: unknown, contract: Contract): unknown {
        if (!isObject(value) || Object.keys(value).length !== 1) return value;
        const [name, inner] = Object.entries(value)[0];
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        const item = ((contract.oneOf as Variant[] | undefined) ?? []).find(
            (element) =>
                // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
                !element.inline &&
                // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
                (element.name ?? (element.$ref ? this.contracts[element.$ref]?.name : undefined)) === name,
        );
        return item ? { [name]: this.value(inner, item) } : value;
    }
}

function isObject(value: unknown): value is Json {
    return typeof value === "object" && value !== null && !Array.isArray(value);
}

/** Копия значения JSON: подставленное значение не делит объекты с контрактом и соседним свойством. */
function copy<T>(value: T): T {
    // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
    return JSON.parse(JSON.stringify(value)) as T;
}
