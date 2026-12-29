// Набор данных плагина: типы и проверка совместимости (docs/project/architecture/bundle.md).

import { bundleFormat } from "../../spec-versions.json";

/** Версия bundleFormat, с которой собран плагин (bundle.md, «Совместимость»). */
export const SUPPORTED_FORMAT = bundleFormat;

/** Адрес набора на GitHub Pages по умолчанию (bundle.md, «Доставка»). */
export const DEFAULT_URL = "https://nakulov.github.io/ui-design-system/bundle.json";

/** Откуда открыт набор: с GitHub или из файла (bundle.md, «Доставка»). */
export type Origin = "github" | "file";

/** Идентификатор сущности: путь от корня репозитория без .json; вариант — после «#» (bundle.md, «Идентификаторы»). */
export type Id = string;

/** Уточнение поля базовой модели в компоненте (docs/project/contracts/format.md, «Компоненты и базовая модель»). */
export type Override = { name: string; variants?: string[]; default?: unknown };

/** Контракт с идентификаторами вместо относительных $ref и extends (bundle.md, «Контракты»). */
export type Contract = {
    name: string;
    type: string;
    description: string;
    extends?: Id;
    overrides?: Override[];
    [field: string]: unknown;
};

/** Алиас на вариант другого контракта; режим цели — по docs/project/contracts/values.md, «Алиасы». */
export type Alias = { alias: Id };

export type ValueMode = { name: string; values: Record<string, unknown> };

export type Values = {
    valueType: string | { $ref: Id };
    /** Первый режим — режим по умолчанию. */
    modes: ValueMode[];
};

export type Icon = { svg: string; mirrored: boolean };

/** Содержимое figma.json без $ref (bundle.md, «Отображение в Figma»); у foundation-сущности —
 * docs/project/figma/figma-json.md, «Файл foundation-сущности». */
export type FigmaProject = { scopes?: string[]; publish?: boolean; [field: string]: unknown };

/** Состояние репозитория, из которого собран набор (bundle.md, «Источник»); вне Git — null. */
export type Source = { commit: string | null; committedAt: string | null; branch: string | null; dirty: boolean };

/** Образец: идентификатор публичного контракта сущности и модель из файла (bundle.md, «Образцы»). */
export type Sample = { owner: Id; model: unknown };

export type Bundle = {
    specVersions: Record<string, string>;
    source: Source;
    theme: string;
    contracts: Record<Id, Contract>;
    values: Record<Id, Values>;
    figma: Record<Id, FigmaProject>;
    /** Компоненты, которые рисуются фреймом, без Figma-компонента (bundle.md, «Компоненты-фреймы»). */
    frames: Id[];
    /** Образцы по пути файла от корня репозитория (bundle.md, «Образцы»). */
    samples: Record<string, Sample>;
    /** Демо-экраны по имени файла (bundle.md, «Демо-экраны»). */
    screens: Record<string, unknown>;
    /** Описания пресетов по идентификатору figma/presets/<Имя> (bundle.md, «Пресеты»). */
    presets: Record<Id, Preset>;
    icons: Record<Id, Icon>;
    /** Разделы README: заголовок → исходный Markdown. */
    texts: Record<Id, Record<string, string>>;
    /** Элементы оформления документации, превью и демонстрации (bundle.md, «Элементы оформления документации»). */
    documentation: Record<Id, Element>;
    /** Манифесты документации по идентификатору контракта (bundle.md, «Манифесты документации»). */
    manifests: Record<Id, Manifest>;
    /** Пункты чеклиста готовности к релизу в Figma (bundle.md, «Чеклист готовности»). */
    checklist: Checklist;
};

/** Вариант пресета: значения осей и модель варианта (docs/project/figma/presets.md, «Описание пресета»). */
export type PresetVariant = { axes: Record<string, string>; model: unknown };

/** Раскладка витрины: ось или список осей, первая — внешняя (docs/project/figma/presets.md, «Сборка плагином»). */
export type PresetLayout = { rows?: string | string[]; columns?: string | string[]; blocks?: string | string[] };

/** Описание пресета (docs/project/figma/presets.md, «Описание пресета»). */
export type Preset = {
    name: string;
    root: Id;
    description: string;
    axes: Record<string, string[]>;
    layout?: PresetLayout;
    swaps?: Record<string, Id[]>;
    /** Примеры для фрейма Presets документации: значения осей (docs/project/figma/presets.md, «Описание пресета»). */
    examples?: Record<string, string>[];
    variants: PresetVariant[];
};

/** К чему применим пункт чеклиста (docs/project/figma/checklist.md, «Данные чеклиста»). */
export type ChecklistScope = "component" | "container" | "foundation" | "core";

export type ChecklistItem = { number: number; kind: "auto" | "manual"; text: string; appliesTo: ChecklistScope[] };

export type Checklist = { items: ChecklistItem[] };

/** Пример секции: демонстрация core по идентификатору или образец компонента — путь файла от корня, ключ `samples`
 *  (bundle.md, «Манифесты документации»). */
export type ManifestExample = { id: string; demo?: Id; sample?: string; caption?: string };

export type ManifestSection = { id: string; type: string; title?: string; examples?: ManifestExample[] };

export type Manifest = { sections: ManifestSection[] };

export type HoleKind = "text" | "spans" | "component" | "items";

/** Элемент оформления документации: шаблон-модель с дырками (docs/project/figma/documentation.md, «Библиотека оформления»). */
export type Element = { holes: Record<string, { kind: HoleKind; sample: unknown }>; model: unknown };

export type Summary = {
    specVersions: Record<string, string>;
    source: Source;
    theme: string;
    counts: Record<(typeof SECTIONS)[number], number>;
};

const SECTIONS = [
    "contracts",
    "values",
    "figma",
    "samples",
    "screens",
    "presets",
    "icons",
    "texts",
    "documentation",
    "manifests",
    "checklist",
] as const;

/** Сравнение сборки в файле с открытым набором (docs/project/figma/update.md, «Метка сборки»). */
export function compare(built: Source, bundle: Source): string {
    // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
    if (built.dirty || bundle.dirty || !built.commit || !bundle.commit) return "нельзя сравнить";
    if (built.commit === bundle.commit) return "совпадает";
    const difference = Date.parse(built.committedAt ?? "") - Date.parse(bundle.committedAt ?? "");
    if (!difference) return "нельзя сравнить";
    return difference < 0 ? "отстаёт" : "новее набора";
}

/** Совпадает основная версия, а до 1.0 — и дополнительная (bundle.md, «Совместимость»). */
export function isSupported(version: string): boolean {
    const [major, minor] = version.split(".");
    const [supportedMajor, supportedMinor] = SUPPORTED_FORMAT.split(".");
    return major === supportedMajor && (major !== "0" || minor === supportedMinor);
}

/** Проверяет набор; возвращает набор со сводкой или текст ошибки. */
export function readBundle(data: unknown, origin: Origin): { bundle: Bundle; summary: Summary } | { error: string } {
    if (typeof data !== "object" || data === null) {
        return { error: "Файл не является набором данных: ожидается объект JSON" };
    }
    const candidate = data as Partial<Bundle>;
    const version = candidate.specVersions?.bundleFormat;
    if (typeof version !== "string") {
        return { error: "В наборе нет specVersions.bundleFormat: файл собран не tools/bundle.py" };
    }
    if (!isSupported(version)) {
        // Набор с GitHub всегда из актуального dev: отстаёт плагин (bundle.md, «Совместимость»).
        const fix =
            origin === "github"
                ? "обновите плагин (git pull, npm run build)"
                : "пересоберите набор или обновите плагин";
        return { error: `Набор формата ${version}, плагин поддерживает ${SUPPORTED_FORMAT}: ${fix}` };
    }
    const missing: string[] = SECTIONS.filter((key) => typeof candidate[key] !== "object" || candidate[key] === null);
    if (typeof candidate.theme !== "string") missing.unshift("theme");
    if (typeof candidate.source !== "object" || candidate.source === null) missing.unshift("source");
    if (missing.length > 0) {
        return { error: `В наборе нет разделов: ${missing.join(", ")}` };
    }
    // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
    const bundle = candidate as Bundle;
    if (!Array.isArray(bundle.checklist.items)) return { error: "В наборе нет пунктов чеклиста: checklist.items" };
    // У чеклиста считаются пункты, у остальных разделов — ключи.
    // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
    const counts = Object.fromEntries(
        SECTIONS.map((key) => [
            key,
            key === "checklist" ? bundle.checklist.items.length : Object.keys(bundle[key]).length,
        ]),
    ) as Summary["counts"];
    return {
        bundle,
        summary: { specVersions: bundle.specVersions, source: bundle.source, theme: bundle.theme, counts },
    };
}
