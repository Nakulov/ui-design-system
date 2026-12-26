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
