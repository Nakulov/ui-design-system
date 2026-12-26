// Отрисовка модели телом — слоями Figma (docs/project/figma/render.md).
import type { Bundle, Id } from "./bundle";
import {
  BORDER_WIDTH, COLOR, CORNER_RADIUS, ELEVATION, ICON, SIZE, SPACING, TYPOGRAPHY, mark, prefix, ref, rgba,
} from "./ids";
import type { Report } from "./report";

/** Величина foundation-сущности: вариант шкалы или вариант со свойствами (`custom`). */
type Token = string | { custom: { value: number } };
type Sizing = "hug" | "fill" | { fixed: Token };
type Dimension = { sizing: Sizing; min?: Token; max?: Token };
type Pin = Record<string, { offset: Token } | Record<string, Token>>;
type Pinned = { horizontal: Pin; vertical: Pin; relativeTo?: "edge" | "content" };
type Layout = { width: Dimension; height: Dimension; position: "flow" | { pinned: Pinned } };
/** Цвет: роль или пара цветов режимов `custom` (contracts/foundation/colorRole/README.md, «Светлый и тёмный режим»). */
type Color = string | { custom: { light: string; dark: string } };
type Fill = { solid: string };
type ElevationStyle = { offsetX: number; offsetY: number; blur: number; spread?: number; color: Color };
type Plain = {
  background?: Fill;
  shadow?: string | { custom: { value: ElevationStyle } };
  cornerRadius?: Token;
  stroke?: { width: Token; color: string };
  overlay?: Fill;
  clip: boolean;
};
type Base = {
  id?: string;
  layout: Layout;
  padding: Record<string, unknown>;
  appearance: Record<string, unknown>;
  indicators?: unknown[];
  selected?: boolean;
  [field: string]: unknown;
};
/** Модель компонента: объект с одним ключом — именем компонента (docs/project/contracts/format.md, «Запись значений»). */
type Entry = Record<string, Base>;
type Indicator = { anchor: string; content: Entry; gap?: Token };
/** Узел вложенного пресета (docs/project/figma/presets.md, «Описание пресета», «Вложенный пресет»). */
type PresetNode = { ref: Id; axes: Record<string, string>; id?: string; layout?: Layout };
/** Список по оси: `vertical` или `horizontal` (contracts/components/scrollList/README.md, «Поведение»). */
type ScrollAxis = {
  alignment?: string; gap?: Token; position?: string; reversed?: boolean; snapToItem?: boolean;
  children?: Record<string, { component: Entry; viewportFraction?: number }>[];
};
/** Сетка списка: `verticalGrid` или `horizontalGrid` (contracts/components/scrollList/README.md, «Сетка»). */
type ScrollGrid = {
  columns?: Record<string, unknown>; rows?: Record<string, unknown>; rowGap?: Token; columnGap?: Token; snapToItem?: boolean;
  children?: Record<string, { component: Entry; span?: "full" | { count: number } }>[];
};
/** Пейджер: `verticalPager` или `horizontalPager` (contracts/components/scrollList/README.md, «Страницы»). */
type ScrollPager = { gap?: Token; initialPage?: number; children?: Entry[] };
/** Ячейка сетки по месту: строка, столбец, ширина в строках и в колонках. */
type GridPlace = [row: number, column: number, rowSpan: number, columnSpan: number];
/** Деревья состояний `Pressable`: `pressed` и `disabled` по умолчанию — `default` (contracts/components/pressable/definitions/PressableStates.json). */
type States = { default: Entry; pressed: Entry; disabled: Entry };
type Resource = { icon: { name: string; color: string } };
type Remote = { origin: { url: string }; scale: "fit" | "crop"; alignment: string; placeholder?: Resource; error?: Resource };
type Span = { text: { value: string; typography?: string; color?: string; decoration?: string } } | { icon: { name: string; typography?: string; color?: string } };
/** Цвета поля ввода по состояниям: `focused` по умолчанию — `default` (contracts/components/textField/definitions/TextFieldColor.json). */
type FieldColors = { default: Fill; focused?: Fill; disabled: Fill };
type Placeholder = { content: unknown; typography: string; color: FieldColors };
/** Деревья края поля по состояниям: `disabled` — любой компонент (contracts/components/textField/definitions/TextFieldStates.json). */
type FieldStates = { default: Entry; focused?: Entry; disabled: Entry };
type Edge = { content: FieldStates; gap: Token; verticalAlignment: string };
type ClearButton = { visibility: "always" | "whileEditing" | "whileNotEmpty"; gap: Token; button: Base };

/**
 * Компоненты, которые всегда рисуются телом — фреймом без Figma-компонента
 * (docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
 */
const FRAMES = ["Container", "Pressable", "ScrollList"];
/** Компоненты, которые плагин умеет рисовать; остальные пропускаются с предупреждением — и в модели, и на странице Components. */
export const RENDERED = [...FRAMES, "Text", "Image", "Badge", "TextField"];

const DEFAULT_FONT: FontName = { family: "Inter", style: "Regular" };

const ALIGN: Record<string, "MIN" | "CENTER" | "MAX"> = { start: "MIN", top: "MIN", center: "CENTER", end: "MAX", bottom: "MAX" };
const TEXT_ALIGN: Record<string, "LEFT" | "CENTER" | "RIGHT"> = { start: "LEFT", center: "CENTER", end: "RIGHT" };
const DECORATION: Record<string, TextDecoration> = { underline: "UNDERLINE", strikethrough: "STRIKETHROUGH" };
/** Доли смещения картинки по осям для `ImageAlignment`. */
const IMAGE_ALIGN: Record<string, [number, number]> = {
  topStart: [0, 0], topCenter: [0.5, 0], topEnd: [1, 0],
  centerStart: [0, 0.5], center: [0.5, 0.5], centerEnd: [1, 0.5],
  bottomStart: [0, 1], bottomCenter: [0.5, 1], bottomEnd: [1, 1],
};

const BOUND_FIELDS: VariableBindableNodeField[] = [
  "width", "height", "itemSpacing", "counterAxisSpacing", "paddingLeft", "paddingRight", "paddingTop", "paddingBottom",
  "topLeftRadius", "topRightRadius", "bottomLeftRadius", "bottomRightRadius", "minWidth", "maxWidth", "minHeight",
  "maxHeight", "strokeWeight", "gridRowGap", "gridColumnGap",
];

/** Родитель с Auto Layout: дети в потоке. */
function isAuto(parent: BaseNode): boolean {
  return "layoutMode" in parent && parent.layoutMode !== "NONE";
}

/** Имя слоя модели: `<Компонент> · <id>`, без `id` — `<Компонент>` (docs/project/figma/render.md, «Базовая модель»). */
function layerName(name: string, id: string | undefined): string {
  return id ? `${name} · ${id}` : name;
}

/** Хост адреса в зарезервированном домене `.invalid` (RFC 2606): картинка заведомо недоступна (docs/project/figma/render.md, «Изображение»). */
function isUnreachable(url: string): boolean {
  const host = /^[a-z][a-z0-9+.-]*:\/\/([^/?#:]+)/i.exec(url)?.[1].toLowerCase();
  return host !== undefined && (host === "invalid" || host.endsWith(".invalid"));
}

/** Загруженные картинки по адресу за сборку: пресет рисует одну картинку в сотнях вариантов. */
const images = new Map<string, Promise<{ image: Image; size: { width: number; height: number } }>>();

function loadImage(url: string) {
  let loaded = images.get(url);
  if (!loaded) {
    loaded = figma.createImageAsync(url).then(async (image) => ({ image, size: await image.getSizeAsync() }));
    images.set(url, loaded);
  }
  return loaded;
}

/** Вариант значения `oneOf` или `enum`: имя и значение (docs/project/contracts/format.md, «Запись значений»). */
function variant<T = unknown>(value: unknown): [string, T] {
  if (typeof value === "string") return [value, undefined as T];
  const [name, inner] = Object.entries(value as Record<string, unknown>)[0];
  return [name, inner as T];
}

/** Переменные, стили и символы foundation, построенные плагином (docs/project/figma/mapping.md, «Foundation-сущности»). */
export class Tokens {
  private readonly bundle: Bundle;
  private readonly variables: Map<Id, Variable>;
  private readonly textStyles: Map<Id, TextStyle>;
  private readonly effectStyles: Map<Id, EffectStyle>;
  private readonly icons: Map<Id, ComponentNode>;
  private readonly components: Map<Id, ComponentNode | ComponentSetNode>;

  private constructor(
    bundle: Bundle,
    variables: Map<Id, Variable>,
    textStyles: Map<Id, TextStyle>,
    effectStyles: Map<Id, EffectStyle>,
    icons: Map<Id, ComponentNode>,
    components: Map<Id, ComponentNode | ComponentSetNode>,
  ) {
    this.bundle = bundle;
    this.variables = variables;
    this.textStyles = textStyles;
    this.effectStyles = effectStyles;
    this.icons = icons;
    this.components = components;
  }

  /** Компоненты без Figma-компонента в библиотеке, о которых уже предупредили за этот прогон. */
  readonly missing = new Set<Id>();

  /** Величины из файла; если foundation не построен — ошибка. */
  static async load(bundle: Bundle): Promise<Tokens> {
    const byRef = <T extends { getSharedPluginData(namespace: string, key: string): string }>(items: T[]) =>
      new Map(items.filter((item) => ref(item)).map((item) => [ref(item), item]));
    const variables = byRef(await figma.variables.getLocalVariablesAsync());
    if (![...variables.keys()].some((id) => id.startsWith(`${COLOR}#`))) {
      throw new Error("В файле нет переменных foundation: сначала постройте foundation");
    }
    await figma.loadAllPagesAsync();
    const iconPage = figma.root.children.find((page) => ref(page) === ICON);
    // Пресеты — тоже Figma-компоненты библиотеки: вложенные пресеты и значения swap (docs/project/figma/presets.md, «Сборка плагином»).
    const pages = figma.root.children.filter((page) => ["components", "presets"].includes(ref(page, "role")));
    return new Tokens(
      bundle, variables,
      byRef(await figma.getLocalTextStylesAsync()),
      byRef(await figma.getLocalEffectStylesAsync()),
      byRef(iconPage?.findAllWithCriteria({ types: ["COMPONENT"] }) ?? []),
      byRef(pages.flatMap((page) => page.children).filter((n): n is ComponentNode | ComponentSetNode => n.type === "COMPONENT" || n.type === "COMPONENT_SET")),
    );
  }

  variable(contract: Id, name: string): Variable | undefined {
    return this.variables.get(`${contract}#${name}`);
  }

  textStyle(role: string): TextStyle | undefined {
    return this.textStyles.get(`${TYPOGRAPHY}#${role}`);
  }

  effectStyle(level: string): EffectStyle | undefined {
    return this.effectStyles.get(`${ELEVATION}#${level}`);
  }

  icon(name: string): ComponentNode | undefined {
    return this.icons.get(`${ICON}#${name}`);
  }

  /** Figma-компонент библиотеки по идентификатору (docs/project/figma/update.md, «Идентификация объектов»); удалённый вручную не учитывается. */
  library(id: Id): ComponentNode | ComponentSetNode | undefined {
    const node = this.components.get(id);
    return node && !node.removed ? node : undefined;
  }

  /** Figma-компонент, построенный в этом прогоне: пресет становится доступен следующим пресетам. */
  register(id: Id, node: ComponentNode | ComponentSetNode) {
    this.components.set(id, node);
  }

  /** Число величины: вариант шкалы — из первого режима темы, `custom` — его значение. */
  number(contract: Id, token: Token): number {
    if (typeof token !== "string") return token.custom.value;
    return this.bundle.values[contract].modes[0].values[token] as number;
  }

  /** Идентификатор публичного контракта компонента по имени. */
  component(name: string): Id | undefined {
    return Object.keys(this.bundle.contracts).find((id) => id.startsWith("components/") && this.bundle.contracts[id].name === name);
  }
}

/** Слои, найденные при сбросе: ключ — место слоя в модели (`slot`). */
type Kept = Map<string, SceneNode>;

/**
 * Отрисовка одной модели. Слои строятся сразу; раскладка `overlay`, координаты `pinned`, слой наложения и вписывание
 * картинок требуют готовых размеров и выполняются после.
 *
 * Каждый слой помечен местом в модели (`sharedPluginData`, ключ `slot`): `id` модели или путь (`children[1]`, `text`,
 * `icon`). Повторная отрисовка обновляет слой с тем же местом и видом, а не пересоздаёт его: правки в экземплярах
 * Figma-компонентов привязаны к слоям (docs/project/figma/update.md, «Места слоёв»).
 */
export class Renderer {
  private readonly layouts: (() => void)[] = [];
  private readonly placements: (() => void)[] = [];
  private readonly fonts = new Set<string>();
  /** Состояние корня варианта пресета с осью `state` (docs/project/figma/presets.md, «Описание пресета», «Ось `state`»): модель корня и значение оси. */
  private root?: { model: Base; state: string };
  private readonly tokens: Tokens;
  private readonly report: Report;
  private readonly label: string;
  private readonly library: boolean;
  private instances: boolean;

  /**
   * `library` — тело Figma-компонента библиотеки: картинки по адресу не загружаются
   *   (docs/project/figma/mapping.md, «Правила отображения»); у пресета
   *   загружаются (docs/project/figma/presets.md, «Правила пресета»).
   * `instances` — вложенные компоненты рисуются экземплярами; у образца библиотеки — нет, у пресета — да
   * (docs/project/figma/presets.md, «Правила пресета», «Тело читаемо»). Корень, который рисуется в сам Figma-компонент, всегда тело.
   */
  constructor(tokens: Tokens, report: Report, label: string, library = false, instances = !library) {
    this.tokens = tokens;
    this.report = report;
    this.label = label;
    this.library = library;
    this.instances = instances;
  }

  /**
   * Рисует модель последним ребёнком `parent`. Корень из `reuse` с местом `slot` (или `id` модели) обновляется на
   * месте; у образца библиотеки это сам Figma-компонент. `state` — значение оси `state` варианта пресета: корневой
   * `Pressable` рисуется в этом состоянии (docs/project/figma/render.md, «Pressable»).
   */
  async draw(entry: unknown, parent: BaseNode & ChildrenMixin, reuse: Kept, slot = "root", state?: string): Promise<FrameNode | undefined> {
    if (state) this.root = { model: Object.values(entry as Entry)[0], state };
    const node = await this.component(entry as Entry, parent as FrameNode, reuse, "", slot);
    // Размеры вложенных контейнеров overlay нужны родителям, а размеры родителей — растянутым детям.
    for (const layout of [...this.layouts].reverse()) layout();
    for (const layout of this.layouts) layout();
    for (const place of this.placements) place();
    if (node) await this.resolvePaints(node);
    return node;
  }

  /**
   * Заливки с переменными цвета получают значение переменной для своего слоя и привязываются заново. Figma Desktop не
   * пересчитывает значение у текстов и фигур, привязанных через API внутри фрейма с явным режимом коллекции, и рисует
   * заглушку, пока привязку не обновят.
   */
  private async resolvePaints(root: SceneNode) {
    const variables = new Map<string, Variable | null>();
    const resolve = async (paints: readonly Paint[], node: SceneNode): Promise<Paint[] | undefined> => {
      let changed = false;
      const result: Paint[] = [];
      for (const paint of paints) {
        const id = paint.type === "SOLID" ? paint.boundVariables?.color?.id : undefined;
        if (!id) {
          result.push(paint);
          continue;
        }
        if (!variables.has(id)) variables.set(id, await figma.variables.getVariableByIdAsync(id));
        const variable = variables.get(id);
        const value = variable?.resolveForConsumer(node).value as RGBA | undefined;
        if (!variable || !value || typeof value !== "object" || !("r" in value)) {
          result.push(paint);
          continue;
        }
        const solid: SolidPaint = { type: "SOLID", color: { r: value.r, g: value.g, b: value.b }, opacity: value.a ?? 1 };
        result.push(figma.variables.setBoundVariableForPaint(solid, "color", variable));
        changed = true;
      }
      return changed ? result : undefined;
    };
    const nodes = "findAll" in root ? [root, ...root.findAll()] : [root];
    for (const node of nodes) {
      if (node.type === "INSTANCE" || (node.parent && "type" in node.parent && node.parent.type === "BOOLEAN_OPERATION")) continue;
      if (node.type === "TEXT") {
        for (const segment of node.getStyledTextSegments(["fills"])) {
          const paints = await resolve(segment.fills, node);
          if (paints) node.setRangeFills(segment.start, segment.end, paints);
        }
      } else if ("fills" in node && Array.isArray(node.fills)) {
        const paints = await resolve(node.fills, node);
        if (paints) node.fills = paints;
      }
    }
  }

  private warn(at: string, message: string) {
    this.report.warn(`${this.label} › ${at}: ${message}`);
  }

  private async component(entry: Entry, parent: FrameNode, reuse: Kept, path: string, slot: string): Promise<FrameNode | undefined> {
    const [name, model] = Object.entries(entry)[0];
    const at = path ? `${path}/${name}` : name;
    if (name === "preset") return this.preset(model as unknown as PresetNode, parent, reuse, slot, at);
    const contract = this.tokens.component(name);
    if (!contract || !RENDERED.includes(name)) {
      this.warn(at, "компонент не поддерживается и не отрисован");
      return undefined;
    }
    const key = model.id ?? slot;
    const old = reuse.get(key);
    reuse.delete(key);
    if (model.indicators?.length) return this.indicated(name, model, parent, old, path, at, key);
    // `Container`, `Pressable` и `ScrollList` — всегда тело: Figma-компонента у них нет
    // (docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
    // Поле ввода с краями — только телом: края в Figma-компонент не входят (docs/project/figma/render.md, «Поле ввода»).
    if (this.instances && !FRAMES.includes(name) && old?.type !== "COMPONENT" && (name !== "TextField" || this.fieldFits(model))) {
      const node = await this.instance(name, model, contract, parent, old, key, at);
      if (node) return node;
    }
    let frame: FrameNode;
    // Figma-компонент библиотеки — корень своего образца (docs/project/figma/figma-json.md, «Образцы»),
    // в том числе `text/icon` с другим `ref`.
    if (old?.type === "COMPONENT" || (old?.type === "FRAME" && ref(old) === contract)) frame = old as FrameNode;
    else {
      if (old && !old.removed) old.remove();
      frame = figma.createFrame();
    }
    const kept = await this.reset(frame);
    this.place(parent, frame);
    if (frame.type === "FRAME") frame.name = layerName(name, model.id);
    mark(frame, contract);
    mark(frame, model.id ?? "", "id");
    mark(frame, key, "slot");

    if (name === "Container") this.arrangement(frame, model, at);
    else if (name === "ScrollList") frame.layoutMode = variant(model.content)[0].startsWith("horizontal") ? "HORIZONTAL" : "VERTICAL";
    else if (name === "TextField") frame.layoutMode = "HORIZONTAL";
    else {
      frame.layoutMode = "HORIZONTAL";
      frame.primaryAxisAlignItems = name === "Text" ? "MIN" : "CENTER";
      frame.counterAxisAlignItems = name === "Text" ? "MIN" : "CENTER";
    }
    this.layout(frame, model.layout, isAuto(parent), at);
    this.padding(frame, model.padding, at);
    const plain = this.plain(model);
    await this.appearance(frame, plain, at);

    if (name === "Container") await this.children(frame, model, kept, at);
    else if (name === "Pressable") await this.state(frame, model, kept, at);
    else if (name === "ScrollList") await this.scrollList(frame, model, kept, at);
    else if (name === "Text") await this.text(frame, model, kept, at);
    else if (name === "Image") await this.source(frame, model.source, model.layout, true, kept, at);
    else if (name === "Badge") await this.badge(frame, model, kept, at);
    else if (name === "TextField") await this.textField(frame, model, kept, at);
    if (plain.overlay) this.overlay(frame, plain, kept, at);
    for (const leftover of kept.values()) leftover.remove();
    this.collapseEmpty(frame, model.layout);
    return frame;
  }

  /**
   * Экземпляр Figma-компонента библиотеки (docs/project/figma/render.md, «Общие правила»): variant по значениям модели, значения — свойствами
   * и переопределениями слоёв, поля базовой модели — свойствами корня. Если компонента нет или модель требует того,
   * чего в нём нет, возвращает `undefined`, и рисуется тело.
   */
  private async instance(name: string, model: Base, contract: Id, parent: FrameNode, old: SceneNode | undefined, key: string, at: string): Promise<FrameNode | undefined> {
    const [id, values] = this.target(name, model, contract);
    const library = this.tokens.library(id);
    if (!library) {
      if (!this.tokens.missing.has(id)) {
        const figmaName = id.endsWith("#icon") ? "text/icon" : id.split("/").pop();
        this.warn(at, `нет Figma-компонента ${figmaName} на странице Components, все такие элементы нарисованы телом`);
      }
      this.tokens.missing.add(id);
      return undefined;
    }
    if (library.type === "COMPONENT_SET" && "state" in library.componentPropertyDefinitions) values.state ??= "default";
    const main = library.type === "COMPONENT" ? library : library.children.find((c) =>
      c.type === "COMPONENT" && Object.entries(values).every(([k, v]) => c.variantProperties?.[k] === v)) as ComponentNode | undefined;
    const plain = this.plain(model);
    const reason = !main ? `нет variant ${Object.entries(values).map(([k, v]) => `${k}=${v}`).join(", ")}`
      : plain.overlay && !main.children.some((n) => ref(n, "slot") === "overlay") ? "наложение — нет слоя в компоненте"
      : name === "Badge" && model.content !== undefined && variant(model.content)[0] === "image" && variant(variant(model.content)[1])[0] === "remote" ? "картинка по адресу в бейдже"
      : undefined;
    if (!main || reason) {
      this.warn(at, `${reason}, нарисовано телом (docs/project/figma/render.md, «Общие правила»)`);
      return undefined;
    }
    let node: InstanceNode;
    if (old?.type === "INSTANCE") {
      node = old;
      if ((await node.getMainComponentAsync())?.id !== main.id) node.swapComponent(main);
    } else node = main.createInstance();
    try {
      parent.appendChild(node);
      node.name = layerName(name, model.id);
      mark(node, contract);
      mark(node, model.id ?? "", "id");
      mark(node, key, "slot");
      const frame = node as unknown as FrameNode;
      await this.clear(frame);
      this.layout(frame, model.layout, isAuto(parent), at);
      this.padding(frame, model.padding, at);
      await this.appearance(frame, plain, at);
      const kept: Kept = new Map(node.children.filter((n) => ref(n, "slot")).map((n) => [ref(n, "slot"), n]));
      if (name === "Text") await this.text(frame, model, kept, at);
      else if (name === "Image") await this.source(frame, model.source, model.layout, true, kept, at);
      else if (name === "Badge") await this.badge(frame, model, kept, at);
      else if (name === "TextField") await this.textField(frame, model, kept, at);
      if (plain.overlay) this.overlay(frame, plain, kept, at);
      // Слои компонента, которых нет в модели, скрываются: менять состав экземпляра Figma не даёт.
      for (const leftover of kept.values()) leftover.visible = false;
      await this.fixProperties(node);
      this.collapseEmpty(frame, model.layout);
      if (old && old !== node && !old.removed) old.remove();
      return frame;
    } catch (e) {
      node.remove();
      this.warn(at, `экземпляр не построен, нарисовано телом: ${(e as Error).message}`);
      return undefined;
    }
  }

  /**
   * Экземпляр вложенного пресета: variant по `axes`, размеры в родителе — по `layout` узла
   * (docs/project/figma/presets.md, «Описание пресета», «Вложенный пресет»).
   */
  private async preset(data: PresetNode, parent: FrameNode, reuse: Kept, slot: string, at: string): Promise<FrameNode | undefined> {
    const key = data.id ?? slot;
    const old = reuse.get(key);
    reuse.delete(key);
    const name = data.ref.split("/").pop()!;
    const library = this.tokens.library(data.ref);
    const main = library?.type === "COMPONENT_SET"
      ? library.children.find((c) => Object.entries(data.axes).every(([k, v]) => (c as ComponentNode).variantProperties?.[k] === v)) as ComponentNode | undefined
      : library;
    if (!main) {
      this.warn(at, library ? `нет варианта ${Object.entries(data.axes).map(([k, v]) => `${k}=${v}`).join(", ")} пресета ${name}` : `нет пресета ${name} на странице Presets, не отрисован`);
      return undefined;
    }
    let node: InstanceNode;
    if (old?.type === "INSTANCE") {
      node = old;
      if ((await node.getMainComponentAsync())?.id !== main.id) node.swapComponent(main);
    } else node = main.createInstance();
    parent.appendChild(node);
    node.name = layerName(name, data.id);
    mark(node, data.ref);
    mark(node, data.id ?? "", "id");
    mark(node, key, "slot");
    if (data.layout) this.layout(node as unknown as FrameNode, data.layout, isAuto(parent), at);
    if (old && old !== node && !old.removed) old.remove();
    return node as unknown as FrameNode;
  }

  /**
   * Instance swap- и boolean-свойства задаются экземпляру явно: значение слоя, совпавшее со значением компонента, иначе
   * не закрепляется и после правки образца следует за компонентом. Text-свойство не задаётся: оно сбрасывает стили
   * диапазонов (docs/project/figma/update.md, «Правила»).
   */
  private async fixProperties(node: InstanceNode) {
    const values: { [key: string]: string | boolean } = {};
    for (const layer of node.children) {
      const references = layer.componentPropertyReferences ?? {};
      if (references.mainComponent && layer.type === "INSTANCE") {
        const main = await layer.getMainComponentAsync();
        if (main) values[references.mainComponent] = main.id;
      }
      if (references.visible) values[references.visible] = layer.visible;
    }
    if (Object.keys(values).length) node.setProperties(values);
  }

  /**
   * Figma-компонент и значения его variant-свойств для модели (docs/project/figma/mapping.md, «Правила отображения»;
   * docs/project/figma/render.md, «Текст с символами»).
   */
  private target(name: string, model: Base, contract: Id): [Id, Record<string, string>] {
    if (name === "Image") return [contract, { source: variant(model.source)[0] }];
    if (name === "Badge") return [contract, { content: model.content === undefined ? "none" : variant(model.content)[0] }];
    if (name === "TextField") return [contract, { filled: String(this.fieldText(model).length > 0), state: this.active(model) }];
    const [kind, value] = variant<{ spans: Span[] }>(model.content);
    const spans = kind === "rich" ? value.spans : [];
    const edge = spans.length > 1 && ("icon" in spans[0] || "icon" in spans[spans.length - 1]);
    return [edge ? `${contract}#icon` : contract, {}];
  }

  /** Пустой фрейм Auto Layout в Figma не сжимается: при `hug` его размер — сумма отступов, как на платформах. */
  private collapseEmpty(frame: FrameNode, layout: Layout) {
    if (frame.layoutMode === "NONE" || frame.children.some((n) => !("layoutPositioning" in n) || n.layoutPositioning === "AUTO")) return;
    const width = layout.width.sizing === "hug" ? Math.max(frame.paddingLeft + frame.paddingRight, 0.01) : frame.width;
    const height = layout.height.sizing === "hug" ? Math.max(frame.paddingTop + frame.paddingBottom, 0.01) : frame.height;
    if (width === frame.width && height === frame.height) return;
    const sizing = [frame.layoutSizingHorizontal, frame.layoutSizingVertical] as const;
    frame.resize(width, height);
    // Растянутое измерение остаётся растянутым.
    if (sizing[0] === "FILL") frame.layoutSizingHorizontal = "FILL";
    if (sizing[1] === "FILL") frame.layoutSizingVertical = "FILL";
  }

  /** Сбрасывает свойства слоя; возвращает дочерние слои по месту в модели, слои без места удаляет. */
  private async reset(frame: FrameNode): Promise<Kept> {
    const kept: Kept = new Map();
    for (const child of [...frame.children]) {
      const slot = ref(child, "slot");
      if (slot && !kept.has(slot)) kept.set(slot, child);
      else child.remove();
    }
    // Из `GRID` с ячейками на местах Figma не переключает раскладку («Cannot delete occupied row/column»): сохранённые
    // ячейки выносятся к родителю с шириной 1, место в сетке им задаёт отрисовка (docs/project/figma/render.md, «Список»).
    if (frame.layoutMode === "GRID" && frame.parent && "appendChild" in frame.parent) {
      for (const child of kept.values()) {
        if ("gridRowSpan" in child) {
          child.gridRowSpan = 1;
          child.gridColumnSpan = 1;
        }
        frame.parent.appendChild(child);
      }
    }
    await this.clear(frame);
    frame.layoutMode = "NONE";
    return kept;
  }

  /** Сбрасывает оформление и ограничения размера корня: значения задаёт модель. */
  private async clear(frame: FrameNode) {
    for (const field of BOUND_FIELDS) {
      if (frame.boundVariables?.[field as keyof typeof frame.boundVariables]) frame.setBoundVariable(field, null);
    }
    await frame.setEffectStyleIdAsync("");
    frame.fills = [];
    frame.strokes = [];
    frame.effects = [];
    frame.cornerRadius = 0;
    frame.clipsContent = false;
    if (frame.layoutMode !== "NONE") frame.minWidth = frame.maxWidth = frame.minHeight = frame.maxHeight = null;
  }

  /**
   * Кладёт корень последним ребёнком родителя. Figma-компонент, уже лежащий в родителе, не перекладывается: порядок
   * variant в Component Set не важен, а каждое перекладывание пересчитывает свойства всего набора.
   */
  private place(parent: BaseNode & ChildrenMixin, node: SceneNode) {
    if (node.type === "COMPONENT" && node.parent === parent) return;
    parent.appendChild(node);
  }

  /** Добавляет слой в корень; у экземпляра и внутри него слои уже на месте, а менять их порядок Figma не даёт. */
  private attach(frame: FrameNode, node: SceneNode, first = false) {
    for (let at: BaseNode | null = frame; at && at.type !== "PAGE"; at = at.parent) if (at.type === "INSTANCE") return;
    if (first) frame.insertChild(0, node);
    else frame.appendChild(node);
  }

  /** Слой с местом `slot`: прежний того же вида или новый (docs/project/figma/update.md, «Места слоёв»). */
  private take<T extends SceneNode>(kept: Kept, slot: string, type: T["type"], create: () => T): T {
    const old = kept.get(slot);
    kept.delete(slot);
    let node: T;
    if (old?.type === type) node = old as T;
    else {
      old?.remove();
      node = create();
    }
    mark(node, slot, "slot");
    node.visible = true;
    return node;
  }

  /** Число величины и привязка поля слоя к переменной варианта шкалы (docs/project/figma/render.md, «Общие правила»). */
  private assign(node: SceneNode, field: VariableBindableNodeField, contract: Id, token: Token, at: string) {
    const value = this.tokens.number(contract, token);
    if (field === "width") (node as FrameNode).resize(value, (node as FrameNode).height);
    else if (field === "height") (node as FrameNode).resize((node as FrameNode).width, value);
    else (node as unknown as Record<string, number>)[field] = value;
    if (typeof token !== "string") return;
    const variable = this.tokens.variable(contract, token);
    if (variable) node.setBoundVariable(field, variable);
    else this.warn(at, `нет переменной ${contract.split("/").pop()}#${token}`);
  }

  private paint(color: Color, at: string): SolidPaint {
    if (typeof color !== "string") {
      const { r, g, b, a } = rgba(color.custom.light);
      return { type: "SOLID", color: { r, g, b }, opacity: a };
    }
    const paint: SolidPaint = { type: "SOLID", color: { r: 0.5, g: 0.5, b: 0.5 } };
    const variable = this.tokens.variable(COLOR, color);
    if (variable) return figma.variables.setBoundVariableForPaint(paint, "color", variable);
    this.warn(at, `нет переменной color/${color}`);
    return paint;
  }

  /** Цвет тени `custom` с ролью — переменная роли (docs/project/figma/render.md, «Общие правила»). */
  private shadowColor(shadow: DropShadowEffect, role: string, at: string): Effect {
    const variable = this.tokens.variable(COLOR, role);
    if (variable) return figma.variables.setBoundVariableForEffect(shadow, "color", variable);
    this.warn(at, `нет переменной color/${role}`);
    return shadow;
  }

  // Базовая модель (docs/project/figma/render.md, «Базовая модель»).

  private layout(frame: FrameNode, layout: Layout, parentAuto: boolean, at: string) {
    const flow = layout.position === "flow";
    for (const [axis, dimension] of [["Horizontal", layout.width], ["Vertical", layout.height]] as const) {
      const sizing = `layoutSizing${axis}` as const;
      const [kind, token] = variant<Token>(dimension.sizing);
      if (kind === "fixed") {
        if (frame.layoutMode !== "NONE" || parentAuto) frame[sizing] = "FIXED";
        this.assign(frame, axis === "Horizontal" ? "width" : "height", SIZE, token, at);
      } else if (kind === "hug") {
        if (frame.layoutMode !== "NONE") frame[sizing] = "HUG";
      } else if (parentAuto && flow) {
        frame[sizing] = "FILL";
      }
      for (const bound of ["min", "max"] as const) {
        const value = dimension[bound];
        if (value === undefined) continue;
        const field = `${bound}${axis === "Horizontal" ? "Width" : "Height"}` as const;
        try {
          this.assign(frame, field, SIZE, value, at);
        } catch (e) {
          this.warn(at, `${field} не задан: ${(e as Error).message}`);
        }
      }
    }
    if (parentAuto) frame.layoutPositioning = flow ? "AUTO" : "ABSOLUTE";
    if (typeof layout.position === "object") {
      const pinned = layout.position.pinned;
      this.placements.push(() => this.pin(frame, pinned));
    }
  }

  /** Координаты закреплённого слоя по краям родителя (docs/project/figma/render.md, «Базовая модель»). */
  private pin(frame: FrameNode, pinned: Pinned) {
    const parent = frame.parent as FrameNode;
    const content = pinned.relativeTo === "content";
    // У родителя overlay (без Auto Layout) отступы не в полях фрейма, а в метке `padding` (docs/project/figma/render.md, «Базовая модель»).
    const marked = parent.layoutMode === "NONE" ? JSON.parse(ref(parent, "padding") || "{}") as Record<string, number> : undefined;
    const pad = !content ? { start: 0, end: 0, top: 0, bottom: 0 }
      : marked ? { start: marked.start ?? 0, end: marked.end ?? 0, top: marked.top ?? 0, bottom: marked.bottom ?? 0 }
      : { start: parent.paddingLeft, end: parent.paddingRight, top: parent.paddingTop, bottom: parent.paddingBottom };
    const axis = (pin: Pin, size: number, length: number, near: "start" | "top", far: "end" | "bottom") => {
      const [kind, value] = variant<Record<string, Token>>(pin);
      const offset = (token: Token) => this.tokens.number(SPACING, token);
      if (kind === "stretch") {
        const start = pad[near] + offset(value[near]);
        return { position: start, length: Math.max(size - start - pad[far] - offset(value[far]), 0.01), constraint: "STRETCH" as const };
      }
      const shift = offset(value.offset);
      if (kind === near) return { position: pad[near] + shift, length, constraint: "MIN" as const };
      if (kind === far) return { position: size - pad[far] - shift - length, length, constraint: "MAX" as const };
      return { position: (size - length) / 2 + shift, length, constraint: "CENTER" as const };
    };
    const h = axis(pinned.horizontal, parent.width, frame.width, "start", "end");
    const v = axis(pinned.vertical, parent.height, frame.height, "top", "bottom");
    if (h.constraint === "STRETCH" || v.constraint === "STRETCH") frame.resize(h.length, v.length);
    frame.x = h.position;
    frame.y = v.position;
    frame.constraints = { horizontal: h.constraint, vertical: v.constraint };
  }

  private padding(frame: FrameNode, padding: Record<string, unknown>, at: string) {
    const [kind, value] = variant<Record<string, Token> | Token>(padding);
    const sides: Record<string, Token> =
      kind === "all" ? { start: value as Token, top: value as Token, end: value as Token, bottom: value as Token }
      : kind === "symmetric" ? (({ horizontal, vertical }) => ({ start: horizontal, end: horizontal, top: vertical, bottom: vertical }))(value as Record<string, Token>)
      : value as Record<string, Token>;
    if (frame.layoutMode === "NONE") {
      // У фрейма без Auto Layout поля не действуют: их учитывает раскладка overlay.
      mark(frame, JSON.stringify(Object.fromEntries(Object.entries(sides).map(([side, token]) => [side, this.tokens.number(SPACING, token)]))), "padding");
      return;
    }
    this.assign(frame, "paddingLeft", SPACING, sides.start, at);
    this.assign(frame, "paddingRight", SPACING, sides.end, at);
    this.assign(frame, "paddingTop", SPACING, sides.top, at);
    this.assign(frame, "paddingBottom", SPACING, sides.bottom, at);
  }

  /**
   * Оформление показанного состояния: `default`, для `selectable` — по `selected`, у `Pressable` с `enabled = false` —
   * `disabled` (docs/project/figma/render.md, «Общие правила»), у корня варианта пресета — по оси `state`
   * (docs/project/figma/render.md, «Pressable»).
   */
  private plain(model: Base): Plain {
    const [kind, value] = variant<Record<string, Record<string, Plain>>>(model.appearance);
    if (kind === "plain") return value as unknown as Plain;
    if (kind === "selectable") return (model.selected ? value.selected : value.unselected).default;
    return value[this.active(model)] as unknown as Plain;
  }

  /**
   * Активное состояние `Pressable` и `TextField`: значение оси `state` у корня варианта пресета или variant
   * Figma-компонента, иначе по `enabled`; фокус в статичной модели не рисуется (docs/project/figma/render.md, «Общие правила»).
   */
  private active(model: Base): string {
    if (this.root?.model === model) return this.root.state;
    return model.enabled === false ? "disabled" : "default";
  }

  private async appearance(frame: FrameNode, plain: Plain, at: string) {
    if (plain.background) frame.fills = [this.paint(plain.background.solid, at)];
    if (plain.shadow) {
      const [kind, custom] = variant<{ value: ElevationStyle }>(plain.shadow);
      if (kind === "custom") {
        const value = custom.value;
        const shadow: DropShadowEffect = {
          type: "DROP_SHADOW", visible: true, blendMode: "NORMAL", showShadowBehindNode: false,
          color: typeof value.color === "string" ? { r: 0, g: 0, b: 0, a: 1 } : rgba(value.color.custom.light),
          offset: { x: value.offsetX, y: value.offsetY }, radius: value.blur, spread: value.spread ?? 0,
        };
        frame.effects = [typeof value.color === "string" ? this.shadowColor(shadow, value.color, at) : shadow];
      } else {
        const style = this.tokens.effectStyle(kind);
        if (style) await frame.setEffectStyleIdAsync(style.id);
        else this.warn(at, `нет стиля elevation/${kind}`);
      }
    }
    if (plain.cornerRadius) this.radius(frame, plain.cornerRadius, at);
    if (plain.stroke) {
      frame.strokes = [this.paint(plain.stroke.color, at)];
      frame.strokeAlign = "INSIDE";
      this.assign(frame, "strokeWeight", BORDER_WIDTH, plain.stroke.width, at);
    }
    frame.clipsContent = plain.clip;
  }

  private radius(node: FrameNode | RectangleNode, token: Token, at: string) {
    for (const field of ["topLeftRadius", "topRightRadius", "bottomLeftRadius", "bottomRightRadius"] as const) {
      this.assign(node, field, CORNER_RADIUS, token, at);
    }
  }

  /** Наложение — верхний слой корня поверх детей (docs/project/figma/render.md, «Базовая модель»). */
  private overlay(frame: FrameNode, plain: Plain, kept: Kept, at: string) {
    const layer = this.take(kept, "overlay", "RECTANGLE", () => figma.createRectangle());
    this.attach(frame, layer);
    layer.name = "overlay";
    mark(layer, "overlay", "role");
    if (frame.layoutMode !== "NONE") layer.layoutPositioning = "ABSOLUTE";
    layer.fills = [this.paint(plain.overlay!.solid, at)];
    if (plain.cornerRadius) this.radius(layer, plain.cornerRadius, at);
    this.placements.push(() => {
      layer.x = 0;
      layer.y = 0;
      layer.resize(Math.max(frame.width, 0.01), Math.max(frame.height, 0.01));
      layer.constraints = { horizontal: "STRETCH", vertical: "STRETCH" };
    });
  }

  /**
   * Носитель и индикаторы во фрейме-обёртке с Auto Layout: обёртка повторяет размер носителя и занимает его место у
   * родителя, фреймы-якоря индикаторов и маска выреза лежат в ней с абсолютной позицией. Носитель — во фрейме `carrier` без
   * обрезки: маска Figma не режет фрейм с `clipsContent` (docs/project/figma/render.md, «Слои индикаторов»).
   */
  private async indicated(name: string, model: Base, parent: FrameNode, old: SceneNode | undefined, path: string, at: string, key: string): Promise<FrameNode | undefined> {
    let wrapper: FrameNode;
    // Корень варианта пресета с индикаторами — сам Figma-компонент: он и есть обёртка.
    if (old?.type === "COMPONENT" || (old?.type === "FRAME" && ref(old, "role") === "indicators")) wrapper = old as FrameNode;
    else {
      // Носитель, нарисованный раньше без индикаторов, переиспользуется внутри обёртки.
      wrapper = figma.createFrame();
      if (old) {
        const carrier = figma.createFrame();
        wrapper.appendChild(carrier);
        mark(carrier, "carrier", "slot");
        carrier.appendChild(old);
      }
    }
    const kept = await this.reset(wrapper);
    this.place(parent, wrapper);
    // Имя варианта пресета задаёт сборка пресетов: вариант с именем не по осям ломает Component Set.
    if ((wrapper as SceneNode).type !== "COMPONENT") wrapper.name = `${name} indicators`;
    mark(wrapper, "indicators", "role");
    mark(wrapper, model.id ?? "", "id");
    mark(wrapper, key, "slot");
    const flow: Layout = { ...model.layout, position: "flow" };
    const slot = this.take(kept, "carrier", "FRAME", () => figma.createFrame());
    const carrierKept = await this.reset(slot);
    wrapper.appendChild(slot);
    slot.name = "carrier";
    mark(slot, "carrier", "role");
    for (const [frame, layout, parentAuto] of [[wrapper, model.layout, isAuto(parent)], [slot, flow, true]] as const) {
      frame.layoutMode = "HORIZONTAL";
      frame.itemSpacing = 0;
      frame.paddingLeft = frame.paddingRight = frame.paddingTop = frame.paddingBottom = 0;
      this.layout(frame, layout, parentAuto, at);
    }
    const carrier = await this.component({ [name]: { ...model, indicators: undefined, layout: flow } }, slot, carrierKept, path, key);
    for (const leftover of carrierKept.values()) leftover.remove();
    const placed: [FrameNode, FrameNode, Indicator][] = [];
    for (const [index, indicator] of (model.indicators as Indicator[]).entries()) {
      const slotKey = `indicators[${index}]`;
      const key = Object.values(indicator.content)[0].id ?? slotKey;
      const anchor = await this.anchor(wrapper, kept, key);
      const node = await this.component(indicator.content, anchor.frame, anchor.kept, `${at}.indicators[${index}]`, slotKey);
      for (const leftover of anchor.kept.values()) leftover.remove();
      if (!node) {
        anchor.frame.remove();
        continue;
      }
      node.layoutPositioning = "AUTO";
      placed.push([anchor.frame, node, indicator]);
    }
    for (const leftover of kept.values()) leftover.remove();
    if (carrier) this.placements.push(() => this.cutout(wrapper, carrier, placed, at));
    return wrapper;
  }

  /**
   * Фрейм-якорь индикатора — Auto Layout 0×0 с выравниванием по центру: держит центр индикатора на точке угла, когда
   * содержимое индикатора меняется. Индикатор обёртки, нарисованной без фреймов-якорей, переносится во фрейм-якорь
   * (docs/project/figma/render.md, «Слои индикаторов»).
   */
  private async anchor(wrapper: FrameNode, kept: Kept, key: string): Promise<{ frame: FrameNode; kept: Kept }> {
    const old = kept.get(key);
    kept.delete(key);
    let frame: FrameNode;
    let inner: Kept;
    if (old?.type === "FRAME" && ref(old, "role") === "anchor") {
      frame = old;
      inner = await this.reset(frame);
    } else {
      frame = figma.createFrame();
      inner = new Map();
      if (old) inner.set(key, old);
    }
    wrapper.appendChild(frame);
    frame.name = "anchor";
    mark(frame, "anchor", "role");
    mark(frame, key, "slot");
    frame.fills = [];
    frame.clipsContent = false;
    frame.layoutMode = "HORIZONTAL";
    frame.primaryAxisAlignItems = frame.counterAxisAlignItems = "CENTER";
    frame.primaryAxisSizingMode = frame.counterAxisSizingMode = "FIXED";
    frame.itemSpacing = 0;
    frame.paddingLeft = frame.paddingRight = frame.paddingTop = frame.paddingBottom = 0;
    // Figma хранит нулевой размер как 0.0001.
    frame.resize(0, 0);
    frame.layoutPositioning = "ABSOLUTE";
    return { frame, kept: inner };
  }

  /**
   * Центры фреймов-якорей индикаторов — в точках углов носителя, маска — прямоугольник с запасом минус формы индикаторов, расширенные
   * на `gap`. Маска режет слои над собой: индикаторы с вырезом лежат под ней и видны сквозь вырез, без выреза — над
   * носителем.
   */
  private cutout(wrapper: FrameNode, carrier: FrameNode, placed: [FrameNode, FrameNode, Indicator][], at: string) {
    const cuts: { x: number; y: number; width: number; height: number; radii: number[]; constraints: Constraints }[] = [];
    const below: FrameNode[] = [];
    for (const [holder, node, { anchor, gap }] of placed) {
      const end = anchor.endsWith("End");
      const bottom = anchor.startsWith("bottom");
      const corner = `${bottom ? "bottom" : "top"}${end ? "Right" : "Left"}Radius` as const;
      // Середина дуги скругления под 45°; у прямого угла — вершина.
      const inset = Math.min(carrier[corner], carrier.width / 2, carrier.height / 2) * (1 - Math.SQRT1_2);
      const cx = end ? carrier.width - inset : inset;
      const cy = bottom ? carrier.height - inset : inset;
      holder.x = cx - holder.width / 2;
      holder.y = cy - holder.height / 2;
      holder.constraints = { horizontal: end ? "MAX" : "MIN", vertical: bottom ? "MAX" : "MIN" };
      if (gap === undefined) {
        wrapper.appendChild(holder);
        continue;
      }
      const g = this.tokens.number(SPACING, gap);
      const radii = [node.topLeftRadius, node.topRightRadius, node.bottomRightRadius, node.bottomLeftRadius].map((r) => r + g);
      const [x, y] = [cx - node.width / 2, cy - node.height / 2];
      cuts.push({ x: x - g, y: y - g, width: node.width + 2 * g, height: node.height + 2 * g, radii, constraints: holder.constraints });
      wrapper.insertChild(below.length, holder);
      below.push(holder);
    }
    if (!cuts.length) return;
    // Запас маски — всё, что рисуют носитель и индикаторы, включая тень.
    const [ox, oy] = [wrapper.absoluteTransform[0][2], wrapper.absoluteTransform[1][2]];
    const boxes = [carrier, ...placed.map(([, node]) => node)].map((n) => n.absoluteRenderBounds ?? n.absoluteBoundingBox).filter((b): b is Rect => b !== null);
    const left = Math.min(...boxes.map((b) => b.x)) - ox - 1;
    const top = Math.min(...boxes.map((b) => b.y)) - oy - 1;
    const right = Math.max(...boxes.map((b) => b.x + b.width)) - ox + 1;
    const bottom = Math.max(...boxes.map((b) => b.y + b.height)) - oy + 1;
    const shapes: RectangleNode[] = [];
    try {
      const shape = (x: number, y: number, width: number, height: number) => {
        const rect = figma.createRectangle();
        shapes.push(rect);
        rect.x = x;
        rect.y = y;
        rect.resize(Math.max(width, 0.01), Math.max(height, 0.01));
        rect.fills = [{ type: "SOLID", color: { r: 0, g: 0, b: 0 } }];
        return rect;
      };
      const base = shape(left, top, right - left, bottom - top);
      base.name = "area";
      base.constraints = { horizontal: "STRETCH", vertical: "STRETCH" };
      for (const cut of cuts) {
        const rect = shape(cut.x, cut.y, cut.width, cut.height);
        rect.name = "cut";
        [rect.topLeftRadius, rect.topRightRadius, rect.bottomRightRadius, rect.bottomLeftRadius] = cut.radii;
        // Вырез переезжает вместе с углом, как индикатор.
        rect.constraints = cut.constraints;
      }
      // Маска — фрейм с булевой операцией: у булевой операции нет констрейнтов, а фрейм растягивается вместе с
      // обёрткой, и вырезы внутри едут за своими углами.
      const mask = figma.createFrame();
      wrapper.insertChild(below.length, mask);
      mask.layoutPositioning = "ABSOLUTE";
      mask.name = "cutout";
      mask.fills = [];
      mask.clipsContent = false;
      mask.x = left;
      mask.y = top;
      mask.resize(right - left, bottom - top);
      for (const rect of shapes) {
        mask.appendChild(rect);
        rect.x -= left;
        rect.y -= top;
      }
      figma.subtract(shapes, mask).name = "shape";
      mask.constraints = { horizontal: "STRETCH", vertical: "STRETCH" };
      mask.isMask = true;
    } catch (e) {
      for (const rect of shapes) if (!rect.removed) rect.remove();
      wrapper.findChild((n) => n.name === "cutout")?.remove();
      for (const node of below) wrapper.appendChild(node);
      this.warn(at, `вырез не построен, индикаторы нарисованы поверх носителя: ${(e as Error).message}`);
    }
  }

  // Контейнер (docs/project/figma/render.md, «Контейнер»).

  private arrangement(frame: FrameNode, model: Base, at: string) {
    const [kind, value] = variant<Record<string, unknown>>(model.arrangement);
    if (kind === "overlay") return;
    frame.layoutMode = kind.startsWith("horizontal") ? "HORIZONTAL" : "VERTICAL";
    const wrap = kind.endsWith("Wrap");
    frame.layoutWrap = "NO_WRAP";
    if (wrap) {
      try {
        frame.layoutWrap = "WRAP";
      } catch (e) {
        this.warn(at, `перенос строк не поддерживается Figma, контейнер без переноса: ${(e as Error).message}`);
      }
    }
    const alignment = value.alignment as string;
    if (alignment === "baseline") {
      try {
        frame.counterAxisAlignItems = "BASELINE";
        if (frame.counterAxisAlignItems !== "BASELINE") throw new Error("значение не сохранилось");
      } catch (e) {
        frame.counterAxisAlignItems = "MIN";
        this.warn(at, `выравнивание по базовой линии заменено на MIN: ${(e as Error).message}`);
      }
    } else {
      frame.counterAxisAlignItems = ALIGN[alignment];
    }
    const [distribution, packed] = variant<{ gap: Token; position: string }>(value.distribution);
    if (distribution === "packed") {
      this.assign(frame, "itemSpacing", SPACING, packed.gap, at);
      frame.primaryAxisAlignItems = ALIGN[packed.position];
    } else {
      frame.itemSpacing = 0;
      frame.primaryAxisAlignItems = "SPACE_BETWEEN";
    }
    if (wrap && frame.layoutWrap === "WRAP") {
      const [lines, linePacked] = variant<{ gap: Token }>(value.lineDistribution);
      if (lines === "packed") {
        frame.counterAxisAlignContent = "AUTO";
        this.assign(frame, "counterAxisSpacing", SPACING, linePacked.gap, at);
      } else {
        frame.counterAxisAlignContent = "SPACE_BETWEEN";
      }
    }
  }

  /**
   * Дерево активного состояния `Pressable`: `pressed` и `disabled` без своих деревьев дополнены копией `default`
   * (docs/project/figma/render.md, «Общие правила»); `pressed` в статичной модели не рисуется, только у корня варианта
   * пресета с осью `state` (docs/project/figma/render.md, «Pressable»). Место дерева — `state` при любом состоянии: слой
   * переиспользуется при смене состояния, узлы с одинаковым `id` сохраняют имя слоя.
   */
  private async state(frame: FrameNode, model: Base, kept: Kept, at: string) {
    const states = model.states as States;
    const active = this.active(model) as keyof States;
    await this.component(states[active], frame, kept, `${at}.states.${active}`, "state");
  }

  private async children(frame: FrameNode, model: Base, kept: Kept, at: string) {
    const children = (model.children as Entry[] | undefined) ?? [];
    const drawn: [FrameNode, Base][] = [];
    for (const [index, child] of children.entries()) {
      const node = await this.component(child, frame, kept, `${at}.children[${index}]`, `children[${index}]`);
      if (node) drawn.push([node, Object.values(child)[0]]);
    }
    const [kind, value] = variant<{ horizontal: string; vertical: string }>(model.arrangement);
    if (kind === "overlay") this.layouts.push(() => this.overlayLayout(frame, model.layout, value, drawn));
  }

  // Список (docs/project/figma/render.md, «Список»).

  /**
   * Окно — корень: поля базовой модели, обрезка, метки `content`, `reversed`, `snapToItem`. Внутри — фрейм содержимого
   * `content` с `contentPadding` и `gap`: поперёк оси на всё окно, вдоль оси — по элементам. Каждый элемент — фрейм
   * ячейки с видом элемента (`header` или `item`) и компонентом внутри; при `reversed` слои ячеек идут в обратном порядке.
   */
  private async scrollList(frame: FrameNode, model: Base, kept: Kept, at: string) {
    const [kind, axis] = variant<ScrollAxis>(model.content);
    if (kind.endsWith("Grid")) return this.scrollGrid(frame, model, kind, axis as ScrollGrid, kept, at);
    if (kind.endsWith("Pager")) return this.scrollPager(frame, model, kind, axis as ScrollPager, kept, at);
    const vertical = kind === "vertical";
    const along = vertical ? "layoutSizingVertical" : "layoutSizingHorizontal";
    const across = vertical ? "layoutSizingHorizontal" : "layoutSizingVertical";
    const reversed = axis.reversed === true;
    frame.clipsContent = true;
    frame.primaryAxisAlignItems = ALIGN[axis.position ?? (vertical ? "top" : "start")];
    frame.counterAxisAlignItems = "MIN";
    mark(frame, kind, "content");
    mark(frame, reversed ? "true" : "", "reversed");
    mark(frame, axis.snapToItem ? "true" : "", "snapToItem");
    mark(frame, "", "adaptive");
    mark(frame, "", "initialPage");

    const content = this.take(kept, "content", "FRAME", () => figma.createFrame());
    const inner = await this.reset(content);
    frame.appendChild(content);
    content.name = "content";
    content.fills = [];
    content.layoutMode = frame.layoutMode;
    content.counterAxisAlignItems = "MIN";
    content.primaryAxisAlignItems = "MIN";
    this.padding(content, model.contentPadding as Record<string, unknown>, `${at}.contentPadding`);
    this.assign(content, "itemSpacing", SPACING, axis.gap ?? "zero", `${at}.content.${kind}.gap`);
    content.layoutPositioning = "AUTO";
    content[along] = "HUG";
    content[across] = frame[across] === "HUG" ? "HUG" : "FILL";

    const cells: [FrameNode, number][] = [];
    const children = axis.children ?? [];
    const order = reversed ? [...children.keys()].reverse() : [...children.keys()];
    for (const index of order) {
      const [element, data] = variant<{ component: Entry; viewportFraction?: number }>(children[index]);
      const path = `${at}.content.${kind}.children[${index}].${element}`;
      const cell = this.take(inner, `children[${index}]`, "FRAME", () => figma.createFrame());
      const cellKept = await this.reset(cell);
      content.appendChild(cell);
      cell.name = element;
      cell.fills = [];
      mark(cell, element, "element");
      mark(cell, data.viewportFraction !== undefined ? String(data.viewportFraction) : "", "viewportFraction");
      mark(cell, "", "span");
      cell.layoutMode = frame.layoutMode;
      cell.primaryAxisAlignItems = "MIN";
      cell.counterAxisAlignItems = ALIGN[axis.alignment ?? (vertical ? "start" : "top")];
      cell.layoutPositioning = "AUTO";
      cell[along] = "HUG";
      // Поперёк оси ячейка — на всё содержимое: при `hug` окна FILL тянет ячейки по самой большой (docs/project/figma/render.md, «Список»).
      cell[across] = "FILL";
      await this.component(data.component, cell, cellKept, path, "component");
      for (const leftover of cellKept.values()) leftover.remove();
      if (data.viewportFraction !== undefined) cells.push([cell, data.viewportFraction]);
    }
    for (const leftover of inner.values()) leftover.remove();
    this.collapseEmpty(content, { width: { sizing: "hug" }, height: { sizing: "hug" }, position: "flow" });
    this.layouts.push(() => this.scrollLayout(frame, content, cells, vertical, reversed, axis.position, model.layout, at));
  }

  /**
   * Сетка (docs/project/figma/render.md, «Список»): содержимое — Auto Layout `GRID` с промежутками `Spacing`, ячейки расставлены
   * явно (`MANUAL`). Число адаптивных колонок (строк) и расстановка известны только после раскладки окна.
   */
  private async scrollGrid(frame: FrameNode, model: Base, kind: string, grid: ScrollGrid, kept: Kept, at: string) {
    const vertical = kind === "verticalGrid";
    const along = vertical ? "layoutSizingVertical" : "layoutSizingHorizontal";
    const across = vertical ? "layoutSizingHorizontal" : "layoutSizingVertical";
    const [tracks, size] = variant<number | Token>((vertical ? grid.columns : grid.rows) ?? { fixed: 1 });
    frame.clipsContent = true;
    frame.primaryAxisAlignItems = "MIN";
    frame.counterAxisAlignItems = "MIN";
    mark(frame, kind, "content");
    mark(frame, "", "reversed");
    mark(frame, !vertical && grid.snapToItem ? "true" : "", "snapToItem");
    mark(frame, tracks === "adaptive" ? JSON.stringify(size) : "", "adaptive");
    mark(frame, "", "initialPage");

    const content = this.take(kept, "content", "FRAME", () => figma.createFrame());
    const inner = await this.reset(content);
    frame.appendChild(content);
    content.name = "content";
    content.fills = [];
    content.layoutMode = "GRID";
    content.gridAutoTracks = "NONE";
    content.gridItemsPositioning = "MANUAL";
    this.padding(content, model.contentPadding as Record<string, unknown>, `${at}.contentPadding`);
    this.assign(content, "gridRowGap", SPACING, grid.rowGap ?? "zero", `${at}.content.${kind}.rowGap`);
    this.assign(content, "gridColumnGap", SPACING, grid.columnGap ?? "zero", `${at}.content.${kind}.columnGap`);
    content.layoutPositioning = "AUTO";
    // До раскладки ячейки стоят по одной в строке (столбце); место каждой задаёт `gridLayout`.
    const children = grid.children ?? [];
    const count = Math.max(children.length, 1);
    content.gridColumnCount = vertical ? 1 : count;
    content.gridRowCount = vertical ? count : 1;

    const cells: [FrameNode, string, number | "full"][] = [];
    for (const [index, child] of children.entries()) {
      const [element, data] = variant<{ component: Entry; span?: "full" | { count: number } }>(child);
      const path = `${at}.content.${kind}.children[${index}].${element}`;
      const cell = this.take(inner, `children[${index}]`, "FRAME", () => figma.createFrame());
      const cellKept = await this.reset(cell);
      content.appendChildAt(cell, vertical ? index : 0, vertical ? 0 : index);
      cell.name = element;
      cell.fills = [];
      const span = element === "header" || data.span === "full" ? "full" : (data.span?.count ?? 1);
      if (typeof span === "number" && span < 1) this.warn(path, `span ${span} меньше 1, нарисован как 1`);
      mark(cell, element, "element");
      mark(cell, "", "viewportFraction");
      mark(cell, element === "item" && span !== 1 ? String(span) : "", "span");
      cell.layoutMode = vertical ? "VERTICAL" : "HORIZONTAL";
      cell.primaryAxisAlignItems = "MIN";
      cell.counterAxisAlignItems = "MIN";
      cell.layoutPositioning = "AUTO";
      cell[along] = "HUG";
      cell[across] = "FILL";
      await this.component(data.component, cell, cellKept, path, "component");
      for (const leftover of cellKept.values()) leftover.remove();
      cells.push([cell, element, span]);
    }
    for (const leftover of inner.values()) leftover.remove();
    content[along] = "HUG";
    content[across] = frame[across] === "HUG" ? "HUG" : "FILL";
    this.collapseEmpty(content, { width: { sizing: "hug" }, height: { sizing: "hug" }, position: "flow" });
    if (tracks === "fixed" && !((size as number) >= 1)) this.warn(at, `${vertical ? "columns" : "rows"} ${size} меньше 1, нарисовано как 1`);
    const fixed = tracks === "fixed" ? Math.max(Math.floor(size as number), 1) : undefined;
    const minimum = tracks === "adaptive" ? this.tokens.number(SIZE, size as Token) : 0;
    this.layouts.push(() => this.gridLayout(content, cells, vertical, fixed, minimum));
  }

  /**
   * Пейджер (docs/project/figma/render.md, «Список»): содержимое — Auto Layout по оси с `contentPadding` и `gap`, каждая страница —
   * фрейм ячейки `page` с компонентом внутри. Размер страниц и сдвиг к `initialPage` известны только после раскладки окна.
   */
  private async scrollPager(frame: FrameNode, model: Base, kind: string, pager: ScrollPager, kept: Kept, at: string) {
    const vertical = kind === "verticalPager";
    const along = vertical ? "layoutSizingVertical" : "layoutSizingHorizontal";
    const across = vertical ? "layoutSizingHorizontal" : "layoutSizingVertical";
    frame.clipsContent = true;
    frame.primaryAxisAlignItems = "MIN";
    frame.counterAxisAlignItems = "MIN";
    mark(frame, kind, "content");
    mark(frame, "", "reversed");
    mark(frame, "", "snapToItem");
    mark(frame, "", "adaptive");
    const initial = pager.initialPage ?? 0;
    mark(frame, initial !== 0 ? String(initial) : "", "initialPage");

    const content = this.take(kept, "content", "FRAME", () => figma.createFrame());
    const inner = await this.reset(content);
    frame.appendChild(content);
    content.name = "content";
    content.fills = [];
    content.layoutMode = frame.layoutMode;
    content.counterAxisAlignItems = "MIN";
    content.primaryAxisAlignItems = "MIN";
    this.padding(content, model.contentPadding as Record<string, unknown>, `${at}.contentPadding`);
    this.assign(content, "itemSpacing", SPACING, pager.gap ?? "zero", `${at}.content.${kind}.gap`);
    content.layoutPositioning = "AUTO";
    content[along] = "HUG";
    content[across] = frame[across] === "HUG" ? "HUG" : "FILL";

    const pages: FrameNode[] = [];
    for (const [index, entry] of (pager.children ?? []).entries()) {
      const path = `${at}.content.${kind}.children[${index}]`;
      const cell = this.take(inner, `children[${index}]`, "FRAME", () => figma.createFrame());
      const cellKept = await this.reset(cell);
      content.appendChild(cell);
      cell.name = "page";
      cell.fills = [];
      mark(cell, "page", "element");
      mark(cell, "", "viewportFraction");
      mark(cell, "", "span");
      cell.layoutMode = frame.layoutMode;
      cell.primaryAxisAlignItems = "MIN";
      cell.counterAxisAlignItems = "MIN";
      cell.layoutPositioning = "AUTO";
      cell[along] = "HUG";
      cell[across] = "FILL";
      await this.component(entry, cell, cellKept, path, "component");
      for (const leftover of cellKept.values()) leftover.remove();
      pages.push(cell);
    }
    for (const leftover of inner.values()) leftover.remove();
    this.collapseEmpty(content, { width: { sizing: "hug" }, height: { sizing: "hug" }, position: "flow" });
    if (initial < 0) this.warn(at, `initialPage ${initial} меньше 0, показана первая страница`);
    else if (pages.length && initial > pages.length - 1) this.warn(at, `initialPage ${initial} больше числа страниц, показана последняя`);
    this.layouts.push(() => this.pagerLayout(frame, content, pages, vertical, initial, model.layout));
  }

  /**
   * Страницы и сдвиг пейджера (docs/project/figma/render.md, «Список»): страница — окно минус `contentPadding` вдоль оси, поперёк — на
   * всё содержимое (при `hug` окна — по самой большой странице). Содержимое становится `ABSOLUTE` и сдвигается так, что
   * страница `initialPage` стоит с отступом `contentPadding` от края окна. Окно с одними `ABSOLUTE`-детьми не пересчитывает
   * `hug`, поэтому его размер плагин задаёт сам и возвращает режимы размеров модели. При `hug` вдоль оси окна нет:
   * страницы по компоненту, сдвига нет.
   */
  private pagerLayout(frame: FrameNode, content: FrameNode, pages: FrameNode[], vertical: boolean, initial: number, layout: Layout) {
    if (!pages.length || (vertical ? layout.height : layout.width).sizing === "hug") return;
    const along = vertical ? "layoutSizingVertical" : "layoutSizingHorizontal";
    const window = vertical ? frame.height - frame.paddingTop - frame.paddingBottom : frame.width - frame.paddingLeft - frame.paddingRight;
    const room = Math.max(window - (vertical ? content.paddingTop + content.paddingBottom : content.paddingLeft + content.paddingRight), 0.01);
    for (const page of pages) {
      page.resize(vertical ? page.width : room, vertical ? room : page.height);
      page[along] = "FIXED";
    }
    const [width, height] = [frame.width, frame.height];
    const crossSize = vertical ? content.width : content.height;
    content.layoutPositioning = "ABSOLUTE";
    frame.resize(width, height);
    const auto = !!frame.parent && "layoutMode" in frame.parent && frame.parent.layoutMode !== "NONE" && layout.position === "flow";
    for (const [sizing, dimension] of [["layoutSizingHorizontal", layout.width], ["layoutSizingVertical", layout.height]] as const) {
      if (dimension.sizing === "hug") frame[sizing] = "HUG";
      else if (dimension.sizing === "fill" && auto) frame[sizing] = "FILL";
    }
    content.resize(vertical ? crossSize : content.width, vertical ? content.height : crossSize);
    content[vertical ? "layoutSizingHorizontal" : "layoutSizingVertical"] = "FIXED";
    const shown = Math.min(Math.max(initial, 0), pages.length - 1);
    const offset = shown * (room + content.itemSpacing);
    content.x = frame.paddingLeft - (vertical ? 0 : offset);
    content.y = frame.paddingTop - (vertical ? offset : 0);
    content.constraints = { horizontal: "MIN", vertical: "MIN" };
  }

  /**
   * Расстановка ячеек сетки (docs/project/figma/render.md, «Список»): число колонок (строк) — заданное или по размеру содержимого;
   * элементы заполняют строки (у горизонтальной сетки — столбцы) с начала, не поместившийся в остаток переносится,
   * `span` прижимается к числу колонок, `header` — на всю строку.
   */
  private gridLayout(content: FrameNode, cells: [FrameNode, string, number | "full"][], vertical: boolean, fixed: number | undefined, minimum: number) {
    if (!cells.length) return;
    const room = vertical ? content.width - content.paddingLeft - content.paddingRight : content.height - content.paddingTop - content.paddingBottom;
    const gap = vertical ? content.gridColumnGap : content.gridRowGap;
    const n = fixed ?? Math.max(Math.floor((room + gap) / (Math.max(minimum, 0.01) + gap)), 1);
    const places: GridPlace[] = [];
    let line = 0;
    let used = 0;
    for (const [, , span] of cells) {
      const width = span === "full" ? n : Math.min(Math.max(span, 1), n);
      if (used + width > n) {
        line++;
        used = 0;
      }
      places.push(vertical ? [line, used, 1, width] : [used, line, width, 1]);
      used += width;
    }
    const lines = line + 1;
    const [rows, columns] = vertical ? [lines, n] : [n, lines];
    // Figma не ставит ячейку на занятое место: сначала все ячейки уходят в свободные строки ниже сетки.
    const along = vertical ? "layoutSizingVertical" : "layoutSizingHorizontal";
    content[along] = "FIXED";
    const parking = Math.max(content.gridRowCount, rows);
    content.gridRowCount = parking + cells.length;
    if (content.gridColumnCount < columns) content.gridColumnCount = columns;
    for (const [index, [cell]] of cells.entries()) {
      cell.gridRowSpan = 1;
      cell.gridColumnSpan = 1;
      cell.setGridChildPosition(parking + index, 0);
    }
    for (const [index, [row, column, rowSpan, columnSpan]] of places.entries()) {
      const [cell] = cells[index];
      cell.setGridChildPosition(row, column);
      cell.gridRowSpan = rowSpan;
      cell.gridColumnSpan = columnSpan;
    }
    content.gridRowCount = rows;
    content.gridColumnCount = columns;
    // Поперёк оси дорожки делят содержимое поровну (при `hug` окна — по ячейкам), вдоль оси — по ячейкам.
    const acrossHug = (vertical ? content.layoutSizingHorizontal : content.layoutSizingVertical) === "HUG";
    for (const track of vertical ? content.gridColumnSizes : content.gridRowSizes) track.type = acrossHug ? "HUG" : "FLEX";
    for (const track of vertical ? content.gridRowSizes : content.gridColumnSizes) track.type = "HUG";
    content[along] = "HUG";
  }

  /**
   * Размеры, известные после раскладки (docs/project/figma/render.md, «Список»): ячейка `viewportFraction` — доля окна за вычетом
   * отступов окна и `contentPadding`, при `hug` окна вдоль оси — по компоненту; содержимое длиннее окна прижато к началу,
   * у перевёрнутого списка — к концу.
   */
  private scrollLayout(frame: FrameNode, content: FrameNode, cells: [FrameNode, number][], vertical: boolean, reversed: boolean,
    position: string | undefined, layout: Layout, at: string) {
    const along = vertical ? "layoutSizingVertical" : "layoutSizingHorizontal";
    const hug = (vertical ? layout.height : layout.width).sizing === "hug";
    const window = vertical ? frame.height - frame.paddingTop - frame.paddingBottom : frame.width - frame.paddingLeft - frame.paddingRight;
    const room = window - (vertical ? content.paddingTop + content.paddingBottom : content.paddingLeft + content.paddingRight);
    for (const [cell, fraction] of cells) {
      if (hug) {
        cell[along] = "HUG";
        continue;
      }
      if (!(fraction > 0 && fraction <= 1)) this.warn(at, `viewportFraction ${fraction} вне 0 < значение ≤ 1`);
      const size = Math.max(room * fraction, 0.01);
      cell.resize(vertical ? cell.width : size, vertical ? size : cell.height);
      cell[along] = "FIXED";
    }
    const length = vertical ? content.height : content.width;
    frame.primaryAxisAlignItems = !hug && length > window ? (reversed ? "MAX" : "MIN") : ALIGN[position ?? (vertical ? "top" : "start")];
  }

  /** Контейнер overlay: размеры по детям и координаты детей по выравниванию (docs/project/figma/render.md, «Контейнер»). */
  private overlayLayout(frame: FrameNode, layout: Layout, alignment: { horizontal: string; vertical: string }, drawn: [FrameNode, Base][]) {
    const pad = JSON.parse(ref(frame, "padding") || "{}") as Record<string, number>;
    const flow = drawn.filter(([, child]) => child.layout.position === "flow");
    const hug = (dimension: Dimension) => dimension.sizing === "hug";
    const span = (pick: (node: FrameNode) => number, dimension: (child: Base) => Dimension) =>
      Math.max(0.01, ...flow.filter(([, child]) => dimension(child).sizing !== "fill").map(([node]) => pick(node)));
    const width = hug(layout.width) ? span((n) => n.width, (c) => c.layout.width) + (pad.start ?? 0) + (pad.end ?? 0) : frame.width;
    const height = hug(layout.height) ? span((n) => n.height, (c) => c.layout.height) + (pad.top ?? 0) + (pad.bottom ?? 0) : frame.height;
    if (hug(layout.width) || hug(layout.height)) {
      frame.resize(width, height);
      // Изменение размера фиксирует оба измерения: растянутое возвращается к FILL.
      if (frame.parent && "layoutMode" in frame.parent && frame.parent.layoutMode !== "NONE" && layout.position === "flow") {
        if (layout.width.sizing === "fill") frame.layoutSizingHorizontal = "FILL";
        if (layout.height.sizing === "fill") frame.layoutSizingVertical = "FILL";
      }
    }
    for (const [node, child] of flow) {
      const innerWidth = width - (pad.start ?? 0) - (pad.end ?? 0);
      const innerHeight = height - (pad.top ?? 0) - (pad.bottom ?? 0);
      const fillWidth = child.layout.width.sizing === "fill";
      const fillHeight = child.layout.height.sizing === "fill";
      if (fillWidth || fillHeight) {
        node.resize(fillWidth ? Math.max(innerWidth, 0.01) : node.width, fillHeight ? Math.max(innerHeight, 0.01) : node.height);
        if (node.layoutMode !== "NONE") {
          if (child.layout.width.sizing === "hug") node.layoutSizingHorizontal = "HUG";
          if (child.layout.height.sizing === "hug") node.layoutSizingVertical = "HUG";
        }
      }
      const h = fillWidth ? "STRETCH" : ALIGN[alignment.horizontal];
      const v = fillHeight ? "STRETCH" : ALIGN[alignment.vertical];
      const place = (constraint: string, start: number, inner: number, length: number) =>
        constraint === "MAX" ? start + inner - length : constraint === "CENTER" ? start + (inner - length) / 2 : start;
      node.x = place(h, pad.start ?? 0, innerWidth, node.width);
      node.y = place(v, pad.top ?? 0, innerHeight, node.height);
      node.constraints = { horizontal: h, vertical: v };
    }
  }

  // Текст (docs/project/figma/mapping.md, «Правила отображения»; docs/project/figma/render.md, «Текст с символами»).

  private async loadFont(font: FontName) {
    const key = `${font.family}/${font.style}`;
    if (this.fonts.has(key)) return;
    await figma.loadFontAsync(font);
    this.fonts.add(key);
  }

  /** Текстовый слой со стилем роли и цветом. Шрифт стиля должен быть загружен до изменения текста. */
  private async textNode(kept: Kept, slot: string, characters: string, role: string, color: string, at: string): Promise<TextNode> {
    const node = this.take(kept, slot, "TEXT", () => figma.createText());
    await this.loadFont(DEFAULT_FONT);
    // Прежний слой: шрифты всех фрагментов нужны до замены текста, обрезка и перенос сбрасываются.
    if (node.characters.length) for (const font of node.getRangeAllFontNames(0, node.characters.length)) await this.loadFont(font);
    node.textTruncation = "DISABLED";
    node.maxLines = null;
    // В экземпляре Figma не даёт переопределить maxWidth, даже сбросом: сбрасывается, только если задан.
    if (node.maxWidth !== null) node.maxWidth = null;
    node.textDecoration = "NONE";
    const style = this.tokens.textStyle(role);
    if (style) await this.loadFont(style.fontName);
    node.characters = characters;
    if (style) await node.setTextStyleIdAsync(style.id);
    else this.warn(at, `нет стиля typography/${role}`);
    node.fills = [this.paint(color, at)];
    return node;
  }

  /**
   * Экземпляр символа с цветом вектора (docs/project/figma/mapping.md, «Правила отображения»); прежний экземпляр
   * меняет символ на месте.
   */
  private async icon(kept: Kept, slot: string, name: string, color: string, at: string): Promise<InstanceNode | undefined> {
    const component = this.tokens.icon(name);
    if (!component) {
      kept.get(slot)?.remove();
      kept.delete(slot);
      this.warn(at, `нет символа ${prefix("Icon")}/${name}`);
      return undefined;
    }
    const instance = this.take(kept, slot, "INSTANCE", () => component.createInstance());
    if ((await instance.getMainComponentAsync())?.id !== component.id) instance.swapComponent(component);
    instance.resize(component.width, component.height);
    const vector = instance.findOne((n) => n.name === "vector");
    if (vector && "fills" in vector) vector.fills = [this.paint(color, at)];
    return instance;
  }

  private async text(frame: FrameNode, model: Base, kept: Kept, at: string) {
    const typography = model.typography as string;
    const color = (model.color as Fill).solid;
    const [kind, value] = variant<string | { spans: Span[] }>(model.content);
    const spans: Span[] = kind === "plain" ? [{ text: { value: value as string } }] : (value as { spans: Span[] }).spans;
    let leading: Span | undefined;
    let trailing: Span | undefined;
    const parts: { value: string; span?: Span }[] = [];
    for (const [index, span] of spans.entries()) {
      if ("icon" in span) {
        if (index === 0) leading = span;
        else if (index === spans.length - 1) trailing = span;
        else {
          parts.push({ value: " " });
          this.warn(at, `символ ${span.icon.name} в середине текста заменён пробелом (docs/project/figma/render.md, «Текст с символами»)`);
        }
      } else {
        parts.push({ value: span.text.value, span });
      }
    }
    const node = await this.textNode(kept, "text", parts.map((p) => p.value).join(""), typography, color, at);
    this.attach(frame, node);
    node.name = "text";
    await this.styleRanges(node, parts, true, at);
    if (model.decoration) node.textDecoration = DECORATION[model.decoration as string];
    node.textAlignHorizontal = TEXT_ALIGN[model.alignment as string];
    if (model.layout.width.sizing === "hug" && frame.minWidth === null && frame.maxWidth === null) {
      node.textAutoResize = "WIDTH_AND_HEIGHT";
      node.layoutSizingHorizontal = "HUG";
    } else {
      // У корня `hug` с `min` или `max` текст растягивается с переносом: корень обнимает текст в пределах min и max, как
      // на платформах. maxWidth самого текста в экземпляре библиотеки Figma переопределить не даёт (docs/project/figma/render.md, «Базовая модель»).
      node.textAutoResize = "HEIGHT";
      node.layoutSizingHorizontal = "FILL";
    }
    // Обрезка — после textAutoResize: его смена сбрасывает её.
    // maxLines: { count: N } или "unlimited"; отсутствие поля — значение по умолчанию "unlimited".
    const maxLines = model.maxLines as { count: number } | "unlimited" | undefined;
    if (typeof maxLines === "object") {
      node.textTruncation = "ENDING";
      node.maxLines = maxLines.count;
      if (model.truncation !== undefined && model.truncation !== "end") {
        this.warn(at, `обрезка «${model.truncation}» показана многоточием в конце: Figma поддерживает только его`);
      }
    }
    // Символы по краям: строка из трёх слоёв, размер символа — кегль роли (docs/project/figma/render.md, «Текст с символами»).
    for (const [span, index] of [[leading, 0], [trailing, -1]] as const) {
      if (!span || !("icon" in span)) continue;
      const role = span.icon.typography ?? typography;
      const instance = await this.icon(kept, index === 0 ? "leadingIcon" : "trailingIcon", span.icon.name, span.icon.color ?? color, at);
      if (!instance) continue;
      this.attach(frame, instance, index === 0);
      const size = this.tokens.textStyle(role)?.fontSize ?? instance.height;
      instance.resize(size, size);
      const variable = this.tokens.variable(TYPOGRAPHY, `${role}/fontSize`);
      if (variable) {
        instance.setBoundVariable("width", variable);
        instance.setBoundVariable("height", variable);
      } else this.warn(at, `нет переменной typography/${role}/fontSize`);
    }
  }

  /**
   * Стили фрагментов — диапазоны текстового слоя (docs/project/figma/mapping.md, «Правила отображения»);
   * `colors = false` — без цветов фрагментов.
   */
  private async styleRanges(node: TextNode, parts: { value: string; span?: Span }[], colors: boolean, at: string) {
    let start = 0;
    for (const part of parts) {
      const end = start + part.value.length;
      const span = part.span && "text" in part.span ? part.span.text : undefined;
      if (span && end > start) {
        if (span.typography) {
          const style = this.tokens.textStyle(span.typography);
          if (style) {
            await this.loadFont(style.fontName);
            await node.setRangeTextStyleIdAsync(start, end, style.id);
          } else this.warn(at, `нет стиля typography/${span.typography}`);
        }
        if (span.color && colors) node.setRangeFills(start, end, [this.paint(span.color, at)]);
        if (span.decoration) node.setRangeTextDecoration(start, end, DECORATION[span.decoration]);
      }
      start = end;
    }
  }

  // Поле ввода (docs/project/figma/render.md, «Поле ввода»).

  /** Текст поля: `value.plain`, отсутствие поля — пустая строка (значение по умолчанию). */
  private fieldText(model: Base): string {
    return model.value === undefined ? "" : variant<string>(model.value)[1] ?? "";
  }

  /**
   * Модель поля помещается в Figma-компонент (docs/project/figma/render.md, «Поле ввода»): без краёв, а у кнопки очистки — одно дерево
   * `default` с символом, как в образце библиотеки.
   */
  private fieldFits(model: Base): boolean {
    if (model.leading || model.trailing) return false;
    const button = (model.clearButton as ClearButton | undefined)?.button;
    if (!button) return true;
    const states = button.states as States;
    // Своё состояние кнопки — дерево, отличное от `default`: без своего `withDefaults` подставил копию `default`
    // (docs/project/figma/render.md, «Общие правила»).
    if (Object.entries(states).some(([key, tree]) => key !== "default" && JSON.stringify(tree) !== JSON.stringify(states.default))) return false;
    const [name, tree] = Object.entries(states.default)[0];
    return name === "Image" && variant(tree.source)[0] === "resource";
  }

  /**
   * Корень поля — строка: край `leading`, текстовая область `field`, кнопка очистки, край `trailing`. В текстовой
   * области — текст или подсказка поля и курсор (только в `focused`); выравнивание области — `alignment`. У экземпляра
   * слои уже на месте: задаются их значения, лишние скрываются.
   */
  private async textField(frame: FrameNode, model: Base, kept: Kept, at: string) {
    const instance = (frame as SceneNode).type === "INSTANCE";
    const state = this.active(model) as "default" | "focused" | "disabled";
    const value = this.fieldText(model);
    const filled = value.length > 0;
    const [lines, multi] = variant<{ min: number; max?: { count: number } | "unlimited" }>(model.lines ?? "single");
    const single = lines === "single";
    const hug = model.layout.width.sizing === "hug";
    const shade = (colors: FieldColors) => (state === "focused" ? colors.focused ?? colors.default : colors[state]).solid;
    if (!instance) {
      frame.itemSpacing = 0;
      frame.primaryAxisAlignItems = "MIN";
    }
    frame.counterAxisAlignItems = single ? "CENTER" : "MIN";
    if (model.leading && !instance) await this.edge(frame, model.leading as Edge, "leading", state, kept, at);

    const field = this.take(kept, "field", "FRAME", () => figma.createFrame());
    const inner: Kept = instance ? new Map(field.children.filter((n) => ref(n, "slot")).map((n) => [ref(n, "slot"), n])) : await this.reset(field);
    this.attach(frame, field);
    field.name = "field";
    if (!instance) {
      field.layoutMode = "HORIZONTAL";
      field.itemSpacing = 0;
      // Длинный текст однострочного поля обрезается краем области: на платформах он прокручивается (правило 2).
      field.clipsContent = true;
      // Корень Figma-компонента с `fill` растягивать некуда: область обнимает текст, а растяжение ставит сборка
      // компонентов после выбора общей ширины variant (docs/project/figma/render.md, «Поле ввода»).
      const deferred = !hug && !isAuto(frame.parent as BaseNode);
      field.layoutSizingHorizontal = hug || deferred ? "HUG" : "FILL";
      mark(field, deferred ? "horizontal" : "", "fill");
      field.layoutSizingVertical = "HUG";
    }
    field.primaryAxisAlignItems = ALIGN[model.alignment as string];
    field.counterAxisAlignItems = single ? "CENTER" : "MIN";
    let role = model.typography as string;
    if (filled) {
      const characters = model.secure ? "•".repeat([...value].length) : value;
      const node = await this.textNode(inner, "text", characters, role, shade(model.color as FieldColors), at);
      this.attach(field, node);
      node.name = "text";
      this.fieldLines(node, single, multi, model.alignment as string);
    } else if (model.placeholder) {
      const placeholder = model.placeholder as Placeholder;
      role = placeholder.typography;
      const [kind, content] = variant<string | { spans: Span[] }>(placeholder.content);
      const parts = kind === "plain" ? [{ value: content as string }] : (content as { spans: Span[] }).spans.map((span) => {
        if ("text" in span) return { value: span.text.value, span };
        this.warn(at, `символ ${span.icon.name} в подсказке поля заменён пробелом`);
        return { value: " " };
      });
      // Курсор пустого поля — перед подсказкой.
      if (state === "focused") this.cursor(field, inner, model, role, at);
      const node = await this.textNode(inner, "placeholder", parts.map((p) => p.value).join(""), role, shade(placeholder.color), at);
      this.attach(field, node);
      node.name = "placeholder";
      // В disabled цвета фрагментов подсказки поля не действуют (contracts/components/textField/definitions/PlaceholderColor.json).
      await this.styleRanges(node, parts, state !== "disabled", at);
      this.fieldLines(node, single, multi, model.alignment as string);
    }
    if (filled && state === "focused") this.cursor(field, inner, model, role, at);
    for (const leftover of inner.values()) {
      if (instance) leftover.visible = false;
      else leftover.remove();
    }

    const clear = model.clearButton as ClearButton | undefined;
    const shown = clear && (clear.visibility === "always" || (clear.visibility === "whileEditing" ? state === "focused" : filled));
    if (clear && shown) await this.clearButton(frame, clear, state !== "disabled" && filled, kept, at);
    if (model.trailing && !instance) await this.edge(frame, model.trailing as Edge, "trailing", state, kept, at);
  }

  /** Строки поля: одна — текст по содержимому, несколько — перенос на всю ширину с `maxLines = count` (правило 2). */
  private fieldLines(node: TextNode, single: boolean, multi: { max?: { count: number } | "unlimited" } | undefined, alignment: string) {
    node.textAlignHorizontal = TEXT_ALIGN[alignment];
    if (single) {
      node.textAutoResize = "WIDTH_AND_HEIGHT";
      node.layoutSizingHorizontal = "HUG";
      return;
    }
    node.textAutoResize = "HEIGHT";
    node.layoutSizingHorizontal = "FILL";
    if (typeof multi?.max === "object") {
      node.textTruncation = "ENDING";
      node.maxLines = multi.max.count;
    }
  }

  /** Курсор — прямоугольник шириной 2 и высотой строки роли, заливка — `cursorColor` (правило 3). */
  private cursor(field: FrameNode, inner: Kept, model: Base, role: string, at: string) {
    if ((field.parent as SceneNode | null)?.type === "INSTANCE") {
      const old = inner.get("cursor");
      inner.delete("cursor");
      if (old && "fills" in old) old.fills = [this.paint(model.cursorColor as string, at)];
      return;
    }
    const node = this.take(inner, "cursor", "RECTANGLE", () => figma.createRectangle());
    this.attach(field, node);
    node.name = "cursor";
    const style = this.tokens.textStyle(role);
    const height = style?.lineHeight.unit === "PIXELS" ? style.lineHeight.value : (style?.fontSize ?? 16) * 1.2;
    node.resize(2, height);
    node.fills = [this.paint(model.cursorColor as string, at)];
  }

  /**
   * Кнопка очистки — фрейм с отступом `gap` слева и `Pressable` внутри; `enabled` кнопки выставляет поле. Символ в
   * библиотеке — экземпляр `Image`: его выставляет наружу сборка компонентов (правило 4). В экземпляре поля меняется
   * только символ.
   */
  private async clearButton(frame: FrameNode, clear: ClearButton, enabled: boolean, kept: Kept, at: string) {
    const box = this.take(kept, "clearButton", "FRAME", () => figma.createFrame());
    this.attach(frame, box);
    box.name = "clearButton";
    if ((frame as SceneNode).type === "INSTANCE") {
      const states = clear.button.states as States;
      const tree = Object.values(enabled ? states.default : states.disabled)[0];
      const image = box.findOne((n) => n.type === "INSTANCE" && ref(n) === this.tokens.component("Image")) as InstanceNode | null;
      const resource = tree && variant<Resource>(tree.source);
      if (image && resource?.[0] === "resource") {
        const inner: Kept = new Map(image.children.filter((n) => ref(n, "slot")).map((n) => [ref(n, "slot"), n]));
        await this.icon(inner, "icon", resource[1].icon.name, resource[1].icon.color, `${at}.clearButton`);
      }
      return;
    }
    const inner = await this.reset(box);
    box.layoutMode = "HORIZONTAL";
    box.itemSpacing = 0;
    box.counterAxisAlignItems = "CENTER";
    box.layoutSizingHorizontal = box.layoutSizingVertical = "HUG";
    this.assign(box, "paddingLeft", SPACING, clear.gap, at);
    const instances = this.instances;
    // Символ кнопки — экземпляр `Image` и в теле библиотеки: его свойства видны в экземпляре поля.
    this.instances = true;
    try {
      await this.component({ Pressable: { ...clear.button, enabled } }, box, inner, `${at}.clearButton.button`, "button");
    } finally {
      this.instances = instances;
    }
    for (const leftover of inner.values()) leftover.remove();
  }

  /** Край поля — фрейм на всю высоту корня с отступом `gap` к тексту и деревом активного состояния (правило 5). */
  private async edge(frame: FrameNode, edge: Edge, slot: "leading" | "trailing", state: "default" | "focused" | "disabled", kept: Kept, at: string) {
    const box = this.take(kept, slot, "FRAME", () => figma.createFrame());
    const inner = await this.reset(box);
    this.attach(frame, box);
    box.name = slot;
    box.layoutMode = "VERTICAL";
    box.itemSpacing = 0;
    box.primaryAxisAlignItems = ALIGN[edge.verticalAlignment];
    box.counterAxisAlignItems = "CENTER";
    box.layoutSizingHorizontal = "HUG";
    box.layoutSizingVertical = "FILL";
    this.assign(box, slot === "leading" ? "paddingRight" : "paddingLeft", SPACING, edge.gap, at);
    const name = state === "focused" && !edge.content.focused ? "default" : state;
    await this.component(edge.content[name]!, box, inner, `${at}.${slot}.content.${name}`, "content");
    for (const leftover of inner.values()) leftover.remove();
  }

  // Изображение (docs/project/figma/render.md, «Изображение»).

  /** Источник изображения: символ или картинка по адресу. `fit` — вписывать символ в размер слоя (правило 2). */
  private async source(frame: FrameNode, source: unknown, layout: Layout, fit: boolean, kept: Kept, at: string) {
    const [kind, value] = variant<Resource | Remote>(source);
    if (kind === "resource") {
      await this.resource(frame, value as Resource, fit ? layout : undefined, kept, at);
      return;
    }
    const remote = value as Remote;
    if (this.library) {
      // В библиотеке вместо картинки по адресу — нейтральная заливка
      // (docs/project/figma/mapping.md, «Правила отображения»).
      const layer = this.take(kept, "image", "RECTANGLE", () => figma.createRectangle());
      this.attach(frame, layer);
      layer.name = "image";
      if (layout.width.sizing !== "hug") layer.layoutSizingHorizontal = "FILL";
      if (layout.height.sizing !== "hug") layer.layoutSizingVertical = "FILL";
      layer.fills = [this.paint("surface2", at)];
      return;
    }
    let image: Image;
    let size: { width: number; height: number };
    // Хост в зарезервированном домене .invalid — заведомо недоступная картинка: её не загружают и не предупреждают
    // (docs/project/figma/render.md, «Изображение»).
    const unreachable = isUnreachable(remote.origin.url);
    try {
      if (unreachable) throw new Error("хост в домене .invalid");
      ({ image, size } = await loadImage(remote.origin.url));
    } catch (e) {
      if ((frame as SceneNode).type === "INSTANCE") {
        // В экземпляре variant remote нет слоя символа: остаётся заглушка компонента.
        kept.delete("image");
        if (!unreachable) this.warn(at, `картинка ${remote.origin.url} не загрузилась, показана заглушка: ${(e as Error).message}`);
        return;
      }
      const fallback = remote.error ?? remote.placeholder;
      if (!unreachable) this.warn(at, `картинка ${remote.origin.url} не загрузилась${fallback ? `, показан символ ${fallback.icon.name}` : ""}: ${(e as Error).message}`);
      if (fallback) await this.resource(frame, fallback, undefined, kept, at);
      return;
    }
    const layer = this.take(kept, "image", "RECTANGLE", () => figma.createRectangle());
    this.attach(frame, layer);
    layer.name = "image";
    layer.resize(size.width, size.height);
    // У оси `hug` с `min` или `max` слой растягивается: корень обнимает собственный размер картинки в пределах min и max,
    // и картинка вписывается в него по `scale`, как на платформах (правило 3).
    if (layout.width.sizing !== "hug" || frame.minWidth !== null || frame.maxWidth !== null) layer.layoutSizingHorizontal = "FILL";
    if (layout.height.sizing !== "hug" || frame.minHeight !== null || frame.maxHeight !== null) layer.layoutSizingVertical = "FILL";
    layer.fills = [{ type: "IMAGE", imageHash: image.hash, scaleMode: remote.scale === "fit" ? "FIT" : "FILL" }];
    if (remote.alignment !== "center") this.placements.push(() => this.alignImage(layer, image.hash, size, remote));
  }

  private async resource(frame: FrameNode, resource: Resource, fitTo: Layout | undefined, kept: Kept, at: string) {
    const instance = await this.icon(kept, "icon", resource.icon.name, resource.icon.color, at);
    if (!instance) return;
    this.attach(frame, instance);
    if (fitTo && (fitTo.width.sizing !== "hug" || fitTo.height.sizing !== "hug")) {
      this.placements.push(() => {
        // Квадратная область — символ растягивается по ней: отступ, изменённый в Figma, сжимает символ, а не корень.
        // В экземпляре это единственный способ: размер вложенного экземпляра Figma не сохраняет.
        const width = frame.width - frame.paddingLeft - frame.paddingRight;
        const height = frame.height - frame.paddingTop - frame.paddingBottom;
        if (fitTo.width.sizing !== "hug" && fitTo.height.sizing !== "hug" && Math.abs(width - height) < 0.5) {
          instance.layoutSizingHorizontal = "FILL";
          instance.layoutSizingVertical = "FILL";
          return;
        }
        const scales = [
          fitTo.width.sizing !== "hug" ? (frame.width - frame.paddingLeft - frame.paddingRight) / instance.width : Infinity,
          fitTo.height.sizing !== "hug" ? (frame.height - frame.paddingTop - frame.paddingBottom) / instance.height : Infinity,
        ];
        const scale = Math.max(Math.min(...scales), 0.01);
        instance.resize(instance.width * scale, instance.height * scale);
      });
    }
  }

  /** Смещение картинки по `alignment` через `imageTransform`: видимая доля картинки и её сдвиг. */
  private alignImage(layer: RectangleNode, hash: string, size: { width: number; height: number }, remote: Remote) {
    const fit = Math.min(layer.width / size.width, layer.height / size.height);
    const crop = Math.max(layer.width / size.width, layer.height / size.height);
    const scale = remote.scale === "fit" ? fit : crop;
    const fractionX = layer.width / (size.width * scale);
    const fractionY = layer.height / (size.height * scale);
    const [ax, ay] = IMAGE_ALIGN[remote.alignment];
    layer.fills = [{
      type: "IMAGE", imageHash: hash, scaleMode: "CROP",
      imageTransform: [[fractionX, 0, (1 - fractionX) * ax], [0, fractionY, (1 - fractionY) * ay]],
    }];
  }

  // Бейдж (docs/project/figma/mapping.md, «Правила отображения»).

  private async badge(frame: FrameNode, model: Base, kept: Kept, at: string) {
    if (model.content) {
      const [kind, value] = variant<{ value: string; typography: string; color: string }>(model.content);
      if (kind === "text") {
        const node = await this.textNode(kept, "text", value.value, value.typography, value.color, at);
        this.attach(frame, node);
        node.name = "text";
        node.textAutoResize = "WIDTH_AND_HEIGHT";
      } else {
        await this.source(frame, value, model.layout, false, kept, at);
      }
    }
    // Ширина не меньше высоты.
    if (model.layout.width.min !== undefined) return;
    const [kind, token] = variant<Token>(model.layout.height.sizing);
    if (kind === "fixed") this.assign(frame, "minWidth", SIZE, token, at);
    else this.placements.push(() => { frame.minWidth = frame.height; });
  }
}
