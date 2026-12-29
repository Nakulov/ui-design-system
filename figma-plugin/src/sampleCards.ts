// Строки страницы Samples: образцы компонентов по владельцам и подписи карточек
// (docs/project/architecture/bundle.md, «Образцы»).
import type { Id, Sample } from "./bundle.ts";

/** Сгенерированный образец —`<Контракт>SampleMin.json` или `<Контракт>SampleMax.json`, узнаётся по суффиксу имени
 *  (docs/project/contracts/layout.md, CTR-LAYOUT-3). */
const GENERATED = /Sample(?:Min|Max)\.json$/u;
const EXTENSION = ".json";

/** Карточка образца: ключ — путь файла, подпись — имя файла, модель. */
export type SampleCard = { key: string; label: string; model: unknown };

/** Строка образцов одного компонента: идентификатор владельца и карточки в порядке набора. */
export type SampleRow = { owner: Id; cards: SampleCard[] };

/** Образцы компонентов по владельцам, строки — по идентификатору владельца;
 *  образцы core — фрагменты модели и не рисуются. */
export function sampleRows(samples: Record<string, Sample>): SampleRow[] {
    const rows = new Map<Id, SampleRow>();
    for (const [key, sample] of Object.entries(samples)) {
        if (!sample.owner.startsWith("components/")) continue;
        const row = rows.get(sample.owner) ?? { owner: sample.owner, cards: [] };
        row.cards.push({ key, label: sampleLabel(key), model: sample.model });
        rows.set(sample.owner, row);
    }
    // oxlint-disable-next-line unicorn/no-array-sort -- toSorted нет в lib es2020; сортируется свежая копия
    return [...rows.values()].sort((a, b) => a.owner.localeCompare(b.owner));
}

/** Подпись карточки: имя файла без `.json`, у сгенерированного — с пометкой «сгенерирован». */
export function sampleLabel(key: string): string {
    const name = key.slice(key.lastIndexOf("/") + 1, -EXTENSION.length);
    return GENERATED.test(key) ? `${name} · сгенерирован` : name;
}
