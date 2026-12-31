# Определения разложены по зонам

**Цель:** разложить `definitions/` сущностей по зонам ответственности (CTR-LAYOUT-4), чтобы определения одной зоны лежали в своём каталоге.
**Архитектура:** сначала правило CTR-LAYOUT-4 и валидатор, который допускает вложенные каталоги в `definitions/` (PR 1), затем перенос 75 определений восьми сущностей через `git mv` и правка путей, которые на них указывают: `$ref` с `/`, идентификаторы в `tools/`, пакеты тестов Kotlin, комментарии плагина (PR 2). Код реестра и генератора для вложенных каталогов уже готов в #488.
**Стек:** JSON-контракты, Python (`tools/`, pytest, ruff), Kotlin (генератор моделей, KMP `models`, ABI), TypeScript (комментарии плагина Figma).

---

## Ограничения
- Не трогать: генератор Kotlin `kotlin/generator/` — поиск по любой глубине и пакет по точному пути сделаны в #488.
- Не трогать: код плагина `figma-plugin/src/` — меняются только пути в комментариях JSDoc.
- Не трогать: `themes/`, `figma.json` сущностей — ссылок на переносимые файлы в них нет.
- Статусы выпуска (`releaseVersions`) не меняются — CTR-FILE-2.
- Короткие `$ref` (без `/`) не меняются: реестр и генератор ищут их на любой глубине каталога сущности (#488).

## Обзор
- Что реализуется: правило CTR-LAYOUT-4 «пакет в `definitions/` — одна зона ответственности», валидатор проверяет вложенные `definitions/` (файлы — `<Имя>.json`, каталоги — `lowerCamelCase`), 75 определений Container, TextField, ScrollList, Layout, Text, Image, Appearance, Component разложены по зонам.
- Какую проблему решает, что даёт: в плоском `definitions/` у Container 16 файлов трёх зон, у TextField — 18; зону приходится выяснять по имени каждого файла (COM-PKG-1). После раскладки зона видна по каталогу.
- Как встраивается: идентификатор контракта и пакет Kotlin — точный путь файла (#488), поэтому меняются только ссылки с `/`, зашитые идентификаторы и импорты тестов Kotlin.
- Критерии цели:
  - `python3 tools/validate.py`, `pytest`, `ruff format --check`, `ruff check`, `kotlin/gradlew -p kotlin build`, `python3 tools/bundle.py` — зелёные;
  - в `contracts/` и `themes/` нет ссылок `definitions/ContainerHorizontalAlignment`, `definitions/ContainerVerticalAlignment`, `definitions/TextContent`, `definitions/MaxLines`;
  - каждый идентификатор `STATE_TREES` и `UNREPRESENTABLE` указывает на существующий контракт — тест;
  - CTR-LAYOUT-4 описан в `layout.md`, `files.md` п. 3 ссылается на него;
  - импорт в пустой файл Figma без ошибок, новые идентификаторы в `sharedPluginData` (вручную).

## Контекст
- Задействованные файлы:
  - `tools/validation/check_layout.py:127-134` — `_service_folder_problems` запрещает вложенные каталоги в `definitions/`
  - `tests/test_check_layout.py:23-57` — допустимые и посторонние пути сущности
  - `tools/registry/contracts.py:53-56,762-763` — `STATE_TREES` с идентификатором `TextFieldStates`
  - `tools/validation/check_figma.py:12` — `UNREPRESENTABLE` (идентификаторы Event не меняются)
  - `docs/project/contracts/layout.md` — CTR-LAYOUT-1…3; `files.md:49-51` — п. 3 «плоско, без вложенных каталогов», `files.md:61` — строка `definitions/` таблицы служебных имён
  - `contracts/components/scrollList/definitions/ScrollList{Horizontal,Vertical}.json:8,22` — `$ref` на выравнивания Container
  - `contracts/components/textField/definitions/Placeholder.json:8` — `$ref` на `TextContent`; `TextFieldMultiLines.json:16` — на `MaxLines`
  - `kotlin/models/src/desktopTest/` — спеки `TextFieldLinesSpec`, `LayoutDimensionSpec` в пакетах определений; импорты в `UiDesignJsonSpecData.kt`, `ProductBanner.kt`, `PressableSpecData.kt`, `PressableStatesSpecData.kt`
  - `figma-plugin/src/render/**` — 7 файлов с путями переносимых определений в JSDoc
- Паттерны: сообщения валидатора — `Problem(path, "<текст> (<документ>, <раздел>)")`; тесты по настоящему репозиторию — `load_registry()` (`tests/test_contracts.py:495`); пакет Kotlin — путь от `contracts/` в нижнем регистре (`format.md:632`).
- Зависимости: `python3 tools/sync.py` пересобирает `.idea/jsonSchemas.xml`; `kotlin/gradlew -p kotlin updateKotlinAbi` — `kotlin/models/api/{android,desktop}/models.api`.

## Структура файлов

PR 1:
- Изменить: `docs/project/contracts/layout.md` — CTR-LAYOUT-4; пример `definitions/TextColor.json` вместо `TextSpan.json`
- Изменить: `docs/project/contracts/files.md:49-51,61` — п. 3 и строка `definitions/` ссылаются на CTR-LAYOUT-4
- Изменить: `docs/project/contracts/README.md:11` — строка `CTR-LAYOUT` упоминает определения
- Изменить: `tools/validation/check_layout.py:14,43-44,127-134` — `definitions/` проверяется на любой глубине; вход: `_definitions_problems(repo: Repo) -> Iterator[Problem]`
- Изменить: `tests/test_check_layout.py` — вложенные каталоги допустимы, имя каталога и посторонний файл на глубине
- Изменить: `tests/test_contracts.py` — идентификаторы `STATE_TREES` существуют
- Изменить: `tests/test_check_figma.py` — идентификаторы `UNREPRESENTABLE` существуют
- Изменить: `.coveragerc` — `fail_under` по замеру, только если замер вырос

PR 2:
- Перенести (`git mv`): 75 файлов `contracts/**/definitions/` — по таблицам задач 4–8
- Изменить при переносе: `ScrollListHorizontal.json`, `ScrollListVertical.json`, `Placeholder.json`, `TextFieldMultiLines.json` — `$ref` с `/`
- Изменить: `tools/registry/contracts.py:53-56,763` — `TextFieldStates` → `…/edge/`
- Изменить (порождённые): `.idea/jsonSchemas.xml`, `kotlin/models/api/android/models.api`, `kotlin/models/api/desktop/models.api`
- Перенести с правкой `package`/`import`: `TextFieldLinesSpec.kt`, `TextFieldLinesSpecData.kt` → `…/textfield/definitions/lines/`; `LayoutDimensionSpec.kt`, `LayoutDimensionSpecData.kt` → `…/layout/definitions/dimension/` (KT-TEST-1)
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/UiDesignJsonSpecData.kt:5-7`, `ProductBanner.kt:5-10`, `components/pressable/PressableSpecData.kt:6-12`, `components/pressable/definitions/PressableStatesSpecData.kt:5-11` — импорты
- Изменить: `figma-plugin/src/render/core/model.ts`, `components/textField/textField.ts`, `components/textField/textFieldForm.ts`, `components/image/image.ts`, `components/image/imageForm.ts`, `components/container/containerForm.ts`, `components/text/textForm.ts` — пути в JSDoc
- Изменить: `docs/project/contracts/files.md:25-27` — дерево примера `layout/definitions/`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — раскладка по COM-PKG-1, образец Container.
- Решения:
  - уровень `definitions/` заводится, только если делит определения хотя бы на две зоны и в каталоге два файла или больше (COM-PKG-1) — журнал груминга, 1/2;
  - имя каталога — по зоне, `lowerCamelCase`, общего `variants/` нет (COM-PKG-4) — журнал груминга;
  - `oneOf` лежит со своими видами; определение одного пользователя — с ним; общее — уровнем выше — журнал груминга;
  - валидатор проверяет на любой глубине `definitions/`: файлы — `<Имя>.json`, каталоги — `lowerCamelCase`; зоны и «от двух файлов» — ревью — изменено при плане (груминг: «новых проверок валидатора нет»): запрет вложенных каталогов в `check_layout.py` пришлось снимать, имя каталога проверяется тем же `LOWER_CAMEL`, что имя сущности;
  - тест `UNREPRESENTABLE` — в `tests/test_check_figma.py`, а не в `tests/test_contracts.py` (PY-TEST-1) — изменено при плане;
  - пути в комментариях плагина правятся в этой задаче — изменено при плане (груминг: «плагин не меняется»): иначе комментарии указывают на несуществующие файлы;
  - импорты `PressableSpecData.kt`, `PressableStatesSpecData.kt` — дополнено при плане: они импортируют `ComponentIndicator`, `LayoutDimension`, `LayoutSizing`.
- Как вписывается в систему: идентификатор — путь файла; перенос меняет идентификаторы, пакеты Kotlin и объекты Figma (#94 удаляет объекты со старыми идентификаторами).
- Обратная совместимость: не нужна — внешних моделей со ссылками на определения нет, публикация Kotlin — сборка `dev`, живых макетов Figma нет (журнал груминга).
- Запасной: нет — подход решён на груминге, других вариантов при плане не всплыло.
- Отклонено: уровни эпика «поле → роль → контекст» с `variants/` — `variants/` нарушает COM-PKG-4, уровень из одной зоны — COM-PKG-1; механическое правило по `$ref` — не видит назначения файлов (журнал груминга).

## Технические детали
- Раскладка (итог):
  - Container: `definitions/arrangement/` — `ContainerArrangement`, `ContainerOverlay`, `ContainerHorizontal`, `ContainerHorizontalWrap`, `ContainerVertical`, `ContainerVerticalWrap`; `alignment/` — `ContainerHorizontalAlignment`, `ContainerVerticalAlignment`, `ContainerRowAlignment`; `distribution/` — `ContainerDistributionMode`; `distribution/horizontal/` — `ContainerHorizontalDistribution`, `ContainerHorizontalPacked`; `distribution/vertical/` — `ContainerVerticalDistribution`, `ContainerVerticalPacked`; `distribution/line/` — `ContainerLineDistribution`, `ContainerLinePacked`
  - ScrollList: `definitions/ScrollListGridTracks`; `content/` — `ScrollListContent`, `…Horizontal`, `…Vertical`, `…Pager`, `…HorizontalGrid`, `…VerticalGrid`; `element/` — `ScrollListElement`, `…Header`, `…Item`; `gridElement/` — `ScrollListGridElement`, `…GridItem`; `gridElement/span/` — `…GridSpan`, `…GridSpanMode`
  - Text: `definitions/` — `TextAlignment`, `TextColor`, `TextDecoration`, `TextTruncation`; `maxLines/` — `MaxLines`, `MaxLinesMode`; `content/` — `TextContent`, `TextRich`; `content/span/` — `TextSpan`, `TextSpanIcon`, `TextSpanText`
  - TextField: `definitions/` — `TextFieldColor`, `TextFieldValue`; `clearButton/` — `ClearButton`, `ClearButtonVisibility`; `keyboard/` — `Keyboard`, `Autocorrect`, `Capitalization`, `ContentType`, `KeyboardType`, `ReturnKey`; `placeholder/` — `Placeholder`, `PlaceholderColor`; `edge/` — `TextFieldEdge`, `EdgeAlignment`, `TextFieldStates`; `lines/` — `TextFieldLines`, `TextFieldLinesMode`, `TextFieldMultiLines`
  - Layout: `definitions/dimension/` — `LayoutDimension`, `LayoutSizing`, `LayoutSizingMode`; `position/` — `LayoutPosition`, `LayoutPositionMode`; `position/pinned/` — `LayoutPinned`, `LayoutPinOffset`, `LayoutPinReference`; `position/pinned/horizontal/` — `LayoutPinHorizontal`, `LayoutPinStretchHorizontal`; `position/pinned/vertical/` — `LayoutPinVertical`, `LayoutPinStretchVertical`
  - Image: `definitions/ImageSource`; `remote/` — `ImageRemote`, `ImageOrigin`, `ImageScale`, `ImageAlignment`; `resource/` — `ImageResource`, `ImageResourceIcon`
  - Appearance: `definitions/` — `AppearanceControl`, `AppearanceSelectable`, `AppearanceFocusable`; `plain/` — `AppearancePlain`, `AppearanceFill`, `AppearanceStroke`
  - Component: `definitions/` — `ComponentId`, `ComponentTestId`; `indicator/` — `ComponentIndicator`, `ComponentIndicatorAnchor`
  - Плоско: Badge, Padding, Elevation, Spacing, Size, BorderWidth, CornerRadius, Pressable, Event, Color, Icon, Typography
- Пакет Kotlin — каталог в нижнем регистре: `clearButton/` → `clearbutton`, `maxLines/` → `maxlines`, `gridElement/` → `gridelement`.
- Поток обработки: не меняется — меняются пути и идентификаторы.
- Ошибки: старый `$ref` с `/` → «не найден» в `validate.py` и `ContractIndex.getSource`; устаревший идентификатор `STATE_TREES` или `UNREPRESENTABLE` → падает новый тест (задача 3); забытый `updateKotlinAbi` → `checkKotlinAbi` в `kotlin build`.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: вложенные `definitions/` разрешены правилом и валидатором
  - [ ] Задача 1: Правило CTR-LAYOUT-4
  - [ ] Задача 2: Валидатор проверяет `definitions/` на любой глубине
  - [ ] Задача 3: Зашитые идентификаторы проверяются тестом
  - [ ] Приёмка
- PR 2: определения восьми сущностей разложены по зонам
  - [ ] Задача 4: Container
  - [ ] Задача 5: ScrollList
  - [ ] Задача 6: Text
  - [ ] Задача 7: TextField
  - [ ] Задача 8: Layout, Appearance, Component
  - [ ] Задача 9: Image
  - [ ] Задача 10: Пример дерева в `files.md`
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Импорт набора в пустой файл Figma: PluginTest пересобирается без ошибок, в `sharedPluginData` объектов — новые идентификаторы (например, `components/textField/definitions/edge/TextFieldStates`).
- Ревью раскладки по CTR-LAYOUT-4.

## PR 1: вложенные `definitions/` разрешены правилом и валидатором
**Объём:** `docs/project/contracts/{layout,files,README}.md` — правило; `tools/validation/check_layout.py`, `tests/test_check_layout.py` — проверка; `tests/test_contracts.py`, `tests/test_check_figma.py` — зашитые идентификаторы; `.coveragerc` — порог; ≈ 8 файлов

### Задача 1: Правило CTR-LAYOUT-4
- Изменить: `docs/project/contracts/layout.md` — вступление, примеры, новое правило
- Изменить: `docs/project/contracts/files.md:49-51,61` — п. 3 и таблица
- Изменить: `docs/project/contracts/README.md:11` — строка префикса

Тест: не применим — текст правил без логики; проверки языка не применимы.

- [ ] 1. `docs/project/contracts/layout.md`, вступление — заменить
  ```
  Дополняет COM-PKG банка [engineering-standards](https://github.com/Nakulov/engineering-standards) (`docs/code-style/common/packages.md`): что лежит в корне каталога сущности `contracts/<слой>/<сущность>/` и где её документация. Список служебных имён — [Структура каталогов](files.md#структура-каталогов), п. 5.
  ```
  на
  ```
  Дополняет COM-PKG банка [engineering-standards](https://github.com/Nakulov/engineering-standards) (`docs/code-style/common/packages.md`): что лежит в корне каталога сущности `contracts/<слой>/<сущность>/`, где её документация и как разложены определения. Список служебных имён — [Структура каталогов](files.md#структура-каталогов), п. 5.
  ```
  В дереве под вступлением и в блоке «Разрешено» CTR-LAYOUT-1 (второй `definitions/`) строку `    TextSpan.json` заменить на `    TextColor.json` (блок «Запрещено» с `TextSpan.json` в корне не трогать): `TextSpan` после PR 2 лежит в `content/span/`, `TextColor` остаётся в корне `definitions/`.
- [ ] 2. `docs/project/contracts/layout.md` — в конец файла добавить:
  ````
  ### CTR-LAYOUT-4. Каталог в `definitions/` — одна зона ответственности
  Сужает `COM-PKG-1` для определений сущности. Пакет Kotlin — путь каталога в нижнем регистре ([Типы в коде](format.md#типы-в-коде)): `distribution/horizontal/` — `…container.definitions.distribution.horizontal`.
  Почему: по каталогу видно, где искать определение и что заденет правка; в плоском `definitions/` Container шестнадцать файлов трёх зон, и зону приходится выяснять по имени каждого.
  Проверка: `validate.py` — в `definitions/` только `<Имя>.json` и каталоги в `lowerCamelCase`; ревью — зоны, имена по зоне, число файлов
  - Каталог заводится, только если делит определения своего уровня хотя бы на две зоны и в нём два файла или больше. Зона одна — уровень плоский при любом числе файлов: `badge/definitions/`, `spacing/definitions/`.
  - `oneOf` лежит вместе со своими видами: `arrangement/` — `ContainerArrangement` и пять видов раскладки.
  - Определение, которым пользуется один контракт, лежит с ним; общее — уровнем выше, где сходятся его пользователи: `ScrollListGridTracks` — в корне `definitions/`, им пользуются обе сетки.
  - Общие определения одного назначения — каталог по назначению: `alignment/` — три выравнивания Container.
  - Имя каталога — по зоне, в `lowerCamelCase`, не по виду файла (`COM-PKG-4`): не `variants/`, не `enums/`.

  ```text
  // Запрещено — три зоны вперемешку
  container/definitions/
    ContainerArrangement.json
    ContainerHorizontal.json
    ContainerHorizontalAlignment.json
    ContainerHorizontalDistribution.json
    ContainerHorizontalPacked.json
    ContainerDistributionMode.json
    …

  // Разрешено
  container/definitions/
    arrangement/
      ContainerArrangement.json
      ContainerHorizontal.json
      …
    alignment/
      ContainerHorizontalAlignment.json
      …
    distribution/
      ContainerDistributionMode.json
      horizontal/
        ContainerHorizontalDistribution.json
        ContainerHorizontalPacked.json
      …
  ```
  ````
- [ ] 3. `docs/project/contracts/files.md:49-51` — заменить
  ```
  3. Вспомогательные определения сущности — файлы `<Имя>.json` в каталоге `definitions/`, плоско, без вложенных
     каталогов. На каждое вспомогательное определение есть ссылка. Имена контрактов, главных и вспомогательных,
     уникальны во всём `contracts/`: имя контракта — имя класса ([Типы в коде](format.md#типы-в-коде)). Раскладка каталога — [layout.md](layout.md).
  ```
  на
  ```
  3. Вспомогательные определения сущности — файлы `<Имя>.json` в каталоге `definitions/` и его подкаталогах; раскладка
     по зонам — CTR-LAYOUT-4 в [layout.md](layout.md). На каждое вспомогательное определение есть ссылка. Имена
     контрактов, главных и вспомогательных, уникальны во всём `contracts/`: имя контракта — имя класса ([Типы в коде](format.md#типы-в-коде)).
  ```
- [ ] 4. `docs/project/contracts/files.md:61` — в строке таблицы `definitions/` ячейку `Правило 3 этого списка.` заменить на `Правило 3 этого списка, CTR-LAYOUT-4 в [layout.md](layout.md).`; ширину столбцов таблицы выровнять пробелами, как у соседних строк.
- [ ] 5. `docs/project/contracts/README.md:11` — `раскладка каталога сущности: корень, документация` → `раскладка каталога сущности: корень, документация, определения`.
- [ ] 6. Запустить `python3 tools/validate.py` — `Ошибок нет` (ссылки и якоря документации целы).
- [ ] 7. Коммит — «Правило CTR-LAYOUT-4: определения по зонам ответственности».

### Задача 2: Валидатор проверяет `definitions/` на любой глубине
- Изменить: `tools/validation/check_layout.py:14,43-44,127-134` — снять запрет вложенных каталогов, добавить `_definitions_problems`
- Изменить: `tests/test_check_layout.py:10-12,23-57` — допустимые вложенные каталоги, ошибки имени каталога и файла

Изменение поведения.

- [ ] 1. Падающий тест. `tests/test_check_layout.py` — после `README_WHERE = …` (строка 12) добавить:
  ```python
  LAYOUT_WHERE = "(docs/project/contracts/layout.md, CTR-LAYOUT-4)"
  ```
  В `test_valid_folders` кортеж `names` дополнить строкой после `"definitions/SizeScale.json",`:
  ```python
        "definitions/scale/step/SizeScaleStep.json",
  ```
  В `parametrize` для `test_foreign_path` заменить два случая
  ```python
        (
            f"{ENTITY}/definitions/size.json",
            f"{ENTITY}/definitions/size.json: в definitions/ только файлы <Имя>.json, без вложенных каталогов {WHERE}",
        ),
        (
            f"{ENTITY}/definitions/old/A.json",
            f"{ENTITY}/definitions/old: в definitions/ только файлы <Имя>.json, без вложенных каталогов {WHERE}",
        ),
  ```
  на
  ```python
        (
            f"{ENTITY}/definitions/size.json",
            f"{ENTITY}/definitions/size.json: в definitions/ только файлы <Имя>.json {WHERE}",
        ),
        (
            f"{ENTITY}/definitions/scale/notes.md",
            f"{ENTITY}/definitions/scale/notes.md: в definitions/ только файлы <Имя>.json {WHERE}",
        ),
        (
            f"{ENTITY}/definitions/Old/A.json",
            f"{ENTITY}/definitions/Old: имя каталога в definitions/ не в lowerCamelCase {LAYOUT_WHERE}",
        ),
  ```
- [ ] 2. Запустить `pytest tests/test_check_layout.py --no-cov` — падает: `test_valid_folders` — `assert [Problem(...definitions/scale: в definitions/ только файлы <Имя>.json, без вложенных каталогов ...)] == []`; три случая `test_foreign_path` — сообщение со старым текстом «без вложенных каталогов» или пустой список не равен ожидаемому.
- [ ] 3. Минимальный код. `tools/validation/check_layout.py` — после `README_WHERE = …` (строка 14) добавить:
  ```python
  LAYOUT_WHERE = "(docs/project/contracts/layout.md, CTR-LAYOUT-4)"
  ```
  В `check_contract_folders` после цикла
  ```python
      for path in _folders(repo, "contracts", ITEM_DEPTH + 1):
          yield from _service_folder_problems(repo, path)
  ```
  добавить строку
  ```python
      yield from _definitions_problems(repo)
  ```
  `_service_folder_problems` заменить целиком на
  ```python
  def _service_folder_problems(repo: Repo, path: Path) -> Iterator[Problem]:
      folder = path.parent.name
      is_json = path in repo.files and path.suffix == ".json"
      if folder in ("samples", DEMOS) and not is_json:
          yield Problem(path, f"в {folder}/ только файлы <имя>.json {WHERE}")


  def _definitions_problems(repo: Repo) -> Iterator[Problem]:
      """Проверяет definitions/ на любой глубине: файлы — <Имя>.json, каталоги — в lowerCamelCase."""
      inside = sorted(
          path
          for path in repo.files
          if path.parts[0] == "contracts"
          and len(path.parts) > ITEM_DEPTH
          and path.parts[ITEM_DEPTH - 1] == DEFINITIONS
      )
      folders = sorted({parent for path in inside for parent in path.parents if len(parent.parts) > ITEM_DEPTH})
      for folder in folders:
          if LOWER_CAMEL.fullmatch(folder.name) is None:
              yield Problem(folder, f"имя каталога в {DEFINITIONS}/ не в lowerCamelCase {LAYOUT_WHERE}")
      for path in inside:
          if not _is_contract_name(path):
              yield Problem(path, f"в {DEFINITIONS}/ только файлы <Имя>.json {WHERE}")
  ```
- [ ] 4. Запустить `pytest tests/test_check_layout.py --no-cov` — `N passed`.
- [ ] 5. Запустить проверки языка: `ruff format` (после правки), `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — `Ошибок нет`.
- [ ] 6. Коммит — тест и код вместе: «Валидатор допускает вложенные каталоги в definitions/».

### Задача 3: Зашитые идентификаторы проверяются тестом
- Изменить: `tests/test_contracts.py:7-19` и конец файла — `STATE_TREES`
- Изменить: `tests/test_check_figma.py:5-6` и конец файла — `UNREPRESENTABLE`

Тест на существующие данные: код не меняется, тест зелёный сразу и падает, когда идентификатор устарел (задача 7 переносит `TextFieldStates`).

- [ ] 1. Тест. `tests/test_contracts.py` — в импорт `from registry.contracts import (…)` после `ROOT,` добавить строку `    STATE_TREES,`; в конец файла добавить:
  ```python


  @pytest.mark.parametrize("ident", sorted(STATE_TREES))
  def test_state_tree_exists(ident: str) -> None:
      assert ident in load_registry().by_id
  ```
  `tests/test_check_figma.py` — импорты строк 5–6 заменить на
  ```python
  from registry.contracts import ROOT, Contract, Registry, load_registry
  from validation.check_figma import (
      UNREPRESENTABLE,
      check_figma_components,
      check_figma_foundation,
      check_unrepresentable,
  )
  ```
  в конец файла добавить:
  ```python


  @pytest.mark.parametrize("ident", sorted(UNREPRESENTABLE))
  def test_unrepresentable_exists(ident: str) -> None:
      assert ident in load_registry().by_id
  ```
- [ ] 2. Запустить `pytest tests/test_contracts.py tests/test_check_figma.py --no-cov` — `N passed`.
- [ ] 3. Запустить проверки языка: `ruff format` (после правки), `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден.
- [ ] 4. Порог покрытия: в выводе `pytest` строка `TOTAL … <процент>%`; процент, округлённый вниз, больше `fail_under = 95` в `.coveragerc` — поднять `fail_under` до него (PY-TEST-2); не больше — `.coveragerc` не трогать.
- [ ] 5. Коммит — «Тест: зашитые идентификаторы контрактов существуют».

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `pytest` — `N passed`, порог покрытия пройден
- [ ] Запустить `ruff format --check` — `N files already formatted`
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Что даёт этот PR — проверено: вложенный `definitions/scale/step/SizeScaleStep.json` допустим, `definitions/Old/` и `definitions/scale/notes.md` — ошибки
- [ ] Крайние случаи обработаны: файл в корне `definitions/` — как раньше; каталог на любой глубине проверяется по имени

## PR 2: определения восьми сущностей разложены по зонам
**Объём:** 75 `git mv` в `contracts/**/definitions/` (4 с правкой `$ref`); `tools/registry/contracts.py`; `.idea/jsonSchemas.xml`, `kotlin/models/api/*/models.api` — порождённые; 4 теста Kotlin с правкой импортов (+ 4 спеки, перенесённые с правкой `package`/`import`); 7 файлов плагина; `docs/project/contracts/files.md`; ≈ 20 файлов

Общее для задач 4–9: тест: не применим к самим переносам — их проверяют `validate.py` (ссылки, раскладка), `updateKotlinAbi` и сборка Kotlin (пакеты); каталоги создаются `mkdir -p`, файлы переносятся `git mv <файлы> <каталог>/`, одна команда на каталог. Команды проекта после правки контрактов: `python3 tools/sync.py`, `python3 tools/validate.py`, `kotlin/gradlew -p kotlin updateKotlinAbi`; порождённые `.idea/jsonSchemas.xml` и `models.api` — в коммит задачи.

### Задача 4: Container
- Перенести: 16 файлов `contracts/components/container/definitions/`
- Изменить: `contracts/components/scrollList/definitions/ScrollListHorizontal.json:8,22`, `ScrollListVertical.json:8,22` — `$ref` на выравнивания
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/UiDesignJsonSpecData.kt:5-7` — импорты
- Изменить: `figma-plugin/src/render/components/container/containerForm.ts:12` — путь в JSDoc

Каталог `contracts/components/container/definitions/`:

| Каталог | Файлы |
|---------|-------|
| `arrangement/` | `ContainerArrangement`, `ContainerOverlay`, `ContainerHorizontal`, `ContainerHorizontalWrap`, `ContainerVertical`, `ContainerVerticalWrap` |
| `alignment/` | `ContainerHorizontalAlignment`, `ContainerVerticalAlignment`, `ContainerRowAlignment` |
| `distribution/` | `ContainerDistributionMode` |
| `distribution/horizontal/` | `ContainerHorizontalDistribution`, `ContainerHorizontalPacked` |
| `distribution/vertical/` | `ContainerVerticalDistribution`, `ContainerVerticalPacked` |
| `distribution/line/` | `ContainerLineDistribution`, `ContainerLinePacked` |

- [ ] 1. `mkdir -p` шести каталогов таблицы; `git mv` файлов `<Имя>.json` по таблице.
- [ ] 2. `ScrollListHorizontal.json:8` и `ScrollListVertical.json:22`: `"components/container/definitions/ContainerVerticalAlignment"` → `"components/container/definitions/alignment/ContainerVerticalAlignment"`; `ScrollListHorizontal.json:22` и `ScrollListVertical.json:8`: `"components/container/definitions/ContainerHorizontalAlignment"` → `"components/container/definitions/alignment/ContainerHorizontalAlignment"`.
- [ ] 3. `UiDesignJsonSpecData.kt:5-7` заменить на
  ```kotlin
  import io.github.nakulov.uidesign.components.container.definitions.alignment.ContainerRowAlignment
  import io.github.nakulov.uidesign.components.container.definitions.arrangement.ContainerArrangement
  import io.github.nakulov.uidesign.components.container.definitions.distribution.horizontal.ContainerHorizontalDistribution
  ```
- [ ] 4. `containerForm.ts:12` заменить на
  ```ts
  /** Положение детей наложения (contracts/components/container/definitions/arrangement/ContainerOverlay.json). */
  ```
- [ ] 5. Запустить `python3 tools/sync.py` — `обновлён .idea/jsonSchemas.xml`; `python3 tools/validate.py` — `Ошибок нет`; `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`.
- [ ] 6. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL` (тесты, detekt, порог покрытия).
- [ ] 7. Запустить `npm --prefix figma-plugin run format` (после правки), затем `npm --prefix figma-plugin run typecheck` — код выхода 0; `node --test 'figma-plugin/src/**/*.test.ts'` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0.
- [ ] 8. Коммит — переносы, правки, `.idea/jsonSchemas.xml`, `models.api`: «Определения Container разложены по зонам».

### Задача 5: ScrollList
- Перенести: 13 файлов `contracts/components/scrollList/definitions/` (`ScrollListGridTracks.json` остаётся в корне)

| Каталог | Файлы |
|---------|-------|
| `content/` | `ScrollListContent`, `ScrollListHorizontal`, `ScrollListVertical`, `ScrollListPager`, `ScrollListHorizontalGrid`, `ScrollListVerticalGrid` |
| `element/` | `ScrollListElement`, `ScrollListHeader`, `ScrollListItem` |
| `gridElement/` | `ScrollListGridElement`, `ScrollListGridItem` |
| `gridElement/span/` | `ScrollListGridSpan`, `ScrollListGridSpanMode` |

- [ ] 1. `mkdir -p` четырёх каталогов; `git mv` по таблице.
- [ ] 2. Запустить `python3 tools/sync.py` — `обновлён .idea/jsonSchemas.xml`; `python3 tools/validate.py` — `Ошибок нет`; `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`.
- [ ] 3. Коммит — «Определения ScrollList разложены по зонам».

### Задача 6: Text
- Перенести: 7 файлов `contracts/components/text/definitions/`
- Изменить: `contracts/components/textField/definitions/Placeholder.json:8`, `TextFieldMultiLines.json:16` — `$ref`
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/components/textfield/definitions/TextFieldLinesSpec.kt:6`, `TextFieldLinesSpecData.kt:3` — импорт `MaxLines`
- Изменить: `figma-plugin/src/render/components/text/textForm.ts:6,8,10,12` — пути в JSDoc

| Каталог | Файлы |
|---------|-------|
| `maxLines/` | `MaxLines`, `MaxLinesMode` |
| `content/` | `TextContent`, `TextRich` |
| `content/span/` | `TextSpan`, `TextSpanIcon`, `TextSpanText` |

- [ ] 1. `mkdir -p` трёх каталогов; `git mv` по таблице.
- [ ] 2. `Placeholder.json:8`: `"components/text/definitions/TextContent"` → `"components/text/definitions/content/TextContent"`; `TextFieldMultiLines.json:16`: `"components/text/definitions/MaxLines"` → `"components/text/definitions/maxLines/MaxLines"`.
- [ ] 3. В `TextFieldLinesSpec.kt:6` и `TextFieldLinesSpecData.kt:3` строку импорта заменить на
  ```kotlin
  import io.github.nakulov.uidesign.components.text.definitions.maxlines.MaxLines
  ```
- [ ] 4. `textForm.ts:6,8,10,12` заменить на
  ```ts
  /** Текстовый фрагмент (contracts/components/text/definitions/content/span/TextSpanText.json). */
  ```
  ```ts
  /** Фрагмент-символ (contracts/components/text/definitions/content/span/TextSpanIcon.json). */
  ```
  ```ts
  /** Фрагмент: текст или символ (contracts/components/text/definitions/content/span/TextSpan.json). */
  ```
  ```ts
  /** Содержимое `Text` (contracts/components/text/definitions/content/TextContent.json). */
  ```
- [ ] 5. Запустить `python3 tools/sync.py`, `python3 tools/validate.py` — `Ошибок нет`; `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`.
- [ ] 6. Запустить `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`.
- [ ] 7. Проверки плагина — как в задаче 4, шаг 7.
- [ ] 8. Коммит — «Определения Text разложены по зонам».

### Задача 7: TextField
- Перенести: 16 файлов `contracts/components/textField/definitions/` (`TextFieldColor.json`, `TextFieldValue.json` остаются в корне)
- Изменить: `tools/registry/contracts.py:53-56,763` — идентификатор `TextFieldStates`
- Перенести с правкой `package`: `TextFieldLinesSpec.kt`, `TextFieldLinesSpecData.kt` → `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/components/textfield/definitions/lines/`
- Изменить: `figma-plugin/src/render/components/textField/textField.ts:33,35,37,39`, `textFieldForm.ts:10` — пути в JSDoc

| Каталог | Файлы |
|---------|-------|
| `clearButton/` | `ClearButton`, `ClearButtonVisibility` |
| `keyboard/` | `Keyboard`, `Autocorrect`, `Capitalization`, `ContentType`, `KeyboardType`, `ReturnKey` |
| `placeholder/` | `Placeholder`, `PlaceholderColor` |
| `edge/` | `TextFieldEdge`, `EdgeAlignment`, `TextFieldStates` |
| `lines/` | `TextFieldLines`, `TextFieldLinesMode`, `TextFieldMultiLines` |

Изменение поведения для `STATE_TREES`: тест задачи 3 ловит устаревший идентификатор.

- [ ] 1. `mkdir -p` пяти каталогов; `git mv` по таблице.
- [ ] 2. Запустить `pytest tests/test_contracts.py --no-cov -k test_state_tree_exists` — падает: `assert 'components/textField/definitions/TextFieldStates' in {...}`.
- [ ] 3. `tools/registry/contracts.py:53-56` заменить на
  ```python
  # Объекты деревьев состояний: деревья одного объекта — состояния одного элемента
  # (contracts/components/pressable/definitions/PressableStates.json,
  # contracts/components/textField/definitions/edge/TextFieldStates.json).
  STATE_TREES = {
      "components/pressable/definitions/PressableStates",
      "components/textField/definitions/edge/TextFieldStates",
  }
  ```
  в строке 763 (докстринг `tree_errors`) путь `contracts/components/textField/definitions/TextFieldStates.json` заменить на `contracts/components/textField/definitions/edge/TextFieldStates.json`.
- [ ] 4. Запустить `pytest tests/test_contracts.py --no-cov` — `N passed`.
- [ ] 5. `mkdir -p kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/components/textfield/definitions/lines`; `git mv` `TextFieldLinesSpec.kt` и `TextFieldLinesSpecData.kt` туда; в обоих первую строку заменить на
  ```kotlin
  package io.github.nakulov.uidesign.components.textfield.definitions.lines
  ```
- [ ] 6. `textField.ts:33,35,37,39` и `textFieldForm.ts:10` заменить на
  ```ts
  /** Подсказка поля (contracts/components/textField/definitions/placeholder/Placeholder.json). */
  ```
  ```ts
  /** Край поля (contracts/components/textField/definitions/edge/TextFieldEdge.json). */
  ```
  ```ts
  /** Кнопка очистки (contracts/components/textField/definitions/clearButton/ClearButton.json). */
  ```
  ```ts
  /** Строки поля (contracts/components/textField/definitions/lines/TextFieldLines.json). */
  ```
  ```ts
  /** Когда видна кнопка очистки (contracts/components/textField/definitions/clearButton/ClearButtonVisibility.json). */
  ```
- [ ] 7. Запустить `python3 tools/sync.py`, `python3 tools/validate.py` — `Ошибок нет`; `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`.
- [ ] 8. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог пройден; проверки плагина — как в задаче 4, шаг 7.
- [ ] 9. Коммит — «Определения TextField разложены по зонам».

### Задача 8: Layout, Appearance, Component
- Перенести: 12 файлов `contracts/core/layout/definitions/`, 3 — `contracts/core/appearance/definitions/`, 2 — `contracts/core/component/definitions/`
- Перенести с правкой `package`: `LayoutDimensionSpec.kt`, `LayoutDimensionSpecData.kt` → `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/core/layout/definitions/dimension/`
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/ProductBanner.kt:5-10`, `components/pressable/PressableSpecData.kt:6-12`, `components/pressable/definitions/PressableStatesSpecData.kt:5-11` — импорты
- Изменить: `figma-plugin/src/render/core/model.ts:6,8,10,16,22,31,33,50,52` — пути в JSDoc

| Каталог | Файлы |
|---------|-------|
| `core/layout/definitions/dimension/` | `LayoutDimension`, `LayoutSizing`, `LayoutSizingMode` |
| `core/layout/definitions/position/` | `LayoutPosition`, `LayoutPositionMode` |
| `core/layout/definitions/position/pinned/` | `LayoutPinned`, `LayoutPinOffset`, `LayoutPinReference` |
| `core/layout/definitions/position/pinned/horizontal/` | `LayoutPinHorizontal`, `LayoutPinStretchHorizontal` |
| `core/layout/definitions/position/pinned/vertical/` | `LayoutPinVertical`, `LayoutPinStretchVertical` |
| `core/appearance/definitions/plain/` | `AppearancePlain`, `AppearanceFill`, `AppearanceStroke` |
| `core/component/definitions/indicator/` | `ComponentIndicator`, `ComponentIndicatorAnchor` |

- [ ] 1. `mkdir -p` семи каталогов (от `contracts/`); `git mv` по таблице.
- [ ] 2. `mkdir -p kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/core/layout/definitions/dimension`; `git mv` `LayoutDimensionSpec.kt` и `LayoutDimensionSpecData.kt` туда; в обоих первую строку заменить на
  ```kotlin
  package io.github.nakulov.uidesign.core.layout.definitions.dimension
  ```
- [ ] 3. В `ProductBanner.kt`, `PressableSpecData.kt`, `PressableStatesSpecData.kt` строки
  ```kotlin
  import io.github.nakulov.uidesign.core.component.definitions.ComponentId
  import io.github.nakulov.uidesign.core.component.definitions.ComponentIndicator
  import io.github.nakulov.uidesign.core.component.definitions.ComponentTestId
  ```
  заменить на
  ```kotlin
  import io.github.nakulov.uidesign.core.component.definitions.ComponentId
  import io.github.nakulov.uidesign.core.component.definitions.ComponentTestId
  import io.github.nakulov.uidesign.core.component.definitions.indicator.ComponentIndicator
  ```
  а строки
  ```kotlin
  import io.github.nakulov.uidesign.core.layout.definitions.LayoutDimension
  import io.github.nakulov.uidesign.core.layout.definitions.LayoutSizing
  ```
  на
  ```kotlin
  import io.github.nakulov.uidesign.core.layout.definitions.dimension.LayoutDimension
  import io.github.nakulov.uidesign.core.layout.definitions.dimension.LayoutSizing
  ```
- [ ] 4. `model.ts` — строки 6, 16, 22, 31, 33, 50 заменить на
  ```ts
  /** Размер по оси с пределами `Size` (contracts/core/layout/definitions/dimension/LayoutDimension.json). */
  ```
  ```ts
  /** Закрепление по вертикали (contracts/core/layout/definitions/position/pinned/vertical/LayoutPinVertical.json). */
  ```
  ```ts
  /** Закреплённое положение по краям родителя (contracts/core/layout/definitions/position/pinned/LayoutPinned.json). */
  ```
  ```ts
  /** Заливка цветом (contracts/core/appearance/definitions/plain/AppearanceFill.json). */
  ```
  ```ts
  /** Оформление одного состояния (contracts/core/appearance/definitions/plain/AppearancePlain.json). */
  ```
  ```ts
  /** Угол носителя у индикатора (contracts/core/component/definitions/indicator/ComponentIndicatorAnchor.json). */
  ```
  строки 8, 10, 52 в одну строку не помещаются (128, 122, 125 символов при пределе 120, TS-FMT-1) — заменить многострочными:
  ```ts
  /**
   * Смещение от края или центра величиной `Spacing`
   * (contracts/core/layout/definitions/position/pinned/LayoutPinOffset.json).
   */
  ```
  ```ts
  /**
   * Закрепление по горизонтали
   * (contracts/core/layout/definitions/position/pinned/horizontal/LayoutPinHorizontal.json).
   */
  ```
  ```ts
  /**
   * Индикатор: запись компонента у угла носителя
   * (contracts/core/component/definitions/indicator/ComponentIndicator.json).
   */
  ```
- [ ] 5. Запустить `python3 tools/sync.py`, `python3 tools/validate.py` — `Ошибок нет`; `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `kotlin/gradlew -p kotlin :models:check` — `BUILD SUCCESSFUL`.
- [ ] 6. Проверки плагина — как в задаче 4, шаг 7.
- [ ] 7. Коммит — «Определения Layout, Appearance и Component разложены по зонам».

### Задача 9: Image
- Перенести: 6 файлов `contracts/components/image/definitions/` (`ImageSource.json` остаётся в корне; ссылка Badge на него не меняется)
- Изменить: `figma-plugin/src/render/components/image/image.ts:21,23`, `imageForm.ts:7,9`, `components/textField/textFieldForm.ts:12` — пути в JSDoc

| Каталог | Файлы |
|---------|-------|
| `remote/` | `ImageRemote`, `ImageOrigin`, `ImageScale`, `ImageAlignment` |
| `resource/` | `ImageResource`, `ImageResourceIcon` |

- [ ] 1. `mkdir -p` двух каталогов; `git mv` по таблице.
- [ ] 2. `image.ts:21,23`, `imageForm.ts:7,9` заменить на
  ```ts
  /** Ресурс темы (contracts/components/image/definitions/resource/ImageResource.json). */
  ```
  ```ts
  /** Картинка по адресу (contracts/components/image/definitions/remote/ImageRemote.json). */
  ```
  ```ts
  /** Как картинка заполняет слой (contracts/components/image/definitions/remote/ImageScale.json). */
  ```
  ```ts
  /** Положение картинки в слое (contracts/components/image/definitions/remote/ImageAlignment.json). */
  ```
  `textFieldForm.ts:12` (126 символов в одну строку) — многострочно:
  ```ts
  /**
   * Символ кнопки очистки: имя и цвет `resource.icon`
   * (contracts/components/image/definitions/resource/ImageResource.json).
   */
  ```
- [ ] 3. Запустить `python3 tools/sync.py`, `python3 tools/validate.py` — `Ошибок нет`; `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`.
- [ ] 4. Проверки плагина — как в задаче 4, шаг 7.
- [ ] 5. Коммит — «Определения Image разложены по зонам».

### Задача 10: Пример дерева в `files.md`
- Изменить: `docs/project/contracts/files.md:25-27` — дерево `layout/definitions/`

Тест: не применим — текст без логики.

- [ ] 1. В дереве «Структура каталогов» строки
  ```
        definitions/
          LayoutDimension.json
          ...
  ```
  заменить на
  ```
        definitions/
          dimension/
            LayoutDimension.json
          position/
            ...
  ```
- [ ] 2. Запустить `python3 tools/validate.py` — `Ошибок нет`.
- [ ] 3. Коммит — «Пример дерева Layout по CTR-LAYOUT-4».

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `pytest` — `N passed`, порог покрытия пройден
- [ ] Запустить `ruff format --check` — `N files already formatted`
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Запустить `python3 tools/bundle.py` — `Набор собран: …`
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [ ] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [ ] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] Запустить `! grep -rqE 'definitions/(ContainerHorizontalAlignment|ContainerVerticalAlignment|TextContent|MaxLines)"' contracts themes` — код выхода 0 (совпадений нет)
- [ ] Что даёт этот PR — проверено: раскладка восьми сущностей совпадает с «Техническими деталями»
- [ ] Крайние случаи обработаны: `ScrollListGridTracks`, `ImageSource`, `TextFieldColor`, `TextFieldValue`, `ComponentId`, `ComponentTestId`, `AppearanceControl` и др. остались в корне `definitions/`; плоские сущности не тронуты
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам
- [ ] Документация: CTR-LAYOUT-4 и `files.md` — обновлены в задачах 1 и 10

## Открыто
- нет

## После завершения
- Ручная проверка: собрать плагин (`npm --prefix figma-plugin run build`), импортировать набор в пустой файл Figma — импорт без ошибок, PluginTest пересобран; у объекта `TextFieldStates` в `sharedPluginData` идентификатор `components/textField/definitions/edge/TextFieldStates`.
- Ревью раскладки по CTR-LAYOUT-4.
