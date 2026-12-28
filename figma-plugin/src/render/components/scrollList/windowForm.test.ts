import assert from "node:assert/strict";
import { test } from "node:test";
import type { Layout } from "../../core/model.ts";
import { MIN_SIZE, NO_EDGES } from "../../core/pinned.ts";
import { hugs, room } from "./windowForm.ts";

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
