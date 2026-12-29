import assert from "node:assert/strict";
import { test } from "node:test";
import { sampleLabel, sampleRows } from "./sampleCards.ts";

const BADGE = "components/badge/Badge";
const TEXT = "components/text/Text";
const COUNT = "contracts/components/badge/samples/BadgeCountSample.json";
const DOT = "contracts/components/badge/samples/BadgeDotSample.json";
const LABEL = "contracts/components/text/samples/TextLabelSample.json";

test("образцы компонентов — строка на владельца, строки по идентификатору", () => {
    const rows = sampleRows({
        [LABEL]: { owner: TEXT, model: { Text: {} } },
        [COUNT]: { owner: BADGE, model: { Badge: { id: "count" } } },
        [DOT]: { owner: BADGE, model: { Badge: { id: "dot" } } },
    });

    assert.deepEqual(
        rows.map((row) => row.owner),
        [BADGE, TEXT],
    );
    assert.deepEqual(rows[0].cards, [
        { key: COUNT, label: "BadgeCountSample", model: { Badge: { id: "count" } } },
        { key: DOT, label: "BadgeDotSample", model: { Badge: { id: "dot" } } },
    ]);
});

test("образцы core не рисуются", () => {
    const event = "contracts/core/event/samples/EventClickSample.json";

    assert.deepEqual(sampleRows({ [event]: { owner: "core/event/Event", model: {} } }), []);
});

test("подпись карточки — имя файла без .json, у SampleMin и SampleMax — пометка «сгенерирован»", () => {
    assert.equal(sampleLabel(COUNT), "BadgeCountSample");
    assert.equal(
        sampleLabel("contracts/components/badge/samples/BadgeSampleMin.json"),
        "BadgeSampleMin · сгенерирован",
    );
    assert.equal(
        sampleLabel("contracts/components/badge/samples/BadgeSampleMax.json"),
        "BadgeSampleMax · сгенерирован",
    );
});
