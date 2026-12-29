/* oxlint-disable max-lines -- бейзлайн */
// Страница Components: Figma-компоненты библиотеки из тел образцов (docs/project/figma/mapping.md, «Компоненты»,
// «Состояния оформления», «Variant в Component Set»; docs/project/figma/figma-json.md, «Образцы»;
// docs/project/figma/update.md, «Правила»).
import type { Bundle, Id, Sample } from "./bundle";
import { mark, ref } from "./ids";
import { PresetsBuilder } from "./presets";
import { RENDERED, Renderer, TEXT_PROPERTY, Tokens } from "./render";
import { Report } from "./report";

const ROLE = "components";
const GAP = 48;
const VARIANT_GAP = 24;
/** Значения variant `state` по контексту оформления образца (docs/project/figma/mapping.md, «Состояния оформления»). */
const STATES: Record<string, string[]> = {
    control: ["default", "pressed", "disabled"],
    focusable: ["default", "focused", "disabled"],
};
/** Предупреждение о слое `text` образца без text-свойства (docs/project/contracts/new-component.md, «Любой компонент»). */
const UNBOUND_TEXT =
    "слой text образца без text-свойства — нет textProperty в отрисовщике (docs/project/contracts/new-component.md)";

/** Переопределение свойства в `figma.json`: вид и вложенные переопределения у `layer`
 * (docs/project/figma/figma-json.md, «Переопределения свойств»). */
type Override = { as: string; properties?: Record<string, Override> };
type Project = {
    sample?: string;
    variants?: Record<string, Record<string, string>>;
    iconSample?: string;
    properties?: Record<string, Override>;
};
type Model = Record<string, { id?: string; appearance: Record<string, unknown>; [field: string]: unknown }>;
/** Определяет свойство Figma-компонента по имени, виду и значению по умолчанию и возвращает его ключ. */
type DefineProperty = (name: string, type: "TEXT" | "BOOLEAN" | "INSTANCE_SWAP", value: string | boolean) => string;
/** Variant Figma-компонента: значения variant-свойств, образец и его модель. */
export type Variant = { values: [string, string][]; sample: string; model: Model };
/** Figma-компонент: идентификатор (docs/project/figma/update.md, «Идентификация объектов»), имя, контракт и variant. */
export type Target = { id: Id; name: string; contract: string; variants: Variant[] };

/** Удаляет variant и перечисляет его экземпляры в текущем файле (docs/project/figma/update.md, «Правила»). */
export async function removeVariant(node: ComponentNode, owner: string, report: Report) {
    // Экземпляры по страницам: имя экземпляра — имя компонента, а страницы документации названы по сущностям.
    const pages = new Map<string, number>();
    for (const instance of await node.getInstancesAsync()) {
        let page: BaseNode | null = instance;
        while (page && page.type !== "PAGE") page = page.parent;
        pages.set(page?.name ?? "?", (pages.get(page?.name ?? "?") ?? 0) + 1);
    }
    // oxlint-disable-next-line unicorn/no-array-sort -- бейзлайн
    const where = [...pages].sort((a, b) => b[1] - a[1]).map(([page, count]) => `${page} ×${count}`);
    // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
    const used = where.length ? `; экземпляры в этом файле: ${where.join(", ")}` : "";
    report.warn(
        `${owner}: variant ${node.name} удалён${used}. В других файлах экземпляры останутся на удалённом компоненте без обновлений`,
    );
    node.remove();
    report.deleted("variant");
}

/** Слои Figma-компонента без слоёв вложенных экземпляров: у них свои свойства. */
function own(node: ChildrenMixin): SceneNode[] {
    return node.children.flatMap((child) => [
        child,
        ...(child.type !== "INSTANCE" && "children" in child ? own(child) : []),
    ]);
}

/** Привязывает текстовый слой `text` к text-свойству отрисовщика `property`; нет слоя или свойства — ничего не делает. */
function bindText(text: SceneNode | undefined, property: string | undefined, define: DefineProperty): void {
    if (text?.type !== "TEXT" || property === undefined) return;
    text.componentPropertyReferences = { characters: define(property, "TEXT", text.characters) };
}

export class ComponentsBuilder {
    private readonly report = new Report();
    private readonly bundle: Bundle;

    constructor(bundle: Bundle) {
        this.bundle = bundle;
    }

    async build(): Promise<Report> {
        const tokens = await Tokens.load(this.bundle);
        const page = await this.page();
        // oxlint-disable-next-line unicorn/no-array-sort -- бейзлайн
        const targets = this.targets().sort((a, b) => a.name.localeCompare(b.name));
        let y = 0;
        for (const target of targets) {
            // oxlint-disable-next-line no-await-in-loop -- бейзлайн
            const node = await this.component(page, target, tokens);
            if (!node) continue;
            node.x = 0;
            node.y = y;
            y += node.height + GAP;
        }
        const ids = new Set(targets.map((t) => t.id));
        // oxlint-disable-next-line unicorn/no-useless-spread -- бейзлайн
        for (const node of [...page.children]) {
            if (ref(node) && !ids.has(ref(node))) {
                node.remove();
                this.report.deleted("компоненты");
            }
        }
        await new PresetsBuilder(this.bundle, this.report).build();
        return this.report;
    }

    private async page(): Promise<PageNode> {
        await figma.loadAllPagesAsync();
        let page = figma.root.children.find((p) => ref(p, "role") === ROLE);
        if (!page) {
            page = figma.createPage();
            page.name = "Components";
            mark(page, ROLE, "role");
        }
        return page;
    }

    /** Figma-компоненты по `figma.json` компонентов; `iconSample` даёт `text/icon` (docs/project/figma/render.md, «Текст с символами»). */
    targets(): Target[] {
        const result: Target[] = [];
        for (const [id, data] of Object.entries(this.bundle.figma)) {
            const contract = this.bundle.contracts[id];
            // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
            if (!contract?.extends) continue;
            if (!RENDERED.includes(contract.name)) {
                this.report.warn(`${contract.name}: компонент не поддерживается, Figma-компонент не построен`);
                continue;
            }
            // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
            const project = data as Project;
            const samples: [[string, string][], string][] =
                // oxlint-disable-next-line no-negated-condition, unicorn/no-negated-condition -- бейзлайн
                project.sample !== undefined
                    ? [[[], project.sample]]
                    : Object.entries(project.variants ?? {}).flatMap(([property, values]) =>
                          Object.entries(values).map(
                              ([value, sample]) => [[[property, value]], sample] as [[string, string][], string],
                          ),
                      );
            result.push({
                id,
                name: contract.name,
                contract: contract.name,
                variants: this.variants(contract.name, samples),
            });
            if (project.iconSample !== undefined) {
                result.push({
                    id: `${id}#icon`,
                    name: "text/icon",
                    contract: contract.name,
                    variants: this.variants("text/icon", [[[], project.iconSample]]),
                });
            }
        }
        return result;
    }

    /** Variant: образцы значений, умноженные на состояния оформления образца
     * (docs/project/figma/mapping.md, «Состояния оформления»). */
    private variants(name: string, samples: [[string, string][], string][]): Variant[] {
        const result: Variant[] = [];
        for (const [values, sample] of samples) {
            const found = this.bundle.samples[sample] as Sample | undefined;
            // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
            const model = found?.model as Model | undefined;
            if (!model) {
                this.report.warn(`${name}: нет образца ${sample}`);
                continue;
            }
            const [component, body] = Object.entries(model)[0];
            // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
            const [context, appearance] = Object.entries(body.appearance)[0] as [string, Record<string, unknown>];
            const states = STATES[context];
            // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
            if (!states) {
                if (context !== "plain")
                    this.report.warn(
                        `${name}: состояния оформления ${context} пока не строятся, взят образец как есть`,
                    );
                result.push({ values, sample, model });
                continue;
            }
            for (const state of states) {
                result.push({
                    values: [...values, ["state", state]],
                    sample,
                    model: { [component]: { ...body, appearance: { plain: appearance[state] } } },
                });
            }
        }
        return result;
    }

    // oxlint-disable-next-line complexity, max-lines-per-function -- бейзлайн
    private async component(
        page: PageNode,
        target: Target,
        tokens: Tokens,
    ): Promise<ComponentNode | ComponentSetNode | undefined> {
        // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
        if (!target.variants.length) return undefined;
        const isSet = target.variants[0].values.length > 0;
        const existing = page.children.find((n) => ref(n) === target.id);
        if (existing) this.report.updated("компоненты");
        else this.report.created("компоненты");
        if (!isSet) {
            let node = existing?.type === "COMPONENT" ? existing : undefined;
            if (existing?.type === "COMPONENT_SET") {
                // Component Set → Component: variant с тем же образцом выносится из набора и сохраняет ключ (docs/project/figma/update.md, «Переход Component ↔ Component Set»).
                // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
                const variants = existing.children as ComponentNode[];
                node = variants.find((n) => ref(n, "sample") === target.variants[0].sample) ?? variants[0];
                page.appendChild(node);
                // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
                for (const other of [...existing.children] as ComponentNode[])
                    // oxlint-disable-next-line no-await-in-loop -- бейзлайн
                    await removeVariant(other, target.name, this.report);
                if (!existing.removed) existing.remove();
            }
            node ??= figma.createComponent();
            page.appendChild(node);
            await this.draw(node, target.variants[0], target, tokens);
            node.name = target.name;
            mark(node, target.id);
            mark(node, target.variants[0].sample, "sample");
            this.widen([node], target);
            await this.properties(node, [node], target);
            tokens.register(target.id, node);
            return node;
        }
        const set = existing?.type === "COMPONENT_SET" ? existing : undefined;
        // oxlint-disable-next-line unicorn/consistent-function-scoping -- бейзлайн
        const name = (values: [string, string][]) =>
            values.map(([property, value]) => `${property}=${value}`).join(", ");
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        const old = new Map((set?.children ?? []).map((n) => [n.name, n as ComponentNode]));
        if (existing?.type === "COMPONENT") {
            // Component → Component Set: компонент становится variant с тем же образцом и сохраняет ключ (docs/project/figma/update.md, «Переход Component ↔ Component Set»).
            const variant = target.variants.find((v) => v.sample === ref(existing, "sample")) ?? target.variants[0];
            old.set(name(variant.values), existing);
        }
        const nodes: ComponentNode[] = [];
        for (const variant of target.variants) {
            const node = old.get(name(variant.values)) ?? figma.createComponent();
            old.delete(name(variant.values));
            // Подмена символа в слое, привязанном к свойству, меняет значение свойства во всём наборе: привязки снимаются
            // до отрисовки и ставятся заново в `properties`.
            for (const layer of own(node))
                // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
                if (Object.keys(layer.componentPropertyReferences ?? {}).length) layer.componentPropertyReferences = {};
            (set ?? page).appendChild(node);
            // oxlint-disable-next-line no-await-in-loop -- бейзлайн
            await this.draw(node, variant, target, tokens);
            node.name = name(variant.values);
            mark(node, variant.sample, "sample");
            nodes.push(node);
        }
        // oxlint-disable-next-line no-await-in-loop -- бейзлайн
        for (const node of old.values()) await removeVariant(node, target.name, this.report);
        const result = set ?? figma.combineAsVariants(nodes, page);
        result.name = target.name;
        mark(result, target.id);
        // Следующие компоненты набора рисуют этот экземплярами: символ кнопки очистки поля — экземпляр `Image`.
        tokens.register(target.id, result);
        this.widen(nodes, target);
        // Variant в строку: у Component Set без Auto Layout растянутые корни образцов сохраняют размер.
        let x = VARIANT_GAP;
        for (const node of nodes) {
            result.appendChild(node);
            node.x = x;
            node.y = VARIANT_GAP;
            x += node.width + VARIANT_GAP;
        }
        result.resize(x, Math.max(...nodes.map((n) => n.height)) + 2 * VARIANT_GAP);
        await this.properties(result, nodes, target);
        return result;
    }

    /**
     * Корень образца с шириной `fill` в Figma-компоненте растягивать некуда: он получает фиксированную ширину —
     * наибольшую естественную среди variant, а слои с отложенным растяжением (метка `fill`) растягиваются внутри
     * (docs/project/figma/render.md, «Поле ввода»). В макете экземпляру ставят Fill.
     */
    private widen(nodes: ComponentNode[], target: Target) {
        const wide = nodes.filter((_, index) => {
            // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
            const body = Object.values(target.variants[index].model)[0] as {
                layout?: { width?: { sizing?: unknown } };
            };
            return (
                body.layout?.width?.sizing === "fill" &&
                nodes[index].children.some((child) => ref(child, "fill") === "horizontal")
            );
        });
        // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
        if (!wide.length) return;
        const width = Math.max(...wide.map((node) => node.width));
        for (const node of wide) {
            node.resize(width, node.height);
            node.layoutSizingHorizontal = "FIXED";
            node.layoutSizingVertical = "HUG";
            for (const child of node.children)
                if (ref(child, "fill") === "horizontal" && "layoutSizingHorizontal" in child)
                    child.layoutSizingHorizontal = "FILL";
        }
    }

    /** Тело образца в Figma-компонент; слои обновляются на месте (docs/project/figma/update.md, «Места слоёв»). */
    private async draw(node: ComponentNode, variant: Variant, target: Target, tokens: Tokens) {
        // oxlint-disable-next-line unicorn/explicit-length-check -- бейзлайн
        const label = `${target.name}${variant.values.length ? ` (${variant.values.map(([, v]) => v).join(", ")})` : ""}`;
        const body = Object.values(variant.model)[0];
        const slot = body.id ?? "root";
        // Состояние variant выбирает не только оформление корня, но и цвета и слои поля ввода (docs/project/figma/render.md, «Поле ввода»).
        const state = variant.values.find(([property]) => property === "state")?.[1];
        const drawn = await new Renderer(tokens, this.report, label, true).draw(
            variant.model,
            // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
            node.parent as BaseNode & ChildrenMixin,
            new Map([[slot, node]]),
            slot,
            state,
        );
        if ((drawn as SceneNode | undefined) !== node)
            this.report.warn(`${label}: образец не отрисован в Figma-компонент`);
    }

    /** Свойства Figma на слоях с местами `text`, `icon`, `leadingIcon`, `trailingIcon`
     * (docs/project/figma/figma-json.md, «Образцы»). */
    private async properties(owner: ComponentNode | ComponentSetNode, nodes: ComponentNode[], target: Target) {
        const isIcon = target.name === "text/icon";
        // Значение свойства Figma одно на весь Component Set: его задаёт первый variant со слоем, variant с другим значением
        // получает своё свойство `<имя> (<значения variant>)`
        // (docs/project/figma/figma-json.md, «Образцы»).
        const first = new Map<string, string | boolean>();
        const property = TEXT_PROPERTY.get(target.contract);
        let unbound = false;
        for (const [index, node] of nodes.entries()) {
            const define: DefineProperty = (name, type, value) => {
                if (!first.has(name)) first.set(name, value);
                if (first.get(name) === value) return this.define(owner, name, type, value);
                return this.define(
                    owner,
                    `${name} (${target.variants[index].values.map(([, v]) => v).join(", ")})`,
                    type,
                    value,
                );
            };
            const layer = (slot: string) => own(node).find((n) => ref(n, "slot") === slot);
            const text = layer("text");
            bindText(text, property, define);
            unbound ||= text?.type === "TEXT" && property === undefined;
            const icons: [string, string | undefined][] = isIcon
                ? [
                      ["leadingIcon", "leading"],
                      ["trailingIcon", "trailing"],
                  ]
                : [["icon", undefined]];
            for (const [slot, visibility] of icons) {
                const icon = layer(slot);
                if (icon?.type !== "INSTANCE") continue;
                // oxlint-disable-next-line no-await-in-loop -- бейзлайн
                const main = await icon.getMainComponentAsync();
                if (!main) continue;
                const references: { [key: string]: string } = { mainComponent: define(slot, "INSTANCE_SWAP", main.id) };
                // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
                if (visibility) references.visible = define(visibility, "BOOLEAN", true);
                icon.componentPropertyReferences = references;
            }
            // oxlint-disable-next-line no-await-in-loop -- бейзлайн
            await this.layers(node, target, layer, define);
        }
        if (unbound) this.report.warn(`${target.name}: ${UNBOUND_TEXT}`);
        // Свойство без слоя Figma не публикует (Unused properties): такое остаётся после выноса variant из набора или
        // удаления variant, который один его использовал.
        const used = new Set(
            nodes.flatMap((node) =>
                node
                    .findAll((n) => !!n.componentPropertyReferences)
                    .flatMap((n) => Object.values(n.componentPropertyReferences ?? {})),
            ),
        );
        for (const [key, definition] of Object.entries(owner.componentPropertyDefinitions)) {
            if (definition.type !== "VARIANT" && !used.has(key)) owner.deleteComponentProperty(key);
        }
    }

    /**
     * Свойства вложенных объектов `"as": "layer"` (docs/project/figma/mapping.md, «Правила отображения»):
     * text-свойство с именем объекта у текстового слоя, `has<Объект>` — видимость необязательного объекта,
     * выставленные наружу экземпляры у вложенного `layer` без `properties`.
     */
    // oxlint-disable-next-line require-await, typescript/require-await -- бейзлайн
    private async layers(
        node: ComponentNode,
        target: Target,
        layer: (slot: string) => SceneNode | undefined,
        define: DefineProperty,
    ) {
        // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
        const project = this.bundle.figma[target.id] as Project | undefined;
        const contract = this.bundle.contracts[target.id];
        for (const [name, override] of Object.entries(project?.properties ?? {})) {
            if (override.as !== "layer") continue;
            const found = layer(name);
            if (!found) continue;
            const references: { [key: string]: string } = {};
            const nested = Object.values(override.properties ?? {});
            if (found.type === "TEXT" && nested.some((o) => o.as === "text"))
                references.characters = define(name, "TEXT", found.characters);
            // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
            const required = (contract?.properties as { name: string; required: boolean }[] | undefined)?.find(
                (p) => p.name === name,
            )?.required;
            if (required === false)
                references.visible = define(`has${name[0].toUpperCase()}${name.slice(1)}`, "BOOLEAN", true);
            found.componentPropertyReferences = references;
            if (nested.some((o) => o.as === "layer" && !o.properties) && "findAll" in found) {
                // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
                for (const instance of found.findAll(
                    (n) => n.type === "INSTANCE" && ref(n).startsWith("components/"),
                ) as InstanceNode[]) {
                    instance.isExposedInstance = true;
                }
            }
        }
    }

    /** Ключ свойства Figma по имени: существующее обновляет значение по умолчанию, иначе создаётся. */
    private define(
        owner: ComponentNode | ComponentSetNode,
        name: string,
        type: "TEXT" | "BOOLEAN" | "INSTANCE_SWAP",
        value: string | boolean,
    ): string {
        const key = Object.entries(owner.componentPropertyDefinitions).find(
            ([k, d]) => k.split("#")[0] === name && d.type === type,
        )?.[0];
        // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
        if (!key) return owner.addComponentProperty(name, type, value);
        if (owner.componentPropertyDefinitions[key].defaultValue !== value)
            owner.editComponentProperty(key, { defaultValue: value });
        return key;
    }
}
