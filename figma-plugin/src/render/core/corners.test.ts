import assert from "node:assert/strict";
import { test } from "node:test";
import { cornerRadii, isFullRadius } from "./corners.ts";

test("full — у всех углов число больше любого слоя, без переменной шкалы", () => {
    const full = { custom: { value: 9999 } };
    assert.deepEqual(cornerRadii("full"), { topStart: full, topEnd: full, bottomStart: full, bottomEnd: full });
});

test("all — одинаковый радиус у всех углов", () => {
    assert.deepEqual(cornerRadii({ all: "m" }), { topStart: "m", topEnd: "m", bottomStart: "m", bottomEnd: "m" });
});

test("all — custom сохраняется", () => {
    const custom = { custom: { value: 6 } };
    assert.deepEqual(cornerRadii({ all: custom }), {
        topStart: custom,
        topEnd: custom,
        bottomStart: custom,
        bottomEnd: custom,
    });
});

test("corners — углы как заданы, custom сохраняется", () => {
    const corners = { topStart: "xl", topEnd: { custom: { value: 6 } }, bottomStart: "m", bottomEnd: "s" };
    assert.deepEqual(cornerRadii({ corners }), corners);
});

test("полное скругление — только число full, не радиус шкалы", () => {
    assert.equal(isFullRadius(9999), true);
    assert.equal(isFullRadius(9998), false);
    assert.equal(isFullRadius(10000), false);
    assert.equal(isFullRadius(24), false);
    assert.equal(isFullRadius(0), false);
});

test("zero — число 0 без переменной шкалы", () => {
    const square = { custom: { value: 0 } };
    assert.deepEqual(cornerRadii({ all: "zero" }), {
        topStart: square,
        topEnd: square,
        bottomStart: square,
        bottomEnd: square,
    });
});

test("corners с zero — число 0 только у этих углов", () => {
    const square = { custom: { value: 0 } };
    const corners = { topStart: "xl", topEnd: "xl", bottomStart: "zero", bottomEnd: "zero" };
    assert.deepEqual(cornerRadii({ corners }), { ...corners, bottomStart: square, bottomEnd: square });
});
