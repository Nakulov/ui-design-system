# Код и тесты TypeScript

Правила кода и тестов TypeScript плагина Figma (`figma-plugin/`). В банке стандартов TypeScript нет — правила здесь. Читают:
- человек — когда пишет код плагина и проводит ревью;
- агент, который пишет код, — перед правкой файлов `figma-plugin/src/*.ts`;
- агенты ревью — когда проверяют код и тесты плагина.

## Файлы

| Префикс ID | Файл | О чём |
|------------|------|-------|
| `TS-TEST` | [testing.md](testing.md) | запуск, раскладка и границы тестов |
| `TS-FMT` | [formatting.md](formatting.md) | форматтер, отступ и ширина строки, JSDoc |
| `TS-LINT` | [lint.md](lint.md) | исключения Oxlint, `oxlint-disable`, `.oxlintrc.json` |

## Основа — категории Oxlint

Действуют все правила Oxlint категорий `correctness`, `suspicious`, `pedantic` и `perf` с учётом типов (`--type-aware`, oxlint-tsgolint) и плагины по умолчанию — `eslint`, `typescript`, `unicorn`, `oxc`. Что ловит правило и почему — на его странице в [документации Oxlint](https://oxc.rs/docs/guide/usage/linter/rules.html). Категории `style`, `restriction` и `nursery` не включены: в `style` — правила взаимоисключающих вкусов (`func-style`, `one-var`, `no-ternary`), `restriction` запрещает возможности языка целиком, `nursery` — правила в разработке. Здесь — только решения проекта: исключения, настройки и правила ревью. У каждого — ID, и тот же ID стоит в комментарии `.oxlintrc.json`.

Версии `oxlint`, `oxlint-tsgolint` и `oxfmt` закреплены точно в `figma-plugin/package.json`: новая версия добавляет правила в категории и меняет формат, поэтому обновляется отдельной правкой вместе с форматированием и бейзлайном.

## Формат правила

Тот же, что у кодстайла банка: ID `TS-<РАЗДЕЛ>-<N>`, «Почему», «Проверка», примеры «Запрещено» и «Разрешено» в одном блоке. «Проверка» — правило Oxlint, `typecheck`, `node --test`, `oxfmt` или `ревью`. Причина правила ревью — со ссылкой на источник: Google TypeScript Style Guide, документация инструмента. Номер удалённого правила не переиспользуется.

Замечание ревью ссылается на ID: «нарушено TS-TEST-2».

## Бейзлайн

Бейзлайн — комментарии `// oxlint-disable-next-line <правила> -- бейзлайн` и `/* oxlint-disable max-lines -- бейзлайн */` первой строкой файла, поставленные разовым скриптом при подключении Oxlint. Он держит находки (правило + строка), а не файлы: новое нарушение в другой строке или другого правила ловится. Бейзлайн только уменьшается: исправил нарушение — `lint` падает на `Unused oxlint-disable directive`, пока ненужный комментарий не убран; ради нового кода бейзлайн не пополняется (TS-LINT-2).

## Проверка

Команды — из корня репозитория.

| Команда | Успех | Падение |
|---------|-------|---------|
| `npm --prefix figma-plugin run typecheck` | код выхода 0, вывода `tsc` нет | `src/<файл>.ts(<строка>,<столбец>): error TS<код>: <сообщение>` |
| `node --test 'figma-plugin/src/**/*.test.ts'` | `ℹ fail 0` | `✖ <имя теста>` и `ℹ fail <N>` |
| `npm --prefix figma-plugin run format:check` | `All matched files use the correct format.` | `Format issues found in above <N> files.` — исправить: `npm --prefix figma-plugin run format` |
| `npm --prefix figma-plugin run lint` | код выхода 0, вывода oxlint нет | `src/<файл>.ts:<строка>:<столбец>: error <правило>: <сообщение>` или `warning: Unused oxlint-disable directive` |
