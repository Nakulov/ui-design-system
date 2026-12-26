# Тесты — TS-TEST

Формат правил и префиксы — [README.md](README.md).

### TS-TEST-1. Тест — `node --test`, файл `<модуль>.test.ts` рядом с модулем
Почему: встроенный раннер Node (`node:test`) и `node:assert/strict` запускают TypeScript без сборки и без зависимостей ([Test runner](https://nodejs.org/api/test.html)); нужен Node 26 из `figma-plugin/.nvmrc`. Тест рядом с модулем меняется вместе с ним, и по модулю тест находится сразу.
Проверка: ревью
```text
// Разрешено
src/versions.ts
src/versions.test.ts

// Запрещено — отдельная папка тестов и тестовый фреймворк
src/tests/versions.spec.ts
import { describe, it, expect } from "vitest";
```

### TS-TEST-2. Тесты — только к чистым расчётам без Figma API
Почему: подставного Figma API нет: подделка повторяла бы наше представление об API, а не его поведение. Расчёт — размеры, разбор версий, преобразование модели — лежит в своём файле без обращений к `figma` и без импорта файлов, которые к нему обращаются; код с Figma API проверяется в Figma ([figma/check.md](../figma/check.md)).
Проверка: тестовая программа `tsconfig.test.json` без типов Figma — расчёт, обратившийся к `figma`, в ней не компилируется (`error TS2304: Cannot find name 'figma'`); + ревью
```ts
// Разрешено — versions.ts: расчёт без Figma
export function later(a: string, b: string): boolean {
    return compare(a, b) > 0;
}

// Запрещено — расчёт и Figma API в одном файле, тест тянет figma
export function later(a: string, b: string): boolean {
    figma.notify(`${a} > ${b}`);
    return compare(a, b) > 0;
}
```

### TS-TEST-3. Тест и проверяемые им файлы — импорт с `.ts`, только удаляемый синтаксис
Почему: Node запускает TypeScript, только удаляя типы ([Type stripping](https://nodejs.org/api/typescript.html#type-stripping)): импорт без расширения он не находит, а синтаксис, порождающий код, — `enum`, `namespace`, свойства в параметрах конструктора — не запускает. `allowImportingTsExtensions` и `erasableSyntaxOnly` стоят в `tsconfig.code.json`, его наследуют все программы, поэтому неудаляемый синтаксис ловит `typecheck` во всём коде. Тесты — своя программа `tsconfig.test.json` с типами Node: с типами Figma они несовместимы, обе объявляют `console` и `fetch`.
Проверка: `typecheck` — `error TS1294` на неудаляемый синтаксис; `node --test` — `ERR_MODULE_NOT_FOUND` на импорт без `.ts`. Тестовую программу `typecheck` проверяет с первым тестом (`tsc -p tsconfig.test.json`): без тестов `tsc` падает с TS18003.
```ts
// Разрешено
import { later } from "./versions.ts";

class Range {
    private readonly from: number;

    constructor(from: number) {
        this.from = from;
    }
}

// Запрещено — импорт без расширения и свойство в параметре конструктора
import { later } from "./versions";

class Range {
    constructor(private readonly from: number) {}
}
```

### TS-TEST-4. `test` и `describe` из `node:test` — без `await`
Почему: `test()` возвращает промис, и `no-floating-promises` считал бы забытым каждый тест, хотя раннер сам их ждёт. Для `*.test.ts` они — `allowForKnownSafeCalls` ([no-floating-promises](https://oxc.rs/docs/guide/usage/linter/rules/typescript/no-floating-promises.html)); другие промисы в тестах по-прежнему ловятся.
Проверка: Oxlint `typescript/no-floating-promises`, `overrides` для `src/**/*.test.ts` в `.oxlintrc.json`
```ts
// Разрешено
test("более поздняя версия", () => {
    assert.equal(later("2.0", "1.0"), true);
});

// Запрещено — обёртка ради правила
void test("более поздняя версия", () => {
    assert.equal(later("2.0", "1.0"), true);
});
```
