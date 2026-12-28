import assert from "node:assert/strict";
import { test } from "node:test";
import { contentView } from "./contentForm.ts";
import type { HorizontalGrid, ListContent, PagerContent, VerticalGrid } from "./model.ts";

const LIST: ListContent = { alignment: "start", gap: "zero", position: "top", reversed: false, snapToItem: false };
const PAGER: PagerContent = { gap: "zero", initialPage: 0 };

test("список — раскладка list, ось по ключу", () => {
    assert.deepEqual(contentView({ vertical: LIST }), { type: "list", kind: "vertical", vertical: true, list: LIST });
    assert.deepEqual(contentView({ horizontal: LIST }), {
        type: "list",
        kind: "horizontal",
        vertical: false,
        list: LIST,
    });
});

test("вертикальная сетка — колонки, без snapToItem", () => {
    const grid: VerticalGrid = { rowGap: "zero", columnGap: "zero", columns: { fixed: 2 } };
    assert.deepEqual(contentView({ verticalGrid: grid }), {
        type: "grid",
        kind: "verticalGrid",
        vertical: true,
        grid,
        tracks: { fixed: 2 },
        snapToItem: false,
    });
});

test("горизонтальная сетка — строки и snapToItem", () => {
    const grid: HorizontalGrid = { rowGap: "zero", columnGap: "zero", rows: { adaptive: "l" }, snapToItem: true };
    assert.deepEqual(contentView({ horizontalGrid: grid }), {
        type: "grid",
        kind: "horizontalGrid",
        vertical: false,
        grid,
        tracks: { adaptive: "l" },
        snapToItem: true,
    });
});

test("пейджер — раскладка pager, ось по ключу", () => {
    assert.deepEqual(contentView({ verticalPager: PAGER }), {
        type: "pager",
        kind: "verticalPager",
        vertical: true,
        pager: PAGER,
    });
    assert.deepEqual(contentView({ horizontalPager: PAGER }), {
        type: "pager",
        kind: "horizontalPager",
        vertical: false,
        pager: PAGER,
    });
});
