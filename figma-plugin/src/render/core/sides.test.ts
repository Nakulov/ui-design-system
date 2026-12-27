import assert from "node:assert/strict";
import { test } from "node:test";
import { paddingSides } from "./sides.ts";

test("all — одинаковый отступ со всех сторон", () => {
    assert.deepEqual(paddingSides({ all: "m" }), { start: "m", top: "m", end: "m", bottom: "m" });
});

test("symmetric — horizontal по бокам, vertical сверху и снизу", () => {
    assert.deepEqual(paddingSides({ symmetric: { horizontal: "l", vertical: "xs" } }), {
        start: "l",
        top: "xs",
        end: "l",
        bottom: "xs",
    });
});

test("sides — стороны как заданы, custom сохраняется", () => {
    const sides = { start: "s", top: { custom: { value: 3 } }, end: "zero", bottom: "m" };
    assert.deepEqual(paddingSides({ sides }), sides);
});
