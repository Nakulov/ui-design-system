import assert from "node:assert/strict";
import { test } from "node:test";
import { cornerConstraints, cornerField, cornerPoint, cutAround, maskArea } from "./corners.ts";

const CARRIER = { width: 40, height: 20 };

test("прямой угол — вершина угла", () => {
    assert.deepEqual(cornerPoint("topEnd", CARRIER, 0), { x: 40, y: 0 });
    assert.deepEqual(cornerPoint("bottomStart", CARRIER, 0), { x: 0, y: 20 });
});

test("скруглённый угол — середина дуги под 45°", () => {
    const point = cornerPoint("topStart", CARRIER, 8);
    const inset = 8 * (1 - Math.SQRT1_2);
    assert.deepEqual(point, { x: inset, y: inset });
});

test("скругление больше половины стороны прижимается к ней", () => {
    const inset = 10 * (1 - Math.SQRT1_2);
    assert.deepEqual(cornerPoint("bottomEnd", CARRIER, 999), { x: 40 - inset, y: 20 - inset });
});

test("поле скругления и констрейнты — по углу", () => {
    assert.equal(cornerField("topStart"), "topLeftRadius");
    assert.equal(cornerField("topEnd"), "topRightRadius");
    assert.equal(cornerField("bottomStart"), "bottomLeftRadius");
    assert.equal(cornerField("bottomEnd"), "bottomRightRadius");
    assert.deepEqual(cornerConstraints("topEnd"), { horizontal: "MAX", vertical: "MIN" });
    assert.deepEqual(cornerConstraints("bottomStart"), { horizontal: "MIN", vertical: "MAX" });
});

test("вырез — индикатор, расширенный на gap, скругления + gap в том же порядке углов", () => {
    assert.deepEqual(cutAround({ x: 40, y: 0 }, { width: 8, height: 8 }, [1, 2, 3, 4], 2), {
        x: 34,
        y: -6,
        width: 12,
        height: 12,
        radii: [3, 4, 5, 6],
    });
});

test("область маски — все прямоугольники с запасом 1 от начала обёртки", () => {
    const boxes = [
        { x: 100, y: 50, width: 40, height: 20 },
        { x: 136, y: 46, width: 8, height: 8 },
    ];
    assert.deepEqual(maskArea(boxes, { x: 100, y: 50 }), { left: -1, top: -5, right: 45, bottom: 21 });
});
