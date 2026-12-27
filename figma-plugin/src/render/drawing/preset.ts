// Вложенный пресет — экземпляр варианта Component Set пресета
// (docs/project/figma/presets.md, «Описание пресета», «Вложенный пресет»).
import type { Id } from "../../bundle.ts";
import { applyLayout, isAuto } from "../core/layout.ts";
import { isRecord, type Layout } from "../core/model.ts";
import { errorText } from "../foundation/tokens.ts";
import { instanceOf, mainOf } from "./instance.ts";
import { claim, layerName, markPlace, removeReplaced } from "./layers.ts";
import type { Run, Spot } from "./run.ts";
import { describe } from "./variants.ts";

/** Узел вложенного пресета: идентификатор пресета, значения осей, `id` и размеры в родителе. */
type PresetNode = { ref: Id; axes: Record<string, string>; id?: string; layout?: Layout };

function isPresetNode(value: unknown): value is PresetNode {
    return isRecord(value) && typeof value.ref === "string" && isRecord(value.axes);
}

/**
 * Экземпляр варианта по `axes`, размеры в родителе — по `layout` узла; пресета или варианта нет — сообщение.
 * Исключение в размерах оставляет экземпляр недорисованным с сообщением.
 */
export async function drawPreset(data: unknown, spot: Spot, run: Run, at: string): Promise<InstanceNode | undefined> {
    if (!isPresetNode(data)) {
        run.warn(at, "узел пресета не по формату, не отрисован");
        return undefined;
    }
    const key = data.id ?? spot.slot;
    const old = claim(spot.kept, key);
    const name = data.ref.slice(data.ref.lastIndexOf("/") + 1);
    const library = run.tokens.library(data.ref);
    const main = library === undefined ? undefined : mainOf(library, data.axes);
    if (main === undefined) {
        const reason =
            library === undefined
                ? `нет пресета ${name} на странице Presets`
                : `нет варианта ${describe(data.axes)} пресета ${name}`;
        run.warn(at, `${reason}, не отрисован`);
        return undefined;
    }
    const node = await instanceOf(main, old);
    spot.parent.appendChild(node);
    node.name = layerName(name, data.id);
    markPlace(node, data.ref, data.id, key);
    try {
        if (data.layout !== undefined) applyLayout(run.env(at), node, data.layout, isAuto(spot.parent));
    } catch (error) {
        run.warn(at, `не отрисован до конца: ${errorText(error)}`);
    }
    removeReplaced(old, node);
    return node;
}
