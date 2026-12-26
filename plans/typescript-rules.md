# Правила кода и тестов TypeScript

**Цель:** записать правила кода и тестов TypeScript в `docs/project/typescript/` и поставить в плагин их проверки — oxfmt и Oxlint с учётом типов, — чтобы новая отрисовка эпика #451 с первого файла писалась по правилам.
**Архитектура:** три блока PR в long-ветке: код и конфиги TypeScript готовы к `node --test` (Node 26, `erasableSyntaxOnly`, отдельная тестовая программа); код форматирует oxfmt; Oxlint с бейзлайном старых замечаний. Правила — в `docs/project/typescript/` (README, `testing.md`, `formatting.md`, `lint.md`) с ID, тот же ID — в комментариях конфигов.
**Стек:** TypeScript 7.0.2, Node 26, `node:test`, oxfmt 0.84.0, Oxlint 1.99.0 + oxlint-tsgolint 7.0.2009, `@types/node` 26.6.12, esbuild, GitHub Actions.

---

## Ограничения
- Не трогать: `figma-plugin/src/render.ts`, кроме конструкторов (задача 1): старая отрисовка заменяется новой целиком в первом срезе #451; из `format` и `lint` файл исключён (TS-FMT-2, TS-LINT-7).
- Не трогать: `.editorconfig` — копия стандарта, `setup` её сверяет; отступ 4 берём из неё (решено при плане, 2026-12-26).
- Тесты — только `node:test` и `node:assert/strict`, без тестового фреймворка; `@types/node` — только типы (решено при плане, 2026-12-26).
- Скрипт `npm test`, шаг тестов в `check.yml` и запуск `tsc -p tsconfig.test.json` в `typecheck` — не здесь, а в #454 с первым тестом: без тестов `tsc` падает с TS18003.
- Правил имён без автоматической проверки не пишем; Google TypeScript Style Guide — только источник «Почему».
- Номеров задач в текстах правил нет (формат правил банка).

## Обзор
- Что реализуется: файлы правил `docs/project/typescript/` (TS-TEST, TS-FMT, TS-LINT) и строка о них в `docs/project/README.md`; Node 26; разбиение `tsconfig` на программы кода, окна и тестов; oxfmt и Oxlint с конфигами, скриптами и шагами CI; разовое форматирование и бейзлайн старого кода.
- Какую проблему решает, что даёт: правил TypeScript нет ни в банке, ни в проекте, а новая отрисовка пишется с нуля десятками файлов, и в ней появляются первые тесты. Правила дают единые имена файлов, формат и вид тестов, а ревью стандартов получает опору.
- Как встраивается: проверки — скрипты `figma-plugin/package.json`, CI запускает их в задании `check` после `typecheck`; правила подключены строкой оглавления `docs/project/README.md`.
- Критерии цели:
  - в `docs/project/typescript/` записаны правила TS-TEST-1…4, TS-FMT-1…3, TS-LINT-1…7, README раздела описывает основу, формат, бейзлайн и проверки;
  - `typecheck`, `format:check`, `lint` и `build` плагина проходят локально и в CI на Node 26;
  - пробный тест `node:test` проходит `node --test` и тестовую программу `tsconfig.test.json` (проверено опытом при плане; в репозиторий пробный тест не идёт);
  - необработанный промис в `code.ts` и «[object Object]» в документации исправлены, плагин в Figma загружает адрес набора и строит документацию.

## Контекст
- Задействованные файлы:
  - `figma-plugin/package.json`, `package-lock.json` — зависимости и скрипты плагина;
  - `figma-plugin/tsconfig.json`, `tsconfig.ui.json` — две программы TypeScript (основной поток и окно);
  - `figma-plugin/.nvmrc` — версия Node для CI (`24`);
  - `.github/workflows/check.yml:65-69` — шаг «Плагин Figma»: `npm ci`, `typecheck`, `build`;
  - `figma-plugin/src/*.ts` — 15 файлов кода; свойства в параметрах конструкторов — `render.ts:131-138`, `render.ts:228-231`, `samples.ts:61`, `defaults.ts:45`, `documentation.ts:82`, `foundation.ts:70`, `components.ts:58`, `presets.ts:75`, `checklist.ts:55`;
  - `docs/project/README.md` — оглавление правил проекта; `docs/project/architecture/figma-plugin.md` — правило о двух программах; `docs/project/figma/plugin.md` — сборка и Node.
- Паттерны: формат правил — как в банке (`docs/code-style/python/` банка: README с таблицей файлов, основой, бейзлайном и «Проверкой»; правила с ID, «Почему», «Проверка», примерами); бейзлайн — как `noqa` в банке Python: держит находки по строкам и только уменьшается.
- Зависимости: TypeScript 7 не поддерживается typescript-eslint, поэтому Oxlint (груминг); oxfmt читает `.editorconfig` (опыт при плане: без него 2 пробела, с ним — 4).
- Опыт при плане (копия в scratchpad, 2026-12-26): основа из четырёх категорий даёт 301 замечание в 12 файлах (груминг считал 25 — это только `correctness`); oxlint-tsgolint видит типы файла, только если `tsconfig.json` ссылается на его программу (`references`); `test()` из `node:test` срабатывает в `no-floating-promises`; типы Node и Figma в одной программе — TS2451 (`console`, `fetch`); `tsc -p tsconfig.json` с `references` без `composite` — без ошибок ссылок (TS6306 нет), `tsc -b` — только TS18003 у пустой тестовой программы (проверено по замечанию ревью М2).

## Структура файлов
- Изменить: `figma-plugin/src/render.ts:130-138`, `:221-231` — свойства конструкторов `Tokens` и `Renderer` → явные поля
- Изменить: `figma-plugin/src/samples.ts:59-61`, `defaults.ts:43-46`, `documentation.ts:80-82`, `foundation.ts:68-70`, `components.ts:56-58`, `presets.ts:74-75`, `checklist.ts:52-55` — то же
- Изменить: `figma-plugin/tsconfig.json` — корень со ссылками на программы (для редактора и Oxlint)
- Создать: `figma-plugin/tsconfig.code.json` — программа основного потока: прежний `tsconfig.json` + `allowImportingTsExtensions`, `erasableSyntaxOnly`, `include`/`exclude`
- Изменить: `figma-plugin/tsconfig.ui.json` — программа окна наследует `tsconfig.code.json`
- Создать: `figma-plugin/tsconfig.test.json` — программа тестов: типы Node, без типов Figma
- Изменить: `figma-plugin/package.json` — `"type": "module"`, зависимости, скрипты `typecheck`, `format`, `format:check`, `lint`
- Изменить: `figma-plugin/package-lock.json` — порождён `npm install`
- Изменить: `figma-plugin/.nvmrc` — `26`
- Создать: `figma-plugin/.oxfmtrc.json` — конфиг oxfmt
- Создать: `figma-plugin/.oxlintrc.json` — конфиг Oxlint: основа и исключения с ID
- Изменить: `.github/workflows/check.yml:66-69` — шаги `format:check` и `lint`
- Изменить: `figma-plugin/src/*.ts` (14 файлов, кроме `render.ts`) — разовое форматирование oxfmt; 12 из них — бейзлайн Oxlint
- Изменить: `figma-plugin/src/code.ts:19` — обработанная загрузка адреса набора
- Изменить: `figma-plugin/src/documentation.ts:209-221`, `:276` — поля контракта без «[object Object]»
- Изменить: `figma-plugin/src/samples.ts:~178` — лишнее приведение типа ширины карточки
- Создать: `docs/project/typescript/README.md` — раздел правил TypeScript: файлы, основа, формат, бейзлайн, проверка
- Создать: `docs/project/typescript/testing.md` — правила тестов TS-TEST
- Создать: `docs/project/typescript/formatting.md` — правила формата TS-FMT
- Создать: `docs/project/typescript/lint.md` — исключения Oxlint TS-LINT
- Изменить: `docs/project/README.md:14`, `:28-41` — строка кода TypeScript, команды
- Изменить: `docs/project/architecture/figma-plugin.md:31` — три программы TypeScript
- Изменить: `docs/project/figma/plugin.md:7` — Node 26

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — Oxlint с учётом типов (oxlint-tsgolint) + oxfmt; правила — в `docs/project/typescript/`, исключения — с ID в `lint.md` и тем же ID в комментарии `.oxlintrc.json`; старые замечания — бейзлайн `oxlint-disable-next-line … -- бейзлайн`, который только уменьшается.
- Решения:
  - основа Oxlint — категории `correctness`, `suspicious`, `pedantic`, `perf` и из `restriction` — `no-explicit-any`, `no-non-null-assertion`, `complexity` (20) — груминг;
  - `.nvmrc` 24 → 26: `node --test` с TypeScript на 24 не работает — груминг;
  - `erasableSyntaxOnly` и `allowImportingTsExtensions` — для всего кода, 21 свойство в параметрах конструкторов → явные поля — груминг;
  - тесты — отдельная программа `tsconfig.test.json` с `@types/node`: типы Node и Figma вместе несовместимы; `tsconfig.json` — корень со ссылками, иначе Oxlint не видит типы окна и тестов — изменено при плане, 2026-12-26 (груминг отклонял отдельный конфиг, чтобы `erasableSyntaxOnly` действовал на весь код; это сохранено: настройка — в `tsconfig.code.json`, его наследуют все программы);
  - тест — `<модуль>.test.ts` рядом с модулем: меняются вместе — решено при плане (груминг оставил место плану);
  - отступ 4 пробела по `.editorconfig` стандарта: oxfmt его читает, IDE и форматтер не спорят — решено при плане, 2026-12-26;
  - TS-LINT-4 (размеры без комментариев), TS-LINT-5 (правила DOM выключены в основном потоке), TS-LINT-6 (`prefer-top-level-await` выключен — сборка iife), TS-TEST-4 (`test()` без `await`) — решено при плане, 2026-12-26, по опыту на копии;
  - `"type": "module"` — без него `node --test` предупреждает на каждом тестовом файле (`MODULE_TYPELESS_PACKAGE_JSON`) — решено при плане;
  - исправляются: необработанный промис `code.ts:19` и «[object Object]» в `documentation.ts` — груминг; лишнее приведение в `samples.ts` — при плане: иначе oxfmt переносит комментарий бейзлайна, и он перестаёт действовать.
- Как вписывается в систему: проверки — скрипты `package.json` рядом с `typecheck` и `build`; CI — тот же шаг «Плагин Figma».
- Обратная совместимость: не нужна — поведение плагина не меняется, кроме двух исправлений.
- Запасной: нет — подход проверен опытом на копии целиком.
- Отклонено: Biome — его вывод типов не видит Figma API, `noFloatingPromises` в nursery; ESLint + typescript-eslint + Prettier — typescript-eslint не поддерживает TypeScript 7; тесты в основной программе — TS2451 с типами Figma; отступ 2 с `tabWidth` в конфиге — IDE по `.editorconfig` ставила бы 4.

## Технические детали
- Программы TypeScript: `tsconfig.code.json` — `src/**/*.ts` без `src/ui.ts` и `*.test.ts`, типы Figma; `tsconfig.ui.json` — `src/ui.ts`, DOM; `tsconfig.test.json` — `src/**/*.test.ts`, типы Node; `tsconfig.json` — `files: []` и `references` на три программы.
- Скрипты: `typecheck` — `tsc -p tsconfig.code.json && tsc -p tsconfig.ui.json`; `format` — `oxfmt 'src/**/*.ts'`; `format:check` — `oxfmt --check 'src/**/*.ts'`; `lint` — `oxlint --type-aware --deny-warnings --report-unused-disable-directives src`.
- Бейзлайн: перед строкой замечания — `// oxlint-disable-next-line <правила через запятую> -- бейзлайн`; `max-lines` — `/* oxlint-disable max-lines -- бейзлайн */` первой строкой файла (Oxlint ставит замечание на конец файла). Подавление сверяется с первой меткой замечания, у `consistent-function-scoping` — с последней.
- Поток проверок: `npm ci` → `typecheck` → `format:check` → `lint` → `build`.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: код и конфиги TypeScript готовы к тестам `node --test`
  - [x] Задача 1: свойства в параметрах конструкторов — явные поля
  - [x] Задача 2: Node 26 и программы TypeScript для кода, окна и тестов
  - [x] Задача 3: правила тестов в `docs/project/typescript/`
  - [x] Приёмка
- PR 2: код плагина форматирует oxfmt
  - [x] Задача 4: oxfmt — конфиг, скрипты, разовое форматирование, шаг CI
  - [x] Задача 5: правила формата TS-FMT
  - [x] Приёмка
- PR 3: Oxlint с бейзлайном проверяет код плагина
  - [x] Задача 6: необработанный промис и «[object Object]» исправлены
  - [x] Задача 7: Oxlint — конфиг, скрипт, бейзлайн, шаг CI
  - [x] Задача 8: правила Oxlint TS-LINT, TS-TEST-4, строки TS-FMT и TS-LINT в README раздела, команда `lint` в оглавлении
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- #454: с первым тестом — скрипт `test`, шаг CI и `&& tsc -p tsconfig.test.json` в `typecheck`; снять исключения `render.ts` (TS-FMT-2, TS-LINT-7) вместе с удалением файла.

## PR 1: код и конфиги TypeScript готовы к тестам `node --test`
**Объём:** `figma-plugin/tsconfig.json`, `tsconfig.code.json`, `tsconfig.ui.json`, `tsconfig.test.json`, `package.json`, `package-lock.json`, `.nvmrc` — программы и Node; 8 файлов `src/` — конструкторы; `docs/project/typescript/README.md`, `testing.md`, `docs/project/figma/plugin.md`, `docs/project/architecture/figma-plugin.md`, `docs/project/README.md` — правила; ≈ 20 файлов

### Задача 1: свойства в параметрах конструкторов — явные поля
- Изменить: `figma-plugin/src/render.ts:130-138`, `:221-231`; `samples.ts:59-61`; `defaults.ts:43-46`; `documentation.ts:80-82`; `foundation.ts:68-70`; `components.ts:56-58`; `presets.ts:74-75`; `checklist.ts:52-55`

Рефакторинг без изменения поведения: `erasableSyntaxOnly` (задача 2) запрещает свойства в параметрах конструктора — TS1294, а Node без сборки их не запускает.

- [x] 1. Тест: не применим — тестов в плагине нет, код конструкторов обращается к Figma API (TS-TEST-2); проверка — `typecheck` и `build`.
- [x] 2. Код. `figma-plugin/src/render.ts`, класс `Tokens` — было:
  ```ts
  export class Tokens {
    private constructor(
      private readonly bundle: Bundle,
      private readonly variables: Map<Id, Variable>,
      private readonly textStyles: Map<Id, TextStyle>,
      private readonly effectStyles: Map<Id, EffectStyle>,
      private readonly icons: Map<Id, ComponentNode>,
      private readonly components: Map<Id, ComponentNode | ComponentSetNode>,
    ) {}
  ```
  стало:
  ```ts
  export class Tokens {
    private readonly bundle: Bundle;
    private readonly variables: Map<Id, Variable>;
    private readonly textStyles: Map<Id, TextStyle>;
    private readonly effectStyles: Map<Id, EffectStyle>;
    private readonly icons: Map<Id, ComponentNode>;
    private readonly components: Map<Id, ComponentNode | ComponentSetNode>;

    private constructor(
      bundle: Bundle,
      variables: Map<Id, Variable>,
      textStyles: Map<Id, TextStyle>,
      effectStyles: Map<Id, EffectStyle>,
      icons: Map<Id, ComponentNode>,
      components: Map<Id, ComponentNode | ComponentSetNode>,
    ) {
      this.bundle = bundle;
      this.variables = variables;
      this.textStyles = textStyles;
      this.effectStyles = effectStyles;
      this.icons = icons;
      this.components = components;
    }
  ```
  Класс `Renderer` — поля после `private root?: { model: Base; state: string };`:
  ```ts
    private root?: { model: Base; state: string };
    private readonly tokens: Tokens;
    private readonly report: Report;
    private readonly label: string;
    private readonly library: boolean;
    private instances: boolean;
  ```
  конструктор после его JSDoc — было:
  ```ts
    constructor(
      private readonly tokens: Tokens, private readonly report: Report, private readonly label: string,
      private readonly library = false, private instances = !library,
    ) {}
  ```
  стало:
  ```ts
    constructor(tokens: Tokens, report: Report, label: string, library = false, instances = !library) {
      this.tokens = tokens;
      this.report = report;
      this.label = label;
      this.library = library;
      this.instances = instances;
    }
  ```
  `figma-plugin/src/samples.ts` — было:
  ```ts
    private readonly report = new Report();

    constructor(private readonly bundle: Bundle, private readonly kind: Kind = SAMPLES) {}
  ```
  стало:
  ```ts
    private readonly report = new Report();
    private readonly bundle: Bundle;
    private readonly kind: Kind;

    constructor(bundle: Bundle, kind: Kind = SAMPLES) {
      this.bundle = bundle;
      this.kind = kind;
    }
  ```
  `figma-plugin/src/documentation.ts` — было:
  ```ts
    private checks!: AutoChecks;

    constructor(private readonly bundle: Bundle) {}
  ```
  стало:
  ```ts
    private checks!: AutoChecks;
    private readonly bundle: Bundle;

    constructor(bundle: Bundle) {
      this.bundle = bundle;
    }
  ```
  `figma-plugin/src/foundation.ts` и `figma-plugin/src/components.ts` — в каждом было:
  ```ts
    private readonly report = new Report();

    constructor(private readonly bundle: Bundle) {}
  ```
  стало:
  ```ts
    private readonly report = new Report();
    private readonly bundle: Bundle;

    constructor(bundle: Bundle) {
      this.bundle = bundle;
    }
  ```
  `figma-plugin/src/presets.ts` — было:
  ```ts
  export class PresetsBuilder {
    constructor(private readonly bundle: Bundle, private readonly report: Report) {}
  ```
  стало:
  ```ts
  export class PresetsBuilder {
    private readonly bundle: Bundle;
    private readonly report: Report;

    constructor(bundle: Bundle, report: Report) {
      this.bundle = bundle;
      this.report = report;
    }
  ```
  `figma-plugin/src/checklist.ts` — было:
  ```ts
    private readonly specs;

    constructor(private readonly bundle: Bundle, private readonly imports: Imports) {
      this.targets
  ```
  стало:
  ```ts
    private readonly specs;
    private readonly bundle: Bundle;
    private readonly imports: Imports;

    constructor(bundle: Bundle, imports: Imports) {
      this.bundle = bundle;
      this.imports = imports;
      this.targets
  ```
  `figma-plugin/src/defaults.ts` — было:
  ```ts
    private readonly components: Map<string, Contract>;

    constructor(private readonly contracts: Record<Id, Contract>) {
      this.components
  ```
  стало:
  ```ts
    private readonly components: Map<string, Contract>;
    private readonly contracts: Record<Id, Contract>;

    constructor(contracts: Record<Id, Contract>) {
      this.contracts = contracts;
      this.components
  ```
- [x] 3. Запустить `grep -rnE "constructor\((private|public|protected|readonly)" figma-plugin/src` — вывода нет, код выхода 1
- [x] 4. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0; затем `npm --prefix figma-plugin run build` — `dist/code.js` и `⚡ Done`
- [x] 5. Коммит «Свойства в параметрах конструкторов плагина — явные поля»

### Задача 2: Node 26 и программы TypeScript для кода, окна и тестов
- Изменить: `figma-plugin/tsconfig.json` — корень со ссылками
- Создать: `figma-plugin/tsconfig.code.json` — программа основного потока
- Изменить: `figma-plugin/tsconfig.ui.json` — наследует `tsconfig.code.json`
- Создать: `figma-plugin/tsconfig.test.json` — программа тестов
- Изменить: `figma-plugin/package.json`, `package-lock.json`, `.nvmrc`

- [x] 1. Тест: не применим — конфиги без логики; проверка — `typecheck`, `build` и TS1294 на `erasableSyntaxOnly`.
- [x] 2. `figma-plugin/tsconfig.code.json`:
  ```json
  {
    "compilerOptions": {
      "target": "es2020",
      "module": "esnext",
      "moduleResolution": "bundler",
      "lib": ["es2020"],
      "strict": true,
      "noEmit": true,
      "allowImportingTsExtensions": true,
      "erasableSyntaxOnly": true,
      "types": ["@figma/plugin-typings"]
    },
    "include": ["src/**/*.ts"],
    "exclude": ["src/ui.ts", "src/**/*.test.ts"]
  }
  ```
  `figma-plugin/tsconfig.ui.json` — целиком (`exclude: []` — иначе наследуется исключение `src/ui.ts`):
  ```json
  {
    "extends": "./tsconfig.code.json",
    "compilerOptions": {
      "lib": ["es2020", "dom"],
      "types": []
    },
    "include": ["src/ui.ts"],
    "exclude": []
  }
  ```
  `figma-plugin/tsconfig.test.json`:
  ```json
  {
    "extends": "./tsconfig.code.json",
    "compilerOptions": {
      "types": ["node"]
    },
    "include": ["src/**/*.test.ts"],
    "exclude": []
  }
  ```
  `figma-plugin/tsconfig.json` — целиком:
  ```json
  {
    "files": [],
    "references": [{ "path": "./tsconfig.code.json" }, { "path": "./tsconfig.ui.json" }, { "path": "./tsconfig.test.json" }]
  }
  ```
  `figma-plugin/.nvmrc` — `26`.
- [x] 3. Запустить `npm --prefix figma-plugin install --save-dev --save-exact @types/node@26.6.12` — `added 2 packages`; в `package.json` — `"@types/node": "26.6.12"`, `package-lock.json` обновлён
- [x] 4. `figma-plugin/package.json`: после `"private": true,` — строка `"type": "module",`; скрипт — было `"typecheck": "tsc -p tsconfig.json && tsc -p tsconfig.ui.json"`, стало `"typecheck": "tsc -p tsconfig.code.json && tsc -p tsconfig.ui.json"`
- [x] 5. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0; затем `npm --prefix figma-plugin run build` — `⚡ Done`
- [x] 6. Коммит «Плагин на Node 26: программы TypeScript для кода, окна и тестов»

### Задача 3: правила тестов в `docs/project/typescript/`
- Создать: `docs/project/typescript/README.md`, `docs/project/typescript/testing.md`
- Изменить: `docs/project/README.md:14`, `docs/project/architecture/figma-plugin.md:31`, `docs/project/figma/plugin.md:7`

- [x] 1. Тест: не применим — документация.
- [x] 2. `docs/project/typescript/README.md`:
  ````markdown
  # Код и тесты TypeScript

  Правила кода и тестов TypeScript плагина Figma (`figma-plugin/`). В банке стандартов TypeScript нет — правила здесь. Читают:
  - человек — когда пишет код плагина и проводит ревью;
  - агент, который пишет код, — перед правкой файлов `figma-plugin/src/*.ts`;
  - агенты ревью — когда проверяют код и тесты плагина.

  ## Файлы

  | Префикс ID | Файл | О чём |
  |------------|------|-------|
  | `TS-TEST` | [testing.md](testing.md) | запуск, раскладка и границы тестов |

  ## Формат правила

  Тот же, что у кодстайла банка: ID `TS-<РАЗДЕЛ>-<N>`, «Почему», «Проверка», примеры «Запрещено» и «Разрешено» в одном блоке. «Проверка» — `typecheck`, `node --test` или `ревью`. Причина правила ревью — со ссылкой на источник: Google TypeScript Style Guide, документация инструмента. Номер удалённого правила не переиспользуется.

  Замечание ревью ссылается на ID: «нарушено TS-TEST-2».

  ## Проверка

  Команды — из корня репозитория.

  | Команда | Успех | Падение |
  |---------|-------|---------|
  | `npm --prefix figma-plugin run typecheck` | код выхода 0, вывода `tsc` нет | `src/<файл>.ts(<строка>,<столбец>): error TS<код>: <сообщение>` |
  | `node --test 'figma-plugin/src/**/*.test.ts'` | `ℹ fail 0` | `✖ <имя теста>` и `ℹ fail <N>` |
  ````
  `docs/project/typescript/testing.md`:
  ````markdown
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
  ````
- [x] 3. `docs/project/README.md` — после строки «меняешь плагин в `figma-plugin/`» (`:14`) новая строка:
  ```markdown
  | пишешь или правишь код или тесты TypeScript в `figma-plugin/` | [typescript/README.md](typescript/README.md), затем файлы из его таблицы | `typecheck` |
  ```
- [x] 4. `docs/project/architecture/figma-plugin.md:31` — было:
  ```markdown
  - Окно и основной поток — две программы TypeScript: `tsconfig.ui.json` и `tsconfig.json`. Типы DOM и Figma вместе несовместимы. Между собой программы общаются только через `messages.ts`.
  ```
  стало:
  ```markdown
  - Окно, основной поток и тесты — три программы TypeScript: `tsconfig.ui.json`, `tsconfig.code.json` и `tsconfig.test.json`. `tsconfig.json` только ссылается на них: по нему редактор и Oxlint находят программу файла. Типы DOM и Figma, Figma и Node вместе несовместимы. Окно и основной поток общаются только через `messages.ts`.
  ```
- [x] 5. `docs/project/figma/plugin.md:7` — было `Нужен Node из \`figma-plugin/.nvmrc\`. Команды — из корня репозитория:`, стало:
  ```markdown
  Нужен Node из `figma-plugin/.nvmrc` — 26 и новее: тесты `node --test` запускают TypeScript без сборки. Команды — из корня репозитория:
  ```
- [x] 6. Коммит «Правила тестов TypeScript в правилах проекта»

### Приёмка
- [x] Запустить `npm --prefix figma-plugin ci` — `added N packages`, код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — `⚡ Done`
- [x] Что даёт этот PR — проверено: пробный файл `figma-plugin/src/probe.test.ts` (`import assert from "node:assert/strict"; import { test } from "node:test"; test("пробный", () => { assert.equal(1 + 1, 2); });`) — `node --test 'figma-plugin/src/**/*.test.ts'` даёт `ℹ pass 1` без предупреждения `MODULE_TYPELESS_PACKAGE_JSON`, `npx --prefix figma-plugin tsc -p figma-plugin/tsconfig.test.json` — код выхода 0; файл удалить, в коммит не идёт
- [x] Крайние случаи: `render.ts` изменён только в конструкторах (`git diff dev -- figma-plugin/src/render.ts`)
- [x] Проверка в Figma по `docs/project/figma/check.md` — до слияния, сценарий — в «Вручную» PR: `python3 tools/bundle.py`, `npm --prefix figma-plugin run build`, плагин из `figma-plugin/manifest.json`; «Построить foundation» → «Построить компоненты» → «Отрисовать образцы» → «Отрисовать экраны» → «Построить документацию» — без ошибок, счётчики и предупреждения отчёта — как на `dev` (рефакторинг конструкторов не меняет поведения) — ✋ вручную: не автоматизируется, проверяет человек

## PR 2: код плагина форматирует oxfmt
**Объём:** `figma-plugin/package.json`, `package-lock.json`, `.oxfmtrc.json`, `.github/workflows/check.yml` — форматтер и CI; 14 файлов `figma-plugin/src/` — разовое форматирование; `docs/project/typescript/formatting.md` — правила, `docs/project/README.md` — команды; ≈ 20 файлов. `docs/project/typescript/README.md` (строки TS-FMT и `format:check`) — в PR 3: с ним блок вышел бы за лимит

### Задача 4: oxfmt — конфиг, скрипты, разовое форматирование, шаг CI
- Создать: `figma-plugin/.oxfmtrc.json`
- Изменить: `figma-plugin/package.json`, `package-lock.json`, `.github/workflows/check.yml:66-69`, 14 файлов `figma-plugin/src/*.ts` (кроме `render.ts`)

- [x] 1. Тест: не применим — проверка формата и есть тест: `format:check`.
- [x] 2. Запустить `npm --prefix figma-plugin install --save-dev --save-exact oxfmt@0.84.0` — в `package.json` `"oxfmt": "0.84.0"`
- [x] 3. `figma-plugin/.oxfmtrc.json`:
  ```json
  {
    "$schema": "./node_modules/oxfmt/configuration_schema.json",
    "printWidth": 120,
    "ignorePatterns": ["src/render.ts"]
  }
  ```
  `figma-plugin/package.json`, `scripts` — после `typecheck`:
  ```json
      "typecheck": "tsc -p tsconfig.code.json && tsc -p tsconfig.ui.json",
      "format": "oxfmt 'src/**/*.ts'",
      "format:check": "oxfmt --check 'src/**/*.ts'"
  ```
- [x] 4. Запустить `npm --prefix figma-plugin run format` — `Finished in …ms on 14 files`
- [x] 5. Запустить `git status --short figma-plugin/src` — изменены 14 файлов: `bundle.ts`, `checklist.ts`, `code.ts`, `components.ts`, `defaults.ts`, `documentation.ts`, `foundation.ts`, `ids.ts`, `imports.ts`, `messages.ts`, `presets.ts`, `report.ts`, `samples.ts`, `ui.ts`; `render.ts` — нет. Отступ — 4 пробела (из `.editorconfig`)
- [x] 6. `.github/workflows/check.yml`, шаг «Плагин Figma» — было:
  ```yaml
          run: |
            npm ci
            npm run typecheck
            npm run build
  ```
  стало:
  ```yaml
          run: |
            npm ci
            npm run typecheck
            npm run format:check
            npm run build
  ```
- [x] 7. Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run build` — `⚡ Done`
- [x] 8. Коммит «Код плагина форматирует oxfmt»

### Задача 5: правила формата TS-FMT
- Создать: `docs/project/typescript/formatting.md`
- Изменить: `docs/project/README.md` — команды `format`, `format:check`

- [x] 1. Тест: не применим — документация.
- [x] 2. `docs/project/typescript/formatting.md`:
  ````markdown
  # Форматирование — TS-FMT

  Формат правил и префиксы — [README.md](README.md).

  ### TS-FMT-1. Отступ — 4 пробела, строка — не длиннее 120 символов
  Почему: так задаёт `.editorconfig` стандарта для всех файлов (`indent_size = 4`, `max_line_length = 120`); oxfmt читает его сам, и IDE с форматтером не спорят. Ширина 120 повторена в `printWidth` `.oxfmtrc.json`: она не зависит от того, нашёлся ли `.editorconfig`.
  Проверка: `oxfmt` (`format:check`)
  ```ts
  // Разрешено
  function send(message: ToUi) {
      figma.ui.postMessage(message);
  }

  // Запрещено — отступ 2: oxfmt перепишет
  function send(message: ToUi) {
    figma.ui.postMessage(message);
  }
  ```

  ### TS-FMT-2. Код форматирует oxfmt
  Почему: один формат без споров на ревью; ручное выравнивание oxfmt перепишет. `render.ts` не форматируется (`ignorePatterns` в `.oxfmtrc.json`): старая отрисовка заменяется новой целиком, и исключение уходит вместе с файлом.
  Проверка: `npm --prefix figma-plugin run format:check`; исправить — `npm --prefix figma-plugin run format`
  ```ts
  // Разрешено — как оставил oxfmt
  const config = { path, strict: true };

  // Запрещено — ручное выравнивание
  const config = { path  : path,
                   strict: true };
  ```

  ### TS-FMT-3. JSDoc — у каждого экспорта модуля
  Почему: Google TypeScript Style Guide ([Document all top-level exports of modules](https://google.github.io/styleguide/tsguide.html#document-all-top-level-exports-of-modules)): экспорт читают из других файлов, и описание видно в подсказке IDE. Правила `require-jsdoc` в Oxlint нет.
  Проверка: ревью
  ```ts
  // Разрешено
  /** Версия `a` позже `b`; уровень без версии — раньше любой версии. */
  export function later(a: string | undefined, b: string | undefined): boolean {

  // Запрещено — экспорт без JSDoc
  export function later(a: string | undefined, b: string | undefined): boolean {
  ```
  ````
- [x] 3. `docs/project/README.md` — строка кода TypeScript (задача 3): «Запусти» — было `` `typecheck` ``, стало `` `typecheck`, `format`, `format:check` ``; в «Командах» после `npm --prefix figma-plugin run typecheck`:
  ```sh
  npm --prefix figma-plugin run format              # форматирует код плагина
  npm --prefix figma-plugin run format:check
  ```
  абзац под командами — было «CI запускает то же в задании `check`, кроме `sync.py`, `presets.py`, `validate_model.py` и `updateKotlinAbi`;», стало «CI запускает то же в задании `check`, кроме `sync.py`, `presets.py`, `validate_model.py`, `updateKotlinAbi` и `format`;»
- [x] 4. Коммит «Правила формата TypeScript»

### Приёмка
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — `⚡ Done`
- [x] Что даёт этот PR — проверено: `git diff origin/long/453-typescript-rules --stat -- figma-plugin/src` — 14 файлов, `render.ts` среди них нет; `git diff origin/long/453-typescript-rules -w --stat -- figma-plugin/src` заметно меньше — правка в основном отступы и переносы
- [x] Крайние случаи: отступ 4 пробела — oxfmt взял его из `.editorconfig`
- [x] Проверка в Figma по `docs/project/figma/check.md` — до слияния, сценарий — в «Вручную» PR: тот же прогон, что в приёмке PR 1 — пять кнопок сборки без ошибок, отчёт как на `dev` (форматирование не меняет поведения) — ✋ вручную: не автоматизируется, проверяет человек

## PR 3: Oxlint с бейзлайном проверяет код плагина
**Объём:** `figma-plugin/package.json`, `package-lock.json`, `.oxlintrc.json`, `.github/workflows/check.yml` — линтер и CI; 12 файлов `figma-plugin/src/` — бейзлайн и три исправления; `docs/project/typescript/lint.md`, `README.md`, `testing.md`, `docs/project/README.md` — правила и команды; ≈ 20 файлов

### Задача 6: необработанный промис и «[object Object]» исправлены
- Изменить: `figma-plugin/src/code.ts` — загрузка адреса набора с обработкой ошибки
- Изменить: `figma-plugin/src/documentation.ts` — функция `stringOr`, пять мест
- Изменить: `figma-plugin/src/samples.ts` — лишнее приведение типа

Изменение поведения без автоматического теста: код обращается к Figma API (TS-TEST-2), проверка — в Figma до слияния (приёмка PR 3).

- [x] 1. Тест: не применим — Figma API, подставного нет (TS-TEST-2); проверка — `typecheck`, `build`, затем в Figma.
- [x] 2. `figma-plugin/src/code.ts` — было:
  ```ts
  figma.clientStorage.getAsync(URL_KEY).then((url) => send({ type: "url", url: typeof url === "string" ? url : "" }));
  ```
  стало:
  ```ts
  // Хранилище недоступно — окно показывает адрес по умолчанию, как без сохранённого адреса.
  sendUrl().catch(() => {
      send({ type: "url", url: "" });
  });
  ```
  после функции `send`:
  ```ts
  function send(message: ToUi) {
      figma.ui.postMessage(message);
  }

  /** Адрес набора, сохранённый пользователем, — в окно; не сохранён — пустая строка, окно покажет адрес по умолчанию. */
  async function sendUrl() {
      const url: unknown = await figma.clientStorage.getAsync(URL_KEY);
      send({ type: "url", url: typeof url === "string" ? url : "" });
  }
  ```
- [x] 3. `figma-plugin/src/documentation.ts` — после функции `later` (перед JSDoc «Фрагменты строки по подмножеству Markdown»):
  ```ts
  /** Поле контракта, если оно строка, иначе `fallback`: поле с объектом не превращается в «[object Object]». */
  function stringOr(value: unknown, fallback: string): string {
      return typeof value === "string" ? value : fallback;
  }
  ```
  замены (имя `text` занято параметрами функций файла — `no-shadow`):
  - было `` ? `${target(items?.$ref)?.name ?? items?.type}[]` ``, стало `` ? `${target(items?.$ref)?.name ?? stringOr(items?.type, "—")}[]` ``;
  - было `return row(String(prop.name), type, String(prop.description ?? ""), prop.releaseVersions);`, стало `return row(String(prop.name), type, stringOr(prop.description, ""), prop.releaseVersions);`;
  - было `const name = String(element.name ?? (kind ? kind.name[0].toLowerCase() + kind.name.slice(1) : ""));`, стало `const name = stringOr(element.name, kind ? kind.name[0].toLowerCase() + kind.name.slice(1) : "");`;
  - было `kind?.name ?? String(element.type ?? "—"),`, стало `kind?.name ?? stringOr(element.type, "—"),`;
  - было `String(element.description ?? own ?? "—"),`, стало `stringOr(element.description, own ?? "—"),`;
  - было `const name = String(element.name ?? (target ? target.name[0].toLowerCase() + target.name.slice(1) : ""));`, стало `const name = stringOr(element.name, target ? target.name[0].toLowerCase() + target.name.slice(1) : "");`.
- [x] 4. `figma-plugin/src/samples.ts` — было:
  ```ts
              const width =
                  (
                      Object.values(
                          model as Record<
                              string,
                              { layout?: { width?: { sizing?: { fixed?: { custom?: { value?: number } } } } } }
                          >,
                      )[0]?.layout?.width?.sizing as { fixed?: { custom?: { value?: number } } } | undefined
                  )?.fixed?.custom?.value ?? 0;
  ```
  стало:
  ```ts
              const width =
                  Object.values(
                      model as Record<
                          string,
                          { layout?: { width?: { sizing?: { fixed?: { custom?: { value?: number } } } } } }
                      >,
                  )[0]?.layout?.width?.sizing?.fixed?.custom?.value ?? 0;
  ```
- [x] 5. Запустить `npm --prefix figma-plugin run format` — затем `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] 6. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0; `python3 tools/bundle.py` — код выхода 0; `npm --prefix figma-plugin run build` — `⚡ Done`
- [x] 7. Коммит «Плагин обрабатывает ошибку загрузки адреса и не выводит [object Object]»

### Задача 7: Oxlint — конфиг, скрипт, бейзлайн, шаг CI
- Создать: `figma-plugin/.oxlintrc.json`
- Изменить: `figma-plugin/package.json`, `package-lock.json`, `.github/workflows/check.yml`, 12 файлов `figma-plugin/src/*.ts` — бейзлайн

- [x] 1. Тест: не применим — конфиг и бейзлайн; проверка — `lint`.
- [x] 2. Запустить `npm --prefix figma-plugin install --save-dev --save-exact oxlint@1.99.0 oxlint-tsgolint@7.0.2009` — в `package.json` `"oxlint": "1.99.0"`, `"oxlint-tsgolint": "7.0.2009"`
- [x] 3. `figma-plugin/.oxlintrc.json`:
  ```jsonc
  {
    // Основа и исключения — docs/project/typescript/lint.md: у каждого исключения тот же ID.
    "$schema": "./node_modules/oxlint/configuration_schema.json",
    "categories": {
      "correctness": "error",
      "suspicious": "error",
      "pedantic": "error",
      "perf": "error"
    },
    "rules": {
      // TS-LINT-3: из restriction — только эти три.
      "typescript/no-explicit-any": "error",
      "typescript/no-non-null-assertion": "error",
      "complexity": ["error", { "max": 20 }],
      // TS-LINT-4
      "max-lines": ["error", { "max": 300, "skipComments": true }],
      "max-lines-per-function": ["error", { "max": 50, "skipComments": true }],
      // TS-LINT-1
      "typescript/prefer-readonly-parameter-types": "off",
      // TS-LINT-5
      "unicorn/prefer-dom-node-append": "off",
      "unicorn/require-post-message-target-origin": "off",
      // TS-LINT-6
      "unicorn/prefer-top-level-await": "off"
    },
    "overrides": [
      {
        // TS-TEST-4
        "files": ["src/**/*.test.ts"],
        "rules": {
          "typescript/no-floating-promises": [
            "error",
            { "allowForKnownSafeCalls": [{ "from": "package", "package": "node:test", "name": ["test", "describe"] }] }
          ]
        }
      },
      {
        // TS-LINT-5: окно — DOM, правила о DOM в нём действуют.
        "files": ["src/ui.ts"],
        "rules": {
          "unicorn/prefer-dom-node-append": "error",
          "unicorn/require-post-message-target-origin": "error"
        }
      }
    ],
    // TS-LINT-7
    "ignorePatterns": ["src/render.ts"]
  }
  ```
  `figma-plugin/package.json`, `scripts` — после `format:check`:
  ```json
      "format:check": "oxfmt --check 'src/**/*.ts'",
      "lint": "oxlint --type-aware --deny-warnings --report-unused-disable-directives src"
  ```
- [x] 4. Запустить `npm --prefix figma-plugin run lint` — падает: `src/<файл>.ts:<строка>:<столбец>: error …` по 12 файлам, `render.ts` среди них нет; `src/code.ts:20` `no-floating-promises` и `documentation.ts` `no-base-to-string` — нет (исправлены в задаче 6)
- [x] 5. Скрипт бейзлайна — Write во временную папку сессии `<временная папка>/baseline.mjs` (в репозиторий не идёт):
  ```js
  // Бейзлайн Oxlint (TS-LINT-2): перед строкой с замечаниями — `// oxlint-disable-next-line <правила> -- бейзлайн`,
  // замечание `max-lines` — `/* oxlint-disable max-lines -- бейзлайн */` первой строкой файла: Oxlint ставит его на конец
  // файла. Запуск из корня репозитория: node <путь>/baseline.mjs figma-plugin
  import { spawnSync } from "node:child_process";
  import { readFileSync, writeFileSync } from "node:fs";
  import { join, resolve } from "node:path";

  const root = process.argv[2];
  const run = spawnSync(join(root, "node_modules/.bin/oxlint"), ["--type-aware", "-f", "json", "src"], {
      cwd: root,
      encoding: "utf8",
      maxBuffer: 64 * 1024 * 1024,
  });
  const report = JSON.parse(run.stdout);

  /** `eslint(no-shadow)` → `no-shadow`, `typescript(no-unsafe-type-assertion)` → `typescript/no-unsafe-type-assertion`. */
  function ruleName(code) {
      const [, plugin, rule] = code.match(/^([\w-]+)\((.+)\)$/u);
      return plugin === "eslint" ? rule : `${plugin}/${rule}`;
  }

  /** Файл → строка → правила; строка 0 — весь файл. */
  const byFile = new Map();
  for (const diagnostic of report.diagnostics) {
      const rule = ruleName(diagnostic.code);
      // Подавление Oxlint сверяет с первой меткой, кроме consistent-function-scoping: там первая — внешняя функция, а
      // подавляется вторая — вложенная.
      const label = rule === "unicorn/consistent-function-scoping" ? diagnostic.labels.at(-1) : diagnostic.labels[0];
      const line = rule === "max-lines" ? 0 : label.span.line;
      const lines = byFile.get(diagnostic.filename) ?? new Map();
      lines.set(line, new Set([...(lines.get(line) ?? []), rule]));
      byFile.set(diagnostic.filename, lines);
  }

  for (const [filename, lines] of byFile) {
      const path = resolve(root, filename);
      const text = readFileSync(path, "utf8").split("\n");
      for (const line of [...lines.keys()].toSorted((a, b) => b - a)) {
          const rules = [...lines.get(line)].toSorted().join(", ");
          if (line === 0) {
              text.unshift(`/* oxlint-disable ${rules} -- бейзлайн */`);
          } else {
              const indent = text[line - 1].match(/^\s*/u)[0];
              text.splice(line - 1, 0, `${indent}// oxlint-disable-next-line ${rules} -- бейзлайн`);
          }
      }
      writeFileSync(path, text.join("\n"));
      console.log(`${filename}: ${[...lines.values()].reduce((sum, rules) => sum + rules.size, 0)} замечаний`);
  }
  ```
- [x] 6. Запустить `node <временная папка>/baseline.mjs figma-plugin` — 12 строк `src/<файл>.ts: N замечаний`, в сумме ≈ 301 (опыт при плане: `documentation.ts` 73, `presets.ts` 46, `checklist.ts` 38, `components.ts` 37, `foundation.ts` 34, `ui.ts` 31, `samples.ts` 14, `defaults.ts` 13, `code.ts` 7, `imports.ts` 4, `bundle.ts` 3, `ids.ts` 1)
- [x] 7. Запустить `npm --prefix figma-plugin run format` — oxfmt переносит часть комментариев бейзлайна
- [x] 8. Запустить `npm --prefix figma-plugin run lint` — ожидаемо одно расхождение после переноса: `documentation.ts` в методе `grid` — `error typescript(no-unsafe-type-assertion)` на строке `(example.demo ? … ) as Model;` и `Unused oxlint-disable directive` над `const preview =`. Правка — было:
  ```ts
              // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- бейзлайн
              const preview =
                  // oxlint-disable-next-line typescript/no-non-null-assertion, typescript/strict-boolean-expressions -- бейзлайн
  ```
  стало:
  ```ts
              const preview =
                  // oxlint-disable-next-line typescript/no-non-null-assertion, typescript/no-unsafe-type-assertion, typescript/strict-boolean-expressions -- бейзлайн
  ```
  Другие расхождения того же вида (замечание без подавления и `Unused oxlint-disable directive` рядом) — так же: правила переносятся в комментарий прямо над строкой замечания, лишний комментарий удаляется; ⚠️ в «Прогрессе», если такие были
- [x] 9. Запустить `npm --prefix figma-plugin run lint` — код выхода 0, вывода oxlint нет; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run typecheck` — код выхода 0; `npm --prefix figma-plugin run build` — `⚡ Done`
- [x] 10. `.github/workflows/check.yml`, шаг «Плагин Figma» — было:
  ```yaml
            npm run format:check
            npm run build
  ```
  стало:
  ```yaml
            npm run format:check
            npm run lint
            npm run build
  ```
- [x] 11. Коммит «Oxlint с бейзлайном проверяет код плагина»

### Задача 8: правила Oxlint TS-LINT, TS-TEST-4, строки TS-FMT и TS-LINT в README раздела, команда `lint` в оглавлении
- Создать: `docs/project/typescript/lint.md`
- Изменить: `docs/project/typescript/README.md` — таблица файлов, основа, бейзлайн, проверка
- Изменить: `docs/project/typescript/testing.md` — TS-TEST-4
- Изменить: `docs/project/README.md` — команда `lint`

- [x] 1. Тест: не применим — документация.
- [x] 2. `docs/project/typescript/lint.md`:
  ````markdown
  # Правила Oxlint — TS-LINT

  Формат правил, основа и бейзлайн — [README.md](README.md).

  ### TS-LINT-1. Параметры не обязаны быть `readonly`
  Почему: Figma API меняет переданные узлы — `appendChild`, свойства, — а `prefer-readonly-parameter-types` требует `readonly`-тип каждого параметра ([prefer-readonly-parameter-types](https://oxc.rs/docs/guide/usage/linter/rules/typescript/prefer-readonly-parameter-types.html)): в коде плагина около 520 срабатываний без пользы.
  Проверка: `typescript/prefer-readonly-parameter-types` — `off` в `.oxlintrc.json`
  ```ts
  // Разрешено
  function place(frame: FrameNode, child: SceneNode) {
      frame.appendChild(child);
  }

  // Запрещено — обёртка ради правила
  function place(frame: Readonly<FrameNode>, child: Readonly<SceneNode>) {
  ```

  ### TS-LINT-2. `oxlint-disable` — с правилом и причиной после `--`
  Почему: комментарий без правила глушит все правила строки, а без причины следующий читатель не знает, можно ли его снять; текст после `--` Oxlint не читает ([Inline configuration comments](https://oxc.rs/docs/guide/usage/linter/config.html)). Причина `бейзлайн` — только у комментариев, поставленных при подключении Oxlint ([README.md](README.md#бейзлайн)): ради нового кода бейзлайн не пополняется.
  Проверка: `--report-unused-disable-directives` с `--deny-warnings` (ненужный комментарий роняет `lint`) + ревью (правило и причина)
  ```ts
  // Разрешено
  // oxlint-disable-next-line no-await-in-loop -- Figma строит страницы по одной: параллельные правки документа конфликтуют
  await page.loadAsync();

  // Запрещено — без правила, без причины, новый бейзлайн
  // oxlint-disable-next-line
  // oxlint-disable-next-line no-await-in-loop
  // oxlint-disable-next-line no-await-in-loop -- бейзлайн
  ```

  ### TS-LINT-3. `.oxlintrc.json` не ослабляет основу
  Почему: выключенное в конфиге правило прячется во всех файлах и для нового кода, а бейзлайн держит находки по строкам и только уменьшается. Правило выключается или ослабляется только исключением с ID в этом файле. Из `restriction` включены три правила: `typescript/no-explicit-any`, `typescript/no-non-null-assertion` и `complexity` с порогом 20 — порог ESLint по умолчанию ([complexity](https://oxc.rs/docs/guide/usage/linter/rules/eslint/complexity.html)).
  Проверка: ревью
  ```jsonc
  // Разрешено — исключение с ID
  // TS-LINT-6
  "unicorn/prefer-top-level-await": "off"

  // Запрещено — правило выключено без исключения
  "no-await-in-loop": "off"
  ```

  ### TS-LINT-4. Размеры функций и файлов — без комментариев
  Почему: JSDoc и комментарии бейзлайна не делают код длиннее для чтения; без `skipComments` бейзлайн сам выталкивал функции за порог. Пороги — по умолчанию: 300 строк в файле, 50 в функции ([max-lines](https://oxc.rs/docs/guide/usage/linter/rules/eslint/max-lines.html), [max-lines-per-function](https://oxc.rs/docs/guide/usage/linter/rules/eslint/max-lines-per-function.html)).
  Проверка: `max-lines`, `max-lines-per-function` с `skipComments: true` в `.oxlintrc.json`
  ```ts
  // Разрешено — длинный JSDoc не считается
  /**
   * …20 строк описания…
   */
  function layout() { /* 45 строк кода */ }

  // Запрещено — 60 строк кода в одной функции
  function layout() { /* 60 строк кода */ }
  ```

  ### TS-LINT-5. Правила DOM не действуют в основном потоке
  Почему: основной поток работает с узлами Figma, а не с DOM: `unicorn/prefer-dom-node-append` требует `append()`, а у узлов Figma есть только `appendChild()`; `unicorn/require-post-message-target-origin` — о `window.postMessage`, где без адреса сообщение уходит любому окну, а у `figma.ui.postMessage` получатель один — окно плагина. В окне (`src/ui.ts`) — DOM, и правила действуют.
  Проверка: оба правила `off` в `rules` и `error` в `overrides` для `src/ui.ts` в `.oxlintrc.json`
  ```ts
  // Разрешено — основной поток
  frame.appendChild(text);

  // Запрещено — окно
  list.appendChild(item);
  ```

  ### TS-LINT-6. Top-level await не требуется
  Почему: сборка `build.mjs` выпускает основной поток и окно в формате iife, а в нём esbuild не поддерживает top-level await ([esbuild: Top-level await](https://esbuild.github.io/content-types/#top-level-await)); `unicorn/prefer-top-level-await` требовал бы невозможного.
  Проверка: `unicorn/prefer-top-level-await` — `off` в `.oxlintrc.json`
  ```ts
  // Разрешено
  sendUrl().catch(() => {
      send({ type: "url", url: "" });
  });

  // Запрещено — не собирается в iife
  await sendUrl();
  ```

  ### TS-LINT-7. `render.ts` не проверяется
  Почему: старая отрисовка заменяется новой целиком; приводить её к правилам — работа, которая уйдёт вместе с файлом. Исключение снимается вместе с удалением файла.
  Проверка: `ignorePatterns` в `.oxlintrc.json`
  ```jsonc
  // Разрешено — пока файл есть
  "ignorePatterns": ["src/render.ts"]

  // Запрещено — исключение нового файла
  "ignorePatterns": ["src/render.ts", "src/layout.ts"]
  ```
  ````
- [x] 3. `docs/project/typescript/testing.md` — в конец:
  ````markdown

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
  ````
- [x] 4. `docs/project/typescript/README.md` — в таблицу «Файлы» после строки `TS-TEST`:
  ```markdown
  | `TS-FMT` | [formatting.md](formatting.md) | форматтер, отступ и ширина строки, JSDoc |
  | `TS-LINT` | [lint.md](lint.md) | исключения Oxlint, `oxlint-disable`, `.oxlintrc.json` |
  ```
  после таблицы «Файлы» — разделы:
  ```markdown
  ## Основа — категории Oxlint

  Действуют все правила Oxlint категорий `correctness`, `suspicious`, `pedantic` и `perf` с учётом типов (`--type-aware`, oxlint-tsgolint) и плагины по умолчанию — `eslint`, `typescript`, `unicorn`, `oxc`. Что ловит правило и почему — на его странице в [документации Oxlint](https://oxc.rs/docs/guide/usage/linter/rules.html). Категории `style`, `restriction` и `nursery` не включены: в `style` — правила взаимоисключающих вкусов (`func-style`, `one-var`, `no-ternary`), `restriction` запрещает возможности языка целиком, `nursery` — правила в разработке. Здесь — только решения проекта: исключения, настройки и правила ревью. У каждого — ID, и тот же ID стоит в комментарии `.oxlintrc.json`.

  Версии `oxlint`, `oxlint-tsgolint` и `oxfmt` закреплены точно в `figma-plugin/package.json`: новая версия добавляет правила в категории и меняет формат, поэтому обновляется отдельной правкой вместе с форматированием и бейзлайном.
  ```
  после раздела «Формат правила» — раздел:
  ```markdown
  ## Бейзлайн

  Бейзлайн — комментарии `// oxlint-disable-next-line <правила> -- бейзлайн` и `/* oxlint-disable max-lines -- бейзлайн */` первой строкой файла, поставленные разовым скриптом при подключении Oxlint. Он держит находки (правило + строка), а не файлы: новое нарушение в другой строке или другого правила ловится. Бейзлайн только уменьшается: исправил нарушение — `lint` падает на `Unused oxlint-disable directive`, пока ненужный комментарий не убран; ради нового кода бейзлайн не пополняется (TS-LINT-2).
  ```
  в «Формат правила» — было «`typecheck`, `node --test` или `ревью`», стало «правило Oxlint, `typecheck`, `node --test`, `oxfmt` или `ревью`»; в таблицу «Проверка» после строки `node --test`:
  ```markdown
  | `npm --prefix figma-plugin run format:check` | `All matched files use the correct format.` | `Format issues found in above <N> files.` — исправить: `npm --prefix figma-plugin run format` |
  | `npm --prefix figma-plugin run lint` | код выхода 0, вывода oxlint нет | `src/<файл>.ts:<строка>:<столбец>: error <правило>: <сообщение>` или `warning: Unused oxlint-disable directive` |
  ```
- [x] 5. `docs/project/README.md` — строка кода TypeScript: «Запусти» — было `` `typecheck`, `format`, `format:check` ``, стало `` `typecheck`, `format`, `format:check`, `lint` ``; в «Командах» после `npm --prefix figma-plugin run format:check`:
  ```sh
  npm --prefix figma-plugin run lint
  ```
- [x] 6. Коммит «Правила Oxlint для TypeScript»

### Приёмка
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — `⚡ Done`
- [x] Что даёт этот PR — проверено: временно удалить одну строку `-- бейзлайн` в `ids.ts` — `lint` падает на `require-unicode-regexp`; вернуть
- [x] Крайние случаи: временно добавить `// oxlint-disable-next-line no-shadow -- бейзлайн` над строкой без замечаний — `lint` падает на `Unused oxlint-disable directive`; убрать. Пробный `src/probe.test.ts` с `test(…)` (как в приёмке PR 1) — `lint` без `no-floating-promises`; файл удалить
- [x] Проверка в Figma по `docs/project/figma/check.md` — до слияния, сценарий — в «Вручную» PR: `python3 tools/bundle.py`, `npm --prefix figma-plugin run build`, плагин из `figma-plugin/manifest.json`; при запуске поле «Адрес набора» показывает сохранённый адрес, без сохранённого — пусто, «Загрузить с GitHub» грузит набор по адресу по умолчанию; пять кнопок сборки — без ошибок; на страницах документации в таблицах свойств и вариантов нет «[object Object]», имена, типы и описания — как на `dev` — ✋ вручную: не автоматизируется, проверяет человек
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам; CI PR зелёный
- [x] Документация: `docs/project/typescript/` — правила TS-TEST-1…4, TS-FMT-1…3, TS-LINT-1…7; ID в комментариях `.oxlintrc.json` совпадают с `lint.md`

## Открыто
- нет

## После завершения
- #454: с первым тестом — `&& tsc -p tsconfig.test.json` в `typecheck`, скрипт `test`, шаг CI; с удалением `render.ts` — снять `ignorePatterns` в `.oxfmtrc.json` и `.oxlintrc.json`, правило TS-LINT-7 и абзац о `render.ts` в TS-FMT-2.
