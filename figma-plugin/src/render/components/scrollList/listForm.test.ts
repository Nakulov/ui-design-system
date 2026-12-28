import assert from "node:assert/strict";
import { test } from "node:test";
import { MIN_SIZE } from "../../core/pinned.ts";
import { fractionLength, fractionValid, listAlign, listOrder, type ListPosition } from "./listForm.ts";

test("порядок слоёв — порядок модели, у reversed — с конца", () => {
    assert.deepEqual(listOrder(3, false), [0, 1, 2]);
    assert.deepEqual(listOrder(3, true), [2, 1, 0]);
    assert.deepEqual(listOrder(0, true), []);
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

test("содержимое длиной в окно — по position, а не к концу у reversed", () => {
    assert.equal(listAlign({ ...SHORT, content: 300, reversed: true, position: "top" }), "MIN");
});

test("содержимое длиннее окна — к началу, у reversed — к концу", () => {
    const long = { ...SHORT, content: 500 };
    assert.equal(listAlign(long), "MIN");
    assert.equal(listAlign({ ...long, reversed: true }), "MAX");
});

test("hug вдоль оси — по position даже у длинного содержимого", () => {
    assert.equal(listAlign({ ...SHORT, hug: true, content: 500, position: "end" }), "MAX");
});
