# Правила проекта в docs/project

**Цель:** собрать проектные правила в `docs/project/` в формате банка и удалить копии общих скиллов и документов процесса.
**Архитектура:** оглавление `docs/project/README.md` ведёт «делаешь → читай → запусти» в разделы `contracts/`, `figma/`, `architecture/`. Правило — с ID, причиной и способом проверки, как в банке стандарта. Процесс остаётся в стандарте, формат — в `specifications/`, здесь — только то, чего нет ни там, ни там.
**Стек:** Markdown; проверки — `tools/validate.py`, `tools/bundle.py`, `npm` плагина. `ruff` в приёмке нет: файлы `*.py` не меняются, а в CI он запускается сам.

---

## Ограничения
- Не трогать: `docs/overview.md` — текст страницы Overview в Figma, его требует `check_overview` (`tools/validate.py:280`)
- Не трогать: `tools/*.py` — требования валидатора меняет #284. Из `tools/` удаляется только `board.sh`
- Не трогать: `contracts/`, `themes/` — раскладка JSON идёт отдельной задачей #285
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: 13 файлов правил, удаление 9 файлов процесса и ссылки на скилл, правка ссылок на них.
- Какую проблему решает, что даёт: проектные правила вшиты в копии скиллов, агенты стандарта их не видят, а копии расходятся со стандартом. После задачи правила лежат в одном месте, откуда их берёт стандарт.
- Как встраивается: банк стандарта ведёт в `docs/project/README.md` после engineering-standards#422.
- Критерии цели:
  - правила лежат в `docs/project/`, в оглавлении есть строка на каждый вид работы;
  - удалены `contract-authoring`, `groom`, `take`, `WORKFLOW.md`, `ROADMAP.md`, `specifications/glossary.md`, `tools/board.sh`, `figma-plugin/README.md`;
  - ссылок на удалённое нет нигде, кроме `plans/`;
  - CI `check` зелёный;
  - пользователь просмотрел правила на PR.

## Контекст
- Задействованные файлы:
  - `.agents/skills/contract-authoring/SKILL.md`, `.claude/skills/groom/`, `.claude/skills/take/` — источники правил;
  - `WORKFLOW.md`, `README.md`, `figma-plugin/README.md` — команды, карта репозитория, запуск плагина;
  - `figma-plugin/src/render.ts:67-69`, `figma-plugin/src/checklist.ts:10`, `tools/validate.py:65`, `tools/validate.py:309` — места, куда вписывается новый компонент.
- Паттерны: формат правила — README кодстайла Kotlin банка, раздел «Формат правила»; таблица модулей — `scripts/ARCHITECTURE.md` стандарта.
- Зависимости: engineering-standards#422 ещё открыт. Работу не ждём (изменено при плане, 2026-12-16; на груминге было «после слияния #422»). До его слияния агенты в `docs/project/` сами не заходят.

## Структура файлов
- Создать: `docs/project/README.md` — оглавление: что читать и что запустить
- Создать: `docs/project/architecture/README.md` — карта каталогов репозитория
- Создать: `docs/project/architecture/figma-plugin.md` — устройство исходников плагина
- Создать: `docs/project/contracts/README.md` — указатель раздела и формат правила
- Создать: `docs/project/contracts/model.md` — правила модели (`CTR-MODEL`)
- Создать: `docs/project/contracts/files.md` — правила файлов сущности (`CTR-FILE`)
- Создать: `docs/project/contracts/samples.md` — правила образцов (`CTR-SAMPLE`)
- Создать: `docs/project/contracts/new-component.md` — места, которые меняет новый компонент
- Создать: `docs/project/figma/README.md` — указатель раздела
- Создать: `docs/project/figma/mapping.md` — правила отображения в Figma (`FIG-MAP`)
- Создать: `docs/project/figma/presets.md` — правила пресетов (`FIG-PRESET`)
- Создать: `docs/project/figma/plugin.md` — сборка и запуск плагина
- Создать: `docs/project/figma/check.md` — проверка PR в Figma
- Изменить: `README.md` — целиком: что за проект, установка, ссылки
- Изменить: `specifications/figma-mapping.md:4`, `:1110` — версия 0.51, без ссылки на `ROADMAP.md`
- Изменить: `specifications/bundle-format.md:4`, `:204`, `:218` — версия 0.15, имя файла CI `check.yml`, без ссылки на `ROADMAP.md`
- Изменить: `specifications/component-model.md:4`, `:617` — версия 0.14, без ссылки на `ROADMAP.md`
- Изменить: `spec-versions.json:3`, `:5` — новые версии
- Изменить: `figma-plugin/src/bundle.ts:4` — `SUPPORTED_FORMAT` 0.15
- Удалить: `.agents/skills/contract-authoring/SKILL.md`, `.claude/skills/contract-authoring` (ссылка), `.claude/skills/groom/SKILL.md`, `.claude/skills/groom/templates.md`, `.claude/skills/take/SKILL.md`, `WORKFLOW.md`, `ROADMAP.md`, `specifications/glossary.md`, `tools/board.sh`, `figma-plugin/README.md`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: пропущено — структуру и состав правил определил груминг #275.
- Решения:
  - правило пишется, только если его нет в спецификациях, валидаторе и банке — второй источник расходится с первым;
  - нарушение правила видно по диффу: правила о ходе разговора не переносятся, груминг ведёт стандарт;
  - сначала создаются разделы, затем оглавление, последним идёт удаление — после каждого коммита ссылки целы.
- Как вписывается в систему: `docs/project/` дополняет банк и `specifications/`, формат контрактов по-прежнему задают спецификации.
- Обратная совместимость: не нужна. Исключение — плагин: `bundleFormat` поднимается, поэтому `SUPPORTED_FORMAT` меняется в том же PR (`figma-plugin/src/bundle.ts:139`).
- Запасной: нет — структура согласована на груминге.
- Отклонено:
  - плоские пять файлов — раздел труднее найти по виду работы;
  - файл-заготовка задачи для компонента — второй источник рядом с правилами, уже разошёлся с кодом;
  - два PR через long-ветку — между ними два источника правил, а объём помещается в один.

## Технические детали
- ID правил: `CTR-MODEL`, `CTR-FILE`, `CTR-SAMPLE`, `FIG-MAP`, `FIG-PRESET`; номер удалённого правила не переиспользуется.
- `component-model.md` в `spec-versions.json` не записан (`tools/validate.py:69-74`): версия меняется только в заголовке.
- Число файлов PR: 13 новых + 6 изменённых = 19; удалённые и план в лимит не входят.
- Не переносим и пишем об этом в PR:

| Что | Почему |
|-----|--------|
| ход груминга, черновик задачи, холодное чтение, размер PR, ветки, доска | ведёт стандарт |
| эпик на компонент, задача подбора пресетов | решается на груминге |
| глоссарий | уточняется в разговоре |
| направление и этапы из `ROADMAP.md` | план живёт в задачах и на доске |
| раскладка JSON | `JSON-FMT` банка |
| журнал изменений и версии спецификаций | формат — в `schema-format.md`, требования меняет #284 |
| подмножество Markdown в README, разделы README, каноничность образцов | проверяет `validate.py` |
| состав `figma.json`: `sample` или `variants`, образцы, переопределения | проверяет `validate.py` (`check_figma_components`) |
| запрет конструкций вне спецификации | лишние поля отклоняют мета-схемы, новые конструкции обсуждаются на груминге |
| цепочка «контракт → код у потребителя», команды генератора | генератор удалён (#281) |

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: правила проекта живут в `docs/project/`
  - [x] Задача 1: Правила контрактов
  - [x] Задача 2: Правила Figma
  - [x] Задача 3: Карта репозитория и оглавление
  - [ ] Задача 4: Удаление копий
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- просмотр правил пользователем на PR;
- загрузка набора из ветки в плагин;
- обновление заметок памяти Claude.

## PR 1: правила проекта живут в docs/project/
**Объём:** `docs/project/` — правила; `README.md`, три спецификации, `spec-versions.json`, `bundle.ts` — ссылки и версии; ≈ 19 файлов

### Задача 1: Правила контрактов
- Создать: `docs/project/contracts/README.md` — указатель раздела и формат правила
- Создать: `docs/project/contracts/model.md` — правила модели
- Создать: `docs/project/contracts/files.md` — правила файлов сущности
- Создать: `docs/project/contracts/samples.md` — правила образцов
- Создать: `docs/project/contracts/new-component.md` — места, которые меняет новый компонент

Тест: не применим — текст без логики; проверки языка тоже не применимы. Ссылки проверяет приёмка.

- [x] 1. Создать `docs/project/contracts/README.md`:

````markdown
# Контракты

Как проектировать модели и вести файлы в `contracts/` и `themes/`. Формат файлов задаёт `specifications/schema-format.md`, модель компонентов — `specifications/component-model.md`. Здесь — то, чего в них нет.

## Файлы

| Префикс ID | Файл | О чём |
|------------|------|-------|
| `CTR-MODEL` | [model.md](model.md) | какой быть модели: варианты, поля, имена |
| `CTR-FILE` | [files.md](files.md) | ссылки на типы, статусы выпуска, README сущности |
| `CTR-SAMPLE` | [samples.md](samples.md) | образцы, подсказки `sample`, картинки |
| — | [new-component.md](new-component.md) | что ещё меняется вместе с новым компонентом |

## Формат правила

- **ID** — `<ПРЕФИКС>-<N>`. Номер удалённого правила не переиспользуется: старые замечания ревью не должны указывать на другое правило.
- **Почему** — причина. Правило без причины не добавляется.
- **Проверка** — чем ловится нарушение: команда или `ревью`.
- **Пример** — из нашего репозитория.

Правило не повторяет спецификацию, валидатор и банк стандарта. Замечание ревью ссылается на ID: «нарушено CTR-MODEL-2».
````

- [x] 2. Создать `docs/project/contracts/model.md`:

````markdown
# Модель — CTR-MODEL

Формат правил — [README.md](README.md#формат-правила).

### CTR-MODEL-1. Новая сущность повторяет схему похожей существующей
Почему: один механизм на всю систему проще читать и отображать в Figma. Особый механизм для одной сущности потом приходится обобщать.
Проверка: ревью
Пример: `Icon` устроен как `Spacing` и `TypographyRole` — имена в контракте, величины или рисунки в теме.

### CTR-MODEL-2. Параметр, осмысленный для одного варианта `oneOf`, лежит внутри этого варианта
Почему: на уровне родителя он допускает бессмысленные сочетания.
Проверка: ревью
Пример: `placeholder` и `error` — поля `ImageRemote`, а не `Image`: у символа заглушки загрузки нет.

### CTR-MODEL-3. Ограничение, которое выражается типом, выражено типом, а не текстом в README
Почему: тип проверяет валидатор, а текст — никто.
Проверка: ревью
Пример: `ImageRemote.placeholder` имеет тип `ImageResource`, поэтому заглушка не может загружаться сама.

### CTR-MODEL-4. Вариант назван по смыслу, а не по реализации
Почему: реализация может измениться, смысл останется.
Проверка: ревью
Пример: `resource` и `remote`, а не `sync` и `async`.

### CTR-MODEL-5. Шкала, которой может понадобиться произвольное значение, — сразу `oneOf` с `inline`
Почему: переход с `enum` на `oneOf` меняет вид типа на платформах: в Kotlin `enum class` становится `sealed interface`, и код приложений ломается.
Проверка: ревью
Пример: `Size` — `oneOf` из `SizeScale` с `"inline": true` и варианта `custom`.

### CTR-MODEL-6. Поля нет, если его роль уже закрывает существующая модель
Почему: два способа задать одно и то же расходятся, и неясно, какой главнее.
Проверка: ревью
Пример: у символа нет поля размера — его задают собственный размер вектора и `layout`.

### CTR-MODEL-7. Детали одной платформы в контракт не входят
Почему: контракт общий для Android, iOS и Figma. Реализацию каждая платформа выбирает сама.
Проверка: ревью
Пример: ленивую отрисовку `ScrollList` выбирает платформа, поля для неё нет.

### CTR-MODEL-8. Продуктовое задаётся темой, а не публичным контрактом
Почему: библиотекой пользуются разные продукты. Шрифт или цвет одного из них в контракте становится обязательным для всех.
Проверка: ревью
Пример: другой шрифт заголовка — величина роли `TypographyRole` в теме, а не новая роль с именем продукта.

### CTR-MODEL-9. Имя новой сущности не совпадает с типами Kotlin stdlib, Compose и SwiftUI
Почему: при совпадении в коде приложения нужны псевдонимы импорта или полные имена.
Проверка: ревью
Пример: `ScrollList`, потому что `List` есть и в Kotlin, и в SwiftUI. `Text`, `Image`, `Badge` и `TextField` названы до этого правила, их не переименовываем.
````

- [x] 3. Создать `docs/project/contracts/files.md`:

````markdown
# Файлы сущности — CTR-FILE

Формат правил — [README.md](README.md#формат-правила). Состав каталога — `specifications/schema-format.md`, раздел 11.1.

### CTR-FILE-1. Подходящий тип уже есть — ссылка `$ref`, а не копия
Почему: копия расходится с оригиналом при первой же правке.
Проверка: ревью
Пример: цвет символа в `ImageResourceIcon` — `"$ref": "foundation/colorRole/ColorRole"`.

### CTR-FILE-2. Новая сущность, свойство или вариант — `notReleased`; выпуск решает пользователь
Почему: `released` означает пройденный чеклист (`specifications/figma-mapping.md`, раздел 8), а его ручные пункты проходит пользователь. Поэтому выпуск не входит и в критерии готовности задачи.
Проверка: ревью — статус `released` появился в диффе без решения пользователя

### CTR-FILE-3. Пример на Kotlin в README показывает тип, а не величины
Почему: величины хранятся в теме. Записанные в тип, они устаревают при её правке.
Проверка: ревью

```kotlin
// Запрещено
enum class Size(val dp: Int) { S(24), M(32) }

// Разрешено
sealed interface Size {
    data object S : Size
    data object M : Size
    data class Custom(val value: Int) : Size
}
```
````

- [x] 4. Создать `docs/project/contracts/samples.md`:

````markdown
# Образцы — CTR-SAMPLE

Формат правил — [README.md](README.md#формат-правила). Как генерируются `min.json` и `max.json` — `specifications/schema-format.md`, раздел 11.1, правило 8.

### CTR-SAMPLE-1. `min.json` и `max.json` после `sync.py` — осмысленные модели
Почему: по ним работают документация и отрисовка в Figma. Строка `value` вместо адреса почты ничего не показывает.
Проверка: ревью — просмотр обоих файлов после `python3 tools/sync.py`
Значение бессмысленно — добавь подсказку `sample` у типа, свойства или элемента `oneOf`. Сами файлы руками не правятся.
Пример: у `TextFieldValue` подсказка `"sample": "anna@example.com"`.

### CTR-SAMPLE-2. Ветка, которой нет в `max.json`, покрыта именованным образцом
Почему: `max.json` берёт у `oneOf` один вариант. Остальные без образца никто не отрисует и не проверит.
Проверка: ревью
Пример: образец с символом у `Image` — `samples/icon.json`, с загружаемой картинкой — `samples/productPhoto.json`.

### CTR-SAMPLE-3. Картинка по адресу — из `assets/images/` или с хостом `.invalid`
Почему: чужой адрес может исчезнуть, и образец сломается без правок в репозитории.
Проверка: ревью
- Адрес — `https://raw.githubusercontent.com/Nakulov/ui-design-system/dev/assets/images/<имя>`.
- Новая картинка — до 100 КБ, со свободной лицензией или сгенерированная. Источник записан в `assets/images/README.md`.
- Хост в домене `.invalid` — только там, где образец показывает `error` или `placeholder`: плагин такую картинку не загружает.
````

- [x] 5. Создать `docs/project/contracts/new-component.md`:

````markdown
# Новый компонент

Что меняется вместе с контрактом нового компонента. Состав каталога сущности и наличие `figma.json` проверяет `validate.py`. Места ниже он проверяет не все: забытый `RENDERED` видно только в отчёте плагина.

## Любой компонент

| Где | Что сделать |
|-----|-------------|
| `figma-plugin/src/render.ts`, `RENDERED` | добавить имя и отрисовку. Иначе плагин пропускает компонент с предупреждением |
| `figma-plugin/src/components.ts`, `TEXT_PROPERTY` | добавить свойство с текстом, если оно есть |
| `contracts/foundation/`, `themes/default/` | добавить величины, если нужны новые |
| `specifications/component-model.md` | добавить раздел компонента |
| `specifications/figma-mapping.md`, раздел 10 | добавить подраздел, если отрисовка не сводится к общим правилам |

## Компонент без Figma-компонента

`Container`, `Pressable` и `ScrollList` рисуются фреймом: их содержимое произвольно (`specifications/figma-mapping.md`, раздел 3.4). У такого компонента нет `figma.json`, а его имя добавляется ещё и сюда:

| Где | Что сделать |
|-----|-------------|
| `tools/validate.py`, `FRAMES` | добавить идентификатор |
| `tools/validate.py`, регулярное выражение сокращённого чеклиста | добавить имя в перечень |
| `figma-plugin/src/checklist.ts`, `FRAMES` | добавить идентификатор |
| `figma-plugin/src/render.ts`, `FRAMES` | добавить имя |
| `specifications/figma-mapping.md` | разделы 3, 3.2, 3.4, 8.2, 8.3, 8.5, 10.1, 11.1 |
| `specifications/figma-documentation.md` | раздел 3.5 |
| `specifications/schema-format.md` | раздел 12 |

Полный список мест показывает поиск по последнему добавленному компоненту:

```sh
grep -rn "ScrollList" tools figma-plugin/src specifications
```
````

- [x] 6. Запустить `git status --short docs/project/contracts` — `?? docs/project/contracts/`
- [x] 7. Коммит: «Правила контрактов в docs/project»

### Задача 2: Правила Figma
- Создать: `docs/project/figma/README.md` — указатель раздела
- Создать: `docs/project/figma/mapping.md` — правила отображения
- Создать: `docs/project/figma/presets.md` — правила пресетов
- Создать: `docs/project/figma/plugin.md` — сборка и запуск плагина
- Создать: `docs/project/figma/check.md` — проверка PR в Figma
- Создать: `docs/project/architecture/figma-plugin.md` — устройство исходников плагина; здесь, а не в задаче 3: на него ссылается `figma/README.md`

Тест: не применим — текст без логики; проверки языка тоже не применимы. Ссылки проверяет приёмка.

- [x] 1. Создать `docs/project/figma/README.md`:

````markdown
# Figma

Как контракты выглядят в Figma и как это проверить. Отображение задаёт `specifications/figma-mapping.md`, документацию в Figma — `specifications/figma-documentation.md`, набор данных — `specifications/bundle-format.md`.

| Префикс ID | Файл | О чём |
|------------|------|-------|
| `FIG-MAP` | [mapping.md](mapping.md) | что показывать в Figma и откуда брать факты о ней |
| `FIG-PRESET` | [presets.md](presets.md) | пресет или компонент, оси, длинный текст |
| — | [plugin.md](plugin.md) | сборка и запуск плагина |
| — | [check.md](check.md) | проверка PR в Figma до слияния |

Формат правила — [contracts/README.md](../contracts/README.md#формат-правила). Устройство исходников плагина — [architecture/figma-plugin.md](../architecture/figma-plugin.md).
````

- [x] 2. Создать `docs/project/figma/mapping.md`:

````markdown
# Отображение — FIG-MAP

Формат правил — [contracts/README.md](../contracts/README.md#формат-правила).

### FIG-MAP-1. Figma показывает вид компонента, а не поведение платформы
Почему: дизайнер рисует макет. Варианты, которые имитируют работу на устройстве, усложняют библиотеку и ничего не добавляют к виду.
Проверка: ревью
Свойство поведения — `figma: willNotBeReleased` или `"as": "override"` в `figma.json`, а типовой вид — пресет. Само поведение описывает README сущности.
Пример: скрытый пароль — `secure` с `"as": "override"`. Точки дизайнер вводит текстом, отдельного варианта нет.

### FIG-MAP-2. Расхождение с настоящим поведением Figma записано в `figma-mapping.md` в том же PR
Почему: иначе следующий читатель спецификации повторит ту же ошибку.
Проверка: ревью
Пример: Figma ставит заново появившееся значение оси в конец набора. Это записано в разделе 11.3, правило 4.

### FIG-MAP-3. Возможность Plugin API подтверждена типами или опытом, а не памятью
Почему: API меняется, и код по памяти падает уже в Figma.
Проверка: ревью
Типы — `figma-plugin/node_modules/@figma/plugin-typings/plugin-api-standalone.d.ts`, появляются после `npm ci`. Типы не отвечают на вопрос — опыт в тестовом файле, страница опыта потом удаляется.
````

- [x] 3. Создать `docs/project/figma/presets.md`:

````markdown
# Пресеты — FIG-PRESET

Формат правил — [contracts/README.md](../contracts/README.md#формат-правила). Что такое пресет и формат описания — `specifications/figma-mapping.md`, раздел 11.

### FIG-PRESET-1. Сочетание существующих компонентов — пресет, новое поведение или отрисовка — компонент
Почему: компонент нужно реализовать на каждой платформе, а пресет живёт только в Figma.
Проверка: ревью
Пример: кнопка — пресет `Button` с корнем `Pressable`. `TextField` — компонент: ввода текста у других компонентов нет.

### FIG-PRESET-2. Часть, которой может не быть, — значение `none` у оси
Почему: состав слоёв меняет только вариант. Скрытый вручную слой оставляет лишний отступ.
Проверка: ревью
Пример: у `Button` ось `icon` содержит `none`.

### FIG-PRESET-3. У каждого текста решено, что делает длинная строка
Почему: в витрине тексты короткие, и поломка видна только в макете дизайнера.
Проверка: ревью описания и длинный текст в экземпляре при [проверке в Figma](check.md)
- `hug` по ширине — пресет растёт вместе с текстом, как подпись `Button`;
- `fill` по ширине — текст занимает остаток места и переносится, соседи не сдвигаются.

### FIG-PRESET-4. Описание, которое выдаёт `tools/presets.py`, правится в генераторе
Почему: правку в JSON сотрёт следующая генерация. `validate.py` сверяет файл с генератором и до неё не пропустит.
Проверка: `python3 tools/validate.py`
Сейчас так устроены все три описания: `Button`, `IconButton`, `ImageIndicator`. После правки генератора — `python3 tools/presets.py`.
````

- [x] 4. Создать `docs/project/figma/plugin.md`:

````markdown
# Сборка и запуск плагина

Плагин строит в Figma библиотеку и документацию из набора данных `build/bundle.json`.

## Сборка

Нужен Node из `figma-plugin/.nvmrc`. Команды — из корня репозитория:

```sh
python3 tools/bundle.py                    # набор из текущей ветки: build/bundle.json
npm --prefix figma-plugin ci               # один раз
npm --prefix figma-plugin run typecheck
npm --prefix figma-plugin run build        # figma-plugin/dist/
```

`npm --prefix figma-plugin run watch` пересобирает плагин при каждой правке исходников.

## Первый запуск

В Figma Desktop: **Plugins → Development → Import plugin from manifest…**, файл `figma-plugin/manifest.json`. Дальше плагин **UI Design System** — в том же меню.

## Набор данных

| Кнопка | Что загружает |
|--------|---------------|
| «Загрузить с GitHub» | набор из `dev`: CI публикует его после слияния, страница кэшируется до 10 минут |
| «Открыть файл…» | `build/bundle.json` — набор ветки до слияния |

- Ветка и коммит набора — в строке «Источник».
- Блок «В файле» сравнивает набор с тем, из которого собран открытый файл.
- «Адрес набора» меняет адрес загрузки; пустое поле — адрес по умолчанию.

## Порядок сборки

| Шаг | Кнопка | Результат |
|-----|--------|-----------|
| 1 | «Построить foundation» | переменные, стили, символы |
| 2 | «Построить компоненты» | страницы `Components` и `Presets` |
| 3 | «Отрисовать образцы» | страница `Samples` |
| 4 | «Отрисовать экраны» | страница `Screens`: вложенные компоненты — экземпляры из шага 2 |
| 5 | «Построить документацию» | страницы документации и Release Checklist |

- Переменным с двумя режимами, `light` и `dark`, нужен платный тариф Figma.
- Тёмный режим проверяется переключением режима коллекций у страницы `Samples`.
- Ручные пункты чеклиста отмечаются в окне плагина, в блоке «Release Checklist».
````

- [x] 5. Создать `docs/project/figma/check.md`:

````markdown
# Проверка в Figma

Нужна, если PR меняет плагин, контракты, образцы, темы или пресеты. Проходит в открытом PR, до слияния. Сценарий — что открыть, что нажать и что должно получиться — пишется в «Вручную» PR.

## Шаги

1. Ассистент собирает набор и плагин из ветки PR — [plugin.md](plugin.md#сборка).
2. Пользователь открывает `build/bundle.json` в плагине, запускает сборку по сценарию и пишет «отрисовал». Через MCP плагин не запускается.
3. Ассистент проверяет структуру через Figma MCP. Не сошлась — скриншоты не снимает: сначала исправление и новая отрисовка.
4. Ассистент снимает скриншоты того, что не видно по данным: обрезка, наложения, отступы на глаз, цвета темы.
5. Пользователь смотрит сам. Замечания — новыми коммитами в тот же PR и повтор с шага 1.
6. Слияние — после подтверждения пользователя.

Figma MCP недоступен — шаги 3 и 4 пропускаются, об этом сказано в PR.

## Что проверять

| Изменение | На что смотреть |
|-----------|-----------------|
| образцы | порядок и размеры слоёв, тексты, привязка к переменным, дубли |
| компонент | Component Set на странице `Components`, страница документации |
| пресет | витрина на странице `Presets`, смысл каждого сочетания, экземпляры с `id` в панели свойств, замены из `swaps`, длинный текст |
| тема | светлый и тёмный режим |

## Figma MCP

- По умолчанию — только чтение. Ключ тестового файла ассистент берёт у пользователя: в репозитории его нет.
- Структура читается одним вызовом на все затронутые образцы. В ответе — только нужные поля: скриншоты и полные деревья намного дороже.
- Слои ищутся по меткам плагина в `sharedPluginData`, пространство `uiContracts`: `ref`, `slot`, `role`. По типу или имени не искать: первый `TEXT` в карточке — её подпись, а не текст образца.
- Один вызов возвращает одну картинку. Снимается карточка или узел, а не страница.
- Опыт — только во временном фрейме `… (temp)` на странице `Samples`, в том же сеансе он удаляется. `createInstance()` и `createRectangle()` кладут узел на текущую страницу, его сразу надо перенести во фрейм.
- Отрисованный образец меняется только для проверки поведения и с предупреждением. После этого пользователь рисует его заново.
- Figma Desktop может показывать не то, что лежит в слое. Вид на экране пользователя сверяется с данными слоя.

## Нашлось расхождение

1. Воспроизвести его на копии узла во временном фрейме и найти причину. Код по догадке не править.
2. Нужен особый случай — временный образец `samples/<случай>.json`. До коммита он удаляется. `min.json` и `max.json` руками не правятся.
3. Так устроена сама Figma — записать в спецификацию по [FIG-MAP-2](mapping.md).
````

- [x] 6. Создать `docs/project/architecture/figma-plugin.md`:

````markdown
# Устройство плагина Figma

Исходники — `figma-plugin/src/`. Как собрать и запустить — [figma/plugin.md](../figma/plugin.md).

## Файлы

| Файл | Роль |
|------|------|
| `code.ts` | основной поток: доступ к документу, открытый набор, ручные отметки |
| `ui.ts` | окно: загрузка набора, сводка, метки сборок, чеклист, отчёт |
| `ui.html` | разметка окна; сборка встраивает в неё скрипт |
| `messages.ts` | сообщения между окном и основным потоком |
| `bundle.ts` | типы набора и проверка его версии |
| `foundation.ts` | переменные, стили, символы |
| `render.ts` | отрисовка модели слоями Figma |
| `components.ts` | страница `Components`: Figma-компоненты из тел образцов |
| `presets.ts` | страница `Presets`: Component Set пресетов и витрина |
| `samples.ts` | страницы `Samples` и `Screens` |
| `documentation.ts` | страницы документации |
| `checklist.ts` | Release Checklist: автоматические пункты и ручные отметки |
| `imports.ts` | метки сборок в файле |
| `ids.ts` | идентификаторы объектов Figma и общие преобразования |
| `report.ts` | отчёт: счётчики и предупреждения |

Сборка — `figma-plugin/build.mjs` на esbuild.

## Правила

- Окно и основной поток — две программы TypeScript: `tsconfig.ui.json` и `tsconfig.json`. Типы DOM и Figma вместе несовместимы. Между собой программы общаются только через `messages.ts`.
- Модель рисует только `render.ts`. Страницы его вызывают, своей отрисовки компонентов у них нет.
- Типы набора в `bundle.ts` пишутся вручную и меняются вместе с `specifications/bundle-format.md`. Поднялась версия `bundleFormat` — в том же PR меняется `SUPPORTED_FORMAT`, иначе плагин не откроет набор.
````

- [x] 7. Запустить `git status --short docs/project` — две строки: `?? docs/project/architecture/` и `?? docs/project/figma/`
- [x] 8. Коммит: «Правила Figma в docs/project»

### Задача 3: Карта репозитория и оглавление
- Создать: `docs/project/architecture/README.md` — карта каталогов
- Создать: `docs/project/README.md` — оглавление

Тест: не применим — текст без логики; проверки языка тоже не применимы. Ссылки проверяет шаг 3.

- [x] 1. Создать `docs/project/architecture/README.md`:

````markdown
# Устройство репозитория

Контракты описывают дизайн-систему один раз. `tools/` проверяет их и собирает в набор, плагин строит по набору библиотеку в Figma.

```
contracts/ + themes/ + figma/ + screens/ + docs/overview.md
  → tools/bundle.py → build/bundle.json → figma-plugin/ → Figma
```

## Каталоги

| Каталог | Что в нём | От чего зависит |
|---------|-----------|-----------------|
| `specifications/` | форматы файлов и отображение в Figma, мета-схемы JSON | — |
| `contracts/` | сущности по слоям `foundation/`, `core/`, `components/`: контракт, README, образцы | `specifications/` |
| `themes/` | величины foundation по темам, шрифты и символы | `contracts/foundation/` |
| `figma/` | описания пресетов, элементы документации, пункты чеклиста | `contracts/` |
| `screens/` | демо-экраны: деревья моделей | `contracts/` |
| `assets/images/` | картинки для образцов | — |
| `tools/` | проверка, генерация образцов и пресетов, сборка набора | `specifications/` и все данные выше |
| `figma-plugin/` | плагин Figma — [figma-plugin.md](figma-plugin.md) | только набор `build/bundle.json` |
| `docs/overview.md` | текст страницы Overview в Figma | — |
| `docs/project/` | правила проекта | — |

## Скрипты

| Скрипт | Что делает |
|--------|------------|
| `tools/validate.py` | проверяет репозиторий; с `--base <ref>` — ещё версии спецификаций и журналы изменений |
| `tools/sync.py` | обновляет `min.json` и `max.json`, образцы в README, `.idea/jsonSchemas.xml` |
| `tools/presets.py` | записывает описания пресетов |
| `tools/bundle.py` | проверяет репозиторий и собирает набор для плагина |
| `tools/validate_model.py` | проверяет одну модель по контрактам |
| `tools/contracts.py`, `tools/samples.py`, `tools/idea.py` | общий код скриптов, сами не запускаются |

## Правила

- Плагин не читает файлы репозитория: всё, что ему нужно, попадает в набор. Новые данные — сначала `specifications/bundle-format.md` и `tools/bundle.py`, затем плагин.
- `build/` и `figma-plugin/dist/` в git не хранятся.
````

- [x] 2. Создать `docs/project/README.md`:

````markdown
# Правила проекта

Дополняют банк [engineering-standards](https://github.com/Nakulov/engineering-standards): в банке общее для всех проектов, здесь — только наше. Найди строку своей работы, прочитай её файлы целиком, после правки запусти команды.

## Что читать и запускать

| Делаешь | Читай | Запусти |
|---------|-------|---------|
| обсуждаешь или меняешь модель в `contracts/` | [contracts/README.md](contracts/README.md), затем [model.md](contracts/model.md), [files.md](contracts/files.md), [samples.md](contracts/samples.md); `specifications/schema-format.md`; для `core/` и `components/` — ещё `specifications/component-model.md` | `sync.py`, `validate.py` |
| добавляешь компонент | строку выше, [new-component.md](contracts/new-component.md) и [figma/mapping.md](figma/mapping.md) | `sync.py`, `validate.py`, `typecheck`, `build` |
| меняешь величины в `themes/` | [model.md](contracts/model.md); `specifications/schema-format.md`, раздел 9 | `validate.py` |
| меняешь `figma.json` или отображение в Figma | [figma/mapping.md](figma/mapping.md); `specifications/figma-mapping.md` | `validate.py` |
| меняешь пресет в `figma/presets/` | [figma/presets.md](figma/presets.md); `specifications/figma-mapping.md`, раздел 11 | `presets.py`, `validate.py` |
| меняешь плагин в `figma-plugin/` | [architecture/figma-plugin.md](architecture/figma-plugin.md), [figma/mapping.md](figma/mapping.md) | `typecheck`, `build` |
| меняешь скрипт `tools/*.py` | [architecture/README.md](architecture/README.md) | `ruff format`, `ruff check`, `validate.py` |
| меняешь то, что рисует плагин | [figma/check.md](figma/check.md), [figma/plugin.md](figma/plugin.md) | `bundle.py`, `build`, затем проверка в Figma |
| ищешь, где что лежит | [architecture/README.md](architecture/README.md) | — |

## Команды

Из корня репозитория:

```sh
python3 -m pip install -r tools/requirements.txt   # один раз
npm --prefix figma-plugin ci                       # один раз

python3 tools/sync.py
python3 tools/presets.py
python3 tools/validate.py --base origin/dev
python3 tools/bundle.py
python3 tools/validate_model.py <файл>             # проверить одну модель
ruff format
ruff check
npm --prefix figma-plugin run typecheck
npm --prefix figma-plugin run build
```

CI запускает то же в задании `check`, кроме `sync.py`, `presets.py` и `validate_model.py`. Забытый запуск первых двух ловит `validate.py`.

## Тесты Python

Тестов пока нет, поэтому `pytest` в `check` не запускается: без тестов он завершается с кодом 5. PR с первым тестом добавляет `pytest` в `tools/requirements.txt` и в задание `check`, а в `.coveragerc` — `fail_under` по замеру.
````

- [x] 3. Запустить `python3 -c "import re,sys,pathlib; bad=[f'{p}: {l}' for p in pathlib.Path('docs/project').rglob('*.md') for l in re.findall(r'\]\(([^)#\s]+)', p.read_text()) if not l.startswith('http') and not (p.parent/l).exists()]; print('\n'.join(bad) or 'ссылки целы'); sys.exit(bool(bad))"` — `ссылки целы`
- [x] 4. Коммит: «Карта репозитория и оглавление правил проекта»

### Задача 4: Удаление копий
- Изменить: `README.md` — целиком
- Изменить: `specifications/figma-mapping.md:4`, `:1110` — версия и ссылка
- Изменить: `specifications/bundle-format.md:4`, `:204`, `:218` — версия и ссылки
- Изменить: `specifications/component-model.md:4`, `:617` — версия и ссылка
- Изменить: `spec-versions.json:3`, `:5` — версии
- Изменить: `figma-plugin/src/bundle.ts:4` — поддерживаемая версия
- Удалить: 9 файлов и ссылку `.claude/skills/contract-authoring`

Тест: отдельный не применим — меняются тексты и номер версии. Совпадение версий проверяют `validate.py` и сборка набора.

- [ ] 1. Удалить: `git rm -r .agents/skills/contract-authoring .claude/skills/contract-authoring .claude/skills/groom .claude/skills/take WORKFLOW.md ROADMAP.md specifications/glossary.md tools/board.sh figma-plugin/README.md` — 10 строк `rm '…'`
- [ ] 2. Заменить `README.md` целиком:

````markdown
# ui-design-system

Платформонезависимая дизайн-система: компоненты, отступы, цвета и типографика описаны один раз — контрактами в JSON. По контрактам плагин строит библиотеку и документацию в Figma, по ним же проверяются модели экранов, которые приходят с сервера.

## С чего начать

```sh
python3 -m pip install -r tools/requirements.txt
python3 tools/validate.py
```

Для плагина Figma нужен ещё Node из `figma-plugin/.nvmrc` — [сборка и запуск](docs/project/figma/plugin.md).

## Где что искать

| Что | Где |
|-----|-----|
| Правила проекта и команды | [docs/project/README.md](docs/project/README.md) |
| Каталоги и скрипты | [docs/project/architecture/README.md](docs/project/architecture/README.md) |
| Форматы файлов | [specifications/](specifications/) |
| Задачи | [GitHub Issues](https://github.com/Nakulov/ui-design-system/issues) и [доска](https://github.com/users/Nakulov/projects/8) |

## Процесс

Работаем по стандарту [engineering-standards](https://github.com/Nakulov/engineering-standards): груминг → план → выполнение → PR в `dev`. Его скиллы подключены плагином в `.claude/settings.json`.
````

- [ ] 3. `specifications/figma-mapping.md`: строка 4 — `0.50` → `0.51`; пункт 6 раздела 12 — убрать ссылку на этап:

```
было:  же имён (этап 4 `ROADMAP.md`). Число режимов коллекции ограничено тарифом Figma: двум режимам темы `default`
стало: же имён. Число режимов коллекции ограничено тарифом Figma: двум режимам темы `default`
```

- [ ] 4. `specifications/bundle-format.md`: строка 4 — `0.14` → `0.15`; раздел 7:

```
было:  - Наборы тем, отличных от `default` (этап 4 `ROADMAP.md`).
стало: - Наборы тем, отличных от `default`.
```

Там же, раздел 6, правило 1 — файл проверки называется `check.yml`:

```
было:  1. **GitHub Pages — основной путь.** При каждом push в `dev` CI (job `publish` в `.github/workflows/validate.yml`)
стало: 1. **GitHub Pages — основной путь.** При каждом push в `dev` CI (job `publish` в `.github/workflows/check.yml`)
```

- [ ] 5. `specifications/component-model.md`: строка 4 — `0.13` → `0.14`; раздел 16:

```
было:  данные в дерево разворачивает приложение или сервер (привязка к данным и загрузка данных — не в модели, `ROADMAP.md`).
стало: данные в дерево разворачивает приложение или сервер (привязка к данным и загрузка данных — не в модели).
```

- [ ] 6. `spec-versions.json`: `"figmaMapping": "0.51"`, `"bundleFormat": "0.15"`; остальные строки без изменений
- [ ] 7. `figma-plugin/src/bundle.ts:4`: `export const SUPPORTED_FORMAT = "0.15";`
- [ ] 8. Запустить `python3 tools/validate.py --base origin/dev` — `Ошибок нет`
- [ ] 9. Коммит: «Копии скиллов и документы процесса удалены»

### Приёмка
- [ ] Запустить `python3 tools/validate.py --base origin/dev` — `Ошибок нет`
- [ ] Запустить `python3 tools/bundle.py` — код выхода 0, записан `build/bundle.json`
- [ ] Запустить `npm --prefix figma-plugin ci` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] Запустить `! git grep -nE 'WORKFLOW\.md|ROADMAP\.md|board\.sh|glossary\.md|contract-authoring|figma-plugin/README' -- ':!plans'` — пустой вывод, код выхода 0
- [ ] Запустить `python3 -c "import re,sys,pathlib; bad=[f'{p}: {l}' for p in [pathlib.Path('README.md'),*pathlib.Path('docs/project').rglob('*.md')] for l in re.findall(r'\]\(([^)#\s]+)', p.read_text()) if not l.startswith('http') and not (p.parent/l).exists()]; print('\n'.join(bad) or 'ссылки целы'); sys.exit(bool(bad))"` — `ссылки целы`
- [ ] Запустить `grep -q 'SUPPORTED_FORMAT = "0.15"' figma-plugin/src/bundle.ts` — код выхода 0
- [ ] Запустить `grep -q '"bundleFormat": "0.15"' spec-versions.json` — код выхода 0
- [ ] Что даёт этот PR — проверено: в оглавлении `docs/project/README.md` есть строка с файлами и командами на каждый вид работы — модель в `contracts/`, новый компонент, `themes/`, `figma.json`, пресет, плагин, `tools/*.py`, то, что рисует плагин
- [ ] Крайние случаи обработаны: версии набора и плагина совпадают (две команды `grep` выше)
- [ ] Критерии цели из «Обзора» — по пунктам
- [ ] В описании PR — таблица «Не переносим» из «Технических деталей»

## Открыто
- Нет

## После завершения
- Ручная проверка правил: пользователь читает `docs/project/` на PR и отмечает лишнее → ассистент удаляет его новым коммитом.
- Ручная проверка плагина: собрать набор и плагин из ветки → в Figma «Открыть файл…» → `build/bundle.json` → ожидается сводка набора без сообщения о версии.
- После слияния: в заметках памяти Claude заменить ссылки на удалённые файлы и скиллы.
- После слияния engineering-standards#422: новая сессия `/groom` открывает `docs/project/README.md` сама. Работу правил в деле проверяет #277.
