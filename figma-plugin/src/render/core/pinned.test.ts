import assert from "node:assert/strict";
import { test } from "node:test";
import type { Token } from "../foundation/token.ts";
import { MIN_SIZE, NO_EDGES, placeHorizontal, placeVertical } from "./pinned.ts";

const SPACING: Record<string, number> = { zero: 0, s: 8, m: 12 };

function offset(token: Token): number {
    return typeof token === "string" ? (SPACING[token] ?? Number.NaN) : token.custom.value;
}

test("start — от ближнего края со смещением, MIN", () => {
    assert.deepEqual(placeHorizontal({ start: { offset: "s" } }, 100, 20, NO_EDGES, offset), {
        position: 8,
        length: 20,
        constraint: "MIN",
    });
});

test("end — от дальнего края за вычетом отступа родителя и длины, MAX", () => {
    assert.deepEqual(placeHorizontal({ end: { offset: "m" } }, 100, 20, { near: 4, far: 6 }, offset), {
        position: 62,
        length: 20,
        constraint: "MAX",
    });
});

test("center — по середине со смещением, CENTER", () => {
    assert.deepEqual(placeHorizontal({ center: { offset: { custom: { value: 5 } } } }, 100, 20, NO_EDGES, offset), {
        position: 45,
        length: 20,
        constraint: "CENTER",
    });
});

test("stretch — длина между отступами, STRETCH", () => {
    assert.deepEqual(placeVertical({ stretch: { top: "s", bottom: "m" } }, 100, 20, { near: 2, far: 3 }, offset), {
        position: 10,
        length: 75,
        constraint: "STRETCH",
    });
});

test("stretch по горизонтали — длина между отступами родителя и смещениями, STRETCH", () => {
    assert.deepEqual(placeHorizontal({ stretch: { start: "s", end: "m" } }, 100, 20, { near: 4, far: 6 }, offset), {
        position: 12,
        length: 70,
        constraint: "STRETCH",
    });
});

test("stretch — отступы больше размера: длина не меньше наименьшей", () => {
    const placed = placeHorizontal({ stretch: { start: "m", end: "m" } }, 10, 5, NO_EDGES, offset);
    assert.equal(placed.length, MIN_SIZE);
});

test("top — от верхнего края с отступом родителя и смещением, MIN", () => {
    assert.deepEqual(placeVertical({ top: { offset: "s" } }, 50, 10, { near: 3, far: 5 }, offset), {
        position: 11,
        length: 10,
        constraint: "MIN",
    });
});

test("center по вертикали — по середине со смещением, CENTER", () => {
    assert.deepEqual(placeVertical({ center: { offset: { custom: { value: -4 } } } }, 50, 10, NO_EDGES, offset), {
        position: 16,
        length: 10,
        constraint: "CENTER",
    });
});

test("bottom — от нижнего края, MAX", () => {
    assert.deepEqual(placeVertical({ bottom: { offset: "zero" } }, 50, 10, NO_EDGES, offset), {
        position: 40,
        length: 10,
        constraint: "MAX",
    });
});
