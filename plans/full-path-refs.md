# Ссылки на контракты только полным путём

**Цель:** `$ref` и `extends` во всех файлах репозитория — только идентификатор контракта (полный путь файла без `.json`); короткое имя — ошибка валидатора и генератора.
**Архитектура:** данные переводятся на полный путь, пока код принимает обе формы; затем код перестаёт искать контракт по имени: `ref_id` и `_contracts_by_name` в `tools/` и поиск по сущности в `ContractIndex` удаляются, ссылка используется как идентификатор напрямую. `figma.json` и `docs.json` тоже пишут идентификатор, их проверки сравнивают `$ref` с `contract.id`.
**Стек:** Python 3 (`tools/`, pytest, ruff), JSON Schema 2020-12 (`schemas/`), Kotlin (генератор `kotlin/generator`, Kotest + KotestKit, detekt).

---

## Ограничения
- Идентификаторы контрактов не меняются: набор плагина и эталоны ABI `kotlin/models/api/`, `kotlin/renderers/api/` остаются прежними.
- Отступление: лимит блока PR — 20 файлов (скилл decompose, «Лимит блока PR») — всё одним PR: во всех файлах данных меняется одна и та же строка ссылки, ревьюить по частям нечего — согласовано: журнал груминга, 2027-01-01
- Правило проекта `docs/project/contracts/format.md`, «Ссылки на другие контракты», правило 1 (короткое имя) заменяется — согласовано: журнал груминга, 2027-01-01

## Обзор
- Что реализуется: ссылка на контракт — только полный путь его файла без `.json`: от `contracts/` (`foundation/corners/definitions/CornerRadiusCustom`) или от корня для внутренних контрактов тем (`themes/default/ColorPalette`). То же — `$ref` в `figma.json` и `docs.json`.
- Какую проблему решает, что даёт: по ссылке видно, где лежит файл; в одном контракте нет двух форм записи; код не ищет контракт по имени.
- Как встраивается: шаблон ссылки в схемах и в `REF` валидатора требует путь; `Registry.resolve`, сборка набора и проверки значений берут ссылку как идентификатор; генератор ищет источник по `byId`.
- Критерии цели:
  - в `contracts/` и `themes/` нет `$ref` и `extends` без `/`;
  - ссылка без `/` — ошибка `validate.py` и схем, генератор сообщает «контракт … не найден»;
  - `$ref` в `figma.json` и `docs.json` — идентификатор соседнего публичного контракта, иначе ошибка валидатора;
  - `validate.py`, `pytest`, `kotlin build` зелёные, эталоны ABI без изменений.

## Контекст
- Задействованные файлы:
  - `tools/registry/contracts.py:165-223` — `scope`, `ref_id`, `_contracts_by_name`, `theme_roles`; `:398-409` — `Registry.files`, `Registry.resolve`;
  - `tools/validation/check_contracts.py:25-53,89` — `REF`, `check_refs`, `referenced`;
  - `tools/validation/check_values.py:8,42,176,244` — `ref_id` в проверках значений;
  - `tools/validation/check_figma.py:177-193` — `$ref` сравнивается с `contract.name`;
  - `tools/validation/check_documentation.py:142-145` — то же для `docs.json`;
  - `tools/bundling/collect.py:6-19,40-45,60-89,102-106,130-145,180-185` — `_rewrite_refs`, `ref_id` при сборке набора;
  - `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/linking/ContractIndex.kt:14-25` — `byEntityName`, `findSource(from, ref)`;
  - `kotlin/generator/.../linking/ContractGraph.kt:24,32,48,54,69,97-106` — вызовы `findSource(owner, ref)`, `findTarget(owner, node)`;
  - `kotlin/generator/.../reading/ContractSource.kt:4,16-20` — `ENTITY_SEGMENTS`, `entity` (нужен только коротким ссылкам);
  - `schemas/contract.schema.json:508-512`, `schemas/values.schema.json:55-59`, `schemas/figma.schema.json:21-23,47-49,80-83`, `schemas/docs.schema.json:7-10`.
- Паттерны: проверки — генераторы `Problem`; тесты Python — `tests/test_<модуль>.py`, данные — словари и `Contract(ROOT / путь, данные)`; тесты Kotlin — `withGivens` + `shouldReturnTest`, данные — `make…` и `const val` в `*SpecData.kt`.
- Зависимости: `Registry.resolve` зовут `check_contracts`, `check_releases`, `check_figma`, `generation/samples.py`; схемы `contract` и `values` читает и генератор Kotlin (`SchemaCheck`).
- Решение о сообщениях: `check_contracts.py:146,323,328` и `check_releases.py:118` показывают элемент `oneOf` без `name` значением `$ref` — теперь это идентификатор (`«foundation/size/definitions/SizeScale»`). Код не меняем, ожидания тестов обновляем.

## Структура файлов
- Изменить: 66 файлов контрактов и значений в `contracts/` и `themes/default/` — ссылки полным путём (Задача 1)
- Изменить: 10 `docs.json` и 8 `figma.json` в `contracts/` — `$ref` идентификатором (Задача 2)
- Изменить: `schemas/figma.schema.json:21-23,47-49,80-83` — `contractName` → `contractId` с шаблоном идентификатора
- Изменить: `schemas/docs.schema.json:7-10` — шаблон идентификатора у `$ref`
- Изменить: `tools/validation/check_figma.py:177-193` — `$ref` сравнивается с `contract.id`
- Изменить: `tools/validation/check_documentation.py:142-145` — `$ref` сравнивается с `owner.id`
- Изменить: `tests/test_check_figma.py`, `tests/test_check_documentation.py` — идентификаторы в данных, новые сообщения
- Изменить: `docs/project/figma/figma-json.md`, `docs/project/figma/manifest.md` — `$ref` — идентификатор
- Изменить: `schemas/contract.schema.json:508-512`, `schemas/values.schema.json:55-59` — `ref` только идентификатором
- Изменить: `tools/registry/contracts.py` — удалить `ref_id`, `_contracts_by_name`, `Registry.files`; `resolve` и `theme_roles` берут ссылку как идентификатор
- Изменить: `tools/validation/check_contracts.py` — `REF` требует путь, новое сообщение, без `ref_id`
- Изменить: `tools/validation/check_values.py` — без `ref_id`
- Изменить: `tools/bundling/collect.py` — удалить `_rewrite_refs`, данные переносятся как есть
- Изменить: `tools/registry/contracts.py`, `tools/validation/check_contracts.py`, `tools/validation/check_values.py`, `tools/validation/check_figma.py` (ещё раз), `tools/validation/check_releases.py`, `tools/generation/samples.py` — `Registry.resolve(ref)` без контракта; параметры, нужные только ему, удаляются (`primitive`, `number`, `property_value_errors`, `_kind`, `_default_messages`, `_has_number`, `_field_target`, `_mapping`); `Own` в `check_figma` — без контракта
- Изменить: `tests/conftest.py`, `tests/test_contracts.py`, `tests/test_check_contracts.py`, `tests/test_check_releases.py`, `tests/test_check_samples.py`, `tests/test_check_values.py`, `tests/test_load.py`, `tests/test_collect.py`, `tests/test_samples.py` — идентификаторы в данных, удаление `test_ref_id`, случай короткого имени
- Изменить: `kotlin/generator/.../linking/ContractIndex.kt` — `findSource(ref)` по `byId`
- Изменить: `kotlin/generator/.../linking/ContractGraph.kt` — вызовы без владельца
- Изменить: `kotlin/generator/.../reading/ContractSource.kt` — удалить `entity`
- Изменить: `kotlin/generator/src/test/.../linking/ContractIndexSpec.kt`, `.../linking/ContractIndexSpecData.kt`, `.../reading/ContractSourceSpec.kt`, `.../linking/LinkerSpecData.kt`, `.../linking/ValueLinkerSpecData.kt` — случаи и данные под полный путь
- Изменить: `docs/project/contracts/format.md`, `docs/project/contracts/values.md`, `docs/project/contracts/files.md`, `docs/project/architecture/bundle.md` — правило и примеры

Пути Kotlin ниже: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/` — `<main>`, `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/` — `<test>`.

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — все ссылки полным путём файла без `.json`. Порядок: данные (код принимает обе формы) → `figma.json`/`docs.json` вместе с их проверками → код `tools/` запрещает короткое имя → генератор → документация.
- Решения:
  - `ref_id` удаляется целиком, а не сводится к `return ref`: без коротких имён ссылка и есть идентификатор, параметры `file` и `files` ничего не дают — решение пользователя в плане, 2027-01-01;
  - `findSource(ref)` без `from`, `findTarget(node)` и `findRefProblem(use)` без владельца — по той же причине; `getSource(from, ref)` оставляет `from` для текста ошибки;
  - `Registry.resolve(ref)` без контракта и каскадом — параметры, которые шли только в него, — решение пользователя в плане, 2027-01-01; `declared_properties` остаётся: пары нужны `check_contracts` (`owner is base`); `Own` в `check_figma` хранит только свойство — контракт в нём больше не читается;
  - `ContractSource.entity` удаляется: он был нужен только поиску по сущности;
  - `figma.json` и `docs.json` — тоже идентификатор, их проверки сравнивают с `id` — решение пользователя в плане, 2027-01-01;
  - в схеме `figma` `contractName` переименован в `contractId`: значение теперь идентификатор;
  - шаблон `ref`: `^[a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/([a-z][A-Za-z0-9]*/)*[A-Z][A-Za-z0-9]*$` — тот же, что был, без необязательности пути; публичный контракт в `figma.json`/`docs.json` — ровно три части: `^[a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/[A-Z][A-Za-z0-9]*$`.
- Как вписывается в систему: набор плагина уже хранит идентификаторы, генератор уже ищет по `byId` для ссылок с `/` — меняется только вход.
- Обратная совместимость: не нужна — формат внутренний, все файлы в репозитории переводятся в этом же PR.
- Отклонено: короткое имя своей сущности — не видно, где файл (груминг); путь от каталога текущего файла с `../` — пользователь выбрал полный путь (груминг); `ref_id`, возвращающий `ref`, и `resolve(contract, ref)` с `noqa: ARG002` — пустые прослойки (план).

## Технические детали
- Структуры данных и изменения: `Registry.files` удаляется; `Registry.resolve(contract, ref)` → `self.by_id.get(ref)`; набор: `contracts[id] = contract.data` без копирования.
- Параметры и форматы: сообщение `check_refs` о формате — `{key} «{ref}»: идентификатор — путь файла от contracts/ или от корня репозитория без .json (docs/project/contracts/format.md, «Ссылки на другие контракты»)`.
- Поток обработки: ссылка → `REF.fullmatch` → `id_path(ref, files)` (есть ли файл) → `by_id[ref]`.

### Таблица «имя → идентификатор» (Задачи 1–2)

| Имя | Идентификатор |
|-----|---------------|
| `Appearance` | `core/appearance/Appearance` |
| `AppearanceControl` | `core/appearance/definitions/AppearanceControl` |
| `AppearanceFocusable` | `core/appearance/definitions/AppearanceFocusable` |
| `AppearanceSelectable` | `core/appearance/definitions/AppearanceSelectable` |
| `AppearanceFill` | `core/appearance/definitions/plain/AppearanceFill` |
| `AppearancePlain` | `core/appearance/definitions/plain/AppearancePlain` |
| `AppearanceStroke` | `core/appearance/definitions/plain/AppearanceStroke` |
| `Component` | `core/component/Component` |
| `ComponentId` | `core/component/definitions/ComponentId` |
| `ComponentTestId` | `core/component/definitions/ComponentTestId` |
| `EventData` | `core/event/definitions/EventData` |
| `Layout` | `core/layout/Layout` |
| `LayoutDimension` | `core/layout/definitions/dimension/LayoutDimension` |
| `LayoutSizing` | `core/layout/definitions/dimension/LayoutSizing` |
| `LayoutSizingMode` | `core/layout/definitions/dimension/LayoutSizingMode` |
| `LayoutPosition` | `core/layout/definitions/position/LayoutPosition` |
| `LayoutPositionMode` | `core/layout/definitions/position/LayoutPositionMode` |
| `LayoutPinOffset` | `core/layout/definitions/position/pinned/LayoutPinOffset` |
| `LayoutPinReference` | `core/layout/definitions/position/pinned/LayoutPinReference` |
| `LayoutPinned` | `core/layout/definitions/position/pinned/LayoutPinned` |
| `LayoutPinHorizontal` | `core/layout/definitions/position/pinned/horizontal/LayoutPinHorizontal` |
| `LayoutPinStretchHorizontal` | `core/layout/definitions/position/pinned/horizontal/LayoutPinStretchHorizontal` |
| `LayoutPinStretchVertical` | `core/layout/definitions/position/pinned/vertical/LayoutPinStretchVertical` |
| `LayoutPinVertical` | `core/layout/definitions/position/pinned/vertical/LayoutPinVertical` |
| `Padding` | `core/padding/Padding` |
| `PaddingSides` | `core/padding/definitions/PaddingSides` |
| `PaddingSymmetric` | `core/padding/definitions/PaddingSymmetric` |
| `BorderWidth` | `foundation/border/BorderWidth` |
| `BorderWidthCustom` | `foundation/border/definitions/BorderWidthCustom` |
| `BorderWidthScale` | `foundation/border/definitions/BorderWidthScale` |
| `ColorRole` | `foundation/color/ColorRole` |
| `ThemedColor` | `foundation/color/definitions/ThemedColor` |
| `CornerRadius` | `foundation/corners/CornerRadius` |
| `CornerRadiusCustom` | `foundation/corners/definitions/CornerRadiusCustom` |
| `CornerRadiusScale` | `foundation/corners/definitions/CornerRadiusScale` |
| `ElevationCustom` | `foundation/elevation/definitions/ElevationCustom` |
| `ElevationScale` | `foundation/elevation/definitions/ElevationScale` |
| `ElevationStyle` | `foundation/elevation/definitions/ElevationStyle` |
| `IconValue` | `foundation/icon/definitions/IconValue` |
| `Size` | `foundation/size/Size` |
| `SizeCustom` | `foundation/size/definitions/SizeCustom` |
| `SizeScale` | `foundation/size/definitions/SizeScale` |
| `Spacing` | `foundation/spacing/Spacing` |
| `SpacingCustom` | `foundation/spacing/definitions/SpacingCustom` |
| `SpacingScale` | `foundation/spacing/definitions/SpacingScale` |
| `TypographyStyle` | `foundation/typography/definitions/TypographyStyle` |
| `Container` | `components/container/Container` |
| `ContainerHorizontalAlignment` | `components/container/definitions/alignment/ContainerHorizontalAlignment` |
| `ContainerRowAlignment` | `components/container/definitions/alignment/ContainerRowAlignment` |
| `ContainerVerticalAlignment` | `components/container/definitions/alignment/ContainerVerticalAlignment` |
| `ContainerArrangement` | `components/container/definitions/arrangement/ContainerArrangement` |
| `ContainerHorizontal` | `components/container/definitions/arrangement/ContainerHorizontal` |
| `ContainerHorizontalWrap` | `components/container/definitions/arrangement/ContainerHorizontalWrap` |
| `ContainerOverlay` | `components/container/definitions/arrangement/ContainerOverlay` |
| `ContainerVertical` | `components/container/definitions/arrangement/ContainerVertical` |
| `ContainerVerticalWrap` | `components/container/definitions/arrangement/ContainerVerticalWrap` |
| `ContainerDistributionMode` | `components/container/definitions/distribution/ContainerDistributionMode` |
| `ContainerHorizontalDistribution` | `components/container/definitions/distribution/horizontal/ContainerHorizontalDistribution` |
| `ContainerHorizontalPacked` | `components/container/definitions/distribution/horizontal/ContainerHorizontalPacked` |
| `ContainerLineDistribution` | `components/container/definitions/distribution/line/ContainerLineDistribution` |
| `ContainerLinePacked` | `components/container/definitions/distribution/line/ContainerLinePacked` |
| `ContainerVerticalDistribution` | `components/container/definitions/distribution/vertical/ContainerVerticalDistribution` |
| `ContainerVerticalPacked` | `components/container/definitions/distribution/vertical/ContainerVerticalPacked` |
| `Image` | `components/image/Image` |
| `ImageSource` | `components/image/definitions/ImageSource` |
| `ImageAlignment` | `components/image/definitions/remote/ImageAlignment` |
| `ImageOrigin` | `components/image/definitions/remote/ImageOrigin` |
| `ImageRemote` | `components/image/definitions/remote/ImageRemote` |
| `ImageScale` | `components/image/definitions/remote/ImageScale` |
| `ImageResource` | `components/image/definitions/resource/ImageResource` |
| `ImageResourceIcon` | `components/image/definitions/resource/ImageResourceIcon` |
| `Pressable` | `components/pressable/Pressable` |
| `PressableStates` | `components/pressable/definitions/PressableStates` |
| `ScrollList` | `components/scrollList/ScrollList` |
| `ScrollListGridTracks` | `components/scrollList/definitions/ScrollListGridTracks` |
| `ScrollListContent` | `components/scrollList/definitions/content/ScrollListContent` |
| `ScrollListHorizontal` | `components/scrollList/definitions/content/ScrollListHorizontal` |
| `ScrollListHorizontalGrid` | `components/scrollList/definitions/content/ScrollListHorizontalGrid` |
| `ScrollListPager` | `components/scrollList/definitions/content/ScrollListPager` |
| `ScrollListVertical` | `components/scrollList/definitions/content/ScrollListVertical` |
| `ScrollListVerticalGrid` | `components/scrollList/definitions/content/ScrollListVerticalGrid` |
| `ScrollListElement` | `components/scrollList/definitions/element/ScrollListElement` |
| `ScrollListHeader` | `components/scrollList/definitions/element/ScrollListHeader` |
| `ScrollListItem` | `components/scrollList/definitions/element/ScrollListItem` |
| `ScrollListGridElement` | `components/scrollList/definitions/gridElement/ScrollListGridElement` |
| `ScrollListGridItem` | `components/scrollList/definitions/gridElement/ScrollListGridItem` |
| `ScrollListGridSpan` | `components/scrollList/definitions/gridElement/span/ScrollListGridSpan` |
| `ScrollListGridSpanMode` | `components/scrollList/definitions/gridElement/span/ScrollListGridSpanMode` |
| `Text` | `components/text/Text` |
| `TextAlignment` | `components/text/definitions/TextAlignment` |
| `TextColor` | `components/text/definitions/TextColor` |
| `TextDecoration` | `components/text/definitions/TextDecoration` |
| `TextTruncation` | `components/text/definitions/TextTruncation` |
| `TextContent` | `components/text/definitions/content/TextContent` |
| `TextRich` | `components/text/definitions/content/TextRich` |
| `TextSpan` | `components/text/definitions/content/span/TextSpan` |
| `TextSpanIcon` | `components/text/definitions/content/span/TextSpanIcon` |
| `TextSpanText` | `components/text/definitions/content/span/TextSpanText` |
| `MaxLines` | `components/text/definitions/maxLines/MaxLines` |
| `MaxLinesMode` | `components/text/definitions/maxLines/MaxLinesMode` |
| `TextField` | `components/textField/TextField` |
| `TextFieldColor` | `components/textField/definitions/TextFieldColor` |
| `TextFieldValue` | `components/textField/definitions/TextFieldValue` |
| `ClearButton` | `components/textField/definitions/clearButton/ClearButton` |
| `ClearButtonVisibility` | `components/textField/definitions/clearButton/ClearButtonVisibility` |
| `EdgeAlignment` | `components/textField/definitions/edge/EdgeAlignment` |
| `TextFieldEdge` | `components/textField/definitions/edge/TextFieldEdge` |
| `TextFieldStates` | `components/textField/definitions/edge/TextFieldStates` |
| `Autocorrect` | `components/textField/definitions/keyboard/Autocorrect` |
| `Capitalization` | `components/textField/definitions/keyboard/Capitalization` |
| `ContentType` | `components/textField/definitions/keyboard/ContentType` |
| `Keyboard` | `components/textField/definitions/keyboard/Keyboard` |
| `KeyboardType` | `components/textField/definitions/keyboard/KeyboardType` |
| `ReturnKey` | `components/textField/definitions/keyboard/ReturnKey` |
| `TextFieldLines` | `components/textField/definitions/lines/TextFieldLines` |
| `TextFieldLinesMode` | `components/textField/definitions/lines/TextFieldLinesMode` |
| `TextFieldMultiLines` | `components/textField/definitions/lines/TextFieldMultiLines` |
| `Placeholder` | `components/textField/definitions/placeholder/Placeholder` |
| `PlaceholderColor` | `components/textField/definitions/placeholder/PlaceholderColor` |
| `ColorPalette` (только в `themes/default/`) | `themes/default/ColorPalette` |
| `FontFace` (только в `themes/default/`) | `themes/default/FontFace` |
| `FontFaceValue` (только в `themes/default/`) | `themes/default/FontFaceValue` |

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: ссылки на контракты только полным путём
  - [x] Задача 1: Контракты и значения — ссылки полным путём
  - [x] Задача 2: `figma.json` и `docs.json` — `$ref` идентификатором
  - [x] Задача 3: `tools/` — ссылка только идентификатором
  - [x] Задача 4: `Registry.resolve` без контракта
  - [ ] Задача 5: Генератор Kotlin — поиск только по идентификатору
  - [ ] Задача 6: Правила и справочник — ссылка полным путём
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Ручная проверка: открыть любой контракт сущности (например, `contracts/foundation/corners/CornerRadius.json`) — все `$ref` записаны полным путём и ведут на существующие файлы.

## PR 1: ссылки на контракты только полным путём
**Объём:** 84 файла данных, 4 схемы, 8 файлов `tools/`, 11 тестов Python, 8 файлов Kotlin, 6 документов; ≈ 121 файл

### Задача 1: Контракты и значения — ссылки полным путём
- Изменить: 66 файлов ниже — каждое `"$ref": "<Имя>"` и `"extends": "<Имя>"` без `/` → идентификатор по таблице «имя → идентификатор»

Файлы (по сущностям):
- `contracts/core/appearance/`: `Appearance.json`, `definitions/AppearanceControl.json`, `definitions/AppearanceFocusable.json`, `definitions/AppearanceSelectable.json`, `definitions/plain/AppearancePlain.json`
- `contracts/core/layout/`: `Layout.json`, `definitions/dimension/LayoutDimension.json`, `definitions/dimension/LayoutSizing.json`, `definitions/position/LayoutPosition.json`, `definitions/position/pinned/LayoutPinned.json`, `definitions/position/pinned/horizontal/LayoutPinHorizontal.json`, `definitions/position/pinned/vertical/LayoutPinVertical.json`
- `contracts/core/component/Component.json`, `contracts/core/padding/Padding.json`, `contracts/core/event/Event.json`
- `contracts/foundation/`: `border/BorderWidth.json`, `corners/CornerRadius.json`, `color/ColorRole.json`, `spacing/Spacing.json`, `elevation/Elevation.json`, `elevation/definitions/ElevationCustom.json`, `elevation/definitions/ElevationScale.json`, `typography/TypographyRole.json`, `size/Size.json`, `icon/Icon.json`
- `contracts/components/scrollList/`: `ScrollList.json`, `definitions/content/ScrollListContent.json`, `definitions/content/ScrollListHorizontal.json`, `definitions/content/ScrollListHorizontalGrid.json`, `definitions/content/ScrollListVertical.json`, `definitions/content/ScrollListVerticalGrid.json`, `definitions/element/ScrollListElement.json`, `definitions/gridElement/ScrollListGridElement.json`, `definitions/gridElement/ScrollListGridItem.json`, `definitions/gridElement/span/ScrollListGridSpan.json`
- `contracts/components/textField/`: `TextField.json`, `definitions/clearButton/ClearButton.json`, `definitions/edge/TextFieldEdge.json`, `definitions/keyboard/Keyboard.json`, `definitions/lines/TextFieldLines.json`, `definitions/placeholder/Placeholder.json`
- `contracts/components/image/`: `Image.json`, `definitions/ImageSource.json`, `definitions/remote/ImageRemote.json`, `definitions/resource/ImageResource.json`
- `contracts/components/pressable/Pressable.json`
- `contracts/components/container/`: `Container.json`, `definitions/arrangement/ContainerArrangement.json`, `definitions/arrangement/ContainerHorizontal.json`, `definitions/arrangement/ContainerHorizontalWrap.json`, `definitions/arrangement/ContainerOverlay.json`, `definitions/arrangement/ContainerVertical.json`, `definitions/arrangement/ContainerVerticalWrap.json`, `definitions/distribution/horizontal/ContainerHorizontalDistribution.json`, `definitions/distribution/horizontal/ContainerHorizontalPacked.json`, `definitions/distribution/line/ContainerLineDistribution.json`, `definitions/distribution/vertical/ContainerVerticalDistribution.json`, `definitions/distribution/vertical/ContainerVerticalPacked.json`
- `contracts/components/text/`: `Text.json`, `definitions/content/TextContent.json`, `definitions/content/TextRich.json`, `definitions/content/span/TextSpan.json`, `definitions/content/span/TextSpanText.json`, `definitions/maxLines/MaxLines.json`
- `themes/default/`: `ColorPalette.values.json`, `ColorRole.values.json`, `FontFace.values.json`

Тест: не применим — правка данных без логики; проверка — `validate.py` (код пока принимает обе формы, поэтому битая или неверная ссылка — «контракт не найден») и поиск оставшихся коротких ссылок.

- [x] 1. В каждом файле списка для каждого имени из файла — Edit с `replace_all`: `"$ref": "<Имя>"` → `"$ref": "<идентификатор>"` (так же `"extends"`). Строка замены — с закрывающей кавычкой: `"$ref": "Text"` не задевает `"$ref": "TextColor"`. Пример — `contracts/foundation/corners/CornerRadius.json`:
  ```json
  { "$ref": "foundation/corners/definitions/CornerRadiusScale", "inline": true },
  { "$ref": "foundation/corners/definitions/CornerRadiusCustom", "name": "custom" }
  ```
  `themes/default/ColorRole.values.json` — одна замена с `replace_all`: `"$ref": "ColorPalette"` → `"$ref": "themes/default/ColorPalette"`.
- [x] 2. Запустить `grep -rlE '"(\$ref|extends)": "[^"/]+"' contracts themes` — выводит только 18 файлов `figma.json` и `docs.json` (их переводит Задача 2)
- [x] 3. Запустить `python3 tools/sync.py` — `git status --short` не показывает новых изменений, кроме файлов списка (образцы не зависят от формы ссылки)
- [x] 4. Запустить `python3 tools/validate.py` — код выхода 0, ошибок нет
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short kotlin` пусто (эталоны ABI не изменились)
- [x] 6. Коммит — «Ссылки контрактов и значений — полным путём»

### Задача 2: `figma.json` и `docs.json` — `$ref` идентификатором
- Изменить: `tools/validation/check_figma.py:177-193` — сравнение с `contract.id`
- Изменить: `tools/validation/check_documentation.py:142-145` — сравнение с `owner.id`
- Изменить: `schemas/figma.schema.json`, `schemas/docs.schema.json` — шаблон идентификатора
- Изменить: 18 файлов данных — `$ref` по таблице: `contracts/core/{appearance,layout,component,padding}/docs.json`, `contracts/components/{scrollList,textField,image,pressable,container,text}/docs.json`, `contracts/foundation/{border,corners,color,spacing,size}/figma.json`, `contracts/components/{textField,image,text}/figma.json`
- Изменить: `tests/test_check_figma.py`, `tests/test_check_documentation.py`, `tests/test_load.py:148,158` — данные и ожидания
- Изменить: `docs/project/figma/figma-json.md`, `docs/project/figma/manifest.md`

- [x] 1. Падающий тест: `tests/test_check_figma.py`. Добавить константу под `FRAME_FIGMA` (строка 24):
  ```python
  DEFINITIONS = "components/image/definitions"
  ```
  Заменить в файле:
  - строки 45–46 `HELPERS`:
    ```python
    helper(
        "Source",
        type="oneOf",
        oneOf=[{"name": "url", "type": "string"}, {"name": "icon", "$ref": f"{DEFINITIONS}/Scale"}],
    ),
    helper(
        "Fill",
        type="oneOf",
        oneOf=[{"name": "none", "$ref": f"{DEFINITIONS}/Scale", "inline": True}, {"$ref": f"{DEFINITIONS}/Frame"}],
    ),
    ```
  - в `component` (строка 59): `figma = {} if project is None else {FIGMA: {"$ref": f"components/image/{name}"} | project}`;
  - в `foundation` (строка 69) и строках 105, 117: `{"$ref": "Size"` → `{"$ref": "foundation/size/Size"`;
  - строка 89: `{"$ref": "SizeStyle"}` → `{"$ref": "foundation/size/definitions/SizeStyle"}`;
  - строка 116: `valueType={"$ref": "Frame"}` → `valueType={"$ref": "foundation/size/definitions/Frame"}` (ссылка, как и раньше, не разрешается);
  - `test_foundation_fields` (строки 95–98):
    ```python
    assert foundation({"$ref": "foundation/spacing/Spacing", "scopes": ["ALL_FILLS"]}) == [
        f"{SIZE_FIGMA}: $ref «foundation/spacing/Spacing», ожидается «foundation/size/Size»",
        f"{SIZE_FIGMA}: scope «ALL_FILLS» недопустим для величин integer {FOUNDATION}",
    ]
    ```
  - `test_component_fields` (строки 206–207):
    ```python
    assert component({"$ref": "components/text/Text", "iconSample": path("lost")}) == [
        f"{FIGMA}: $ref «components/text/Text», ожидается «components/image/Image»",
    ```
  - строка 251: `{FIGMA: {"$ref": "Image", ...` → `{FIGMA: {"$ref": "components/image/Image", ...`;
  - вызовы `ref(...)` — цели `"Source"`, `"Scale"`, `"Frame"`, `"Code"` → `f"{DEFINITIONS}/Source"`, `f"{DEFINITIONS}/Scale"`, `f"{DEFINITIONS}/Frame"`, `f"{DEFINITIONS}/Code"` (строки 127–129, 147, 148, 235, 249, 265, 269, 290, 328);
  - строка 156: `@pytest.mark.parametrize("name", [f"{DEFINITIONS}/Percent", f"{DEFINITIONS}/Ratio"])`;
  - строка 303: `({"$ref": "Fill"}, "override")` → `({"$ref": f"{DEFINITIONS}/Fill"}, "override")`.
  `extends="Base"` (строки 52, 57, 249) не трогать: ссылка и раньше не разрешалась, проверка её не читает.

  `tests/test_check_documentation.py`: в импорт `from registry.contracts import …` добавить `file_id`; строка 57:
  ```python
  found = {docs: {"$ref": name or file_id(ROOT / path), "sections": list(sections)}}
  ```
  строка 130: `{"$ref": "Image", ...` → `{"$ref": "components/image/Image", ...`; `test_manifest_owner_and_platforms` (строки 155–156):
  ```python
  assert manifest(IMAGE, usage, usage, name="components/text/Text") == [
      "$ref «components/text/Text»: ожидается «components/image/Image» — контракт рядом с манифестом",
  ```
  `tests/test_load.py`: строка 148 `dumps({"$ref": "Image", ...` → `dumps({"$ref": "components/image/Image", ...`; строка 158 `dumps({"$ref": "Layout", ...` → `dumps({"$ref": "core/layout/Layout", ...`; после `test_documentation_files_checked_by_schema` — отказ схем на коротком имени:
  ```python
  @pytest.mark.parametrize(
      ("path", "data"),
      [
          ("contracts/components/image/figma.json", {"$ref": "Image"}),
          (
              "contracts/core/layout/docs.json",
              {
                  "$ref": "Layout",
                  "sections": [{"id": "platformSupport", "type": "platformSupport", "title": "Platform Support"}],
              },
          ),
      ],
  )
  def test_manifest_ref_short_name_rejected(root: Path, path: str, data: dict) -> None:
      write(root, Path(path), dumps(data))

      _, problems = load(root)

      assert [str(problem) for problem in problems] == [f"{path}: $ref: {data['$ref']!r} does not match {CONTRACT_ID!r}"]
  ```
  константа — под `ENUM` (строка 14): `CONTRACT_ID = "^[a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/[A-Z][A-Za-z0-9]*$"`.
- [x] 2. Запустить `pytest tests/test_check_figma.py tests/test_check_documentation.py tests/test_load.py --no-cov` — падает: `test_foundation_fields` — `$ref «foundation/spacing/Spacing», ожидается «Size»` вместо `… ожидается «foundation/size/Size»`; `test_valid_component` и подобные — лишнее `$ref «components/image/Image», ожидается «Image»`; `test_manifest_owner_and_platforms` — `ожидается «Image»`; `test_manifest_ref_short_name_rejected` — `assert [] == ["contracts/components/image/figma.json: $ref: 'Image' does not match '^…'"]` и то же у `docs.json` (шаблона в схемах ещё нет)
- [x] 3. Минимальный код. `tools/validation/check_figma.py`:
  ```python
  def _foundation_messages(contract: Contract, project: dict[str, Json], kind: str) -> Iterator[str]:
      if project["$ref"] != contract.id:
          yield f"$ref «{project['$ref']}», ожидается «{contract.id}»"
      if "scopes" not in project:
          yield f"нет поля scopes {WHERE_FOUNDATION}"
      for scope in project.get("scopes", []):
          if scope not in SCOPES[kind]:
              yield f"scope «{scope}» недопустим для величин {kind} {WHERE_FOUNDATION}"


  def _field_messages(component: _Component) -> Iterator[str]:
      project, contract = component.project, component.contract
      if project["$ref"] != contract.id:
          yield f"$ref «{project['$ref']}», ожидается «{contract.id}»"
      if ("sample" in project) == ("variants" in project):
          yield f"задаётся ровно одно из полей sample и variants {WHERE_COMPONENT}"
      if "iconSample" in project and contract.name != "Text":
          yield "iconSample — только у Text (docs/project/figma/render.md, «Текст с символами»)"
      for key in ("sample", "iconSample"):
          if key in project:
              yield from _sample_messages(component, project[key], key)
  ```
  `tools/validation/check_documentation.py:144-145`:
  ```python
      if manifest["$ref"] != owner.id:
          yield f"$ref «{manifest['$ref']}»: ожидается «{owner.id}» — контракт рядом с манифестом"
  ```
  `schemas/figma.schema.json`: в `foundation.properties.$ref` и `component.properties.$ref` — `"$ref": "#/$defs/contractId"`; определение `contractName` заменить:
  ```json
  "contractId": {
    "type": "string",
    "description": "Идентификатор публичного контракта своей сущности — путь файла от contracts/ без .json (docs/project/contracts/format.md, «Ссылки на другие контракты»).",
    "pattern": "^[a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/[A-Z][A-Za-z0-9]*$"
  },
  ```
  `schemas/docs.schema.json:7-10`:
  ```json
  "$ref": {
    "type": "string",
    "description": "Идентификатор публичного контракта своей сущности — путь файла от contracts/ без .json (docs/project/contracts/format.md, «Ссылки на другие контракты»).",
    "pattern": "^[a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/[A-Z][A-Za-z0-9]*$"
  },
  ```
  Данные — Edit строки 2 каждого файла: `"$ref": "<Имя>"` → идентификатор по таблице (`docs.json`: `Appearance`, `Layout`, `Component`, `Padding`, `ScrollList`, `TextField`, `Image`, `Pressable`, `Container`, `Text`; `figma.json`: `BorderWidth`, `CornerRadius`, `ColorRole`, `Spacing`, `Size`, `TextField`, `Image`, `Text`). Пример — `contracts/components/image/figma.json`: `"$ref": "components/image/Image",`.

  `docs/project/figma/figma-json.md`: строки 15 и 120 — «Ссылка на публичный контракт компонента.» → «Идентификатор публичного контракта компонента ([Ссылки на другие контракты](../contracts/format.md#ссылки-на-другие-контракты)).» и «Идентификатор публичного контракта сущности ([Ссылки на другие контракты](../contracts/format.md#ссылки-на-другие-контракты)).»; примеры: строка 30 `"$ref": "components/image/Image",`, строка 62 `"$ref": "components/textField/TextField",`, строка 113 `"$ref": "foundation/spacing/Spacing",`.
  `docs/project/figma/manifest.md`: строка 11 `"$ref": "components/image/Image",`; строка 42 — «Идентификатор публичного контракта документируемой сущности.»; строка 47 — «`$ref` записывается по правилам [ссылок на другие контракты](../contracts/format.md#ссылки-на-другие-контракты): идентификатор главного контракта своей сущности, например `components/image/Image`. Контракт из `$ref` существует, публичный и лежит рядом с манифестом: это проверяет валидатор.»; строка 130 — «3. `$ref` — идентификатор контракта без префикса платформы. Префикс, если он нужен платформе, добавляет её генератор.»
- [x] 4. Запустить `pytest tests/test_check_figma.py tests/test_check_documentation.py tests/test_load.py --no-cov` — `N passed`
- [x] 5. Запустить `python3 tools/validate.py` — код выхода 0; `ruff format`, затем `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден
- [x] 6. Коммит — тест, код, схемы, данные и справочник `figma.json`/`docs.json` вместе

### Задача 3: `tools/` — ссылка только идентификатором
- Изменить: `tools/registry/contracts.py`, `tools/validation/check_contracts.py`, `tools/validation/check_values.py`, `tools/bundling/collect.py`
- Изменить: `schemas/contract.schema.json:508-512`, `schemas/values.schema.json:55-59`
- Изменить: `tests/test_check_contracts.py`, `tests/test_contracts.py`, `tests/conftest.py`, `tests/test_check_releases.py`, `tests/test_check_samples.py`, `tests/test_check_values.py`, `tests/test_load.py`, `tests/test_collect.py`, `tests/test_samples.py`

- [x] 1. Падающий тест: `tests/test_check_contracts.py` — константа `REF_FORMAT` над `test_ref_format_and_target`, два теста формата ссылки заменить:
  ```python
  REF_FORMAT = (
      "идентификатор — путь файла от contracts/ или от корня репозитория без .json "
      "(docs/project/contracts/format.md, «Ссылки на другие контракты»)"
  )


  def test_ref_format_and_target() -> None:
      nested = {"oneOf": [{"$ref": "size"}, {"$ref": "foundation/size/Lost"}]}

      assert [str(problem) for problem in check_refs(repo((SIZE, nested)))] == [
          f"{SIZE}: $ref «size»: {REF_FORMAT}",
          f"{SIZE}: $ref «foundation/size/Lost»: контракт не найден",
      ]


  @pytest.mark.parametrize(
      "ref",
      [
          "Size",
          "components/Text",
          "/components/text/Text",
          "components/text/Text.json",
          "../text/Text",
          "components/text/Definitions/TextColor",
      ],
  )
  def test_ref_format_rejected(ref: str) -> None:
      assert [str(problem) for problem in check_refs(repo((SIZE, {"oneOf": [{"$ref": ref}]})))] == [
          f"{SIZE}: $ref «{ref}»: {REF_FORMAT}"
      ]
  ```
  `tests/test_load.py` — короткое имя переходит из допустимых в отвергнутые: в `parametrize` теста `test_ref_pattern_allows_file_path` (строка 82) удалить `"TextColor"`; в `parametrize` теста `test_ref_pattern_rejects_malformed` первыми добавить `"TextColor"` и `"Size"`.
- [x] 2. Запустить `pytest tests/test_check_contracts.py tests/test_load.py --no-cov -k "ref_format or ref_pattern"` — падает: `test_ref_format_rejected[Size]` — `assert [] == ['contracts/foundation/size/Size.json: $ref «Size»: идентификатор — …']` (старый код находит `Size` по имени); остальные случаи `ref_format` — старый текст «имя контракта или идентификатор — …»; `test_ref_pattern_rejects_malformed[TextColor-…]` и `[Size-…]` — `assert [] == ["contracts/foundation/size/Size.json: корень: 'TextColor' does not match '^…'"]` (старый шаблон принимает имя)
- [x] 3. Минимальный код.
  `tools/validation/check_contracts.py`: из импорта `registry.contracts` убрать `ref_id`; строки 25–27:
  ```python
  # Ссылка — идентификатор контракта: путь файла от contracts/ или от корня без `.json`
  # (docs/project/contracts/format.md, «Ссылки на другие контракты»).
  REF = re.compile(r"[a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/([a-z][A-Za-z0-9]*/)*[A-Z][A-Za-z0-9]*")
  ```
  `check_refs`:
  ```python
      for path, key, ref in _refs(repo):
          if not REF.fullmatch(ref):
              yield Problem(
                  path,
                  f"{key} «{ref}»: идентификатор — путь файла от contracts/ или от корня репозитория без .json "
                  "(docs/project/contracts/format.md, «Ссылки на другие контракты»)",
              )
          elif id_path(ref, repo.files) is None:
              yield Problem(path, f"{key} «{ref}»: контракт не найден")
  ```
  строка 89:
  ```python
      referenced = {ref for _, _, ref in _refs(repo) if REF.fullmatch(ref)}
  ```
  `tools/registry/contracts.py`: удалить `from functools import cache`; удалить функции `ref_id` (строки 175–192) и `_contracts_by_name` (195–205); `scope` — только путь в contracts/ (ветку для путей вне contracts/ вызывал только `ref_id`; оба оставшихся вызова — `Contract.entity` и `Contract.layer` — передают путь из contracts/):
  ```python
  def scope(path):  # noqa: ANN001, ANN201
      """Сущность `<слой>/<сущность>` файла в contracts/.

      Раскладка — docs/project/contracts/files.md, «Структура каталогов».
      """
      return "/".join(path.relative_to(CONTRACTS).parts[:2])
  ```
  в `theme_roles`:
  ```python
      return {
          data["$ref"]: list(data["modes"][0]["values"]) for path, data in values.items() if path.parent == DEFAULT_THEME
      }
  ```
  в `Registry.__init__` удалить строку `self.files = …`; `resolve` — временно, до Задачи 4:
  ```python
      def resolve(self, contract, ref):  # noqa: ANN001, ANN201, D102, ARG002 contract убирает Задача 4 плана
          return self.by_id.get(ref) if isinstance(ref, str) else None
  ```
  `tools/validation/check_values.py`: импорт — `from registry.contracts import DEFAULT_THEME, ICON, ROLE_CUSTOM, ROOT, THEMES, Contract`; строка 42 — `target = repo.registry.by_id.get(data["$ref"])`; строка 176 — `target = repo.registry.by_id.get(alias["$ref"])`; строки 240–245:
  ```python
      kind = repo.values[path]["valueType"]
      return kind if isinstance(kind, str) else repo.registry.by_id.get(kind["$ref"])
  ```
  `tools/bundling/collect.py`: из импорта убрать `ref_id`; удалить `_rewrite_refs`; в `collect`:
  ```python
          "contracts": {c.id: c.data for c in sorted(repo.registry, key=lambda c: c.id)},
  ```
  `_values`:
  ```python
  def _values(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, data in sorted(repo.values.items()):
          if path.parent != DEFAULT_THEME:
              continue
          file = ROOT / path
          result[data["$ref"]] = {
              "valueType": data["valueType"],
              "modes": [
                  {
                      "name": mode["name"],
                      "values": {name: _value(item, file) for name, item in mode["values"].items()},
                  }
                  for mode in data["modes"]
              ],
          }
  ```
  (хвост функции — цикл по закрытым шкалам — без изменений); в `_scale_values` — `"valueType": scale.data["valueType"],`; `_value`:
  ```python
  def _value(node: Json, file: Path) -> Json:
      """Величина: алиас — ссылкой, пути ресурсов — от корня репозитория (bundle.md, «Значения»)."""
      if not isinstance(node, dict):
          return node
      if "$ref" in node and "value" in node:
          return {"alias": f"{node['$ref']}#{node['value']}"}
      folder = file.parent.relative_to(ROOT)
      return {key: (folder / item).as_posix() if key == "source" else item for key, item in node.items()}
  ```
  `_figma`:
  ```python
  def _figma(repo: Repo) -> dict[str, Json]:
      return {
          data["$ref"]: {key: item for key, item in data.items() if key != "$ref"}
          for _, data in sorted(repo.figma.items())
      }
  ```
  `_manifests` — цикл (переменная `path` больше не используется, `B007`):
  ```python
      for _, data in sorted(repo.manifests.items()):
          owner = repo.registry.by_id[data["$ref"]]
  ```
  Докстринг `collect` «Набор; ссылки в нём — идентификаторы контрактов.» остаётся верным.
  `schemas/contract.schema.json:508-512` и `schemas/values.schema.json:55-59` — одинаково:
  ```json
  "ref": {
    "description": "Идентификатор контракта — путь файла от contracts/ или от корня репозитория без .json (docs/project/contracts/format.md, «Ссылки на другие контракты»).",
    "type": "string",
    "pattern": "^[a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/([a-z][A-Za-z0-9]*/)*[A-Z][A-Za-z0-9]*$"
  }
  ```
- [x] 4. Тестовые данные под полный путь (Edit, там где указано «все» — `replace_all`):
  - `tests/conftest.py`: `"$ref": "Look"` → `"$ref": "core/component/definitions/Look"`; `"$ref": "Shape"` → `"$ref": "core/component/definitions/Shape"`.
  - `tests/test_contracts.py`:
    - из импорта убрать `ref_id`; удалить `REF_FILES`, `TEXT_FILE` и `test_ref_id` с его `parametrize` (строки 375–400);
    - все `"$ref": "<X>"` для `X` из `Mode`, `Percent`, `Scale`, `Custom`, `Rows`, `Step`, `Label`, `Positive`, `Share`, `SizeScale`, `SizeStyle`, `Nope` → `"$ref": "foundation/size/definitions/<X>"`;
    - `parametrize` `test_not_less_than_named_number`: `("Percent", …)` → `("foundation/size/definitions/Percent", …)`, `("Share", …)` → `("foundation/size/definitions/Share", …)`;
    - `MARKS_BASE`: `"$ref": "Look"` → `"$ref": "core/component/definitions/Look"`;
    - `color_roles`: `"$ref": "ThemedColor"` → `"$ref": "foundation/color/definitions/ThemedColor"`.
  - `tests/test_check_contracts.py`:
    - все `"$ref": "ImageSource"` → `"$ref": "components/image/definitions/ImageSource"`;
    - `test_nested_helper_referenced_by_name` переименовать в `test_nested_helper_referenced`, в нём и в `test_ref_exact_path` — `{"$ref": "Step"}` → `{"$ref": "foundation/size/definitions/steps/Step"}`;
    - `test_cycle_without_base`: `items={"$ref": "Size"}` → `items={"$ref": "foundation/size/Size"}`;
    - все `"$ref": "EventData"` → `"$ref": "core/event/definitions/EventData"`, все `"$ref": "Level"` → `"$ref": "core/event/definitions/Level"`;
    - все `"$ref": "<X>"` для `X` из `Label`, `SizeCustom`, `SizeScale`, `SizeStyle`, `SizeOther`, `SizeMissing`, `Missing` → `"$ref": "foundation/size/definitions/<X>"`;
    - `"$ref": "Percent"` → `"$ref": "foundation/size/definitions/Percent"` везде, кроме `test_role_value_type_not_object`: там `{"$ref": "foundation/color/definitions/Percent"}` (контракт лежит в `contracts/foundation/color/definitions/Percent.json`);
    - `test_scale_color_only_custom`: `{"$ref": "ThemedColor"}` → `{"$ref": "foundation/color/definitions/ThemedColor"}`;
    - ожидания: `"«SizeScale»: description не указывается — вариант описывает SizeScale"` → `"«foundation/size/definitions/SizeScale»: description не указывается — вариант описывает SizeScale"`; в `test_variant_description_missing` `["Percent"]` → `["foundation/size/definitions/Percent"]`; в `test_shared_value_other_inline` оба `f"«SizeOther»: {INLINE} {COMPOSITION}"` → `f"«foundation/size/definitions/SizeOther»: {INLINE} {COMPOSITION}"`;
    - `test_refs_of_models_not_checked` (`{"$ref": "Lost"}` в `screens/`) не трогать: модели не проверяются.
  - `tests/test_check_releases.py`: все `"$ref": "ImageSource"` → `"$ref": "components/image/definitions/ImageSource"`.
  - `tests/test_check_samples.py`: `"$ref": "Look"` → `"$ref": "core/component/definitions/Look"`.
  - `tests/test_samples.py`: `"$ref": "Label"` → `"$ref": "foundation/size/definitions/Label"`, `"$ref": "Percent"` → `"$ref": "foundation/size/definitions/Percent"`, `"$ref": "Shape"` → `"$ref": "core/component/definitions/Shape"`.
  - `tests/test_check_values.py`: `"$ref": "SpacingScale"` → `"$ref": "foundation/spacing/definitions/SpacingScale"`; `"$ref": "ThemedColor"` → `"$ref": "foundation/color/definitions/ThemedColor"`; строка 49 в `palette` — `values("Palette", …)` → `values("themes/default/Palette", …)` (ссылка передаётся аргументом — шаблон grep ниже её не ловит; без правки `check_values` молча пропустит палитру).
  - `tests/test_load.py`: все `"$ref": "SizeStyle"` → `"$ref": "foundation/size/definitions/SizeStyle"`; в ожидании строки 263 `{{'$ref': 'SizeStyle', 'extra': 1}}` → `{{'$ref': 'foundation/size/definitions/SizeStyle', 'extra': 1}}`.
  - `tests/test_collect.py`:
    - `ICON_VALUES`: `{"$ref": "IconValue"}` → `{"$ref": "themes/default/IconValue"}`;
    - `REGISTRY`: `"$ref": "ImageContent"` → `"$ref": "components/image/ImageContent"`; `test_contracts_sorted_with_resolved_refs` переименовать в `test_contracts_sorted_as_is` (ожидание без изменений);
    - все `{"$ref": "Text"` → `{"$ref": "components/text/Text"`, все `{"$ref": "Image"` → `{"$ref": "components/image/Image"`;
    - `test_figma_without_own_ref`: `"parts": [{"$ref": "ImageContent"}]` → `"parts": [{"$ref": "components/image/ImageContent"}]` (ожидание без изменений);
    - `"$ref": "SpacingScale"` → `"$ref": "foundation/spacing/definitions/SpacingScale"`; `{"$ref": "ThemedColor"}` → `{"$ref": "foundation/color/definitions/ThemedColor"}`; `"$ref": "ElevationScale"` → `"$ref": "foundation/elevation/definitions/ElevationScale"`; `{"$ref": "ElevationStyle"}` → `{"$ref": "foundation/elevation/definitions/ElevationStyle"}`.
  - Проверка: `grep -nE '"\$ref": "[A-Z][A-Za-z]*"' tests/*.py` — остались только `{"$ref": "Lost"}` в `test_refs_of_models_not_checked` (`tests/test_check_contracts.py`). `"Size"` в `parametrize` и `tests/test_dangling.py` (ссылки собранного набора) этот шаблон не ловит и не трогаются.
- [x] 5. Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] 6. Запустить `ruff format`, затем `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `python3 tools/validate.py` — код выхода 0; `python3 tools/sync.py` — `git status --short` без новых файлов (сопоставление схем `.idea/jsonSchemas.xml` не меняется)
- [x] 7. Коммит — тест, код, схемы и тестовые данные вместе

### Задача 4: `Registry.resolve` без контракта
- Изменить: `tools/registry/contracts.py`, `tools/validation/check_contracts.py`, `tools/validation/check_values.py`, `tools/validation/check_figma.py`, `tools/validation/check_releases.py`, `tools/generation/samples.py`

Вид — рефакторинг без изменения поведения: тесты не вызывают эти функции напрямую, поведение держат существующие тесты (`pytest` зелёный до и после); проверка неиспользуемых параметров — `ruff check` (`ARG001`, `ARG002`, `B007`).

- [x] 1. `tools/registry/contracts.py`:
  ```python
      def resolve(self, ref):  # noqa: ANN001, ANN201, D102
          return self.by_id.get(ref) if isinstance(ref, str) else None
  ```
  докстринг `declared_properties` — первая строка «Пары (контракт, где объявлено свойство; свойство).» (хвост «ссылки свойства разрешаются от его контракта» убрать: пары остаются для `check_contracts.py:386` — `owner is base`);
  `color_fields`:
  ```python
          return {
              prop["name"]
              for prop in self.properties(kind)
              if (target := self.resolve(prop.get("$ref"))) is not None and target.id == COLOR_ROLE
          }
  ```
  `variants`: `target = self.resolve(element["$ref"])`; `scale`: `inlined = (self.resolve(item["$ref"]) for item in contract.data["oneOf"] if item.get("inline"))`; `value_type`: `return kind if isinstance(kind, str) else self.resolve(kind["$ref"])`; `base`: `target = self.resolve(contract.data.get("extends"))`;
  `value_errors` (строки 561–575):
  ```python
              for _, prop in properties:
                  if prop["name"] in value:
                      yield from self.property_value_errors(prop, value[prop["name"]], f"{at}.{prop['name']}")
                  elif prop["required"] and not has_default(prop):
                      yield f"{at}: нет обязательного поля «{prop['name']}»"
              for _, prop in properties:
                  other = prop.get("defaultsTo")
                  target = self.resolve(prop.get("$ref"))
  ```
  `order_errors`, строка 655: `numbers = {prop["name"]: self.number(prop, filled.get(prop["name"])) for _, prop in properties}`;
  `number`:
  ```python
      def number(self, prop: dict[str, Any], value: object) -> float | None:
          """Находит число в значении свойства.

          Args:
              prop: Свойство.
              value: Значение свойства; None — значения нет.

          Returns:
              Само число, число именованного типа или число варианта `oneOf` (`variant_number`);
              None — числа нет или тип неверный.
          """
          kind = self.primitive(prop)
  ```
  `carries_number`:
  ```python
              return any(
                  prop["name"] == "value" and self.primitive(prop) in NUMBERS for prop in self.properties(variant.target)
              )
  ```
  `primitive`:
  ```python
      def primitive(self, prop: dict[str, Any]) -> str | Contract | None:
          """Тип свойства; именованный тип раскрыт в примитив (docs/project/contracts/format.md, «Именованные типы»).

          Args:
              prop: Свойство или элемент `oneOf`.

          Returns:
              Примитивный тип, контракт без раскрытия или None — ссылка не разрешилась.
          """
          return expand(self.resolve(prop.get("$ref")) or prop.get("type"), prop)[0]
  ```
  `property_value_errors`:
  ```python
      def property_value_errors(self, prop, value, at):  # noqa: ANN001, ANN201, D102
          if prop.get("type") != "array":
              kind = self.resolve(prop["$ref"]) if "$ref" in prop else prop["type"]
  ```
  и ниже в ней `kind = self.resolve(items["$ref"]) if "$ref" in items else items["type"]`;
  строка 785: `prop["name"]: self.resolve(prop.get("$ref"))`;
  `state_trees` (818), `nested` (864), `objects` (896) — цикл `for prop in self.properties(kind):` и `self.resolve(…)` без первого аргумента (`target = self.resolve(prop.get("$ref"))`; `target = self.resolve(prop.get("$ref") or prop.get("items", {}).get("$ref"))`; `target = self.resolve(ref)`).
- [x] 2. `tools/validation/check_contracts.py`:
  - строка 70: `targets = [repo.registry.resolve(ref) for ref in refs]`;
  - строка 138: `targets = [registry.resolve(element.get("$ref")) for _, element in elements]`;
  - строка 186: `target = registry.resolve(prop["items"].get("$ref"))`;
  - `_property_messages`: `yield from _default_messages(registry, prop)`;
  - `_defaults_to_messages`: `elif _kind(registry, prop) != _kind(registry, other):`;
  - ```python
    def _kind(registry: Registry, prop: dict[str, Json]) -> tuple:
        return prop.get("type"), prop.get("items"), registry.resolve(prop.get("$ref"))


    def _default_messages(registry: Registry, prop: dict[str, Json]) -> Iterator[str]:
        target = registry.resolve(prop.get("$ref"))
    ```
    и в её последней ветке `yield from registry.property_value_errors(prop, prop["default"], f"«{prop['name']}».default")`;
  - `_not_less_than_messages`: `not _has_number(registry, other)` и `if not _has_number(registry, prop):`;
  - ```python
    def _has_number(registry: Registry, prop: dict[str, Json]) -> bool:
        """Свойство — число или `oneOf` с вариантом, который несёт число (format.md, «Границы чисел»)."""
        kind = registry.primitive(prop)
    ```
  - `_variant_messages`, `_open_messages`, `_shared_value_messages`: `registry.resolve(element.get("$ref"))`;
  - `_carries_value`: `return (registry.resolve(prop["$ref"]) if "$ref" in prop else prop.get("type")) == kind`;
  - `_hint_messages`: `yield from registry.property_value_errors(prop, prop["sample"], f"«{prop['name']}».sample")`;
  - уточнения (строки 395–440): `yield from _default_messages(registry, prop)`; `target = _field_target(registry, prop)` в трёх местах;
  - ```python
    def _field_target(registry: Registry, prop: dict[str, Json]) -> Contract | None:
        """Контракт поля, у массива — его элементов (docs/project/contracts/format.md, «Массивы»)."""
        ref = prop["items"].get("$ref") if prop.get("type") == "array" else prop.get("$ref")
        return registry.resolve(ref)
    ```
  - `_narrowed_variant_messages` и `_result_messages` теряют параметр `base` (он шёл только в `_field_target`) — вместе с аргументом в их вызовах.
- [x] 3. `tools/validation/check_values.py:161-164`:
  ```python
      props = {
          prop["name"]: repo.registry.resolve(prop.get("$ref")) or prop.get("type")
          for prop in repo.registry.properties(expected)
      }
  ```
  `tools/validation/check_figma.py` — контракт в паре `Own` больше не читается (владелец идёт в `_override_messages` отдельным параметром `owner`), `Own` хранит только свойство:
  - строка 51: `Own = dict[str, dict[str, Json]]  # имя свойства → свойство`;
  - строка 79: `target = repo.registry.resolve(prop.get("$ref") or prop.get("items", {}).get("$ref"))`;
  - строка 139: `own = {prop["name"]: prop for prop in contract.data.get("properties", [])}`;
  - ```python
    def _target(registry: Registry, own: Own, name: str) -> Contract | None:
        return registry.resolve(own.get(name, {}).get("$ref"))
    ```
  - строка 259: `component.own[name]["required"]`; строка 263: `component.own[name].get("default", "none")`; строка 268: `component.own["value"].get("default")`;
  - строка 284: `_, allowed = _mapping(registry, own[name])`;
  - строка 297: `nested = {prop["name"]: prop for prop in target.data["properties"]}`;
  - строки 304–305: `for name, prop in own.items():` и `default, _ = _mapping(registry, prop)`;
  - `_mapping(registry: Registry, prop: dict[str, Json])` — `target = registry.primitive(prop)`.
  `tools/validation/check_releases.py:106`: `target = registry.resolve(level.ref)`.
  `tools/generation/samples.py`: `for prop in registry.properties(kind):`; `item = registry.resolve(items["$ref"]) if "$ref" in items else items["type"]`; `target = registry.resolve(prop["$ref"]) if "$ref" in prop else prop["type"]`.
- [x] 4. Запустить `ruff check` — `All checks passed!`. Находка `ARG001`/`ARG002`/`B007`/`F841` — параметр или переменная освободились после шагов 1–3: удалить их вместе с аргументом во всех вызовах (`grep -rn "<имя функции>(" tools`) и запустить снова. Другие находки — разобраться до коммита.
- [x] 5. Запустить `ruff format`, затем `ruff format --check` — `N files already formatted`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — код выхода 0
- [x] 6. Коммит — «Registry.resolve — по идентификатору, без контракта»

### Задача 5: Генератор Kotlin — поиск только по идентификатору
- Изменить: `<main>linking/ContractIndex.kt`, `<main>linking/ContractGraph.kt`, `<main>reading/ContractSource.kt`
- Изменить: `<test>linking/ContractIndexSpec.kt`, `<test>linking/ContractIndexSpecData.kt`, `<test>reading/ContractSourceSpec.kt`, `<test>linking/LinkerSpecData.kt`, `<test>linking/ValueLinkerSpecData.kt`

Вид — новый код (сигнатура `findSource` меняется: тест под новую сигнатуру не компилируется на старом коде).

- [ ] 1. Тест. `<test>linking/ContractIndexSpec.kt`:
  ```kotlin
  package io.github.nakulov.uidesign.generator.linking

  import io.github.nakulov.kotestkit.case
  import io.github.nakulov.kotestkit.shouldReturnTest
  import io.github.nakulov.kotestkit.withGivens
  import io.kotest.core.spec.style.BehaviorSpec

  class ContractIndexSpec : BehaviorSpec({
      withGivens(
          nameFn = { case -> "ссылка: ${case.arg1}" },
          case(arg1 = INDEX_TEXT_REF, arg2 = makeTextSource()),
          case(arg1 = INDEX_HELPER_REF, arg2 = makeTextColorSource()),
          case(arg1 = INDEX_RICH_REF, arg2 = makeTextRichColorSource()),
          case(arg1 = INDEX_EVENT_REF, arg2 = makeEventSource()),
          case(arg1 = INDEX_OLD_HELPER_REF, arg2 = null),
          case(arg1 = "TextColor", arg2 = null),
          case(arg1 = "Lost", arg2 = null),
      ) { ref, expected ->
          shouldReturnTest(expected) {
              ContractIndex(makeIndexSources()).findSource(ref)
          }
      }
  })
  ```
  `<test>linking/ContractIndexSpecData.kt` — добавить константы под `INDEX_FILE` и использовать их в `make…`:
  ```kotlin
  const val INDEX_TEXT_REF = "components/text/Text"
  const val INDEX_RICH_REF = "components/text/definitions/rich/TextRichColor"
  ```
  ```kotlin
  internal fun makeTextSource(): ContractSource {
      return makeIndexSource(id = INDEX_TEXT_REF, isPublic = true)
  }
  ```
  ```kotlin
  internal fun makeTextRichColorSource(): ContractSource {
      return makeIndexSource(id = INDEX_RICH_REF, isPublic = false)
  }
  ```

  `<test>reading/ContractSourceSpec.kt` — удалить первый `withGivens` (случаи «сущность: …»); `SOURCE_ENTITY` остаётся — его берёт случай «каталог».

  `<test>linking/LinkerSpecData.kt` — константы блоком после `NO_DESCRIPTION_MESSAGE` (строка 91, последняя константа файла):
  ```kotlin
  const val SPACING_SCALE_REF = "$SPACING_ENTITY/$SPACING_SCALE_TYPE"
  const val SPACING_CUSTOM_REF = "$SPACING_ENTITY/$SPACING_CUSTOM_TYPE"
  const val APPEARANCE_PLAIN_REF = "$APPEARANCE_ENTITY/$APPEARANCE_PLAIN_TYPE"
  const val PRESSABLE_STATES_REF = "$PRESSABLE_ENTITY/$PRESSABLE_STATES_TYPE"
  const val OFFSET_REF = "$TONE_ENTITY/$OFFSET_TYPE"
  const val TONE_REF = "$TONE_ENTITY/$TONE_TYPE"
  const val ALPHA_REF = "$TONE_ENTITY/$ALPHA_TYPE"
  const val NAMED_REF = "$TONE_ENTITY/$NAMED_TYPE"
  const val SIZE_REF = "$TONE_ENTITY/$SIZE_TYPE"
  const val BORDER_REF = "$TONE_ENTITY/$BORDER_TYPE"
  const val GESTURE_DATA_REF = "$GESTURE_ENTITY/$GESTURE_DATA_TYPE"
  const val TILE_OFFSET_REF = "$TILE_ENTITY/$TILE_OFFSET_TYPE"
  ```
  Замены в ссылках (строки по текущему файлу):
  - 99: `makeElement(ref = SPACING_CUSTOM_REF, name = Constructs.CUSTOM)`; 131: `put(key = Constructs.REF, value = SPACING_SCALE_REF)`;
  - 265: `value = APPEARANCE_PLAIN_REF`; 285: `value = PRESSABLE_STATES_REF`;
  - 632, 643: `makeDescribedElement(ref = SIZE_REF, name = SIZE)`; 635: `value = ALPHA_REF`; 639: `makeElement(ref = BORDER_REF, name = BORDER)`; 640, 644: `makeDescribedElement(ref = OFFSET_REF, name = OFFSET)`;
  - 710: `put(key = Constructs.EXTENDS, value = NAMED_REF)`; 715: `value = TONE_REF`; 721: `value = SIZE_REF`; 727: `value = BORDER_REF`;
  - 845, 846: `makeDescribedElement(ref = GESTURE_DATA_REF, name = …)`; 941: `value = TILE_OFFSET_REF`.
  Идентификаторы источников — те же константы: 102 `makeSource(id = SPACING_SCALE_REF)`, 115 `makeSource(id = SPACING_CUSTOM_REF)`, 211 `makeSource(id = APPEARANCE_PLAIN_REF)`, 291 `makeSource(id = PRESSABLE_STATES_REF)`, 628 `makeWeightSource(id = SIZE_REF, …)`, 629 `makeWeightSource(id = BORDER_REF, …)`, 630 `makeWeightSource(id = OFFSET_REF, …)`, 682 `makeSource(id = TONE_REF, …)`, 690 `makeSource(id = ALPHA_REF, …)`, 698 `makeSource(id = NAMED_REF, …)`, 849 `makeSource(id = GESTURE_DATA_REF)`, 945 `makeSource(id = TILE_OFFSET_REF)`.
  Строка 390 `value = "Missing"` не трогать: случай «контракт не найден» верен и для полного пути.

  `<test>linking/ValueLinkerSpecData.kt` — константы под `*_TYPE`:
  ```kotlin
  const val KIND_REF = "$CHOICE_ENTITY/$KIND_TYPE"
  const val PERCENT_REF = "$CHOICE_ENTITY/$PERCENT_TYPE"
  const val EMPTY_REF = "$CHOICE_ENTITY/$EMPTY_TYPE"
  const val BOX_REF = "$CHOICE_ENTITY/$BOX_TYPE"
  ```
  Замены: 87 `makeSource(id = KIND_REF)`, 93 `makeSource(id = PERCENT_REF)`, 96 `makeSource(id = EMPTY_REF)`, 99 `makeSource(id = BOX_REF)`; 103 `value = KIND_REF`; 118 `makeInlineElement(ref = KIND_REF)`; 125 `makeElement(ref = PERCENT_REF, name = RATIO_VARIANT)`; 126 `makeElement(ref = EMPTY_REF, name = NONE_VARIANT)`; 127 `makeElement(ref = BOX_REF, name = BOX_VARIANT)`.
- [ ] 2. Минимальный код. `<main>linking/ContractIndex.kt` — начало класса:
  ```kotlin
  // Ссылки — по docs/project/contracts/format.md, «Ссылки на другие контракты»: ссылка — идентификатор.
  internal class ContractIndex(
      sources: List<ContractSource>,
  ) {

      private val byId = sources.associateBy { source -> source.id }

      fun findSource(ref: String): ContractSource? = byId[ref]

      fun getSource(from: ContractSource, ref: String): ContractSource =
          findSource(ref) ?: error(message = "${from.root.file}: контракт «$ref» не найден")
  ```
  (остальные функции без изменений.)
  `<main>linking/ContractGraph.kt`:
  ```kotlin
      fun findProblems(): List<Problem> = reachableSources.flatMap { source ->
          findRefs(source, isInlineIncluded = true).mapNotNull { use -> findRefProblem(use) }
      }
  ```
  строка 32: `val variantUses = uses.filter { (_, element) -> findTarget(element) == source }`;
  строка 48: `return isLinked && findTarget(prop)?.root?.findString(Constructs.TYPE) == Constructs.BASE`;
  строка 54: `?.let { prop -> findTarget(prop) }`;
  строка 69: `findRefs(owner, isInlineIncluded).mapNotNull { (_, ref) -> index.findSource(ref) }`;
  строки 97–106:
  ```kotlin
      private fun findTarget(node: Node): ContractSource? =
          node.findString(Constructs.REF)?.let { ref -> index.findSource(ref) }

      private fun isFieldTarget(source: ContractSource): Boolean =
          reachableSources.any { owner -> findFieldNodes(owner).any { node -> findTarget(node) == source } }

      private fun findRefProblem(use: Pair<Node, String>): Problem? {
          val (node, ref) = use
          val target = index.findSource(ref)
  ```
  `<main>reading/ContractSource.kt`: удалить `private const val ENTITY_SEGMENTS = 2` и свойство `entity` с комментарием.
- [ ] 3. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractIndexSpec*' --tests '*ContractSourceSpec*' --tests '*LinkerSpec*'` — `BUILD SUCCESSFUL`
- [ ] 4. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL` (detekt: нет `UnusedParameter`, `UnusedPrivateProperty`)
- [ ] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `git status --short kotlin/models/api kotlin/renderers/api` пусто; `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] 6. Коммит — тесты и код вместе

### Задача 6: Правила и справочник — ссылка полным путём
- Изменить: `docs/project/contracts/format.md:506-533,194,288,356,599-600`, `docs/project/contracts/values.md:99`, `docs/project/contracts/files.md:125`, `docs/project/architecture/bundle.md:74,116`

Тест: не применим — текст правил без логики.

- [ ] 1. `docs/project/contracts/format.md` — абзацы от «Ссылка записывается именем или идентификатором контракта:» до конца блока примеров заменить:
  ````markdown
  Ссылка записывается идентификатором контракта — путём его файла без `.json`:

  1. Контракт в `contracts/` — путь от `contracts/`, например `components/text/Text` или
     `components/text/definitions/TextColor`. Внутренний тип своей сущности — тоже полным путём.
  2. Внутренний контракт вне `contracts/` ([Структура каталогов](files.md#структура-каталогов)) — путь от корня
     репозитория, например `themes/default/ColorPalette`.
  3. Короткое имя без `/`, относительные пути (`../`), ведущий `/` и расширение `.json` не используются: по полному
     пути видно, в каком каталоге лежит файл. Перенос или переименование файла меняет идентификатор; старая ссылка —
     ошибка «контракт не найден» валидатора и генератора.

  Тот же идентификатор контракта используется в наборе плагина и в Figma
  ([Идентификация объектов](../figma/update.md#идентификация-объектов)).

  **Примеры:**

  ```json
  { "$ref": "foundation/spacing/definitions/SpacingScale" }
  { "$ref": "foundation/spacing/Spacing" }
  { "$ref": "components/text/definitions/TextColor" }
  ```
  ````
  Примеры выше по файлу: строка 194 `"valueType": { "$ref": "foundation/typography/definitions/TypographyStyle" },`; строка 288 `"$ref": "components/textField/definitions/keyboard/Keyboard"`; строки 599–600 `{ "$ref": "foundation/spacing/definitions/SpacingScale", "inline": true },` и `{ "$ref": "foundation/spacing/definitions/SpacingCustom", "name": "custom" }`.
  Строка 356 — путь в примере не существует: `"$ref": "components/text/MaxLines"` → `"$ref": "components/text/definitions/maxLines/MaxLines"`.
- [ ] 2. `docs/project/contracts/values.md:99`: `"onSurface": { "$ref": "themes/default/ColorPalette", "value": "warmGray10" }`; `docs/project/contracts/files.md:125`: `{ "name": "overlay", "$ref": "core/appearance/definitions/plain/AppearanceFill", "required": false, "sample": { "solid": "overlayPressed" } }`.
- [ ] 3. `docs/project/architecture/bundle.md:74`: «2. Значения `$ref` и `extends` — уже идентификаторы целевых контрактов ([Идентификаторы](#идентификаторы)): ссылки не переписываются.»; строка 116: «2. Значение — содержимое файла без `$ref`; ссылки внутри — уже идентификаторы.»
- [ ] 4. Запустить `grep -rnE '"(\$ref|extends)": "[A-Z][A-Za-z]*"' docs/project` — пусто
- [ ] 5. Коммит — «Правило ссылок: только полный путь»

### Приёмка
- [ ] Запустить `python3 tools/validate.py` — код выхода 0
- [ ] Запустить `pytest` — `N passed`, порог покрытия пройден
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `ruff format --check` — `N files already formatted`
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Запустить `git diff --exit-code origin/dev -- kotlin/models/api kotlin/renderers/api` — код выхода 0 (эталоны ABI не изменились)
- [ ] Что даёт этот PR — проверено: `grep -rlE '"(\$ref|extends)": "[^"/]+"' contracts themes` — пусто
- [ ] Крайние случаи обработаны: ссылка `Size` — ошибка формата `validate.py` (`test_ref_format_rejected[Size]`); `TextColor` — генератор не находит источник (`ContractIndexSpec`); `$ref` соседнего контракта в `figma.json`/`docs.json` коротким именем — ошибка схемы и проверки
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам
- [ ] Документация: `format.md`, `values.md`, `files.md`, `bundle.md`, `figma-json.md`, `manifest.md` — обновлены в задачах 2 и 6

## Открыто
- нет

## После завершения
- Ручная проверка: открыть `contracts/foundation/corners/CornerRadius.json` и `contracts/components/image/figma.json` — `$ref` записаны полным путём; `python3 tools/validate.py` на чистой ветке — без ошибок.
