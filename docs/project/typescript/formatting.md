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
