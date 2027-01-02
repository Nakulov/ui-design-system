import assert from "node:assert/strict";
import { test } from "node:test";
import { cornerRadii } from "./corners.ts";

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
    const corners = { topStart: "xl", topEnd: { custom: { value: 6 } }, bottomStart: "zero", bottomEnd: "s" };
    assert.deepEqual(cornerRadii({ corners }), corners);
});

test("прежняя запись — величина шкалы у всех углов", () => {
    assert.deepEqual(cornerRadii("m"), { topStart: "m", topEnd: "m", bottomStart: "m", bottomEnd: "m" });
});
