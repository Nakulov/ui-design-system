import assert from "node:assert/strict";
import { test } from "node:test";
import {
    clearEnabled,
    clearIcon,
    clearShown,
    cursorHeight,
    fieldState,
    fieldText,
    fieldValues,
    needsBody,
    placeholderParts,
    shownText,
} from "./textFieldForm.ts";

const ICON = { Image: { source: { resource: { icon: { name: "close", color: "onSurfaceVariant" } } } } };
const REMOTE = { Image: { source: { remote: { origin: { url: "https://cdn.example.com/x.png" } } } } };
const TEXT = { Text: { content: { plain: "×" } } };
const EDGE = { content: { default: ICON, focused: ICON, disabled: ICON }, gap: "s", verticalAlignment: "center" };

/** Кнопка очистки с деревьями состояний; без `pressed` и `disabled` — копии `default`, как после `defaults.ts`. */
function clear(states: Record<string, unknown>): Record<string, unknown> {
    return {
        visibility: "always",
        gap: "s",
        button: { states: { pressed: states.default, disabled: states.default, ...states } },
    };
}

test("пустое value и value без plain — пустой текст", () => {
    assert.equal(fieldText({ plain: "" }), "");
    assert.equal(fieldText(), "");
    assert.equal(fieldText({ plain: "anna@example.com" }), "anna@example.com");
});

test("variant: filled по пустоте текста, state — disabled при enabled = false", () => {
    assert.deepEqual(fieldValues("", true), { filled: "false", state: "default" });
    assert.deepEqual(fieldValues("a"), { filled: "true", state: "default" });
    assert.deepEqual(fieldValues("a", false), { filled: "true", state: "disabled" });
});

test("состояние поля: нажатия у поля нет — default", () => {
    assert.equal(fieldState("pressed"), "default");
    assert.equal(fieldState("focused"), "focused");
    assert.equal(fieldState("disabled"), "disabled");
});

test("secure — точка на каждый символ, в том числе составной", () => {
    assert.equal(shownText("пароль", true), "••••••");
    assert.equal(shownText("a😀", true), "••");
    assert.equal(shownText("пароль", false), "пароль");
});

test("без краёв и кнопки очистки — экземпляр", () => {
    assert.equal(needsBody({}), false);
});

test("край — тело", () => {
    assert.equal(needsBody({ leading: EDGE }), true);
    assert.equal(needsBody({ trailing: EDGE }), true);
});

test("кнопка очистки — один Image с символом во всех состояниях — экземпляр", () => {
    assert.equal(needsBody({ clearButton: clear({ default: ICON }) }), false);
});

test("кнопка очистки со своим деревом состояния, картинкой по адресу или не Image — тело", () => {
    assert.equal(needsBody({ clearButton: clear({ default: ICON, disabled: TEXT }) }), true);
    assert.equal(needsBody({ clearButton: clear({ default: REMOTE }) }), true);
    assert.equal(needsBody({ clearButton: clear({ default: TEXT }) }), true);
});

test("символ кнопки очистки — из дерева default; дерево не символ — нет", () => {
    assert.deepEqual(clearIcon({ default: ICON, pressed: ICON, disabled: ICON }), {
        name: "close",
        color: "onSurfaceVariant",
    });
    assert.equal(clearIcon({ default: REMOTE, pressed: REMOTE, disabled: REMOTE }), undefined);
});

test("подсказка plain — один кусок без замен", () => {
    assert.deepEqual(placeholderParts({ plain: "E-mail" }, true), { parts: [{ value: "E-mail" }], replaced: [] });
});

test("символ в подсказке, в том числе по краю, — пробел и имя в замененных", () => {
    const form = placeholderParts(
        { rich: { spans: [{ icon: { name: "search" } }, { text: { value: "Найти" } }, { icon: { name: "mic" } }] } },
        true,
    );
    assert.deepEqual(form.parts, [{ value: " " }, { value: "Найти", style: { value: "Найти" } }, { value: " " }]);
    assert.deepEqual(form.replaced, ["search", "mic"]);
});

test("в disabled цвета фрагментов подсказки не действуют, остальной стиль остаётся", () => {
    const span = {
        text: { value: "Найти", typography: "labelLarge", color: "primary", decoration: "underline" as const },
    };
    assert.deepEqual(placeholderParts({ rich: { spans: [span] } }, false).parts, [
        { value: "Найти", style: { value: "Найти", typography: "labelLarge", decoration: "underline" } },
    ]);
    assert.deepEqual(placeholderParts({ rich: { spans: [span] } }, true).parts, [{ value: "Найти", style: span.text }]);
});

test("видимость кнопки очистки: always, whileEditing — в focused, whileNotEmpty — при тексте", () => {
    assert.equal(clearShown("always", "default", false), true);
    assert.equal(clearShown("whileEditing", "focused", false), true);
    assert.equal(clearShown("whileEditing", "default", true), false);
    assert.equal(clearShown("whileNotEmpty", "focused", true), true);
    assert.equal(clearShown("whileNotEmpty", "focused", false), false);
});

test("кнопка очистки выключена у пустого или выключенного поля", () => {
    assert.equal(clearEnabled("default", true), true);
    assert.equal(clearEnabled("default", false), false);
    assert.equal(clearEnabled("disabled", true), false);
});

test("высота курсора: пиксели — как есть, проценты — от кегля, AUTO и без стиля — кегль × 1,2", () => {
    assert.equal(cursorHeight({ unit: "PIXELS", value: 24 }, 16), 24);
    assert.equal(cursorHeight({ unit: "PERCENT", value: 150 }, 16), 24);
    assert.equal(cursorHeight({ unit: "AUTO" }, 32), 38.4);
    assert.equal(cursorHeight(), 19.2);
});
