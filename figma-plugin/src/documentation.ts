/* oxlint-disable max-lines -- бейзлайн */
// Страницы документации: страницы foundation, core и компонентов, Release Checklist (docs/project/figma/documentation.md).
import type { Bundle, Contract, Element, Id, ManifestExample, ManifestSection, Source } from "./bundle";
import {
    type Auto,
    AUTO_KEY,
    AutoChecks,
    type Check,
    type Checks,
    CHECKS_KEY,
    oldest,
    readJson,
    scope,
    stale,
} from "./checklist";
import { mark, ref } from "./ids";
import { readImports } from "./imports";
import { Renderer, Tokens } from "./render";
import { Report } from "./report";
import { fill } from "./samples";

const ELEMENTS = "figma/documentation/elements/";
/** Превью величин foundation лежит в сущности: `foundation/spacing/preview` (docs/project/architecture/bundle.md, «Элементы оформления документации»). */
const PREVIEW = "preview";
const USAGE = "Рекомендации по использованию";
const GAP = 120;
const PLATFORMS: [string, string][] = [
    ["android", "Android"],
    ["ios", "iOS"],
    ["figma", "Figma"],
];

type Span = { text: { value: string; typography?: string; color?: string; decoration?: string } };
type Model = Record<string, unknown>;
type Release = Record<string, { status: string; version?: string }>;

/** Итоговые статусы уровня: свои поверх родительских; версия — своя или ближайшего предка (docs/project/contracts/release.md, «Наследование статусов»). */
function inherit(parent: Release, own: unknown): Release {
    const result = { ...parent };
    // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
    for (const [key, value] of Object.entries((own ?? {}) as Record<string, unknown>)) {
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        const { status, version } = (typeof value === "string" ? { status: value } : value) as {
            status: string;
            version?: string;
        };
        result[key] = { status, version: version ?? parent[key]?.version };
    }
    return result;
}

/** Версия `a` позже `b`; уровень без версии — раньше любой версии. */
function later(a: string | undefined, b: string | undefined): boolean {
    // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
    if (!a) return false;
    // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
    if (!b) return true;
    const [x, y] = [a, b].map((v) => v.split(".").map(Number));
    for (let i = 0; i < Math.max(x.length, y.length); i++) {
        if ((x[i] ?? 0) !== (y[i] ?? 0)) return (x[i] ?? 0) > (y[i] ?? 0);
    }
    return false;
}

/** Поле контракта, если оно строка, иначе `fallback`: поле с объектом не превращается в «[object Object]». */
function stringOr(value: unknown, fallback: string): string {
    return typeof value === "string" ? value : fallback;
}

/** Фрагменты строки по подмножеству Markdown: код, жирный, ссылка (docs/project/figma/manifest.md, «Источники текстов»). */
function inline(text: string): Span[] {
    const spans: Span[] = [];
    // oxlint-disable-next-line require-unicode-regexp -- бейзлайн
    const pattern = /`([^`]+)`|\*\*([^*]+)\*\*|\[([^\]]+)\]\([^)]+\)/g;
    let last = 0;
    for (const match of text.matchAll(pattern)) {
        // oxlint-disable-next-line typescript/no-non-null-assertion, typescript/no-unnecessary-type-assertion -- бейзлайн
        if (match.index! > last) spans.push({ text: { value: text.slice(last, match.index) } });
        if (match[1] !== undefined) spans.push({ text: { value: match[1], typography: "code" } });
        // oxlint-disable-next-line no-negated-condition, unicorn/no-negated-condition -- бейзлайн
        else if (match[2] !== undefined) spans.push({ text: { value: match[2], typography: "bodyMediumEmphasized" } });
        else spans.push({ text: { value: match[3], color: "primary", decoration: "underline" } });
        // oxlint-disable-next-line typescript/no-non-null-assertion, typescript/no-unnecessary-type-assertion -- бейзлайн
        last = match.index! + match[0].length;
    }
    if (last < text.length) spans.push({ text: { value: text.slice(last) } });
    return spans;
}

/** Блоки раздела: абзацы и пункты списков; продолжение пункта — строки с отступом. */
function blocks(markdown: string): { marker?: string; text: string }[] {
    const result: { marker?: string; text: string }[] = [];
    let open = false;
    for (const line of markdown.split("\n")) {
        // oxlint-disable-next-line require-unicode-regexp -- бейзлайн
        const item = line.match(/^(-|\d+\.)\s+(.*)$/);
        if (!line.trim()) open = false;
        else if (item) {
            result.push({ marker: item[1] === "-" ? "•" : item[1], text: item[2] });
            open = true;
            // oxlint-disable-next-line unicorn/prefer-at -- бейзлайн
        } else if (open) result[result.length - 1].text += ` ${line.trim()}`;
        else {
            result.push({ text: line.trim() });
            open = true;
        }
    }
    return result;
}

export class DocumentationBuilder {
    private readonly report = new Report();
    private tokens!: Tokens;
    private checks!: AutoChecks;
    private readonly bundle: Bundle;

    constructor(bundle: Bundle) {
        this.bundle = bundle;
    }

    async build(): Promise<Report> {
        this.tokens = await Tokens.load(this.bundle);
        await figma.loadAllPagesAsync();
        this.checks = new AutoChecks(this.bundle, readImports());
        // Величины в наборе есть только у главного контракта foundation
        // (docs/project/architecture/bundle.md, «Значения»).
        // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
        const foundation = Object.entries(this.bundle.contracts)
            .filter(([id]) => id.startsWith("foundation/") && this.bundle.values[id])
            // oxlint-disable-next-line unicorn/no-array-sort -- бейзлайн
            .sort(([, a], [, b]) => a.name.localeCompare(b.name));
        // Страницы core и компонентов — у сущностей с манифестом (docs/project/figma/manifest.md, «Структура»).
        const manifested = (layer: string) =>
            // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
            Object.entries(this.bundle.contracts)
                .filter(([id]) => id.startsWith(layer) && this.bundle.manifests[id])
                // oxlint-disable-next-line unicorn/no-array-sort -- бейзлайн
                .sort(([, a], [, b]) => a.name.localeCompare(b.name));
        const core = manifested("core/");
        const components = manifested("components/");
        const pages = async (entities: [Id, Contract][], build: (id: Id) => Model) => {
            const result: PageNode[] = [];
            for (const [id, contract] of entities) {
                // oxlint-disable-next-line no-await-in-loop -- бейзлайн
                const page = await this.page(
                    (p) => ref(p) === id,
                    contract.name,
                    // oxlint-disable-next-line typescript/no-confusing-void-expression -- бейзлайн
                    (p) => mark(p, id),
                );
                const warnings = this.report.data().warnings.length;
                // oxlint-disable-next-line no-await-in-loop -- бейзлайн
                await this.draw(page, id, build(id));
                // oxlint-disable-next-line no-await-in-loop -- бейзлайн
                await this.presets(page, id);
                if (scope(id, this.bundle))
                    // oxlint-disable-next-line no-await-in-loop -- бейзлайн
                    await this.checklist(page, id, this.report.data().warnings.length - warnings);
                result.push(page);
            }
            return result;
        };
        const foundationPages = await pages(foundation, (id) => this.entity(id));
        const corePages = await pages(core, (id) => this.manifest(id));
        const componentPages = await pages(components, (id) => this.manifest(id));
        this.order(foundationPages, corePages, componentPages);
        return this.report;
    }

    // oxlint-disable-next-line require-await, typescript/require-await -- бейзлайн
    private async page(
        find: (page: PageNode) => boolean,
        name: string,
        init: (page: PageNode) => void,
    ): Promise<PageNode> {
        let page = figma.root.children.find(find);
        // oxlint-disable-next-line no-negated-condition, unicorn/no-negated-condition -- бейзлайн
        if (!page) {
            page = figma.createPage();
            page.name = name;
            init(page);
            this.report.created("страницы");
        } else this.report.updated("страницы");
        return page;
    }

    /** Модель элемента оформления или превью с данными дырок (docs/project/figma/documentation.md, «Библиотека оформления»). */
    private element(id: Id, values: Record<string, unknown>): Model {
        const element = this.bundle.documentation[id] as Element | undefined;
        if (!element) throw new Error(`нет элемента ${id}`);
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        return fill(element.model, values) as Model;
    }

    private markdown(text: string | undefined): Model[] {
        return blocks(text ?? "").map((block) =>
            // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
            block.marker
                ? this.element(`${ELEMENTS}listItem`, { marker: block.marker, text: inline(block.text) })
                : this.element(`${ELEMENTS}paragraph`, { text: inline(block.text) }),
        );
    }

    private section(title: string, content: Model[]): Model {
        return this.element(`${ELEMENTS}section`, { title, content });
    }

    /** Страница core или компонента по манифесту: Overview, Properties, примеры, Usage, Platform Support (docs/project/figma/documentation.md, «Страницы core», «Страницы компонентов»). */
    private manifest(id: Id): Model {
        const contract = this.bundle.contracts[id];
        return this.element(`${ELEMENTS}page`, {
            sections: this.bundle.manifests[id].sections.flatMap((section) =>
                this.manifestSection(id, contract, section),
            ),
        });
    }

    private manifestSection(id: Id, contract: Contract, section: ManifestSection): Model[] {
        const title = section.title ?? "";
        switch (section.type) {
            case "overview":
                // Основной пример — только у компонентов.
                return [
                    this.element(`${ELEMENTS}heading`, { text: contract.name }),
                    this.element(`${ELEMENTS}description`, { text: contract.description }),
                    ...(section.examples ? [this.grid(section.examples)] : []),
                ];
            case "properties":
                return [
                    this.section(title, [
                        this.element(`${ELEMENTS}table`, {
                            rows: [...this.properties(id, contract), ...this.base(contract)],
                        }),
                    ]),
                ];
            case "usage": {
                const usage = this.markdown(this.bundle.texts[id]?.[USAGE]);
                // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
                return usage.length ? [this.section(title, usage)] : [];
            }
            case "platformSupport":
                return [this.platformSupport(id, contract, title)];
            default:
                return [this.section(title, [this.grid(section.examples ?? [])])];
        }
    }

    /** Примеры: превью — демонстрация core или образец из `samples/` компонента, подпись — `caption`. Модель с шириной
     *  `fill` рисуется в карточке `exampleWide` ширины карточки Samples: у `example` её ширину задала бы подпись. */
    private grid(examples: ManifestExample[]): Model {
        const items = examples.map((example) => {
            const preview =
                // oxlint-disable-next-line typescript/no-non-null-assertion, typescript/no-unsafe-type-assertion, typescript/strict-boolean-expressions -- бейзлайн
                (example.demo ? this.element(example.demo, {}) : this.bundle.samples[example.sample!].model) as Model;
            // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
            const root = Object.values(preview)[0] as { layout?: { width?: { sizing?: unknown } } };
            const element = root.layout?.width?.sizing === "fill" ? "exampleWide" : "example";
            return this.element(`${ELEMENTS}${element}`, { preview, caption: example.caption ?? "" });
        });
        return this.element(`${ELEMENTS}grid`, { items });
    }

    /** Строка `Component` у компонента: поля базовой модели, у уточнённых `variants` — варианты (docs/project/figma/manifest.md, «Секции по видам сущностей»). */
    private base(contract: Contract): Model[] {
        // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
        const base = contract.extends ? this.bundle.contracts[contract.extends] : undefined;
        if (!base) return [];
        const overrides = contract.overrides ?? [];
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        const fields = (base.properties as Record<string, unknown>[]).map((prop) => {
            const variants = overrides.find((item) => item.name === prop.name)?.variants;
            return variants ? `${String(prop.name)} (${variants.join(", ")})` : String(prop.name);
        });
        return [
            this.element(`${ELEMENTS}propertyRow`, {
                name: base.name,
                type: base.name,
                description: `Базовая модель: ${fields.join(", ")}`,
                platforms: this.platforms(inherit({}, base.releaseVersions)),
            }),
        ];
    }

    /** Строки Properties: поля объекта или базовой модели (`base`) либо варианты `oneOf`; платформы — по наследованию `releaseVersions`. */
    private properties(id: Id, contract: Contract): Model[] {
        const release = inherit({}, contract.releaseVersions);
        const row = (name: string, type: string, description: string, own: unknown) =>
            this.element(`${ELEMENTS}propertyRow`, {
                name,
                type,
                description,
                platforms: this.platforms(inherit(release, own)),
            });
        // oxlint-disable-next-line no-shadow -- бейзлайн
        const target = (ref: unknown) => (typeof ref === "string" ? this.bundle.contracts[ref] : undefined);
        if (contract.type === "object" || contract.type === "base") {
            // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
            return (contract.properties as Record<string, unknown>[]).map((prop) => {
                // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
                const items = prop.items as Record<string, unknown> | undefined;
                const type =
                    prop.type === "array"
                        ? `${target(items?.$ref)?.name ?? stringOr(items?.type, "—")}[]`
                        : (target(prop.$ref)?.name ?? String(prop.type));
                return row(String(prop.name), type, stringOr(prop.description, ""), prop.releaseVersions);
            });
        }
        // Описание варианта — `description` элемента, а без него — вспомогательного определения сущности (format.md,
        // «Композиция типов», правило 9). Описание общего типа (`Spacing`) говорит о типе, а не о варианте, и не выводится.
        const directory = id.slice(0, id.lastIndexOf("/") + 1);
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        return (contract.oneOf as Record<string, unknown>[]).map((element) => {
            const kind = target(element.$ref);
            const name = stringOr(element.name, kind ? kind.name[0].toLowerCase() + kind.name.slice(1) : "");
            const own =
                typeof element.$ref === "string" && element.$ref.startsWith(directory) ? kind?.description : undefined;
            return row(
                name,
                kind?.name ?? stringOr(element.type, "—"),
                stringOr(element.description, own ?? "—"),
                element.releaseVersions ?? kind?.releaseVersions,
            );
        });
    }

    /** Выпуски по платформам: первой строкой — контракт, ниже — уровни, с которых начинается более поздняя версия,
     *  по возрастанию версий (docs/project/figma/documentation.md, «Страницы core»). */
    private platformSupport(id: Id, contract: Contract, title: string): Model {
        const release = inherit({}, contract.releaseVersions);
        const levels = this.levels(id.slice(0, id.lastIndexOf("/") + 1), contract, "", release, new Set());
        const rows = PLATFORMS.flatMap(([key, name]) => {
            const own = release[key];
            if (own?.status !== "released") return [this.releaseRow(name, "—", "не выпущено")];
            const groups = new Map<string, string[]>();
            for (const level of levels) {
                const version = level.release[key]?.version;
                if (level.release[key]?.status !== "released" || !later(version, level.parent[key]?.version)) continue;
                // oxlint-disable-next-line typescript/no-non-null-assertion -- бейзлайн
                groups.set(version!, [...(groups.get(version!) ?? []), level.path]);
            }
            // oxlint-disable-next-line unicorn/no-array-sort -- бейзлайн
            const versions = [...groups.keys()].sort((a, b) => (later(a, b) ? 1 : later(b, a) ? -1 : 0));
            return [
                this.releaseRow(name, own.version ?? "✓", contract.name),
                // oxlint-disable-next-line typescript/no-non-null-assertion -- бейзлайн
                ...versions.map((version) => this.releaseRow("", version, groups.get(version)!.join(", "))),
            ];
        });
        return this.section(title, [this.element(`${ELEMENTS}table`, { rows })]);
    }

    private releaseRow(platform: string, version: string, targets: string): Model {
        return this.element(`${ELEMENTS}releaseRow`, { platform, version, targets });
    }

    /** Уровни контракта с путями через точку: свойства, варианты `oneOf` и значения по ссылкам внутри каталога
     *  (docs/project/figma/documentation.md, «Страницы core»); статусы — итоговые, `parent` — итоговые статусы родителя. */
    private levels(
        directory: string,
        contract: Contract,
        prefix: string,
        release: Release,
        seen: Set<Contract>,
    ): { path: string; release: Release; parent: Release }[] {
        if (seen.has(contract)) return [];
        seen = new Set([...seen, contract]);
        // oxlint-disable-next-line no-shadow -- бейзлайн
        const inside = (ref: unknown) =>
            typeof ref === "string" && ref.startsWith(directory) ? this.bundle.contracts[ref] : undefined;
        const result: { path: string; release: Release; parent: Release }[] = [];
        const level = (name: string, node: Record<string, unknown>, nested?: Contract) => {
            const own = inherit(release, node.releaseVersions);
            result.push({ path: prefix + name, release: own, parent: release });
            if (nested) result.push(...this.levels(directory, nested, `${prefix}${name}.`, own, seen));
        };
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        for (const prop of (contract.properties ?? []) as Record<string, unknown>[]) {
            level(
                String(prop.name),
                prop,
                // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
                inside(prop.$ref ?? (prop.items as Record<string, unknown> | undefined)?.$ref),
            );
        }
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        for (const value of (contract.values ?? []) as Record<string, unknown>[]) level(String(value.name), value);
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        for (const element of (contract.oneOf ?? []) as Record<string, unknown>[]) {
            const target = typeof element.$ref === "string" ? this.bundle.contracts[element.$ref] : undefined;
            // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
            if (element.inline && target) {
                // Развёрнутые значения входят в путь без имени элемента; сравниваются с контрактом, содержащим `oneOf`.
                const own = inherit(release, element.releaseVersions);
                // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
                for (const value of (target.values ?? []) as Record<string, unknown>[]) {
                    result.push({
                        path: prefix + String(value.name),
                        release: inherit(own, value.releaseVersions),
                        parent: release,
                    });
                }
                continue;
            }
            const name = stringOr(element.name, target ? target.name[0].toLowerCase() + target.name.slice(1) : "");
            level(name, element, inside(element.$ref));
        }
        return result;
    }

    /** Выпущенные платформы с версией через « · »; если нигде не выпущено — «не выпущено». */
    private platforms(release: Release): string {
        const released = PLATFORMS.filter(([key]) => release[key]?.status === "released").map(([key, name]) =>
            // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
            release[key].version ? `${name} ${release[key].version}` : name,
        );
        // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
        return released.length ? released.join(" · ") : "не выпущено";
    }

    /** Страница foundation по правилу: Overview, Values, Usage (docs/project/figma/documentation.md, «Страницы foundation»). */
    private entity(id: Id): Model {
        const contract = this.bundle.contracts[id];
        const values = this.bundle.values[id];
        const preview = `${id.split("/").slice(0, 2).join("/")}/${PREVIEW}`;
        const rows = Object.keys(values.modes[0].values).map((name) =>
            this.element(`${ELEMENTS}valueRow`, {
                name,
                value: this.value(values.modes.map((mode) => mode.values[name])),
                sample: this.element(preview, { value: name }),
            }),
        );
        const usage = this.markdown(this.bundle.texts[id]?.[USAGE]);
        return this.element(`${ELEMENTS}page`, {
            sections: [
                this.element(`${ELEMENTS}heading`, { text: contract.name }),
                this.element(`${ELEMENTS}description`, { text: contract.description }),
                this.section("Values", [this.element(`${ELEMENTS}table`, { rows })]),
                // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
                ...(usage.length ? [this.section("Usage", usage)] : []),
            ],
        });
    }

    /** Величина по режимам: разные — через « / », одинаковые — одна. */
    private value(perMode: unknown[]): string {
        const text = [...new Set(perMode.map((v) => this.format(v)))];
        return text.join(" / ");
    }

    private format(value: unknown): string {
        if (typeof value === "number" || typeof value === "string") return String(value);
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        const v = value as Record<string, unknown>;
        if (typeof v.alias === "string") {
            const [target, name] = v.alias.split("#");
            return this.format(this.bundle.values[target]?.modes[0].values[name]);
        }
        // oxlint-disable-next-line typescript/restrict-template-expressions -- бейзлайн
        if ("fontSize" in v) return `${v.fontSize} / ${v.lineHeight} · ${v.fontWeight}`;
        // oxlint-disable-next-line typescript/restrict-template-expressions -- бейзлайн
        if ("blur" in v) return `y ${v.offsetY} · blur ${v.blur}`;
        return "—";
    }

    /**
     * Фрейм Presets на странице корня композиции: для каждого пресета — имя, описание, таблица осей и сетка экземпляров
     * примеров с подписями значений осей; у компонента без пресетов фрейма нет (docs/project/figma/documentation.md, «Страницы компонентов»).
     */
    private async presets(page: PageNode, id: Id) {
        const presets = Object.entries(this.bundle.presets)
            .filter(([, preset]) => preset.root === id)
            // oxlint-disable-next-line unicorn/no-array-sort -- бейзлайн
            .sort(([, a], [, b]) => a.name.localeCompare(b.name));
        // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
        if (!presets.length) {
            page.children.find((n) => ref(n, "role") === "presets")?.remove();
            return;
        }
        const sections = presets.map(([key, preset]) =>
            this.section(preset.name, [
                this.element(`${ELEMENTS}description`, { text: preset.description }),
                this.element(`${ELEMENTS}table`, {
                    rows: [
                        ...Object.entries(preset.axes).map(([axis, values]) =>
                            this.element(`${ELEMENTS}axisRow`, { axis, values: values.join(", ") }),
                        ),
                        this.element(`${ELEMENTS}axisRow`, {
                            axis: "вариантов",
                            values: String(preset.variants.length),
                        }),
                    ],
                }),
                this.element(`${ELEMENTS}grid`, {
                    // Подпись — значения осей в порядке описания (docs/project/figma/presets.md, «Описание пресета», «Примеры»).
                    items: (preset.examples ?? preset.variants.map((variant) => variant.axes)).map((axes) =>
                        this.element(`${ELEMENTS}example`, {
                            preview: { preset: { ref: key, axes } },
                            caption: Object.keys(preset.axes)
                                .map((axis) => axes[axis])
                                .join(" · "),
                        }),
                    ),
                }),
            ]),
        );
        await this.area(
            page,
            id,
            "presets",
            "Presets",
            this.element(`${ELEMENTS}page`, {
                sections: [this.element(`${ELEMENTS}heading`, { text: "Presets" }), ...sections],
            }),
        );
        this.place(page);
    }

    /** Generated Documentation пересобирается целиком (docs/project/figma/documentation.md, «Страница сущности»). */
    private async draw(page: PageNode, id: Id, model: Model) {
        await this.area(page, id, "generated", "Generated Documentation", model);
        this.place(page);
    }

    /** Область плагина на странице: фрейм с ролью, перерисованный по модели. */
    private async area(page: PageNode, id: Id, role: string, name: string, model: Model): Promise<FrameNode> {
        await figma.setCurrentPageAsync(page);
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        let frame = page.children.find((n) => ref(n, "role") === role) as FrameNode | undefined;
        if (!frame) {
            frame = figma.createFrame();
            page.appendChild(frame);
            mark(frame, role, "role");
            mark(frame, id);
        }
        frame.name = name;
        frame.layoutMode = "VERTICAL";
        frame.primaryAxisSizingMode = "AUTO";
        frame.counterAxisSizingMode = "AUTO";
        frame.fills = [];
        frame.clipsContent = false;
        const reuse = new Map<string, SceneNode>();
        // oxlint-disable-next-line unicorn/no-useless-spread -- бейзлайн
        for (const node of [...frame.children]) {
            if (ref(node, "slot")) reuse.set(ref(node, "slot"), node);
            else node.remove();
        }
        await new Renderer(this.tokens, this.report, page.name).draw(model, frame, reuse);
        for (const node of reuse.values()) node.remove();
        return frame;
    }

    /**
     * Generated Documentation — в начале координат или слева от других узлов страницы (на `Icon` — от компонентов
     * символов), Release Checklist — слева от неё, Presets — под ней; прежние фреймы Custom Documentation не учитываются
     * (docs/project/figma/documentation.md, «Порядок страниц и размещение областей»).
     */
    private place(page: PageNode) {
        // oxlint-disable-next-line unicorn/prefer-set-has -- бейзлайн
        const own = ["generated", "checklist", "presets", "custom"];
        const generated = page.children.find((n) => ref(n, "role") === "generated");
        const checklist = page.children.find((n) => ref(n, "role") === "checklist");
        const presets = page.children.find((n) => ref(n, "role") === "presets");
        const others = page.children.filter((n) => !own.includes(ref(n, "role")));
        if (generated) {
            // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
            generated.x = others.length ? Math.min(...others.map((n) => n.x)) - generated.width - GAP : 0;
            generated.y = 0;
        }
        if (checklist) {
            checklist.x = (generated?.x ?? 0) - checklist.width - GAP;
            checklist.y = 0;
        }
        if (presets) {
            presets.x = generated?.x ?? 0;
            presets.y = generated ? generated.y + generated.height + GAP : 0;
        }
    }

    /** Release Checklist сущности: автоматические пункты по проверкам, ручные отметки сохраняются (docs/project/figma/documentation.md, «Release Checklist»). */
    private async checklist(page: PageNode, id: Id, warnings: number) {
        const auto: Auto = {};
        // oxlint-disable-next-line typescript/no-non-null-assertion -- бейзлайн
        for (const [number, reason] of Object.entries(await this.checks.run(id, scope(id, this.bundle)!, warnings))) {
            auto[number] = reason === null;
            // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
            if (reason) this.report.warn(`${page.name} › Release Checklist, пункт ${number}: ${reason}`);
        }
        const frame = page.children.find((n) => ref(n, "role") === "checklist");
        await this.drawChecklist(page, id, auto, frame ? readJson<Checks>(frame, CHECKS_KEY) : {}, this.bundle.source);
    }

    /** Ручные отметки открытой страницы: меняются и перерисовываются без повторных проверок (docs/project/figma/documentation.md, «Release Checklist»). */
    async updateChecks(page: PageNode, change: (checks: Checks, current: Check) => Checks) {
        const frame = page.children.find((n) => ref(n, "role") === "checklist");
        if (!frame) throw new Error("на странице нет Release Checklist");
        this.tokens = await Tokens.load(this.bundle);
        const current = readImports().documentation?.source ?? this.bundle.source;
        const checks = change(readJson<Checks>(frame, CHECKS_KEY), {
            commit: current.commit,
            committedAt: current.committedAt,
        });
        await this.drawChecklist(page, ref(frame), readJson<Auto>(frame, AUTO_KEY), checks, current);
    }

    /** Фрейм чеклиста: статус и счёт, сборка отметок, автоматические и ручные пункты; current — сборка документации в файле. */
    private async drawChecklist(page: PageNode, id: Id, auto: Auto, checks: Checks, current: Source) {
        // oxlint-disable-next-line typescript/no-non-null-assertion -- бейзлайн
        const items = this.bundle.checklist.items.filter((item) => item.appliesTo.includes(scope(id, this.bundle)!));
        const automatic = items.filter((item) => item.kind === "auto");
        const manual = items.filter((item) => item.kind === "manual");
        const status = inherit({}, this.bundle.contracts[id].releaseVersions).figma?.status ?? "—";
        const passed = automatic.filter((item) => auto[item.number]).length;
        // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
        const checked = manual.filter((item) => checks[item.number]).length;
        // oxlint-disable-next-line no-shadow -- бейзлайн
        const rows = (list: typeof items, mark: (number: number) => string) =>
            list.map((item) =>
                this.element(`${ELEMENTS}checklistRow`, {
                    mark: mark(item.number),
                    number: String(item.number),
                    text: inline(item.text),
                }),
            );
        const first = oldest(checks);
        const build = this.element(`${ELEMENTS}description`, {
            text: first
                ? `Отметки на сборке ${first.commit?.slice(0, 7) ?? "вне Git"} · ${first.committedAt?.slice(0, 10) ?? "без даты"}`
                : "Отметок нет",
        });
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        if (first && stale(checks, current)) (build.Text as Model).color = { solid: "error" };
        const model = this.element(`${ELEMENTS}page`, {
            sections: [
                this.element(`${ELEMENTS}heading`, { text: "Release Checklist" }),
                this.element(`${ELEMENTS}description`, {
                    text: `Figma: ${status} · авто ${passed}/${automatic.length} · ручные ${checked}/${manual.length}`,
                }),
                build,
                this.section("Автоматические", [
                    this.element(`${ELEMENTS}table`, { rows: rows(automatic, (n) => (auto[n] ? "✓" : "✗")) }),
                ]),
                this.section("Ручные", [
                    // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
                    this.element(`${ELEMENTS}table`, { rows: rows(manual, (n) => (checks[n] ? "✓" : "—")) }),
                ]),
            ],
        });
        const frame = await this.area(page, id, "checklist", "Release Checklist", model);
        mark(frame, JSON.stringify(auto), AUTO_KEY);
        mark(frame, JSON.stringify(checks), CHECKS_KEY);
        this.place(page);
    }

    /** Порядок страниц: Foundation, Core, Components, затем библиотека (docs/project/figma/documentation.md, «Порядок страниц и размещение областей»). */
    private order(foundation: PageNode[], core: PageNode[], components: PageNode[]) {
        // oxlint-disable-next-line unicorn/consistent-function-scoping -- бейзлайн
        const separator = (role: string, name: string) => {
            let page = figma.root.children.find((p) => ref(p, "role") === role);
            if (!page) {
                page = figma.createPage();
                mark(page, role, "role");
            }
            page.name = name;
            return page;
        };
        const library = ["components", "presets", "samples", "screens"]
            .map((role) => figma.root.children.find((p) => ref(p, "role") === role))
            .filter((p): p is PageNode => !!p);
        const ordered = [
            separator("separator:foundation", "——— Foundation ———"),
            ...foundation,
            // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
            ...(core.length ? [separator("separator:core", "——— Core ———"), ...core] : []),
            // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
            ...(components.length ? [separator("separator:components", "——— Components ———"), ...components] : []),
            separator("separator:library", "——— Library ———"),
            ...library,
        ];
        // oxlint-disable-next-line typescript/no-confusing-void-expression -- бейзлайн
        ordered.forEach((page, index) => figma.root.insertChild(index, page));
    }
}
