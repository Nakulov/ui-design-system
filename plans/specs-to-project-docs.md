# Спецификации разобраны в docs/project

**Цель:** у каждого факта из `specifications/` одно место: README сущности, справочник в `docs/project/` или код; папки `specifications/` нет.
**Архитектура:** раздел спецификации переносится целиком за один PR — новое место, удаление старого, все ссылки. Справочник разложен по видам работы: `contracts/`, `figma/`, `architecture/`. JSON-схемы лежат в `schemas/`.
**Стек:** Markdown, JSON Schema 2020-12, Python (`tools/`), TypeScript (`figma-plugin/`, только комментарии).

---

## Ограничения
- Не трогать: `check_changelog_entries` в `tools/validate.py`, `contracts/**/changelog.json`, ключи `bundleFormat` и `schemaFormat` в `spec-versions.json` — их судьбу решает #284. Ссылки на разделы в сообщениях `check_changelog_entries` правятся.
- Не трогать: контракты `contracts/**/*.json`, `themes/`, `figma/presets/`, `figma/documentation/`, `screens/` — формат данных и вид в Figma не меняются.
- TypeScript — только комментарии и строки сообщений, логика не меняется.
- Проверка чеклиста — без теста `pytest`: тестов Python в проекте нет, их подключает отдельная задача.
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: шесть спецификаций (3702 строки) и `assets/images/README.md` разобраны, четыре схемы переехали в `schemas/`, версии документов и сверка чеклиста с Markdown удалены.
- Какую проблему решает, что даёт: источников правил два, и они повторяют друг друга (`component-model.md`, раздел 13 ↔ README `Badge`). После задачи место одно, а агент читает файл своей работы, а не документ в тысячу строк.
- Как встраивается: дополняет `docs/project/` из #275, точка входа — `docs/project/README.md`.
- Критерии цели:
  - папки `specifications/` нет;
  - поиск не находит `specifications/`, имён шести файлов и ссылок «раздел N» нигде, кроме `plans/`;
  - задание `check` зелёное в каждом PR;
  - `build/bundle.json` до и после совпадает, кроме `source` и `texts`, а в PR 1 и PR 2 — ещё `specVersions` и `checklist`;
  - в каждом PR есть таблица «старый раздел → куда перенесён или почему удалён»;
  - открытые вопросы спецификаций показаны пользователю списком.

## Контекст
- Задействованные файлы:
  - `specifications/component-model.md` (782), `schema-format.md` (1024), `figma-mapping.md` (1111), `bundle-format.md` (218), `figma-documentation.md` (337), `documentation-manifest.md` (230) — что разбираем;
  - `tools/validate.py:59-75` — схемы, `SPECS`, `VERSION_RE`; `:293-330` — `checklist_spec`, `check_checklist`; `:1529-1553` — `check_spec_versions`, `check_spec_bumps`; `:1612-1622` — вызовы;
  - `tools/idea.py:52-55` — пути схем; `tools/contracts.py:113-118` — `load_registry`;
  - `figma-plugin/src/*.ts` — около 170 строк со ссылками «раздел N».
- Паттерны: формат правила с ID — `docs/project/contracts/README.md`; справочник без ID — `docs/project/figma/plugin.md`.
- Номера строк — по коммиту `4c0920d`. После первых PR строки сдвигаются: место ищется по заголовку раздела или тексту.
- Зависимости: `python3 -m pip install -r tools/requirements.txt` (на машине пользователя `ruff` не установлен), Node из `figma-plugin/.nvmrc`, `npm --prefix figma-plugin ci`.
- Набор плагина (`tools/bundle.py`) берёт из README сущностей все разделы в поле `texts`, но страница Figma рисует только «Рекомендации по использованию». Поэтому недостающее дописывается в «Варианты» и «Ограничения и открытые вопросы»: вид страниц не меняется.

## Структура файлов
Карта пакетов не нужна: пакетов и модулей кода план не создаёт.

Справочник контрактов:
- Создать: `docs/project/contracts/format.md` — формат контракта и запись значений
- Создать: `docs/project/contracts/values.md` — файлы значений и темы
- Создать: `docs/project/contracts/release.md` — статусы платформ и журнал изменений
- Изменить: `docs/project/contracts/files.md` — раскладка каталога сущности, образцы, README
- Изменить: `docs/project/contracts/model.md:88` — правила CTR-MODEL-7…9
- Изменить: `docs/project/contracts/README.md`, `samples.md`, `new-component.md` — ссылки

Справочник Figma:
- Создать: `docs/project/figma/checklist.md` — статус `figma` и данные чеклиста
- Создать: `docs/project/figma/documentation.md` — страницы документации в Figma
- Создать: `docs/project/figma/manifest.md` — формат `docs.json`
- Изменить: `docs/project/figma/mapping.md` — какой объект Figma соответствует сущности и свойству
- Создать: `docs/project/figma/figma-json.md` — формат `figma.json`
- Создать: `docs/project/figma/update.md` — обновление библиотеки на месте
- Создать: `docs/project/figma/render.md` — отрисовка модели слоями
- Изменить: `docs/project/figma/presets.md` — что такое пресет, описание, сборка
- Изменить: `docs/project/figma/README.md`, `check.md` — ссылки

Набор и устройство:
- Создать: `docs/project/architecture/bundle.md` — формат набора плагина
- Изменить: `docs/project/architecture/README.md`, `figma-plugin.md`, `docs/project/README.md`, `README.md`

Схемы и код:
- Перенести: `specifications/*.schema.json` → `schemas/`
- Создать: `schemas/releaseChecklist.schema.json` — структура пунктов чеклиста
- Изменить: `tools/validate.py`, `tools/idea.py`, `tools/contracts.py`, `.idea/jsonSchemas.xml`, `spec-versions.json`, `.github/workflows/check.yml`, `figma/releaseChecklist.json`
- Изменить (только ссылки): `tools/bundle.py`, `samples.py`, `presets.py`, `sync.py`, `validate_model.py`, `figma-plugin/package.json`, `figma-plugin/src/*.ts`

README сущностей:
- Изменить: `contracts/core/{component,appearance,layout,padding,event}/README.md`, `contracts/components/{container,text,image,pressable,textField,scrollList}/README.md`, `contracts/foundation/icon/README.md`, `assets/images/README.md`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — «разобрать по источникам».
- Решения:
  - раскладка — файл на вид работы: иначе ради пресета открывают документ почти на тысячу строк;
  - ссылка — файл и название раздела, без номеров: номер неоднозначен — «раздел 11.2» в `validate.py:261` и `:524` это разные файлы;
  - версии документов сняты, `bundleFormat` и `schemaFormat` повышаются вручную: забытое повышение CI больше не ловит;
  - пункты чеклиста хранит только `figma/releaseChecklist.json`, его проверяет схема;
  - документация в Figma делится на `documentation.md` и `manifest.md`: вместе больше 300 строк.
- Изменено при плане:
  - 13 PR вместо ≈ 10 (пользователь согласился 2026-12-17): две пары тем не проходят в лимит 20 файлов;
  - `build/bundle.json` отличается ещё полем `texts` и текстами пунктов 3 и 6 чеклиста: в них стояли номера разделов;
  - PR с документацией в Figma идут раньше контрактов: так на неё ссылается меньше новых файлов.
- Как вписывается в систему: `validate.py`, `sync.py` и плагин работают как раньше, меняются пути схем и тексты сообщений.
- Обратная совместимость: не нужна — спецификации читают только люди и агенты этого репозитория.
- Запасной: нет — при расхождении набора или лимита блок останавливается, решает пользователь.
- Отклонено: перенести как есть — повторы остаются; всё правилами с ID — справочные таблицы ничего не запрещают; сначала #284 — она не погрумлена.

## Технические детали

### Порядок переноса раздела (П1–П7)
Его выполняет каждая задача переноса. Текст берётся из файла в текущей ветке, а не из `4c0920d`: прошлые PR уже поправили в нём ссылки.

- **П1. Текст** — дословно, вместе с таблицами, примерами и причинами, если карта разделов не говорит иначе. Номер из заголовка убирается, уровень заголовков — по карте.
- **П2. Удаляется при переносе:** строки «Статус» и «Версия», разделы «Назначение», «Открытые вопросы» и «Не определено на этом этапе», фразы о будущем формата («будут уточняться по мере развития», «будут вводиться по мере необходимости», «на первом этапе»). Факт внутри такой фразы остаётся.
- **П3. Ссылки в Markdown:** раздел уже перенесён — ссылка с якорем, например `[Описание пресета](../figma/presets.md#описание-пресета)`; раздел ещё в спецификации — `specifications/figma-mapping.md`, раздел 10.2, как в исходном тексте. Его заменит PR, который перенесёт этот раздел.
- **П4. Ссылки в коде, схемах и сообщениях** — путь от корня и название: `docs/project/figma/presets.md, «Описание пресета»`. На README сущности — `contracts/components/pressable/README.md, «Варианты»`. Голое «(раздел 10.2)» сначала относится к своей спецификации по соседним строкам файла, затем заменяется так же. В одной функции со многими одинаковыми ссылками полный путь — в докстринге, в сообщениях пользователю — всегда полный.
- **П5. Номера правил** («правило 8») из ссылок убираются. Правило с отдельным заголовком в карте — ссылка на этот заголовок.
- **П6. Старый раздел удаляется** вместе с заголовком; остальные разделы спецификации не перенумеровываются.
- **П7. Ссылки на перенесённый раздел** правятся во всех файлах, включая оставшиеся спецификации. Найти: `git grep -nE "<имя спецификации>|раздел[^ ]* <номер>" -- . ':!plans'`; ссылка бывает разорвана переносом строки. Ссылка на удалённый текст убирается.

Строка `*.py` длиннее 120 символов — перенос, а не новый `noqa`.

### Карта разделов
`C/` — `docs/project/contracts/`, `F/` — `docs/project/figma/`, `A/` — `docs/project/architecture/`.

**`bundle-format.md` → `A/bundle.md`**

| Раздел | Куда |
|---|---|
| 1 | вводный абзац `A/bundle.md`: что такое набор, производный файл, ссылки уже разрешены |
| 2 | «Идентификаторы» |
| 3 | «Структура» |
| 3.1 … 3.13 | подразделы «Структуры» с теми же названиями: «Контракты», «Значения», «Образцы», «Символы», «Тексты», «Отображение в Figma», «Элементы оформления документации», «Манифесты документации», «Демо-экраны», «Журналы изменений», «Источник», «Чеклист готовности», «Пресеты» |
| 4, 5, 6 | «Совместимость», «Сборка», «Доставка» |
| 7 | удалён, вопрос — в списке открытых |

**`figma-documentation.md` → `F/documentation.md`**

| Раздел | Куда |
|---|---|
| 1 | удалён: вводная фраза — одна строка |
| 2 | «Источники и ответственность» |
| 3 | «Страница сущности» |
| 3.1 … 3.5 | «Страницы foundation», «Описание системы и порядок страниц», «Страницы core», «Страницы компонентов», «Release Checklist» |
| 4 | «Типы секций» |
| 5 | «Библиотека оформления» |
| 6, 7 | «Примеры»; из 7 — только пункты, которых нет в разделах выше (Anatomy — статическая схема; рекомендации не из контракта утверждаются до записи в README) |
| 8 | «Синхронизация» |
| 9 | первый пункт — в «Источники и ответственность»; второй удалён: проверяет `validate.py`; третий удалён: версий нет |
| 10 | удалён, вопросы — в списке открытых |

**`documentation-manifest.md` → `F/manifest.md`**

| Раздел | Куда |
|---|---|
| 1 | вводный абзац: манифест описывает содержание, а не слои; контракт не копирует |
| 2, 3 | «Структура», «Поля верхнего уровня» |
| 4, 4.1, 4.2, 4.3 | «Секции», «Источники текстов», «Секции по видам сущностей», «Именование» |
| 5, 5.1, 5.2 | «Примеры», «Примеры компонентов», «Демонстрации» |
| 6 | удалён: пункты 1 и 2 проверяет `validate.py`, требования стоят в «Поля верхнего уровня» и «Примеры»; пункт 3 — в «Источники текстов» |
| 7 | «Идентификаторы» |
| 8 | удалён: источник — `check_manifests` |
| 9 | удалён, вопросы — в списке открытых |

**`component-model.md` → README сущностей**

| Раздел | Куда |
|---|---|
| 1 | удалён: повтор `contracts/core/component/README.md`, «Назначение» |
| 2 | `C/model.md`, CTR-MODEL-7…9 |
| 3 | удалён: повтор таблицы полей в README `Component`, «Варианты» |
| 4 | README `Layout`, «Варианты» |
| 5 | README `Component`, «Поле `id`» |
| 6, 7, 8 | README `Padding`, `Event`, `Appearance`, «Варианты» |
| 9 | README `Container`, «Варианты» |
| 10, 11 | README `Text`, `Image`, «Варианты» |
| 13 | удалён: повтор README `Badge`, сверено по пунктам при плане; README `Badge` не меняется |
| 12 | README `Component`, «Индикаторы» |
| 14, 15, 16 | README `Pressable`, `TextField`, `ScrollList`, «Варианты» |
| 17 | удалён, вопросы — в списке открытых |

**`schema-format.md`**

| Раздел | Куда |
|---|---|
| 1 | удалён: вводная фраза — одна строка |
| 2 | `C/format.md`, «Принципы» |
| 3 | `C/format.md`, «Структура контракта» |
| 4, 4.1 … 4.5 | `C/format.md`, «Типы»: «Примитивные типы», «Составные типы», «Независимость от платформ», «Перечисления», «Запись значений» |
| 5, 5.1, 5.2 | `C/format.md`, «Свойства»: «Массивы», «Компоненты и базовая модель» |
| 6, 7, 10 | `C/format.md`, «Ссылки на другие контракты», «Композиция типов», «Именование» |
| 8, 8.1 … 8.5 | `C/release.md`, «Поддержка платформ»: «Платформы», «Статусы», «Версии реализации», «Уровни применения», «Наследование статусов» |
| 9 | `C/values.md`, вводный абзац |
| 9.1 … 9.4 | `C/values.md`, «Файл значений», «Правила величин», «Алиасы», «Темы» |
| 11.1, правила 1–7 | `C/files.md`, «Структура каталогов» |
| 11.1, правило 8 | `C/files.md`, «Образцы» |
| 11.1, правило 9 | `C/files.md`, «Данные плагина Figma» |
| 11.2 | `C/files.md`, «README сущности» |
| 11.3 | `C/release.md`, «Версии форматов» |
| 11.4 | `C/release.md`, «Журнал изменений» |
| 12 | удалён: источник — `tools/validate.py`; требования без другого места — задача 11 |
| 13 | удалён, вопросы — в списке открытых |

**`figma-mapping.md`**

| Раздел | Куда |
|---|---|
| 1 | `F/mapping.md`, вводный абзац с таблицей двух задач плагина |
| 2 | `F/mapping.md`, «Ответственность» |
| 3, 3.1 … 3.5 | `F/mapping.md`, «Соответствие сущностей»: «Foundation-сущности», «Компоненты», «Коллекции режимов компонента», «Контейнер, Pressable и ScrollList», «Состояния оформления» |
| 4, 4.1, 4.2, 4.3 | `F/mapping.md`, «Отображение свойств»: «Правила отображения», «Режимы вместо variant», «Свойства базовой модели» |
| 5 | `F/mapping.md`, «Variant в Component Set» |
| 6, 6.1, 6.2, 6.3 | `F/figma-json.md`, «Файл Figma-компонента», «Переопределения свойств», «Образцы», «Файл foundation-сущности» |
| 7, правила 1, 2, 4–7, 9 и первый абзац правила 3 | `F/update.md`, «Правила» |
| 7, правило 3, второй абзац | `F/update.md`, «Переименование значения variant» |
| 7, правило 8 | `F/update.md`, «Места слоёв» |
| 7, правило 10 | `F/update.md`, «Переход Component ↔ Component Set» |
| 7, правило 11 | `F/update.md`, «Метка сборки» |
| 7.1 | `F/update.md`, «Идентификация объектов» |
| 8.1, 8.4, 8.5 | `F/checklist.md`, «Значение статуса», «Сброс статуса», «Данные чеклиста» |
| 8.2, 8.3 | удалены: источник — `figma/releaseChecklist.json`; причины исключений — `F/checklist.md`, «Почему пункты отличаются» |
| 9 | удалён: источник — `tools/validate.py` и плагин; сверка по пунктам — задача 13 |
| 10 | `F/render.md`, вводный абзац |
| 10.1, 10.3 … 10.8 | `F/render.md`, «Общие правила», «Контейнер», «Изображение», «Текст с символами», «Pressable», «Поле ввода», «Список» |
| 10.2 без правила 4 | `F/render.md`, «Базовая модель» |
| 10.2, правило 4 | `F/render.md`, «Слои индикаторов» |
| 11 | `F/presets.md`, «Что такое пресет» |
| 11.1, 11.2, 11.3 | `F/presets.md`, «Правила пресета», «Описание пресета», «Сборка плагином» |
| 12 | удалён, вопросы — в списке открытых |

### Приёмка каждого блока
- **Набор «до»** собирается первым шагом блока, до правок: `python3 tools/bundle.py --out build/before-288.json`.
- **Сравнение набора** — команда `python3 -c "import json…"` в «Приёмке» блока, после сборки `python3 tools/bundle.py`. Ключи отличаются — печатает их и выходит с кодом 1. В PR 1 допускается ещё отличие `specVersions`, в PR 2 — `checklist`.
- **Ссылки и якоря** — команда `python3 -c "import re…"` в «Приёмке»: печатает битые ссылки `docs/project/`, `contracts/` и `assets/` и выходит с кодом 1.
- **Число файлов** — команда `test $(git diff …)` в «Приёмке»: коммиты блока против long-ветки, без удалённых файлов и плана. Больше 20 — остановиться и спросить.
- **Текст PR** — строки таблицы берутся из карты разделов. В PR 1 раздел один — 11.3 `schema-format.md`, переписан на месте.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: код читает схемы из `schemas/`
  - [x] Задача 1: проверки версий документов сняты
  - [x] Задача 2: схемы в `schemas/`
  - [x] Приёмка
- PR 2: чеклист готовности проверяется схемой
  - [x] Задача 3: схема и проверка чеклиста, `figma/checklist.md`
  - [x] Приёмка
- PR 3: формат набора описан в `architecture/bundle.md`
  - [x] Задача 4: перенос `bundle-format.md`
  - [x] Приёмка
- PR 4: страницы документации описаны в `figma/documentation.md`
  - [x] Задача 5: перенос `figma-documentation.md`
  - [x] Приёмка
- PR 5: формат манифеста описан в `figma/manifest.md`
  - [x] Задача 6: перенос `documentation-manifest.md`
  - [x] Приёмка
- PR 6: модель компонентов описана в README сущностей
  - [x] Задача 7: недостающее в README сущностей
  - [x] Задача 8: правила CTR-MODEL-7…9, удаление `component-model.md`
  - [x] Приёмка
- PR 7: формат контракта описан в `contracts/format.md`
  - [x] Задача 9: перенос разделов 2–7 и 10 `schema-format.md`
  - [x] Приёмка
- PR 8: величины и выпуск описаны в `contracts/`
  - [x] Задача 10: перенос разделов 8, 9, 11.3, 11.4 `schema-format.md`
  - [x] Приёмка
- PR 9: раскладка файлов сущности описана в `contracts/files.md`
  - [x] Задача 11: перенос раздела 11, удаление `schema-format.md`
  - [x] Задача 12: `assets/images/README.md`
  - [x] Приёмка
- PR 10: отображение контракта описано в `figma/mapping.md`
  - [x] Задача 13: перенос разделов 1–6 и 9 `figma-mapping.md`
  - [x] Приёмка
- PR 11: обновление библиотеки описано в `figma/update.md`
  - [x] Задача 14: перенос раздела 7 `figma-mapping.md`
  - [x] Приёмка
- PR 12: отрисовка модели описана в `figma/render.md`
  - [x] Задача 15: перенос раздела 10 `figma-mapping.md`
  - [x] Приёмка
- PR 13: папки `specifications/` нет
  - [x] Задача 16: перенос раздела 11, удаление `figma-mapping.md`
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- пользователь отмечает, какие открытые вопросы завести в Backlog (список — в конце плана);
- плагин загружает набор из ветки.

## PR 1: код читает схемы из `schemas/`
**Объём:** `schemas/` (4), шесть спецификаций, `tools/validate.py`, `tools/idea.py`, `tools/contracts.py`, `.idea/jsonSchemas.xml`, `spec-versions.json`, `.github/workflows/check.yml`, `docs/project/architecture/README.md`; ≈ 17 файлов

### Задача 1: проверки версий документов сняты
- Изменить: `tools/validate.py:2-5`, `:68-75`, `:1529-1553`, `:1573`, `:1619-1622` — удаление проверок
- Изменить: `spec-versions.json`, `.github/workflows/check.yml:27-28`, `docs/project/architecture/README.md:29`
- Изменить: `specifications/*.md` — версии в заголовках, раздел 11.3 `schema-format.md`, раздел 4 `bundle-format.md`

Тест: не применим — удаление проверок без нового поведения; проверка — `validate.py` и сравнение набора.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. В `tools/validate.py` удалить `SPECS` с комментарием над ним, `VERSION_RE`, комментарий «Версии спецификаций (раздел 11.3).», функции `check_spec_versions` и `check_spec_bumps`. В `main`:
  ```python
      check_changelogs(registry, changelogs)

      if args.base:
          check_changelog_entries(args.base)
  ```
  Справка параметра — `help="git ref, с которым сравниваются контракты"`. `checklist_spec` до PR 2 читает путь явно:
  ```python
      text = (ROOT / "specifications/figma-mapping.md").read_text()
  ```
  Докстринг модуля:
  ```python
  """Проверка контрактов, файлов значений и данных Figma (schema-format.md, раздел 12).

  Запуск: python3 tools/validate.py [--base <git ref>]
  С --base дополнительно проверяется, что изменённый API контрактов сущности записан в её журнал изменений.
  Выход 1, если найдены ошибки. Зависимости: pip install -r tools/requirements.txt.
  """  # noqa: EXE001
  ```
- [x] 3. `spec-versions.json`:
  ```json
  {
    "schemaFormat": "0.34",
    "bundleFormat": "0.15"
  }
  ```
- [x] 4. `.github/workflows/check.yml` — комментарий и имя шага:
  ```yaml
        # Журналы изменений в PR сверяются с dev и для PR в long-ветку: запись добавляется один раз на задачу.
        - name: Контракты, значения, журналы изменений
  ```
- [x] 5. Из заголовков шести спецификаций убрать строки `**Версия спецификации:**` и `**Версия:**`. Раздел 11.3 `schema-format.md` заменить целиком:
  ````md
  ### 11.3. Версии форматов

  В корне репозитория файл `spec-versions.json` хранит версии двух форматов:

  ```json
  {
    "schemaFormat": "0.34",
    "bundleFormat": "0.15"
  }
  ```

  1. `schemaFormat` — формат файлов репозитория, `bundleFormat` — формат набора плагина. У остальных документов версий нет.
  2. Отдельные файлы версию формата не указывают: все файлы соответствуют версиям из `spec-versions.json`.
  3. Изменение формата, требующее правки существующих файлов, выполняется в одном коммите с переносом этих файлов и обновлением `spec-versions.json`.
  4. Версия повышается вручную: забытое повышение проверка не ловит.
  ````
  В разделе 12 `schema-format.md` удалить пункт «версии спецификаций» и слова о повышении версии у `--base`. В `bundle-format.md`: пример `specVersions` — `{ "schemaFormat": "0.34", "bundleFormat": "0.15" }`; правило 3 раздела 4 — «`schemaFormat` плагин только показывает в сводке.». В `documentation-manifest.md`, раздел 3, удалить абзац «Версию формата манифест не указывает…»; в `figma-documentation.md`, раздел 9, — пункт про версии.
- [x] 6. `docs/project/architecture/README.md:29`: «проверяет репозиторий; с `--base <ref>` — ещё журналы изменений»
- [x] 7. Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»; `ruff format --check` — «files already formatted»; `ruff check` — «All checks passed!»
- [x] 8. Коммит «Версии документов не проверяются»

### Задача 2: схемы в `schemas/`
- Перенести: `specifications/{contract,values,changelog,preset}.schema.json` → `schemas/`
- Изменить: `tools/validate.py:59-62`, `tools/idea.py:52-55`, `tools/contracts.py:113-118`, `.idea/jsonSchemas.xml`
- Изменить: `specifications/schema-format.md` (раздел 12), `specifications/figma-mapping.md` (раздел 11.2), `docs/project/architecture/README.md`

Тест: не применим — меняются пути; неверный путь роняет `validate.py` на старте.

- [x] 1. `git mv` четырёх файлов в `schemas/` — без правок содержимого: ссылки в `description` меняют PR, которые переносят разделы. Раскладка этих файлов не по JSON-FMT-1 — старое нарушение, здесь не исправляется
- [x] 2. `tools/validate.py`:
  ```python
  CONTRACT_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/contract.schema.json").read_text()))
  VALUES_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/values.schema.json").read_text()))
  CHANGELOG_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/changelog.schema.json").read_text()))
  PRESET_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/preset.schema.json").read_text()))
  ```
  `tools/idea.py`:
  ```python
  +entry("Контракт", "schemas/contract.schema.json", [item(p, "File") for p in contracts])
  +entry("Файл значений", "schemas/values.schema.json", [item("*.values.json", "Pattern")])
  +entry("Журнал изменений", "schemas/changelog.schema.json", [item("changelog.json", "Pattern")])
  +entry("Описание пресета", "schemas/preset.schema.json", [item("figma/presets", "Directory")])
  ```
  `tools/contracts.py`, `load_registry` — фильтр каталога не нужен: `is_contract` отсекает `*.schema.json` по двум суффиксам:
  ```python
      paths = [p for p in sorted(ROOT.rglob("*.json")) if is_contract(p) and not is_skipped(p)]
  ```
- [x] 3. Пути `specifications/*.schema.json` в разделе 12 `schema-format.md` и разделе 11.2 `figma-mapping.md` → `schemas/…`. В таблице каталогов `docs/project/architecture/README.md`:
  ```md
  | `specifications/` | форматы файлов и отображение в Figma | — |
  | `schemas/` | JSON-схемы контрактов, значений, журналов и пресетов | — |
  ```
- [x] 4. Запустить `python3 tools/sync.py` — в диффе только `.idea/jsonSchemas.xml`
- [x] 5. Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»; `ruff format --check`, `ruff check` — зелёные
- [x] 6. Коммит «Схемы лежат в schemas/»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён»
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts','specVersions')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -nE "specifications/[a-z]+\.schema\.json|figmaMapping|documentationManifest" -- . ':!plans'` — вывода нет
- [x] Крайний случай: опечатка `"tipe"` в любом контракте — `validate.py` называет файл и поле; правка отменена

## PR 2: чеклист готовности проверяется схемой
**Объём:** `docs/project/figma/checklist.md`, `docs/project/figma/README.md`, `docs/project/contracts/files.md`, `schemas/releaseChecklist.schema.json`, `figma/releaseChecklist.json`, `tools/validate.py`, `tools/contracts.py`, `tools/idea.py`, `.idea/jsonSchemas.xml`, `checklist.ts`, `bundle.ts`, README `Container`, `Pressable`, `ScrollList`, четыре спецификации; ≈ 18 файлов

### Задача 3: схема и проверка чеклиста, `figma/checklist.md`
- Создать: `schemas/releaseChecklist.schema.json`, `docs/project/figma/checklist.md`
- Изменить: `tools/validate.py:293-330`, `tools/idea.py`, `figma/releaseChecklist.json:28`, `:56`
- Изменить: последний пункт README `Container`, `Pressable`, `ScrollList`; раздел 8 `specifications/figma-mapping.md` удаляется

Тест: не применим — решение этапа 2; поведение подтверждают шаги 4 и 5.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. `schemas/releaseChecklist.schema.json`:
  ```json
  {
    "$schema": "https://json-schema.org/draft/2020-12/schema",
    "title": "Чеклист готовности к релизу в Figma",
    "description": "Файл figma/releaseChecklist.json: пункты, которые плагин показывает во фрейме Release Checklist. Порядок номеров проверяет tools/validate.py.",
    "type": "object",
    "properties": {
      "items": {
        "type": "array",
        "minItems": 1,
        "items": {
          "$ref": "#/$defs/item"
        }
      }
    },
    "required": [
      "items"
    ],
    "additionalProperties": false,
    "$defs": {
      "item": {
        "type": "object",
        "properties": {
          "number": {
            "type": "integer",
            "minimum": 1,
            "description": "Номер пункта; номера идут по возрастанию и не повторяются."
          },
          "kind": {
            "enum": [
              "auto",
              "manual"
            ],
            "description": "auto — отмечает плагин при сборке документации, manual — человек в окне плагина."
          },
          "text": {
            "type": "string",
            "minLength": 1,
            "description": "Текст пункта одной строкой; из разметки — код в строке."
          },
          "appliesTo": {
            "type": "array",
            "minItems": 1,
            "uniqueItems": true,
            "items": {
              "enum": [
                "component",
                "foundation",
                "core",
                "container"
              ]
            },
            "description": "К чему применим пункт; container — компоненты, которые рисуются фреймом."
          }
        },
        "required": [
          "number",
          "kind",
          "text",
          "appliesTo"
        ],
        "additionalProperties": false
      }
    }
  }
  ```
- [x] 3. `tools/validate.py`: удалить `checklist_spec`, рядом с другими схемами добавить константу, `check_checklist` заменить. `import itertools` — к импортам:
  ```python
  CHECKLIST_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/releaseChecklist.schema.json").read_text()))
  ```
  ```python
  def check_checklist() -> None:
      """Чеклист готовности: структура по схеме, каноническая раскладка, номера пунктов по возрастанию без повторов."""
      if not CHECKLIST.is_file():
          error(
              CHECKLIST.parent,
              "нет releaseChecklist.json: пункты чеклиста готовности "
              "(docs/project/figma/checklist.md, «Данные чеклиста»)",
          )
          return
      text = CHECKLIST.read_text()
      data = json.loads(text)
      if not check_structure(CHECKLIST, data, CHECKLIST_SCHEMA):
          return
      if text != dumps(data):
          mismatch(CHECKLIST, text, dumps(data), "формат чеклиста не канонический: отступ 2, каждое поле на своей строке")
      order = [item["number"] for item in data["items"]]
      for i, (previous, number) in enumerate(itertools.pairwise(order), start=1):
          if number <= previous:
              error(CHECKLIST, f"$.items[{i}].number: {number} после {previous} — номера по возрастанию, без повторов")
  ```
  `tools/idea.py` — строка после «Описание пресета», в докстринге модуля — «чеклист — файлом»:
  ```python
  +entry(
      "Чеклист готовности",
      "schemas/releaseChecklist.schema.json",
      [item("figma/releaseChecklist.json", "File")],
  )
  ```
  Затем `python3 tools/sync.py` — в диффе `.idea/jsonSchemas.xml` новая запись.
- [x] 4. В `figma/releaseChecklist.json` убрать номера разделов:
  - пункт 3: «Вид, свойства, variant и режимы соответствуют контракту; Component Set пресетов корня — описаниям.»
  - пункт 6: «Variant Component Set, включая состояния, режимы коллекций компонента и пресеты фрейма `Presets` правильны в светлой теме.»

  Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] 5. Временно поставить второму пункту `"number": 1` и запустить `python3 tools/validate.py` — «$.items[1].number: 1 после 1 — номера по возрастанию, без повторов», выход 1. Вернуть `2`. Так же `"kind": "hand"` — ошибка называет `items/1/kind`. Вернуть `"auto"`
- [x] 6. `docs/project/figma/checklist.md`:
  ````md
  # Чеклист готовности

  Что означает статус `figma: released` и где лежат пункты, которые к нему ведут. Выпуск решает пользователь — [CTR-FILE-2](../contracts/files.md).

  ## Значение статуса

  `figma: released` — сущность прошла чеклист на сборке из актуальной версии контракта. Статус ставится в контракте вручную, через PR.

  - **Файл библиотеки.** Пока нет продуктового файла, библиотекой считается тестовый файл библиотеки, потребителем — тестовый файл-потребитель. Публикация библиотеки проверяется на этой паре.
  - **Зависимости.** Сущность получает `figma: released` только после того, как его получили все foundation- и core-сущности, на которые она ссылается.

  ## Сброс статуса

  - Новое свойство или значение получает собственный `figma: notReleased` на своём уровне.
  - Ломающее изменение существующего свойства или значения возвращает `figma: notReleased` на уровне контракта в том же PR.
  - Правки описания, README и образцов статус не меняют.

  ## Данные чеклиста

  Пункты — в `figma/releaseChecklist.json`, структуру задаёт `schemas/releaseChecklist.schema.json`. Файл попадает в набор (`specifications/bundle-format.md`, раздел 3.12), плагин показывает пункты во фрейме Release Checklist (`specifications/figma-documentation.md`, раздел 3.5).

  Значения `appliesTo`:

  | Значение | К чему применим пункт |
  |----------|-----------------------|
  | `component` | компонент с `figma.json` |
  | `foundation`, `core` | сущность этого слоя |
  | `container` | компонент, который рисуется фреймом: `Container`, `Pressable`, `ScrollList` |

  ## Почему пункты отличаются

  - У foundation нет пункта о привязке к переменным: её величины сами являются переменными.
  - У core нет пунктов о виде Figma-компонента и привязке: своих объектов в Figma у core нет.
  - У `Container`, `Pressable` и `ScrollList` нет пунктов об экземплярах, индикаторах и панели свойств: они всегда рисуются фреймом, Figma-компонента у них нет.
  - Публикация библиотеки — ручной пункт: плагин её не видит.
  ````
  Строка в таблице `docs/project/figma/README.md`: `| — | [checklist.md](checklist.md) | статус figma, пункты чеклиста готовности |`
- [x] 7. Удалить раздел 8 `figma-mapping.md` и пункт «чеклист готовности» раздела 12 `schema-format.md`; там же «кроме `Container`, `Pressable` и `ScrollList` (в Figma — фреймы, …)» → «кроме тех, что рисуются фреймом (`figma-mapping.md`, раздел 3.4)». Ссылки на раздел 8 — по П7: `schema-format.md` (8.2, 11.1), `bundle-format.md` (3.12), `figma-documentation.md` (3.5), `figma-mapping.md` (11.1), `docs/project/contracts/files.md:18`, `tools/contracts.py:20`, `tools/validate.py:64`, `checklist.ts:1`, `:9`, `bundle.ts:87`
- [x] 8. Последний пункт README `Container`, `Pressable`, `ScrollList` — одинаковый:
  ```md
  - Фрейм без `figma.json`: имя компонента добавляется вручную в `FRAMES` файлов `tools/validate.py`, `figma-plugin/src/checklist.ts` и `figma-plugin/src/render.ts` и в описания, где такие компоненты перечислены поимённо, — их находит `git grep -nE "Pressable.*ScrollList" -- "*.md"`.
  ```
- [x] 9. Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»; `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 10. Коммит «Чеклист готовности проверяется схемой»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: PR создаёт `execute`, таблица — в ответе задачи
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts','checklist')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`
- [x] В наборе отличаются только тексты пунктов 3 и 6 чеклиста

## PR 3: формат набора описан в `architecture/bundle.md`
**Объём:** `docs/project/architecture/{bundle,README,figma-plugin}.md`, `docs/project/figma/{README,checklist}.md`, `figma-plugin/package.json`, `bundle.ts`, `code.ts`, `documentation.ts`, `samples.ts`, `ui.ts`, `tools/{bundle,contracts,validate}.py`, две спецификации; ≈ 16 файлов

### Задача 4: перенос `bundle-format.md`
- Создать: `docs/project/architecture/bundle.md`
- Удалить: `specifications/bundle-format.md`

Тест: не применим — текст и комментарии.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. Перенести все разделы по карте и П1–П6. В «Совместимости» добавить пункт: «Изменился формат набора — в том же PR повышается `bundleFormat` в `spec-versions.json` и `SUPPORTED_FORMAT` в `bundle.ts`.»
- [x] 3. Ссылки по П7. Голые «раздел N» без имени файла, которые относятся к набору: `tools/bundle.py` (все 12), `bundle.ts:3-15`, `:37-64`, `:136`, `:154`, `code.ts:15`, `samples.ts:2`, `:91`, `ui.ts:62`, `documentation.ts:11`, `contracts.py:22`, `:81`, `validate.py:425`. `package.json:4` — «(docs/project/architecture/bundle.md)»
- [x] 4. В документации:
  - `architecture/README.md:38`: «Новые данные — сначала [bundle.md](bundle.md) и `tools/bundle.py`, затем плагин.»
  - `architecture/figma-plugin.md:31`: «меняются вместе с [bundle.md](bundle.md)»
  - `figma/README.md:3`: «набор данных — [architecture/bundle.md](../architecture/bundle.md)»
- [x] 5. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 6. Коммит «Формат набора — в architecture/bundle.md»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: текст PR ведёт человек, таблица в ответе
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -n "bundle-format" -- . ':!plans'` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`

## PR 4: страницы документации описаны в `figma/documentation.md`
**Объём:** `docs/project/figma/{documentation,README,checklist}.md`, `docs/project/architecture/bundle.md`, девять файлов `figma-plugin/src/` (`bundle`, `checklist`, `code`, `documentation`, `foundation`, `messages`, `presets`, `samples`, `ui`), `tools/{contracts,validate}.py`, три спецификации; ≈ 18 файлов

### Задача 5: перенос `figma-documentation.md`
- Создать: `docs/project/figma/documentation.md`
- Удалить: `specifications/figma-documentation.md`

Тест: не применим — текст и комментарии.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. Перенести разделы по карте и П1–П6
- [x] 3. Ссылки по П7. Голые «раздел N», которые относятся к документации: `checklist.ts:50`, `:212` (Release Checklist), `documentation.ts:360` (Страницы компонентов), `:388` (Страница сущности), `:423`, `:497` (Описание системы и порядок страниц), `:445`, `:456` (Release Checklist)
- [x] 4. `docs/project/figma/README.md`: в первой строке документацию задаёт `[documentation.md](documentation.md)`; строка таблицы `| — | [documentation.md](documentation.md) | страницы документации в Figma, элементы оформления |`
- [x] 5. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 6. Коммит «Страницы документации — в figma/documentation.md»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: текст PR ведёт человек, таблица в ответе
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -n "figma-documentation" -- . ':!plans'` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`

## PR 5: формат манифеста описан в `figma/manifest.md`
**Объём:** `docs/project/figma/{manifest,documentation,README}.md`, `docs/project/architecture/bundle.md`, `bundle.ts`, `checklist.ts`, `documentation.ts`, `tools/validate.py`, две спецификации; ≈ 10 файлов

### Задача 6: перенос `documentation-manifest.md`
- Создать: `docs/project/figma/manifest.md`
- Удалить: `specifications/documentation-manifest.md`

Тест: не применим — текст и комментарии.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. Перенести разделы по карте и П1–П6. Сверить восемь пунктов раздела 8 с текстом: наличие манифеста — «Структура», `title` и `id` — «Секции по видам сущностей» и «Именование», порядок `platformSupport` и `history` — «Секции по видам сущностей», `min` и `max` — «Примеры компонентов», использование демонстраций — «Демонстрации». Нет пункта — дописать туда. «Уникальность `id` секций» и «канонический формат, как у образцов» дописать в «Именование» и «Поля верхнего уровня»: в тексте их сейчас нет
- [x] 3. Ссылки по П7. Голые «раздел N» манифеста в `tools/validate.py`: строки `:1281`–`:1401` (`check_manifests` и соседние функции)
- [x] 4. `docs/project/figma/README.md`, таблица: `| — | [manifest.md](manifest.md) | формат docs.json: секции, примеры, демонстрации |`
- [x] 5. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 6. Коммит «Формат манифеста — в figma/manifest.md»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: текст PR ведёт человек, таблица в ответе
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -n "documentation-manifest" -- . ':!plans'` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`

## PR 6: модель компонентов описана в README сущностей
**Объём:** README `Component`, `Appearance`, `Layout`, `Padding`, `Event`, `Container`, `Text`, `Image`, `Pressable`, `TextField`, `ScrollList`, `docs/project/contracts/{model,README,new-component}.md`, `docs/project/README.md`, `render.ts`, `tools/contracts.py`, две спецификации; ≈ 19 файлов

### Задача 7: недостающее в README сущностей
- Изменить: одиннадцать README — только «Варианты», «Назначение» и «Ограничения и открытые вопросы»

Тест: не применим — текст; разделы README и блоки образцов проверяет `validate.py`.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. README `Component`: в «Назначении» последний абзац — «Каждый компонент содержит поля базовой модели.» Перед «### Индикаторы» добавить:
  ```md
  ### Поле `id`

  Необязательная строка без ограничений формата.

  | Назначение              | Compose                   | SwiftUI                        |
  |-------------------------|---------------------------|--------------------------------|
  | UI-тесты                | `Modifier.testTag(id)`    | `.accessibilityIdentifier(id)` |
  | Источник события        | передаётся с событием     | передаётся с событием          |
  | Ключ элемента в списках | `key = id` в `LazyColumn` | `ForEach(..., id: \.id)`       |
  | Аналитика               | по `id`                   | по `id`                        |

  1. Если `id` задан, он уникален в пределах дерева модели. Проверяют валидатор деревьев и генератор в отладочной сборке.
     Каждый `Pressable` учитывается одним состоянием: повтор `id` в разных его деревьях допустим и означает один элемент.
  2. В Figma `id` хранится в `sharedPluginData` слоя, дизайнер видит его в имени слоя `<Компонент> · <id>`. При
     повторной отрисовке плагин находит слой по метке, а не по имени.
  3. В `ScrollList` `id` компонента элемента — ключ элемента; без `id` ключ — позиция. Если в модели с сервера `id`
     повторяется, элемент получает ключ по позиции, платформа не падает. Образцы с повтором `id` валидатор отклоняет.
  ```
- [x] 3. README `Layout`, «Варианты»: строка «`min` и `max` задаются величинами `Size`.» →
  ```md
  `min` и `max` задаются величинами `Size` и соответствуют min/max width/height в Figma, `widthIn` в Compose,
  `frame(minWidth:maxWidth:)` в SwiftUI. Смысл `fill` уточняет родитель: в строке это доля свободного места, в колонке
  и контейнере наложения — растяжение по оси.
  ```
  После пункта `pinned`:
  ```md
  Смещение — позиция, а не отступ: размер и область нажатия компонента не меняются. `edge` не учитывает `padding`
  родителя, как у абсолютных детей в Figma; для `content` плагин прибавляет отступ родителя к смещению.
  ```
  «Ограничения»: «Констрейнт Scale и координаты x/y не поддерживаются: на платформах им нет идиоматичного соответствия, а `pinned` со смещением покрывает те же случаи.»
- [x] 4. README `Padding`, после «В Figma есть только стороны left и right…»: «Поле соответствует отступам Auto Layout корня экземпляра, в макете их можно переопределить.» README `Event`: убрать «(`component-model.md`, раздел 7)»
- [x] 5. README `Appearance`, «Варианты», после абзаца о сочетаниях состояний:
  ```md
  Кликабельность от контекста не зависит: её задаёт `events`, а контекст определяет, меняется ли вид корня по
  состояниям. `control` — у `Pressable`, `focusable` — у `TextField`; состояние `disabled` у обоих выбирает поле
  `enabled`. У компонента с `selectable` есть обязательное свойство `selected: boolean`. Остальные компоненты с
  действием — с `plain` и `events`, вид нажатия задаёт `Pressable` над ними.
  ```
- [x] 6. README `Container`, «Варианты», пункты 10 и 11:
  ```md
  10. Один контейнер с вариантами вместо отдельных `Row`, `Column`, `Overlay`: в Figma направление — свойство фрейма, и
      сервер меняет направление, не меняя тип компонента.
  11. `children` необязательно: контейнер без детей — оформленный блок (плашка, разделитель).
  ```
- [x] 7. README `Text`, «Ограничения»: «- Выравнивания по ширине (`justify`) нет: его не поддерживает SwiftUI.» и «- Блочный markdown — композиция контейнеров и текстов, а не содержимое одного `Text`.» README `Image`, «Ограничения», пункт 6: «Полей `tint` и `alpha` нет: цвет — внутри символа, прозрачности нет и в базовой модели.»
- [x] 8. README `Pressable`, «Варианты», в конец пункта 7: «Недоступность — проверкой `enabled` в действии и признаком доступности. Внутри `List` вложенным кнопкам нужен `.buttonStyle(.borderless)` или `.plain`, иначе нажатие получает вся строка.»
- [x] 9. README `TextField`, «Варианты». После абзаца о `highlighted`:
  ```md
  Подсказка поля видна, пока весь текущий текст пуст: составляемый текст клавиатуры (IME), пробелы и точки скрытого
  ввода — текст. Видна и в фокусе, выравнивание — как у поля. `secure` — системная маска, символ платформенный. Команд
  из кода приложения (`valueOf`, `setValue`, `focus(id)`) у поля нет.
  ```
  После таблицы `auto`: «Условия проверяются по порядку; явное значение `capitalization` или `autocorrect` действует вместо `auto`.» После таблицы платформ: «В SwiftUI представлений два: `TextField` не даёт доступа к цвету выделенного текста, а `UITextView` не умеет скрывать ввод.»
- [x] 10. README `ScrollList:105`: «(`component-model.md`, раздел 5)» → «([`Component`](../../core/component/README.md#поле-id))»
- [x] 11. Сверить каждый нумерованный пункт разделов 3–12 и 14–16 `component-model.md` с README: пункта нет и он не назван в шагах 2–10 — дописать в «Варианты» или «Ограничения» той же сущности и назвать в отчёте. Обоснование решения без поведения («`highlighted` по умолчанию `default`, потому что цепочек `defaultsTo` нет») — не пункт
- [x] 12. Запустить `python3 tools/validate.py` — «Ошибок нет»
- [x] 13. Коммит «README сущностей описывают модель полностью»

### Задача 8: правила CTR-MODEL-7…9, удаление `component-model.md`
- Изменить: `docs/project/contracts/model.md`, `README.md`, `new-component.md`, `docs/project/README.md`, `render.ts:39-61`, `:1524`, `tools/contracts.py:32`, `:339-399`
- Удалить: `specifications/component-model.md`

Тест: не применим — текст и комментарии.

- [x] 1. В конец `docs/project/contracts/model.md`:
  ````md
  ### CTR-MODEL-7. Модель — только данные
  Почему: модели приходят и с сервера, поэтому должны сериализоваться. Отрисовка у каждой платформы своя.
  Проверка: ревью

  ```text
  // Запрещено — функция в модели: её не передать с сервера
  Pressable.onClick: () -> Unit

  // Разрешено — данные о том, что сделать; обрабатывает приложение
  Pressable.events: [ click { payload } ]
  ```

  ### CTR-MODEL-8. Раскладка — только то, что выражает Figma Auto Layout
  Почему: остального дизайнер не покажет в макете, и макет разойдётся с платформой.
  Проверка: ревью

  ```text
  // Запрещено — внешнего отступа и связи с соседом в Auto Layout нет
  Text.margin: m
  Text.below: title

  // Разрешено — промежуток задаёт контейнер
  Container.arrangement.vertical.distribution.packed.gap: m
  ```

  ### CTR-MODEL-9. Вложенность моделей повторяет вложенность фреймов Figma
  Почему: иначе по макету не восстановить дерево моделей, а по дереву — макет.
  Проверка: ревью

  ```text
  // Запрещено — в макете подпись и цена лежат во вложенном фрейме, в модели они на одном уровне с фото
  Container: [ Image, Text, Text ]

  // Разрешено
  Container: [ Image, Container: [ Text, Text ] ]
  ```
  ````
- [x] 2. `docs/project/contracts/README.md`, вводная строка: «Формат файлов задаёт `specifications/schema-format.md`, поведение компонента — его README.» «Правило не повторяет спецификацию, валидатор и банк стандарта» → «Правило не повторяет справочник, валидатор и банк стандарта». `new-component.md:12` → `| README компонента, «Варианты» | описать поведение и реализацию на платформах |`. `docs/project/README.md:11`: убрать «для `core/` и `components/` — ещё `specifications/component-model.md`», добавить «README сущности»
- [x] 3. Ссылки по П7: раздел 14 → README `Pressable`, 15 → `TextField`, 16 → `ScrollList`, 5 → README `Component`, «Поле `id`»; в `schema-format.md` и `figma-mapping.md` — Markdown-ссылки на README
- [x] 4. Удалить `specifications/component-model.md`
- [x] 5. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 6. Коммит «Модель компонентов — в README сущностей»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: PR ещё не создан, таблицу пишет `execute` при создании PR
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -n "component-model" -- . ':!plans'` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`
- [x] «Рекомендации по использованию» ни в одном README не изменились: страницы Figma прежние

## PR 7: формат контракта описан в `contracts/format.md`
**Объём:** `docs/project/contracts/{format,README}.md`, `docs/project/README.md`, `docs/project/architecture/bundle.md`, `docs/project/figma/{documentation,manifest}.md`, `schemas/{contract,values,preset}.schema.json`, `tools/{validate,contracts,samples,validate_model}.py`, `render.ts`, README `Component`, `Appearance`, две спецификации; ≈ 18 файлов

### Задача 9: перенос разделов 2–7 и 10 `schema-format.md`
- Создать: `docs/project/contracts/format.md`
- Изменить: `specifications/schema-format.md` — разделы 1–7 и 10 удаляются

Тест: не применим — текст и комментарии.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. Перенести разделы по карте и П1–П6. В «Композицию типов» добавить правило 6: «Имена вариантов после разворачивания уникальны.» — сейчас оно есть только в разделе 12. «Базовая модель компонента — контракт `core/component/Component` (`specifications/component-model.md`)» к этому PR уже ссылается на README
- [x] 3. Ссылки по П7. Голые «раздел N» формата: `tools/validate.py:122`, `:191`, `:196` (раздел 10), `:753`, `:780`–`:848`; `tools/contracts.py:3`, `:122`, `:129`, `:153`, `:194`, `:218`–`:261`, `:339`, `:428`; `tools/samples.py:65`; `tools/validate_model.py:2`; `render.ts:34`, `:117`. В `schemas/contract.schema.json` — `description` на строках 4, 27, 31, 99, 103, 108, 120, 138, 148, 159; в `values.schema.json` — 30, 48; в `preset.schema.json` — 91. Меняется только текст `description`
- [x] 4. `docs/project/contracts/README.md`, таблица: `| — | [format.md](format.md) | поля контракта, типы, ссылки, запись значений |`. `docs/project/README.md:11`: `[format.md](contracts/format.md)` перед `specifications/schema-format.md`
- [x] 5. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 6. Коммит «Формат контракта — в contracts/format.md»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: текст PR пишет тот, кто его создаёт
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -nE "schema-format[^ ]* раздел[^ ]* ([2-7]([., ]|$)|10)" -- . ':!plans'` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`

## PR 8: величины и выпуск описаны в `contracts/`
**Объём:** `docs/project/contracts/{values,release,format,README}.md`, `docs/project/README.md`, `docs/project/architecture/bundle.md`, `docs/project/figma/{documentation,manifest}.md`, `schemas/{contract,values,changelog}.schema.json`, `tools/validate.py`, `foundation.ts`, `documentation.ts`, `bundle.ts`, две спецификации; ≈ 17 файлов

### Задача 10: перенос разделов 8, 9, 11.3, 11.4 `schema-format.md`
- Создать: `docs/project/contracts/values.md`, `docs/project/contracts/release.md`
- Изменить: `specifications/schema-format.md` — разделы 8, 9, 11.3, 11.4 удаляются

Тест: не применим — текст и комментарии.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. Перенести разделы по карте и П1–П6. В «Уровни применения» добавить: «Публичный контракт указывает `releaseVersions` для всех платформ.» — сейчас это есть только в разделе 12
- [x] 3. Ссылки по П7. Голые «раздел N»: `tools/validate.py:134`, `:265`, `:674`, `:685`, `:711`, `:860`–`:995`, `:1406`, `:1454`, `:1483`, `:1526`; `contract.schema.json` — 4, 185, 200; `values.schema.json` — 4, 48; `changelog.schema.json` — 4; `foundation.ts:56`; `documentation.ts:23`, `:271`; `bundle.ts:24`, `:94`. В `validate.py` раздел 11.2 пресетов (`:456`–`:624`) не трогать: это `figma-mapping.md`
- [x] 4. Таблица `docs/project/contracts/README.md`:
  ```md
  | — | [values.md](values.md) | файлы значений, алиасы, темы |
  | — | [release.md](release.md) | статусы платформ, журнал изменений, версии форматов |
  ```
  `docs/project/README.md`, строка `themes/` — `[model.md](contracts/model.md), [values.md](contracts/values.md)`; строка `contracts/` — добавить `[release.md](contracts/release.md)`
- [x] 5. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 6. Коммит «Величины и выпуск — в docs/project/contracts»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: текст PR пишет тот, кто его создаёт
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -nE "schema-format[^ ]* раздел[^ ]* (8|9|11\.[34])" -- . ':!plans'` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`

## PR 9: раскладка файлов сущности описана в `contracts/files.md`
**Объём:** `docs/project/contracts/{files,samples,README,format,values,release}.md`, `docs/project/README.md`, `docs/project/architecture/bundle.md`, `docs/project/figma/{documentation,manifest}.md`, `schemas/{contract,changelog}.schema.json`, `tools/{validate,contracts,samples,sync}.py`, `samples.ts`, `documentation.ts`, `specifications/figma-mapping.md`, `assets/images/README.md`; ≈ 20 файлов

### Задача 11: перенос раздела 11, удаление `schema-format.md`
- Изменить: `docs/project/contracts/files.md` — справочник перед правилами CTR-FILE
- Удалить: `specifications/schema-format.md`

Тест: не применим — текст и комментарии.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. Перенести 11.1 и 11.2 по карте и П1–П6. Порядок `files.md`: вводная строка, «Структура каталогов», «Образцы», «Данные плагина Figma», «README сущности», «Правила» с CTR-FILE-1 и CTR-FILE-2. Из вводной строки убрать ссылку на `schema-format.md`
- [x] 3. Дописать требования, которые были только в разделе 12:
  - «Структура каталогов», правило 2: «Поле `name` контракта совпадает с именем файла.»
  - «Структура каталогов», правило 3: «На каждое вспомогательное определение есть ссылка.»

  Требования к рисункам символов уже в README `Icon` (`:71-90`): сверить «одного цвета, без градиентов и растровых вставок», недостающее назвать в отчёте, README не менять. Остальные пункты раздела 12 сверить с `format.md`, `values.md`, `release.md`, `files.md`; нет — дописать в раздел по смыслу
- [x] 4. `samples.md:3` → «Как генерируются `min.json` и `max.json` — [files.md](files.md#образцы).» `docs/project/README.md`: убрать `specifications/schema-format.md`
- [x] 5. Ссылки по П7. Голые «раздел N»: `tools/validate.py:2`, `:58`, `:124`, `:196` (раздел 11), `:210`–`:261`, `:268`, `:272`, `:334`, `:343`, `:416`, `:479`, `:667`, `:706`, `:757`; `tools/contracts.py:3`, `:23`, `:26`, `:48`, `:186`, `:464`; `tools/samples.py:1`–`:105`; `tools/sync.py:6`; `contract.schema.json:99`; `changelog.schema.json:9`; `samples.ts:20`; `documentation.ts:44`. Ссылка на раздел 12 убирается
- [x] 6. Удалить `specifications/schema-format.md`
- [x] 7. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 8. Коммит «Раскладка файлов — в contracts/files.md»

### Задача 12: `assets/images/README.md`
- Изменить: `assets/images/README.md`

Тест: не применим — текст.

- [x] 1. Оставить заголовок, строку и таблицу; адрес и абзац про `.invalid` удалить — они в CTR-SAMPLE-3:
  ```md
  # Картинки для примеров

  Источники и лицензии картинок. Когда добавлять картинку и какой у неё адрес — CTR-SAMPLE-3 в [samples.md](../../docs/project/contracts/samples.md).
  ```
- [x] 2. Коммит «README картинок хранит только источники»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: PR ещё не создан, таблицу пишет человек при открытии PR
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -n "schema-format" -- . ':!plans'` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`

## PR 10: отображение контракта описано в `figma/mapping.md`
**Объём:** `docs/project/figma/{mapping,figma-json,README,documentation,manifest}.md`, `docs/project/README.md`, `docs/project/contracts/{format,files}.md`, `docs/project/architecture/bundle.md`, `tools/validate.py`, `components.ts`, `foundation.ts`, `ids.ts`, `bundle.ts`, `render.ts`, `checklist.ts`, README `Appearance`, `Icon`, `Container`, `specifications/figma-mapping.md`; 20 файлов — вплотную к лимиту

### Задача 13: перенос разделов 1–6 и 9 `figma-mapping.md`
- Создать: `docs/project/figma/figma-json.md`
- Изменить: `docs/project/figma/mapping.md` — справочник перед FIG-MAP-1
- Изменить: `specifications/figma-mapping.md` — разделы 1–6 и 9 удаляются

Тест: не применим — текст и комментарии.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. Перенести разделы по карте и П1–П6. FIG-MAP-1 остаётся в конце `mapping.md` под заголовком «Правила»
- [x] 3. Сверить десять пунктов раздела 9 с текстом, недостающее дописать:

  | Пункт | Где требование |
  |---|---|
  | 1, 3 | `mapping.md`, «Правила отображения»; `figma-json.md`, «Переопределения свойств» |
  | 2, 8 | `figma-json.md`, «Файл Figma-компонента», «Файл foundation-сущности» |
  | 4 | `documentation.md`, «Release Checklist», пункт 3 |
  | 5 | `specifications/figma-mapping.md`, раздел 7.1 |
  | 6 | `mapping.md`, «Состояния оформления» |
  | 7, 9 | `figma-json.md`, «Переопределения свойств», «Образцы» |
  | 10 | `specifications/figma-mapping.md`, разделы 11.1–11.3 |
- [x] 4. Ссылки по П7. `tools/validate.py:64`, `:66`, `:82`–`:87`, `:562`, `:567`, `:999`–`:1203`; `:517` (раздел 9, правило 10) → `figma-mapping.md`, раздел 11.2. `components.ts:1`, `:11`–`:19`, `:126`, `:263`, `:267`, `:301`; `foundation.ts:2`, `:24`, `:107`–`:355`; `ids.ts:1`; `bundle.ts:37`; `render.ts:66`, `:124`, `:217`, `:304`, `:311`, `:460`, `:1314`, `:1343`, `:1422`, `:1639`, `:1719`; `checklist.ts:95` → `docs/project/figma/documentation.md, «Release Checklist»`
- [x] 5. `docs/project/figma/README.md`: первая строка — «Отображение задают [mapping.md](mapping.md) и [figma-json.md](figma-json.md)»; таблица: `| — | [figma-json.md](figma-json.md) | формат figma.json компонента и foundation-сущности |`. `docs/project/README.md`, строка `figma.json`: `[figma/mapping.md](figma/mapping.md), [figma/figma-json.md](figma/figma-json.md)`
- [x] 6. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 7. Коммит «Отображение — в figma/mapping.md и figma-json.md»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: PR ещё не создан, таблицу пишет человек при открытии PR
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -nE "раздел[^ ]* ([1-6]|9)([., )]|$)" -- tools figma-plugin/src contracts docs/project schemas` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`

## PR 11: обновление библиотеки описано в `figma/update.md`
**Объём:** `docs/project/figma/{update,README,mapping,figma-json,documentation}.md`, `docs/project/contracts/{format,release}.md`, `docs/project/architecture/bundle.md`, `docs/project/README.md`, `components.ts`, `foundation.ts`, `ids.ts`, `messages.ts`, `imports.ts`, `render.ts`, `bundle.ts`, `tools/contracts.py`, `specifications/figma-mapping.md`; ≈ 18 файлов

### Задача 14: перенос раздела 7 `figma-mapping.md`
- Создать: `docs/project/figma/update.md`
- Изменить: `specifications/figma-mapping.md` — раздел 7 удаляется

Тест: не применим — текст и комментарии.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. Перенести раздел по карте и П1–П6: правила 3, 8, 10 и 11 получают свои заголовки
- [x] 3. Ссылки по П7. `components.ts:27`–`:30`, `:113`, `:159`, `:181`, `:239`, `:252`; `foundation.ts:364`; `ids.ts:1`, `:25`; `messages.ts:7`; `imports.ts:1`; `render.ts:175`, `:207`, `:445`, `:538`; `bundle.ts:127`; `contracts.py:164`
- [x] 4. `docs/project/figma/README.md`, таблица: `| — | [update.md](update.md) | что сохраняется при повторной сборке, идентификаторы объектов |`. `docs/project/README.md`, строка `figma-plugin/`: добавить `[figma/update.md](figma/update.md)`
- [x] 5. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 6. Коммит «Обновление библиотеки — в figma/update.md»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: PR ещё не создан, таблицу пишет человек при открытии PR
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -nE "раздел[^ ]* [1-9]([., )]|$)" -- tools figma-plugin/src contracts docs/project schemas` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`

## PR 12: отрисовка модели описана в `figma/render.md`
**Объём:** `docs/project/figma/{render,README,check,mapping,figma-json,update,documentation,manifest}.md`, `docs/project/README.md`, `docs/project/contracts/new-component.md`, `render.ts`, `components.ts`, `samples.ts`, `tools/{validate,presets}.py`, README `Text`, `TextField`, `Container`, `specifications/figma-mapping.md`; ≈ 19 файлов

### Задача 15: перенос раздела 10 `figma-mapping.md`
- Создать: `docs/project/figma/render.md`
- Изменить: `specifications/figma-mapping.md` — раздел 10 удаляется

Тест: не применим — текст и комментарии.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. Перенести раздел по карте и П1–П6: правило 4 раздела 10.2 — «Слои индикаторов»
- [x] 3. Ссылки по П7. `render.ts` — все «раздел 10» и «раздел 10.N»; `components.ts:90`, `:222`, `:257`; `samples.ts:2`, `:169`; `validate.py:1106`; `presets.py:280`; README `Text:83`, `TextField:1535`, `Container:78-79`
- [x] 4. В документации:
  - `new-component.md:13`: `| [figma/render.md](../figma/render.md) | добавить подраздел, если отрисовка не сводится к общим правилам |`
  - `check.md:39`: «записать в файл `docs/project/figma/` по теме: отрисовка — [render.md](render.md), обновление — [update.md](update.md)»
  - `figma/README.md`, таблица: `| — | [render.md](render.md) | как модель превращается в слои Figma |`
  - `docs/project/README.md`, строка `figma-plugin/`: добавить `[figma/render.md](figma/render.md)`
- [x] 5. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 6. Коммит «Отрисовка модели — в figma/render.md»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: PR ещё не создан, таблицу пишет человек при открытии PR
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `! git grep -nE "раздел[^ ]* 10" -- tools figma-plugin/src contracts docs/project schemas` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`

## PR 13: папки `specifications/` нет
**Объём:** `docs/project/figma/{presets,README,mapping,update,render,documentation}.md`, `docs/project/contracts/files.md`, `docs/project/architecture/{bundle,README}.md`, `docs/project/README.md`, `README.md`, `schemas/preset.schema.json`, `tools/{validate,contracts,presets}.py`, `presets.ts`, `render.ts`, `bundle.ts`, `documentation.ts`; ≈ 19 файлов

### Задача 16: перенос раздела 11, удаление `figma-mapping.md`
- Изменить: `docs/project/figma/presets.md` — справочник перед правилами FIG-PRESET
- Удалить: `specifications/figma-mapping.md`

Тест: не применим — текст и комментарии.

- [x] 1. Набор «до»: `python3 tools/bundle.py --out build/before-288.json` — «Набор собран»
- [x] 2. Перенести раздел по карте и П1–П6. Порядок `presets.md`: «Что такое пресет», «Описание пресета», «Правила пресета», «Сборка плагином», «Правила» с FIG-PRESET-1…3. Вводная строка — без ссылки на спецификацию
- [x] 3. Сверить пункт 10 раздела 9 с «Описанием пресета», недостающее дописать: `name` совпадает с именем файла; корень модели — компонент `root`; оси `layout` не повторяются и все на месте; чисел в моделях нет; ссылки без циклов
- [x] 4. Ссылки по П7. `validate.py:454`–`:624`; `contracts.py:21`; `presets.py:2`, `:5`; `presets.ts:1`–`:293`; `render.ts:37`, `:148`, `:213`–`:219`, `:413`; `bundle.ts:68`–`:82`; `documentation.ts:376`; `preset.schema.json` — 4, 14, 35, 45, 56, 65, 78
- [x] 5. Удалить `specifications/figma-mapping.md`; папка пуста
- [x] 6. Оглавления:
  - `README.md:20`: `| Форматы файлов | [docs/project/contracts/](docs/project/contracts/README.md), [docs/project/figma/](docs/project/figma/README.md) |`
  - `architecture/README.md`: удалить строку `specifications/`; у `contracts/` и `tools/` в «От чего зависит» `specifications/` → `schemas/`
  - `docs/project/README.md`, строка пресетов: `[figma/presets.md](figma/presets.md)` без спецификации
- [x] 7. Запустить `python3 tools/validate.py`, `ruff format --check`, `ruff check`, `npm --prefix figma-plugin run typecheck` — зелёные
- [x] 8. Коммит «Папки specifications/ больше нет»

### Приёмка
- [x] Запустить `test $(git diff --name-only --diff-filter=d origin/long/288-specs-to-project-docs...HEAD -- . ':!plans' | wc -l) -le 20` — выход 0: файлов не больше 20
- [x] В тексте PR — таблица «старый раздел → куда перенесён или почему удалён» — ✋ вручную: текст PR пишет человек или `execute`, таблица — строки карты разделов для `figma-mapping.md`, разделы 11, 11.1–11.3 и 12
- [x] Запустить `python3 tools/validate.py --base origin/dev` — «Ошибок нет»
- [x] Запустить `ruff format --check` — «files already formatted»
- [x] Запустить `ruff check` — «All checks passed!»
- [x] Запустить `npm --prefix figma-plugin run typecheck` — без ошибок
- [x] Запустить `npm --prefix figma-plugin run build` — без ошибок
- [x] Запустить `python3 tools/bundle.py` — «Набор собран»
- [x] Запустить `python3 -c "import json,sys; a,b=(json.load(open(p)) for p in ('build/before-288.json','build/bundle.json')); d=[k for k in sorted(set(a)|set(b)) if a.get(k)!=b.get(k) and k not in ('source','texts')]; sys.exit(str(d) if d else 0)"` — вывода нет
- [x] Запустить `test ! -e specifications` — выход 0
- [x] Запустить `! git grep -nE "specifications/|schema-format|component-model|bundle-format|figma-mapping|figma-documentation|documentation-manifest" -- . ':!plans'` — вывода нет
- [x] Запустить `! git grep -nE "раздел[^ ]* [0-9]|§ ?[0-9]" -- . ':!plans'` — вывода нет
- [x] Запустить `python3 -c "import re,sys,pathlib as P; s=lambda h: re.sub(r'[^\w\- ]','',h.lower()).replace(' ','-'); bad=[(str(f),l) for d in ('docs/project','contracts','assets') for f in P.Path(d).rglob('*.md') for l in re.findall(r'\]\(([^)\s]+)\)',re.sub(r'\x60[^\x60\n]*\x60','',f.read_text())) if '://' not in l for p,_,a in [l.partition('#')] for t in [(f.parent/p) if p else f] if not t.exists() or (a and a not in [s(h) for h in re.findall(r'^#+ (.+)$',t.read_text(),re.M)])]; print(bad); sys.exit(bool(bad))"` — `[]`
- [x] Критерии цели из «Обзора» — по пунктам
- [x] Список открытых вопросов показан пользователю — ✋ вручную: список — в конце плана (30 вопросов), показывает `execute`

## Открыто
Нет.

## После завершения
- Ручная проверка: `python3 tools/bundle.py`, `npm --prefix figma-plugin run build`, в Figma Desktop — «Открыть файл…» с `build/bundle.json`. Набор загружается, в сводке две версии — `schemaFormat` и `bundleFormat`. Рисовать не нужно: набор совпал.
- Пользователь отмечает, какие вопросы завести в Backlog:

| № | Откуда | Вопрос |
|---|---|---|
| 1 | `component-model` 17 | остальные поля `Component` |
| 2 | `component-model` 17 | набор поддерживаемых событий у компонента в формате |
| 3 | `component-model` 17 | закреплённые дети в потоковых контейнерах |
| 4 | `component-model` 17 | стили оформления и градиент |
| 5 | `component-model` 17 | контекст `expandable` вместе с первым аккордеоном |
| 6 | `component-model` 17 | состояния загрузки контента, кроме изображения |
| 7 | `component-model` 17 | неизвестные клиенту варианты `oneOf` в модели с сервера |
| 8 | `schema-format` 13 | `float` вне диапазона и потеря точности при разборе |
| 9 | `schema-format` 13 | ограничения значений: диапазоны, неотрицательность; значение по умолчанию у необязательного свойства |
| 10 | `schema-format` 13 | выбор темы и режима приложением, наследование тем, темы продуктов в Figma |
| 11 | `schema-format` 13 | роли типографики и системные стили текста iOS (Dynamic Type) |
| 12 | `schema-format` 13 | явный признак вспомогательного определения |
| 13 | `schema-format` 13 | версионирование контрактов, обратная совместимость, `deprecated` |
| 14 | `schema-format` 13 | совместимость версий формата для инструментов (касается #284) |
| 15 | `schema-format` 13 | проверка конструкций по версии формата (касается #284) |
| 16 | `bundle-format` 7 | наборы тем, отличных от `default` |
| 17 | `figma-mapping` 12 | исключение недопустимых сочетаний variant-свойств |
| 18 | `figma-mapping` 12 | variant с образцами по нескольким свойствам, формат коллекций режимов |
| 19 | `figma-mapping` 12 | отображение составных типов |
| 20 | `figma-mapping` 12 | слоты Figma для свойства «любой компонент» |
| 21 | `figma-mapping` 12 | foundation без файла значений, переменные нечисловых типов |
| 22 | `figma-mapping` 12 | темы помимо `default` в Figma |
| 23 | `figma-documentation` 10 | инкрементальное обновление документации по идентификаторам |
| 24 | `figma-documentation` 10 | генерация интерактивных прототипов |
| 25 | `figma-documentation` 10 | локализация документации |
| 26 | `documentation-manifest` 9 | типизированные структуры секций или универсальные блоки |
| 27 | `documentation-manifest` 9 | темы, режимы, выноски Anatomy и сценарии в манифесте |
| 28 | `documentation-manifest` 9 | уникальность `id` во всём манифесте или внутри секции |
| 29 | `documentation-manifest` 9 | совместимость манифестов с библиотекой композиций |
| 30 | `documentation-manifest` 9 | визуальные Do / Don't в Usage |
