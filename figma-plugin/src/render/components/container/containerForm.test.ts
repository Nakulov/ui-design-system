import assert from "node:assert/strict";
import { test } from "node:test";
import { MIN_SIZE, type Placed } from "../../core/pinned.ts";
import { inFlow, layoutOf, overlayAxis, type Align, type OverlayAxis, type OverlayItem } from "./containerForm.ts";

const FIXED: OverlayAxis = { size: 100, hug: false, edges: { near: 10, far: 20 } };
const HUG: OverlayAxis = { size: 1, hug: true, edges: { near: 4, far: 6 } };

function item(length: number, fill = false): OverlayItem {
    return { length, fill };
}

test("hug — самый длинный ребёнок без fill и отступы", () => {
    const line = overlayAxis(HUG, "start", [item(30), item(50), item(200, true)]);
    assert.equal(line.size, 60);
    assert.deepEqual(line.items[2]?.placed, { position: 4, length: 50, constraint: "STRETCH" });
});

test("hug без детей — сумма отступов, без отступов — наименьший размер", () => {
    assert.equal(overlayAxis(HUG, "start", []).size, 10);
    const bare: OverlayAxis = { size: 1, hug: true, edges: { near: 0, far: 0 } };
    assert.equal(overlayAxis(bare, "top", []).size, MIN_SIZE);
});

test("hug, все дети с fill — сумма отступов, fill — наименьшая длина", () => {
    const line = overlayAxis(HUG, "start", [item(30, true)]);
    assert.equal(line.size, 10);
    assert.deepEqual(
        line.items.map((entry) => entry.placed.length),
        [MIN_SIZE],
    );
});

test("не hug — размер фрейма не меняется", () => {
    assert.equal(overlayAxis(FIXED, "start", [item(300)]).size, 100);
});

test("fill — растянут на область внутри отступов, STRETCH", () => {
    const line = overlayAxis(FIXED, "end", [item(5, true)]);
    assert.deepEqual(
        line.items.map((entry) => entry.placed),
        [{ position: 10, length: 70, constraint: "STRETCH" }],
    );
});

test("fill в фрейме меньше отступов — наименьшая длина", () => {
    const tight: OverlayAxis = { size: 20, hug: false, edges: { near: 10, far: 20 } };
    const line = overlayAxis(tight, "start", [item(5, true)]);
    assert.deepEqual(
        line.items.map((entry) => entry.placed.length),
        [MIN_SIZE],
    );
});

function at(align: Align): Placed[] {
    return overlayAxis(FIXED, align, [item(30)]).items.map((entry) => entry.placed);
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
    const center = overlayAxis(FIXED, "center", [item(120)]).items.map((entry) => entry.placed);
    const end = overlayAxis(FIXED, "end", [item(120)]).items.map((entry) => entry.placed);
    assert.deepEqual(center, [{ position: -15, length: 120, constraint: "CENTER" }]);
    assert.deepEqual(end, [{ position: -40, length: 120, constraint: "MAX" }]);
});

test("hug у центра — ребёнок по центру нового размера", () => {
    const line = overlayAxis(HUG, "center", [item(20), item(40)]);
    assert.equal(line.size, 50);
    assert.deepEqual(
        line.items.map((entry) => entry.placed.position),
        [14, 4],
    );
});

test("ребёнок возвращается вместе с положением, порядок сохраняется", () => {
    const first = { ...item(10), name: "first" };
    const second = { ...item(20), name: "second" };
    assert.deepEqual(
        overlayAxis(FIXED, "start", [first, second]).items.map((entry) => entry.item.name),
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
    assert.equal(inFlow(layoutOf({ preset: { ref: "figma/presets/ImageIndicator", axes: {} } })), true);
});
