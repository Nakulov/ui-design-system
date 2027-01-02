import assert from "node:assert/strict";
import { test } from "node:test";
import type { Control, Plain } from "./model.ts";
import { activeState, shownPlain } from "./shown.ts";

const DEFAULT: Plain = { shadow: "zero", cornerRadius: { all: "zero" }, clip: false };
const PRESSED: Plain = { ...DEFAULT, overlay: { solid: "overlayPressed" } };
const DISABLED: Plain = { ...DEFAULT, clip: true };
const FOCUSED: Plain = { ...DEFAULT, stroke: { width: "m", color: "primary" } };
const CONTROL: Control = { default: DEFAULT, pressed: PRESSED, disabled: DISABLED };

test("plain — оформление как есть при любом состоянии", () => {
    assert.equal(shownPlain({ plain: PRESSED }, false, "disabled"), PRESSED);
});

test("selectable — default выбранного или невыбранного", () => {
    const selected: Control = { default: FOCUSED, pressed: PRESSED, disabled: DISABLED };
    const appearance = { selectable: { unselected: CONTROL, selected } };
    assert.equal(shownPlain(appearance, true, "disabled"), FOCUSED);
    assert.equal(shownPlain(appearance, false, "pressed"), DEFAULT);
});

test("control — активное состояние, фокус — default", () => {
    assert.equal(shownPlain({ control: CONTROL }, false, "disabled"), DISABLED);
    assert.equal(shownPlain({ control: CONTROL }, false, "pressed"), PRESSED);
    assert.equal(shownPlain({ control: CONTROL }, false, "focused"), DEFAULT);
});

test("focusable — активное состояние, нажатие — default", () => {
    const appearance = { focusable: { default: DEFAULT, focused: FOCUSED, disabled: DISABLED } };
    assert.equal(shownPlain(appearance, false, "focused"), FOCUSED);
    assert.equal(shownPlain(appearance, false, "pressed"), DEFAULT);
});

test("активное состояние — ось state корня пресета важнее enabled", () => {
    assert.equal(activeState(false, "pressed"), "pressed");
});

test("активное состояние без оси — по enabled", () => {
    assert.equal(activeState(false), "disabled");
    assert.equal(activeState(), "default");
    assert.equal(activeState(true), "default");
});

test("незнакомое значение оси — по enabled", () => {
    assert.equal(activeState(false, "hovered"), "disabled");
});
