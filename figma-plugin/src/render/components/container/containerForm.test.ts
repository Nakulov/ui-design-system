import assert from "node:assert/strict";
import { test } from "node:test";
import { MIN_SIZE, type Placed } from "../../core/pinned.ts";
import {
    inFlow,
    layoutOf,
    overlayAxis,
    overlayHug,
    type Align,
    type OverlayAxis,
    type OverlayItem,
} from "./containerForm.ts";

const FIXED: OverlayAxis = { size: 100, edges: { near: 10, far: 20 } };
const EDGES = { near: 4, far: 6 };

function item(length: number, fill = false): OverlayItem {
    return { length, fill };
}

test("hug — самый длинный ребёнок без fill и отступы", () => {
    assert.equal(overlayHug(EDGES, [item(30), item(50), item(200, true)]), 60);
});

test("hug без детей — сумма отступов, без отступов — наименьший размер", () => {
    assert.equal(overlayHug(EDGES, []), 10);
    assert.equal(overlayHug({ near: 0, far: 0 }, []), MIN_SIZE);
});

test("hug, все дети с fill — самый длинный из них и отступы", () => {
    assert.equal(overlayHug(EDGES, [item(30, true), item(20, true)]), 40);
});

test("fill — растянут на область внутри отступов, STRETCH", () => {
    assert.deepEqual(
        overlayAxis(FIXED, "end", [item(5, true)]).map((entry) => entry.placed),
        [{ position: 10, length: 70, constraint: "STRETCH" }],
    );
});

test("fill в фрейме меньше отступов — наименьшая длина", () => {
    const tight: OverlayAxis = { size: 20, edges: { near: 10, far: 20 } };
    assert.deepEqual(
        overlayAxis(tight, "start", [item(5, true)]).map((entry) => entry.placed.length),
        [MIN_SIZE],
    );
});

function at(align: Align): Placed[] {
    return overlayAxis(FIXED, align, [item(30)]).map((entry) => entry.placed);
}

test("start, center, end — MIN, CENTER, MAX внутри отступов", () => {
    assert.deepEqual(at("start"), [{ position: 10, length: 30, constraint: "MIN" }]);
    assert.deepEqual(at("center"), [{ position: 30, length: 30, constraint: "CENTER" }]);
    assert.deepEqual(at("end"), [{ position: 50, length: 30, constraint: "MAX" }]);
});

test("top и bottom — как start и end", () => {
    assert.deepEqual(at("top"), [{ position: 10, length: 30, constraint: "MIN" }]);
    assert.deepEqual(at("bottom"), [{ position: 50, length: 30, constraint: "MAX" }]);
});

test("ребёнок длиннее области внутри отступов — выступает за отступы, не прижимается", () => {
    const center = overlayAxis(FIXED, "center", [item(120)]).map((entry) => entry.placed);
    const end = overlayAxis(FIXED, "end", [item(120)]).map((entry) => entry.placed);
    assert.deepEqual(center, [{ position: -15, length: 120, constraint: "CENTER" }]);
    assert.deepEqual(end, [{ position: -40, length: 120, constraint: "MAX" }]);
});

test("hug у центра — ребёнок по центру нового размера", () => {
    const items = [item(20), item(40)];
    const size = overlayHug(EDGES, items);
    assert.equal(size, 50);
    assert.deepEqual(
        overlayAxis({ size, edges: EDGES }, "center", items).map((entry) => entry.placed.position),
        [14, 4],
    );
});

test("ребёнок возвращается вместе с положением, порядок сохраняется", () => {
    const first = { ...item(10), name: "first" };
    const second = { ...item(20), name: "second" };
    assert.deepEqual(
        overlayAxis(FIXED, "start", [first, second]).map((entry) => entry.item.name),
        ["first", "second"],
    );
});

const SIZE = { width: { sizing: "hug" }, height: { sizing: "hug" } };

test("в потоке — ребёнок с position = flow", () => {
    assert.equal(inFlow(layoutOf({ Image: { layout: { ...SIZE, position: "flow" } } })), true);
});

test("pinned — не в потоке", () => {
    const pinned = { pinned: { horizontal: "start", vertical: "top", relativeTo: "edge" } };
    assert.equal(inFlow(layoutOf({ Image: { layout: { ...SIZE, position: pinned } } })), false);
});

test("вложенный пресет без layout — в потоке", () => {
    assert.equal(inFlow(layoutOf({ preset: { ref: "figma/presets/IconButton", axes: {} } })), true);
});

const PINNED = { pinned: { horizontal: "start", vertical: "top", relativeTo: "edge" } };

function child(width: string, height: string, position: unknown = "flow"): unknown {
    return { Image: { layout: { width: { sizing: width }, height: { sizing: height }, position } } };
}

function box(arrangement: string, children?: unknown[], position: unknown = "flow"): unknown {
    return { Container: { layout: { ...SIZE, position }, arrangement: { [arrangement]: {} }, children } };
}

/** Размеры контейнера на месте: ширина и высота. */
function sizes(entry: unknown): unknown[] {
    const layout = layoutOf(entry);
    return [layout?.width.sizing, layout?.height.sizing];
}

test("hug вдоль строки и колонки с fill — fill, рядом с другими детьми тоже", () => {
    const row = [child("hug", "hug"), child("fill", "hug")];
    const column = [child("hug", "hug"), child("hug", "fill")];
    assert.deepEqual(sizes(box("horizontal", row)), ["fill", "hug"]);
    assert.deepEqual(sizes(box("horizontalWrap", row)), ["fill", "hug"]);
    assert.deepEqual(sizes(box("vertical", column)), ["hug", "fill"]);
    assert.deepEqual(sizes(box("verticalWrap", column)), ["hug", "fill"]);
});

test("hug поперёк и в наложении — fill, только если все дети с fill", () => {
    const all = [child("fill", "hug"), child("fill", "hug")];
    const some = [child("fill", "hug"), child("hug", "hug")];
    assert.deepEqual(sizes(box("vertical", all)), ["fill", "hug"]);
    assert.deepEqual(sizes(box("vertical", some)), ["hug", "hug"]);
    assert.deepEqual(sizes(box("overlay", all)), ["fill", "hug"]);
    assert.deepEqual(sizes(box("overlay", some)), ["hug", "hug"]);
});

test("вложенный контейнер без опоры — внешний тоже занимает всё место", () => {
    const row = box("horizontal", [child("fill", "hug")]);
    assert.deepEqual(sizes(box("vertical", [child("hug", "hug"), row])), ["fill", "hug"]);
    assert.deepEqual(sizes(box("overlay", [child("hug", "hug"), row])), ["fill", "hug"]);
});

test("закреплённый ребёнок — не опора и не растягивает", () => {
    const pinned = child("fill", "fill", PINNED);
    assert.deepEqual(sizes(box("horizontal", [child("hug", "hug"), pinned])), ["hug", "hug"]);
    assert.deepEqual(sizes(box("overlay", [child("fill", "hug"), child("hug", "hug", PINNED)])), ["fill", "hug"]);
});

test("без детей в потоке и у закреплённого контейнера — hug", () => {
    assert.deepEqual(sizes(box("horizontal")), ["hug", "hug"]);
    assert.deepEqual(sizes(box("overlay", [child("fill", "fill", PINNED)])), ["hug", "hug"]);
    assert.deepEqual(sizes(box("horizontal", [child("fill", "hug")], PINNED)), ["hug", "hug"]);
});

test("min и max остаются, fixed не меняется", () => {
    const layout = { width: { sizing: "hug", max: "m" }, height: { sizing: { fixed: "s" } }, position: "flow" };
    const children = [child("fill", "fill")];
    const placed = layoutOf({ Container: { layout, arrangement: { overlay: {} }, children } });
    assert.deepEqual(placed, { ...layout, width: { sizing: "fill", max: "m" } });
});
