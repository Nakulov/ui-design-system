import assert from "node:assert/strict";
import { test } from "node:test";
import type { Layout } from "../../core/model.ts";
import type { Token } from "../../foundation/token.ts";
import { badgeKind, minWidthRule, needsBody } from "./badgeForm.ts";

const TEXT = { text: { value: "99+", typography: "labelSmall", color: "onError" } };
const ICON = { image: { resource: { icon: { name: "check", color: "onPrimary" } } } };
const REMOTE = {
    image: { remote: { origin: { url: "https://cdn.example.com/a.png" }, scale: "crop", alignment: "center" } },
};

/** Раскладка бейджа: ширина `hug`, с `min` — если задан. */
function layout(height: Layout["height"]["sizing"], widthMin?: Token): Layout {
    const width = widthMin === undefined ? { sizing: "hug" as const } : { sizing: "hug" as const, min: widthMin };
    return { width, height: { sizing: height }, position: "flow" };
}

test("без содержимого — variant none", () => {
    assert.equal(badgeKind(), "none");
});

test("текст — variant text", () => {
    assert.equal(badgeKind(TEXT), "text");
});

test("символ и картинка по адресу — variant image", () => {
    assert.equal(badgeKind(ICON), "image");
    assert.equal(badgeKind(REMOTE), "image");
});

test("картинка по адресу — рисуется телом", () => {
    assert.equal(needsBody(REMOTE), true);
});

test("символ, текст и пустой бейдж — экземпляр", () => {
    assert.equal(needsBody(ICON), false);
    assert.equal(needsBody(TEXT), false);
    assert.equal(needsBody(), false);
});

test("высота fixed — минимальная ширина той же величиной Size", () => {
    assert.deepEqual(minWidthRule(layout({ fixed: "xs" })), { token: "xs" });
    assert.deepEqual(minWidthRule(layout({ fixed: { custom: { value: 20 } } })), {
        token: { custom: { value: 20 } },
    });
});

test("высота hug и fill — минимальная ширина по высоте", () => {
    assert.equal(minWidthRule(layout("hug")), "height");
    assert.equal(minWidthRule(layout("fill")), "height");
});

test("своя width.min модели — правило не ставится", () => {
    assert.equal(minWidthRule(layout({ fixed: "xs" }, "xs")), "none");
    assert.equal(minWidthRule(layout("hug", "xs")), "none");
});
