import assert from "node:assert/strict";
import { test } from "node:test";
import { MIN_SIZE } from "../../core/pinned.ts";
import { cellSpan, gridPlan, trackCount, type GridPlace } from "./gridForm.ts";
import type { Span } from "./model.ts";

function places(spans: Span[], count: number, vertical = true): GridPlace[] {
    return gridPlan(
        spans.map((span) => ({ span })),
        count,
        vertical,
    ).items.map((entry) => entry.place);
}

test("ширина — заголовок и full на всю строку, без span — 1, число не прижато", () => {
    assert.equal(cellSpan("header"), "full");
    assert.equal(cellSpan("item", "full"), "full");
    assert.equal(cellSpan("item", { count: 2 }), 2);
    assert.equal(cellSpan("item", { count: 0 }), 0);
    assert.equal(cellSpan("item"), 1);
});

test("fixed — число, меньше 1 — 1, дробное — вниз", () => {
    assert.equal(trackCount({ fixed: 3 }, 0, 0), 3);
    assert.equal(trackCount({ fixed: 0 }, 0, 0), 1);
    assert.equal(trackCount({ fixed: 2.7 }, 0, 0), 2);
});

test("adaptive — сколько дорожек не уже наименьшей помещается с промежутками, не меньше 1", () => {
    assert.equal(trackCount({ adaptive: 100 }, 340, 20), 3);
    assert.equal(trackCount({ adaptive: 100 }, 339, 20), 2);
    assert.equal(trackCount({ adaptive: 500 }, 340, 20), 1);
});

test("adaptive меньше MIN_SIZE — дорожки шириной MIN_SIZE, число конечное", () => {
    assert.equal(trackCount({ adaptive: 0 }, 340, 0), Math.floor(340 / MIN_SIZE));
});

test("вертикальная — строки заполняются слева направо", () => {
    assert.deepEqual(places([1, 1, 1], 2), [
        { row: 0, column: 0, rowSpan: 1, columnSpan: 1 },
        { row: 0, column: 1, rowSpan: 1, columnSpan: 1 },
        { row: 1, column: 0, rowSpan: 1, columnSpan: 1 },
    ]);
    const plan = gridPlan([{ span: 1 }, { span: 1 }, { span: 1 }], 2, true);
    assert.deepEqual([plan.rows, plan.columns], [2, 2]);
});

test("не поместившийся в остаток строки — в новую строку", () => {
    assert.deepEqual(places([1, 2], 2), [
        { row: 0, column: 0, rowSpan: 1, columnSpan: 1 },
        { row: 1, column: 0, rowSpan: 1, columnSpan: 2 },
    ]);
});

test("full — на всю строку", () => {
    assert.deepEqual(places(["full", 1, 1], 3), [
        { row: 0, column: 0, rowSpan: 1, columnSpan: 3 },
        { row: 1, column: 0, rowSpan: 1, columnSpan: 1 },
        { row: 1, column: 1, rowSpan: 1, columnSpan: 1 },
    ]);
});

test("span прижат к 1…числу колонок", () => {
    assert.equal(places([5], 3)[0]?.columnSpan, 3);
    assert.equal(places([0], 3)[0]?.columnSpan, 1);
});

test("горизонтальная — столбцы сверху вниз, span по строкам", () => {
    assert.deepEqual(places([1, 2, 1], 2, false), [
        { row: 0, column: 0, rowSpan: 1, columnSpan: 1 },
        { row: 0, column: 1, rowSpan: 2, columnSpan: 1 },
        { row: 0, column: 2, rowSpan: 1, columnSpan: 1 },
    ]);
    const plan = gridPlan([{ span: 1 }, { span: 2 }, { span: 1 }], 2, false);
    assert.deepEqual([plan.rows, plan.columns], [2, 3]);
});

test("без элементов — ноль линий", () => {
    const plan = gridPlan([], 3, true);
    assert.deepEqual([plan.items.length, plan.rows, plan.columns], [0, 0, 3]);
});
