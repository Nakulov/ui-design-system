# Скрипты `tools/` разложены по зонам

**Цель:** в корне `tools/` лежат только запускаемые команды, общий код — в папках по зонам.
**Архитектура:** общий код переезжает в `registry/` (чтение контрактов) и `generation/` (производные файлы), сборка набора выносится из `bundle.py` в `bundling/`. Зависимости — только вниз: команды → `bundling/` → `validation/` → `generation/` → `registry/`. Набор собирается из прочитанного `Repo`, а не с диска.
**Стек:** Python 3.11, ruff 0.17.6, pytest с pytest-cov.

---

## Ограничения
- Не трогать: `figma-plugin/` — дубль `FRAMES` в Python и TypeScript остаётся в #334.
- Не менять: формат набора и `bundleFormat` в `spec-versions.json` — плагин читает только свою версию.
- `contracts.py` переносится целиком, не делится.
- Без `__init__.py` (PY-LINT-3) и без файлов-заглушек на старых путях.
- `fail_under` в `.coveragerc` не снижается (PY-TEST-2).
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: раскладка `tools/` по зонам `registry/`, `generation/`, `bundling/`; `validation/` остаётся на месте.
- Какую проблему решает, что даёт: по папке видно, что запускать, а что только импортируется; сборка набора покрыта тестами.
- Как встраивается: команды запускаются теми же строками, CI не меняется.
- Критерии цели:
  - в корне `tools/` только команды `sync.py`, `presets.py`, `validate.py`, `validate_model.py`, `bundle.py` и `requirements.txt`;
  - все команды запускаются как раньше; `sync.py` и `presets.py` не дают изменений в данных;
  - набор старым и новым кодом из одного содержимого совпадает, кроме `source`;
  - `ruff format --check`, `ruff check`, `pytest`, `validate.py`, `bundle.py` проходят;
  - в `bundle.py` и `bundling/` нет непокрытых строк;
  - правило раскладки описано в `docs/project/architecture/README.md`.

## Контекст
- Задействованные файлы:
  - `tools/contracts.py`, `tools/samples.py`, `tools/idea.py` — общий код, сам не запускается
  - `tools/presets.py` — команда и генератор вместе; генератор импортирует `tools/validation/check_presets.py:7`
  - `tools/bundle.py` — сборка набора, читает диск по константам от `ROOT`, тестов нет
  - `tools/validation/repo.py:12` — `Repo`, прочитанный репозиторий
  - `tools/validation/load.py:26` — `load(root)`, единственное чтение диска в валидаторе
- Паттерны: типы и докстринги — как в `tools/validation/`; тест собирает маленький `Repo` — `tests/test_check_values.py:57`; команда с кодом выхода — `tests/test_validate.py:35`.
- Зависимости: блокер #331 влит (`3514a67`). `tools/` в путь импорта добавляют запуск скрипта и `tests/conftest.py:10`.
- Код плана проверен на временной копии от `3514a67`: 218 тестов, покрытие 91,30 %, наборы совпали.

## Структура файлов
Карта пакетов `tools/`:
- `registry` — чтение контрактов
- `generation` — содержимое производных файлов: образцов, пресетов, сопоставления схем в IDE
- `validation` — проверка репозитория (без изменений в составе)
- `bundling` — сборка набора данных плагина
- корень — команды
- Источник структуры: груминг #336; в документации проекта (`docs/project/architecture/README.md`) раскладка появится в этом плане, зоны — по `COM-PKG`

PR 1:
- Перенести: `tools/samples.py` → `tools/generation/samples.py`, `tools/idea.py` → `tools/generation/idea.py` — без правок
- Создать: `tools/generation/presets.py` — генератор описаний пресетов; вход: `generate() -> dict[Path, str]`
- Изменить: `tools/presets.py` — только запись описаний на диск
- Изменить: `tools/sync.py:11`, `tools/validation/load.py:10`, `check_documentation.py:9`, `check_layout.py:11`, `check_presets.py:7,80`, `check_samples.py:7` — импорты, текст ошибки
- Изменить: `tests/test_load.py:4`, `tests/test_check_layout.py:5`, `tests/test_check_presets.py:5,233` — импорты, текст ошибки
- Изменить: `docs/project/architecture/README.md:35`, `docs/project/README.md:15`, `docs/project/figma/presets.md:87`

PR 2:
- Перенести: `tools/contracts.py` → `tools/registry/contracts.py` — `ROOT` от нового места
- Изменить: импорт `contracts` в 5 командах, 10 файлах `tools/validation/`, 3 файлах `tools/generation/`, 8 тестах
- Изменить: README `container`, `pressable`, `scrollList` — где лежит `FRAMES`
- Изменить: `docs/project/architecture/README.md` — таблица «Скрипты» и правило

PR 3:
- Создать: `tools/bundling/source.py` — состояние Git для набора; вход: `source(root: Path, branch: str | None) -> dict`
- Создать: `tests/test_source.py`
- Создать: `tools/bundling/dangling.py` — ссылки в никуда; вход: `dangling(bundle: dict) -> Iterator[str]`
- Создать: `tests/test_dangling.py`
- Создать: `tools/bundling/collect.py` — набор из `Repo`; вход: `collect(repo: Repo, source: dict) -> dict`
- Создать: `tests/test_collect.py`
- Изменить: `tools/bundle.py` — аргументы, проверка, вызовы зоны, печать
- Создать: `tests/test_bundle.py`
- Изменить: `.coveragerc` — порог по новому замеру
- Изменить: `docs/project/architecture/README.md` — строка `bundling/`

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — А «в корне только команды, общий код по зонам».
- Решения:
  - Три PR вместо двух из груминга — изменено при плане: `registry/` и `generation/` вместе больше лимита в 20 файлов. `generation/` идёт первым: ему хватает 14 файлов.
  - PR 2 — ≈ 31 файл, разовое исключение из лимита, согласовано пользователем: `contracts` импортирует почти весь `tools/`, а заглушек на старых путях нет. Почти во всех файлах меняется одна строка импорта.
  - `tools/presets.py` и `tools/generation/presets.py` — одно имя в разных папках: команда и её генератор.
  - `collect` и `dangling` — чистые функции: тестам не нужен диск.
  - Проверка — по-прежнему отдельный процесс `validate.py`; после неё `bundle.py` читает репозиторий через `load`.
  - `load` вернул ошибки после успешной проверки (файл изменился между ними) — печатаем их, выход 1.
  - Если не установлен `jsonschema`, `bundle.py` теперь завершается трассировкой `ModuleNotFoundError` с именем пакета: раньше печаталось только «Набор не собран». Код выхода тот же — 1.
- Как вписывается в систему: CI, команды и плагин не меняются.
- Обратная совместимость: не нужна — модули `tools/` импортируют только скрипты и тесты репозитория.
- Отклонено:
  - команды в `tools/commands/` — меняются все команды в CI и документации, зоны остаются смешанными;
  - перенести функции `bundle.py` как есть — они читают диск по константам от `ROOT` и тестируются только на настоящем репозитории;
  - временная заглушка `tools/contracts.py` ради лимита PR — лишний код и лишний PR.

## Технические детали
- `ROOT` в `registry/contracts.py` — `Path(__file__).resolve().parents[2]`: файл стал на папку глубже.
- Пути в `Repo` — от корня репозитория, `scope`, `ref_id` и `element_id` ждут путь от `ROOT`: в `collect` путь приводится `ROOT / path`.
- Порядок ключей набора сохраняют `sorted(...)` по пути и по идентификатору контракта.
- Поток обработки: `bundle.py` → `validate()` → `load(ROOT)` → `source(ROOT, branch)` → `collect` → `dangling` → запись.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: генерация производных файлов отделена от команд
  - [x] Задача 1: `samples.py` и `idea.py` — в `generation/`
  - [x] Задача 2: генератор пресетов отделён от команды
  - [x] Задача 3: документация `generation/`
  - [x] Приёмка
- PR 2: чтение контрактов отделено от команд
  - [x] Задача 4: `contracts.py` — в `registry/`
  - [x] Задача 5: правило раскладки и место `FRAMES` в документации
  - [x] Приёмка
- PR 3: сборка набора вынесена в `bundling/` и покрыта тестами
  - [x] Задача 6: источник набора
  - [ ] Задача 7: ссылки в никуда
  - [ ] Задача 8: набор из `Repo`
  - [ ] Задача 9: `bundle.py` вызывает `bundling/`
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- набор, который CI опубликовал на GitHub Pages, открывается в плагине

## PR 1: генерация производных файлов отделена от команд
**Объём:** `tools/generation/`, её импортёры, тесты, документация — ≈ 14 файлов (переносы `samples.py` и `idea.py` без правок не считаются)

### Задача 1: `samples.py` и `idea.py` — в `generation/`
- Перенести: `tools/samples.py` → `tools/generation/samples.py`, `tools/idea.py` → `tools/generation/idea.py`
- Изменить: `tools/presets.py:13`, `tools/sync.py:11-13`, `tools/validation/load.py:10-12`, `tools/validation/check_documentation.py:9`, `tools/validation/check_layout.py:11-12`, `tools/validation/check_presets.py:9`, `tools/validation/check_samples.py:7`
- Изменить: `tests/test_load.py:4`, `tests/test_check_layout.py:5-6`, `tests/test_check_presets.py:7`

Новых тестов нет: поведение прежнее, его проверяют существующие тесты.

- [x] 1. Собрать исходный набор: `python3 tools/bundle.py --out build/before.json` — `Набор собран: build/before.json (…)`
- [x] 2. Поправить импорты в тестах:
  `tests/test_load.py` — `from samples import dumps` →
  ```python
  from generation.samples import dumps
  ```
  `tests/test_check_layout.py` — `import idea` и `from contracts import …` →
  ```python
  from contracts import ROOT, Contract, Registry
  from generation import idea
  ```
  `tests/test_check_presets.py` — `from samples import dumps` →
  ```python
  from generation.samples import dumps
  ```
- [x] 3. Создать папку `mkdir -p tools/generation`, затем `git mv tools/samples.py tools/idea.py tools/generation/`
- [x] 4. Поправить импорты в коде:
  `tools/presets.py` — `from samples import dumps` → `from generation.samples import dumps`
  `tools/sync.py`:
  ```python
  from contracts import CONTRACTS, ROOT, load_registry
  from generation import idea
  from generation.samples import dumps, generate, render, required_samples
  ```
  `tools/validation/load.py`:
  ```python
  from contracts import CHECKLIST_FILE, ROOT, Contract, Registry, is_contract, is_element, is_preset, is_skipped
  from generation import idea
  from generation.samples import dumps
  ```
  `tools/validation/check_layout.py`:
  ```python
  from contracts import DEFINITIONS, DEMOS, LOWER_CAMEL, ROOT, SERVICE_DIRS, SERVICE_FILES, pascal
  from generation import idea
  ```
  `tools/validation/check_documentation.py` — `from samples import required_samples` → `from generation.samples import required_samples`
  `tools/validation/check_presets.py` — `from samples import dumps, generate` → `from generation.samples import dumps, generate`
  `tools/validation/check_samples.py` — `from samples import dumps, generate, render, required_samples` → `from generation.samples import dumps, generate, render, required_samples`
- [x] 5. Запустить `pytest` — `187 passed`, порог пройден
- [x] 6. Запустить `python3 tools/validate.py` — `Ошибок нет`; `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`
- [x] 7. Коммит

### Задача 2: генератор пресетов отделён от команды
- Создать: `tools/generation/presets.py` — генератор описаний пресетов
- Изменить: `tools/presets.py` — запись описаний
- Изменить: `tools/validation/check_presets.py:7,80-81` — импорт и текст ошибки
- Изменить: `tests/test_check_presets.py:5,233` — импорт и текст ошибки

- [x] 1. Падающий тест: ошибка называет файл, который править, и команду. В `tests/test_check_presets.py`, `test_generated_presets`, первая проверка текста:
  ```python
      assert problems[0].message.startswith(
          "описание не совпадает с генератором: правь tools/generation/presets.py и запусти python3 tools/presets.py "
      )
  ```
- [x] 2. Запустить `pytest tests/test_check_presets.py --no-cov` — падает `test_generated_presets` на `assert` с `startswith`: в сообщении «описание не совпадает с выводом tools/presets.py»
- [x] 3. Текст в `tools/validation/check_presets.py`, `check_preset_files`:
  ```python
              yield stale(
                  path,
                  dumps(repo.json[path]),
                  expected,
                  "описание не совпадает с генератором: правь tools/generation/presets.py "
                  "и запусти python3 tools/presets.py (docs/project/figma/presets.md, «Описание пресета»)",
              )
  ```
- [x] 4. `git mv tools/presets.py tools/generation/presets.py`. В `tools/generation/presets.py`:
  - всё до `AVATAR = …` (первая строка `#!`, докстринг, импорты) заменить на:
    ```python
    """Генератор описаний пресетов figma/presets/<Имя>.json (docs/project/figma/presets.md, «Описание пресета»).

    Генератор держит оси, таблицы и исключения, а описание — явный список вариантов
    (docs/project/figma/presets.md, «Правила пресета»). Файлы записывает tools/presets.py.
    tools/validate.py сравнивает файлы с выводом generate(): ручная правка описания не сотрётся молча.
    """

    from contracts import PRESETS
    from generation.samples import dumps
    ```
  - таблицы, сборщики, `GENERATORS` и `generate()` — без изменений;
  - `main()` и блок `if __name__ == "__main__":` — удалить.
- [x] 5. Создать `tools/presets.py`:
  ```python
  #!/usr/bin/env python3
  """Запись описаний пресетов figma/presets/<Имя>.json (docs/project/figma/presets.md, «Описание пресета»).

  Запуск: python3 tools/presets.py
  Описания строит генератор tools/generation/presets.py.
  """  # noqa: EXE001 запускается как python3 tools/presets.py

  import sys

  from contracts import PRESETS
  from generation.presets import generate


  def main() -> int:
      """Записывает описания, которые отличаются от вывода генератора.

      Returns:
          Код выхода: всегда 0.
      """
      PRESETS.mkdir(parents=True, exist_ok=True)
      for path, text in generate().items():
          if not path.exists() or path.read_text() != text:
              path.write_text(text)
              print(f"Записано: {path.relative_to(PRESETS.parent.parent)}")
      return 0


  if __name__ == "__main__":
      sys.exit(main())
  ```
- [x] 6. Поправить импорты.
  `tools/validation/check_presets.py`:
  ```python
  from contracts import COMPONENT, CONTAINER, FRAMES, PRESETS, PRESSABLE, ROOT, Contract, Registry
  from generation import presets as preset_generator
  from generation.samples import dumps, generate
  ```
  `tests/test_check_presets.py`:
  ```python
  from contracts import ROOT, Contract, Registry
  from generation import presets
  from generation.samples import dumps
  ```
- [x] 7. Запустить `pytest` — `187 passed`, порог пройден
- [x] 8. Запустить `python3 tools/validate.py` — `Ошибок нет`; `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`
- [x] 9. Собрать набор `python3 tools/bundle.py --out build/after.json`, затем сравнить без `source` — код выхода 0:
  ```sh
  python3 -c "import json, sys; a, b = (json.load(open(p, encoding='utf-8')) for p in sys.argv[1:]); a.pop('source'); b.pop('source'); sys.exit(json.dumps(a) != json.dumps(b))" build/before.json build/after.json
  ```
- [x] 10. Коммит — тест и код вместе

### Задача 3: документация `generation/`
- Изменить: `docs/project/architecture/README.md:32,35`
- Изменить: `docs/project/README.md:15`
- Изменить: `docs/project/figma/presets.md:87-88`

Тест и проверки языка не применимы: только Markdown.

- [x] 1. В таблице «Скрипты» `docs/project/architecture/README.md` строку `tools/contracts.py`, `tools/samples.py`, `tools/idea.py` заменить двумя:
  ```markdown
  | `tools/generation/` | содержимое производных файлов: образцов, описаний пресетов, сопоставления схем в IDE; сам код не запускается, на диск пишут команды |
  | `tools/contracts.py` | общий код скриптов, сам не запускается |
  ```
  Строку `tools/presets.py`:
  ```markdown
  | `tools/presets.py` | записывает описания пресетов, которые строит `tools/generation/presets.py` |
  ```
- [x] 2. В `docs/project/README.md` «меняешь скрипт `tools/*.py`» → «меняешь код в `tools/`»; остальные ячейки строки прежние
- [x] 3. В `docs/project/figma/presets.md` начало пункта «Генератор» (до «Валидатор сравнивает»):
  ```markdown
  6. **Генератор.** Большое описание можно выдавать генератором `tools/generation/presets.py`: он держит оси, таблицы и
     исключения, а описание — явный список вариантов ([Правила пресета](#правила-пресета), «Описание — явный список вариантов»).
     Файлы записывает `python3 tools/presets.py`.
  ```
- [x] 4. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит

### Приёмка
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `187 passed`, порог пройден
- [x] Запустить `python3 tools/sync.py` — ничего не печатает, код выхода 0
- [x] Запустить `python3 tools/presets.py` — ничего не печатает, код выхода 0
- [x] Запустить `test -z "$(git status --porcelain -- contracts figma .idea)"` — код выхода 0: ни изменённых, ни новых файлов
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `python3 tools/bundle.py` — `Набор собран: build/bundle.json (…)`
- [x] Что даёт этот PR — проверено: `samples.py` и `idea.py` нет в корне `tools/`, в `tools/presets.py` только запись

## PR 2: чтение контрактов отделено от команд
**Объём:** `tools/registry/contracts.py` и все его импортёры — ≈ 31 файл; разовое исключение из лимита согласовано: почти везде одна строка импорта

### Задача 4: `contracts.py` — в `registry/`
- Перенести: `tools/contracts.py` → `tools/registry/contracts.py`, изменить `:14`
- Изменить: импорт в `tools/` (18 файлов) и `tests/` (8 файлов)

Новых тестов нет: поведение прежнее. Неверный `ROOT` ловят `validate.py` и сравнение наборов.

- [x] 1. Собрать исходный набор: `python3 tools/bundle.py --out build/before.json` — `Набор собран: build/before.json (…)`
- [x] 2. Поправить импорт в тестах. В `test_check_contracts.py`, `test_check_documentation.py`, `test_check_figma.py`, `test_check_releases.py`, `test_check_samples.py`, `test_check_values.py` строка `from contracts import ROOT, Contract, Registry` →
  ```python
  from registry.contracts import ROOT, Contract, Registry
  ```
  `test_check_layout.py`:
  ```python
  from generation import idea
  from registry.contracts import ROOT, Contract, Registry
  ```
  `test_check_presets.py`:
  ```python
  from generation import presets
  from generation.samples import dumps
  from registry.contracts import ROOT, Contract, Registry
  ```
- [x] 3. Создать папку `mkdir -p tools/registry`, затем `git mv tools/contracts.py tools/registry/contracts.py`; в нём:
  ```python
  ROOT = Path(__file__).resolve().parents[2]
  ```
- [x] 4. Заменить `from contracts import` на `from registry.contracts import`, имена после `import` — прежние. Место строки не меняется в файлах:
  - `tools/bundle.py:17`, `tools/validate.py:18`, `tools/validate_model.py:14`
  - `tools/generation/idea.py:9`, `tools/generation/samples.py:13`
  - `tools/validation/check_contracts.py:7`, `check_figma.py:7`, `check_releases.py:7`, `check_values.py:8`, `repo.py:6`

  После импортов `generation` строка встаёт в файлах:

  `tools/presets.py`:
  ```python
  from generation.presets import generate
  from registry.contracts import PRESETS
  ```
  `tools/sync.py`:
  ```python
  from generation import idea
  from generation.samples import dumps, generate, render, required_samples
  from registry.contracts import CONTRACTS, ROOT, load_registry
  ```
  `tools/generation/presets.py`:
  ```python
  from generation.samples import dumps
  from registry.contracts import PRESETS
  ```
  `tools/validation/check_documentation.py`:
  ```python
  from generation.samples import required_samples
  from registry.contracts import COMPONENT, DEFAULT_THEME, DEMOS, LOWER_CAMEL, PREVIEW, Contract, fill
  ```
  `tools/validation/check_layout.py`:
  ```python
  from generation import idea
  from registry.contracts import DEFINITIONS, DEMOS, LOWER_CAMEL, ROOT, SERVICE_DIRS, SERVICE_FILES, pascal
  ```
  `tools/validation/check_presets.py`:
  ```python
  from generation import presets as preset_generator
  from generation.samples import dumps, generate
  from registry.contracts import COMPONENT, CONTAINER, FRAMES, PRESETS, PRESSABLE, ROOT, Contract, Registry
  ```
  `tools/validation/check_samples.py`:
  ```python
  from generation.samples import dumps, generate, render, required_samples
  from registry.contracts import COMPONENT, LOWER_CAMEL, ROOT, SCREENS, Contract, Registry, has_default
  ```
  `tools/validation/load.py`:
  ```python
  from generation import idea
  from generation.samples import dumps
  from registry.contracts import CHECKLIST_FILE, ROOT, Contract, Registry, is_contract, is_element, is_preset, is_skipped
  ```
- [x] 5. Запустить `pytest` — `187 passed`, порог пройден
- [x] 6. Запустить `python3 tools/validate.py` — `Ошибок нет`; `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; ошибка `I001` — порядок импортов не как в шаге 4
- [x] 7. Собрать набор `python3 tools/bundle.py --out build/after.json`, затем сравнить без `source` — код выхода 0:
  ```sh
  python3 -c "import json, sys; a, b = (json.load(open(p, encoding='utf-8')) for p in sys.argv[1:]); a.pop('source'); b.pop('source'); sys.exit(json.dumps(a) != json.dumps(b))" build/before.json build/after.json
  ```
- [x] 8. Коммит

### Задача 5: правило раскладки и место `FRAMES` в документации
- Изменить: `contracts/components/container/README.md:752`, `contracts/components/pressable/README.md:749`, `contracts/components/scrollList/README.md:5720`
- Изменить: `docs/project/architecture/README.md` — «Скрипты» и «Правила»

Тест и проверки языка не применимы: только Markdown. Тексты README попадают в набор, поэтому эта задача — после сравнения наборов.

- [x] 1. В трёх README, в пункте «Фрейм без `figma.json`», «в `FRAMES` файлов `tools/validate.py`» → «в `FRAMES` файлов `tools/registry/contracts.py`»; остальной текст пункта прежний
- [x] 2. В таблице «Скрипты» `docs/project/architecture/README.md` строку `tools/contracts.py` заменить:
  ```markdown
  | `tools/registry/` | чтение контрактов: разрешение ссылок, варианты, запись значений; сам код не запускается |
  ```
- [x] 3. В «Правила» того же файла добавить последним пунктом:
  ```markdown
  - В корне `tools/` — только команды: файл в корне запускается, файл в папке только импортируется. Из корня импортируют только тесты. Папка — одна зона ответственности, без `__init__.py`. Зависимости — только вниз: команды → `validation/` → `generation/` → `registry/`.
  ```
- [x] 4. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит

### Приёмка
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `187 passed`, порог пройден
- [x] Запустить `python3 tools/sync.py` — ничего не печатает, код выхода 0
- [x] Запустить `python3 tools/presets.py` — ничего не печатает, код выхода 0
- [x] Запустить `test -z "$(git status --porcelain -- contracts figma .idea)"` — код выхода 0: ни изменённых, ни новых файлов
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `python3 tools/validate_model.py contracts/components/badge/samples/min.json` — `Ошибок нет`
- [x] Запустить `python3 tools/bundle.py` — `Набор собран: build/bundle.json (…)`
- [x] Что даёт этот PR — проверено: в корне `tools/` только команды и `requirements.txt`

## PR 3: сборка набора вынесена в `bundling/` и покрыта тестами
**Объём:** `tools/bundling/`, `tools/bundle.py`, тесты, порог покрытия, документация — ≈ 10 файлов

### Задача 6: источник набора
- Создать: `tools/bundling/source.py` — состояние Git для набора
- Создать: `tests/test_source.py` — чистый репозиторий, изменения, отсоединённый `HEAD`, без репозитория, без git

- [x] 1. Тест `tests/test_source.py`:
  ```python
  import os
  import subprocess
  from pathlib import Path

  import pytest

  from bundling.source import source

  COMMITTED_AT = "2026-12-20T12:00:00+03:00"


  def git(root: Path, *args: str) -> str:
      identity = {f"GIT_{role}_{key}": "test" for role in ("AUTHOR", "COMMITTER") for key in ("NAME", "EMAIL")}
      env = os.environ | identity | {"GIT_CONFIG_GLOBAL": os.devnull, "GIT_COMMITTER_DATE": COMMITTED_AT}
      result = subprocess.run(["git", *args], cwd=root, env=env, capture_output=True, text=True, check=True)
      return result.stdout.strip()


  @pytest.fixture
  def repository(tmp_path: Path) -> Path:
      git(tmp_path, "init", "--initial-branch", "task")
      git(tmp_path, "commit", "--allow-empty", "--message", "Начало")
      return tmp_path


  def test_clean_repository(repository: Path) -> None:
      assert source(repository, None) == {
          "commit": git(repository, "rev-parse", "HEAD"),
          "committedAt": COMMITTED_AT,
          "branch": "task",
          "dirty": False,
      }


  def test_uncommitted_changes(repository: Path) -> None:
      (repository / "new.txt").touch()

      assert source(repository, None)["dirty"] is True


  @pytest.mark.parametrize("branch", [None, "dev"])
  def test_detached_head(repository: Path, branch: str | None) -> None:
      git(repository, "checkout", "--detach")

      assert source(repository, branch)["branch"] == branch


  def test_folder_without_repository(tmp_path: Path) -> None:
      assert source(tmp_path, "dev") == {"commit": None, "committedAt": None, "branch": None, "dirty": False}


  def test_git_not_installed(repository: Path, tmp_path: Path, monkeypatch: pytest.MonkeyPatch) -> None:
      monkeypatch.setenv("PATH", str(tmp_path))

      assert source(repository, None)["commit"] is None
  ```
- [x] 2. Минимальный код `tools/bundling/source.py`:
  ```python
  """Источник набора из Git (docs/project/architecture/bundle.md, «Источник»)."""

  import subprocess
  from pathlib import Path


  def source(root: Path, branch: str | None) -> dict[str, str | bool | None]:
      """Описывает состояние репозитория, из которого собран набор.

      Args:
          root: Корень репозитория.
          branch: Ветка источника; None — определяется по `HEAD`.

      Returns:
          Поле `source` набора; вне репозитория Git коммит и ветка — None.
      """
      commit = _git(root, "rev-parse", "HEAD")
      if commit is None:
          return {"commit": None, "committedAt": None, "branch": None, "dirty": False}
      if branch is None:
          current = _git(root, "rev-parse", "--abbrev-ref", "HEAD")
          branch = None if current == "HEAD" else current
      return {
          "commit": commit,
          "committedAt": _git(root, "show", "-s", "--format=%cI", "HEAD"),
          "branch": branch,
          "dirty": bool(_git(root, "status", "--porcelain")),
      }


  def _git(root: Path, *args: str) -> str | None:
      """Выполняет команду git в папке; None — нет git или команда завершилась ошибкой."""
      try:
          result = subprocess.run(["git", *args], cwd=root, capture_output=True, text=True, check=False)
      except FileNotFoundError:
          return None
      return result.stdout.strip() if result.returncode == 0 else None
  ```
- [x] 3. Запустить `pytest tests/test_source.py --no-cov` — `6 passed`
- [x] 4. Запустить `python3 tools/validate.py` — `Ошибок нет`; `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; `pytest` — все тесты зелёные, порог пройден
- [x] 5. Коммит — тест и код вместе

### Задача 7: ссылки в никуда
- Создать: `tools/bundling/dangling.py` — сообщения о ссылках набора без цели
- Создать: `tests/test_dangling.py` — каждое сообщение и набор без ошибок

Сообщения и их порядок — как у `dangling` в `tools/bundle.py:199`; функция разделена, чтобы не нести `noqa` о сложности.

- [ ] 1. Тест `tests/test_dangling.py`:
  ```python
  import pytest

  from bundling.dangling import dangling
  from validation.repo import Json

  SIZE = "foundation/size/Size"
  PALETTE = "themes/default/Palette"
  BADGE = "components/badge/Badge"


  def values(item: Json, kind: Json = "integer") -> dict[str, Json]:
      return {"valueType": kind, "modes": [{"name": "light", "values": {"m": item}}]}


  def manifest(**example: str) -> dict[str, Json]:
      return {BADGE: {"sections": [{"id": "overview"}, {"id": "usage", "examples": [example]}]}}


  def report(**changes: Json) -> list[str]:
      bundle = {
          "contracts": {SIZE: {}, PALETTE: {}, BADGE: {"properties": [{"name": "size", "$ref": SIZE}]}},
          "values": {SIZE: values({"alias": f"{PALETTE}#m"}), PALETTE: values(1)},
          "figma": {BADGE: {}},
          "manifests": manifest(demo="demo") | manifest(sample=f"{BADGE}#min"),
          "documentation": {"demo": {}},
          "samples": {f"{BADGE}#min": {}},
      }
      return list(dangling(bundle | changes))


  def test_every_reference_found() -> None:
      assert report() == []
      assert report(manifests=manifest(demo="demo")) == []


  @pytest.mark.parametrize(
      ("changes", "message"),
      [
          ({"figma": {"lost": {}}}, "figma: lost — нет контракта"),
          ({"manifests": manifest(demo="lost")}, f"manifests: {BADGE} — демонстрация «lost» не найдена"),
          ({"manifests": manifest(sample="lost")}, f"manifests: {BADGE} — образец «lost» не найден"),
          ({"values": {"lost": values(1)}}, "values: lost — нет контракта"),
          ({"values": {SIZE: values(1, {"$ref": "lost"})}}, f"{SIZE}: $ref «lost» не найден"),
          (
              {"values": {SIZE: values({"alias": "lost#m"})}},
              f"{SIZE}, режим «light», «m»: алиас «lost#m» не найден",
          ),
          (
              {"values": {SIZE: values({"alias": f"{PALETTE}#xl"}), PALETTE: values(1)}},
              f"{SIZE}, режим «light», «m»: алиас «{PALETTE}#xl» не найден",
          ),
      ],
  )
  def test_missing_target(changes: dict[str, Json], message: str) -> None:
      assert report(**changes) == [message]


  def test_missing_contracts() -> None:
      badge = {"extends": "base", "properties": [{"$ref": "lost"}]}

      assert report(contracts={SIZE: {}, PALETTE: {}, BADGE: badge}) == [
          f"{BADGE}: extends «base» не найден",
          f"{BADGE}: $ref «lost» не найден",
      ]
  ```
- [ ] 2. Минимальный код `tools/bundling/dangling.py`:
  ```python
  """Ссылки набора на отсутствующие сущности (docs/project/architecture/bundle.md, «Сборка»)."""

  from collections.abc import Collection, Iterator

  from validation.repo import Json


  def dangling(bundle: dict[str, Json]) -> Iterator[str]:
      """Находит ссылки, которые никуда не ведут.

      Args:
          bundle: Набор из `collect`.

      Yields:
          По сообщению на ссылку.
      """
      contracts = bundle["contracts"]
      for key, contract in contracts.items():
          yield from _missing_refs(contract, key, contracts)
      for key in bundle["figma"]:
          if key not in contracts:
              yield f"figma: {key} — нет контракта"
      for key, manifest in bundle["manifests"].items():
          yield from _missing_examples(key, manifest, bundle)
      for key, data in bundle["values"].items():
          if key not in contracts:
              yield f"values: {key} — нет контракта"
          yield from _missing_refs(data["valueType"], key, contracts)
          yield from _missing_aliases(key, data, bundle["values"])


  def _missing_refs(node: Json, at: str, contracts: Collection[str]) -> Iterator[str]:
      if isinstance(node, list):
          for item in node:
              yield from _missing_refs(item, at, contracts)
      elif isinstance(node, dict):
          for key, item in node.items():
              if key in ("$ref", "extends") and isinstance(item, str) and item not in contracts:
                  yield f"{at}: {key} «{item}» не найден"
              else:
                  yield from _missing_refs(item, at, contracts)


  def _missing_examples(key: str, manifest: dict[str, Json], bundle: dict[str, Json]) -> Iterator[str]:
      for example in (example for section in manifest["sections"] for example in section.get("examples", [])):
          if "demo" in example and example["demo"] not in bundle["documentation"]:
              yield f"manifests: {key} — демонстрация «{example['demo']}» не найдена"
          if "sample" in example and example["sample"] not in bundle["samples"]:
              yield f"manifests: {key} — образец «{example['sample']}» не найден"


  def _missing_aliases(key: str, data: dict[str, Json], values: dict[str, Json]) -> Iterator[str]:
      for mode in data["modes"]:
          for name, item in mode["values"].items():
              if not isinstance(item, dict) or "alias" not in item:
                  continue
              target, variant = item["alias"].split("#", 1)
              if all(variant not in m["values"] for m in values.get(target, {}).get("modes", [])):
                  yield f"{key}, режим «{mode['name']}», «{name}»: алиас «{item['alias']}» не найден"
  ```
- [ ] 3. Запустить `pytest tests/test_dangling.py --no-cov` — `9 passed`
- [ ] 4. Запустить `python3 tools/validate.py` — `Ошибок нет`; `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; `pytest` — все тесты зелёные, порог пройден
- [ ] 5. Коммит — тест и код вместе

### Задача 8: набор из `Repo`
- Создать: `tools/bundling/collect.py` — разделы набора из прочитанного репозитория
- Создать: `tests/test_collect.py` — каждый раздел на маленьком `Repo`

- [ ] 1. Тест `tests/test_collect.py`:
  ```python
  from pathlib import Path

  from bundling.collect import collect
  from registry.contracts import ICON, ROOT, Contract, Registry
  from validation.repo import Json, Repo

  BADGE = "components/badge/Badge"
  TEXT = "components/text/Text"
  ICON_VALUES = {
      "$ref": ICON,
      "valueType": {"$ref": "IconValue"},
      "modes": [{"name": "light", "values": {"check": {"source": "icons/check.svg", "mirrored": False}}}],
  }


  def contract(path: str, **data: Json) -> Contract:
      return Contract(ROOT / path, {"name": Path(path).stem, "type": "object"} | data)


  REGISTRY = Registry(
      [
          contract("contracts/components/text/Text.json"),
          contract(
              "contracts/components/badge/Badge.json",
              extends="core/component/Component",
              properties=[{"name": "content", "$ref": "BadgeContent"}],
          ),
      ]
  )


  def bundle(files: dict[str, Json] | None = None, **content: object) -> dict[str, Json]:
      json = {"spec-versions.json": {"bundleFormat": "1"}} | (files or {})
      repo = {
          "json": {Path(path): data for path, data in json.items()},
          "registry": REGISTRY,
          "values": {Path("themes/default/Icon.values.json"): ICON_VALUES},
          "svg": {Path("themes/default/icons/check.svg"): "<svg/>"},
      }
      return collect(Repo(**(repo | content)), {"commit": "abc"})


  def test_sections_copied_as_is() -> None:
      result = bundle(checklist={"items": []})

      assert result["specVersions"] == {"bundleFormat": "1"}
      assert result["source"] == {"commit": "abc"}
      assert result["theme"] == "default"
      assert result["checklist"] == {"items": []}


  def test_contracts_sorted_with_resolved_refs() -> None:
      contracts = bundle()["contracts"]

      assert list(contracts) == [BADGE, TEXT]
      assert contracts[BADGE] == {
          "name": "Badge",
          "type": "object",
          "extends": "core/component/Component",
          "properties": [{"name": "content", "$ref": "components/badge/BadgeContent"}],
      }


  def test_values_of_default_theme() -> None:
      size = {
          "$ref": "foundation/size/Size",
          "valueType": "integer",
          "modes": [{"name": "light", "values": {"m": 24, "l": {"$ref": "themes/default/Scale", "value": "x2"}}}],
      }
      files = {
          Path("themes/default/Icon.values.json"): ICON_VALUES,
          Path("themes/default/Size.values.json"): size,
          Path("themes/dark/Size.values.json"): size | {"modes": []},
      }

      assert bundle(values=files)["values"] == {
          ICON: {
              "valueType": {"$ref": "themes/default/IconValue"},
              "modes": [
                  {
                      "name": "light",
                      "values": {"check": {"source": "themes/default/icons/check.svg", "mirrored": False}},
                  }
              ],
          },
          "foundation/size/Size": {
              "valueType": "integer",
              "modes": [{"name": "light", "values": {"m": 24, "l": {"alias": "themes/default/Scale#x2"}}}],
          },
      }


  def test_icons_with_drawings() -> None:
      assert bundle()["icons"] == {f"{ICON}#check": {"svg": "<svg/>", "mirrored": False}}


  def test_figma_without_own_ref() -> None:
      files = {Path("contracts/components/badge/figma.json"): {"$ref": "Badge", "parts": [{"$ref": "BadgeContent"}]}}

      assert bundle(figma=files)["figma"] == {BADGE: {"parts": [{"$ref": "components/badge/BadgeContent"}]}}


  def test_samples_of_known_entities() -> None:
      files = {
          "contracts/components/badge/samples/min.json": {"Badge": {}},
          "contracts/components/badge/demos/min.json": {"Badge": {"id": "demo"}},
          "contracts/components/lost/samples/min.json": {"Lost": {}},
      }

      assert bundle(files)["samples"] == {f"{BADGE}#min": {"Badge": {}}}


  def test_screens_by_file_name() -> None:
      assert bundle({"screens/messages.json": {"Container": {}}})["screens"] == {"messages": {"Container": {}}}


  def test_presets_and_elements_by_path() -> None:
      result = bundle(
          presets={Path("figma/presets/Button.json"): {"name": "Button"}},
          elements={
              Path("contracts/core/layout/demos/width.json"): {"holes": {}},
              Path("figma/documentation/elements/heading.json"): {"model": {}},
          },
      )

      assert result["presets"] == {"figma/presets/Button": {"name": "Button"}}
      assert result["documentation"] == {
          "core/layout/demos/width": {"holes": {}},
          "figma/documentation/elements/heading": {"model": {}},
      }


  def test_texts_by_readme_section() -> None:
      readmes = {
          Path("README.md"): "## Запуск\n",
          Path("contracts/components/badge/README.md"): "# Badge\n\n## Назначение\n\nМетка.\n\n### Вид\n\n## Варианты\n",
          Path("contracts/components/text/README.md"): "# Text\n",
      }

      assert bundle(readmes=readmes)["texts"] == {
          BADGE: {"Назначение": "Метка.\n\n### Вид", "Варианты": ""},
          TEXT: {},
      }


  def test_manifest_examples_by_id() -> None:
      examples = [{"demo": "sizes", "title": "Размеры"}, {"sample": "min"}, {"sample": "Text#label"}]
      sections = [{"id": "overview"}, {"id": "usage", "examples": examples}]
      files = {Path("contracts/components/badge/docs.json"): {"$ref": "Badge", "sections": sections}}

      assert bundle(manifests=files)["manifests"] == {
          BADGE: {
              "sections": [
                  {"id": "overview"},
                  {
                      "id": "usage",
                      "examples": [
                          {"demo": "components/badge/demos/sizes", "title": "Размеры"},
                          {"sample": f"{BADGE}#min"},
                          {"sample": f"{TEXT}#label"},
                      ],
                  },
              ]
          }
      }
  ```
- [ ] 2. Минимальный код `tools/bundling/collect.py`:
  ```python
  """Набор данных плагина из прочитанного репозитория (docs/project/architecture/bundle.md)."""

  import re
  from pathlib import Path

  from registry.contracts import DEFAULT_THEME, DEMOS, ICON, ROOT, SCREENS, Contract, Registry, element_id, ref_id
  from validation.repo import Json, Repo

  SPEC_VERSIONS = Path("spec-versions.json")
  SCREENS_DIR = SCREENS.relative_to(ROOT)
  SECTION = re.compile(r"^## (.+)$", re.MULTILINE)


  def collect(repo: Repo, source: dict[str, Json]) -> dict[str, Json]:
      """Собирает набор.

      Args:
          repo: Содержимое проверенного репозитория.
          source: Состояние репозитория для поля `source`.

      Returns:
          Набор; ссылки в нём — идентификаторы контрактов.
      """
      values = _values(repo)
      return {
          "specVersions": repo.json[SPEC_VERSIONS],
          "source": source,
          "theme": DEFAULT_THEME.name,
          "contracts": {c.id: _rewrite_refs(c.data, c.path) for c in sorted(repo.registry, key=lambda c: c.id)},
          "values": values,
          "figma": _figma(repo),
          "samples": _samples(repo),
          "screens": {path.stem: data for path, data in sorted(repo.json.items()) if path.parent == SCREENS_DIR},
          "presets": {path.with_suffix("").as_posix(): data for path, data in sorted(repo.presets.items())},
          "icons": _icons(repo, values),
          "texts": _texts(repo),
          "documentation": {element_id(ROOT / path): data for path, data in sorted(repo.elements.items())},
          "manifests": _manifests(repo),
          "checklist": repo.checklist,
      }


  def _rewrite_refs(node: Json, file: Path) -> Json:
      """Копирует узел: $ref и extends — идентификаторы целевых контрактов (bundle.md, «Контракты»)."""
      if isinstance(node, list):
          return [_rewrite_refs(item, file) for item in node]
      if not isinstance(node, dict):
          return node
      result = {}
      for key, item in node.items():
          is_ref = key in ("$ref", "extends") and isinstance(item, str)
          result[key] = ref_id(file, item) if is_ref else _rewrite_refs(item, file)
      return result


  def _values(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, data in sorted(repo.values.items()):
          if path.parent != DEFAULT_THEME:
              continue
          file = ROOT / path
          result[ref_id(file, data["$ref"])] = {
              "valueType": _rewrite_refs(data["valueType"], file),
              "modes": [
                  {"name": mode["name"], "values": {name: _value(item, file) for name, item in mode["values"].items()}}
                  for mode in data["modes"]
              ],
          }
      return result


  def _value(node: Json, file: Path) -> Json:
      """Величина: алиас — ссылкой, пути ресурсов — от корня репозитория (bundle.md, «Значения»)."""
      if not isinstance(node, dict):
          return node
      if "$ref" in node and "value" in node:
          return {"alias": f"{ref_id(file, node['$ref'])}#{node['value']}"}
      folder = file.parent.relative_to(ROOT)
      return {key: (folder / item).as_posix() if key == "source" else item for key, item in node.items()}


  def _figma(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, data in sorted(repo.figma.items()):
          file = ROOT / path
          content = {key: item for key, item in data.items() if key != "$ref"}
          result[ref_id(file, data["$ref"])] = _rewrite_refs(content, file)
      return result


  def _samples(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, data in sorted(repo.json.items()):
          owner = repo.registry.by_entity.get(ROOT / path.parent.parent)
          if path.parent.name == "samples" and owner is not None:
              result[f"{owner.id}#{path.stem}"] = data
      return result


  def _icons(repo: Repo, values: dict[str, Json]) -> dict[str, Json]:
      first_mode = values[ICON]["modes"][0]["values"]
      return {
          f"{ICON}#{name}": {"svg": repo.svg[Path(item["source"])], "mirrored": item["mirrored"]}
          for name, item in first_mode.items()
      }


  def _texts(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, text in sorted(repo.readmes.items()):
          owner = repo.registry.by_entity.get(ROOT / path.parent)
          if owner is not None:
              result[owner.id] = _sections(text)
      return result


  def _sections(text: str) -> dict[str, str]:
      """Разделы второго уровня: заголовок → текст в исходном Markdown без заголовка (bundle.md, «Тексты»)."""
      parts = [part.strip() for part in SECTION.split(text)[1:]]  # заголовок, текст, заголовок, текст…
      return dict(zip(parts[::2], parts[1::2], strict=True))


  def _manifests(repo: Repo) -> dict[str, Json]:
      result = {}
      for path, data in sorted(repo.manifests.items()):
          owner = repo.registry.by_id[ref_id(ROOT / path, data["$ref"])]
          result[owner.id] = {"sections": [_section(repo.registry, owner, section) for section in data["sections"]]}
      return result


  def _section(registry: Registry, owner: Contract, section: dict[str, Json]) -> dict[str, Json]:
      if "examples" not in section:
          return section
      return {**section, "examples": [_example(registry, owner, example) for example in section["examples"]]}


  def _example(registry: Registry, owner: Contract, example: dict[str, Json]) -> dict[str, Json]:
      """Пример: demo — идентификатор демонстрации, sample — ключ образца (bundle.md, «Манифесты документации»)."""
      if "demo" in example:
          return {**example, "demo": element_id(owner.entity / DEMOS / f"{example['demo']}.json")}
      contract, _, name = example["sample"].rpartition("#")
      if contract:
          owner = next(c for c in registry if c.kind == "public" and c.layer == "components" and c.name == contract)
      return {**example, "sample": f"{owner.id}#{name}"}
  ```
- [ ] 3. Запустить `pytest tests/test_collect.py --no-cov` — `10 passed`
- [ ] 4. Запустить `python3 tools/validate.py` — `Ошибок нет`; `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; `pytest` — все тесты зелёные, порог пройден
- [ ] 5. Коммит — тест и код вместе

### Задача 9: `bundle.py` вызывает `bundling/`
- Изменить: `tools/bundle.py` — целиком: аргументы, проверка, вызовы зоны, печать
- Создать: `tests/test_bundle.py` — успешная запись и три отказа
- Изменить: `.coveragerc` — `fail_under`
- Изменить: `docs/project/architecture/README.md` — «Скрипты» и «Правила»

- [ ] 1. До правок собрать исходный набор: `python3 tools/bundle.py --out build/before.json` — `Набор собран: build/before.json (…)`
- [ ] 2. Тест `tests/test_bundle.py`:
  ```python
  import json
  import subprocess
  import sys
  from pathlib import Path

  import pytest

  import bundle
  from validation.problem import Problem
  from validation.repo import Repo

  EMPTY = {
      key: {}
      for key in (
          "contracts",
          "values",
          "figma",
          "samples",
          "screens",
          "presets",
          "icons",
          "texts",
          "documentation",
          "manifests",
      )
  }


  @pytest.fixture
  def bundle_root(tmp_path: Path, monkeypatch: pytest.MonkeyPatch) -> Path:
      """Корень пустого репозитория, который проходит проверку."""
      checked = subprocess.CompletedProcess([], 0, stdout="Ошибок нет\n")
      monkeypatch.setattr(sys, "argv", ["bundle.py"])
      monkeypatch.setattr(bundle, "ROOT", tmp_path)
      monkeypatch.setattr(bundle, "validate", lambda: checked)
      monkeypatch.setattr(bundle, "load", lambda _root: (Repo(), []))
      monkeypatch.setattr(bundle, "source", lambda _root, branch: {"branch": branch})
      monkeypatch.setattr(bundle, "collect", lambda _repo, source: EMPTY | {"source": source})
      return tmp_path


  def test_bundle_written(bundle_root: Path, monkeypatch: pytest.MonkeyPatch, capsys: pytest.CaptureFixture[str]) -> None:
      monkeypatch.setattr(sys, "argv", ["bundle.py", "--branch", "dev"])

      assert bundle.main() == 0

      text = (bundle_root / "build/bundle.json").read_text(encoding="utf-8")
      assert text == json.dumps(EMPTY | {"source": {"branch": "dev"}}, ensure_ascii=False, indent=2) + "\n"
      assert capsys.readouterr().out == (
          "Набор собран: build/bundle.json (contracts: 0, values: 0, figma: 0, samples: 0, screens: 0, presets: 0, "
          "icons: 0, texts: 0, documentation: 0, manifests: 0)\n"
      )


  def test_bundle_written_outside_repository(
      bundle_root: Path, monkeypatch: pytest.MonkeyPatch, capsys: pytest.CaptureFixture[str]
  ) -> None:
      out = bundle_root.parent / f"{bundle_root.name}-out" / "bundle.json"
      monkeypatch.setattr(sys, "argv", ["bundle.py", "--out", str(out)])

      assert bundle.main() == 0
      assert out.is_file()
      assert capsys.readouterr().out.startswith(f"Набор собран: {out} (")


  @pytest.mark.parametrize(
      ("failed", "output"),
      [
          (
              {"validate": subprocess.CompletedProcess([], 1, stdout="a.json: нет поля\nОшибок: 1\n")},
              "a.json: нет поля\nОшибок: 1\nНабор не собран: репозиторий не проходит проверку\n",
          ),
          (
              {"load": (Repo(), [Problem(Path("a.json"), "некорректный JSON")])},
              "a.json: некорректный JSON\nНабор не собран: репозиторий не проходит проверку\n",
          ),
          (
              {"dangling": ["figma: lost — нет контракта"]},
              "figma: lost — нет контракта\nНабор не собран: ссылки не разрешились\n",
          ),
      ],
  )
  def test_bundle_refused(
      failed: dict[str, object],
      output: str,
      bundle_root: Path,
      monkeypatch: pytest.MonkeyPatch,
      capsys: pytest.CaptureFixture[str],
  ) -> None:
      for name, result in failed.items():
          monkeypatch.setattr(bundle, name, lambda *_args, result=result: result)

      assert bundle.main() == 1
      assert capsys.readouterr().out == output
      assert not (bundle_root / "build").exists()


  def test_validate_runs_script(monkeypatch: pytest.MonkeyPatch) -> None:
      commands = []
      monkeypatch.setattr(subprocess, "run", lambda command, **_options: commands.append(command))

      bundle.validate()

      assert commands == [[sys.executable, str(bundle.ROOT / "tools/validate.py")]]
  ```
- [ ] 3. Минимальный код — `tools/bundle.py` целиком:
  ```python
  #!/usr/bin/env python3
  """Сборка набора данных плагина Figma (docs/project/architecture/bundle.md).

  Запуск: python3 tools/bundle.py [--out <файл>] [--branch <ветка>]
  Сначала выполняются проверки tools/validate.py; при ошибках набор не собирается.
  По умолчанию набор записывается в build/bundle.json. --branch задаёт ветку источника при detached HEAD (CI).
  Выход 1 при ошибках.
  """  # noqa: EXE001

  import argparse
  import json
  import subprocess
  import sys
  from pathlib import Path

  from bundling.collect import collect
  from bundling.dangling import dangling
  from bundling.source import source
  from registry.contracts import ROOT
  from validation.load import load

  COUNTED = (
      "contracts",
      "values",
      "figma",
      "samples",
      "screens",
      "presets",
      "icons",
      "texts",
      "documentation",
      "manifests",
  )
  NOT_VALID = "Набор не собран: репозиторий не проходит проверку"


  def validate() -> subprocess.CompletedProcess[str]:
      """Запускает tools/validate.py отдельным процессом.

      Returns:
          Код выхода и отчёт проверки.
      """
      command = [sys.executable, str(ROOT / "tools" / "validate.py")]
      return subprocess.run(command, capture_output=True, text=True, check=False)


  def main() -> int:
      """Собирает набор и записывает его в файл.

      Returns:
          Код выхода: 1, если набор не собран.
      """
      parser = argparse.ArgumentParser(description=(__doc__ or "").splitlines()[0])
      parser.add_argument("--out", type=Path, default=ROOT / "build" / "bundle.json", help="файл набора")
      parser.add_argument("--branch", help="ветка источника, если HEAD отсоединён (CI)")
      args = parser.parse_args()

      check = validate()
      if check.returncode != 0:
          print(check.stdout, end="")
          print(NOT_VALID)
          return 1
      repo, problems = load(ROOT)
      if problems:
          print(*problems, NOT_VALID, sep="\n")
          return 1
      bundle = collect(repo, source(ROOT, args.branch))
      lost = list(dangling(bundle))
      if lost:
          print(*lost, "Набор не собран: ссылки не разрешились", sep="\n")
          return 1

      args.out.parent.mkdir(parents=True, exist_ok=True)
      args.out.write_text(json.dumps(bundle, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
      shown = args.out.relative_to(ROOT) if args.out.is_relative_to(ROOT) else args.out
      print(f"Набор собран: {shown} ({', '.join(f'{key}: {len(bundle[key])}' for key in COUNTED)})")
      return 0


  if __name__ == "__main__":
      sys.exit(main())
  ```
- [ ] 4. Запустить `pytest` — `218 passed`, у `tools/bundle.py` и `tools/bundling/` колонка `Missing` пустая, покрытие ≈ 91,3 %
- [ ] 5. В `.coveragerc` `fail_under = 82` → `fail_under = 91` — замер шага 4 с округлением вниз; замер другой — его целая часть, но не ниже 82
- [ ] 6. Собрать набор `python3 tools/bundle.py --out build/after.json`, затем сравнить без `source` — код выхода 0:
  ```sh
  python3 -c "import json, sys; a, b = (json.load(open(p, encoding='utf-8')) for p in sys.argv[1:]); a.pop('source'); b.pop('source'); sys.exit(json.dumps(a) != json.dumps(b))" build/before.json build/after.json
  ```
- [ ] 7. В `docs/project/architecture/README.md` после строки `tools/bundle.py` таблицы «Скрипты» добавить:
  ```markdown
  | `tools/bundling/` | сборка набора из прочитанного репозитория: разделы, источник из Git, проверка ссылок; сам код не запускается |
  ```
  В «Правилах»: «сначала [bundle.md](bundle.md) и `tools/bundle.py`, затем плагин» → «сначала [bundle.md](bundle.md) и `tools/bundling/`, затем плагин»; «команды → `validation/` → `generation/` → `registry/`» → «команды → `bundling/` → `validation/` → `generation/` → `registry/`»
- [ ] 8. Запустить `python3 tools/validate.py` — `Ошибок нет`; `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `218 passed`, порог 91 пройден
- [ ] 9. Коммит — тест и код вместе

### Приёмка
- [ ] Запустить `ruff format --check` — `files already formatted`
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `pytest` — `218 passed`, порог пройден
- [ ] Запустить `python3 tools/sync.py` — ничего не печатает, код выхода 0
- [ ] Запустить `python3 tools/presets.py` — ничего не печатает, код выхода 0
- [ ] Запустить `test -z "$(git status --porcelain -- contracts figma .idea)"` — код выхода 0: ни изменённых, ни новых файлов
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `python3 tools/validate_model.py contracts/components/badge/samples/min.json` — `Ошибок нет`
- [ ] Запустить `python3 tools/bundle.py` — `Набор собран: build/bundle.json (…)`
- [ ] Что даёт этот PR — проверено: `tools/bundle.py` не читает файлы репозитория сам, результат сравнения наборов — в теле PR
- [ ] Крайние случаи обработаны: нет git, отсоединённый `HEAD`, ошибки `load` после успешной проверки
- [ ] Критерии цели из «Обзора» — по пунктам

## Открыто
- нет

## После завершения
- Ручная проверка: после слияния в `dev` открыть плагин, «Загрузить с GitHub» — набор загружается без ошибок, в сводке коммит слияния.
