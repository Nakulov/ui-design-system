# README сущности лежит в docs/

**Цель:** README каждой сущности переезжает из корня её каталога в `<сущность>/docs/README.md`; правило раскладки записано в новом `docs/project/contracts/layout.md`.
**Архитектура:** валидатор, сборщик бандла и генератор Kotlin ищут README по новому пути, а 20 файлов переезжают одним коммитом вместе с проверкой раскладки. Работа идёт тремя PR в long-ветке. Правило CTR-LAYOUT дополняет COM-PKG банка так же, как STRATA-SCREEN: ссылается на ID и называет исключение. Новых проверок нет: правятся только места, где README искался по корню сущности.
**Стек:** Python 3 (`tools/`, pytest, ruff), Kotlin (генератор, Kotest + KotestKit), Markdown, TypeScript (только комментарии).

---

## Ограничения
- Не трогать: `figma.json`, `docs.json`, `preview.json` в корне сущности — их перенос входит в #484; CTR-LAYOUT их не называет.
- Не трогать: поиск главного контракта по имени папки — `tools/validation/check_layout.py:39,61`, `ContractReader.kt:66-67`. Оговорку «имя может отличаться» и правку кода вносит #487.
- Новых проверок валидатора нет: правятся только места, где README ищется по корню сущности.
- Правила 3 и 4 в `layout.md` (`samples/`, `definitions/`) пишут свои подзадачи эпика #483, здесь — только CTR-LAYOUT-1 и CTR-LAYOUT-2.

## Обзор
- Что реализуется: `contracts/<слой>/<сущность>/README.md` → `contracts/<слой>/<сущность>/docs/README.md` у всех 20 сущностей; новый файл правил `layout.md` с CTR-LAYOUT-1 и CTR-LAYOUT-2.
- Какую проблему решает, что даёт: в корне каталога сущности по COM-PKG-2 лежит только точка входа, то есть главный контракт, а документация — в `docs/`. Все сущности разложены одинаково, второй файл документации не потребует переносить первый.
- Как встраивается: служебные имена каталога сущности (`tools/registry/contracts.py`) теряют `README.md` и получают `docs/`. Проверка README, тексты бандла и раздел «Поведение» в моделях Kotlin читают новый путь.
- Критерии цели:
  - у каждой из 20 сущностей README лежит в `docs/README.md`, в корне каталога `README.md` нет;
  - `python3 tools/validate.py` — `Ошибок нет`, `pytest` и `kotlin/gradlew -p kotlin build` зелёные;
  - в бандле 20 текстов README (`texts: 20`), раздел «Поведение» есть в 14 сгенерированных моделях Kotlin, как до переноса;
  - CTR-LAYOUT-1 и CTR-LAYOUT-2 записаны в `docs/project/contracts/layout.md`, на него ссылаются `files.md`, `contracts/README.md`, `docs/project/README.md`;
  - вне `contracts/` нет ссылок на старый путь `contracts/<слой>/<сущность>/README.md`.

## Контекст
- Задействованные файлы:
  - `tools/registry/contracts.py:34-35` — служебные файлы и каталоги сущности; `:720,727,769` — путь README `Component` в докстрингах и сообщении
  - `tools/validation/check_layout.py:64-65` — наличие README у сущности
  - `tools/validation/check_readmes.py:79` — образцы ищутся рядом с README
  - `tools/bundling/collect.py:158-163` — тексты README в бандл, владелец по `path.parent`
  - `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/reading/ContractReader.kt:72` — «Поведение» из `<слой>/<сущность>/README.md`
  - `docs/project/contracts/files.md` — «Структура каталогов», «README сущности»
  - ссылки на README: `docs/project/contracts/format.md:399`, `docs/project/figma/mapping.md:13`, `docs/project/figma/presets.md:68,70`, `docs/project/figma/render.md:230,249,292,335,342,351`, `figma-plugin/src/render/core/padding.ts:2`, `figma-plugin/src/render/core/sides.ts:1`, `figma-plugin/src/render/foundation/token.ts:6,9`
- Паттерны: владелец образца в `collect.py:144` — `by_entity.get(ROOT / path.parent.parent)` и проверка имени каталога; тексты README берутся так же. Константы каталогов сущности (`DEFINITIONS`, `DEMOS`) лежат в `tools/registry/contracts.py`, рядом встаёт `DOCS`. Формат правила задаёт `docs/project/contracts/README.md` («Формат правила»), шапка «Дополняет COM-PKG» и названное исключение — как в STRATA-SCREEN банка.
- Зависимости: `tools/validation/load.py:82` уже читает каждый `README.md` репозитория, `DiskFiles.kt:24` — каждый файл с именем `README.md`: оба подхватывают `docs/README.md` без правок.
- Команды проекта (`docs/project/README.md`, «Запусти»): в таблице момент не указан, поэтому он определён по назначению команды. После правки — `python3 tools/sync.py`, `kotlin/gradlew -p kotlin updateKotlinAbi`, `ruff format`, `npm --prefix figma-plugin run format`: они меняют файлы. До коммита — проверки `ruff check`, `pytest`, `python3 tools/validate.py`, `kotlin build`, `typecheck`, `test`, `format:check`, `lint`.

## Структура файлов
- Перенести: `contracts/<слой>/<сущность>/README.md` → `contracts/<слой>/<сущность>/docs/README.md`, 20 сущностей. С правками ссылок 13 файлов: `badge`, `container`, `image`, `pressable`, `scrollList`, `text`, `textField`, `event` (`samples/` → `../samples/`), `colorRole`, `icon`, `typographyRole` (`../../../docs/` → `../../../../docs/`), `borderWidth`, `elevation` (`definitions/` → `../definitions/`). Без правок 7: `appearance`, `layout`, `component`, `padding`, `spacing`, `cornerRadius`, `size`.
- Изменить: `tools/registry/contracts.py:34-35` — `DOCS`, `ENTITY_README`, служебные имена без `README.md` и с `docs/`; `:720,727,769` — путь README `Component`
- Изменить: `tools/validation/check_layout.py:8,64-65` — README сущности по пути `docs/README.md`
- Изменить: `tests/test_check_layout.py:24,57-63,66-73` — допустимые имена и сообщение о README
- Изменить: `tools/validation/check_readmes.py:79` — образцы в `samples/` каталога сущности, на уровень выше README
- Изменить: `tests/test_check_readmes.py:9,13,76,82-93` — README в `docs/`, ссылки от него
- Изменить: `tools/bundling/collect.py:6-18,158-163` — владелец README по каталогу над `docs/`
- Изменить: `tests/test_collect.py:246-255` — тексты из `docs/README.md`
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/reading/ContractReader.kt:9,72` — «Поведение» из `docs/README.md`
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/reading/ContractReaderSpecData.kt:32` — README в `docs/`
- Создать: `docs/project/contracts/layout.md` — правила раскладки каталога сущности CTR-LAYOUT
- Изменить: `docs/project/contracts/files.md` — дерево, п. 2, 3, 5, таблица служебных имён, ссылка `:72`, «README сущности» и заготовка
- Изменить: `docs/project/contracts/README.md:10` — строка `CTR-LAYOUT` в таблице файлов
- Изменить: `docs/project/README.md:9` — `layout.md` в строке про `contracts/`
- Изменить: `docs/project/contracts/format.md:399`, `docs/project/figma/mapping.md:13`, `docs/project/figma/presets.md:68,70`, `docs/project/figma/render.md:230,249,292,335,342,351` — ссылки на `docs/README.md`
- Изменить: `figma-plugin/src/render/core/padding.ts:2`, `figma-plugin/src/render/core/sides.ts:1`, `figma-plugin/src/render/foundation/token.ts:6,9` — пути README в комментариях

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подход и архитектура: из груминга — CTR-LAYOUT-1 без оговорки об имени главного контракта. Подходы: из груминга — «CTR-LAYOUT-1 без оговорки».
- Решения:
  - Путь README задаёт одна константа `ENTITY_README = Path(DOCS, "README.md")` в `tools/registry/contracts.py`, рядом с `DEFINITIONS` и `DEMOS`. Проверка раскладки и сборщик берут его оттуда, а не пишут строку заново.
  - `collect._texts` повторяет приём `_samples` (`collect.py:144`): владелец — `by_entity` каталога над `docs/`, плюс проверка имени каталога. README вне `docs/`, в том числе корневой `README.md`, в тексты не попадает.
  - В генераторе — приватная константа `DOCS` над классом (KT-CLASS-1) рядом с `DEFINITIONS`. `GeneratorFiles.README` остаётся именем файла: по нему `DiskFiles` отбирает файлы.
  - Сообщения валидатора ссылаются на `files.md` («Структура каталогов», «README сущности»): оба раздела остаются и после PR 3 ведут к `layout.md`. В PR 1 и PR 2 нет ссылок на ещё не созданный файл.
  - Порядок блоков: перенос с валидатором, затем бандл и генератор, затем правило и ссылки — в одном блоке перенос с кодом не помещается в лимит (13 README с правками). Пока ветка long, между PR 1 и PR 2 тексты README выпадают из бандла и «Поведение» — из моделей, а ссылки в `docs/project/` до PR 3 указывают на старый путь; в `dev` все три блока приходят вместе.
- Как вписывается в систему: `load.py` и `DiskFiles` уже читают README из любого каталога. Новый путь знают только места, которые по README определяют сущность.
- Обратная совместимость: не нужна — README читают только инструменты этого репозитория, старый путь после переноса отклоняет валидатор (`README.md` в корне — посторонний файл).
- Запасной: нет — выбор подхода закрыт на груминге, другой раскладки задача не допускает.
- Отклонено: оговорка «имя главного контракта может отличаться от имени папки» и правка его поиска здесь — сверх задачи про README; новое поведение без данных проверялось бы только тестами (груминг; делает #487).

## Технические детали
- Структуры данных и изменения: `SERVICE_FILES = {"figma.json", "docs.json", PREVIEW}`, `SERVICE_DIRS = {DEFINITIONS, "samples", DEMOS, DOCS}`. Содержимое `docs/` не проверяется: новых проверок нет.
- Параметры и форматы: ссылки README на образцы — `../samples/<случай>.json`, на правила проекта — `../../../../docs/project/…`.
- Поток обработки: `load.py` → `repo.readmes` (все `README.md`) → `check_readmes` (только `contracts/`), `collect._texts` (только `<сущность>/docs/README.md`); `DiskFiles` → `ContractReader` (`<слой>/<сущность>/docs/README.md` главного контракта).

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: README сущности лежит в docs/, валидатор его принимает
  - [x] Задача 1: Валидатор раскладки ждёт docs/README.md, README перенесены
  - [x] Задача 2: Проверка README ищет образцы на уровень выше docs/
  - [x] Приёмка
- PR 2: Бандл и генератор читают README из docs/
  - [x] Задача 3: Тексты бандла берутся из docs/README.md
  - [x] Задача 4: Генератор Kotlin читает «Поведение» из docs/README.md
  - [x] Приёмка
- PR 3: Правило раскладки записано и ссылки ведут на новое место
  - [x] Задача 5: Правила CTR-LAYOUT и раскладка в files.md
  - [x] Задача 6: Ссылки на README сущностей в правилах и плагине
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Открыть на GitHub каталог любой сущности, например `contracts/components/text/`, и убедиться, что `docs/README.md` открывается, а ссылки «Примеры» ведут на образцы.

## PR 1: README сущности лежит в docs/, валидатор его принимает
**Объём:** 13 README, перенесённых с правками ссылок (7 без правок не считаются), `tools/registry/contracts.py`, `tools/validation/check_layout.py`, `tools/validation/check_readmes.py`, `tests/test_check_layout.py`, `tests/test_check_readmes.py`; ≈ 18 файлов

### Задача 1: Валидатор раскладки ждёт docs/README.md, README перенесены
- Изменить: `tools/registry/contracts.py:34-35,720,727,769` — `DOCS`, `ENTITY_README`, служебные имена; путь README `Component`
- Изменить: `tools/validation/check_layout.py:8,64-65` — наличие `docs/README.md`
- Изменить: `tests/test_check_layout.py` — допустимые имена, `README.md` в корне посторонний, сообщение
- Перенести: 20 `contracts/<слой>/<сущность>/README.md` → `…/docs/README.md`, в 13 — правка ссылок

- [x] 1. Падающий тест: `tests/test_check_layout.py` — заменить три теста.

  `test_valid_folders`:
  ```python
  def test_valid_folders() -> None:
      names = (
          "Size.json",
          "docs/README.md",
          "figma.json",
          "definitions/SizeScale.json",
          "samples/min.json",
          "demos/all.json",
      )
      repo = files(*(f"{ENTITY}/{name}" for name in names))

      assert list(check_contract_folders(repo)) == []
  ```

  `test_foreign_item_of_entity`:
  ```python
  @pytest.mark.parametrize("name", ["notes.md", "old/a.json", "README.md"])
  def test_foreign_item_of_entity(name: str) -> None:
      assert folders(f"{ENTITY}/{name}") == [
          (
              f"{ENTITY}/{Path(name).parts[0]}: посторонний файл сущности, допустимы: Size.json, docs.json, "
              f"figma.json, preview.json, definitions/, demos/, docs/, samples/ {WHERE}"
          )
      ]
  ```

  `test_entity_name_contract_and_readme`:
  ```python
  def test_entity_name_contract_and_readme() -> None:
      assert [
          str(problem) for problem in check_entities(files("contracts/core/Text_Field/figma.json", "contracts/core/a.md"))
      ] == [
          "contracts/core/Text_Field: имя каталога сущности не в lowerCamelCase",
          f"contracts/core/Text_Field: нет главного контракта Text_Field.json {WHERE}",
          f"contracts/core/Text_Field: нет docs/README.md {README_WHERE}",
      ]
  ```
- [x] 2. Запустить `pytest tests/test_check_layout.py --no-cov` — падает: в `test_valid_folders` `assert [Problem(... 'contracts/foundation/size/docs' ... посторонний файл сущности ...)] == []`; в `test_foreign_item_of_entity[README.md]` `assert [] == [...]`, в остальных — список допустимых имён с `README.md` и без `docs/`; в `test_entity_name_contract_and_readme` — `нет README.md` вместо `нет docs/README.md`.
- [x] 3. Минимальный код.

  `tools/registry/contracts.py:33-35` — было:
  ```python
  # служебные файлы сущности (docs/project/contracts/files.md, «Структура каталогов»)
  SERVICE_FILES = {"README.md", "figma.json", "docs.json", PREVIEW}
  SERVICE_DIRS = {DEFINITIONS, "samples", DEMOS}
  ```
  стало:
  ```python
  DOCS = "docs"  # документация сущности (docs/project/contracts/files.md, «README сущности»)
  ENTITY_README = Path(DOCS, "README.md")  # README от каталога сущности
  # служебные файлы сущности (docs/project/contracts/files.md, «Структура каталогов»)
  SERVICE_FILES = {"figma.json", "docs.json", PREVIEW}
  SERVICE_DIRS = {DEFINITIONS, "samples", DEMOS, DOCS}
  ```
  В том же файле — Edit с `replace_all`: `contracts/core/component/README.md` → `contracts/core/component/docs/README.md` (строки 720, 727, 769).

  `tools/validation/check_layout.py:8` — было:
  ```python
  from registry.contracts import DEFINITIONS, DEMOS, LOWER_CAMEL, ROOT, SERVICE_DIRS, SERVICE_FILES, pascal
  ```
  стало:
  ```python
  from registry.contracts import DEFINITIONS, DEMOS, ENTITY_README, LOWER_CAMEL, ROOT, SERVICE_DIRS, SERVICE_FILES, pascal
  ```
  `tools/validation/check_layout.py:64-65` — было:
  ```python
          if entity / "README.md" not in repo.files:
              yield Problem(entity, f"нет README.md {README_WHERE}")
  ```
  стало:
  ```python
          if entity / ENTITY_README not in repo.files:
              yield Problem(entity, f"нет {ENTITY_README.as_posix()} {README_WHERE}")
  ```
- [x] 4. Запустить `pytest tests/test_check_layout.py --no-cov` — `N passed`.
- [x] 5. Перенос README. Каталоги `docs/` — одной командой:
  ```sh
  mkdir -p contracts/components/scrollList/docs contracts/components/textField/docs contracts/components/image/docs contracts/components/pressable/docs contracts/components/container/docs contracts/components/text/docs contracts/components/badge/docs contracts/core/appearance/docs contracts/core/layout/docs contracts/core/component/docs contracts/core/padding/docs contracts/core/event/docs contracts/foundation/borderWidth/docs contracts/foundation/typographyRole/docs contracts/foundation/spacing/docs contracts/foundation/elevation/docs contracts/foundation/cornerRadius/docs contracts/foundation/size/docs contracts/foundation/icon/docs contracts/foundation/colorRole/docs
  ```
  Затем на каждую из 20 сущностей — отдельной командой `git mv contracts/<слой>/<сущность>/README.md contracts/<слой>/<сущность>/docs/README.md`: `components/` — `scrollList`, `textField`, `image`, `pressable`, `container`, `text`, `badge`; `core/` — `appearance`, `layout`, `component`, `padding`, `event`; `foundation/` — `borderWidth`, `typographyRole`, `spacing`, `elevation`, `cornerRadius`, `size`, `icon`, `colorRole`.
- [x] 6. Ссылки в перенесённых README — Edit с `replace_all`:
  - `](samples/` → `](../samples/` в `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/docs/README.md` и `contracts/core/event/docs/README.md`;
  - `](../../../docs/` → `](../../../../docs/` в `contracts/foundation/{colorRole,icon,typographyRole}/docs/README.md`;
  - `](definitions/` → `](../definitions/` в `contracts/foundation/{borderWidth,elevation}/docs/README.md`.
- [x] 7. Запустить `python3 tools/sync.py`, затем `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`; `git status --short` не показывает изменённых файлов, кроме файлов этой задачи: эталоны ABI содержат только объявление `Documentation.behavior`, без текстов README.
- [x] 8. Запустить `python3 tools/validate.py` — `Ошибок нет`; `git grep -nE "(components|core|foundation)/[a-zA-Z]+/README\.md" -- tools contracts tests ':!tests/test_collect.py'` — вывода нет (`tests/test_collect.py` правит задача 3 в PR 2).
- [x] 9. Запустить `ruff format`, затем `ruff format --check` — `N files already formatted`, `ruff check` — `All checks passed!`, `pytest` — `N passed`, порог покрытия пройден.
- [x] 10. Коммит — тесты, код и перенос вместе.

### Задача 2: Проверка README ищет образцы на уровень выше docs/
- Изменить: `tools/validation/check_readmes.py:79` — каталог образцов
- Изменить: `tests/test_check_readmes.py` — README в `docs/`, ссылки от него

- [x] 1. Падающий тест: `tests/test_check_readmes.py`.

  Строки 9 и 13 — было:
  ```python
  README = FOLDER / "README.md"
  ```
  ```python
  EXAMPLES = "\n## Примеры\n\n- [Счётчик](samples/count.json)\n"
  ```
  стало:
  ```python
  README = FOLDER / "docs" / "README.md"
  ```
  ```python
  EXAMPLES = "\n## Примеры\n\n- [Счётчик](../samples/count.json)\n"
  ```
  `test_sample_not_in_examples`, `test_links`, `test_link_with_encoded_path`, `test_broken_link` — стало:
  ```python
  @pytest.mark.parametrize("text", [INTRO + WHEN, f"{INTRO}{WHEN}\n[Счётчик](../samples/count.json)\n"])
  def test_sample_not_in_examples(text: str) -> None:
      assert report(text, "count") == [f"{README}: в разделе «Примеры» нет ссылки на samples/count.json {WHERE}"]


  def test_links() -> None:
      text = "[a](../../../../docs/a.md#раздел) [b](#поведение) [c](https://example.com) [d](../../badge)"

      assert report(f"{INTRO}{WHEN}\n{text}\n") == []


  def test_link_with_encoded_path() -> None:
      assert report(f"{INTRO}{WHEN}\n[a](<../../../../docs/Общий файл.md>)\n") == []


  @pytest.mark.parametrize("target", ["../samples/lost.json", "../../../../../a.md"])
  def test_broken_link(target: str) -> None:
      assert report(f"{INTRO}{WHEN}\n![a]({target})\n") == [f"{README}: ссылка на несуществующий файл {target} {WHERE}"]
  ```
- [x] 2. Запустить `pytest tests/test_check_readmes.py --no-cov` — падает только `test_sample_not_in_examples`: `assert [] == ['contracts/components/badge/docs/README.md: в разделе «Примеры» нет ссылки на samples/count.json …']` — образцы ищутся в `docs/samples`.
- [x] 3. Минимальный код: `tools/validation/check_readmes.py:79` — было:
  ```python
      for sample in sorted(file for file in repo.files if file.parent == path.parent / "samples"):
  ```
  стало:
  ```python
      for sample in sorted(file for file in repo.files if file.parent == path.parent.parent / "samples"):
  ```
- [x] 4. Запустить `pytest tests/test_check_readmes.py --no-cov` — `N passed`.
- [x] 5. Запустить `ruff format`, затем `ruff format --check`, `ruff check`, `pytest`, `python3 tools/validate.py` — `N files already formatted`, `All checks passed!`, `N passed`, `Ошибок нет`.
- [x] 6. Коммит — тест и код вместе.

### Приёмка
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `ruff format --check` — `N files already formatted`
- [x] Запустить `python3 tools/validate.py | grep -qx 'Ошибок нет'` — код выхода 0
- [x] Запустить `test -z "$(git grep -nE '(components|core|foundation)/[a-zA-Z]+/README\.md' -- tools contracts tests ':!tests/test_collect.py')"` — код выхода 0: в коде и контрактах старых путей нет; `tests/test_collect.py` правит задача 3 в PR 2
- [x] Что даёт этот PR — проверено: README всех 20 сущностей в `docs/`, `validate.py` его принимает, образцы и ссылки README проверяются от нового места
- [x] Крайние случаи обработаны: `README.md` в корне сущности — посторонний файл (`test_foreign_item_of_entity[README.md]`), образец без ссылки в «Примерах» находится от `docs/README.md` (`test_sample_not_in_examples`)

## PR 2: Бандл и генератор читают README из docs/
**Объём:** `tools/bundling/collect.py`, `tests/test_collect.py`, `ContractReader.kt`, `ContractReaderSpecData.kt`; ≈ 4 файла

### Задача 3: Тексты бандла берутся из docs/README.md
- Изменить: `tools/bundling/collect.py:6-18,158-163` — владелец README
- Изменить: `tests/test_collect.py:246-255` — README в `docs/`

- [x] 1. Падающий тест: `tests/test_collect.py`, `test_texts_by_readme_section` — стало:
  ```python
  def test_texts_by_readme_section() -> None:
      readmes = {
          Path("README.md"): "## Запуск\n",
          Path("contracts/components/badge/docs/README.md"): (
              "# Badge\n\n## Назначение\n\nМетка.\n\n### Вид\n\n## Варианты\n"
          ),
          Path("contracts/components/text/docs/README.md"): "# Text\n",
      }

      assert bundle(readmes=readmes)["texts"] == {
          BADGE: {"Назначение": "Метка.\n\n### Вид", "Варианты": ""},
          TEXT: {},
      }
  ```
- [x] 2. Запустить `pytest tests/test_collect.py --no-cov` — падает: `assert {} == {'components/badge/Badge': {...}, 'components/text/Text': {}}` — README в `docs/` не находит владельца.
- [x] 3. Минимальный код: `tools/bundling/collect.py` — в импорт из `registry.contracts` после `DEMOS,` добавить строку `    DOCS,`; `_texts` — стало:
  ```python
  def _texts(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, text in sorted(repo.readmes.items()):
          owner = repo.registry.by_entity.get(ROOT / path.parent.parent)
          if path.parent.name == DOCS and owner is not None:
              result[owner.id] = _sections(text)
      return result
  ```
- [x] 4. Запустить `pytest tests/test_collect.py --no-cov` — `N passed`.
- [x] 5. Запустить `ruff format`, затем `ruff format --check`, `ruff check`, `pytest`, `python3 tools/validate.py` — `N files already formatted`, `All checks passed!`, `N passed`, `Ошибок нет`.
- [x] 6. Коммит — тест и код вместе.

### Задача 4: Генератор Kotlin читает «Поведение» из docs/README.md
- Изменить: `kotlin/generator/src/main/kotlin/io/github/nakulov/uidesign/generator/reading/ContractReader.kt:9,72` — путь README
- Изменить: `kotlin/generator/src/test/kotlin/io/github/nakulov/uidesign/generator/reading/ContractReaderSpecData.kt:32` — README в `docs/`

- [x] 1. Падающий тест: `ContractReaderSpecData.kt:32` — было:
  ```kotlin
          TextFile(path = "foundation/spacing/README.md", text = FULL_README),
  ```
  стало:
  ```kotlin
          TextFile(path = "foundation/spacing/docs/README.md", text = FULL_README),
  ```
- [x] 2. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractReaderSpec*'` — падает случай «файлы: контракт, определение, служебные файлы и образцы»: у `foundation/spacing/Spacing` ожидалось `behavior=<текст «Поведение»>`, а пришло `behavior=null`.
- [x] 3. Минимальный код: `ContractReader.kt` — после строки 9 `private const val DEFINITIONS = "definitions"` добавить:
  ```kotlin
  private const val DOCS = "docs"
  ```
  строка 72 — было:
  ```kotlin
              behavior = textsByPath["${parts[0]}/${parts[1]}/${GeneratorFiles.README}"]
  ```
  стало:
  ```kotlin
              behavior = textsByPath["${parts[0]}/${parts[1]}/$DOCS/${GeneratorFiles.README}"]
  ```
- [x] 4. Запустить `kotlin/gradlew -p kotlin :generator:test --tests '*ContractReaderSpec*'` — `BUILD SUCCESSFUL`.
- [x] 5. Запустить `kotlin/gradlew -p kotlin updateKotlinAbi` — `BUILD SUCCESSFUL`, `git status --short kotlin` показывает только файлы этой задачи.
- [x] 6. Запустить `kotlin/gradlew -p kotlin :generator:check` и `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`.
- [x] 7. Коммит — тест и код вместе.

### Приёмка
- [x] Запустить `pytest` — `N passed`, порог покрытия пройден
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `ruff format --check` — `N files already formatted`
- [x] Запустить `python3 tools/validate.py | grep -qx 'Ошибок нет'` — код выхода 0
- [x] Запустить `python3 tools/bundle.py | grep -q 'texts: 20,'` — код выхода 0: тексты всех 20 README в бандле
- [x] Запустить `kotlin/gradlew -p kotlin build` — `BUILD SUCCESSFUL`
- [x] Запустить `grep -rl 'behavior = ' kotlin/models/build/generated --include=*.kt | grep -c . | grep -qx 14` — код выхода 0: «Поведение» в 14 моделях, как до переноса
- [x] Что даёт этот PR — проверено: бандл и генератор находят README в `docs/`
- [x] Крайние случаи обработаны: корневой `README.md` репозитория в тексты не попадает (`test_texts_by_readme_section`)

## PR 3: Правило раскладки записано и ссылки ведут на новое место
**Объём:** `docs/project/contracts/layout.md`, `files.md`, `contracts/README.md`, `docs/project/README.md`, `format.md`, `figma/mapping.md`, `figma/presets.md`, `figma/render.md`, `padding.ts`, `sides.ts`, `token.ts`; ≈ 11 файлов

### Задача 5: Правила CTR-LAYOUT и раскладка в files.md
- Создать: `docs/project/contracts/layout.md` — CTR-LAYOUT-1, CTR-LAYOUT-2
- Изменить: `docs/project/contracts/files.md` — дерево, п. 2, 3, 5, таблица служебных имён, ссылка `:72`, «README сущности», заготовка
- Изменить: `docs/project/contracts/README.md:10` — строка `CTR-LAYOUT`
- Изменить: `docs/project/README.md:9` — `layout.md` в строке про `contracts/`

Тест: не применим — правка без логики (тексты правил); проверки языка не применимы.

- [x] 1. Создать `docs/project/contracts/layout.md`:
  ````markdown
  # Раскладка каталога сущности — CTR-LAYOUT

  Формат правил — [README.md](README.md#формат-правила). Дополняет COM-PKG банка [engineering-standards](https://github.com/Nakulov/engineering-standards) (`docs/code-style/common/packages.md`): что лежит в корне каталога сущности `contracts/<слой>/<сущность>/` и где её документация. Список служебных имён — [Структура каталогов](files.md#структура-каталогов), п. 5.

  ```text
  contracts/components/text/
    Text.json          главный контракт
    definitions/
      TextSpan.json
    docs/
      README.md
    samples/
      label.json
  ```

  ### CTR-LAYOUT-1. В корне каталога сущности — главный контракт, документация и образцы — в своих каталогах
  Почему: правило `COM-PKG-2` — в корне только точка входа. Корень читают первым, и по нему видно, что это за сущность, без деталей её документации.
  Проверка: `validate.py` — посторонний файл сущности; ревью
  - Главный контракт — `<Сущность>.json`, имя совпадает с именем каталога в `PascalCase` ([Структура каталогов](files.md#структура-каталогов), п. 2).
  - Других контрактов в корне нет: вспомогательные определения — в `definitions/` (там же, п. 3).

  ```text
  // Запрещено — README и вспомогательный контракт в корне
  text/
    Text.json
    TextSpan.json
    README.md

  // Разрешено
  text/
    Text.json
    definitions/
      TextSpan.json
    docs/
      README.md
  ```

  ### CTR-LAYOUT-2. README сущности — `docs/README.md`, даже если в `docs/` один файл; образцы — `samples/`
  Исключение из `COM-PKG-1` (пакеты «на вырост» и пакет из одного файла), названо здесь, как STRATA-SCREEN-2 банка: каталог `docs/` заводится у каждой сущности и ради одного README.
  Почему: все сущности разложены одинаково, а второй файл документации не потребует переносить первый. Цена принята: GitHub и IDE не показывают README при открытии каталога сущности, ссылки README на образцы — `../samples/<случай>.json`.
  Проверка: `validate.py` — нет `docs/README.md`, `README.md` в корне — посторонний файл; ревью
  - Содержание README — [README сущности](files.md#readme-сущности).
  - `samples/` — когда у сущности есть образцы ([Образцы](files.md#образцы)).

  ```text
  // Запрещено — README в корне, ссылка на образец от корня
  badge/
    Badge.json
    README.md          [Счётчик](samples/count.json)

  // Разрешено
  badge/
    Badge.json
    docs/
      README.md        [Счётчик](../samples/count.json)
    samples/
      count.json
  ```
  ````
- [x] 2. `docs/project/contracts/files.md` — дерево «Структуры каталогов». Было:
  ```
        Spacing.json     — главный контракт
        README.md
        figma.json
        preview.json
        definitions/
          SpacingScale.json
          SpacingCustom.json
  ```
  стало:
  ```
        Spacing.json     — главный контракт
        figma.json
        preview.json
        definitions/
          SpacingScale.json
          SpacingCustom.json
        docs/
          README.md
  ```
  Было:
  ```
        Layout.json
        README.md
        docs.json
        definitions/
          LayoutDimension.json
          ...
        demos/
          widthSizing.json
        samples/
  ```
  стало:
  ```
        Layout.json
        docs.json
        definitions/
          LayoutDimension.json
          ...
        demos/
          widthSizing.json
        docs/
          README.md
        samples/
  ```
- [x] 3. `files.md`, пункты 2, 3, 5. П. 2 — было `совпадает с именем файла.` (конец пункта), стало:
  ```
     совпадает с именем файла. Что ещё лежит в корне каталога — [раскладка каталога сущности](layout.md).
  ```
  П. 3 — было `уникальны во всём \`contracts/\`: имя контракта — имя класса ([Типы в коде](format.md#типы-в-коде)).`, стало:
  ```
     уникальны во всём `contracts/`: имя контракта — имя класса ([Типы в коде](format.md#типы-в-коде)). Раскладка каталога — [layout.md](layout.md).
  ```
  П. 5 — было `5. Остальные имена в каталоге сущности служебные и фиксированы; любой другой файл или каталог — ошибка валидатора.`, стало:
  ```
  5. Остальные имена в каталоге сущности служебные и фиксированы ([раскладка каталога сущности](layout.md)); любой другой файл или каталог — ошибка валидатора.
  ```
  Таблица служебных имён: строку 56 удалить целиком —
  ```
     | `README.md`      | Описание сущности.                             | [README сущности](#readme-сущности).          |
  ```
  после строки `` | `demos/` `` (Демонстрации core) добавить:
  ```
     | `docs/`          | Документация сущности: `docs/README.md`.       | [README сущности](#readme-сущности), CTR-LAYOUT-2 в [layout.md](layout.md). |
  ```
- [x] 4. `files.md:72` — `../../../contracts/core/component/README.md` → `../../../contracts/core/component/docs/README.md`.
- [x] 5. `files.md`, «README сущности». Было:
  ```
  Каждый каталог сущности содержит `README.md`. Он отвечает человеку и агенту на то, чего не видно из контракта: когда
  ```
  стало:
  ```
  README сущности лежит в `docs/README.md` её каталога ([CTR-LAYOUT-2](layout.md)). Он отвечает человеку и агенту на то, чего не видно из контракта: когда
  ```
  В заготовке было `- [<Что показывает>](samples/<случай>.json) — <на что смотреть>.`, стало `- [<Что показывает>](../samples/<случай>.json) — <на что смотреть>.`
- [x] 6. `docs/project/contracts/README.md` — после строки `` | `CTR-FILE` | [files.md](files.md) | ссылки на типы, статусы выпуска, README сущности | `` добавить:
  ```
  | `CTR-LAYOUT` | [layout.md](layout.md) | раскладка каталога сущности: корень, документация |
  ```
- [x] 7. `docs/project/README.md:9` — `[files.md](contracts/files.md), ` → `[files.md](contracts/files.md), [layout.md](contracts/layout.md), `.
- [x] 8. Запустить `python3 tools/validate.py` — `Ошибок нет`.
- [x] 9. Коммит.

### Задача 6: Ссылки на README сущностей в правилах и плагине
- Изменить: `docs/project/contracts/format.md:399`, `docs/project/figma/mapping.md:13`, `docs/project/figma/presets.md:68,70`, `docs/project/figma/render.md:230,249,292,335,342,351` — ссылки
- Изменить: `figma-plugin/src/render/core/padding.ts:2`, `figma-plugin/src/render/core/sides.ts:1`, `figma-plugin/src/render/foundation/token.ts:6,9` — комментарии

Тест: не применим — правка ссылок и комментариев без логики; проверка — поиск старого пути (шаг 3).

- [x] 1. Edit с `replace_all` в каждом файле:
  - `format.md`, `mapping.md`, `presets.md`: `contracts/core/component/README.md` → `contracts/core/component/docs/README.md`;
  - `render.md`: `contracts/components/pressable/README.md` → `contracts/components/pressable/docs/README.md`, `contracts/components/textField/README.md` → `contracts/components/textField/docs/README.md`, `contracts/components/scrollList/README.md` → `contracts/components/scrollList/docs/README.md`;
  - `padding.ts`, `sides.ts`: `contracts/core/padding/README.md` → `contracts/core/padding/docs/README.md`;
  - `token.ts:9`: `contracts/foundation/elevation/README.md` → `contracts/foundation/elevation/docs/README.md`;
  - `token.ts:6` — путь удлиняет строку до 125 символов (TS-FMT-1: не больше 120), поэтому JSDoc — многострочный. Было:
    ```ts
    /** Цвет: роль или пара цветов режимов `custom` (contracts/foundation/colorRole/README.md, «Светлый и тёмный режим»). */
    ```
    стало:
    ```ts
    /**
     * Цвет: роль или пара цветов режимов `custom`
     * (contracts/foundation/colorRole/docs/README.md, «Светлый и тёмный режим»).
     */
    ```
- [x] 2. Запустить `npm --prefix figma-plugin run format` — файлы плагина не меняются, кроме трёх правленых.
- [x] 3. Запустить `git grep -nE "[/(](components|core|foundation)/[a-zA-Z]+/README\.md" -- ":!plans"` — вывода нет.
- [x] 4. Запустить `npm --prefix figma-plugin run typecheck`, `npm --prefix figma-plugin test`, `npm --prefix figma-plugin run format:check`, `npm --prefix figma-plugin run lint`, `npm --prefix figma-plugin run build` — код выхода 0.
- [x] 5. Коммит.

### Приёмка
- [x] Запустить `test -z "$(git grep -nE '[/(](components|core|foundation)/[a-zA-Z]+/README\.md' -- ':!plans')"` — код выхода 0: старых путей нет
- [x] Запустить `python3 tools/validate.py | grep -qx 'Ошибок нет'` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin test` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run format:check` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run lint` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Что даёт этот PR — проверено: `layout.md` с CTR-LAYOUT-1 и -2, ссылки из `files.md`, `contracts/README.md`, `docs/project/README.md`
- [x] Крайние случаи обработаны: ссылки с якорями (`#поведение`, `#поле-id`, `#сетка`) сохранили якорь
- [x] Последний блок: критерии цели из «Обзора» — по пунктам
- [x] Документация: `docs/project/contracts/layout.md`, `files.md`, `contracts/README.md`, `docs/project/README.md` — обновлены задачей 5

## Открыто
- нет

## После завершения
- Ручная проверка: на GitHub открыть `contracts/components/text/docs/README.md` — ссылки раздела «Примеры» открывают образцы `contracts/components/text/samples/*.json`; из `docs/project/figma/render.md` ссылка на `ScrollList` ведёт к разделу «Поведение» его README.
