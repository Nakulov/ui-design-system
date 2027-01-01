import assert from "node:assert/strict";
import { test } from "node:test";
import { sampleLabel, sampleRows } from "./sampleCards.ts";

const IMAGE = "components/image/Image";
const TEXT = "components/text/Text";
const COUNT = "contracts/components/image/samples/ImageCountSample.json";
const DOT = "contracts/components/image/samples/ImageDotSample.json";
const LABEL = "contracts/components/text/samples/TextLabelSample.json";

test("образцы компонентов — строка на владельца, строки по идентификатору", () => {
    const rows = sampleRows({
        [LABEL]: { owner: TEXT, model: { Text: {} } },
        [COUNT]: { owner: IMAGE, model: { Image: { id: "count" } } },
        [DOT]: { owner: IMAGE, model: { Image: { id: "dot" } } },
    });

    assert.deepEqual(
        rows.map((row) => row.owner),
        [IMAGE, TEXT],
    );
    assert.deepEqual(rows[0].cards, [
        { key: COUNT, label: "ImageCountSample", model: { Image: { id: "count" } } },
        { key: DOT, label: "ImageDotSample", model: { Image: { id: "dot" } } },
    ]);
});

test("сэмплы core не рисуются", () => {
    const event = "contracts/core/event/samples/EventClickSample.json";

    assert.deepEqual(sampleRows({ [event]: { owner: "core/event/Event", model: {} } }), []);
});

test("подпись карточки — имя файла без .json, у SampleMin и SampleMax — пометка «сгенерирован»", () => {
    assert.equal(sampleLabel(COUNT), "ImageCountSample");
    assert.equal(
        sampleLabel("contracts/components/image/samples/ImageSampleMin.json"),
        "ImageSampleMin · сгенерирован",
    );
    assert.equal(
        sampleLabel("contracts/components/image/samples/ImageSampleMax.json"),
        "ImageSampleMax · сгенерирован",
    );
});
