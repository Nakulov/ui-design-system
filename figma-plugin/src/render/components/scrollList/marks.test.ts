import assert from "node:assert/strict";
import { test } from "node:test";
import { contentView } from "./contentForm.ts";
import { cellMarks, windowMarks, type WindowMarks } from "./marks.ts";
import type { ContentEntry, HorizontalGrid, ListContent, VerticalGrid } from "./model.ts";

const LIST: ListContent = { alignment: "start", gap: "zero", position: "top", reversed: false, snapToItem: false };
const GRID = { rowGap: "zero", columnGap: "zero" } as const;
const EMPTY = { content: "", reversed: "", snapToItem: "", adaptive: "", initialPage: "" };

function marksOf(content: ContentEntry): WindowMarks {
    return windowMarks(contentView(content));
}

test("список — вид, reversed и snapToItem только включённые", () => {
    assert.deepEqual(marksOf({ vertical: { ...LIST, reversed: true } }), {
        ...EMPTY,
        content: "vertical",
        reversed: "true",
    });
    assert.deepEqual(marksOf({ horizontal: { ...LIST, snapToItem: true } }), {
        ...EMPTY,
        content: "horizontal",
        snapToItem: "true",
    });
});

test("вертикальная сетка — adaptive значением Size в JSON, без snapToItem", () => {
    const grid: VerticalGrid = { ...GRID, columns: { adaptive: "l" } };
    assert.deepEqual(marksOf({ verticalGrid: grid }), { ...EMPTY, content: "verticalGrid", adaptive: '"l"' });
});

test("горизонтальная сетка — snapToItem; fixed без метки adaptive", () => {
    const grid: HorizontalGrid = { ...GRID, rows: { fixed: 2 }, snapToItem: true };
    assert.deepEqual(marksOf({ horizontalGrid: grid }), {
        ...EMPTY,
        content: "horizontalGrid",
        snapToItem: "true",
    });
});

test("adaptive custom — объект в JSON", () => {
    const grid: VerticalGrid = { ...GRID, columns: { adaptive: { custom: { value: 96 } } } };
    assert.equal(marksOf({ verticalGrid: grid }).adaptive, '{"custom":{"value":96}}');
});

test("пейджер — initialPage, если не 0", () => {
    assert.deepEqual(marksOf({ verticalPager: { gap: "zero", initialPage: 0 } }), {
        ...EMPTY,
        content: "verticalPager",
    });
    assert.equal(marksOf({ horizontalPager: { gap: "zero", initialPage: 2 } }).initialPage, "2");
});

test("ячейка списка — element и viewportFraction, если задан", () => {
    assert.deepEqual(cellMarks("item", { viewportFraction: 0.4 }), {
        element: "item",
        viewportFraction: "0.4",
        span: "",
    });
    assert.deepEqual(cellMarks("header"), { element: "header", viewportFraction: "", span: "" });
});

test("ячейка сетки — span full или число, если не 1; у заголовка метки span нет", () => {
    assert.equal(cellMarks("item", { span: "full" }).span, "full");
    assert.equal(cellMarks("item", { span: 3 }).span, "3");
    assert.equal(cellMarks("item", { span: 1 }).span, "");
    assert.equal(cellMarks("header", { span: "full" }).span, "");
});

test("страница пейджера — element page", () => {
    assert.deepEqual(cellMarks("page"), { element: "page", viewportFraction: "", span: "" });
});
