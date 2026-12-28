import assert from "node:assert/strict";
import { test } from "node:test";
import { textForm, type TextSpan } from "./textForm.ts";

const STAR: TextSpan = { icon: { name: "star" } };
const ARROW: TextSpan = { icon: { name: "arrow", typography: "labelSmall", color: "primary" } };
const HELLO: TextSpan = { text: { value: "Привет", color: "primary" } };
const WORLD: TextSpan = { text: { value: "мир" } };

test("простой текст — текстовый слой без символов", () => {
    assert.deepEqual(textForm({ plain: "Текст" }), {
        icon: false,
        parts: [{ value: "Текст" }],
        replaced: [],
    });
});

test("фрагменты без символов — текстовый слой со стилями фрагментов", () => {
    const form = textForm({ rich: { spans: [HELLO, WORLD] } });
    assert.equal(form.icon, false);
    assert.deepEqual(form.parts, [
        { value: "Привет", style: { value: "Привет", color: "primary" } },
        { value: "мир", style: { value: "мир" } },
    ]);
});

test("символ первым — text/icon с символом до текста", () => {
    const form = textForm({ rich: { spans: [STAR, HELLO] } });
    assert.equal(form.icon, true);
    assert.deepEqual(form.leading, { name: "star" });
    assert.equal(form.trailing, undefined);
    assert.deepEqual(
        form.parts.map((part) => part.value),
        ["Привет"],
    );
});

test("символ последним — text/icon с символом после текста", () => {
    const form = textForm({ rich: { spans: [HELLO, ARROW] } });
    assert.equal(form.icon, true);
    assert.equal(form.leading, undefined);
    assert.deepEqual(form.trailing, { name: "arrow", typography: "labelSmall", color: "primary" });
});

test("символы с двух сторон — оба по краям", () => {
    const form = textForm({ rich: { spans: [STAR, HELLO, ARROW] } });
    assert.deepEqual([form.leading?.name, form.trailing?.name], ["star", "arrow"]);
    assert.deepEqual(form.replaced, []);
});

test("символ в середине без символов по краям — текстовый слой, символ — пробел", () => {
    const form = textForm({ rich: { spans: [HELLO, STAR, WORLD] } });
    assert.equal(form.icon, false);
    assert.equal(form.parts.map((part) => part.value).join(""), "Привет мир");
    assert.deepEqual(form.replaced, [{ name: "star" }]);
});

test("символ в середине при символе по краю — text/icon, средний — пробел", () => {
    const form = textForm({ rich: { spans: [ARROW, HELLO, STAR, WORLD] } });
    assert.equal(form.icon, true);
    assert.equal(form.parts.map((part) => part.value).join(""), "Привет мир");
    assert.deepEqual(form.replaced, [{ name: "star" }]);
});

test("только символ — text/icon с пустым текстом, символ до текста", () => {
    const form = textForm({ rich: { spans: [STAR] } });
    assert.equal(form.icon, true);
    assert.deepEqual(form.leading, { name: "star" });
    assert.equal(form.trailing, undefined);
    assert.deepEqual(form.parts, []);
});

test("два символа без текста — оба по краям, текст пустой", () => {
    const form = textForm({ rich: { spans: [STAR, ARROW] } });
    assert.equal(form.icon, true);
    assert.deepEqual(form.leading, { name: "star" });
    assert.deepEqual(form.trailing, { name: "arrow", typography: "labelSmall", color: "primary" });
    assert.deepEqual(form.parts, []);
    assert.deepEqual(form.replaced, []);
});

test("пустые фрагменты — текстовый слой без кусков", () => {
    const form = textForm({ rich: { spans: [] } });
    assert.equal(form.icon, false);
    assert.equal(form.leading, undefined);
    assert.equal(form.trailing, undefined);
    assert.deepEqual(form.parts, []);
    assert.deepEqual(form.replaced, []);
});
