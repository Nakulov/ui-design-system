import assert from "node:assert/strict";
import { test } from "node:test";
import { describe, matches, withDefaultState } from "./variants.ts";

test("variant подходит, когда совпали все значения модели", () => {
    assert.equal(matches({ content: "text", state: "default" }, { content: "text" }), true);
});

test("variant не подходит при другом значении", () => {
    assert.equal(matches({ content: "image", state: "default" }, { content: "text" }), false);
});

test("variant без свойства модели не подходит", () => {
    assert.equal(matches({ content: "text" }, { content: "text", state: "default" }), false);
});

test("без значений подходит любой variant", () => {
    assert.equal(matches({ content: "text" }, {}), true);
});

test("значения для сообщения — через запятую", () => {
    assert.equal(describe({ filled: "true", state: "disabled" }), "filled=true, state=disabled");
});

test("ось state без значения — default", () => {
    assert.deepEqual(withDefaultState({ filled: "true" }, true), { filled: "true", state: "default" });
});

test("заданное состояние сохраняется", () => {
    assert.deepEqual(withDefaultState({ state: "disabled" }, true), { state: "disabled" });
});

test("без оси state значения не меняются", () => {
    assert.deepEqual(withDefaultState({ source: "remote" }, false), { source: "remote" });
});
