# Отрисовка по слоям контрактов

**Цель:** плагин Figma рисует модель новой отрисовкой `figma-plugin/src/render/`, разложенной по слоям контрактов (`foundation/`, `core/`, обход `drawing/`, компонент Text), а `render.ts` удаляется.
**Архитектура:** реестр отрисовщиков компонентов (`ComponentRenderer`) и контекст отрисовки (`RenderContext`). Слои зависят в одну сторону: `foundation/` ← `core/` ← `drawing/` ← `components/`. Чистые расчёты лежат в отдельных файлах без Figma API и покрыты тестами `node --test`.
**Стек:** TypeScript 7, Figma Plugin API (`@figma/plugin-typings` 1.142.0), `node:test`, Oxlint, oxfmt, esbuild.

---

## Ограничения
- Не трогать: `figma-plugin/src/samples.ts`, `components.ts`, `presets.ts`, `documentation.ts` — страницы не меняются: их импорт `"./render"` после удаления `render.ts` разрешается в `render/index.ts` (журнал груминга #454).
- Не трогать: `figma-plugin/src/checklist.ts` (`FRAMES`) и `figma-plugin/src/components.ts:23` (`TEXT_PROPERTY`) — это #458.
- Не трогать: `figma-plugin/src/foundation.ts` и имя слоя `vector` символа — это #452.
- Не переносить метку `padding` у фрейма без Auto Layout (`render.ts:689–692`, чтение в `pin`) — это #457.
- Только TypeScript, без новых зависимостей.

## Обзор
- **Что реализуется.** Папка `figma-plugin/src/render/`:
  - `foundation/` — смысл foundation-сущностей в Figma;
  - `core/` — поля базовой модели;
  - `drawing/` — обход, экземпляр или тело, индикаторы;
  - `components/text.ts` — отрисовщик Text;
  - `index.ts` — реестр и вход для страниц.
  
  Тесты чистых расчётов подключены к `npm test` и CI.
- **Какую проблему решает.** `render.ts` — 1800 строк одного класса, выбор по имени компонента повторяется в четырёх местах, тестов нет (#332). Теперь новый компонент добавляется файлом и строкой реестра, а расчёты проверяются тестами.
- **Как встраивается.** Страницы по-прежнему вызывают `new Renderer(tokens, report, label, library?, instances?)`, `draw(entry, parent, reuse, slot?, state?)` и `Tokens.load(bundle)`. В реестре пока только Text — остальные компоненты плагин рисует как «компонент не поддерживается и не отрисован».
- **Критерии цели:**
  - страницы `Samples`, `Components`, `Presets`, `Screens` и документация строятся новой отрисовкой и не падают;
  - Text рисуется телом и экземпляром. `text/icon` выбирается, когда символ стоит первым и (или) последним, или когда содержимое — только символ;
  - остальные компоненты — сообщение «компонент не поддерживается и не отрисован» в модели и «компонент не поддерживается, Figma-компонент не построен» на странице `Components`;
  - `render.ts` удалён, исключения TS-LINT-7 и TS-FMT-2 сняты, `lint` и `format:check` проверяют весь `src`;
  - `npm --prefix figma-plugin test` зелёный локально и в CI (`check.yml`);
  - документы — `architecture/figma-plugin.md`, `contracts/new-component.md`, `figma/render.md` («Текст с символами», п. 1), `typescript/lint.md`, `typescript/formatting.md`, `docs/project/README.md` — описывают новую отрисовку.

## Контекст
- Задействованные файлы:
  - `figma-plugin/src/render.ts` — старая отрисовка, удаляется в PR 3;
  - `figma-plugin/src/{samples,components,presets,documentation}.ts` — вызывают `Renderer` и `Tokens`; `components.ts:120` — `RENDERED`;
  - `figma-plugin/src/ids.ts` — `mark`, `ref`, `rgba` и идентификаторы контрактов foundation;
  - `figma-plugin/src/bundle.ts` — типы набора; `figma-plugin/src/report.ts` — `Report.warn`;
  - `figma-plugin/package.json`, `.oxlintrc.json`, `.oxfmtrc.json`, `tsconfig.test.json` (уже есть: `types: ["node"]`, `include: src/**/*.test.ts`);
  - `.github/workflows/check.yml:65-71` — задание `check` для плагина.
- Паттерны:
  - метки `sharedPluginData` (`ref`, `id`, `slot`, `role`) — по `docs/project/figma/update.md` («Места слоёв») и `render.md`;
  - смысл каждого слоя — по `render.md` и `mapping.md`;
  - код переносится из `render.ts` по смыслу, а не дословно: старый файл исключён из `lint`, новый код проходит все правила без бейзлайна (TS-LINT-2).
- Зависимости:
  - `@figma/plugin-typings`;
  - Node 26 из `figma-plugin/.nvmrc` — для `node --test` с TypeScript.
  
  `lib` в `tsconfig.code.json` — `es2020`: `Array.prototype.at` недоступен, поэтому код берёт элементы через `slice`, `pop` и индексы.

## Структура файлов
Карта пакетов `figma-plugin/src/render/`:
- `render/` (корень) — сборка реестра и вход для страниц (`index.ts`);
- `foundation/` — смысл foundation-сущности в Figma: переменные, стили, символы;
- `core/` — применение поля базовой модели к корню без рекурсии;
- `drawing/` — обход дерева модели: экземпляр или тело, слои по месту, индикаторы;
- `components/` — отрисовщик компонента, файл на компонент;
- источник структуры — журнал эпика #451 («Архитектура») и `docs/project/architecture/figma-plugin.md` (правится в задаче 16), раскладка по `COM-PKG`.

Файлы сверх списка эпика:
- `core/sides.ts`, `core/pinned.ts`, `core/shown.ts`, `drawing/variants.ts`, `drawing/corners.ts`, `components/textForm.ts` — чистые расчёты (TS-TEST-2);
- `core/base.ts`, `drawing/{library,run,root,body}.ts`, `drawing/cutout.ts`, `foundation/token.ts` — по TS-LINT-4: файлы и функции в пределах 300 и 50 строк, одна ответственность на файл.

Поиск Figma-компонентов библиотеки — в `drawing/library.ts`, а не в `drawing/instance.ts`, как в журнале груминга (изменено при плане). Его вызывают и экземпляр, и пресет, и страницы через `Tokens.register` и `Tokens.library`.

**PR 1 — основа слоёв: foundation и core с тестами расчётов**
- Создать: `figma-plugin/src/render/foundation/token.ts` — запись величин foundation в модели (типы `Token`, `Color`, `Shadow`)
- Создать: `figma-plugin/src/render/foundation/tokens.ts` — переменные, стили, символы файла на прогон (`Tokens`), канал сообщений (`Warn`, `Env`); вход: `Tokens.read(bundle): Promise<Found>` (protected)
- Создать: `figma-plugin/src/render/foundation/scale.ts` — величина шкалы: число и привязка к переменной; вход: `assignScale(env, node, field, contract, token): void`
- Создать: `figma-plugin/src/render/foundation/color.ts` — заливка ролью и перепривязка заливок; вход: `paint(env, color): SolidPaint`, `resolvePaints(root): Promise<void>`
- Создать: `figma-plugin/src/render/foundation/elevation.ts` — тень уровнем или `custom`; вход: `applyShadow(env, node, shadow): Promise<void>`
- Создать: `figma-plugin/src/render/core/model.ts` — типы базовой модели и чтение записи компонента; вход: `firstEntry(value)`, `isBase(value)`
- Создать: `figma-plugin/src/render/core/sides.ts` — стороны отступа; вход: `paddingSides(padding): Sides`
- Создать: `figma-plugin/src/render/core/sides.test.ts` — `all`, `symmetric`, `sides`
- Создать: `figma-plugin/src/render/core/pinned.ts` — положение закреплённого слоя по оси; вход: `placeHorizontal`, `placeVertical`
- Создать: `figma-plugin/src/render/core/pinned.test.ts` — края, центр, растяжение, прижатие длины
- Создать: `figma-plugin/src/render/core/shown.ts` — показанное и активное состояние; вход: `shownPlain`, `activeState`
- Создать: `figma-plugin/src/render/core/shown.test.ts` — варианты оформления и состояния
- Создать: `figma-plugin/src/render/core/layout.ts` — размеры, `min`/`max`, `pinned`, сжатие пустого; вход: `applyLayout(env, frame, layout, parentAuto)`
- Создать: `figma-plugin/src/render/core/padding.ts` — отступы полями Auto Layout; вход: `applyPadding(env, frame, padding)`
- Создать: `figma-plugin/src/render/core/appearance.ts` — оформление и слой наложения; вход: `applyAppearance`, `styleOverlay`
- Создать: `figma-plugin/src/render/core/base.ts` — сброс корня и поля базовой модели; вход: `resetRoot(frame)`, `applyBase(env, frame, model, plain, parentAuto)`
- Изменить: `figma-plugin/package.json:9` — `test` и тестовая программа в `typecheck`
- Изменить: `.github/workflows/check.yml:68` — шаг `npm test`
- Изменить: `docs/project/README.md` — `test` в «Запусти» строки TypeScript и в «Командах»

**PR 2 — обход дерева рисует Text**
- Создать: `figma-plugin/src/render/foundation/typography.ts` — шрифты, текстовый стиль, кегль символа; вход: `Fonts`, `setText`, `setRangeRole`, `bindIconSize`
- Создать: `figma-plugin/src/render/foundation/icon.ts` — экземпляр символа; вход: `iconComponent`, `setIcon`
- Создать: `figma-plugin/src/render/drawing/component.ts` — интерфейс отрисовщика и контекст (`ComponentRenderer`, `RenderContext`, `Kept`, `Target`, `Refusal`)
- Создать: `figma-plugin/src/render/drawing/library.ts` — Figma-компоненты библиотеки на прогон; вход: `LibraryTokens.load(bundle)`
- Создать: `figma-plugin/src/render/drawing/run.ts` — состояние одной отрисовки (`Run`, `Spot`, `Drawn`)
- Создать: `figma-plugin/src/render/drawing/layers.ts` — слои по месту: `take`, `attach`, `place`, `resetBody`, метки
- Создать: `figma-plugin/src/render/drawing/root.ts` — наложение и лишние слои корня; вход: `finishRoot(root, plain, kept, ctx)`
- Создать: `figma-plugin/src/render/drawing/body.ts` — тело компонента; вход: `drawBody(node, ctx)`
- Создать: `figma-plugin/src/render/drawing/variants.ts` — выбор variant; вход: `matches`, `describe`, `withDefaultState`
- Создать: `figma-plugin/src/render/drawing/variants.test.ts` — совпадение, сообщение, ось `state`
- Создать: `figma-plugin/src/render/drawing/instance.ts` — экземпляр Figma-компонента; вход: `drawInstance(node, ctx)`, `mainOf`, `instanceOf`
- Создать: `figma-plugin/src/render/drawing/preset.ts` — вложенный пресет; вход: `drawPreset(data, spot, run, at)`
- Создать: `figma-plugin/src/render/drawing/node.ts` — узел обхода; вход: `drawNode(entry, spot, run)`
- Создать: `figma-plugin/src/render/drawing/renderer.ts` — отрисовка модели со страницы (`Renderer`)
- Создать: `figma-plugin/src/render/components/textForm.ts` — форма Text; вход: `textForm(content): TextForm`
- Создать: `figma-plugin/src/render/components/textForm.test.ts` — правила формы
- Создать: `figma-plugin/src/render/components/text.ts` — отрисовщик Text (`text: ComponentRenderer`)
- Создать: `figma-plugin/src/render/index.ts` — реестр, `RENDERED`, `Tokens`, `Renderer`

**PR 3 — страницы рисуют новой отрисовкой**
- Создать: `figma-plugin/src/render/drawing/corners.ts` — геометрия индикаторов; вход: `cornerPoint`, `cutAround`, `maskArea`, `cornerField`, `cornerConstraints`
- Создать: `figma-plugin/src/render/drawing/corners.test.ts` — точка угла, вырез, область маски
- Создать: `figma-plugin/src/render/drawing/cutout.ts` — положение якорей и маска выреза; вход: `cutout(env, wrapper, carrier, placed)`
- Создать: `figma-plugin/src/render/drawing/indicators.ts` — обёртка, носитель, якоря; вход: `drawIndicated(node, run, draw)`
- Изменить: `figma-plugin/src/render/drawing/node.ts` — модель с индикаторами рисуется обёрткой
- Удалить: `figma-plugin/src/render.ts`
- Изменить: `figma-plugin/.oxlintrc.json:46-47`, `figma-plugin/.oxfmtrc.json:4` — снять `ignorePatterns`
- Изменить: `docs/project/typescript/lint.md:82-92` — удалить TS-LINT-7; `docs/project/typescript/formatting.md:21` — фраза о `render.ts`
- Изменить: `docs/project/architecture/figma-plugin.md:16,31` — `render/` и зависимости слоёв
- Изменить: `docs/project/contracts/new-component.md:3,9,23` — файл отрисовщика и строка реестра
- Изменить: `docs/project/figma/render.md:194-198` — «Текст с символами», п. 1 под правило формы

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- **Подходы:** из груминга — реестр отрисовщиков и контекст отрисовки (вариант А эпика #451), раскладка `render/` по слоям контрактов.
- **Решения:**
  - **Наружу `Tokens` — это `LibraryTokens`.** Наследник foundation-`Tokens` с `library`, `register`, `missing` и `component(name)`. Почему: страницы вызывают `tokens.register` и `tokens.library` (`components.ts:222,258`, `presets.ts:248,340`), а `foundation/` ни от чего не зависит.
  - **`Renderer` в `index.ts` — подкласс `drawing/renderer.ts` с реестром.** Почему: страницы создают `Renderer` без реестра, а `drawing/` не знает компонентов.
  - **Text не делится на два отрисовщика.** Один отрисовщик `components/text.ts` плюс чистый расчёт формы `components/textForm.ts`. Почему: один контракт — одна строка реестра; форма — расчёт без Figma и покрыта тестом. Закрывает «Открыто» груминга.
  - **Канал окружения — объект, а не параметры.** `Env` = `{ tokens, warn }` для `foundation/`, `LayoutEnv` = `Env` + `defer` для `core/`. `RenderContext` их расширяет и передаётся в `core/` целиком. Почему: меньше параметров, `core/` не знает `drawing/`.
  - **Модель читается без приведения типов.** Через предикаты `isBase`, `isTextModel`, `isPresetNode`: `no-unsafe-type-assertion` запрещает `as`. Модель проверена `validate.py` и дополнена `defaults.ts`, поэтому предикат проверяет только поля верхнего уровня.
  - **`refuseInstance` возвращает `Refusal`.** `{ reason?: string }`: без `reason` — тело без сообщения (поле ввода с краями), с причиной — тело и сообщение (картинка по адресу в бейдже). Уточняет интерфейс эпика.
  - **Отложенные шаги — одна очередь размещений.** Координаты `pinned`, слой наложения, вырез индикаторов. Очередь раскладки `overlay` добавит подзадача Container (#457): в #454 таких шагов нет. Шаг помнит путь узла: сбой шага — сообщение «<путь>: не размещён: <ошибка>», остальные шаги выполняются; шаг слоя, удалённого после сбоя экземпляра, пропускается.
  - **Text с пропавшим символом.** Слой символа остаётся в `kept`: тело удаляет его как лишний, экземпляр скрывает. В `render.ts` слой удалялся и в экземпляре, где Figma бросает исключение.
  - **Нет величины шкалы в наборе.** `Tokens.number` бросает `TypeError`: тело остаётся недорисованным с сообщением — поля базовой модели и содержимое тела в одном `try`. В `render.ts` получался `NaN`.
  - **Блоки PR 1 и PR 2 — по слоям, в Figma проверяется только PR 3.** Причина: минимальный вертикальный срез (foundation, core, обход, Text, переключение страниц) — ≈ 35 файлов при лимите блока 20, а склеивать файлы запрещают TS-LINT-4 и правило карты. Отступление от решения эпика «каждый PR проверяется в Figma» — согласовано пользователем при раскладке блоков (план, 2026-12-27). PR 1 и PR 2 проверяются командами (`typecheck`, `test`, `lint`, `build`); страницы до PR 3 рисуют `render.ts`, параллельного кода в работе нет.
  - **Отказ от экземпляра проверяется до поиска Figma-компонента.** Порядок сообщений у Badge и TextField поменяется — их подзадачи это учтут.
- **Как вписывается в систему.** Страницы не меняются. `checklist.ts` `FRAMES` не трогаем — это факт отображения (#458).
- **Обратная совместимость:** не нужна — старую отрисовку не поддерживаем (решение эпика #451). Слои, нарисованные старой отрисовкой, находятся по тем же меткам `slot` и `ref`.
- **Запасной вариант:** если `LibraryTokens` как наследник не сойдётся с `Tokens.read` (protected static) в TypeScript 7, `index.ts` экспортирует объект с полями `foundation` и `library`. Тогда страницы пришлось бы менять — сначала вопрос пользователю.
- **Отклонено:** поиск библиотеки в `foundation/tokens.ts` — смешал бы foundation с Figma-компонентами (журнал груминга #454).

## Технические детали
- **Структуры:**
  - `Drawn` — узел обхода: `renderer`, `model`, `contract`, `key = id ?? slot`, `old`, `at`, `spot`;
  - `Spot` — место: `parent`, `kept`, `path`, `slot`;
  - `Target` — `{ id, values, label? }`: у Text в форме `text/icon` — `{ id: "components/text/Text#icon", values: {}, label: "text/icon" }`.
- **Поток обработки.** `Renderer.draw` → `drawNode`. Узел:
  1. запись не по формату — сообщение;
  2. `preset` — `drawPreset`;
  3. нет в реестре — «не поддерживается»;
  4. с индикаторами — `drawIndicated` (PR 3);
  5. иначе `drawComponent`: экземпляр (`drawInstance`), если `run.instances`, не `frame` и корень не сам Figma-компонент; не вышло — тело (`drawBody`).
  
  После обхода — отложенные шаги (`Run.place`), затем `resolvePaints`.
- **Сообщения:** `<label> › <путь>: <текст>`, путь — `<родитель>/<Компонент>`, вложенные — `<путь>.<поле>[<номер>]`.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: основа слоёв — foundation и core с тестами расчётов
  - [x] Задача 1: Базовая модель, стороны отступа и запуск тестов
  - [x] Задача 2: Положение закреплённого слоя
  - [x] Задача 3: Показанное состояние оформления
  - [x] Задача 4: Foundation-сущности в Figma
  - [x] Задача 5: Поля базовой модели на корне
  - [x] Приёмка
- PR 2: обход дерева рисует Text
  - [x] Задача 6: Выбор variant
  - [x] Задача 7: Форма Text
  - [x] Задача 8: Типографика и символы в Figma
  - [x] Задача 9: Интерфейс отрисовщика и состояние отрисовки
  - [x] Задача 10: Слои по месту и тело
  - [x] Задача 11: Экземпляр и вложенный пресет
  - [x] Задача 12: Узел обхода и вход отрисовки
  - [x] Задача 13: Отрисовщик Text и реестр
  - [x] Приёмка
- PR 3: страницы рисуют новой отрисовкой
  - [x] Задача 14: Геометрия индикаторов
  - [x] Задача 15: Индикаторы в обходе
  - [x] Задача 16: Удаление `render.ts`, исключений и обновление документов
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Закрыть #332 как вошедшую: тесты расчётов слоёв появились (журнал эпика #451, «касается #332»).

## PR 1: основа слоёв — foundation и core с тестами расчётов
**Объём:** `figma-plugin/src/render/foundation/` (5), `figma-plugin/src/render/core/` (11), `figma-plugin/package.json`, `.github/workflows/check.yml`, `docs/project/README.md`; ≈ 19 файлов. Новые файлы ещё никто не импортирует: страницы рисуют `render.ts`.

### Задача 1: Базовая модель, стороны отступа и запуск тестов
- Создать: `figma-plugin/src/render/foundation/token.ts` — типы величин foundation в модели
- Создать: `figma-plugin/src/render/core/model.ts` — типы базовой модели и чтение записи
- Создать: `figma-plugin/src/render/core/sides.ts` — стороны отступа
- Создать: `figma-plugin/src/render/core/sides.test.ts` — `all`, `symmetric`, `sides`
- Изменить: `figma-plugin/package.json:9` — `test`, `tsc -p tsconfig.test.json` в `typecheck` (TS-TEST-3: тестовая программа проверяется с первым тестом)
- Изменить: `.github/workflows/check.yml:68` — `npm test`
- Изменить: `docs/project/README.md` — `test` в строке TypeScript и в «Командах»

- [x] 1. Тест: стороны отступа — `figma-plugin/src/render/core/sides.test.ts`
```ts
import assert from "node:assert/strict";
import { test } from "node:test";
import { paddingSides } from "./sides.ts";

test("all — одинаковый отступ со всех сторон", () => {
    assert.deepEqual(paddingSides({ all: "m" }), { start: "m", top: "m", end: "m", bottom: "m" });
});

test("symmetric — horizontal по бокам, vertical сверху и снизу", () => {
    assert.deepEqual(paddingSides({ symmetric: { horizontal: "l", vertical: "xs" } }), {
        start: "l",
        top: "xs",
        end: "l",
        bottom: "xs",
    });
});

test("sides — стороны как заданы, custom сохраняется", () => {
    const sides = { start: "s", top: { custom: { value: 3 } }, end: "zero", bottom: "m" };
    assert.deepEqual(paddingSides({ sides }), sides);
});
```
- [x] 2. Минимальный код: типы величин, базовая модель, стороны отступа, запуск тестов

`figma-plugin/src/render/foundation/token.ts`:
```ts
// Запись величин foundation-сущностей в модели (docs/project/contracts/format.md, «Запись значений»).

/** Величина шкалы: вариант или вариант со свойствами `custom`. */
export type Token = string | { custom: { value: number } };

/** Цвет: роль или пара цветов режимов `custom` (contracts/foundation/colorRole/README.md, «Светлый и тёмный режим»). */
export type Color = string | { custom: { light: string; dark: string } };

/** Параметры тени `custom` (contracts/foundation/elevation/README.md). */
export type ElevationStyle = { offsetX: number; offsetY: number; blur: number; spread?: number; color: Color };

/** Тень: уровень `Elevation` или `custom`. */
export type Shadow = string | { custom: { value: ElevationStyle } };
```

`figma-plugin/src/render/core/model.ts`:
```ts
// Базовая модель компонента (contracts/core): типы полей и чтение записи компонента.
import type { Color, Shadow, Token } from "../foundation/token.ts";

/** Размер по оси: по содержимому, растянут или величина `Size`. */
export type Sizing = "hug" | "fill" | { fixed: Token };
/** Размер по оси с пределами `Size` (contracts/core/layout/definitions/LayoutDimension.json). */
export type Dimension = { sizing: Sizing; min?: Token; max?: Token };
/** Смещение от края или центра величиной `Spacing` (contracts/core/layout/definitions/LayoutPinOffset.json). */
export type PinOffset = { offset: Token };
/** Закрепление по горизонтали (contracts/core/layout/definitions/LayoutPinHorizontal.json). */
export type PinHorizontal =
    | { start: PinOffset }
    | { end: PinOffset }
    | { center: PinOffset }
    | { stretch: { start: Token; end: Token } };
/** Закрепление по вертикали (contracts/core/layout/definitions/LayoutPinVertical.json). */
export type PinVertical =
    | { top: PinOffset }
    | { bottom: PinOffset }
    | { center: PinOffset }
    | { stretch: { top: Token; bottom: Token } };
/** Закреплённое положение по краям родителя (contracts/core/layout/definitions/LayoutPinned.json). */
export type Pinned = { horizontal: PinHorizontal; vertical: PinVertical; relativeTo: "edge" | "content" };
/** Размеры и положение (contracts/core/layout/Layout.json). */
export type Layout = { width: Dimension; height: Dimension; position: "flow" | { pinned: Pinned } };
/** Отступы содержимого (contracts/core/padding/Padding.json). */
export type Padding =
    | { all: Token }
    | { symmetric: { horizontal: Token; vertical: Token } }
    | { sides: { start: Token; top: Token; end: Token; bottom: Token } };
/** Заливка цветом (contracts/core/appearance/definitions/AppearanceFill.json). */
export type Fill = { solid: Color };
/** Оформление одного состояния (contracts/core/appearance/definitions/AppearancePlain.json). */
export type Plain = {
    background?: Fill;
    shadow?: Shadow;
    cornerRadius?: Token;
    stroke?: { width: Token; color: Color };
    overlay?: Fill;
    clip: boolean;
};
/** Оформление элемента управления по состояниям (contracts/core/appearance/definitions/AppearanceControl.json). */
export type Control = { default: Plain; pressed: Plain; disabled: Plain };
/** Оформление: вариант по поведению компонента (contracts/core/appearance/Appearance.json). */
export type Appearance =
    | { plain: Plain }
    | { control: Control }
    | { selectable: { unselected: Control; selected: Control } }
    | { focusable: { default: Plain; focused: Plain; disabled: Plain } };
/** Угол носителя у индикатора (contracts/core/component/definitions/ComponentIndicatorAnchor.json). */
export type Anchor = "topStart" | "topEnd" | "bottomStart" | "bottomEnd";
/** Индикатор: запись компонента у угла носителя (contracts/core/component/definitions/ComponentIndicator.json). */
export type Indicator = { anchor: Anchor; content: unknown; gap?: Token };
/** Поля базовой модели и поля компонента. */
export type Base = {
    id?: string;
    layout: Layout;
    padding: Padding;
    appearance: Appearance;
    indicators?: Indicator[];
    selected?: boolean;
    enabled?: boolean;
    [field: string]: unknown;
};

/** Объект JSON. */
export function isRecord(value: unknown): value is Record<string, unknown> {
    return typeof value === "object" && value !== null && !Array.isArray(value);
}

/** Запись компонента — объект с одним ключом, именем компонента (docs/project/contracts/format.md, «Запись значений»). */
export function firstEntry(value: unknown): [string, unknown] | undefined {
    return isRecord(value) ? Object.entries(value)[0] : undefined;
}

/**
 * Модель с полями базовой модели. Модель проверена `tools/validate.py` и дополнена значениями по умолчанию
 * (`defaults.ts`), поэтому проверяется только наличие полей базовой модели.
 */
export function isBase(value: unknown): value is Base {
    return isRecord(value) && isRecord(value.layout) && isRecord(value.padding) && isRecord(value.appearance);
}
```

`figma-plugin/src/render/core/sides.ts`:
```ts
// Стороны отступа из записи `Padding` (contracts/core/padding/README.md).
import type { Token } from "../foundation/token.ts";
import type { Padding } from "./model.ts";

/** Отступ по сторонам; `start` — левая сторона: Figma рисует только слева направо. */
export type Sides = { start: Token; top: Token; end: Token; bottom: Token };

/** Стороны отступа: `all` — все одинаковые, `symmetric` — по осям, `sides` — как заданы. */
export function paddingSides(padding: Padding): Sides {
    if ("all" in padding) return { start: padding.all, top: padding.all, end: padding.all, bottom: padding.all };
    if ("symmetric" in padding) {
        const { horizontal, vertical } = padding.symmetric;
        return { start: horizontal, top: vertical, end: horizontal, bottom: vertical };
    }
    return padding.sides;
}
```

`figma-plugin/package.json` — строку `typecheck` заменить и добавить `test` после неё:
```json
    "typecheck": "tsc -p tsconfig.code.json && tsc -p tsconfig.ui.json && tsc -p tsconfig.test.json",
    "test": "node --test 'src/**/*.test.ts'",
```

`.github/workflows/check.yml` — после строки `          npm run typecheck`:
```yaml
          npm test
```

`docs/project/README.md`:
- в строке «пишешь или правишь код или тесты TypeScript в `figma-plugin/`» колонка «Запусти»: `` `typecheck`, `test`, `format`, `format:check`, `lint` ``;
- в «Командах» после строки `npm --prefix figma-plugin run typecheck`:
```sh
npm --prefix figma-plugin test                    # тесты плагина: node --test
```
- [x] 3. Запустить `npm --prefix figma-plugin test` — `ℹ pass 3`, `ℹ fail 0`
- [x] 4. Запустить `npm --prefix figma-plugin run format` (после правки), затем проверки языка: `npm --prefix figma-plugin run typecheck` (код выхода 0), `npm --prefix figma-plugin run format:check` (`All matched files use the correct format.`), `npm --prefix figma-plugin run lint` (код выхода 0)
- [x] 5. Коммит — тест, код, `package.json`, `check.yml`, `README.md` вместе

### Задача 2: Положение закреплённого слоя
- Создать: `figma-plugin/src/render/core/pinned.ts` — положение по оси в родителе
- Создать: `figma-plugin/src/render/core/pinned.test.ts` — края, центр, растяжение, прижатие длины

- [x] 1. Тест: `figma-plugin/src/render/core/pinned.test.ts`
```ts
import assert from "node:assert/strict";
import { test } from "node:test";
import type { Token } from "../foundation/token.ts";
import { MIN_SIZE, NO_EDGES, placeHorizontal, placeVertical } from "./pinned.ts";

const SPACING: Record<string, number> = { zero: 0, s: 8, m: 12 };

function offset(token: Token): number {
    return typeof token === "string" ? (SPACING[token] ?? Number.NaN) : token.custom.value;
}

test("start — от ближнего края со смещением, MIN", () => {
    assert.deepEqual(placeHorizontal({ start: { offset: "s" } }, 100, 20, NO_EDGES, offset), {
        position: 8,
        length: 20,
        constraint: "MIN",
    });
});

test("end — от дальнего края за вычетом отступа родителя и длины, MAX", () => {
    assert.deepEqual(placeHorizontal({ end: { offset: "m" } }, 100, 20, { near: 4, far: 6 }, offset), {
        position: 62,
        length: 20,
        constraint: "MAX",
    });
});

test("center — по середине со смещением, CENTER", () => {
    assert.deepEqual(placeHorizontal({ center: { offset: { custom: { value: 5 } } } }, 100, 20, NO_EDGES, offset), {
        position: 45,
        length: 20,
        constraint: "CENTER",
    });
});

test("stretch — длина между отступами, STRETCH", () => {
    assert.deepEqual(placeVertical({ stretch: { top: "s", bottom: "m" } }, 100, 20, { near: 2, far: 3 }, offset), {
        position: 10,
        length: 75,
        constraint: "STRETCH",
    });
});

test("stretch — отступы больше размера: длина не меньше наименьшей", () => {
    const placed = placeHorizontal({ stretch: { start: "m", end: "m" } }, 10, 5, NO_EDGES, offset);
    assert.equal(placed.length, MIN_SIZE);
});

test("bottom — от нижнего края, MAX", () => {
    assert.deepEqual(placeVertical({ bottom: { offset: "zero" } }, 50, 10, NO_EDGES, offset), {
        position: 40,
        length: 10,
        constraint: "MAX",
    });
});
```
- [x] 2. Минимальный код: `figma-plugin/src/render/core/pinned.ts`
```ts
// Координаты закреплённого слоя по краям родителя (docs/project/figma/render.md, «Базовая модель»).
import type { Token } from "../foundation/token.ts";
import type { PinHorizontal, PinVertical } from "./model.ts";

/** Наименьший размер слоя: нулевой Figma не принимает. */
export const MIN_SIZE = 0.01;

/** Констрейнт оси: `start`/`top` — MIN, `end`/`bottom` — MAX, `center` — CENTER, `stretch` — STRETCH. */
export type Constraint = "MIN" | "MAX" | "CENTER" | "STRETCH";

/** Положение слоя по оси: начало, длина и констрейнт. */
export type Placed = { position: number; length: number; constraint: Constraint };

/** Отступы родителя по оси: у ближнего и дальнего края. */
export type Edges = { near: number; far: number };

/** Отступы родителя при `relativeTo: edge`: от края фрейма. */
export const NO_EDGES: Edges = { near: 0, far: 0 };

function stretch(near: number, far: number, size: number, edges: Edges): Placed {
    const position = edges.near + near;
    return { position, length: Math.max(size - position - edges.far - far, MIN_SIZE), constraint: "STRETCH" };
}

/**
 * Положение по горизонтали в родителе шириной `size`: `length` — ширина слоя, `edges` — отступы родителя,
 * `offset` — число величины `Spacing`.
 */
export function placeHorizontal(
    pin: PinHorizontal,
    size: number,
    length: number,
    edges: Edges,
    offset: (token: Token) => number,
): Placed {
    if ("stretch" in pin) return stretch(offset(pin.stretch.start), offset(pin.stretch.end), size, edges);
    if ("start" in pin) return { position: edges.near + offset(pin.start.offset), length, constraint: "MIN" };
    if ("end" in pin)
        return { position: size - edges.far - offset(pin.end.offset) - length, length, constraint: "MAX" };
    return { position: (size - length) / 2 + offset(pin.center.offset), length, constraint: "CENTER" };
}

/** Положение по вертикали — как {@link placeHorizontal}, края `top` и `bottom`. */
export function placeVertical(
    pin: PinVertical,
    size: number,
    length: number,
    edges: Edges,
    offset: (token: Token) => number,
): Placed {
    if ("stretch" in pin) return stretch(offset(pin.stretch.top), offset(pin.stretch.bottom), size, edges);
    if ("top" in pin) return { position: edges.near + offset(pin.top.offset), length, constraint: "MIN" };
    if ("bottom" in pin) {
        return { position: size - edges.far - offset(pin.bottom.offset) - length, length, constraint: "MAX" };
    }
    return { position: (size - length) / 2 + offset(pin.center.offset), length, constraint: "CENTER" };
}
```
- [x] 3. Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`, среди пройденных `✔ stretch — отступы больше размера: длина не меньше наименьшей`
- [x] 4. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `format:check`, `lint` — как в задаче 1
- [x] 5. Коммит — тест и код вместе

### Задача 3: Показанное состояние оформления
- Создать: `figma-plugin/src/render/core/shown.ts` — показанное и активное состояние
- Создать: `figma-plugin/src/render/core/shown.test.ts` — варианты оформления и состояния

- [x] 1. Тест: `figma-plugin/src/render/core/shown.test.ts`
```ts
import assert from "node:assert/strict";
import { test } from "node:test";
import type { Control, Plain } from "./model.ts";
import { activeState, shownPlain } from "./shown.ts";

const DEFAULT: Plain = { clip: false };
const PRESSED: Plain = { clip: false, overlay: { solid: "overlayPressed" } };
const DISABLED: Plain = { clip: true };
const FOCUSED: Plain = { clip: false, stroke: { width: "m", color: "primary" } };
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
```
- [x] 2. Минимальный код: `figma-plugin/src/render/core/shown.ts`
```ts
// Показанное состояние оформления (docs/project/figma/render.md, «Общие правила», п. 2; «Pressable», п. 1).
import type { Appearance, Plain } from "./model.ts";

/** Активное состояние статичной модели. */
export type Active = "default" | "pressed" | "focused" | "disabled";

const ACTIVE: ReadonlySet<string> = new Set(["default", "pressed", "focused", "disabled"]);

/** Значение оси `state` — активное состояние. */
export function isActive(value: string): value is Active {
    return ACTIVE.has(value);
}

/**
 * Активное состояние: значение оси `state` у корня варианта пресета или variant Figma-компонента, иначе по `enabled`;
 * нажатие и фокус в статичной модели не рисуются.
 */
export function activeState(enabled?: boolean, rootState?: string): Active {
    if (rootState !== undefined && isActive(rootState)) return rootState;
    return enabled === false ? "disabled" : "default";
}

/**
 * Оформление показанного состояния: `plain` — как есть, `selectable` — `default` по `selected`, `control` и
 * `focusable` — активное состояние; состояния, которого у варианта нет, — `default`.
 */
export function shownPlain(appearance: Appearance, selected: boolean, active: Active): Plain {
    if ("plain" in appearance) return appearance.plain;
    if ("selectable" in appearance) {
        return (selected ? appearance.selectable.selected : appearance.selectable.unselected).default;
    }
    if ("control" in appearance) return appearance.control[active === "focused" ? "default" : active];
    return appearance.focusable[active === "pressed" ? "default" : active];
}
```
- [x] 3. Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] 4. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `format:check`, `lint`
- [x] 5. Коммит — тест и код вместе

### Задача 4: Foundation-сущности в Figma
Тест: не применим — код с Figma API проверяется в Figma (TS-TEST-2); проверка — в приёмке PR 3.
- Создать: `figma-plugin/src/render/foundation/tokens.ts` — переменные, стили, символы файла
- Создать: `figma-plugin/src/render/foundation/scale.ts` — величина шкалы
- Создать: `figma-plugin/src/render/foundation/color.ts` — заливка ролью, перепривязка заливок
- Создать: `figma-plugin/src/render/foundation/elevation.ts` — тень

- [x] 1. Код: `figma-plugin/src/render/foundation/tokens.ts`
```ts
// Переменные, стили и символы foundation в файле (docs/project/figma/mapping.md, «Foundation-сущности»).
import type { Bundle, Id } from "../../bundle.ts";
import { COLOR, ELEVATION, ICON, TYPOGRAPHY, ref } from "../../ids.ts";
import type { Token } from "./token.ts";

/** Канал сообщений отрисовки: текст без пути, путь добавляет обход. */
export type Warn = (message: string) => void;

type Tagged = { getSharedPluginData(namespace: string, key: string): string };

/** Объекты по идентификатору плагина (docs/project/figma/update.md, «Идентификация объектов»); без него — пропускаются. */
export function byRef<T extends Tagged>(items: readonly T[]): Map<Id, T> {
    return new Map(items.filter((item) => ref(item) !== "").map((item) => [ref(item), item]));
}

/** Текст ошибки для сообщения. */
export function errorText(error: unknown): string {
    return error instanceof Error ? error.message : String(error);
}

/** Найденное в файле: переменные, стили и компоненты символов по идентификатору. */
export type Found = {
    bundle: Bundle;
    variables: Map<Id, Variable>;
    textStyles: Map<Id, TextStyle>;
    effectStyles: Map<Id, EffectStyle>;
    icons: Map<Id, ComponentNode>;
};

/** Величины foundation, построенные плагином, на один прогон. */
export class Tokens {
    private readonly found: Found;

    protected constructor(found: Found) {
        this.found = found;
    }

    /** Переменные, стили и символы файла; если foundation не построен — ошибка. */
    protected static async read(bundle: Bundle): Promise<Found> {
        const variables = byRef(await figma.variables.getLocalVariablesAsync());
        if (![...variables.keys()].some((id) => id.startsWith(`${COLOR}#`))) {
            throw new Error("В файле нет переменных foundation: сначала постройте foundation");
        }
        await figma.loadAllPagesAsync();
        const iconPage = figma.root.children.find((page) => ref(page) === ICON);
        return {
            bundle,
            variables,
            textStyles: byRef(await figma.getLocalTextStylesAsync()),
            effectStyles: byRef(await figma.getLocalEffectStylesAsync()),
            icons: byRef(iconPage?.findAllWithCriteria({ types: ["COMPONENT"] }) ?? []),
        };
    }

    /** Набор, из которого рисуется прогон. */
    get bundle(): Bundle {
        return this.found.bundle;
    }

    /** Переменная варианта: `<контракт>#<вариант>`. */
    variable(contract: Id, name: string): Variable | undefined {
        return this.found.variables.get(`${contract}#${name}`);
    }

    /** Текстовый стиль роли типографики. */
    textStyle(role: string): TextStyle | undefined {
        return this.found.textStyles.get(`${TYPOGRAPHY}#${role}`);
    }

    /** Стиль эффекта уровня тени. */
    effectStyle(level: string): EffectStyle | undefined {
        return this.found.effectStyles.get(`${ELEVATION}#${level}`);
    }

    /** Компонент символа `icon/<имя>`. */
    icon(name: string): ComponentNode | undefined {
        return this.found.icons.get(`${ICON}#${name}`);
    }

    /** Число величины: вариант шкалы — из первого режима темы, `custom` — его значение; нет величины — ошибка. */
    number(contract: Id, token: Token): number {
        if (typeof token !== "string") return token.custom.value;
        const value = this.found.bundle.values[contract].modes[0].values[token];
        if (typeof value !== "number") throw new TypeError(`нет величины ${contract}#${token}`);
        return value;
    }
}

/** Величины и канал сообщений: всё, что нужно применению foundation-сущности к слою. */
export type Env = { readonly tokens: Tokens; readonly warn: Warn };
```

`figma-plugin/src/render/foundation/scale.ts`:
```ts
// Величины шкал `Spacing`, `Size`, `CornerRadius`, `BorderWidth` в Figma: число и привязка к переменной
// (docs/project/figma/render.md, «Общие правила», п. 3).
import type { Id } from "../../bundle.ts";
import { CORNER_RADIUS } from "../../ids.ts";
import type { Token } from "./token.ts";
import type { Env } from "./tokens.ts";

/** Поля слоя, которые принимают величину шкалы. */
export type ScaleField =
    | "width"
    | "height"
    | "itemSpacing"
    | "counterAxisSpacing"
    | "paddingLeft"
    | "paddingRight"
    | "paddingTop"
    | "paddingBottom"
    | "topLeftRadius"
    | "topRightRadius"
    | "bottomLeftRadius"
    | "bottomRightRadius"
    | "minWidth"
    | "maxWidth"
    | "minHeight"
    | "maxHeight"
    | "strokeWeight";

/** Все поля шкал: их привязки снимаются при сбросе корня. */
export const SCALE_FIELDS: readonly ScaleField[] = [
    "width",
    "height",
    "itemSpacing",
    "counterAxisSpacing",
    "paddingLeft",
    "paddingRight",
    "paddingTop",
    "paddingBottom",
    "topLeftRadius",
    "topRightRadius",
    "bottomLeftRadius",
    "bottomRightRadius",
    "minWidth",
    "maxWidth",
    "minHeight",
    "maxHeight",
    "strokeWeight",
];

/** Слой, который принимает величины шкал. */
export type Scaled = FrameNode | ComponentNode | InstanceNode | RectangleNode;

/**
 * Число величины в поле слоя и привязка поля к переменной варианта; `custom` — число без привязки, переменной нет —
 * число без привязки и сообщение.
 */
export function assignScale(env: Env, node: Scaled, field: ScaleField, contract: Id, token: Token): void {
    const value = env.tokens.number(contract, token);
    if (field === "width") node.resize(value, node.height);
    else if (field === "height") node.resize(node.width, value);
    else Reflect.set(node, field, value);
    if (typeof token !== "string") return;
    const variable = env.tokens.variable(contract, token);
    if (variable) node.setBoundVariable(field, variable);
    else env.warn(`нет переменной ${contract.slice(contract.lastIndexOf("/") + 1)}#${token}`);
}

/** Скругление всех четырёх углов величиной `CornerRadius`. */
export function assignRadius(env: Env, node: Scaled, token: Token): void {
    for (const field of ["topLeftRadius", "topRightRadius", "bottomLeftRadius", "bottomRightRadius"] as const) {
        assignScale(env, node, field, CORNER_RADIUS, token);
    }
}
```

`figma-plugin/src/render/foundation/color.ts`:
```ts
// Цвет `ColorRole` в Figma: заливка с переменной роли (docs/project/figma/render.md, «Общие правила», п. 3).
import { COLOR, rgba } from "../../ids.ts";
import type { Color } from "./token.ts";
import type { Env } from "./tokens.ts";

/** Заливка цветом: роль — переменная роли, `custom` — цвет режима `light` без привязки. */
export function paint(env: Env, color: Color): SolidPaint {
    if (typeof color !== "string") {
        const { r, g, b, a } = rgba(color.custom.light);
        return { type: "SOLID", color: { r, g, b }, opacity: a };
    }
    const fallback: SolidPaint = { type: "SOLID", color: { r: 0.5, g: 0.5, b: 0.5 } };
    const variable = env.tokens.variable(COLOR, color);
    if (variable) return figma.variables.setBoundVariableForPaint(fallback, "color", variable);
    env.warn(`нет переменной color/${color}`);
    return fallback;
}

/** Слой, чьи заливки перепривязываются: не экземпляр и не фигура внутри булевой операции. */
function isRebound(node: SceneNode): boolean {
    return node.type !== "INSTANCE" && node.parent?.type !== "BOOLEAN_OPERATION";
}

/** Заливки слоя: у текста — по фрагментам. */
function fillsOf(node: SceneNode): readonly (readonly Paint[])[] {
    if (node.type === "TEXT") return node.getStyledTextSegments(["fills"]).map((segment) => segment.fills);
    if ("fills" in node && typeof node.fills !== "symbol") return [node.fills];
    return [];
}

function boundColor(item: Paint): string | undefined {
    return item.type === "SOLID" ? item.boundVariables?.color?.id : undefined;
}

/** Заливки со значением переменной для слоя `node`; без переменных цвета — `undefined`. */
function resolved(paints: readonly Paint[], node: SceneNode, variables: Map<string, Variable>): Paint[] | undefined {
    let changed = false;
    const result = paints.map((item): Paint => {
        const id = boundColor(item);
        const variable = id === undefined ? undefined : variables.get(id);
        if (variable === undefined) return item;
        const { value } = variable.resolveForConsumer(node);
        if (typeof value !== "object" || !("r" in value)) return item;
        changed = true;
        const solid: SolidPaint = {
            type: "SOLID",
            color: { r: value.r, g: value.g, b: value.b },
            opacity: "a" in value ? value.a : 1,
        };
        return figma.variables.setBoundVariableForPaint(solid, "color", variable);
    });
    return changed ? result : undefined;
}

function rebind(node: SceneNode, variables: Map<string, Variable>): void {
    if (node.type === "TEXT") {
        for (const segment of node.getStyledTextSegments(["fills"])) {
            const paints = resolved(segment.fills, node, variables);
            if (paints) node.setRangeFills(segment.start, segment.end, paints);
        }
        return;
    }
    if (!("fills" in node) || typeof node.fills === "symbol") return;
    const paints = resolved(node.fills, node, variables);
    if (paints) node.fills = paints;
}

/**
 * Заливки с переменными цвета получают значение переменной для своего слоя и привязываются заново: Figma Desktop не
 * пересчитывает значение у текстов и фигур, привязанных через API внутри фрейма с явным режимом коллекции, и рисует
 * заглушку (docs/project/figma/render.md, «Общие правила», п. 3).
 */
export async function resolvePaints(root: SceneNode): Promise<void> {
    const nodes = ("findAll" in root ? [root, ...root.findAll()] : [root]).filter((node) => isRebound(node));
    const ids = new Set<string>();
    for (const node of nodes) {
        for (const paints of fillsOf(node)) {
            for (const item of paints) {
                const id = boundColor(item);
                if (id !== undefined) ids.add(id);
            }
        }
    }
    const found = await Promise.all([...ids].map((id) => figma.variables.getVariableByIdAsync(id)));
    const variables = new Map<string, Variable>();
    for (const variable of found) if (variable) variables.set(variable.id, variable);
    for (const node of nodes) rebind(node, variables);
}
```

`figma-plugin/src/render/foundation/elevation.ts`:
```ts
// Тень `Elevation` в Figma: стиль эффекта уровня или тень `custom` (docs/project/figma/render.md, «Общие правила», п. 3).
import { COLOR, rgba } from "../../ids.ts";
import type { Shadow } from "./token.ts";
import type { Env } from "./tokens.ts";

/** Цвет тени `custom` с ролью — переменная роли; переменной нет — чёрный и сообщение. */
function roleColor(env: Env, effect: DropShadowEffect, role: string): Effect {
    const variable = env.tokens.variable(COLOR, role);
    if (variable) return figma.variables.setBoundVariableForEffect(effect, "color", variable);
    env.warn(`нет переменной color/${role}`);
    return effect;
}

/** Тень слоя: уровень — стиль эффекта `elevation/<уровень>`, `custom` — Drop shadow по параметрам. */
export async function applyShadow(env: Env, node: BlendMixin, shadow: Shadow): Promise<void> {
    if (typeof shadow === "string") {
        const style = env.tokens.effectStyle(shadow);
        if (style) await node.setEffectStyleIdAsync(style.id);
        else env.warn(`нет стиля elevation/${shadow}`);
        return;
    }
    const { value } = shadow.custom;
    const effect: DropShadowEffect = {
        type: "DROP_SHADOW",
        visible: true,
        blendMode: "NORMAL",
        showShadowBehindNode: false,
        color: typeof value.color === "string" ? { r: 0, g: 0, b: 0, a: 1 } : rgba(value.color.custom.light),
        offset: { x: value.offsetX, y: value.offsetY },
        radius: value.blur,
        spread: value.spread ?? 0,
    };
    node.effects = [typeof value.color === "string" ? roleColor(env, effect, value.color) : effect];
}
```
- [x] 2. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `npm --prefix figma-plugin test` (`ℹ fail 0`), `format:check`, `lint`
- [x] 3. Коммит

### Задача 5: Поля базовой модели на корне
Тест: не применим — код с Figma API (TS-TEST-2); расчёты вынесены в задачи 1–3, проверка в Figma — приёмка PR 3.
- Создать: `figma-plugin/src/render/core/layout.ts` — размеры, `min`/`max`, `pinned`, сжатие пустого
- Создать: `figma-plugin/src/render/core/padding.ts` — отступы полями Auto Layout
- Создать: `figma-plugin/src/render/core/appearance.ts` — оформление и слой наложения
- Создать: `figma-plugin/src/render/core/base.ts` — сброс корня и поля базовой модели

- [x] 1. Код: `figma-plugin/src/render/core/layout.ts`
```ts
// Размеры и положение корня по `layout` (docs/project/figma/render.md, «Базовая модель»).
import { SIZE, SPACING } from "../../ids.ts";
import { assignScale } from "../foundation/scale.ts";
import type { Token } from "../foundation/token.ts";
import { errorText, type Env } from "../foundation/tokens.ts";
import type { Dimension, Layout, Pinned } from "./model.ts";
import { MIN_SIZE, NO_EDGES, placeHorizontal, placeVertical } from "./pinned.ts";

/** Корень компонента: фрейм тела, Figma-компонент или экземпляр. */
export type Box = FrameNode | ComponentNode | InstanceNode;

/** Отложенный шаг: выполняется после обхода, когда размеры готовы. */
export type Defer = (step: () => void) => void;

/** Применению полей базовой модели нужны величины, канал сообщений и отложенные шаги. */
export type LayoutEnv = Env & { readonly defer: Defer };

/** Родитель с Auto Layout: дети в потоке. */
export function isAuto(parent: BaseNode | null): boolean {
    return parent !== null && "layoutMode" in parent && parent.layoutMode !== "NONE";
}

type Axis = { sizing: "layoutSizingHorizontal" | "layoutSizingVertical"; size: "width" | "height"; name: string };

const HORIZONTAL: Axis = { sizing: "layoutSizingHorizontal", size: "width", name: "Width" };
const VERTICAL: Axis = { sizing: "layoutSizingVertical", size: "height", name: "Height" };

function applyBound(env: Env, frame: Box, axis: Axis, bound: "min" | "max", token: Token): void {
    const field = axis === HORIZONTAL ? (`${bound}Width` as const) : (`${bound}Height` as const);
    try {
        assignScale(env, frame, field, SIZE, token);
    } catch (error) {
        env.warn(`${field} не задан: ${errorText(error)}`);
    }
}

/** Размер по оси: `hug` — HUG, `fill` в потоке Auto Layout — FILL, `fixed` — FIXED с величиной `Size`; `min`, `max`. */
function applyDimension(env: Env, frame: Box, axis: Axis, dimension: Dimension, parentAuto: boolean, flow: boolean) {
    const { sizing } = dimension;
    if (typeof sizing === "object") {
        if (frame.layoutMode !== "NONE" || parentAuto) frame[axis.sizing] = "FIXED";
        assignScale(env, frame, axis.size, SIZE, sizing.fixed);
    } else if (sizing === "hug") {
        if (frame.layoutMode !== "NONE") frame[axis.sizing] = "HUG";
    } else if (parentAuto && flow) {
        frame[axis.sizing] = "FILL";
    }
    if (dimension.min !== undefined) applyBound(env, frame, axis, "min", dimension.min);
    if (dimension.max !== undefined) applyBound(env, frame, axis, "max", dimension.max);
}

/** Координаты и констрейнты закреплённого слоя; отступы родителя — из полей Auto Layout при `relativeTo: content`. */
function pin(env: Env, frame: Box, pinned: Pinned): void {
    // Экземпляр, удалённый после сбоя (нарисован телом), не размещается.
    if (frame.removed) return;
    const { parent } = frame;
    if (parent === null || !("paddingLeft" in parent)) return;
    const content = pinned.relativeTo === "content";
    const offset = (token: Token) => env.tokens.number(SPACING, token);
    const horizontal = content ? { near: parent.paddingLeft, far: parent.paddingRight } : NO_EDGES;
    const vertical = content ? { near: parent.paddingTop, far: parent.paddingBottom } : NO_EDGES;
    const h = placeHorizontal(pinned.horizontal, parent.width, frame.width, horizontal, offset);
    const v = placeVertical(pinned.vertical, parent.height, frame.height, vertical, offset);
    if (h.constraint === "STRETCH" || v.constraint === "STRETCH") frame.resize(h.length, v.length);
    frame.x = h.position;
    frame.y = v.position;
    frame.constraints = { horizontal: h.constraint, vertical: v.constraint };
}

/**
 * Размеры, `min`, `max` и положение корня; координаты `pinned` — отложенным шагом: им нужен готовый размер родителя.
 * `parentAuto` — родитель с Auto Layout.
 */
export function applyLayout(env: LayoutEnv, frame: Box, layout: Layout, parentAuto: boolean): void {
    const flow = layout.position === "flow";
    applyDimension(env, frame, HORIZONTAL, layout.width, parentAuto, flow);
    applyDimension(env, frame, VERTICAL, layout.height, parentAuto, flow);
    if (parentAuto) frame.layoutPositioning = flow ? "AUTO" : "ABSOLUTE";
    if (typeof layout.position === "object") {
        const { pinned } = layout.position;
        env.defer(() => {
            pin(env, frame, pinned);
        });
    }
}

/**
 * Пустой фрейм с Auto Layout в Figma не сжимается по содержимому: при `hug` его размер по оси — сумма отступов, как на
 * платформах (docs/project/figma/render.md, «Базовая модель», п. 4).
 */
export function collapseEmpty(frame: Box, layout: Layout): void {
    const flowing = frame.children.some((n) => !("layoutPositioning" in n) || n.layoutPositioning === "AUTO");
    if (frame.layoutMode === "NONE" || flowing) return;
    const width =
        layout.width.sizing === "hug" ? Math.max(frame.paddingLeft + frame.paddingRight, MIN_SIZE) : frame.width;
    const height =
        layout.height.sizing === "hug" ? Math.max(frame.paddingTop + frame.paddingBottom, MIN_SIZE) : frame.height;
    if (width === frame.width && height === frame.height) return;
    const horizontal = frame.layoutSizingHorizontal;
    const vertical = frame.layoutSizingVertical;
    frame.resize(width, height);
    // Изменение размера фиксирует оба измерения: растянутое возвращается к FILL.
    if (horizontal === "FILL") frame.layoutSizingHorizontal = "FILL";
    if (vertical === "FILL") frame.layoutSizingVertical = "FILL";
}
```

`figma-plugin/src/render/core/padding.ts`:
```ts
// Отступы корня — поля Auto Layout с привязкой к `Spacing` (docs/project/figma/render.md, «Базовая модель»;
// contracts/core/padding/README.md).
import { SPACING } from "../../ids.ts";
import { assignScale } from "../foundation/scale.ts";
import type { Env } from "../foundation/tokens.ts";
import type { Box } from "./layout.ts";
import type { Padding } from "./model.ts";
import { paddingSides } from "./sides.ts";

/** Отступы корня: `start` — `paddingLeft`, `end` — `paddingRight`. */
export function applyPadding(env: Env, frame: Box, padding: Padding): void {
    const sides = paddingSides(padding);
    assignScale(env, frame, "paddingLeft", SPACING, sides.start);
    assignScale(env, frame, "paddingRight", SPACING, sides.end);
    assignScale(env, frame, "paddingTop", SPACING, sides.top);
    assignScale(env, frame, "paddingBottom", SPACING, sides.bottom);
}
```

`figma-plugin/src/render/core/appearance.ts`:
```ts
// Оформление показанного состояния и слой наложения (docs/project/figma/render.md, «Базовая модель»).
import { BORDER_WIDTH } from "../../ids.ts";
import { paint } from "../foundation/color.ts";
import { applyShadow } from "../foundation/elevation.ts";
import { assignRadius, assignScale } from "../foundation/scale.ts";
import type { Env } from "../foundation/tokens.ts";
import type { Box, LayoutEnv } from "./layout.ts";
import type { Plain } from "./model.ts";
import { MIN_SIZE } from "./pinned.ts";

/** Фон, тень, скругление, обводка inside и обрезка корня. */
export async function applyAppearance(env: Env, frame: Box, plain: Plain): Promise<void> {
    if (plain.background) frame.fills = [paint(env, plain.background.solid)];
    if (plain.shadow !== undefined) await applyShadow(env, frame, plain.shadow);
    if (plain.cornerRadius !== undefined) assignRadius(env, frame, plain.cornerRadius);
    if (plain.stroke) {
        frame.strokes = [paint(env, plain.stroke.color)];
        frame.strokeAlign = "INSIDE";
        assignScale(env, frame, "strokeWeight", BORDER_WIDTH, plain.stroke.width);
    }
    frame.clipsContent = plain.clip;
}

/**
 * Слой наложения — верхний слой корня: `ABSOLUTE`, растянут по корню, скругление корня, заливка ролью
 * (docs/project/figma/render.md, «Базовая модель», п. 3). Слой и его место даёт обход; размер — отложенным шагом.
 */
export function styleOverlay(env: LayoutEnv, frame: Box, layer: RectangleNode, plain: Plain): void {
    if (plain.overlay === undefined) return;
    layer.name = "overlay";
    if (frame.layoutMode !== "NONE") layer.layoutPositioning = "ABSOLUTE";
    layer.fills = [paint(env, plain.overlay.solid)];
    if (plain.cornerRadius !== undefined) assignRadius(env, layer, plain.cornerRadius);
    env.defer(() => {
        if (layer.removed) return;
        layer.x = 0;
        layer.y = 0;
        layer.resize(Math.max(frame.width, MIN_SIZE), Math.max(frame.height, MIN_SIZE));
        layer.constraints = { horizontal: "STRETCH", vertical: "STRETCH" };
    });
}
```

`figma-plugin/src/render/core/base.ts`:
```ts
// Корень по базовой модели: сброс прежних значений и поля модели
// (docs/project/figma/render.md, «Базовая модель», «Общие правила», п. 7).
import { SCALE_FIELDS } from "../foundation/scale.ts";
import { applyAppearance } from "./appearance.ts";
import { applyLayout, type Box, type LayoutEnv } from "./layout.ts";
import type { Base, Plain } from "./model.ts";
import { applyPadding } from "./padding.ts";

/** Сбрасывает оформление, привязки и ограничения размера корня: значения задаёт модель, в экземпляре — поверх образца. */
export async function resetRoot(frame: Box): Promise<void> {
    for (const field of SCALE_FIELDS) {
        // oxlint-disable-next-line typescript/no-deprecated -- `null` снимает привязку, typings относят его к устаревшей перегрузке с id
        if (frame.boundVariables?.[field] !== undefined) frame.setBoundVariable(field, null);
    }
    await frame.setEffectStyleIdAsync("");
    frame.fills = [];
    frame.strokes = [];
    frame.effects = [];
    frame.cornerRadius = 0;
    frame.clipsContent = false;
    if (frame.layoutMode !== "NONE") {
        frame.minWidth = null;
        frame.maxWidth = null;
        frame.minHeight = null;
        frame.maxHeight = null;
    }
}

/** Поля базовой модели на корне: размеры и положение, отступы, оформление показанного состояния `plain`. */
export async function applyBase(env: LayoutEnv, frame: Box, model: Base, plain: Plain, parentAuto: boolean) {
    applyLayout(env, frame, model.layout, parentAuto);
    applyPadding(env, frame, model.padding);
    await applyAppearance(env, frame, plain);
}
```
- [x] 2. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `test`, `format:check`, `lint`
- [x] 3. Коммит

### Приёмка
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `foundation/` не импортирует `core/` и `drawing/`, `core/` не импортирует `drawing/` (`grep -rn "drawing/" figma-plugin/src/render/core figma-plugin/src/render/foundation` — пусто)
- [x] Крайние случаи обработаны: `stretch` с отступами больше размера, незнакомое значение оси `state`, `custom` в `sides`
- [x] Документация: `docs/project/README.md` — `test` в «Запусти» и «Командах» (задача 1)

## PR 2: обход дерева рисует Text
**Объём:** `figma-plugin/src/render/foundation/{typography,icon}.ts`, `figma-plugin/src/render/drawing/` (12), `figma-plugin/src/render/components/` (3), `figma-plugin/src/render/index.ts`; ≈ 18 файлов. Страницы по-прежнему импортируют `"./render"`, и он разрешается в `render.ts`: файл лежит рядом с папкой и находится первым. Новая отрисовка собирается и проверяется, в Figma её проверяет PR 3. Модели с индикаторами до PR 3 рисуются без индикаторов.

### Задача 6: Выбор variant
- Создать: `figma-plugin/src/render/drawing/variants.ts` — совпадение значений, сообщение, ось `state`
- Создать: `figma-plugin/src/render/drawing/variants.test.ts`

- [x] 1. Тест: `figma-plugin/src/render/drawing/variants.test.ts`
```ts
import assert from "node:assert/strict";
import { test } from "node:test";
import { describe, matches, withDefaultState } from "./variants.ts";

test("variant подходит, когда совпали все значения модели", () => {
    assert.equal(matches({ content: "text", state: "default" }, { content: "text" }), true);
});

test("variant не подходит при другом значении", () => {
    assert.equal(matches({ content: "image", state: "default" }, { content: "text" }), false);
});

test("variant без свойства модели не подходит", () => {
    assert.equal(matches({ content: "text" }, { content: "text", state: "default" }), false);
});

test("без значений подходит любой variant", () => {
    assert.equal(matches({ content: "text" }, {}), true);
});

test("значения для сообщения — через запятую", () => {
    assert.equal(describe({ filled: "true", state: "disabled" }), "filled=true, state=disabled");
});

test("ось state без значения — default", () => {
    assert.deepEqual(withDefaultState({ filled: "true" }, true), { filled: "true", state: "default" });
});

test("заданное состояние сохраняется", () => {
    assert.deepEqual(withDefaultState({ state: "disabled" }, true), { state: "disabled" });
});

test("без оси state значения не меняются", () => {
    assert.deepEqual(withDefaultState({ source: "remote" }, false), { source: "remote" });
});
```
- [x] 2. Минимальный код: `figma-plugin/src/render/drawing/variants.ts`
```ts
// Выбор variant Figma-компонента по значениям модели (docs/project/figma/render.md, «Общие правила», п. 2).

/** Значения variant-свойств: имя свойства — значение. */
export type Values = Readonly<Record<string, string>>;

/** Variant подходит: каждое значение модели совпадает со значением его свойства. */
export function matches(properties: Values, values: Values): boolean {
    return Object.entries(values).every(([key, value]) => properties[key] === value);
}

/** Значения для сообщений: `content=text, state=default`. */
export function describe(values: Values): string {
    return Object.entries(values)
        .map(([key, value]) => `${key}=${value}`)
        .join(", ");
}

/** Состояния взаимодействия в статичном макете не показываются: у набора с осью `state` без значения — `default`. */
export function withDefaultState(values: Values, hasState: boolean): Values {
    return hasState && !("state" in values) ? { ...values, state: "default" } : values;
}
```
- [x] 3. Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] 4. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `format:check`, `lint`
- [x] 5. Коммит — тест и код вместе

### Задача 7: Форма Text
- Создать: `figma-plugin/src/render/components/textForm.ts` — типы содержимого `Text` и выбор формы
- Создать: `figma-plugin/src/render/components/textForm.test.ts`

- [x] 1. Тест: `figma-plugin/src/render/components/textForm.test.ts`
```ts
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
```
- [x] 2. Минимальный код: `figma-plugin/src/render/components/textForm.ts`
```ts
// Форма `Text` в Figma: текстовый слой или `text/icon` с символами по краям
// (docs/project/figma/render.md, «Текст с символами», п. 1).

/** Подчёркивание или зачёркивание (contracts/components/text/definitions/TextDecoration.json). */
export type Decoration = "underline" | "strikethrough";
/** Текстовый фрагмент (contracts/components/text/definitions/TextSpanText.json). */
export type SpanText = { value: string; typography?: string; color?: string; decoration?: Decoration };
/** Фрагмент-символ (contracts/components/text/definitions/TextSpanIcon.json). */
export type SpanIcon = { name: string; typography?: string; color?: string };
/** Фрагмент: текст или символ (contracts/components/text/definitions/TextSpan.json). */
export type TextSpan = { text: SpanText } | { icon: SpanIcon };
/** Содержимое `Text` (contracts/components/text/definitions/TextContent.json). */
export type TextContent = { plain: string } | { rich: { spans: TextSpan[] } };

/** Кусок текстового слоя: текст и стиль фрагмента; символ в середине — пробел без стиля. */
export type TextPart = { value: string; style?: SpanText };

/** Слои `Text`: `icon` — `text/icon`, символы по краям, куски текстового слоя и символы, заменённые пробелом. */
export type TextForm = {
    icon: boolean;
    leading?: SpanIcon;
    trailing?: SpanIcon;
    parts: TextPart[];
    replaced: SpanIcon[];
};

function iconOf(span: TextSpan | undefined): SpanIcon | undefined {
    return span !== undefined && "icon" in span ? span.icon : undefined;
}

/**
 * Форма по содержимому: символ первым и (или) последним — `text/icon`, крайние символы — слои символов; только символ —
 * `text/icon` с пустым текстом и символом до текста; без символов по краям — текстовый слой. Символ в середине — пробел.
 */
export function textForm(content: TextContent): TextForm {
    if ("plain" in content) return { icon: false, parts: [{ value: content.plain }], replaced: [] };
    const { spans } = content.rich;
    const leading = iconOf(spans[0]);
    const trailing = iconOf(spans.slice(1).pop());
    const middle = spans.slice(leading === undefined ? 0 : 1, trailing === undefined ? spans.length : -1);
    const parts: TextPart[] = [];
    const replaced: SpanIcon[] = [];
    for (const span of middle) {
        if ("icon" in span) {
            replaced.push(span.icon);
            parts.push({ value: " " });
        } else {
            parts.push({ value: span.text.value, style: span.text });
        }
    }
    return { icon: leading !== undefined || trailing !== undefined, leading, trailing, parts, replaced };
}
```
- [x] 3. Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`, среди пройденных `✔ только символ — text/icon с пустым текстом, символ до текста`
- [x] 4. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `format:check`, `lint`
- [x] 5. Коммит — тест и код вместе

### Задача 8: Типографика и символы в Figma
Тест: не применим — код с Figma API (TS-TEST-2).
- Создать: `figma-plugin/src/render/foundation/typography.ts`
- Создать: `figma-plugin/src/render/foundation/icon.ts`

- [x] 1. Код: `figma-plugin/src/render/foundation/typography.ts`
```ts
// Роль типографики в Figma: текстовый стиль `typography/<роль>` и кегль роли
// (docs/project/figma/mapping.md, «Foundation-сущности», п. 9).
import { TYPOGRAPHY } from "../../ids.ts";
import type { Env } from "./tokens.ts";

const DEFAULT_FONT: FontName = { family: "Inter", style: "Regular" };

/** Шрифты, загруженные за отрисовку: Figma меняет текст только с загруженными шрифтами. */
export class Fonts {
    private readonly loaded = new Set<string>();

    /** Загружает шрифт, если он ещё не загружен. */
    async load(font: FontName): Promise<void> {
        const key = `${font.family}/${font.style}`;
        if (this.loaded.has(key)) return;
        await figma.loadFontAsync(font);
        this.loaded.add(key);
    }

    /** Шрифт по умолчанию и шрифты всех фрагментов слоя: нужны до любой правки текста. */
    async loadText(node: TextNode): Promise<void> {
        const fonts = node.characters.length > 0 ? node.getRangeAllFontNames(0, node.characters.length) : [];
        await Promise.all([DEFAULT_FONT, ...fonts].map((font) => this.load(font)));
    }
}

/** Текст слоя со стилем роли на весь слой; стиля нет — сообщение. Шрифты слоя загружены ({@link Fonts.loadText}). */
export async function setText(env: Env, fonts: Fonts, node: TextNode, characters: string, role: string) {
    const style = env.tokens.textStyle(role);
    if (style) await fonts.load(style.fontName);
    node.characters = characters;
    if (style) await node.setTextStyleIdAsync(style.id);
    else env.warn(`нет стиля typography/${role}`);
}

/** Стиль роли на диапазон символов слоя; стиля нет — сообщение. */
export async function setRangeRole(env: Env, fonts: Fonts, node: TextNode, range: [number, number], role: string) {
    const style = env.tokens.textStyle(role);
    if (!style) {
        env.warn(`нет стиля typography/${role}`);
        return;
    }
    await fonts.load(style.fontName);
    await node.setRangeTextStyleIdAsync(range[0], range[1], style.id);
}

/**
 * Размер символа — кегль роли: ширина и высота экземпляра привязаны к переменной `typography/<роль>/fontSize`
 * (docs/project/figma/render.md, «Текст с символами», п. 2).
 */
export function bindIconSize(env: Env, instance: InstanceNode, role: string): void {
    const size = env.tokens.textStyle(role)?.fontSize ?? instance.height;
    instance.resize(size, size);
    const variable = env.tokens.variable(TYPOGRAPHY, `${role}/fontSize`);
    if (!variable) {
        env.warn(`нет переменной typography/${role}/fontSize`);
        return;
    }
    instance.setBoundVariable("width", variable);
    instance.setBoundVariable("height", variable);
}
```

`figma-plugin/src/render/foundation/icon.ts`:
```ts
// Символ `Icon` в Figma: экземпляр компонента `icon/<имя>` с заливкой вектора ролью
// (docs/project/figma/mapping.md, «Foundation-сущности», п. 12; «Правила отображения», п. 12).
import { paint } from "./color.ts";
import type { Color } from "./token.ts";
import type { Env } from "./tokens.ts";

/** Компонент символа; нет — сообщение. */
export function iconComponent(env: Env, name: string): ComponentNode | undefined {
    const component = env.tokens.icon(name);
    if (!component) env.warn(`нет символа icon/${name}`);
    return component;
}

/** Экземпляр показывает символ `component` в собственном размере, заливка вектора — цвет `color`. */
export async function setIcon(env: Env, instance: InstanceNode, component: ComponentNode, color: Color): Promise<void> {
    const main = await instance.getMainComponentAsync();
    if (main?.id !== component.id) instance.swapComponent(component);
    instance.resize(component.width, component.height);
    const vector = instance.findOne((n) => n.name === "vector");
    if (vector && "fills" in vector) vector.fills = [paint(env, color)];
}
```
- [x] 2. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `test`, `format:check`, `lint`
- [x] 3. Коммит

### Задача 9: Интерфейс отрисовщика и состояние отрисовки
Тест: не применим — код с Figma API (TS-TEST-2); проверка в Figma — приёмка PR 3. Задачи 9–12 — обход дерева в порядке зависимостей: каждая собирается сама.
- Создать: `figma-plugin/src/render/drawing/component.ts` — интерфейс отрисовщика и контекст
- Создать: `figma-plugin/src/render/drawing/library.ts` — Figma-компоненты библиотеки на прогон
- Создать: `figma-plugin/src/render/drawing/run.ts` — состояние одной отрисовки, очередь отложенных шагов

- [x] 1. Код: `figma-plugin/src/render/drawing/component.ts`
```ts
// Интерфейс отрисовщика компонента и контекст, который ему даёт обход (docs/project/architecture/figma-plugin.md).
import type { Id } from "../../bundle.ts";
import type { Box, LayoutEnv } from "../core/layout.ts";
import type { Base } from "../core/model.ts";
import type { Active } from "../core/shown.ts";
import type { Fonts } from "../foundation/typography.ts";
import type { LibraryTokens } from "./library.ts";

/** Дочерние слои по месту в модели (`slot`, docs/project/figma/update.md, «Места слоёв»). */
export type Kept = Map<string, SceneNode>;

/** Figma-компонент библиотеки и значения его variant-свойств; `label` — имя в сообщениях, без него — имя контракта. */
export type Target = { id: Id; values: Record<string, string>; label?: string };

/** Отказ от экземпляра: модель требует того, чего в Figma-компоненте нет; без `reason` — тело без сообщения. */
export type Refusal = { reason?: string };

/** Что отрисовщик получает от обхода; `tokens`, `warn`, `defer` — те же, что нужны `core/`. */
export type RenderContext = LayoutEnv & {
    readonly tokens: LibraryTokens;
    readonly fonts: Fonts;
    /** Тело Figma-компонента библиотеки: картинки по адресу не загружаются (docs/project/figma/mapping.md, п. 12). */
    readonly library: boolean;
    /** Корень — экземпляр: слои уже на месте, состав и порядок не меняются, лишние скрываются. */
    readonly instance: boolean;
    /** Путь узла в модели для сообщений. */
    readonly at: string;
    /** Рисует вложенную запись компонента в `parent`; место — `slot`, путь для сообщений — `path`. */
    draw(entry: unknown, parent: Box, kept: Kept, path: string, slot: string): Promise<Box | undefined>;
    /** Слой с местом `slot`: прежний того же вида или новый. */
    take<T extends SceneNode>(kept: Kept, slot: string, type: T["type"], create: () => T): T;
    /** Добавляет слой в корень; в экземпляре и внутри него — не трогает: слои уже на месте. */
    attach(root: Box, node: SceneNode, first?: boolean): void;
    /** Вложенные компоненты внутри `step` рисуются экземплярами. */
    withInstances<T>(step: () => Promise<T>): Promise<T>;
    /** Активное состояние модели (docs/project/figma/render.md, «Pressable», п. 1). */
    active(model: Base): Active;
};

/** Отрисовщик компонента — строка реестра `render/index.ts`. */
export type ComponentRenderer = {
    /** Имя компонента — ключ записи модели. */
    readonly name: string;
    /** Всегда тело: Figma-компонента у компонента нет (docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»). */
    readonly frame?: boolean;
    /** Раскладка корня тела до полей базовой модели; без неё — строка с содержимым по центру. */
    setup?(frame: FrameNode | ComponentNode, model: Base): void;
    /** Figma-компонент и значения variant для модели; без неё — Figma-компонент контракта без variant. */
    variant?(model: Base, contract: Id): Target;
    /** Причина рисовать телом вместо экземпляра; `undefined` — экземпляр. */
    refuseInstance?(model: Base, ctx: RenderContext): Refusal | undefined;
    /** Содержимое корня — общее для тела и экземпляра. Исключение оставляет тело недорисованным с сообщением. */
    content(root: Box, model: Base, kept: Kept, ctx: RenderContext): Promise<void>;
};
```

`figma-plugin/src/render/drawing/library.ts`:
```ts
// Figma-компоненты библиотеки на прогон: страницы `Components` и `Presets`
// (docs/project/figma/update.md, «Идентификация объектов»; docs/project/figma/presets.md, «Сборка плагином»).
import type { Bundle, Id } from "../../bundle.ts";
import { ref } from "../../ids.ts";
import { byRef, type Found, Tokens } from "../foundation/tokens.ts";

/** Метки `role` страниц с Figma-компонентами библиотеки. */
const LIBRARY_PAGES: ReadonlySet<string> = new Set(["components", "presets"]);

/** Figma-компонент или Component Set библиотеки. */
export type LibraryNode = ComponentNode | ComponentSetNode;

/** Величины foundation и Figma-компоненты библиотеки, построенные плагином, на один прогон. */
export class LibraryTokens extends Tokens {
    /** Figma-компоненты, о которых уже сообщили за прогон, что их нет. */
    readonly missing = new Set<Id>();
    private readonly components: Map<Id, LibraryNode>;

    private constructor(found: Found, components: Map<Id, LibraryNode>) {
        super(found);
        this.components = components;
    }

    /** Величины и Figma-компоненты из файла; если foundation не построен — ошибка. */
    static async load(bundle: Bundle): Promise<LibraryTokens> {
        const found = await super.read(bundle);
        // Пресеты — тоже Figma-компоненты библиотеки: вложенные пресеты и значения swap (docs/project/figma/presets.md).
        const pages = figma.root.children.filter((page) => LIBRARY_PAGES.has(ref(page, "role")));
        const nodes = pages
            .flatMap((page) => page.children)
            .filter((n): n is LibraryNode => n.type === "COMPONENT" || n.type === "COMPONENT_SET");
        return new LibraryTokens(found, byRef(nodes));
    }

    /** Figma-компонент по идентификатору; удалённый вручную не учитывается. */
    library(id: Id): LibraryNode | undefined {
        const node = this.components.get(id);
        return node !== undefined && !node.removed ? node : undefined;
    }

    /** Figma-компонент, построенный в этом прогоне: следующие компоненты и пресеты рисуют его экземплярами. */
    register(id: Id, node: LibraryNode): void {
        this.components.set(id, node);
    }

    /** Идентификатор публичного контракта компонента по имени. */
    component(name: string): Id | undefined {
        const { contracts } = this.bundle;
        return Object.keys(contracts).find((id) => id.startsWith("components/") && contracts[id].name === name);
    }
}
```

`figma-plugin/src/render/drawing/run.ts`:
```ts
// Состояние одной отрисовки: настройки, реестр, отложенные шаги, сообщения.
import type { Id } from "../../bundle.ts";
import type { Report } from "../../report.ts";
import type { LayoutEnv } from "../core/layout.ts";
import type { Base } from "../core/model.ts";
import { activeState, type Active } from "../core/shown.ts";
import { errorText } from "../foundation/tokens.ts";
import { Fonts } from "../foundation/typography.ts";
import type { ComponentRenderer, Kept } from "./component.ts";
import type { LibraryTokens } from "./library.ts";

/** Место узла в обходе: родитель, прежние слои родителя, путь для сообщений и место в модели. */
export type Spot = {
    readonly parent: BaseNode & ChildrenMixin;
    readonly kept: Kept;
    readonly path: string;
    readonly slot: string;
};

/** Узел компонента из реестра: отрисовщик, модель, контракт и место. */
export type Drawn = {
    readonly renderer: ComponentRenderer;
    readonly model: Base;
    readonly contract: Id;
    /** Место слоя: `id` модели или место в родителе. */
    readonly key: string;
    /** Прежний слой с тем же местом. */
    readonly old: SceneNode | undefined;
    /** Путь узла для сообщений: путь родителя и имя компонента. */
    readonly at: string;
    readonly spot: Spot;
};

/** Настройки отрисовки со страницы (`Renderer`). */
export type Settings = { readonly label: string; readonly library: boolean; readonly instances: boolean };

/** Одна отрисовка модели: создаётся на каждый вызов `Renderer`. */
export class Run {
    readonly tokens: LibraryTokens;
    readonly fonts = new Fonts();
    readonly registry: ReadonlyMap<string, ComponentRenderer>;
    readonly library: boolean;
    private instancesOn: boolean;
    private readonly report: Report;
    private readonly label: string;
    private readonly placements: { at: string; step: () => void }[] = [];
    private root: { model: Base; state: string } | undefined;

    constructor(registry: readonly ComponentRenderer[], tokens: LibraryTokens, report: Report, settings: Settings) {
        this.registry = new Map(registry.map((renderer) => [renderer.name, renderer]));
        this.tokens = tokens;
        this.report = report;
        this.label = settings.label;
        this.library = settings.library;
        this.instancesOn = settings.instances;
    }

    /** Вложенные компоненты рисуются экземплярами. */
    get instances(): boolean {
        return this.instancesOn;
    }

    /** Сообщение в отчёт: `<страница> › <путь>: <текст>`. */
    warn(at: string, message: string): void {
        this.report.warn(`${this.label} › ${at}: ${message}`);
    }

    /** Окружение `core/` для узла с путём `at`; отложенный шаг помнит путь для сообщения о сбое. */
    env(at: string): LayoutEnv {
        return {
            tokens: this.tokens,
            warn: (message) => {
                this.warn(at, message);
            },
            defer: (step) => {
                this.placements.push({ at, step });
            },
        };
    }

    /** Корень варианта пресета с осью `state` (docs/project/figma/presets.md, «Ось `state`»): модель и значение оси. */
    setRoot(model: Base, state: string): void {
        this.root = { model, state };
    }

    /** Активное состояние: ось `state` у корня варианта, иначе по `enabled`. */
    active(model: Base): Active {
        return activeState(model.enabled, this.root?.model === model ? this.root.state : undefined);
    }

    /** Вложенные компоненты внутри `step` рисуются экземплярами; после — как было. */
    async withInstances<T>(step: () => Promise<T>): Promise<T> {
        const saved = this.instancesOn;
        this.instancesOn = true;
        try {
            return await step();
        } finally {
            this.instancesOn = saved;
        }
    }

    /** Выполняет отложенные шаги в порядке добавления; сбой шага — сообщение, остальные шаги выполняются. */
    place(): void {
        for (const { at, step } of this.placements) {
            try {
                step();
            } catch (error) {
                this.warn(at, `не размещён: ${errorText(error)}`);
            }
        }
    }
}
```
- [x] 2. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `test`, `format:check`, `lint`
- [x] 3. Коммит

### Задача 10: Слои по месту и тело
Тест: не применим — код с Figma API (TS-TEST-2); проверка в Figma — приёмка PR 3.
- Создать: `figma-plugin/src/render/drawing/layers.ts` — слои по месту: поиск, сброс, добавление, метки
- Создать: `figma-plugin/src/render/drawing/root.ts` — наложение и лишние слои корня
- Создать: `figma-plugin/src/render/drawing/body.ts` — тело компонента

- [x] 1. Код: `figma-plugin/src/render/drawing/layers.ts`
```ts
// Слои по месту в модели: поиск, сброс, добавление, имя и метки (docs/project/figma/update.md, «Места слоёв»).
import type { Id } from "../../bundle.ts";
import { mark, ref } from "../../ids.ts";
import { resetRoot } from "../core/base.ts";
import type { Box } from "../core/layout.ts";
import type { Kept } from "./component.ts";

/** Имя слоя модели: `<Компонент> · <id>`, без `id` — `<Компонент>` (docs/project/figma/render.md, «Базовая модель»). */
export function layerName(name: string, id: string | undefined): string {
    return id === undefined || id === "" ? name : `${name} · ${id}`;
}

/** Метки корня: контракт (`ref`), `id` модели и место (`slot`). */
export function markPlace(node: SceneNode, contract: Id, id: string | undefined, slot: string): void {
    mark(node, contract);
    mark(node, id ?? "", "id");
    mark(node, slot, "slot");
}

/** Забирает прежний слой места из найденных: оставшиеся после отрисовки — лишние. */
export function claim(kept: Kept, slot: string): SceneNode | undefined {
    const old = kept.get(slot);
    kept.delete(slot);
    return old;
}

/** Дочерние слои с местом без сброса: у экземпляра слои не удаляются. */
export function keptOf(node: ChildrenMixin): Kept {
    return new Map(node.children.filter((n) => ref(n, "slot") !== "").map((n) => [ref(n, "slot"), n]));
}

function isType<T extends SceneNode>(node: SceneNode | undefined, type: T["type"]): node is T {
    return node?.type === type;
}

/** Слой с местом `slot`: прежний того же вида или новый; прежний другого вида удаляется. */
export function take<T extends SceneNode>(kept: Kept, slot: string, type: T["type"], create: () => T): T {
    const old = claim(kept, slot);
    const node = isType<T>(old, type) ? old : create();
    if (old !== undefined && old !== node) old.remove();
    mark(node, slot, "slot");
    node.visible = true;
    return node;
}

/** Внутри экземпляра: менять состав и порядок его слоёв Figma не даёт. */
function insideInstance(node: BaseNode): boolean {
    for (let at: BaseNode | null = node; at !== null && at.type !== "PAGE"; at = at.parent) {
        if (at.type === "INSTANCE") return true;
    }
    return false;
}

/** Добавляет слой в корень последним, `first` — первым; в экземпляре и внутри него слои уже на месте. */
export function attach(root: Box, node: SceneNode, first = false): void {
    if (insideInstance(root)) return;
    if (first) root.insertChild(0, node);
    else root.appendChild(node);
}

/**
 * Кладёт корень последним ребёнком родителя. Figma-компонент, уже лежащий в родителе, не перекладывается: порядок
 * variant в Component Set не важен, а каждое перекладывание пересчитывает свойства всего набора.
 */
export function place(parent: BaseNode & ChildrenMixin, node: SceneNode): void {
    if (node.type === "COMPONENT" && node.parent === parent) return;
    parent.appendChild(node);
}

/** Сбрасывает фрейм тела: слои с местом возвращает, без места и повторы удаляет, Auto Layout снимает. */
export async function resetBody(frame: FrameNode | ComponentNode): Promise<Kept> {
    const kept: Kept = new Map();
    // Копия: удаление меняет список детей.
    for (const child of frame.children.slice()) {
        const slot = ref(child, "slot");
        if (slot !== "" && !kept.has(slot)) kept.set(slot, child);
        else child.remove();
    }
    await resetRoot(frame);
    frame.layoutMode = "NONE";
    return kept;
}

/** Удаляет оставшиеся слои: их нет в модели. */
export function removeLeftovers(kept: Kept): void {
    for (const leftover of kept.values()) leftover.remove();
}
```

`figma-plugin/src/render/drawing/root.ts`:
```ts
// Завершение корня после содержимого: слой наложения и слои, которых нет в модели
// (docs/project/figma/render.md, «Базовая модель», п. 3; «Общие правила», п. 7).
import { mark } from "../../ids.ts";
import { styleOverlay } from "../core/appearance.ts";
import type { Box } from "../core/layout.ts";
import type { Plain } from "../core/model.ts";
import type { Kept, RenderContext } from "./component.ts";
import { attach, take } from "./layers.ts";

/**
 * Наложение — верхний слой корня поверх детей, метка `role` = `overlay`. Слои, которых нет в модели, у тела удаляются,
 * у экземпляра скрываются: менять состав экземпляра Figma не даёт.
 */
export function finishRoot(root: Box, plain: Plain, kept: Kept, ctx: RenderContext): void {
    if (plain.overlay !== undefined) {
        const layer = take(kept, "overlay", "RECTANGLE", () => figma.createRectangle());
        attach(root, layer);
        mark(layer, "overlay", "role");
        styleOverlay(ctx, root, layer, plain);
    }
    for (const leftover of kept.values()) {
        if (ctx.instance) leftover.visible = false;
        else leftover.remove();
    }
}
```

`figma-plugin/src/render/drawing/body.ts`:
```ts
// Тело компонента: фрейм с полями базовой модели и содержимым (docs/project/figma/render.md, «Общие правила», п. 1).
import { ref } from "../../ids.ts";
import { applyBase } from "../core/base.ts";
import { collapseEmpty, isAuto } from "../core/layout.ts";
import { shownPlain } from "../core/shown.ts";
import { errorText } from "../foundation/tokens.ts";
import type { RenderContext } from "./component.ts";
import { layerName, markPlace, place, resetBody } from "./layers.ts";
import { finishRoot } from "./root.ts";
import type { Drawn } from "./run.ts";

/**
 * Фрейм тела: Figma-компонент — корень своего образца (docs/project/figma/figma-json.md, «Образцы»), в том числе
 * `text/icon` с другим `ref`; прежний фрейм того же контракта; иначе новый.
 */
function bodyFrame(node: Drawn): FrameNode | ComponentNode {
    const { old } = node;
    if (old?.type === "COMPONENT") return old;
    if (old?.type === "FRAME" && ref(old) === node.contract) return old;
    if (old !== undefined && !old.removed) old.remove();
    return figma.createFrame();
}

/** Раскладка корня по умолчанию: строка, содержимое по центру. */
function defaultSetup(frame: FrameNode | ComponentNode): void {
    frame.layoutMode = "HORIZONTAL";
    frame.primaryAxisAlignItems = "CENTER";
    frame.counterAxisAlignItems = "CENTER";
}

/**
 * Рисует тело: фрейм на месте, метки, раскладка, поля базовой модели, содержимое, наложение, лишние слои, сжатие
 * пустого. Исключение в полях базовой модели или содержимом оставляет фрейм недорисованным с меткой места и
 * сообщением: соседи рисуются дальше.
 */
export async function drawBody(node: Drawn, ctx: RenderContext): Promise<FrameNode | ComponentNode> {
    const frame = bodyFrame(node);
    const kept = await resetBody(frame);
    place(node.spot.parent, frame);
    if (frame.type === "FRAME") frame.name = layerName(node.renderer.name, node.model.id);
    markPlace(frame, node.contract, node.model.id, node.key);
    if (node.renderer.setup) node.renderer.setup(frame, node.model);
    else defaultSetup(frame);
    const plain = shownPlain(node.model.appearance, node.model.selected === true, ctx.active(node.model));
    try {
        await applyBase(ctx, frame, node.model, plain, isAuto(node.spot.parent));
        await node.renderer.content(frame, node.model, kept, ctx);
    } catch (error) {
        ctx.warn(`не отрисован до конца: ${errorText(error)}`);
        return frame;
    }
    finishRoot(frame, plain, kept, ctx);
    collapseEmpty(frame, node.model.layout);
    return frame;
}
```
- [x] 2. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `test`, `format:check`, `lint`
- [x] 3. Коммит

### Задача 11: Экземпляр и вложенный пресет
Тест: не применим — код с Figma API (TS-TEST-2); выбор variant протестирован в задаче 6, проверка в Figma — приёмка PR 3.
- Создать: `figma-plugin/src/render/drawing/instance.ts` — экземпляр Figma-компонента
- Создать: `figma-plugin/src/render/drawing/preset.ts` — вложенный пресет

- [x] 1. Код: `figma-plugin/src/render/drawing/instance.ts`
```ts
// Экземпляр Figma-компонента библиотеки (docs/project/figma/render.md, «Общие правила», п. 1, 4, 7;
// docs/project/figma/update.md, «Правила», п. 8).
import { ref } from "../../ids.ts";
import { applyBase, resetRoot } from "../core/base.ts";
import { collapseEmpty, isAuto } from "../core/layout.ts";
import type { Plain } from "../core/model.ts";
import { shownPlain } from "../core/shown.ts";
import { errorText } from "../foundation/tokens.ts";
import type { RenderContext, Target } from "./component.ts";
import { keptOf, layerName, markPlace } from "./layers.ts";
import type { LibraryNode } from "./library.ts";
import { finishRoot } from "./root.ts";
import type { Drawn } from "./run.ts";
import { describe, matches, type Values, withDefaultState } from "./variants.ts";

/** Variant набора с этими значениями; у Figma-компонента без набора — он сам. */
export function mainOf(library: LibraryNode, values: Values): ComponentNode | undefined {
    if (library.type === "COMPONENT") return library;
    return library.children.find(
        (n): n is ComponentNode =>
            // oxlint-disable-next-line typescript/no-deprecated -- у variant в Component Set свойство не устарело, только у экземпляра
            n.type === "COMPONENT" && matches(n.variantProperties ?? {}, values),
    );
}

/** Прежний экземпляр, переключённый на `main`, если нужен другой variant (`swapComponent`), или новый. */
export async function instanceOf(main: ComponentNode, old: SceneNode | undefined): Promise<InstanceNode> {
    if (old?.type !== "INSTANCE") return main.createInstance();
    const current = await old.getMainComponentAsync();
    if (current?.id !== main.id) old.swapComponent(main);
    return old;
}

/**
 * Instance swap- и boolean-свойства задаются явно: значение слоя, совпавшее со значением компонента, иначе не
 * закрепляется и после правки образца следует за компонентом. Text-свойство не задаётся: оно сбрасывает стили
 * диапазонов (docs/project/figma/update.md, «Правила», п. 8).
 */
async function fixProperties(node: InstanceNode): Promise<void> {
    const values: Record<string, string | boolean> = {};
    const swaps = node.children.filter(
        (layer): layer is InstanceNode =>
            layer.type === "INSTANCE" && layer.componentPropertyReferences?.mainComponent !== undefined,
    );
    const mains = await Promise.all(swaps.map((layer) => layer.getMainComponentAsync()));
    for (const [index, layer] of swaps.entries()) {
        const key = layer.componentPropertyReferences?.mainComponent;
        const main = mains[index];
        if (key !== undefined && main) values[key] = main.id;
    }
    for (const layer of node.children) {
        const key = layer.componentPropertyReferences?.visible;
        if (key !== undefined) values[key] = layer.visible;
    }
    if (Object.keys(values).length > 0) node.setProperties(values);
}

/** Об отсутствующем Figma-компоненте — один раз за прогон (docs/project/figma/render.md, «Общие правила», п. 1). */
function reportMissing(target: Target, ctx: RenderContext): void {
    if (ctx.tokens.missing.has(target.id)) return;
    ctx.tokens.missing.add(target.id);
    const name = target.label ?? target.id.slice(target.id.lastIndexOf("/") + 1);
    ctx.warn(`нет Figma-компонента ${name} на странице Components, все такие элементы нарисованы телом`);
}

/** Чего нет в Figma-компоненте: variant с этими значениями или слоя наложения; всё есть — `undefined`. */
function refusal(main: ComponentNode | undefined, plain: Plain, values: Values): string | undefined {
    if (main === undefined) return `нет variant ${describe(values)}`;
    if (plain.overlay === undefined || main.children.some((n) => ref(n, "slot") === "overlay")) return undefined;
    return "наложение — нет слоя в компоненте";
}

/** Слои экземпляра по модели: метки, поля базовой модели поверх образца, содержимое, лишние скрыты, свойства явно. */
async function fill(instance: InstanceNode, node: Drawn, plain: Plain, ctx: RenderContext): Promise<void> {
    node.spot.parent.appendChild(instance);
    instance.name = layerName(node.renderer.name, node.model.id);
    markPlace(instance, node.contract, node.model.id, node.key);
    await resetRoot(instance);
    await applyBase(ctx, instance, node.model, plain, isAuto(node.spot.parent));
    const kept = keptOf(instance);
    await node.renderer.content(instance, node.model, kept, ctx);
    finishRoot(instance, plain, kept, ctx);
    await fixProperties(instance);
    collapseEmpty(instance, node.model.layout);
    if (node.old !== undefined && node.old !== instance && !node.old.removed) node.old.remove();
}

/**
 * Экземпляр по модели; `undefined` — рисуется тело: Figma-компонента или variant нет, в компоненте нет слоя
 * наложения или экземпляр не построился. О причине — сообщение.
 */
export async function drawInstance(node: Drawn, ctx: RenderContext): Promise<InstanceNode | undefined> {
    const target = node.renderer.variant?.(node.model, node.contract) ?? { id: node.contract, values: {} };
    const library = ctx.tokens.library(target.id);
    if (library === undefined) {
        reportMissing(target, ctx);
        return undefined;
    }
    const states = library.type === "COMPONENT_SET" && "state" in library.componentPropertyDefinitions;
    const values = withDefaultState(target.values, states);
    const main = mainOf(library, values);
    const plain = shownPlain(node.model.appearance, node.model.selected === true, ctx.active(node.model));
    const reason = refusal(main, plain, values);
    if (main === undefined || reason !== undefined) {
        ctx.warn(`${reason}, нарисовано телом (docs/project/figma/render.md, «Общие правила»)`);
        return undefined;
    }
    const instance = await instanceOf(main, node.old);
    try {
        await fill(instance, node, plain, ctx);
        return instance;
    } catch (error) {
        instance.remove();
        ctx.warn(`экземпляр не построен, нарисовано телом: ${errorText(error)}`);
        return undefined;
    }
}
```

`figma-plugin/src/render/drawing/preset.ts`:
```ts
// Вложенный пресет — экземпляр варианта Component Set пресета
// (docs/project/figma/presets.md, «Описание пресета», «Вложенный пресет»).
import type { Id } from "../../bundle.ts";
import { applyLayout, isAuto } from "../core/layout.ts";
import { isRecord, type Layout } from "../core/model.ts";
import { instanceOf, mainOf } from "./instance.ts";
import { claim, layerName, markPlace } from "./layers.ts";
import type { Run, Spot } from "./run.ts";
import { describe } from "./variants.ts";

/** Узел вложенного пресета: идентификатор пресета, значения осей, `id` и размеры в родителе. */
type PresetNode = { ref: Id; axes: Record<string, string>; id?: string; layout?: Layout };

function isPresetNode(value: unknown): value is PresetNode {
    return isRecord(value) && typeof value.ref === "string" && isRecord(value.axes);
}

/** Экземпляр варианта по `axes`, размеры в родителе — по `layout` узла; пресета или варианта нет — сообщение. */
export async function drawPreset(data: unknown, spot: Spot, run: Run, at: string): Promise<InstanceNode | undefined> {
    if (!isPresetNode(data)) {
        run.warn(at, "узел пресета не по формату, не отрисован");
        return undefined;
    }
    const key = data.id ?? spot.slot;
    const old = claim(spot.kept, key);
    const name = data.ref.slice(data.ref.lastIndexOf("/") + 1);
    const library = run.tokens.library(data.ref);
    const main = library === undefined ? undefined : mainOf(library, data.axes);
    if (main === undefined) {
        const reason =
            library === undefined
                ? `нет пресета ${name} на странице Presets`
                : `нет варианта ${describe(data.axes)} пресета ${name}`;
        run.warn(at, `${reason}, не отрисован`);
        return undefined;
    }
    const node = await instanceOf(main, old);
    spot.parent.appendChild(node);
    node.name = layerName(name, data.id);
    markPlace(node, data.ref, data.id, key);
    if (data.layout !== undefined) applyLayout(run.env(at), node, data.layout, isAuto(spot.parent));
    if (old !== undefined && old !== node && !old.removed) old.remove();
    return node;
}
```
- [x] 2. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `test`, `format:check`, `lint`
- [x] 3. Коммит

### Задача 12: Узел обхода и вход отрисовки
Тест: не применим — код с Figma API (TS-TEST-2); проверка в Figma — приёмка PR 3.
- Создать: `figma-plugin/src/render/drawing/node.ts` — узел обхода
- Создать: `figma-plugin/src/render/drawing/renderer.ts` — отрисовка модели со страницы

- [x] 1. Код: `figma-plugin/src/render/drawing/node.ts`
```ts
// Обход дерева модели: узел — пресет или компонент реестра, экземпляр или тело
// (docs/project/figma/render.md, «Общие правила»).
import type { Box } from "../core/layout.ts";
import { firstEntry, isBase } from "../core/model.ts";
import { drawBody } from "./body.ts";
import type { RenderContext } from "./component.ts";
import { drawInstance } from "./instance.ts";
import { attach, claim, take } from "./layers.ts";
import { drawPreset } from "./preset.ts";
import type { Drawn, Run, Spot } from "./run.ts";

/** Контекст отрисовщика для узла с путём `at`; `instance` — корень узла рисуется экземпляром. */
function context(run: Run, at: string, instance: boolean): RenderContext {
    return {
        ...run.env(at),
        tokens: run.tokens,
        fonts: run.fonts,
        library: run.library,
        instance,
        at,
        draw: (entry, parent, kept, path, slot) => drawNode(entry, { parent, kept, path, slot }, run),
        take,
        attach,
        withInstances: (step) => run.withInstances(step),
        active: (model) => run.active(model),
    };
}

/** Экземпляр нужен: вложенные рисуются экземплярами, у компонента есть Figma-компонент, корень — не сам компонент. */
function wantsInstance(node: Drawn, run: Run): boolean {
    return run.instances && node.renderer.frame !== true && node.old?.type !== "COMPONENT";
}

/** Компонент реестра: экземпляр, если можно (иначе причина — в отчёт), или тело. */
async function drawComponent(node: Drawn, run: Run): Promise<Box> {
    const ctx = context(run, node.at, false);
    if (wantsInstance(node, run)) {
        const refusal = node.renderer.refuseInstance?.(node.model, ctx);
        if (refusal === undefined) {
            const instance = await drawInstance(node, context(run, node.at, true));
            if (instance) return instance;
        } else if (refusal.reason !== undefined) {
            ctx.warn(`${refusal.reason}, нарисовано телом (docs/project/figma/render.md, «Общие правила»)`);
        }
    }
    return drawBody(node, ctx);
}

/** Узел компонента реестра с прежним слоем места `id ?? slot`; компонента нет в реестре — сообщение. */
function registered(name: string, data: unknown, at: string, spot: Spot, run: Run): Drawn | undefined {
    const renderer = run.registry.get(name);
    const contract = run.tokens.component(name);
    if (renderer === undefined || contract === undefined || !isBase(data)) {
        run.warn(at, "компонент не поддерживается и не отрисован");
        return undefined;
    }
    const key = data.id ?? spot.slot;
    return { renderer, model: data, contract, key, old: claim(spot.kept, key), at, spot };
}

/**
 * Рисует запись модели последним ребёнком `spot.parent`. Слой с местом `id ?? slot` из `spot.kept` обновляется на месте
 * (docs/project/figma/update.md, «Места слоёв»). Компонента нет в реестре — сообщение, узел не рисуется.
 */
export async function drawNode(entry: unknown, spot: Spot, run: Run): Promise<Box | undefined> {
    const pair = firstEntry(entry);
    if (pair === undefined) {
        run.warn(spot.path, "запись модели не по формату, не отрисована");
        return undefined;
    }
    const [name, data] = pair;
    const at = spot.path === "" ? name : `${spot.path}/${name}`;
    if (name === "preset") return drawPreset(data, spot, run, at);
    const node = registered(name, data, at, spot, run);
    if (node === undefined) return undefined;
    const drawn = await drawComponent(node, run);
    return drawn;
}
```

`figma-plugin/src/render/drawing/renderer.ts`:
```ts
// Отрисовка одной модели со страницы плагина (docs/project/figma/render.md).
import type { Report } from "../../report.ts";
import type { Box } from "../core/layout.ts";
import { firstEntry, isBase } from "../core/model.ts";
import { resolvePaints } from "../foundation/color.ts";
import type { ComponentRenderer, Kept } from "./component.ts";
import type { LibraryTokens } from "./library.ts";
import { drawNode } from "./node.ts";
import { Run } from "./run.ts";

/**
 * Отрисовка одной модели. Слои строятся сразу; координаты `pinned` и слой наложения требуют готовых размеров и
 * выполняются после обхода. Каждый слой помечен местом в модели: повторная отрисовка обновляет его, а не пересоздаёт —
 * правки в экземплярах Figma-компонентов привязаны к слоям (docs/project/figma/update.md, «Места слоёв»).
 */
export class Renderer {
    private readonly run: Run;

    /**
     * `registry` — отрисовщики компонентов; `label` — начало сообщений.
     * `library` — тело Figma-компонента библиотеки: картинки по адресу не загружаются
     *   (docs/project/figma/mapping.md, «Правила отображения»); у пресета загружаются
     *   (docs/project/figma/presets.md, «Правила пресета»).
     * `instances` — вложенные компоненты рисуются экземплярами; у образца библиотеки — нет, у пресета — да
     *   (docs/project/figma/presets.md, «Правила пресета», «Тело читаемо»). Корень, который рисуется в сам
     *   Figma-компонент, всегда тело.
     */
    constructor(
        registry: readonly ComponentRenderer[],
        tokens: LibraryTokens,
        report: Report,
        label: string,
        library = false,
        instances = !library,
    ) {
        this.run = new Run(registry, tokens, report, { label, library, instances });
    }

    /**
     * Рисует модель последним ребёнком `parent`. Корень из `reuse` с местом `slot` (или `id` модели) обновляется на
     * месте; у образца библиотеки это сам Figma-компонент. `state` — значение оси `state` варианта пресета или variant:
     * корень рисуется в этом состоянии (docs/project/figma/render.md, «Pressable»).
     */
    async draw(
        entry: unknown,
        parent: BaseNode & ChildrenMixin,
        reuse: Kept,
        slot = "root",
        state?: string,
    ): Promise<Box | undefined> {
        const root = firstEntry(entry)?.[1];
        if (state !== undefined && isBase(root)) this.run.setRoot(root, state);
        const node = await drawNode(entry, { parent, kept: reuse, path: "", slot }, this.run);
        this.run.place();
        if (node) await resolvePaints(node);
        return node;
    }
}
```
- [x] 2. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `test`, `format:check`, `lint`
- [x] 3. Коммит

### Задача 13: Отрисовщик Text и реестр
Тест: не применим — код с Figma API (TS-TEST-2); форма Text протестирована в задаче 7, проверка в Figma — приёмка PR 3.
- Создать: `figma-plugin/src/render/components/text.ts`
- Создать: `figma-plugin/src/render/index.ts`

- [x] 1. Код: `figma-plugin/src/render/components/text.ts`
```ts
// Отрисовка `Text` (docs/project/figma/render.md, «Текст с символами»; docs/project/figma/mapping.md,
// «Правила отображения», п. 11).
import type { Id } from "../../bundle.ts";
import type { Box } from "../core/layout.ts";
import { isRecord, type Base } from "../core/model.ts";
import { paint } from "../foundation/color.ts";
import { iconComponent, setIcon } from "../foundation/icon.ts";
import { bindIconSize, setRangeRole, setText } from "../foundation/typography.ts";
import type { ComponentRenderer, Kept, RenderContext, Target } from "../drawing/component.ts";
import {
    textForm,
    type Decoration,
    type SpanIcon,
    type TextContent,
    type TextForm,
    type TextPart,
} from "./textForm.ts";

/** Модель `Text` (contracts/components/text/Text.json). */
type TextModel = Base & {
    content: TextContent;
    typography: string;
    color: { solid: string };
    decoration?: Decoration;
    alignment: "start" | "center" | "end";
    maxLines: { count: number } | "unlimited";
    truncation?: "start" | "middle" | "end";
};

const DECORATION: Record<Decoration, TextDecoration> = { underline: "UNDERLINE", strikethrough: "STRIKETHROUGH" };
const ALIGNMENT: Record<TextModel["alignment"], "LEFT" | "CENTER" | "RIGHT"> = {
    start: "LEFT",
    center: "CENTER",
    end: "RIGHT",
};

/** Модель с полями `Text`: модель проверена `tools/validate.py` и дополнена `defaults.ts`. */
function isTextModel(model: Base): model is TextModel {
    return isRecord(model.content) && typeof model.typography === "string" && isRecord(model.color);
}

function textModel(model: Base): TextModel {
    if (!isTextModel(model)) throw new TypeError("модель Text без content, typography или color");
    return model;
}

/** Стили фрагментов — диапазоны текстового слоя: роль, цвет, линия (docs/project/figma/mapping.md, п. 11). */
async function styleRanges(node: TextNode, parts: readonly TextPart[], ctx: RenderContext): Promise<void> {
    let start = 0;
    for (const part of parts) {
        const end = start + part.value.length;
        const { style } = part;
        if (style !== undefined && end > start) {
            if (style.typography !== undefined) {
                // oxlint-disable-next-line no-await-in-loop -- правки одного текстового слоя идут по порядку диапазонов
                await setRangeRole(ctx, ctx.fonts, node, [start, end], style.typography);
            }
            if (style.color !== undefined) node.setRangeFills(start, end, [paint(ctx, style.color)]);
            if (style.decoration !== undefined) node.setRangeTextDecoration(start, end, DECORATION[style.decoration]);
        }
        start = end;
    }
}

/**
 * Ширина текстового слоя: у корня `hug` без `min` и `max` — HUG с автошириной; иначе FILL с автовысотой: корень
 * обнимает текст в пределах `minWidth` и `maxWidth` (docs/project/figma/render.md, «Базовая модель», п. 5).
 */
function sizeText(node: TextNode, model: TextModel, root: Box): void {
    if (model.layout.width.sizing === "hug" && root.minWidth === null && root.maxWidth === null) {
        node.textAutoResize = "WIDTH_AND_HEIGHT";
        node.layoutSizingHorizontal = "HUG";
    } else {
        node.textAutoResize = "HEIGHT";
        node.layoutSizingHorizontal = "FILL";
    }
}

/** Обрезка — после `textAutoResize`: его смена её сбрасывает. Figma умеет только многоточие в конце. */
function truncate(node: TextNode, model: TextModel, ctx: RenderContext): void {
    if (typeof model.maxLines !== "object") return;
    node.textTruncation = "ENDING";
    node.maxLines = model.maxLines.count;
    if (model.truncation !== undefined && model.truncation !== "end") {
        ctx.warn(`обрезка «${model.truncation}» показана многоточием в конце: Figma поддерживает только его`);
    }
}

/** Текстовый слой `text`: текст кусков, стиль роли, цвет, стили фрагментов, линия и выравнивание. */
async function drawText(root: Box, model: TextModel, form: TextForm, kept: Kept, ctx: RenderContext) {
    const node = ctx.take(kept, "text", "TEXT", () => figma.createText());
    // Прежний слой: шрифты всех фрагментов нужны до замены текста, обрезка и перенос сбрасываются.
    await ctx.fonts.loadText(node);
    node.textTruncation = "DISABLED";
    node.maxLines = null;
    // В экземпляре Figma не даёт переопределить maxWidth, даже сбросом: сбрасывается, только если задан.
    if (node.maxWidth !== null) node.maxWidth = null;
    node.textDecoration = "NONE";
    await setText(ctx, ctx.fonts, node, form.parts.map((part) => part.value).join(""), model.typography);
    node.fills = [paint(ctx, model.color.solid)];
    ctx.attach(root, node);
    node.name = "text";
    await styleRanges(node, form.parts, ctx);
    if (model.decoration !== undefined) node.textDecoration = DECORATION[model.decoration];
    node.textAlignHorizontal = ALIGNMENT[model.alignment];
    sizeText(node, model, root);
    truncate(node, model, ctx);
}

/** Символ по краю: экземпляр `icon/<имя>` размером в кегль роли фрагмента или `Text` (п. 2). */
async function drawIcon(root: Box, span: SpanIcon, slot: string, model: TextModel, kept: Kept, ctx: RenderContext) {
    const component = iconComponent(ctx, span.name);
    if (component === undefined) return;
    const instance = ctx.take(kept, slot, "INSTANCE", () => component.createInstance());
    await setIcon(ctx, instance, component, span.color ?? model.color.solid);
    ctx.attach(root, instance, slot === "leadingIcon");
    bindIconSize(ctx, instance, span.typography ?? model.typography);
}

/** `Text`: тело — строка из символа до текста, текстового слоя и символа после; экземпляр — `Text` или `text/icon`. */
export const text: ComponentRenderer = {
    name: "Text",

    /** Строка, символы прижаты к первой строке текста (п. 3). */
    setup(frame) {
        frame.layoutMode = "HORIZONTAL";
        frame.primaryAxisAlignItems = "MIN";
        frame.counterAxisAlignItems = "MIN";
    },

    variant(model: Base, contract: Id): Target {
        if (isTextModel(model) && textForm(model.content).icon) {
            return { id: `${contract}#icon`, values: {}, label: "text/icon" };
        }
        return { id: contract, values: {} };
    },

    async content(root, base, kept, ctx) {
        const model = textModel(base);
        const form = textForm(model.content);
        for (const icon of form.replaced) {
            ctx.warn(
                `символ ${icon.name} в середине текста заменён пробелом (docs/project/figma/render.md, «Текст с символами»)`,
            );
        }
        await drawText(root, model, form, kept, ctx);
        if (form.leading) await drawIcon(root, form.leading, "leadingIcon", model, kept, ctx);
        if (form.trailing) await drawIcon(root, form.trailing, "trailingIcon", model, kept, ctx);
    },
};
```

`figma-plugin/src/render/index.ts`:
```ts
// Отрисовка модели слоями Figma (docs/project/figma/render.md): реестр отрисовщиков компонентов и вход для страниц.
import type { Report } from "../report.ts";
import { text } from "./components/text.ts";
import type { ComponentRenderer } from "./drawing/component.ts";
import { LibraryTokens } from "./drawing/library.ts";
import { Renderer as DrawingRenderer } from "./drawing/renderer.ts";

/** Отрисовщики компонентов: компонент без строки плагин не рисует и сообщает об этом. */
const REGISTRY: readonly ComponentRenderer[] = [text];

/** Компоненты, которые плагин умеет рисовать; остальные пропускаются с сообщением — и в модели, и на странице Components. */
export const RENDERED: readonly string[] = REGISTRY.map((renderer) => renderer.name);

/** Величины foundation и Figma-компоненты библиотеки на прогон. */
export { LibraryTokens as Tokens };

/** Отрисовка одной модели со страницы с реестром плагина; параметры — как у `drawing/renderer.ts`. */
export class Renderer extends DrawingRenderer {
    constructor(tokens: LibraryTokens, report: Report, label: string, library = false, instances = !library) {
        super(REGISTRY, tokens, report, label, library, instances);
    }
}
```
- [x] 2. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `test`, `format:check`, `lint`
- [x] 3. Коммит

### Приёмка
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `components/` импортирует из `drawing/` только типы (`grep -n "from \"../drawing" figma-plugin/src/render/components/*.ts` — только `import type`); `drawing/` не импортирует `components/`
- [x] Крайние случаи обработаны: запись не по формату, компонент вне реестра, нет Figma-компонента (сообщение раз за прогон), нет variant, нет слоя наложения, исключение в экземпляре (тело) и в теле (недорисован с сообщением)

## PR 3: страницы рисуют новой отрисовкой
**Объём:** `figma-plugin/src/render/drawing/{corners,corners.test,cutout,indicators,node}.ts`, `figma-plugin/.oxlintrc.json`, `figma-plugin/.oxfmtrc.json`, документы — 5 файлов; удаление `figma-plugin/src/render.ts`; ≈ 12 файлов.

### Задача 14: Геометрия индикаторов
- Создать: `figma-plugin/src/render/drawing/corners.ts`
- Создать: `figma-plugin/src/render/drawing/corners.test.ts`

- [x] 1. Тест: `figma-plugin/src/render/drawing/corners.test.ts`
```ts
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
    assert.equal(cornerField("bottomEnd"), "bottomRightRadius");
    assert.deepEqual(cornerConstraints("topEnd"), { horizontal: "MAX", vertical: "MIN" });
    assert.deepEqual(cornerConstraints("bottomStart"), { horizontal: "MIN", vertical: "MAX" });
});

test("вырез — индикатор, расширенный на gap, скругления + gap", () => {
    assert.deepEqual(cutAround({ x: 40, y: 0 }, { width: 8, height: 8 }, [4, 4, 4, 4], 2), {
        x: 34,
        y: -6,
        width: 12,
        height: 12,
        radii: [6, 6, 6, 6],
    });
});

test("область маски — все прямоугольники с запасом 1 от начала обёртки", () => {
    const boxes = [
        { x: 100, y: 50, width: 40, height: 20 },
        { x: 136, y: 46, width: 8, height: 8 },
    ];
    assert.deepEqual(maskArea(boxes, { x: 100, y: 50 }), { left: -1, top: -5, right: 45, bottom: 21 });
});
```
- [x] 2. Минимальный код: `figma-plugin/src/render/drawing/corners.ts`
```ts
// Геометрия индикаторов: точка угла носителя, вырез и область маски (docs/project/figma/render.md, «Слои индикаторов»).
import type { Anchor } from "../core/model.ts";

/** Размер слоя. */
export type Size = { width: number; height: number };
/** Точка в координатах обёртки. */
export type Point = { x: number; y: number };
/** Прямоугольник: левый верхний угол и размер. */
export type Rectangle = Point & Size;
/** Скругления углов по часовой стрелке от левого верхнего. */
export type Radii = [topLeft: number, topRight: number, bottomRight: number, bottomLeft: number];
/** Вырез под индикатором: прямоугольник и скругления. */
export type Cut = Rectangle & { radii: Radii };
/** Область маски: края по осям. */
export type Area = { left: number; top: number; right: number; bottom: number };

/** Угол у конца строки — правый: Figma рисует только слева направо. */
function isEnd(anchor: Anchor): boolean {
    return anchor === "topEnd" || anchor === "bottomEnd";
}

function isBottom(anchor: Anchor): boolean {
    return anchor === "bottomStart" || anchor === "bottomEnd";
}

/** Поле скругления угла носителя под индикатором. */
export function cornerField(
    anchor: Anchor,
): "topLeftRadius" | "topRightRadius" | "bottomLeftRadius" | "bottomRightRadius" {
    if (isBottom(anchor)) return isEnd(anchor) ? "bottomRightRadius" : "bottomLeftRadius";
    return isEnd(anchor) ? "topRightRadius" : "topLeftRadius";
}

/** Констрейнты фрейма-якоря и выреза: `end` — MAX, `start` — MIN, `top` — MIN, `bottom` — MAX. */
export function cornerConstraints(anchor: Anchor): { horizontal: "MIN" | "MAX"; vertical: "MIN" | "MAX" } {
    return { horizontal: isEnd(anchor) ? "MAX" : "MIN", vertical: isBottom(anchor) ? "MAX" : "MIN" };
}

/**
 * Точка угла носителя: вершина прямого угла или середина дуги скругления под 45°; скругление не больше половины
 * стороны носителя.
 */
export function cornerPoint(anchor: Anchor, carrier: Size, radius: number): Point {
    const inset = Math.min(radius, carrier.width / 2, carrier.height / 2) * (1 - Math.SQRT1_2);
    return {
        x: isEnd(anchor) ? carrier.width - inset : inset,
        y: isBottom(anchor) ? carrier.height - inset : inset,
    };
}

/** Вырез: индикатор с центром в `center`, расширенный на `gap` во все стороны, скругления увеличены на `gap`. */
export function cutAround(center: Point, indicator: Size, radii: Radii, gap: number): Cut {
    return {
        x: center.x - indicator.width / 2 - gap,
        y: center.y - indicator.height / 2 - gap,
        width: indicator.width + 2 * gap,
        height: indicator.height + 2 * gap,
        radii: [radii[0] + gap, radii[1] + gap, radii[2] + gap, radii[3] + gap],
    };
}

/** Область маски в координатах обёртки с началом `origin`: все прямоугольники с запасом 1 со всех сторон. */
export function maskArea(boxes: readonly Rectangle[], origin: Point): Area {
    return {
        left: Math.min(...boxes.map((b) => b.x)) - origin.x - 1,
        top: Math.min(...boxes.map((b) => b.y)) - origin.y - 1,
        right: Math.max(...boxes.map((b) => b.x + b.width)) - origin.x + 1,
        bottom: Math.max(...boxes.map((b) => b.y + b.height)) - origin.y + 1,
    };
}
```
- [x] 3. Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] 4. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `format:check`, `lint`
- [x] 5. Коммит — тест и код вместе

### Задача 15: Индикаторы в обходе
Тест: не применим — код с Figma API (TS-TEST-2); геометрия протестирована в задаче 14. Вырез в Figma проверяет #459 — в #454 содержимое индикаторов (Badge, Image) не в реестре.
- Создать: `figma-plugin/src/render/drawing/cutout.ts`
- Создать: `figma-plugin/src/render/drawing/indicators.ts`
- Изменить: `figma-plugin/src/render/drawing/node.ts` — импорт и конец `drawNode`

- [x] 1. Код: `figma-plugin/src/render/drawing/cutout.ts`
```ts
// Положение индикаторов у углов носителя и маска выреза (docs/project/figma/render.md, «Слои индикаторов»).
import { SPACING } from "../../ids.ts";
import type { Box } from "../core/layout.ts";
import type { Anchor, Indicator } from "../core/model.ts";
import { MIN_SIZE } from "../core/pinned.ts";
import { errorText, type Env } from "../foundation/tokens.ts";
import {
    type Area,
    type Cut,
    type Radii,
    cornerConstraints,
    cornerField,
    cornerPoint,
    cutAround,
    maskArea,
} from "./corners.ts";

/** Нарисованный индикатор: фрейм-якорь, корень содержимого и модель индикатора. */
export type Placed = { holder: FrameNode; node: Box; indicator: Indicator };

/** Вырез у своего угла. */
type AnchoredCut = Cut & { anchor: Anchor };

/** Центр фрейма-якоря — в точке угла носителя, констрейнты — по углу. */
function placeHolder(item: Placed, carrier: Box): { x: number; y: number } {
    const { anchor } = item.indicator;
    const center = cornerPoint(anchor, carrier, carrier[cornerField(anchor)]);
    item.holder.x = center.x - item.holder.width / 2;
    item.holder.y = center.y - item.holder.height / 2;
    item.holder.constraints = cornerConstraints(anchor);
    return center;
}

function rectangle(x: number, y: number, width: number, height: number): RectangleNode {
    const rect = figma.createRectangle();
    rect.x = x;
    rect.y = y;
    rect.resize(Math.max(width, MIN_SIZE), Math.max(height, MIN_SIZE));
    rect.fills = [{ type: "SOLID", color: { r: 0, g: 0, b: 0 } }];
    return rect;
}

/** Фигуры маски: область минус вырезы; вырез едет вместе с углом, как индикатор. */
function shapes(area: Area, cuts: readonly AnchoredCut[], made: RectangleNode[]): void {
    const base = rectangle(area.left, area.top, area.right - area.left, area.bottom - area.top);
    made.push(base);
    base.name = "area";
    base.constraints = { horizontal: "STRETCH", vertical: "STRETCH" };
    for (const cut of cuts) {
        const rect = rectangle(cut.x, cut.y, cut.width, cut.height);
        made.push(rect);
        rect.name = "cut";
        [rect.topLeftRadius, rect.topRightRadius, rect.bottomRightRadius, rect.bottomLeftRadius] = cut.radii;
        rect.constraints = cornerConstraints(cut.anchor);
    }
}

/**
 * Маска — фрейм с булевой операцией Subtract: у булевой операции нет констрейнтов, а фрейм растягивается вместе с
 * обёрткой, и вырезы внутри едут за своими углами. Не вышло — созданные фигуры удаляются, ошибка уходит выше.
 */
function buildMask(wrapper: FrameNode | ComponentNode, area: Area, cuts: readonly AnchoredCut[], index: number) {
    const made: RectangleNode[] = [];
    try {
        shapes(area, cuts, made);
        const mask = figma.createFrame();
        wrapper.insertChild(index, mask);
        mask.layoutPositioning = "ABSOLUTE";
        mask.name = "cutout";
        mask.fills = [];
        mask.clipsContent = false;
        mask.x = area.left;
        mask.y = area.top;
        mask.resize(area.right - area.left, area.bottom - area.top);
        for (const rect of made) {
            mask.appendChild(rect);
            rect.x -= area.left;
            rect.y -= area.top;
        }
        figma.subtract(made, mask).name = "shape";
        mask.constraints = { horizontal: "STRETCH", vertical: "STRETCH" };
        mask.isMask = true;
    } catch (error) {
        for (const rect of made) if (!rect.removed) rect.remove();
        throw error;
    }
}

function bounds(node: Box): Rect | null {
    return node.absoluteRenderBounds ?? node.absoluteBoundingBox;
}

/**
 * Фреймы-якоря — у углов носителя; индикаторы с `gap` — под маской и видны сквозь вырез, без `gap` — над носителем.
 * Маска не построилась — индикаторы поверх носителя без выреза и сообщение.
 */
export function cutout(env: Env, wrapper: FrameNode | ComponentNode, carrier: Box, placed: readonly Placed[]): void {
    const cuts: AnchoredCut[] = [];
    const below: FrameNode[] = [];
    for (const item of placed) {
        const center = placeHolder(item, carrier);
        if (item.indicator.gap === undefined) {
            wrapper.appendChild(item.holder);
            continue;
        }
        const gap = env.tokens.number(SPACING, item.indicator.gap);
        const { node } = item;
        const radii: Radii = [node.topLeftRadius, node.topRightRadius, node.bottomRightRadius, node.bottomLeftRadius];
        cuts.push({ ...cutAround(center, node, radii, gap), anchor: item.indicator.anchor });
        wrapper.insertChild(below.length, item.holder);
        below.push(item.holder);
    }
    if (cuts.length === 0) return;
    // Запас маски — всё, что рисуют носитель и индикаторы, включая тень.
    const boxes = [carrier, ...placed.map((item) => item.node)].map((n) => bounds(n)).filter((b) => b !== null);
    const origin = { x: wrapper.absoluteTransform[0][2], y: wrapper.absoluteTransform[1][2] };
    try {
        buildMask(wrapper, maskArea(boxes, origin), cuts, below.length);
    } catch (error) {
        wrapper.findChild((n) => n.name === "cutout")?.remove();
        for (const holder of below) wrapper.appendChild(holder);
        env.warn(`вырез не построен, индикаторы нарисованы поверх носителя: ${errorText(error)}`);
    }
}
```

`figma-plugin/src/render/drawing/indicators.ts`:
```ts
// Носитель и индикаторы во фрейме-обёртке (docs/project/figma/render.md, «Слои индикаторов»).
import { mark, ref } from "../../ids.ts";
import { applyLayout, type Box, isAuto, type LayoutEnv } from "../core/layout.ts";
import { firstEntry, type Indicator, isRecord, type Layout } from "../core/model.ts";
import type { Kept } from "./component.ts";
import { cutout, type Placed } from "./cutout.ts";
import { claim, place, removeLeftovers, resetBody, take } from "./layers.ts";
import type { Drawn, Run, Spot } from "./run.ts";

/** Рисует запись модели в месте `spot` — обход (`drawNode`), переданный узлом: индикаторы рисуют через него. */
export type DrawEntry = (entry: unknown, spot: Spot) => Promise<Box | undefined>;

/**
 * Обёртка: корень варианта пресета с индикаторами — сам Figma-компонент; прежняя обёртка; иначе новая. Носитель,
 * нарисованный раньше без индикаторов, переносится во фрейм `carrier` новой обёртки.
 */
function wrapperOf(node: Drawn): FrameNode | ComponentNode {
    const { old } = node;
    if (old?.type === "COMPONENT") return old;
    if (old?.type === "FRAME" && ref(old, "role") === "indicators") return old;
    const wrapper = figma.createFrame();
    if (old !== undefined) {
        const carrier = figma.createFrame();
        wrapper.appendChild(carrier);
        mark(carrier, "carrier", "slot");
        carrier.appendChild(old);
    }
    return wrapper;
}

/** Строка Auto Layout без промежутков и отступов с размерами `layout`. */
function row(env: LayoutEnv, frame: FrameNode | ComponentNode, layout: Layout, parentAuto: boolean): void {
    frame.layoutMode = "HORIZONTAL";
    frame.itemSpacing = 0;
    frame.paddingLeft = 0;
    frame.paddingRight = 0;
    frame.paddingTop = 0;
    frame.paddingBottom = 0;
    applyLayout(env, frame, layout, parentAuto);
}

/**
 * Фрейм-якорь — Auto Layout 0×0 с выравниванием по центру: держит центр индикатора на точке угла, когда содержимое
 * индикатора меняется. Индикатор обёртки, нарисованной без фреймов-якорей, переносится во фрейм-якорь.
 */
async function anchorFrame(wrapper: FrameNode | ComponentNode, kept: Kept, key: string) {
    const old = claim(kept, key);
    const reused = old?.type === "FRAME" && ref(old, "role") === "anchor";
    const frame = reused ? old : figma.createFrame();
    const inner: Kept = reused ? await resetBody(frame) : new Map();
    if (!reused && old !== undefined) inner.set(key, old);
    wrapper.appendChild(frame);
    frame.name = "anchor";
    mark(frame, "anchor", "role");
    mark(frame, key, "slot");
    frame.fills = [];
    frame.clipsContent = false;
    frame.layoutMode = "HORIZONTAL";
    frame.primaryAxisAlignItems = "CENTER";
    frame.counterAxisAlignItems = "CENTER";
    frame.primaryAxisSizingMode = "FIXED";
    frame.counterAxisSizingMode = "FIXED";
    frame.itemSpacing = 0;
    // Figma хранит нулевой размер как 0.0001.
    frame.resize(0, 0);
    frame.layoutPositioning = "ABSOLUTE";
    return { frame, kept: inner };
}

/** Место индикатора: `id` его содержимого или путь `indicators[<номер>]`. */
function indicatorKey(indicator: Indicator, slot: string): string {
    const model = firstEntry(indicator.content)?.[1];
    return isRecord(model) && typeof model.id === "string" ? model.id : slot;
}

/** Индикаторы во фреймах-якорях по порядку модели; ненарисованное содержимое — без якоря (о нём сообщил обход). */
async function drawIndicators(node: Drawn, wrapper: FrameNode | ComponentNode, kept: Kept, draw: DrawEntry) {
    const placed: Placed[] = [];
    for (const [index, indicator] of (node.model.indicators ?? []).entries()) {
        const slot = `indicators[${index}]`;
        // oxlint-disable-next-line no-await-in-loop -- слои индикаторов создаются по порядку модели: порядок слоёв — порядок модели
        const anchor = await anchorFrame(wrapper, kept, indicatorKey(indicator, slot));
        const spot: Spot = { parent: anchor.frame, kept: anchor.kept, path: `${node.at}.${slot}`, slot };
        // oxlint-disable-next-line no-await-in-loop -- то же: индикатор рисуется в свой фрейм-якорь до следующего
        const drawn = await draw(indicator.content, spot);
        removeLeftovers(anchor.kept);
        if (drawn === undefined) {
            anchor.frame.remove();
            continue;
        }
        drawn.layoutPositioning = "AUTO";
        placed.push({ holder: anchor.frame, node: drawn, indicator });
    }
    return placed;
}

/**
 * Обёртка с Auto Layout занимает место носителя у родителя и повторяет его размер; носитель — во фрейме `carrier` без
 * обрезки: маска Figma не режет фрейм с `clipsContent`. Фреймы-якоря и маска выреза — в обёртке, вырез — отложенным
 * шагом, когда размеры готовы.
 */
export async function drawIndicated(node: Drawn, run: Run, draw: DrawEntry): Promise<FrameNode | ComponentNode> {
    const env = run.env(node.at);
    const wrapper = wrapperOf(node);
    const kept = await resetBody(wrapper);
    place(node.spot.parent, wrapper);
    // Имя варианта пресета задаёт сборка пресетов: вариант с именем не по осям ломает Component Set.
    if (wrapper.type !== "COMPONENT") wrapper.name = `${node.renderer.name} indicators`;
    mark(wrapper, "indicators", "role");
    mark(wrapper, node.model.id ?? "", "id");
    mark(wrapper, node.key, "slot");
    const holder = take(kept, "carrier", "FRAME", () => figma.createFrame());
    const carrierKept = await resetBody(holder);
    wrapper.appendChild(holder);
    holder.name = "carrier";
    mark(holder, "carrier", "role");
    const flow: Layout = { ...node.model.layout, position: "flow" };
    row(env, wrapper, node.model.layout, isAuto(node.spot.parent));
    row(env, holder, flow, true);
    const carrierEntry = { [node.renderer.name]: { ...node.model, indicators: undefined, layout: flow } };
    const carrier = await draw(carrierEntry, {
        parent: holder,
        kept: carrierKept,
        path: node.spot.path,
        slot: node.key,
    });
    removeLeftovers(carrierKept);
    const placed = await drawIndicators(node, wrapper, kept, draw);
    removeLeftovers(kept);
    if (carrier !== undefined) {
        env.defer(() => {
            cutout(env, wrapper, carrier, placed);
        });
    }
    return wrapper;
}
```

`figma-plugin/src/render/drawing/node.ts` — после `import { drawBody } from "./body.ts";` и `import type { RenderContext } from "./component.ts";` добавить импорт:
```ts
import { drawIndicated } from "./indicators.ts";
```
и конец `drawNode`:
```ts
    const node = registered(name, data, at, spot, run);
    if (node === undefined) return undefined;
    const drawn = await drawComponent(node, run);
    return drawn;
```
заменить на:
```ts
    const node = registered(name, data, at, spot, run);
    if (node === undefined) return undefined;
    const indicated = node.model.indicators !== undefined && node.model.indicators.length > 0;
    const drawn = indicated
        ? await drawIndicated(node, run, (inner, place) => drawNode(inner, place, run))
        : await drawComponent(node, run);
    return drawn;
```
- [x] 2. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `test`, `format:check`, `lint`
- [x] 3. Коммит

### Задача 16: Удаление `render.ts`, исключений и обновление документов
Тест: не применим — удаление файла, конфигурация и документы; проверка — полный набор команд и `build`.
- Удалить: `figma-plugin/src/render.ts`
- Изменить: `figma-plugin/.oxlintrc.json`, `figma-plugin/.oxfmtrc.json`
- Изменить: `docs/project/typescript/lint.md`, `docs/project/typescript/formatting.md`, `docs/project/architecture/figma-plugin.md`, `docs/project/contracts/new-component.md`, `docs/project/figma/render.md`

- [x] 1. `git rm figma-plugin/src/render.ts` — импорт `"./render"` страниц теперь разрешается в `render/index.ts`
- [x] 2. `figma-plugin/.oxlintrc.json` — конец файла
```jsonc
  ],
  // TS-LINT-7
  "ignorePatterns": ["src/render.ts"]
}
```
заменить на
```jsonc
  ]
}
```
`figma-plugin/.oxfmtrc.json` — целиком:
```json
{
  "$schema": "./node_modules/oxfmt/configuration_schema.json",
  "printWidth": 120
}
```
- [x] 3. `docs/project/typescript/lint.md` — удалить раздел `### TS-LINT-7. \`render.ts\` не проверяется` целиком (строки 82–92 до конца файла): номер не переиспользуется (`typescript/README.md`, «Формат правила»).
  `docs/project/typescript/formatting.md:21` — строку
  `Почему: один формат без споров на ревью; ручное выравнивание oxfmt перепишет. \`render.ts\` не форматируется (\`ignorePatterns\` в \`.oxfmtrc.json\`): старая отрисовка заменяется новой целиком, и исключение уходит вместе с файлом.`
  заменить на
  `Почему: один формат без споров на ревью; ручное выравнивание oxfmt перепишет.`
- [x] 4. `docs/project/architecture/figma-plugin.md`:
  - строку таблицы `| \`render.ts\` | отрисовка модели слоями Figma |` заменить на
    `| \`render/\` | отрисовка модели слоями Figma: \`index.ts\` — реестр отрисовщиков и вход для страниц, \`foundation/\` — величины foundation в Figma, \`core/\` — поля базовой модели, \`drawing/\` — обход дерева, экземпляр или тело, индикаторы, \`components/\` — отрисовщик компонента |`
  - строку `- Модель рисует только \`render.ts\`. Страницы его вызывают, своей отрисовки компонентов у них нет.` заменить на
    `- Модель рисует только \`render/\`. Страницы вызывают \`Renderer\` из \`render/index.ts\`, своей отрисовки компонентов у них нет. Слои зависят в одну сторону: \`foundation/\` ← \`core/\` ← \`drawing/\` ← \`components/\`; \`components/\` берёт из \`drawing/\` только типы, другой компонент — только по \`$ref\` своего контракта. Чистые расчёты — отдельными файлами слоя с тестами (TS-TEST-2).`
- [x] 5. `docs/project/contracts/new-component.md`:
  - в строке 3 `забытый \`RENDERED\` видно только в отчёте плагина` → `забытую строку реестра отрисовщиков видно только в отчёте плагина`
  - строку 9 `| \`figma-plugin/src/render.ts\`, \`RENDERED\` | добавить имя и отрисовку. Иначе плагин пропускает компонент с предупреждением |` заменить на
    `| \`figma-plugin/src/render/components/<имя>.ts\` и \`REGISTRY\` в \`figma-plugin/src/render/index.ts\` | отрисовщик компонента (\`ComponentRenderer\`) и строка реестра. Без строки плагин пропускает компонент с сообщением |`
  - строку 23 `| \`figma-plugin/src/render.ts\`, \`FRAMES\` | добавить имя |` заменить на
    `| \`figma-plugin/src/render/components/<имя>.ts\` | \`frame: true\` в отрисовщике: компонент всегда рисуется телом |`
- [x] 6. `docs/project/figma/render.md` — пункт 1 «Текст с символами» (строки 194–198, от `1. **Выбор формы.**` до `сообщает о приближении ([Общие правила](#общие-правила)).`) заменить на:
```markdown
1. **Выбор формы.** При отрисовке модели `Text` становится экземпляром `text/icon`, если содержимое — `rich` и фрагмент
   `icon` стоит первым и (или) последним: крайние символы — слои символов. Содержимое из одного символа — тоже
   `text/icon` с пустым текстом и символом до текста. Без символов по краям `Text` — текстовый слой. Символ в середине
   фразы в обеих формах заменяется пробелом, а плагин сообщает о приближении ([Общие правила](#общие-правила)).
   Текстовые фрагменты задаются стилями диапазонов текстового слоя ([Правила отображения](mapping.md#правила-отображения)),
   поля базовой модели — свойствами корня экземпляра ([Базовая модель](#базовая-модель)).
```
- [x] 7. Проверить, что ссылок не осталось: `git grep -n "render\.ts\|TS-LINT-7" -- docs figma-plugin` — пусто
- [x] 8. `npm --prefix figma-plugin run format` (после правки), проверки языка: `typecheck`, `test`, `format:check`, `lint`; `npm --prefix figma-plugin run build` — код выхода 0
- [x] 9. Коммит

### Приёмка
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0 (набор для проверки в Figma)
- [x] Что даёт этот PR — проверено в Figma по `docs/project/figma/check.md`: сценарий в «Проверке в Figma» ниже, пользователь пишет «отрисовал», ассистент сверяет структуру через Figma MCP — ✋ вручную: не автоматизируется, проверяет человек
- [x] Крайние случаи обработаны: модель с индикаторами, у которых содержимое не в реестре, — носитель нарисован, индикатор пропущен с сообщением «не поддерживается»; страницы не падают
- [x] Последний блок: критерии цели из «Обзора» — по пунктам
- [x] Документация: `architecture/figma-plugin.md`, `contracts/new-component.md`, `figma/render.md`, `typescript/lint.md`, `typescript/formatting.md` (задача 16)

**Проверка в Figma** (PluginTest, «Вручную» PR):
1. «Построить foundation», затем «Построить компоненты». На странице `Components` — `Text` и `text/icon`. В отчёте для остальных компонентов — «компонент не поддерживается, Figma-компонент не построен». Страница `Presets` строится; варианты пресетов из компонентов вне реестра — с сообщениями в отчёте, сборка не падает.
2. «Отрисовать образцы». Карточки `Text#*` нарисованы экземплярами `Text` или `text/icon`:
   - `Text#iconLabel` — `text/icon`;
   - метки `ref`, `id`, `slot` по `update.md`;
   - текстовый стиль и заливка привязаны к переменным;
   - символы размером в кегль роли;
   - `Text#max` — обёртка `Text indicators` (метка `role` = `indicators`) с фреймом `carrier` и экземпляром `Text` внутри; индикатор `Badge` пропущен с сообщением «компонент не поддерживается и не отрисован», фрейма-якоря нет.
   
   Карточки других компонентов — «компонент не поддерживается и не отрисован». Страница не падает.
3. «Отрисовать экраны», «Построить документацию» — сборка завершается, в отчёте — «не поддерживается» у компонентов вне реестра.
4. Повторная отрисовка образцов обновляет слои на месте: количество слоёв в карточках `Text#*` не растёт.

## Открыто
- нет

## После завершения
- Ручная проверка: сценарий «Проверка в Figma» выше — до слияния последнего PR, по `check.md`.
- Закрыть #332 как вошедшую в эпик.
