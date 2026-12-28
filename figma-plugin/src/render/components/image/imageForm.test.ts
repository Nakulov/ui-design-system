import assert from "node:assert/strict";
import { test } from "node:test";
import { iconFit, imageTransform, isUnreachable, type ImageAlignment } from "./imageForm.ts";

test("хост в домене .invalid — недоступен", () => {
    assert.equal(isUnreachable("https://cdn.example.invalid/items/42.jpg"), true);
    assert.equal(isUnreachable("https://CDN.EXAMPLE.INVALID/items/42.jpg"), true);
    assert.equal(isUnreachable("https://cdn.example.invalid:8080/items/42.jpg"), true);
});

test("хост invalid целиком — недоступен", () => {
    assert.equal(isUnreachable("https://invalid/42.jpg"), true);
});

test("invalid не в конце хоста или в пути — адрес обычный", () => {
    assert.equal(isUnreachable("https://invalid.example.com/42.jpg"), false);
    assert.equal(isUnreachable("https://example.com/invalid/42.invalid"), false);
    assert.equal(isUnreachable("https://example.invalidx/42.jpg"), false);
});

test("не адрес — не недоступен", () => {
    assert.equal(isUnreachable("product.invalid"), false);
});

test("квадратная область при осях не hug — символ растягивается", () => {
    const fit = iconFit({ width: 48, height: 48 }, { width: 16, height: 16 }, { width: false, height: false });
    assert.equal(fit, "fill");
});

test("неквадратная область — масштаб по меньшей оси", () => {
    const fit = iconFit({ width: 48, height: 32 }, { width: 16, height: 16 }, { width: false, height: false });
    assert.deepEqual(fit, { width: 32, height: 32 });
});

test("область квадратная с точностью до полпикселя — символ растягивается", () => {
    const fit = iconFit({ width: 48, height: 47.6 }, { width: 16, height: 16 }, { width: false, height: false });
    assert.equal(fit, "fill");
});

test("разница сторон в полпикселя — область неквадратная, масштаб", () => {
    const fit = iconFit({ width: 48, height: 47.5 }, { width: 16, height: 16 }, { width: false, height: false });
    assert.deepEqual(fit, { width: 47.5, height: 47.5 });
});

test("ось hug не ограничивает масштаб", () => {
    const fit = iconFit({ width: 48, height: 10 }, { width: 16, height: 16 }, { width: false, height: true });
    assert.deepEqual(fit, { width: 48, height: 48 });
});

test("ось hug по ширине не ограничивает масштаб по высоте", () => {
    const fit = iconFit({ width: 10, height: 48 }, { width: 16, height: 16 }, { width: true, height: false });
    assert.deepEqual(fit, { width: 48, height: 48 });
});

test("обе оси hug — собственный размер", () => {
    const fit = iconFit({ width: 48, height: 32 }, { width: 16, height: 16 }, { width: true, height: true });
    assert.deepEqual(fit, { width: 16, height: 16 });
});

test("пустая область — масштаб не меньше 0,01", () => {
    const fit = iconFit({ width: 0, height: 10 }, { width: 100, height: 100 }, { width: false, height: false });
    assert.deepEqual(fit, { width: 1, height: 1 });
});

const SQUARE = { width: 100, height: 100 };
const WIDE = { width: 200, height: 100 };
const TALL = { width: 100, height: 200 };

/** Сдвиг при `crop` в квадратном слое: широкой картинки — по ширине, высокой — по высоте. */
const CROP_OFFSETS: [ImageAlignment, number, number][] = [
    ["topStart", 0, 0],
    ["topCenter", 0.25, 0],
    ["topEnd", 0.5, 0],
    ["centerStart", 0, 0.25],
    ["center", 0.25, 0.25],
    ["centerEnd", 0.5, 0.25],
    ["bottomStart", 0, 0.5],
    ["bottomCenter", 0.25, 0.5],
    ["bottomEnd", 0.5, 0.5],
];

for (const [alignment, offsetX, offsetY] of CROP_OFFSETS) {
    test(`crop ${alignment}: видна доля картинки по длинной оси, сдвиг по alignment`, () => {
        assert.deepEqual(imageTransform(SQUARE, WIDE, "crop", alignment), [
            [0.5, 0, offsetX],
            [0, 1, 0],
        ]);
        assert.deepEqual(imageTransform(SQUARE, TALL, "crop", alignment), [
            [1, 0, 0],
            [0, 0.5, offsetY],
        ]);
    });
}

test("fit высокой картинки: поля по ширине, сдвиг по alignment", () => {
    assert.deepEqual(imageTransform(SQUARE, TALL, "fit", "topEnd"), [
        [2, 0, -1],
        [0, 1, 0],
    ]);
    assert.deepEqual(imageTransform(SQUARE, TALL, "fit", "bottomCenter"), [
        [2, 0, -0.5],
        [0, 1, 0],
    ]);
});

test("fit: поля по узкой оси, сдвиг по alignment", () => {
    const layer = { width: 100, height: 100 };
    const picture = { width: 200, height: 100 };
    assert.deepEqual(imageTransform(layer, picture, "fit", "bottomCenter"), [
        [1, 0, 0],
        [0, 2, -1],
    ]);
    assert.deepEqual(imageTransform(layer, picture, "fit", "centerStart"), [
        [1, 0, 0],
        [0, 2, -0.5],
    ]);
});
