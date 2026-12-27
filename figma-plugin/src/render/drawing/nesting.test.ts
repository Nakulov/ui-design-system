import assert from "node:assert/strict";
import { test } from "node:test";
import { deepestFirst } from "./nesting.ts";

const ROOT = { at: "Container" };
const CHILD = { at: "Container.children[0]/Container" };
const GRANDCHILD = { at: "Container.children[0]/Container.children[1]/Container" };
const SIBLING = { at: "Container.children[1]/Pressable" };

test("вложенные раньше родителей", () => {
    assert.deepEqual(deepestFirst([ROOT, CHILD, GRANDCHILD]), [GRANDCHILD, CHILD, ROOT]);
});

test("одна глубина — в порядке добавления", () => {
    assert.deepEqual(deepestFirst([SIBLING, ROOT, CHILD]), [SIBLING, CHILD, ROOT]);
});

test("без шагов — пусто", () => {
    assert.deepEqual(deepestFirst([]), []);
});
