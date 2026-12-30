# Папки foundation по сущности

**Цель:** переименовать папки foundation по сущности (`borderWidth/` → `border/`, `colorRole/` → `color/`, `cornerRadius/` → `corners/`, `typographyRole/` → `typography/`), а главный контракт определять по месту файла, а не по имени папки.
**Архитектура:** главный контракт — единственный контракт в корне каталога сущности. Валидатор, реестр Python, генератор Kotlin и плагин перестают выводить его имя из имени папки (PR 1). Затем синтетические тестовые данные (PR 2) и сами папки (PR 3, PR 4) переводятся на новые имена, тексты — на новые адреса (PR 5).
**Стек:** Python 3 (`tools/`, pytest, ruff), Kotlin (генератор, KotestKit), TypeScript (плагин Figma), JSON-контракты.

---

## Ограничения
- Имена контрактов, определений и файлов значений не меняются: `ColorRole.json`, `ThemedColor.json`, `themes/default/ColorRole.values.json` и др. — переименование контрактов дало бы конфликт имён с Compose и SwiftUI (журнал эпика #483, 5/5).
- Не трогать: поле `cornerRadius` у `AppearancePlain` и его использование в `tools/generation/presets.py` — сущность по-прежнему `CornerRadius` (журнал эпика, 5/5).
- Формат набора (`bundleFormat`, `spec-versions.json`) не меняется: признак главного контракта в набор не добавляется, отбор документации — по наличию величин (решено в плане, 2026-12-30).
- Последствия приняты: адреса меняются, переменные Figma пересоздаются, живых макетов на текущей библиотеке нет (журнал эпика, «Тестирование», «Обработка ошибок»).
- Файлы правятся только Edit и Write; Bash — для `git mv` и команд проверки, одна команда за вызов.

## Обзор
- Что реализуется: четыре папки foundation названы по сущности; главный контракт узнаётся по месту файла во всех четырёх местах кода; правило CTR-LAYOUT-1 и `files.md` п. 2 разрешают имя главного контракта, отличное от имени каталога.
- Какую проблему решает, что даёт: адрес цвета — `foundation/color/ColorRole#primary` вместо `foundation/colorRole/ColorRole#primary`; путь называет сущность так, как её ищут.
- Как встраивается: валидатор ловит сущность без контракта в корне и с двумя контрактами в корне — защита, которую давала проверка имени, остаётся.
- Критерии цели:
  - папки `contracts/foundation/border/`, `color/`, `corners/`, `typography/` есть, старых нет;
  - `validate.py` принимает главный контракт не по имени папки и сообщает «нет главного контракта» и «в корне больше одного контракта» — с тестами;
  - реестр Python (`Contract.kind`), генератор Kotlin (`isPublic`) и плагин (страницы документации foundation) определяют главный контракт по месту файла;
  - пакет Kotlin — `io.github.nakulov.uidesign.foundation.color`, класс `ColorRole`; спека `ColorRoleSpec` — в этом пакете;
  - `sync.py`, `validate.py`, `ruff`, `pytest`, `kotlin build`, проверки плагина — зелёные;
  - `git grep` по `colorRole/`, `borderWidth/`, `cornerRadius/`, `typographyRole/`, `colorrole` ничего не находит;
  - импорт PluginTest в пустой файл Figma проходит без ошибок, в `sharedPluginData` новые адреса (вручную).

## Контекст
- Задействованные файлы:
  - `tools/validation/check_layout.py:39,61` — главный контракт ищется как `pascal(папка).json`
  - `tools/registry/contracts.py:40` — `COLOR_ROLE`; `:207-208` — `pascal`; `:326` — `kind` по имени папки
  - `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/reading/ContractReader.kt:67-68` — `isPublic` по имени папки
  - `figma-plugin/src/ids.ts:6-12` — идентификаторы foundation; `:26-33` — `isMain` по имени папки; вызывается только в `figma-plugin/src/documentation.ts:127`
  - `figma-plugin/src/render/foundation/token.ts:8` — комментарий с путём README
  - `contracts/**` — `$ref` с путём на четыре сущности; `themes/default/{ColorRole,TypographyRole}.values.json`
  - `.idea/jsonSchemas.xml` — пишет `sync.py`; `kotlin/models/api/{android,desktop}/models.api` — пишет `updateKotlinAbi`
  - `docs/project/contracts/layout.md:17-20`, `files.md:46-48` — правило «имя главного контракта совпадает с каталогом»; `files.md:202`, `values.md:41`, `architecture/bundle.md:33`, `figma/update.md:107` — примеры адресов
- Паттерны: проверки валидатора возвращают `Problem(путь, сообщение)`, тест сравнивает `str(problem)` целиком (`tests/test_check_layout.py`); спеки генератора — `withGivens` + `shouldReturnTest` с данными в `*SpecData.kt` (`ContractReaderSpec.kt`).
- Зависимости: `tools/bundling/collect.py:112` и `Registry.color_fields` (`contracts.py:409`) ищут `ColorRole` по константе `COLOR_ROLE` — тесты с `color_fields` и `collect` (`test_check_contracts.py::test_scale_color_only_custom`, `test_collect.py::SHADOWS`) переходят на новый путь вместе с константой, в PR 3. Пакет Kotlin берётся из папки (`KotlinNames.kt:66`) — без правки.
- `bundle.values` содержит foundation-идентификатор только у главного контракта: файл значений ссылается только на публичный или внутренний контракт (`values.md`, «Правила величин» п. 1; `check_values.py:95`), закрытая шкала попадает в набор только у `kind == "public"` (`collect.py:86`). Поэтому `isMain` в `documentation.ts:127` лишний.

## Структура файлов
PR 1 — главный контракт по месту файла:
- Изменить: `tools/validation/check_layout.py:8,39-42,61-63` — корень сущности: любой `<Имя>.json` в `PascalCase`, подсчёт контрактов в корне
- Изменить: `tests/test_check_layout.py:62-79` — новые сообщения, главный не по имени папки, два контракта в корне
- Изменить: `tools/registry/contracts.py:207-208,326` — `kind` по месту файла, `pascal` удаляется
- Изменить: `tests/test_contracts.py` — тест `kind`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/reading/ContractReader.kt:21-23,67-68` — `isPublic` по глубине пути
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/reading/ContractReaderSpec.kt`, `ContractReaderSpecData.kt` — случай «главный не по имени каталога»
- Изменить: `figma-plugin/src/ids.ts:26-33` — удалить `isMain`
- Изменить: `figma-plugin/src/documentation.ts:16,125-127` — отбор foundation по наличию величин
- Изменить: `docs/project/contracts/layout.md:17-20` — CTR-LAYOUT-1 с оговоркой об имени
- Изменить: `docs/project/contracts/files.md:46-48` — «Структура каталогов», п. 2

PR 2 — синтетические тестовые данные:
- Изменить: `tests/test_check_values.py:251,270,275,300,341`, `tests/test_samples.py:93,103,104`, `tests/test_contracts.py:338,356,362,386,393,399,406`, `tests/test_check_contracts.py:736,737,748,756,765` — `foundation/colorRole` → `foundation/color`
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/KotlinOutputSpecData.kt:200,237,242,551,561,817,824,868,1014`, `RenderersSpecOutputSpecData.kt:125,258,281`, `SamplesSpecOutputSpecData.kt:17,34,61,105` — `colorRole`/`colorrole` → `color`

PR 3 — `colorRole/` → `color/`:
- Перенести: `contracts/foundation/colorRole/` → `contracts/foundation/color/` (без правок)
- Изменить: `$ref` в `contracts/components/badge/definitions/BadgeText.json:22`, `contracts/components/image/definitions/ImageResourceIcon.json:14`, `contracts/components/text/definitions/TextColor.json:7`, `TextSpanIcon.json:20`, `TextSpanText.json:21`, `contracts/components/textField/TextField.json:84`, `contracts/core/appearance/definitions/AppearanceFill.json:7`, `AppearanceStroke.json:14`, `contracts/foundation/elevation/definitions/ElevationStyle.json:34`
- Изменить: `themes/default/ColorRole.values.json:2`, `tools/registry/contracts.py:40`, `figma-plugin/src/ids.ts:6`
- Изменить: `figma-plugin/src/render/foundation/token.ts:8` — комментарий называет `color/`
- Перенести с правкой `package`: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/foundation/colorrole/ColorRoleSpec.kt`, `ColorRoleSpecData.kt` → `.../foundation/color/`
- Изменить: `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/UiDesignJsonSpec.kt:8-9`, `UiDesignJsonSpecData.kt:10-11,22`
- Изменить: `tests/test_contracts.py:411`, `tests/test_check_contracts.py:716,724,728`, `tests/test_collect.py:175,177,191,194`
- Порождённые: `.idea/jsonSchemas.xml` (`sync.py`), `kotlin/models/api/android/models.api`, `kotlin/models/api/desktop/models.api` (`updateKotlinAbi`)

PR 4 — `typographyRole/`, `cornerRadius/`, `borderWidth/` → `typography/`, `corners/`, `border/`:
- Перенести: три папки (без правок)
- Изменить: `$ref` в `contracts/components/badge/definitions/BadgeText.json:15`, `contracts/components/text/Text.json:49`, `TextSpanIcon.json:14`, `TextSpanText.json:15`, `contracts/components/textField/TextField.json:65`, `contracts/components/textField/definitions/Placeholder.json:17`, `contracts/core/appearance/definitions/AppearancePlain.json:23`, `AppearanceStroke.json:8`
- Изменить: `themes/default/TypographyRole.values.json:2,4`, `figma-plugin/src/ids.ts:9,10,12`
- Порождённые: `.idea/jsonSchemas.xml`, `kotlin/models/api/{android,desktop}/models.api`

PR 5 — тексты называют новые адреса:
- Изменить: `docs/project/contracts/files.md:202`, `docs/project/contracts/values.md:41`, `docs/project/architecture/bundle.md:33`, `docs/project/figma/update.md:107`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — главный контракт = единственный контракт в корне сущности (журнал эпика, 5/5; журнал груминга #487). Подходы: из груминга.
- Решения:
  - валидатор допускает в корне любой `<PascalCase>.json` и считает их: 0 — «нет главного контракта: в корне нет `<Имя>.json`», 2 и больше — «в корне больше одного контракта: A.json, B.json» — сущность без контракта и с двумя контрактами по-прежнему ловится;
  - `Contract.kind` — `public` при `path.parent == entity`; генератор Kotlin — `isPublic = parts.size == ROOT_DEPTH`; генератор новых ошибок не получает: сущность с двумя контрактами останавливает `validate.py`;
  - `isMain` в плагине удаляется: у foundation-контракта величины в наборе есть только у главного (решено в плане, 2026-12-30);
  - разбивка: сначала механизм (PR 1), затем данные, потом папки по одной цели на PR — блок PR 3 атомарен (`$ref`, константа и тесты с `COLOR_ROLE` меняются вместе).
- Как вписывается в систему: путь данных тот же; меняются пути, адреса и способ узнать главный контракт.
- Обратная совместимость: не нужна — живых макетов нет, переменные Figma пересоздаются; ABI моделей Kotlin меняется (пакет), версия до `1.0.0`.
- Запасной: нет — подход груминга не зависит от неизвестного.
- Отклонено:
  - удалить проверку имени и оставить ревью — два контракта в корне молча дают два публичных класса, сущность без контракта не ловится;
  - префикс «имя папки — начало имени контракта» — `corners` → `CornerRadius` не проходит;
  - явная пометка главного контракта — повтор того, что видно из места файла;
  - признак главного контракта в наборе для плагина — меняет формат набора и `bundleFormat`, а признак уже есть: величины в `bundle.values`.

## Технические детали
- Структуры данных и изменения: нет новых; `pascal` и `isMain` удаляются.
- Параметры и форматы: сообщения валидатора — `<каталог сущности>: нет главного контракта: в корне нет <Имя>.json (docs/project/contracts/files.md, «Структура каталогов»)` и `<каталог сущности>: в корне больше одного контракта: A.json, B.json (…)`; список допустимых в корне — `<Имя>.json, docs.json, figma.json, preview.json, definitions/, demos/, docs/, samples/`.
- Поток обработки: без изменений.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: главный контракт определяется по месту файла
  - [x] Задача 1: валидатор раскладки находит главный контракт по месту
  - [x] Задача 2: `Contract.kind` по месту файла
  - [x] Задача 3: `isPublic` генератора Kotlin по месту файла
  - [x] Задача 4: страницы документации foundation без `isMain`
  - [x] Задача 5: правила CTR-LAYOUT-1 и «Структура каталогов» п. 2
  - [x] Приёмка
- PR 2: синтетические тестовые данные называют папку `color`
  - [x] Задача 6: тестовые данные Python и генератора Kotlin на `foundation/color`
  - [x] Приёмка
- PR 3: папка `colorRole/` названа `color/`
  - [x] Задача 7: перенос `colorRole/` → `color/`
  - [x] Приёмка
- PR 4: папки типографики, скруглений и толщин рамок названы по сущности
  - [x] Задача 8: перенос `typographyRole/`, `cornerRadius/`, `borderWidth/`
  - [x] Приёмка
- PR 5: тексты проекта называют новые адреса
  - [ ] Задача 9: примеры адресов в документах
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- `python3 tools/bundle.py`, `npm --prefix figma-plugin run build`, импорт PluginTest в пустой файл Figma — без ошибок; в `sharedPluginData` переменных и стилей — адреса `foundation/color/ColorRole#…`, `foundation/typography/TypographyRole#…`, `foundation/corners/CornerRadius#…`, `foundation/border/BorderWidth#…`; на страницах документации есть ColorRole, TypographyRole, CornerRadius, BorderWidth.

## PR 1: главный контракт определяется по месту файла
**Объём:** `check_layout.py`, `contracts.py`, `ContractReader.kt`, `ids.ts`, `documentation.ts`, их тесты, `layout.md`, `files.md`; ≈ 11 файлов

### Задача 1: валидатор раскладки находит главный контракт по месту
- Изменить: `tools/validation/check_layout.py:8,39-42,61-63` — корень сущности допускает любой `<Имя>.json`, подсчёт контрактов в корне
- Изменить: `tests/test_check_layout.py:62-79` — сообщения и новые случаи

Изменение поведения.

- [x] 1. Падающие тесты: в `tests/test_check_layout.py` заменить `test_foreign_item_of_entity` и `test_entity_name_contract_and_readme` и добавить два теста после `test_entity_name_contract_and_readme`:
  ```python
  @pytest.mark.parametrize("name", ["notes.md", "old/a.json", "README.md", "size.json", "Size.values.json"])
  def test_foreign_item_of_entity(name: str) -> None:
      assert folders(f"{ENTITY}/{name}") == [
          (
              f"{ENTITY}/{Path(name).parts[0]}: посторонний файл сущности, допустимы: <Имя>.json, docs.json, "
              f"figma.json, preview.json, definitions/, demos/, docs/, samples/ {WHERE}"
          )
      ]


  def test_entity_name_contract_and_readme() -> None:
      assert [
          str(problem) for problem in check_entities(files("contracts/core/Text_Field/figma.json", "contracts/core/a.md"))
      ] == [
          "contracts/core/Text_Field: имя каталога сущности не в lowerCamelCase",
          f"contracts/core/Text_Field: нет главного контракта: в корне нет <Имя>.json {WHERE}",
          f"contracts/core/Text_Field: нет docs/README.md {README_WHERE}",
      ]


  def test_main_contract_named_not_by_folder() -> None:
      repo = files("contracts/foundation/color/ColorRole.json", "contracts/foundation/color/docs/README.md")

      assert list(check_contract_folders(repo)) == []
      assert list(check_entities(repo)) == []


  def test_more_than_one_contract_in_root() -> None:
      repo = files(f"{ENTITY}/Size.json", f"{ENTITY}/SizeScale.json", f"{ENTITY}/docs/README.md")

      assert [str(problem) for problem in check_entities(repo)] == [
          f"{ENTITY}: в корне больше одного контракта: Size.json, SizeScale.json {WHERE}"
      ]
  ```
- [x] 2. Запустить `pytest tests/test_check_layout.py --no-cov` — падает на проверках: `test_foreign_item_of_entity` — `допустимы: Size.json, …` вместо `допустимы: <Имя>.json, …`; `test_entity_name_contract_and_readme` — `нет главного контракта Text_Field.json`; `test_main_contract_named_not_by_folder` — `assert [Problem(...посторонний файл сущности...)] == []`; `test_more_than_one_contract_in_root` — `assert [] == [...]`
- [x] 3. Минимальный код в `tools/validation/check_layout.py`:
  - строка 8 — убрать `pascal` из импорта:
    ```python
    from registry.contracts import DEFINITIONS, DEMOS, ENTITY_README, LOWER_CAMEL, ROOT, SERVICE_DIRS, SERVICE_FILES
    ```
  - после строки `PASCAL = re.compile(...)` добавить:
    ```python
    CONTRACT = "<Имя>.json"  # контракт в корне сущности: имя в PascalCase, не обязательно по каталогу
    ```
  - цикл `ITEM_DEPTH` в `check_contract_folders` (строки 38-42):
    ```python
        for path in _folders(repo, "contracts", ITEM_DEPTH):
            if not _is_entity_item(repo, path):
                allowed = ", ".join([CONTRACT, *sorted(SERVICE_FILES), *(f"{name}/" for name in sorted(SERVICE_DIRS))])
                yield Problem(path, f"посторонний файл сущности, допустимы: {allowed} {WHERE}")
    ```
  - в `check_entities` вместо строк 61-63:
    ```python
            contracts = _root_contracts(repo, entity)
            if not contracts:
                yield Problem(entity, f"нет главного контракта: в корне нет {CONTRACT} {WHERE}")
            elif len(contracts) > 1:
                yield Problem(entity, f"в корне больше одного контракта: {', '.join(contracts)} {WHERE}")
    ```
  - после `_folders` добавить:
    ```python
    def _is_entity_item(repo: Repo, path: Path) -> bool:
        """Проверяет, что файл или каталог в корне сущности допустим: контракт, служебный файл или каталог."""
        if path in repo.files:
            return _is_contract(path) or path.name in SERVICE_FILES
        return path.name in SERVICE_DIRS


    def _is_contract(path: Path) -> bool:
        """Проверяет, что имя файла — имя контракта: <Имя>.json в PascalCase."""
        return path.suffix == ".json" and PASCAL.fullmatch(path.stem) is not None


    def _root_contracts(repo: Repo, entity: Path) -> list[str]:
        """Возвращает имена контрактов в корне каталога сущности по алфавиту."""
        return sorted(path.name for path in repo.files if path.parent == entity and _is_contract(path))
    ```
  - докстринг `check_entities` — «Проверяет каждую сущность: имя каталога, единственный контракт в корне и README.»
- [x] 4. Запустить `pytest tests/test_check_layout.py --no-cov` — `N passed`
- [x] 5. Запустить `ruff format --check` — `N files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `N passed`, порог покрытия пройден; `python3 tools/validate.py` — код выхода 0
- [x] 6. Коммит — тест и код вместе: «Валидатор находит главный контракт по месту файла»

### Задача 2: `Contract.kind` по месту файла
- Изменить: `tools/registry/contracts.py:207-208,326` — `kind`, удалить `pascal`
- Изменить: `tests/test_contracts.py` — тест `kind`

Изменение поведения.

- [x] 1. Падающий тест: в `tests/test_contracts.py` после `test_value_type` добавить:
  ```python
  @pytest.mark.parametrize(
      ("path", "expected"),
      [
          ("contracts/foundation/color/ColorRole.json", "public"),
          ("contracts/foundation/color/definitions/ThemedColor.json", "helper"),
          ("themes/default/ColorPalette.json", "internal"),
      ],
  )
  def test_kind(path: str, expected: str) -> None:
      assert Contract(ROOT / path, {"name": Path(path).stem}).kind == expected
  ```
- [x] 2. Запустить `pytest tests/test_contracts.py --no-cov` — падает: `test_kind[contracts/foundation/color/ColorRole.json-public]` — `AssertionError: assert 'helper' == 'public'`
- [x] 3. Минимальный код в `tools/registry/contracts.py`:
  - строка 326:
    ```python
            return "public" if self.path.parent == self.entity else "helper"
    ```
  - удалить функцию `pascal` (строки 207-208) с пустыми строками после неё — других вызовов нет (`git grep -n -w pascal -- tools tests` после задачи 1 находит только её)
  - докстринг `kind` (строка 323) — блоком с переносом:
    ```python
            """public, helper или internal — по месту файла.

            public — контракт в корне каталога сущности, helper — в definitions/, internal — вне contracts/
            (docs/project/contracts/files.md, «Структура каталогов»).
            """
    ```
- [x] 4. Запустить `pytest tests/test_contracts.py --no-cov` — `N passed`
- [x] 5. Запустить `ruff format --check`, `ruff check`, `pytest` — `All checks passed!`, `N passed`, порог покрытия пройден; `python3 tools/validate.py` — код выхода 0
- [x] 6. Коммит — тест и код вместе: «Реестр узнаёт главный контракт по месту файла»

### Задача 3: `isPublic` генератора Kotlin по месту файла
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/reading/ContractReader.kt:21-23,67-68`
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/reading/ContractReaderSpec.kt`, `ContractReaderSpecData.kt`

Изменение поведения.

- [x] 1. Падающий тест: в `ContractReaderSpec.kt` в `withGivens` после первого `case` добавить:
  ```kotlin
          case(
              arg1 = "главный контракт не по имени каталога и его определение",
              arg2 = makeCornersFiles(),
              arg3 = makeCornersSources(),
          ),
  ```
  В `ContractReaderSpecData.kt` после `READER_KIND_TEXT` добавить константы:
  ```kotlin
  const val READER_RADIUS_PATH = "foundation/corners/CornerRadius.json"
  const val READER_RADIUS_SCALE_PATH = "foundation/corners/definitions/CornerRadiusScale.json"
  const val READER_RADIUS_TEXT = """{"name": "CornerRadius", "type": "integer", "min": 0}"""
  const val READER_RADIUS_SCALE_TEXT = """{"name": "CornerRadiusScale", "type": "enum",
      "values": [{"name": "$READER_ZERO"}]}"""
  ```
  и после `makeReaderSources()` — функции:
  ```kotlin
  internal fun makeCornersFiles(): List<TextFile> {
      return listOf(
          TextFile(path = READER_RADIUS_PATH, text = READER_RADIUS_TEXT),
          TextFile(path = READER_RADIUS_SCALE_PATH, text = READER_RADIUS_SCALE_TEXT),
          TextFile(path = "foundation/corners/docs/README.md", text = FULL_README),
      )
  }

  internal fun makeCornersSources(): Checked<List<ContractSource>> {
      val radius = ContractSource(
          id = "foundation/corners/CornerRadius",
          root = Node(
              json = buildJsonObject {
                  put(key = Constructs.NAME, value = "CornerRadius")
                  put(key = Constructs.TYPE, value = Constructs.INTEGER)
                  put(key = Constructs.MIN, value = 0)
              },
              file = "contracts/$READER_RADIUS_PATH",
              place = "",
          ),
          isPublic = true,
          behavior = BEHAVIOR_TEXT,
      )
      val scale = ContractSource(
          id = "foundation/corners/CornerRadiusScale",
          root = Node(
              json = buildJsonObject {
                  put(key = Constructs.NAME, value = "CornerRadiusScale")
                  put(key = Constructs.TYPE, value = Constructs.ENUM)
                  putJsonArray(key = Constructs.VALUES) {
                      addJsonObject {
                          put(key = Constructs.NAME, value = READER_ZERO)
                      }
                  }
              },
              file = "contracts/$READER_RADIUS_SCALE_PATH",
              place = "",
          ),
          isPublic = false,
      )
      return Checked(value = listOf(radius, scale), problems = emptyList())
  }
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractReaderSpec*'` — падает в случае «главный контракт не по имени каталога…»: ожидалось `isPublic=true, behavior=### Состояния…`, получено `isPublic=false, behavior=null`
- [x] 3. Минимальный код в `ContractReader.kt`:
  - строки 67-68 — вместо `entityName` и `isPublic`:
    ```kotlin
            // Главный контракт — единственный в корне сущности; имя может отличаться от каталога: color/ColorRole.json.
            val isPublic = parts.size == ROOT_DEPTH
    ```
  - комментарий класса — заменить строки 21-23 (строка 20 пустая, остаётся):
    ```kotlin
    // Пути — от папки contracts/: <слой>/<сущность>/<Имя>.json — главный контракт
    // и <слой>/<сущность>/definitions/<Имя>.json (docs/project/contracts/files.md); из README сущности — «Поведение»
    // главного контракта. Неизвестное поле, вид, тип или статус — ошибка с местом, а не пропуск.
    ```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractReaderSpec*'` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL` (после правки; API моделей не меняется — эталоны без изменений)
- [x] 6. Запустить `kotlin/gradlew -p kotlin :generator:check` — `BUILD SUCCESSFUL`
- [x] 7. Коммит — тест и код вместе: «Генератор Kotlin узнаёт главный контракт по месту файла»

### Задача 4: страницы документации foundation без `isMain`
- Изменить: `figma-plugin/src/ids.ts:26-33` — удалить `isMain` с JSDoc
- Изменить: `figma-plugin/src/documentation.ts:16,125-127` — отбор по наличию величин

Тест: не применим — `documentation.ts` работает с API Figma, модульных тестов у него нет; `isMain` удаляется, нового расчёта нет. Проверка — `typecheck`, `lint`, `build`, страницы в Figma после завершения.

- [x] 1. В `figma-plugin/src/ids.ts` удалить строки 26-33 — JSDoc «Главный контракт сущности…» и функцию `isMain` целиком, с пустой строкой после неё.
- [x] 2. В `figma-plugin/src/documentation.ts`:
  - строка 16:
    ```ts
    import { mark, ref } from "./ids";
    ```
  - строки 125-127 (строка 124 `this.checks = new AutoChecks(…)` не трогается): перед строкой 125 (`// oxlint-disable-next-line …`) вставить комментарий, в строке 127 убрать `isMain(id) && `. Итог строк 125-129:
    ```ts
            // Величины в наборе есть только у главного контракта foundation
            // (docs/project/architecture/bundle.md, «Значения»).
            // oxlint-disable-next-line typescript/strict-boolean-expressions -- бейзлайн
            const foundation = Object.entries(this.bundle.contracts)
                .filter(([id]) => id.startsWith("foundation/") && this.bundle.values[id])
    ```
- [x] 3. Запустить `npm --prefix figma-plugin run format` — код выхода 0 (после правки: форматирует файлы)
- [x] 4. Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0, вывода нет; `npm --prefix figma-plugin test` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`; `npm --prefix figma-plugin run lint` — код выхода 0; `npm --prefix figma-plugin run build` — код выхода 0
- [x] 5. Коммит: «Документация foundation отбирает главные контракты по величинам набора»

### Задача 5: правила CTR-LAYOUT-1 и «Структура каталогов» п. 2
- Изменить: `docs/project/contracts/layout.md:17-20`
- Изменить: `docs/project/contracts/files.md:46-48`

Тест: не применим — текст правил; правило сверяет валидатор из задачи 1.

- [x] 1. `docs/project/contracts/layout.md`, CTR-LAYOUT-1 — строки «Почему», «Проверка» и первый пункт списка:
  ```markdown
  Почему: правило `COM-PKG-2` — в корне только точка входа. Корень читают первым, и по нему видно, что это за сущность, без деталей её документации. Каталог называет сущность так, как её ищут в пути, а имя контракта — имя класса без конфликта с платформой (`Color` есть в Compose и SwiftUI).
  Проверка: `validate.py` — посторонний файл сущности, нет главного контракта, больше одного контракта в корне; ревью
  - Главный контракт — единственный контракт в корне, `<Имя>.json` в `PascalCase`; имя может отличаться от имени каталога: `color/ColorRole.json` ([Структура каталогов](files.md#структура-каталогов), п. 2).
  ```
- [x] 2. `docs/project/contracts/files.md`, п. 2 (строки 46-48):
  ```markdown
  2. Главный (публичный) контракт сущности — единственный контракт в корне её каталога, `<Имя>.json`; имя может
     отличаться от имени каталога: `spacing/Spacing.json`, `color/ColorRole.json`. Других контрактов в корне каталога
     нет. Поле `name` контракта совпадает с именем файла. Что ещё лежит в корне каталога — [раскладка каталога сущности](layout.md).
  ```
- [x] 3. Запустить `python3 tools/validate.py` — код выхода 0 (проверяет ссылки документов)
- [x] 4. Коммит: «Правило раскладки разрешает имя главного контракта не по каталогу»

### Приёмка
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `ruff format --check` — `N files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `git grep -n -E 'pascal|isMain|entityName' -- tools figma-plugin/src kotlin/generator/src/main` ничего не находит
- [x] Крайние случаи обработаны: нет контракта в корне, два контракта, не `PascalCase`, `*.values.json` в корне — тесты задачи 1
- [x] Порог покрытия: итоговый процент `pytest` сверен с `fail_under` в `.coveragerc`; замер выше порога на целое и больше — `fail_under` поднят до замера с округлением вниз в этом же PR (`docs/project/README.md`, «Тесты Python»)

## PR 2: синтетические тестовые данные называют папку `color`
**Объём:** 4 файла тестов Python, 3 файла данных спек генератора Kotlin; ≈ 7 файлов

### Задача 6: тестовые данные Python и генератора Kotlin на `foundation/color`
- Изменить: `tests/test_check_values.py:251,270,275,300,341`, `tests/test_samples.py:93,103,104`, `tests/test_contracts.py:338,356,362,386,393,399,406`, `tests/test_check_contracts.py:736,737,748,756,765`
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/emitting/KotlinOutputSpecData.kt:200,237,242,551,561,817,824,868,1014`, `RenderersSpecOutputSpecData.kt:125,258,281`, `SamplesSpecOutputSpecData.kt:17,34,61,105`

Рефакторинг тестовых данных без изменения поведения: данные синтетические, от реальных папок и константы `COLOR_ROLE` не зависят (их тесты с `COLOR_ROLE` — в задаче 7). После задачи 2 `color/ColorRole.json` — главный контракт.

- [x] 1. Python — в перечисленных строках заменить `foundation/colorRole` на `foundation/color` (в путях `contracts/foundation/colorRole…` и идентификаторах `foundation/colorRole/…`); строки `tests/test_check_contracts.py:716,724,728` и `tests/test_contracts.py:411` не трогать. Пример, `tests/test_contracts.py:338`:
  ```python
  COLOR_FOLDER = ROOT / "contracts/foundation/color"
  ```
  `tests/test_check_values.py:341`:
  ```python
          f"contracts/foundation/color/ColorRole.json: нет файла значений в теме default ({VALUES_DOC}, «Темы»)",
  ```
- [x] 2. Kotlin — в перечисленных строках: `io.github.nakulov.uidesign.foundation.colorrole` → `io.github.nakulov.uidesign.foundation.color`, `foundation/colorRole` → `foundation/color`, `io/github/nakulov/uidesign/foundation/colorrole/` → `io/github/nakulov/uidesign/foundation/color/`. Пример, `KotlinOutputSpecData.kt:817`:
  ```kotlin
          name = Name(entity = "foundation/color", simple = "Tint"),
  ```
  `RenderersSpecOutputSpecData.kt:125`:
  ```kotlin
  import io.github.nakulov.uidesign.foundation.color.tints
  ```
- [x] 3. Запустить `pytest tests/test_check_values.py tests/test_samples.py tests/test_contracts.py tests/test_check_contracts.py --no-cov` — `N passed`
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*KotlinOutputSpec*' --tests '*RenderersSpecOutputSpec*' --tests '*SamplesSpecOutputSpec*'` — `BUILD SUCCESSFUL`
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL` (после правки; меняются только тестовые данные — эталоны без изменений)
- [x] 6. Запустить `ruff format --check`, `ruff check`, `pytest`, `kotlin/gradlew -p kotlin :generator:check` — `N files already formatted`, `All checks passed!`, `N passed` с порогом покрытия, `BUILD SUCCESSFUL`
- [x] 7. Коммит: «Синтетические тестовые данные называют папку color»

### Приёмка
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Что даёт этот PR — проверено: `git grep -n colorRole -- kotlin/generator/src/test tests/test_check_values.py tests/test_samples.py` ничего не находит
- [x] Крайние случаи: нет — правка данных

## PR 3: папка `colorRole/` названа `color/`
**Объём:** перенос папки, 9 контрактов, файл значений, константы Python и плагина, тесты с реальными путями и `COLOR_ROLE`, спеки моделей Kotlin, порождённые `.idea` и `models.api`; ≈ 21 файл (перенос без правок и перенос `ColorRoleSpec(Data).kt` с правкой только `package` не считаются)

### Задача 7: перенос `colorRole/` → `color/`
- Перенести: `contracts/foundation/colorRole/` → `contracts/foundation/color/`
- Изменить: 9 контрактов, `themes/default/ColorRole.values.json:2`, `tools/registry/contracts.py:40`, `figma-plugin/src/ids.ts:6`, `figma-plugin/src/render/foundation/token.ts:8`
- Перенести: `ColorRoleSpec.kt`, `ColorRoleSpecData.kt` в `foundation/color/`
- Изменить: `UiDesignJsonSpec.kt:8-9`, `UiDesignJsonSpecData.kt:10-11,22`, `tests/test_contracts.py:411`, `tests/test_check_contracts.py:716,724,728`, `tests/test_collect.py:175,177,191,194`
- Порождённые: `.idea/jsonSchemas.xml`, `kotlin/models/api/android/models.api`, `kotlin/models/api/desktop/models.api`

Миграция без изменения поведения: тесты под новые пути с прежними проверками → перенос → зелёный.

- [x] 1. Тесты под новые пути:
  - `tests/test_contracts.py:411`: `colors = registry.by_id["foundation/color/ColorRole"]`
  - `tests/test_check_contracts.py:716`: `folder = "contracts/foundation/color"`; `:724`: `{"type": "object", "properties": [prop("color", **{"$ref": "foundation/color/ColorRole"})]},`; `:728`: `names = {"foundation/color/ColorRole": ["shadow"]}`
  - `tests/test_collect.py:175`: `foundation("color/ColorRole.json", type="role", valueType={"$ref": "ThemedColor"}, custom=True),`; `:177`: `"color/definitions/ThemedColor.json",`; `:191`: `properties=[{"name": "blur", "type": "float"}, {"name": "color", "$ref": "foundation/color/ColorRole"}],`; `:194`: `{"foundation/color/ColorRole": ["shadow"]},`
  - `kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/UiDesignJsonSpec.kt:8-9`:
    ```kotlin
    import io.github.nakulov.uidesign.foundation.color.ColorRole
    import io.github.nakulov.uidesign.foundation.color.colorRoles
    ```
  - `UiDesignJsonSpecData.kt:10-11,22`:
    ```kotlin
    import io.github.nakulov.uidesign.foundation.color.ColorRole
    import io.github.nakulov.uidesign.foundation.color.ThemedColor
    ```
    ```kotlin
    const val CUSTOM_ROLE_NAME_MESSAGE = "foundation/color/ColorRole: имя роли «custom» занято"
    ```
  - `git mv kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/foundation/colorrole kotlin/models/src/desktopTest/kotlin/io/github/nakulov/uidesign/foundation/color`; первая строка `ColorRoleSpec.kt` и `ColorRoleSpecData.kt`:
    ```kotlin
    package io.github.nakulov.uidesign.foundation.color
    ```
- [x] 2. Перенос данных:
  - `git mv contracts/foundation/colorRole contracts/foundation/color`
  - в 9 контрактах строка `"$ref": "foundation/colorRole/ColorRole",` → `"$ref": "foundation/color/ColorRole",`: `contracts/components/badge/definitions/BadgeText.json:22`, `contracts/components/image/definitions/ImageResourceIcon.json:14`, `contracts/components/text/definitions/TextColor.json:7`, `contracts/components/text/definitions/TextSpanIcon.json:20`, `contracts/components/text/definitions/TextSpanText.json:21`, `contracts/components/textField/TextField.json:84`, `contracts/core/appearance/definitions/AppearanceFill.json:7`, `contracts/core/appearance/definitions/AppearanceStroke.json:14`, `contracts/foundation/elevation/definitions/ElevationStyle.json:34`
  - `themes/default/ColorRole.values.json:2`: `"$ref": "foundation/color/ColorRole",`
  - `tools/registry/contracts.py:40`: `COLOR_ROLE = "foundation/color/ColorRole"`
  - `figma-plugin/src/ids.ts:6`: `export const COLOR = "foundation/color/ColorRole";`
- [x] 3. Запустить `python3 tools/sync.py` — код выхода 0 (после правки: перезаписывает `.idea/jsonSchemas.xml`)
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL` (после правки: перезаписывает `models.api`, пакет `foundation/color`)
- [x] 5. Запустить `npm --prefix figma-plugin run format` — код выхода 0 (после правки `ids.ts`)
- [x] 6. Запустить `python3 tools/validate.py` — код выхода 0; `pytest` — `N passed`, порог пройден; `ruff format --check`, `ruff check` — зелёные
- [x] 7. Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`; `npm --prefix figma-plugin run typecheck`, `lint`, `build` — код выхода 0; `npm --prefix figma-plugin test` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] 8. Коммит — тесты, данные и порождённые файлы вместе: «Папка colorRole названа color»
- [x] 9. Комментарий называет новую папку — `figma-plugin/src/render/foundation/token.ts:8`: ` * (contracts/foundation/color/docs/README.md, «Светлый и тёмный режим»).`
- [x] 10. Запустить `npm --prefix figma-plugin run format` — код выхода 0 (после правки `token.ts`); `npm --prefix figma-plugin run typecheck`, `lint` — код выхода 0; `npm --prefix figma-plugin test` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] 11. Коммит: «Комментарий token.ts называет папку color»

### Приёмка
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `git grep -n -E 'colorRole/|foundation\.colorrole' -- contracts themes tools tests kotlin figma-plugin/src .idea` ничего не находит
- [x] Крайние случаи: `ColorRole.json` в `color/` — главный (validate.py без «нет главного контракта»), пакет моделей — `foundation.color` (`models.api`)

## PR 4: папки типографики, скруглений и толщин рамок названы по сущности
**Объём:** перенос трёх папок, 8 контрактов, файл значений, `ids.ts`, порождённые `.idea` и `models.api`; ≈ 13 файлов

### Задача 8: перенос `typographyRole/`, `cornerRadius/`, `borderWidth/`
- Перенести: `contracts/foundation/typographyRole/` → `typography/`, `cornerRadius/` → `corners/`, `borderWidth/` → `border/`
- Изменить: 8 контрактов, `themes/default/TypographyRole.values.json:2,4`, `figma-plugin/src/ids.ts:9,10,12`
- Порождённые: `.idea/jsonSchemas.xml`, `kotlin/models/api/{android,desktop}/models.api`

Тест: не применим — перенос данных; ссылки проверяет `validate.py`, разбор моделей — спека образцов в `kotlin build`.

- [x] 1. `git mv contracts/foundation/typographyRole contracts/foundation/typography`; `git mv contracts/foundation/cornerRadius contracts/foundation/corners`; `git mv contracts/foundation/borderWidth contracts/foundation/border` — по одной команде.
- [x] 2. Ссылки:
  - `"$ref": "foundation/typographyRole/TypographyRole",` → `"$ref": "foundation/typography/TypographyRole",`: `contracts/components/badge/definitions/BadgeText.json:15`, `contracts/components/text/Text.json:49`, `contracts/components/text/definitions/TextSpanIcon.json:14`, `contracts/components/text/definitions/TextSpanText.json:15`, `contracts/components/textField/TextField.json:65`, `contracts/components/textField/definitions/Placeholder.json:17`
  - `contracts/core/appearance/definitions/AppearancePlain.json:23`: `"$ref": "foundation/corners/CornerRadius",` (имя поля `cornerRadius` не трогать)
  - `contracts/core/appearance/definitions/AppearanceStroke.json:8`: `"$ref": "foundation/border/BorderWidth",`
  - `themes/default/TypographyRole.values.json:2`: `"$ref": "foundation/typography/TypographyRole",`; `:4`: `"$ref": "foundation/typography/TypographyStyle"`
  - `figma-plugin/src/ids.ts:9,10,12`:
    ```ts
    export const CORNER_RADIUS = "foundation/corners/CornerRadius";
    export const BORDER_WIDTH = "foundation/border/BorderWidth";
    ```
    ```ts
    export const TYPOGRAPHY = "foundation/typography/TypographyRole";
    ```
- [x] 3. Запустить `python3 tools/sync.py` — код выхода 0 (после правки)
- [x] 4. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL` (после правки)
- [x] 5. Запустить `npm --prefix figma-plugin run format` — код выхода 0 (после правки `ids.ts`)
- [x] 6. Запустить `python3 tools/validate.py` — код выхода 0; `pytest` — `N passed`; `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`; `npm --prefix figma-plugin run typecheck`, `lint`, `build` — код выхода 0; `npm --prefix figma-plugin test` — `ℹ fail 0`; `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] 7. Коммит — данные и порождённые файлы вместе: «Папки типографики, скруглений и толщин рамок названы по сущности»

### Приёмка
- [x] Запустить `python3 tools/validate.py` — код выхода 0
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [x] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `git grep -n -E 'typographyRole/|cornerRadius/|borderWidth/' -- contracts themes figma-plugin/src .idea kotlin` ничего не находит
- [x] Крайние случаи: поле `cornerRadius` у `AppearancePlain` и в пресетах осталось (`git grep -n '"cornerRadius"' -- contracts/core/appearance` находит поле)

## PR 5: тексты проекта называют новые адреса
**Объём:** 4 документа; ≈ 4 файла

### Задача 9: примеры адресов в документах
- Изменить: `docs/project/contracts/files.md:202`, `docs/project/contracts/values.md:41`, `docs/project/architecture/bundle.md:33`, `docs/project/figma/update.md:107`

Тест: не применим — тексты; проверка — `git grep` по старым путям и `validate.py` (ссылки документов).

- [ ] 1. Правки:
  - `files.md:202`: `"color": { "$ref": "foundation/color/ColorRole" }`
  - `values.md:41`: `  "$ref": "foundation/color/ColorRole",`
  - `bundle.md:33`: `    "foundation/color/ColorRole": {`
  - `update.md:107`: `   | Переменная параметра стиля               | `foundation/typography/TypographyRole#bodyMedium/fontSize` |` — ширину колонки выровнять по соседним строкам таблицы
- [ ] 2. Запустить `python3 tools/validate.py` — код выхода 0
- [ ] 3. Коммит: «Тексты проекта называют новые адреса foundation»

### Приёмка
- [ ] Запустить `! git grep -n -E 'colorRole/|borderWidth/|cornerRadius/|typographyRole/|colorrole' -- ':!plans'` — код выхода 0: старых путей нет (план сам их называет — исключён)
- [ ] Запустить `python3 tools/validate.py` — код выхода 0
- [ ] Запустить `ruff format --check` — `N files already formatted`
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `pytest` — `N passed`, порог покрытия пройден
- [ ] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin test` — `ℹ fail 0`
- [ ] Запустить `npm --prefix figma-plugin run format:check` — `All matched files use the correct format.`
- [ ] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] Последний блок: критерии цели из «Обзора» — по пунктам (ручной импорт в Figma — «После завершения»)

## Открыто
- нет

## После завершения
- Ручная проверка: `python3 tools/bundle.py`, `npm --prefix figma-plugin run build`, запустить плагин в пустом файле Figma и импортировать PluginTest — импорт без ошибок; у переменных и стилей в `sharedPluginData` (`uiContracts`, `ref`) адреса `foundation/color/ColorRole#…`, `foundation/typography/TypographyRole#…`, `foundation/corners/CornerRadius#…`, `foundation/border/BorderWidth#…`; страницы документации ColorRole, TypographyRole, CornerRadius и BorderWidth построены.
