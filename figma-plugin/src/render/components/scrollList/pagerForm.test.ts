import assert from "node:assert/strict";
import { test } from "node:test";
import { MIN_SIZE, NO_EDGES } from "../../core/pinned.ts";
import { hugSize, initialPageIssue, pagerStart, shownPage } from "./pagerForm.ts";

test("показанная страница — initialPage, прижатая к 0…числу страниц − 1", () => {
    assert.equal(shownPage(1, 3), 1);
    assert.equal(shownPage(-1, 3), 0);
    assert.equal(shownPage(5, 3), 2);
    assert.equal(shownPage(2, 0), 0);
});

test("сообщение — только о прижатой initialPage", () => {
    assert.equal(initialPageIssue(0, 3), undefined);
    assert.equal(initialPageIssue(2, 3), undefined);
    assert.equal(initialPageIssue(-1, 3), "initialPage -1 меньше 0, показана первая страница");
    assert.equal(initialPageIssue(3, 3), "initialPage 3 больше числа страниц, показана последняя");
    assert.equal(initialPageIssue(5, 0), undefined);
    assert.equal(initialPageIssue(-1, 0), "initialPage -1 меньше 0, показана первая страница");
});

test("начало content — отступ окна минус показанные страницы с промежутками", () => {
    assert.equal(pagerStart(16, 0, 300, 8), 16);
    assert.equal(pagerStart(16, 2, 300, 8), -600);
});

test("окно hug — содержимое и отступы окна, не меньше MIN_SIZE", () => {
    assert.equal(hugSize(100, { near: 8, far: 12 }), 120);
    assert.equal(hugSize(0, NO_EDGES), MIN_SIZE);
});
