import assert from "node:assert/strict";
import { test } from "node:test";
import type { Layout } from "../../core/model.ts";
import { MIN_SIZE, NO_EDGES } from "../../core/pinned.ts";
import { fractionLength, fractionValid, hugs, listAlign, listOrder, room, type ListPosition } from "./listForm.ts";

test("порядок слоёв — порядок модели, у reversed — с конца", () => {
    assert.deepEqual(listOrder(3, false), [0, 1, 2]);
    assert.deepEqual(listOrder(3, true), [2, 1, 0]);
    assert.deepEqual(listOrder(0, true), []);
});

test("оси hug — вдоль оси прокрутки и поперёк", () => {
    const layout: Layout = { width: { sizing: "hug" }, height: { sizing: "fill" }, position: "flow" };
    assert.deepEqual(hugs(layout, true), { along: false, across: true });
    assert.deepEqual(hugs(layout, false), { along: true, across: false });
});

test("место для ячеек — окно без отступов окна и contentPadding, не меньше MIN_SIZE", () => {
    assert.equal(room(300, { near: 16, far: 16 }, { near: 8, far: 8 }), 252);
    assert.equal(room(300, NO_EDGES, NO_EDGES), 300);
    assert.equal(room(10, { near: 16, far: 16 }, NO_EDGES), MIN_SIZE);
});

test("доля окна — 0 < значение ≤ 1", () => {
    assert.equal(fractionValid(0.4), true);
    assert.equal(fractionValid(1), true);
    assert.equal(fractionValid(0), false);
    assert.equal(fractionValid(1.5), false);
    assert.equal(fractionValid(-0.1), false);
});

test("длина ячейки — доля места, не меньше MIN_SIZE", () => {
    assert.equal(fractionLength(200, 0.5), 100);
    assert.equal(fractionLength(200, 0), MIN_SIZE);
});

const SHORT: ListPosition = { hug: false, content: 100, inner: 300, reversed: false, position: "center" };

test("содержимое короче окна — по position", () => {
    assert.equal(listAlign(SHORT), "CENTER");
    assert.equal(listAlign({ ...SHORT, position: "bottom" }), "MAX");
    assert.equal(listAlign({ ...SHORT, reversed: true, position: "top" }), "MIN");
});

test("содержимое длиннее окна — к началу, у reversed — к концу", () => {
    const long = { ...SHORT, content: 500 };
    assert.equal(listAlign(long), "MIN");
    assert.equal(listAlign({ ...long, reversed: true }), "MAX");
});

test("hug вдоль оси — по position даже у длинного содержимого", () => {
    assert.equal(listAlign({ ...SHORT, hug: true, content: 500, position: "end" }), "MAX");
});
