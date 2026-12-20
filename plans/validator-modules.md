# Валидатор разделён на модули и покрыт тестами

**Цель:** разделить `tools/validate.py` на модули `tools/validation/` и покрыть тестом каждое сообщение об ошибке.
**Архитектура:** конвейер «загрузка → проверки → отчёт». Диск читает только `load(root)`, проверка — функция `check_*(repo) -> Iterator[Problem]` без печати и общего состояния, `validate.py` запускает проверки из `CHECKS` и печатает ошибки.
**Стек:** Python 3.11+, `jsonschema` 4.23.0, `markdown-it-py` 4.4.0, `pytest` 9.2.0, `pytest-cov` 7.1.0, `ruff` 0.17.6.

---

## Ограничения
- Команда `python3 tools/validate.py` и её код выхода не меняются — её запускают CI и `tools/bundle.py:245`. Тексты сообщений могут отличаться, каждое отличие называется в PR.
- Не трогать: `pytest.ini`, `ruff-standard.toml` — копии стандарта.
- Не трогать: `figma-plugin/` — отдельная задача #332.
- Без `__init__.py` в `tools/` — PY-LINT-3.

## Обзор
- Что реализуется: пакет `tools/validation/` с восемью модулями проверок, тесты `tests/`, `pytest` в CI, три новые схемы JSON.
- Какую проблему решает, что даёт: сломанную проверку сейчас никто не заметит — CI запускает валидатор только на исправном репозитории. Две проверки падают вместо сообщения об ошибке.
- Как встраивается: `validate.py` остаётся точкой входа. До PR 7 он запускает новые проверки из `CHECKS` и ещё не перенесённые старые, отчёт общий.
- Критерии цели:
  - каждая проверка — `check_*(repo)` с тестом на каждое сообщение;
  - битый `figma/releaseChecklist.json` и переопределение строкой в `figma.json` дают строку отчёта, а не падение;
  - глобального `errors` нет.

## Контекст
- Задействованные файлы:
  - `tools/validate.py` — 1639 строк, все проверки; падения — строки 312 и 1289
  - `tools/contracts.py` — реестр контрактов, пути от `ROOT`; `id_path` читает диск
  - `tools/samples.py` — генерация образцов; `render` читает диск
  - `tools/sync.py`, `tools/idea.py` — порождённые файлы
- Паттерны: соседний код `tools/` — не образец (решение груминга), пишем по банку: докстринги Google, типы у всех функций, `noqa` только с кодом.
- Зависимости: номера старых строк — по коммиту `f0af3be`.

## Структура файлов
Карта пакетов `tools/validation/`:
- `tools/validation/` — проверки репозитория и их общий код
- Источник структуры: груминг #331, «Раскладка»; в `docs/project/architecture/README.md` описание добавляет PR 1

Отвечает за отчёт:
- Изменить: `tools/validate.py` — новые проверки в `CHECKS`, старые удалены (PR 1, 2, 3, 4, 5, 6, 7)
- Создать: `tests/test_validate.py` — PR 1: каждая проверка есть в `CHECKS`; PR 7: отчёт и код выхода (PR 1, 7)

Отвечает за чтение репозитория:
- Создать: `tools/validation/repo.py` — содержимое репозитория для проверок (PR 1, 2, 3, 4, 6, 7)
- Создать: `tools/validation/load.py` — чтение диска и структура по схемам (PR 1, 2, 3, 4, 6, 7)
- Создать: `tests/test_load.py` — чтение, раскладка, структура (PR 1, 3, 6, 7)
- Создать: `tests/conftest.py` — путь к `tools/` и фикстура `root` (PR 1)

Отвечает за запись об ошибке и общий код проверок:
- Создать: `tools/validation/problem.py` — Ошибка проверки репозитория (PR 1)
- Создать: `tests/test_problem.py` — поведение модуля (PR 1)
- Создать: `tools/validation/repeats.py` — Повторы: одинаковые имена и циклы ссылок (PR 2)
- Создать: `tests/test_repeats.py` — поведение модуля (PR 2)
- Создать: `tools/validation/stale.py` — Расхождение производного файла с ожидаемым текстом (PR 2)
- Создать: `tests/test_stale.py` — поведение модуля (PR 2)

Отвечает за статусы и чеклист:
- Создать: `tools/validation/check_releases.py` — Проверки готовности к релизу: статусы платформ в контрактах, пункты чеклиста (PR 1)
- Создать: `tests/test_check_releases.py` — каждое сообщение модуля (PR 1)

Отвечает за пресеты:
- Создать: `tools/validation/check_presets.py` — Проверки описаний пресетов (docs/project/figma/presets.md) (PR 2)
- Создать: `tests/test_check_presets.py` — каждое сообщение модуля (PR 2)

Отвечает за контракты:
- Создать: `tools/validation/check_contracts.py` — Проверки контрактов: ссылки, типы свойств, варианты, компоненты (docs/project/contracts/format.md) (PR 3)
- Создать: `tests/test_check_contracts.py` — каждое сообщение модуля (PR 3)

Отвечает за значения:
- Создать: `tools/validation/check_values.py` — Проверки файлов значений и тем (docs/project/contracts/values.md) (PR 3)
- Создать: `tests/test_check_values.py` — каждое сообщение модуля (PR 3)

Отвечает за раскладку и README:
- Создать: `tools/validation/check_layout.py` — Проверки раскладки: каталоги contracts/ и themes/, README сущностей, схемы в IDE (PR 4)
- Создать: `tests/test_check_layout.py` — каждое сообщение модуля (PR 4)

Отвечает за образцы и экраны:
- Создать: `tools/validation/check_samples.py` — Проверки образцов, их показа в README и демо-экранов (docs/project/contracts/files.md, «Образцы») (PR 5)
- Создать: `tests/test_check_samples.py` — каждое сообщение модуля (PR 5)
- Изменить: `tools/samples.py` — `render` от текста (PR 5)
- Изменить: `tools/sync.py` — передаёт `render` тексты (PR 5)

Отвечает за отображение в Figma:
- Создать: `tools/validation/check_figma.py` — Проверки отображения в Figma: файлы figma.json и непредставимые типы (docs/project/figma/figma-json.md) (PR 6)
- Создать: `tests/test_check_figma.py` — каждое сообщение модуля (PR 6)
- Создать: `schemas/figma.schema.json` — структура файла (PR 6)

Отвечает за документацию:
- Создать: `tools/validation/check_documentation.py` — Проверки документации Figma: шаблоны-модели и манифесты (docs/project/figma/manifest.md) (PR 7)
- Создать: `tests/test_check_documentation.py` — каждое сообщение модуля (PR 7)
- Создать: `schemas/docs.schema.json` — структура файла (PR 7)
- Создать: `schemas/element.schema.json` — структура файла (PR 7)

Отвечает за окружение:
- Изменить: `tools/contracts.py` — общий код без чтения диска (PR 2, 3)
- Изменить: `tools/idea.py` — сопоставление новых схем (PR 6, 7)
- Изменить: `.idea/jsonSchemas.xml` — порождённый: схемы в IDE (PR 6, 7)
- Изменить: `.coveragerc` — порог покрытия по замеру (PR 1, 2, 3, 4, 5, 6, 7)
- Изменить: `tools/requirements.txt` — зависимости (PR 1, 4)
- Изменить: `.github/workflows/check.yml` — шаг `pytest` (PR 1)
- Изменить: `docs/project/README.md` — команда `pytest` и раздел «Тесты Python» (PR 1)
- Изменить: `docs/project/architecture/README.md` — что где лежит (PR 1, 6, 7)

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.

## Обзор решения
- Подходы: из груминга — конвейер «загрузка → правила → отчёт».
- Решения:
  - проверка — функция от `Repo`: тест сравнивает вход и выход без моков и диска. Исключение — `check_preset_files`: она сверяет файлы с выводом генератора `tools/presets.py`, и её тесты подменяют `presets.generate` коротким выводом через `monkeypatch`;
  - битый файл остаётся в `Repo.files`, но не в содержимом: нет ложного «нет файла»;
  - забытую в `CHECKS` проверку находит `tests/test_validate.py`;
  - раскладку JSON проверяет только `load`: повторные проверки «формат не канонический» удалены.
- Уточнено при плане:
  - в `Repo` лежит только текст README, разделы разбирает `check_layout`: больше они никому не нужны;
  - добавлен `stale.py` — дифф устаревшего файла нужен пресетам, образцам и раскладке;
  - `repeats.py` появляется в PR 2, где он впервые нужен.
- Как вписывается в систему: `tools/validation/` импортирует общий код `tools/`, из него импортирует только `validate.py`.
- Обратная совместимость: команда и код выхода — нужна, их вызывают CI и `bundle.py`; тексты сообщений — не нужна, их читает человек.
- Запасной: нет — подход проверен прототипом на всех восьми зонах.
- Отклонено:
  - правило-класс, как `Rule` в detekt, — состояния и настроек у проверок нет, кода больше;
  - функция с коллектором — результат побочным эффектом;
  - `pydantic` — схемы нужны IDE, форматы описывались бы дважды;
  - `networkx` — ради 16 строк;
  - `typer`, `rich` — параметров нет, вывод простой;
  - `defusedxml` — SVG только свои;
  - `python3 -m tools.validate` — меняются импорты всех скриптов, CI и документы;
  - вынос за пределы `tools/` — общий код нужен и другим скриптам.

## Технические детали
- Структуры данных: `Problem(path, message, line=None)` печатается как `путь: сообщение` или `путь:строка: сообщение`. `Repo` — frozen dataclass, у всех полей пустые значения по умолчанию.
- Пути в `Repo` и `Problem` — от корня репозитория. `Contract.path` абсолютный, переводит `contract_path(contract)`.
- Поток: `load(ROOT)` → файлы, JSON, раскладка, структура по схемам → `CHECKS` по очереди → строки без повторов → печать и код выхода.
- Код плана собран и прогнан на копии репозитория после каждой задачи: `ruff format --check`, `ruff check`, `pytest`, `validate.py` зелёные.
- Старая и новая версии сравнивались на одинаково испорченных данных. Итоговая версия — 212 случаев: 193 совпали, 19 отличаются только так, как названо в приёмке PR 6 и 7. Версии после каждого PR — 105 случаев, необъяснённых отличий нет. Код при выполнении отличается от плана — сравнить заново.
- `fail_under` в шагах — замер кода плана с округлением вниз. Замер при выполнении другой — поставить его с округлением вниз, не ниже прежнего порога, и сообщить пользователю.
- Диффы в шагах — без номеров строк, место задаёт контекст.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: `pytest` в CI и конвейер «загрузка → проверки → отчёт» на статусах и чеклисте
  - [x] Задача 1: Тесты Python запускаются в CI
  - [x] Задача 2: Репозиторий читает только `load`
  - [x] Задача 3: Статусы и чеклист — функции от `Repo`
  - [x] Приёмка
- PR 2: пресеты проверяет отдельный модуль с тестами
  - [x] Задача 4: Повторы, циклы и дифф устаревшего файла
  - [x] Задача 5: Пресеты — функции от `Repo`
  - [x] Приёмка
- PR 3: контракты и значения проверяются отдельными модулями с тестами
  - [x] Задача 6: Контракты — функции от `Repo`
  - [x] Задача 7: Значения — функции от `Repo`
  - [x] Приёмка
- PR 4: раскладку и README проверяет отдельный модуль с тестами
  - [x] Задача 8: Раскладка и README — функции от `Repo`
  - [x] Приёмка
- PR 5: образцы и экраны проверяет отдельный модуль с тестами
  - [x] Задача 9: Образцы и экраны — функции от `Repo`
  - [x] Приёмка
- PR 6: отображение в Figma проверяется схемой и модулем с тестами
  - [x] Задача 10: Структуру `figma.json` проверяет схема
  - [x] Задача 11: Отображение в Figma — функции от `Repo`
  - [x] Приёмка
- PR 7: документация проверяется схемами и модулем с тестами, глобального `errors` нет
  - [x] Задача 12: Структуру `docs.json` и шаблонов документации проверяют схемы
  - [ ] Задача 13: Документация — функции от `Repo`, глобального `errors` нет
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- Задача #336 (раскладка `tools/` по зонам) ждёт эту: после слияния long-ветки её можно брать.

## PR 1: `pytest` в CI и конвейер «загрузка → проверки → отчёт» на статусах и чеклисте
**Объём:** `.coveragerc`, `.github/workflows/check.yml`, `docs/project/README.md`, `docs/project/architecture/README.md`, `tests/conftest.py`, `tests/test_check_releases.py`, `tests/test_load.py`, `tests/test_problem.py`, `tests/test_validate.py`, `tools/requirements.txt`, `tools/validate.py`, `tools/validation/check_releases.py`, `tools/validation/load.py`, `tools/validation/problem.py`, `tools/validation/repo.py`; 15 файлов

### Задача 1: Тесты Python запускаются в CI

Первый тест — на `Problem`: без единого теста `pytest` завершается с кодом 5. После правки `requirements.txt` запустить `python3 -m pip install -r tools/requirements.txt` — код выхода 0.

- Создать: `tools/validation/problem.py` — Ошибка проверки репозитория
- Создать: `tests/conftest.py` — путь к `tools/` и фикстура `root`
- Создать: `tests/test_problem.py` — поведение модуля
- Изменить: `tools/requirements.txt` — зависимости
- Изменить: `.github/workflows/check.yml` — шаг `pytest`
- Изменить: `docs/project/README.md` — команда `pytest` и раздел «Тесты Python»

- [x] 1. Тест

Создать `tests/conftest.py`:

````python
"""Общее для тестов: путь импорта скриптов и пустой репозиторий на диске."""

import shutil
import sys
from pathlib import Path

import pytest

PROJECT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(PROJECT / "tools"))


@pytest.fixture
def root(tmp_path: Path) -> Path:
    """Репозиторий, в котором есть только схемы."""
    shutil.copytree(PROJECT / "schemas", tmp_path / "schemas")
    return tmp_path
````

Создать `tests/test_problem.py`:

````python
from pathlib import Path

from validation.problem import Problem


def test_problem_without_line() -> None:
    assert str(Problem(Path("figma/a.json"), "нет поля")) == "figma/a.json: нет поля"


def test_problem_with_line() -> None:
    assert str(Problem(Path("figma/a.json"), "раскладка", line=3)) == "figma/a.json:3: раскладка"
````

- [x] 2. Минимальный код

Создать `tools/validation/problem.py`:

````python
"""Ошибка проверки репозитория."""

from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class Problem:
    """Ошибка в файле или каталоге репозитория.

    Attributes:
        path: Путь от корня репозитория.
        message: Что не так и где правило.
        line: Номер строки; None — ошибка относится ко всему файлу.
    """

    path: Path
    message: str
    line: int | None = None

    def __str__(self) -> str:
        """Возвращает строку отчёта: `<путь>[:<строка>]: <сообщение>`."""
        place = self.path.as_posix() if self.line is None else f"{self.path.as_posix()}:{self.line}"
        return f"{place}: {self.message}"
````

Изменить `tools/requirements.txt`:

````diff
@@
 jsonschema==4.23.0
+pytest==9.2.0
+pytest-cov==7.1.0
 ruff==0.17.6
````

Изменить `.github/workflows/check.yml`:

````diff
@@
           ruff format --check
           ruff check
+      - name: Тесты Python
+        run: pytest
       - name: Контракты и значения
         run: python3 tools/validate.py
````

Изменить `docs/project/README.md`:

````diff
@@
 | меняешь пресет в `figma/presets/` | [figma/presets.md](figma/presets.md) | `presets.py`, `validate.py` |
 | меняешь плагин в `figma-plugin/` | [architecture/figma-plugin.md](architecture/figma-plugin.md), [figma/mapping.md](figma/mapping.md), [figma/update.md](figma/update.md), [figma/render.md](figma/render.md) | `typecheck`, `build` |
-| меняешь скрипт `tools/*.py` | [architecture/README.md](architecture/README.md) | `ruff format`, `ruff check`, `validate.py` |
+| меняешь скрипт `tools/*.py` | [architecture/README.md](architecture/README.md) | `ruff format`, `ruff check`, `pytest`, `validate.py` |
 | меняешь то, что рисует плагин | [figma/check.md](figma/check.md), [figma/plugin.md](figma/plugin.md) | `bundle.py`, `build`, затем проверка в Figma |
 | заводишь задачу или новую сущность в `contracts/` | [board.md](board.md) | — |
@@
 ruff format
 ruff check
+pytest
 npm --prefix figma-plugin run typecheck
 npm --prefix figma-plugin run build
@@
 ## Тесты Python
 
-Тестов пока нет, поэтому `pytest` в `check` не запускается: без тестов он завершается с кодом 5. PR с первым тестом добавляет `pytest` в `tools/requirements.txt` и в задание `check`, а в `.coveragerc` — `fail_under` по замеру.
+Тесты лежат в `tests/test_<модуль>.py`, путь к `tools/` добавляет `tests/conftest.py`. `pytest` запускается в задании `check`. Порог покрытия — `fail_under` в `.coveragerc`: после новых тестов поднимается до замера с округлением вниз, не снижается.
+
+Новая проверка валидатора — функция `check_*(repo)` в `tools/validation/`, строка в `CHECKS` (`tools/validate.py`) и тест на каждое сообщение об ошибке. Забытую в `CHECKS` проверку находит `tests/test_validate.py`.
````

- [x] 3. Запустить `pytest tests/test_problem.py --no-cov` — `2 passed`
- [x] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит «Тесты Python запускаются в CI» — тест и код вместе

### Задача 2: Репозиторий читает только `load`

`load(root) -> tuple[Repo, list[Problem]]`: битый файл остаётся в `Repo.files`, но не в содержимом. Поля `Repo` и схемы добавляются по мере переноса проверок.

- Создать: `tools/validation/repo.py` — содержимое репозитория для проверок
- Создать: `tools/validation/load.py` — чтение диска и структура по схемам
- Создать: `tests/test_load.py` — чтение, раскладка, структура

- [x] 1. Тест

Создать `tests/test_load.py`:

````python
import json
from pathlib import Path

from samples import dumps
from validation.load import load, structure_problems

CHECKLIST = Path("figma/releaseChecklist.json")
SIZE = Path("contracts/foundation/size/Size.json")
ITEM = {"number": 1, "kind": "auto", "text": "Собрано", "appliesTo": ["core"]}
ENUM = {"name": "Size", "type": "enum", "description": "Размер", "values": [{"name": "m", "description": "Средний"}]}


def write(root: Path, path: Path, text: str) -> None:
    (root / path).parent.mkdir(parents=True, exist_ok=True)
    (root / path).write_text(text, encoding="utf-8")


def report(root: Path) -> list[str]:
    return [str(problem) for problem in load(root)[1]]


def test_valid_files_loaded(root: Path) -> None:
    write(root, CHECKLIST, dumps({"items": [ITEM]}))
    write(root, SIZE, dumps(ENUM))

    repo, problems = load(root)

    assert problems == []
    assert repo.checklist == {"items": [ITEM]}
    assert [contract.id for contract in repo.registry] == ["foundation/size/Size"]


def test_broken_json_reported_and_left_out(root: Path) -> None:
    write(root, CHECKLIST, "{")

    repo, problems = load(root)

    assert [str(problem) for problem in problems] == [
        (
            "figma/releaseChecklist.json: некорректный JSON: "
            "Expecting property name enclosed in double quotes: line 1 column 2 (char 1)"
        )
    ]
    assert CHECKLIST in repo.files
    assert CHECKLIST not in repo.json
    assert repo.checklist is None


def test_not_utf8_reported(root: Path) -> None:
    (root / "figma").mkdir()
    (root / CHECKLIST).write_bytes(b'"\xff"')

    assert report(root)[0].startswith("figma/releaseChecklist.json: некорректный JSON: 'utf-8' codec")


def test_field_not_allowed_here() -> None:
    schema = {"not": {"required": ["default"]}}

    assert [str(problem) for problem in structure_problems(SIZE, {"default": 1}, schema)] == [
        f"{SIZE}: корень: поле «default» здесь не допускается"
    ]


def test_layout_names_first_different_line(root: Path) -> None:
    write(root, CHECKLIST, json.dumps({"items": [ITEM]}, ensure_ascii=False, indent=4) + "\n")

    assert report(root) == [
        (
            "figma/releaseChecklist.json:2: раскладка не по JSON-FMT-1 — "
            'json.dumps(data, ensure_ascii=False, indent=2) + "\\n"'
        )
    ]


def test_layout_extra_line_at_the_end(root: Path) -> None:
    write(root, Path("spec-versions.json"), "{}\n\n")

    assert report(root)[0].startswith("spec-versions.json:2: раскладка")


def test_structure_error_leaves_file_out(root: Path) -> None:
    write(root, CHECKLIST, dumps({"items": [ITEM | {"number": 0}]}))

    repo, problems = load(root)

    assert [str(problem) for problem in problems] == [
        "figma/releaseChecklist.json: items/0/number: 0 is less than the minimum of 1"
    ]
    assert repo.checklist is None


def test_structure_error_at_root(root: Path) -> None:
    write(root, CHECKLIST, dumps({}))

    assert report(root) == ["figma/releaseChecklist.json: корень: 'items' is a required property"]


def test_missing_schema_reported(root: Path) -> None:
    (root / "schemas/releaseChecklist.schema.json").unlink()

    assert report(root) == [
        "schemas/releaseChecklist.schema.json: нет схемы или она не разобралась: файлы по ней не проверены"
    ]


def test_skipped_folders_not_read(root: Path) -> None:
    write(root, Path("figma-plugin/package.json"), "{")
    write(root, Path(".idea/a.json"), "{")

    repo, problems = load(root)

    assert problems == []
    assert {path.parts[0] for path in repo.files} == {"schemas"}
````

- [x] 2. Минимальный код

Создать `tools/validation/repo.py`:

````python
"""Содержимое репозитория, которое читают проверки."""

from dataclasses import dataclass, field
from pathlib import Path

from contracts import ROOT, Contract, Registry

Json = dict[str, "Json"] | list["Json"] | str | int | float | bool | None


@dataclass(frozen=True)
class Repo:
    """Прочитанный репозиторий; пути — от его корня.

    Attributes:
        files: Все файлы, в том числе битые: по ним проверяется, что файл есть.
        json: Содержимое файлов JSON, которые разобрались.
        registry: Контракты с верной структурой.
        checklist: Чеклист готовности; None — файла нет или он битый.
    """

    files: frozenset[Path] = frozenset()
    json: dict[Path, Json] = field(default_factory=dict)
    registry: Registry = field(default_factory=lambda: Registry([]))
    checklist: Json = None


def contract_path(contract: Contract) -> Path:
    """Возвращает путь контракта от корня репозитория.

    Args:
        contract: Контракт из `Repo.registry`.

    Returns:
        Путь, по которому контракт лежит в `Repo.files`.
    """
    return contract.path.relative_to(ROOT)
````

Создать `tools/validation/load.py`:

````python
"""Чтение репозитория: единственное место валидатора, которое обращается к диску."""

import json
from collections.abc import Iterator
from pathlib import Path

from jsonschema import Draft202012Validator
from jsonschema.exceptions import ValidationError, best_match

from contracts import CHECKLIST, ROOT, Contract, Registry, is_contract, is_skipped
from samples import dumps
from validation.problem import Problem
from validation.repo import Json, Repo

CONTRACT_SCHEMA = Path("schemas/contract.schema.json")
CHECKLIST_SCHEMA = Path("schemas/releaseChecklist.schema.json")
CHECKLIST_FILE = CHECKLIST.relative_to(ROOT)


def load(root: Path) -> tuple[Repo, list[Problem]]:
    """Читает репозиторий.

    Args:
        root: Корень репозитория.

    Returns:
        Содержимое и ошибки чтения: битый файл есть в `Repo.files`, но не в содержимом.
    """
    files = frozenset(_files(root, root))
    problems: list[Problem] = []
    data: dict[Path, Json] = {}
    for path in sorted(path for path in files if path.suffix == ".json"):
        try:
            text = (root / path).read_text(encoding="utf-8")
            data[path] = json.loads(text)
        except ValueError as e:
            problems.append(Problem(path, f"некорректный JSON: {e}"))
            continue
        problems += _layout_problems(path, text, data[path])

    contracts = {path: value for path, value in data.items() if is_contract(ROOT / path)}
    valid_contracts = _valid(contracts, CONTRACT_SCHEMA, data, problems)
    checklist = {path: value for path, value in data.items() if path == CHECKLIST_FILE}
    repo = Repo(
        files=files,
        json=data,
        registry=Registry([Contract(ROOT / path, value) for path, value in valid_contracts.items()]),
        checklist=_valid(checklist, CHECKLIST_SCHEMA, data, problems).get(CHECKLIST_FILE),
    )
    return repo, problems


def structure_problems(path: Path, value: Json, schema: Json) -> Iterator[Problem]:
    """Сверяет содержимое файла со схемой.

    Args:
        path: Путь к файлу от корня репозитория.
        value: Содержимое файла.
        schema: Схема JSON.

    Yields:
        Ошибки структуры по порядку мест в файле.
    """
    found = Draft202012Validator(schema).iter_errors(value)
    for error in sorted(found, key=lambda e: [str(part) for part in e.path]):
        cause = best_match(error.context) if error.context else error
        place = "/".join(str(part) for part in cause.absolute_path) or "корень"
        yield Problem(path, f"{place}: {_reason(cause)}")


def _files(folder: Path, root: Path) -> Iterator[Path]:
    for item in folder.iterdir():
        path = item.relative_to(root)
        if is_skipped(ROOT / path):
            continue
        if item.is_dir():
            yield from _files(item, root)
        else:
            yield path


def _layout_problems(path: Path, text: str, value: Json) -> Iterator[Problem]:
    expected = dumps(value)
    if text == expected:
        return
    actual_lines, expected_lines = text.splitlines(keepends=True), expected.splitlines(keepends=True)
    pairs = enumerate(zip(actual_lines, expected_lines, strict=False), start=1)
    line = next((number for number, (actual, wanted) in pairs if actual != wanted), len(expected_lines) + 1)
    yield Problem(
        path,
        'раскладка не по JSON-FMT-1 — json.dumps(data, ensure_ascii=False, indent=2) + "\\n"',
        line=min(line, len(actual_lines)),
    )


def _valid(
    values: dict[Path, Json], schema_path: Path, data: dict[Path, Json], problems: list[Problem]
) -> dict[Path, Json]:
    if schema_path not in data:
        problems.append(Problem(schema_path, "нет схемы или она не разобралась: файлы по ней не проверены"))
        return {}
    valid = {}
    for path, value in values.items():
        found = list(structure_problems(path, value, data[schema_path]))
        problems += found
        if not found:
            valid[path] = value
    return valid


def _reason(error: ValidationError) -> str:
    if error.validator == "not" and "required" in error.validator_value:
        return f"поле «{error.validator_value['required'][0]}» здесь не допускается"
    return error.message
````

- [x] 3. Запустить `pytest tests/test_load.py --no-cov` — `10 passed`
- [x] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит «Чтение репозитория отделено от проверок» — тест и код вместе

### Задача 3: Статусы и чеклист — функции от `Repo`

Здесь исчезает первое падение: битый `figma/releaseChecklist.json` раньше ронял `validate.py:312` с `JSONDecodeError`, теперь его читает `load` (тест — `test_broken_json_reported_and_left_out` из задачи 2). Старые проверки до PR 7 вызываются из `main()` и складывают строки в тот же `errors`.

- Создать: `tools/validation/check_releases.py` — Проверки готовности к релизу: статусы платформ в контрактах, пункты чеклиста
- Изменить: `tools/validate.py` — новые проверки в `CHECKS`, старые удалены
- Создать: `tests/test_check_releases.py` — каждое сообщение модуля
- Создать: `tests/test_validate.py` — каждая проверка есть в `CHECKS`
- Изменить: `.coveragerc` — порог покрытия по замеру
- Изменить: `docs/project/architecture/README.md` — что где лежит

- [x] 1. Тест

Создать `tests/test_check_releases.py`:

````python
from pathlib import Path

import pytest

from contracts import ROOT, Contract, Registry
from validation.check_releases import check_checklist, check_release_versions
from validation.repo import Repo

CHECKLIST = Path("figma/releaseChecklist.json")
ALL = {"android": "notReleased", "ios": "notReleased", "figma": "notReleased"}
IMAGE = "contracts/components/image/Image.json"
SOURCE = "contracts/components/image/definitions/ImageSource.json"


def versions(*contracts: tuple[str, dict]) -> list[str]:
    registry = Registry([Contract(ROOT / path, {"name": Path(path).stem, **data}) for path, data in contracts])
    return [str(problem) for problem in check_release_versions(Repo(registry=registry))]


def checklist(*numbers: int) -> list[str]:
    data = {"items": [{"number": number} for number in numbers]}
    return [str(problem) for problem in check_checklist(Repo(files=frozenset({CHECKLIST}), checklist=data))]


def test_statuses_not_wider_than_parent() -> None:
    size = {"name": "size", "type": "integer", "releaseVersions": {"figma": "willNotBeReleased"}}

    assert versions((IMAGE, {"type": "object", "releaseVersions": ALL, "properties": [size]})) == []


def test_public_contract_names_all_platforms() -> None:
    assert versions((IMAGE, {"type": "enum", "releaseVersions": {"ios": "notReleased"}})) == [
        f"{IMAGE}: публичный контракт указывает releaseVersions для android, ios и figma"
    ]


def test_helper_without_own_statuses() -> None:
    assert versions((SOURCE, {"type": "enum", "releaseVersions": ALL})) == [
        f"{SOURCE}: вспомогательное определение не указывает releaseVersions на уровне контракта"
    ]


def test_internal_contract_without_statuses_at_any_level() -> None:
    data = {"type": "enum", "values": [{"name": "a", "releaseVersions": ALL}]}

    assert versions(("themes/default/FontFace.json", data)) == [
        (
            "themes/default/FontFace.json: внутренний контракт не указывает releaseVersions "
            "(docs/project/contracts/files.md, «Структура каталогов»)"
        )
    ]


@pytest.mark.parametrize(
    ("parent", "own", "reason"),
    [
        ("notReleased", {"status": "released", "version": "1.0.0"}, "released доступнее родителя (notReleased)"),
        (
            {"status": "released", "version": "1.10.0"},
            {"status": "released", "version": "1.9.0"},
            "версия 1.9.0 меньше версии родителя",
        ),
    ],
)
def test_value_wider_than_parent(parent: str | dict, own: dict, reason: str) -> None:
    value = {"name": "a", "releaseVersions": {"ios": own}}

    assert versions((IMAGE, {"type": "enum", "releaseVersions": ALL | {"ios": parent}, "values": [value]})) == [
        f"{IMAGE}: «a»: ios: {reason}"
    ]


def test_helper_compared_with_property_that_refers_to_it() -> None:
    released = {"ios": {"status": "released", "version": "1.0.0"}}
    source = {"name": "source", "$ref": "ImageSource"}
    remote = {"name": "remote", "type": "string", "releaseVersions": released}

    assert versions(
        (IMAGE, {"type": "object", "releaseVersions": ALL, "properties": [source]}),
        (SOURCE, {"type": "oneOf", "oneOf": [remote]}),
    ) == [f"{SOURCE}: «remote»: ios: released доступнее родителя (notReleased), ссылка Image.source"]


def test_recursive_reference_visited_once() -> None:
    child = {"name": "child", "type": "array", "items": {"$ref": "ImageSource"}}

    assert (
        versions(
            (IMAGE, {"type": "object", "releaseVersions": ALL, "properties": [child]}),
            (SOURCE, {"type": "object", "properties": [child]}),
        )
        == []
    )


def test_checklist_numbers_ascend() -> None:
    assert checklist(1, 2, 5) == []


@pytest.mark.parametrize("number", [2, 1])
def test_checklist_number_repeated_or_lower(number: int) -> None:
    assert checklist(2, number) == [
        f"{CHECKLIST}: $.items[1].number: {number} после 2 — номера по возрастанию, без повторов"
    ]


def test_checklist_missing() -> None:
    assert [str(problem) for problem in check_checklist(Repo())] == [
        (
            "figma: нет releaseChecklist.json: пункты чеклиста готовности "
            "(docs/project/figma/checklist.md, «Данные чеклиста»)"
        )
    ]


def test_broken_checklist_is_not_missing() -> None:
    assert list(check_checklist(Repo(files=frozenset({CHECKLIST})))) == []
````

Создать `tests/test_validate.py`:

````python
import importlib
from pathlib import Path

import validate

VALIDATION = Path(validate.__file__).parent / "validation"


def test_every_check_is_registered() -> None:
    modules = [importlib.import_module(f"validation.{path.stem}") for path in VALIDATION.glob("check_*.py")]
    checks = {
        value
        for module in modules
        for name, value in vars(module).items()
        if name.startswith("check_") and value.__module__ == module.__name__
    }

    assert checks == set(validate.CHECKS)
    assert len(validate.CHECKS) == len(checks)
````

- [x] 2. Минимальный код

Создать `tools/validation/check_releases.py`:

````python
"""Проверки готовности к релизу: статусы платформ в контрактах, пункты чеклиста."""

import itertools
from collections.abc import Iterator
from dataclasses import dataclass

from contracts import CHECKLIST, ROOT, Contract, Registry
from validation.problem import Problem
from validation.repo import Json, Repo, contract_path

PLATFORMS = {"android", "ios", "figma"}
STATUS_RANK = {"released": 0, "notReleased": 1, "willNotBeReleased": 2}
CHECKLIST_FILE = CHECKLIST.relative_to(ROOT)

Version = tuple[int, ...]
Statuses = dict[str, tuple[str, Version | None]]


@dataclass(frozen=True)
class _Level:
    """Вложенный уровень контракта: свойство, значение или вариант."""

    name: str
    node: dict[str, Json]
    ref: str | None = None
    inline: bool = False


def check_release_versions(repo: Repo) -> Iterator[Problem]:
    """Проверяет `releaseVersions`: где указываются и не доступнее ли вложенный уровень родителя.

    Правила — docs/project/contracts/release.md, «Поддержка платформ» и «Наследование статусов».

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки статусов и версий.
    """
    seen: set[tuple] = set()
    for contract in repo.registry:
        yield from _placement_problems(contract)
        if contract.kind == "public" and "releaseVersions" in contract.data:
            statuses, _ = _inherit({}, contract.data["releaseVersions"])
            yield from _level_problems(repo.registry, contract, statuses, None, seen)


def check_checklist(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что чеклист готовности есть и номера его пунктов возрастают.

    Формат — docs/project/figma/checklist.md, «Данные чеклиста».

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки чеклиста.
    """
    if CHECKLIST_FILE not in repo.files:
        yield Problem(
            CHECKLIST_FILE.parent,
            "нет releaseChecklist.json: пункты чеклиста готовности "
            "(docs/project/figma/checklist.md, «Данные чеклиста»)",
        )
    if repo.checklist is None:
        return
    numbers = [item["number"] for item in repo.checklist["items"]]
    for i, (previous, number) in enumerate(itertools.pairwise(numbers), start=1):
        if number <= previous:
            yield Problem(
                CHECKLIST_FILE, f"$.items[{i}].number: {number} после {previous} — номера по возрастанию, без повторов"
            )


def _placement_problems(contract: Contract) -> Iterator[Problem]:
    path, own = contract_path(contract), contract.data.get("releaseVersions")
    if contract.kind == "public" and set(own or {}) != PLATFORMS:
        yield Problem(path, "публичный контракт указывает releaseVersions для android, ios и figma")
    elif contract.kind == "helper" and own:
        yield Problem(path, "вспомогательное определение не указывает releaseVersions на уровне контракта")
    elif contract.kind == "internal" and _mentions_versions(contract.data):
        yield Problem(
            path,
            "внутренний контракт не указывает releaseVersions (docs/project/contracts/files.md, «Структура каталогов»)",
        )


def _mentions_versions(node: Json) -> bool:
    if isinstance(node, dict):
        return "releaseVersions" in node or any(_mentions_versions(value) for value in node.values())
    return isinstance(node, list) and any(_mentions_versions(value) for value in node)


def _level_problems(
    registry: Registry, contract: Contract, statuses: Statuses, via: str | None, seen: set[tuple]
) -> Iterator[Problem]:
    """Сверяет уровни контракта с родителем; по ссылкам идёт до публичного контракта."""
    key = (contract.path, tuple(sorted(statuses.items())))
    if key in seen:
        return
    seen.add(key)
    source = f", ссылка {via}" if via else ""
    for level in _levels(contract):
        own, reasons = _inherit(statuses, level.node.get("releaseVersions"))
        for reason in reasons:
            yield Problem(contract_path(contract), f"«{level.name}»: {reason}{source}")
        target = registry.resolve(contract, level.ref)
        if target and (level.inline or target.kind == "helper"):
            yield from _level_problems(registry, target, own, f"{contract.name}.{level.name}", seen)


def _levels(contract: Contract) -> Iterator[_Level]:
    for prop in contract.data.get("properties", []):
        yield _Level(prop["name"], prop, prop.get("$ref") or prop.get("items", {}).get("$ref"))
    for value in contract.data.get("values", []):
        yield _Level(value["name"], value)
    for element in contract.data.get("oneOf", []):
        ref = element.get("$ref")
        yield _Level(element.get("name") or ref, element, ref, inline=element.get("inline", False))


def _inherit(parent: Statuses, release_versions: dict[str, Json] | None) -> tuple[Statuses, list[str]]:
    """Возвращает действующие статусы вложенного уровня и нарушения ограничений родителя."""
    result, reasons = dict(parent), []
    for platform, value in (release_versions or {}).items():
        status, version = _parse_status(value)
        parent_status, parent_version = parent.get(platform, (None, None))
        if parent_status and STATUS_RANK[status] < STATUS_RANK[parent_status]:
            reasons.append(f"{platform}: {status} доступнее родителя ({parent_status})")
        if version and parent_version and version < parent_version:
            reasons.append(f"{platform}: версия {value['version']} меньше версии родителя")
        result[platform] = (status, version or parent_version)
    return result, reasons


def _parse_status(value: str | dict[str, str]) -> tuple[str, Version | None]:
    if isinstance(value, str):
        return value, None
    version = value.get("version")
    return value["status"], tuple(int(part) for part in version.split(".")) if version else None
````

Изменить `tools/validate.py`. Сначала удалить вместе с комментариями над ними:

- функции: `json_files`, `check_json_layout`, `check_checklist`, `parse_status`, `inherit`, `check_release_versions`
- константы: `CONTRACT_SCHEMA`, `CHECKLIST_SCHEMA`, `PLATFORMS`, `STATUS_RANK`

Затем (дифф — к файлу после удаления и `ruff format`):

````diff
@@
 import argparse
 import difflib
-import itertools
 import json
 import re
 import sys
-from pathlib import Path
 from xml.etree import ElementTree  # noqa: ICN001
 
@@
 from contracts import (
     APPEARANCE,
-    CHECKLIST,
     COMPONENT,
     CONTRACTS,
@@
     THEMES,
     Contract,
-    Registry,
     fill,
     has_default,
     id_path,
-    is_contract,
     is_element,
     is_preset,
     is_sample,
     is_screen,
-    is_skipped,
     pascal,
     ref_id,
 )
 from samples import dumps, generate, render, required_samples
+from validation.check_releases import check_checklist, check_release_versions
+from validation.load import load
+
+# Все проверки tools/validation/: проверку, забытую здесь, находит tests/test_validate.py.
+CHECKS = (
+    check_release_versions,
+    check_checklist,
+)
 
 VALUES_SCHEMA = Draft202012Validator(json.loads((ROOT / "schemas/values.schema.json").read_text()))
@@
 
 
-def main():  # noqa: ANN201, C901, D103, PLR0912, PLR0915
+def main():  # noqa: ANN201, D103
     argparse.ArgumentParser(description=__doc__.splitlines()[0]).parse_args()
 
-    contracts, values, figma, elements, manifests, presets, referenced = [], {}, {}, {}, {}, {}, set()
-    for path in json_files():
-        text = path.read_text(encoding="utf-8")
-        try:
-            data = json.loads(text)
-        except json.JSONDecodeError as e:
-            error(path, f"некорректный JSON: {e}")
-            continue
-        check_json_layout(path, text, data)
-        if path.name.endswith(".schema.json") or is_sample(path) or is_screen(path):
-            continue
-        if is_element(path):
-            elements[path] = data
-            continue
-        if is_preset(path):
-            if check_structure(path, data, PRESET_SCHEMA):
-                presets[path] = data
-            continue
+    repo, problems = load(ROOT)
+    problems += [problem for check in CHECKS for problem in check(repo)]
+    errors.update(dict.fromkeys(str(problem) for problem in problems))
+
+    # Ещё не перенесённые проверки: пути абсолютные, ошибки — в errors.
+    registry = repo.registry
+    found = {ROOT / path: data for path, data in repo.json.items()}
+    presets = {
+        path: data for path, data in found.items() if is_preset(path) and check_structure(path, data, PRESET_SCHEMA)
+    }
+    values = {
+        path: data
+        for path, data in found.items()
+        if path.name.endswith(".values.json") and check_structure(path, data, VALUES_SCHEMA)
+    }
+    services = {path: data for path, data in found.items() if path.is_relative_to(CONTRACTS)}
+    figma = {path: data for path, data in services.items() if path.name == "figma.json"}
+    elements = {path: data for path, data in found.items() if is_element(path)}
+    manifests = {path: data for path, data in services.items() if path.name == "docs.json"}
+    linked = {
+        path: data
+        for path, data in found.items()
+        if not path.name.endswith(".schema.json")
+        and not any(match(path) for match in (is_sample, is_screen, is_element, is_preset))
+    }
+    for path, data in linked.items():
         check_refs(path, data)
-        referenced.update(refs(path, data))
-        service = path.is_relative_to(CONTRACTS) and path.name in SERVICE_FILES
-        if service and path.name == "figma.json":
-            figma[path] = data
-        elif service and path.name == "docs.json":
-            manifests[path] = data
-        elif path.name.endswith(".values.json"):
-            if check_structure(path, data, VALUES_SCHEMA):
-                values[path] = data
-        elif is_contract(path) and check_structure(path, data, CONTRACT_SCHEMA):
-            contracts.append(Contract(path, data))
-
-    # Смысловые проверки — только для файлов с корректной структурой.
-    registry = Registry(contracts)
-    check_files(registry, referenced)
-    check_release_versions(registry)
+    check_files(registry, {ref for path, data in linked.items() for ref in refs(path, data)})
     check_reference_cycles(registry)
     for contract in registry:
@@
     check_previews(registry, values, elements)
     check_manifests(registry, manifests, elements)
-    check_checklist()
     check_samples(registry)
     check_screens(registry)
````

Изменить `.coveragerc` (замер `pytest` другой — поставить его с округлением вниз и сообщить):

````diff
@@
 
 [report]
-fail_under = 0
+fail_under = 22
 # Скрипты в папках без __init__.py (PY-LINT-3): без этой строки непокрытый скрипт не попадает в отчёт.
 include_namespace_packages = True
````

Изменить `docs/project/architecture/README.md`:

````diff
@@
 | `assets/images/` | картинки для образцов | — |
 | `tools/` | проверка, генерация образцов и пресетов, сборка набора | `schemas/` и все данные выше |
+| `tests/` | тесты Python | `tools/`, `schemas/` |
 | `figma-plugin/` | плагин Figma — [figma-plugin.md](figma-plugin.md) | только набор `build/bundle.json` |
 | `docs/project/` | правила проекта | — |
@@
 | Скрипт | Что делает |
 |--------|------------|
-| `tools/validate.py` | проверяет репозиторий |
+| `tools/validate.py` | проверяет репозиторий: читает его через `tools/validation/load.py`, запускает проверки из `CHECKS`, печатает ошибки |
+| `tools/validation/` | проверки `check_*.py` и их общий код, сами не запускаются; диск читает только `load.py` |
 | `tools/sync.py` | обновляет `min.json` и `max.json`, образцы в README, `.idea/jsonSchemas.xml` |
 | `tools/presets.py` | записывает описания пресетов |
````

- [x] 3. Запустить `pytest tests/test_check_releases.py tests/test_validate.py --no-cov` — `14 passed`
- [x] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит «Проверки статусов и чеклиста вынесены в модуль» — тест и код вместе

### Приёмка
- [x] Запустить `pytest` — тесты зелёные, порог `fail_under` пройден
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] В отчёте `pytest` у файлов `tools/validation/` нет непокрытых строк
- [x] В описании PR названы отличия от старого поведения: порядок строк отчёта: сначала ошибки чтения, затем новые проверки, затем старые; битый `releaseChecklist.json` — строка отчёта, а не `JSONDecodeError`; файл не в UTF-8 и отсутствующая схема — строка отчёта, а не падение; «формат чеклиста не канонический» удалено: ту же ошибку сообщает JSON-FMT-1
- [x] Падение на битом чеклисте исправлено: запустить `pytest tests/test_load.py -k broken_json --no-cov` — `1 passed`

## PR 2: пресеты проверяет отдельный модуль с тестами
**Объём:** `.coveragerc`, `tests/test_check_presets.py`, `tests/test_repeats.py`, `tests/test_stale.py`, `tools/contracts.py`, `tools/validate.py`, `tools/validation/check_presets.py`, `tools/validation/load.py`, `tools/validation/repeats.py`, `tools/validation/repo.py`, `tools/validation/stale.py`; 11 файлов

### Задача 4: Повторы, циклы и дифф устаревшего файла

Общий код проверок: `duplicates`, `cycles`, `stale`.

- Создать: `tools/validation/repeats.py` — Повторы: одинаковые имена и циклы ссылок
- Создать: `tools/validation/stale.py` — Расхождение производного файла с ожидаемым текстом
- Создать: `tests/test_repeats.py` — поведение модуля
- Создать: `tests/test_stale.py` — поведение модуля

- [x] 1. Тест

Создать `tests/test_repeats.py`:

````python
from validation.repeats import cycles, duplicates


def test_duplicates_sorted_once() -> None:
    assert duplicates(["b", "a", "b", "c", "a", "b"]) == ["a", "b"]


def test_no_cycles_in_diamond() -> None:
    assert cycles({"a": {"b", "c"}, "b": {"d"}, "c": {"d"}}) == []


def test_cycle_found_once_from_smallest() -> None:
    assert cycles({"c": {"a"}, "a": {"b"}, "b": {"c"}}) == [["a", "b", "c", "a"]]


def test_reference_to_itself() -> None:
    assert cycles({"a": {"a"}}) == [["a", "a"]]
````

Создать `tests/test_stale.py`:

````python
from pathlib import Path

from validation.stale import DIFF_LINES, stale

PATH = Path("figma/a.json")


def test_message_with_diff() -> None:
    assert str(stale(PATH, "a\n", "b\n", "файл устарел")).split("\n") == [
        "figma/a.json: файл устарел",
        "--- figma/a.json (в ветке)",
        "+++ figma/a.json (ожидается)",
        "@@ -1 +1 @@",
        "-a",
        "+b",
    ]


def test_long_diff_cut() -> None:
    lines = stale(PATH, "", "a\n" * 100, "файл устарел").message.split("\n")

    assert len(lines) == DIFF_LINES + 2
    assert lines[-1] == "… ещё 63 строк"
````

- [x] 2. Минимальный код

Создать `tools/validation/repeats.py`:

````python
"""Повторы: одинаковые имена и циклы ссылок."""

from collections import Counter
from collections.abc import Iterable, Mapping


def duplicates(names: Iterable[str]) -> list[str]:
    """Возвращает имена, которые встречаются больше одного раза.

    Args:
        names: Имена.

    Returns:
        Повторяющиеся имена по алфавиту, каждое — один раз.
    """
    return sorted(name for name, count in Counter(names).items() if count > 1)


def cycles(graph: Mapping[str, set[str]]) -> list[list[str]]:
    """Находит циклы ссылок.

    Args:
        graph: Идентификатор → идентификаторы, на которые он ссылается.

    Returns:
        Циклы по алфавиту, каждый — один раз: начинается и заканчивается меньшим идентификатором.
    """
    found: set[tuple[str, ...]] = set()

    def visit(node: str, stack: list[str]) -> None:
        if node in stack:
            cycle = stack[stack.index(node) :]
            start = cycle.index(min(cycle))
            found.add((*cycle[start:], *cycle[: start + 1]))
            return
        for target in sorted(graph.get(node, ())):
            visit(target, [*stack, node])

    for node in sorted(graph):
        visit(node, [])
    return [list(cycle) for cycle in sorted(found)]
````

Создать `tools/validation/stale.py`:

````python
"""Расхождение производного файла с ожидаемым текстом."""

import difflib
from pathlib import Path

from validation.problem import Problem

DIFF_LINES = 40  # строк диффа на файл


def stale(path: Path, actual: str, expected: str, message: str) -> Problem:
    """Собирает ошибку об устаревшем файле с диффом.

    Args:
        path: Путь к файлу от корня репозитория.
        actual: Текст файла.
        expected: Каким файл должен быть.
        message: Что не так и чем исправить.

    Returns:
        Ошибка: сообщение и дифф, не длиннее `DIFF_LINES` строк.
    """
    name = path.as_posix()
    lines = list(
        difflib.unified_diff(
            actual.splitlines(), expected.splitlines(), f"{name} (в ветке)", f"{name} (ожидается)", lineterm=""
        )
    )
    if len(lines) > DIFF_LINES:
        lines = [*lines[:DIFF_LINES], f"… ещё {len(lines) - DIFF_LINES} строк"]
    return Problem(path, "\n".join([message, *lines]))
````

- [x] 3. Запустить `pytest tests/test_repeats.py tests/test_stale.py --no-cov` — `6 passed`
- [x] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит «Общий код проверок: повторы, циклы, дифф» — тест и код вместе

### Задача 5: Пресеты — функции от `Repo`

`FRAMES` переезжает из `validate.py` в `contracts.py`: им пользуются и пресеты, и Figma.

- Создать: `tools/validation/check_presets.py` — Проверки описаний пресетов (docs/project/figma/presets.md)
- Изменить: `tools/contracts.py` — общий код без чтения диска
- Изменить: `tools/validation/repo.py` — содержимое репозитория для проверок
- Изменить: `tools/validation/load.py` — чтение диска и структура по схемам
- Изменить: `tools/validate.py` — новые проверки в `CHECKS`, старые удалены
- Создать: `tests/test_check_presets.py` — каждое сообщение модуля
- Изменить: `.coveragerc` — порог покрытия по замеру

- [x] 1. Тест

Создать `tests/test_check_presets.py`:

````python
from pathlib import Path

import pytest

import presets
from contracts import ROOT, Contract, Registry
from samples import dumps
from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
from validation.repo import Repo

CARD = Path("figma/presets/Card.json")
OTHER = Path("figma/presets/Other.json")
IMAGE = "components/image/Image"
PRESSABLE = "components/pressable/Pressable"
MODEL = {"Image": {"id": "icon"}}


def component(name: str, *properties: dict) -> Contract:
    entity = name[:1].lower() + name[1:]
    data = {"name": name, "type": "object", "extends": "core/component/Component", "properties": list(properties)}
    return Contract(ROOT / f"contracts/components/{entity}/{name}.json", data)


def optional(name: str, **kind: object) -> dict:
    return {"name": name, "required": False, **kind}


BASE = Contract(
    ROOT / "contracts/core/component/Component.json",
    {"name": "Component", "type": "base", "properties": [optional("id", type="string")]},
)
CHILDREN = optional("children", type="array", items={"$ref": "core/component/Component"})
REGISTRY = Registry(
    [
        BASE,
        component("Image", optional("size", type="integer")),
        component("Pressable", optional("enabled", type="boolean")),
        component("Container", CHILDREN),
    ]
)


def preset(name: str = "Card", model: dict | None = None, **changes: object) -> dict:
    variants = [{"axes": {"size": "m"}, "model": model or MODEL}]
    return {"name": name, "root": IMAGE, "axes": {"size": ["m"]}, "variants": variants} | changes


def container(*children: dict) -> dict:
    return preset(root="components/container/Container", model={"Container": {"children": list(children)}})


def report(card: dict, other: dict | None = None) -> list[str]:
    found = {CARD: card} | ({OTHER: other} if other else {})
    return [problem.message for problem in check_presets(Repo(registry=REGISTRY, presets=found))]


def test_valid_presets() -> None:
    nested = {"preset": {"ref": "figma/presets/Other", "axes": {"size": "m"}, "id": "icon"}}
    swaps = {"icon": ["figma/presets/Other", IMAGE]}

    assert report(container(nested) | {"swaps": swaps, "layout": {"rows": "size"}}, preset("Other")) == []


def test_name_and_root() -> None:
    assert report(preset("Button", root="components/button/Button")) == [
        "name «Button» не совпадает с именем файла",
        "root «components/button/Button»: нет такого компонента",
    ]


def test_layout_axes() -> None:
    axes = {"size": ["m"], "icon": ["none"]}
    variants = [{"axes": {"size": "m", "icon": "none"}, "model": MODEL}]

    assert report(preset(axes=axes, variants=variants, layout={"rows": ["size", "level"], "columns": "size"})) == [
        "layout: нет оси «level»",
        "layout: ось «size» указана больше одного раза",
        (
            "layout: нет места для оси «icon» — в заданном layout все оси "
            "(docs/project/figma/presets.md, «Сборка плагином»)"
        ),
    ]


def test_state_axis_without_pressable() -> None:
    variants = [{"axes": {"state": state}, "model": MODEL} for state in ("pressed", "hover")]

    assert report(preset(axes={"state": ["pressed", "hover"]}, variants=variants)) == [
        (
            "axes.state: ось state — только у пресета с корнем Pressable "
            "(docs/project/figma/presets.md, «Описание пресета»)"
        ),
        "axes.state: «hover» — не состояние контекста control (docs/project/figma/mapping.md, «Состояния оформления»)",
        "axes.state: нет значения default (docs/project/figma/presets.md, «Описание пресета»)",
    ]


def test_state_order_and_enabled() -> None:
    states = ["pressed", "default"]
    variants = [{"axes": {"state": state}, "model": {"Pressable": {"enabled": True}}} for state in states]
    enabled = (
        "model.Pressable.enabled: состояние задаёт ось state, enabled не задаётся "
        "(docs/project/figma/presets.md, «Описание пресета»)"
    )

    assert report(preset(root=PRESSABLE, axes={"state": states}, variants=variants)) == [
        (
            "axes.state: порядок значений — default, pressed, disabled "
            "(docs/project/figma/mapping.md, «Состояния оформления»)"
        ),
        f"variants[0].{enabled}",
        f"variants[1].{enabled}",
    ]


def test_variant_axes() -> None:
    variants = [{"axes": axes, "model": MODEL} for axes in ({"size": "l"}, {"level": "a"}, {"size": "l"})]

    assert report(preset(variants=variants)) == [
        "variants[0].axes.size: «l» нет среди значений оси",
        "variants[1].axes: нет оси «level»",
        "variants[1].axes: не задана ось «size»",
        "variants[2].axes.size: «l» нет среди значений оси",
        "variants[2].axes: сочетание уже есть в другом варианте",
    ]


def test_model_root() -> None:
    assert report(preset(model={"Pressable": {}})) == ["variants[0].model: корень — компонент root «Image»"]


def test_number_in_model() -> None:
    assert report(container({"Image": {"size": 24}})) == [
        (
            "variants[0].model.Container.children[0].Image.size: число — величина вместо имени "
            "(docs/project/figma/presets.md, «Правила пресета»)"
        )
    ]


def test_model_checked_by_contract() -> None:
    assert report(preset(model={"Image": {"color": "red"}})) == [
        "variants[0].model.Image: поле «color» не определено в Image"
    ]


def test_component_without_object_skipped() -> None:
    assert report(preset(model={"Image": "icon"})) == ["variants[0].model.Image: ожидается объект Image"]


def test_model_not_checked_without_base_contracts() -> None:
    assert [problem.message for problem in check_presets(Repo(presets={CARD: preset()}))] == [
        f"root «{IMAGE}»: нет такого компонента"
    ]


@pytest.mark.parametrize("ref", ["figma/presets/Lost", None])
def test_nested_preset_unknown(ref: str | None) -> None:
    at = "variants[0].model.Container.children[0].preset"

    assert report(container({"preset": {"ref": ref, "gap": "s"}})) == [
        f"{at}: поле «gap» не допускается",
        f"{at}.ref «{ref}»: нет такого пресета",
    ]


def test_nested_preset_without_variant() -> None:
    assert report(container({"preset": {"ref": "figma/presets/Other", "axes": {}}}), preset("Other")) == [
        "variants[0].model.Container.children[0].preset.axes: нет такого варианта в figma/presets/Other"
    ]


def test_examples() -> None:
    assert report(preset(examples=[{"size": "m"}, {"size": "m"}, {"size": "l"}])) == [
        "examples[1]: пример уже есть",
        "examples[2]: нет такого варианта пресета (docs/project/figma/presets.md, «Описание пресета»)",
    ]


def test_swap_values() -> None:
    swaps = {"icon": ["figma/presets/Lost", "components/lost/Lost", PRESSABLE, IMAGE], "label": [IMAGE]}

    assert report(preset(swaps=swaps)) == [
        "swaps.icon: «figma/presets/Lost» — нет такого пресета",
        "swaps.icon: «components/lost/Lost» — не компонент с Figma-компонентом",
        f"swaps.icon: «{PRESSABLE}» — не компонент с Figma-компонентом",
        "swaps.label: нет места с таким id ни в одном варианте",
    ]


def test_swap_place_is_allowed_instance() -> None:
    card = container({"Pressable": {"id": "action"}}, {"Image": {"id": "icon"}})

    assert report(card | {"swaps": {"action": [IMAGE], "icon": ["figma/presets/Other"]}}, preset("Other")) == [
        "variants[0].model.Container.children[0].Pressable: место со swap — экземпляр, а не Pressable",
        f"variants[0].model.Container.children[1].Image: {IMAGE} нет в swaps.icon",
    ]


def test_cycle_between_presets() -> None:
    card = container({"preset": {"ref": "figma/presets/Other", "axes": {"size": "m"}}})
    other = preset("Other", swaps={"icon": ["figma/presets/Card"]})

    problems = check_preset_cycles(Repo(registry=REGISTRY, presets={CARD: card, OTHER: other}))

    assert [str(problem) for problem in problems] == [
        "figma/presets: цикл ссылок между пресетами: figma/presets/Card → figma/presets/Other → figma/presets/Card"
    ]


def test_files_in_presets_folder(monkeypatch: pytest.MonkeyPatch) -> None:
    monkeypatch.setattr(presets, "generate", dict)
    files = frozenset({CARD, Path("figma/presets/notes.md"), Path("figma/presets/old/Card.json")})

    assert [str(problem) for problem in check_preset_files(Repo(files=files))] == [
        f"{path}: в figma/presets/ только файлы <Имя>.json, без вложенных каталогов "
        "(docs/project/figma/presets.md, «Описание пресета»)"
        for path in ("figma/presets/notes.md", "figma/presets/old/Card.json")
    ]


def test_generated_presets(monkeypatch: pytest.MonkeyPatch) -> None:
    broken = Path("figma/presets/Broken.json")
    expected = {
        ROOT / path: dumps({"name": path.stem}) for path in (CARD, OTHER, broken, Path("figma/presets/New.json"))
    }
    monkeypatch.setattr(presets, "generate", lambda: expected)
    files = frozenset({CARD, OTHER, broken})

    problems = list(check_preset_files(Repo(files=files, json={CARD: {"name": "Card"}, OTHER: {"name": "Old"}})))

    assert [problem.path for problem in problems] == [OTHER, Path("figma/presets/New.json")]
    assert problems[0].message.startswith("описание не совпадает с выводом tools/presets.py: правь генератор")
    assert problems[1].message == "нет описания с генератором: запусти python3 tools/presets.py"
````

- [x] 2. Минимальный код

Создать `tools/validation/check_presets.py`:

````python
"""Проверки описаний пресетов (docs/project/figma/presets.md)."""

import json
from collections.abc import Iterator
from dataclasses import dataclass, field

import presets as preset_generator
from contracts import COMPONENT, FRAMES, PRESETS, PRESSABLE, ROOT, Contract, Registry
from samples import dumps, generate
from validation.problem import Problem
from validation.repeats import cycles, duplicates
from validation.repo import Json, Repo
from validation.stale import stale

PRESETS_DIR = PRESETS.relative_to(ROOT)
PRESET_PREFIX = f"{PRESETS_DIR.as_posix()}/"
CONTAINER = "components/container/Container"
# Контекст control (docs/project/figma/mapping.md, «Состояния оформления»).
CONTROL_STATES = ["default", "pressed", "disabled"]
# Узел вложенного пресета (docs/project/figma/presets.md, «Описание пресета»).
NESTED_FIELDS = {"ref", "axes", "id", "layout"}


@dataclass(frozen=True)
class _Catalog:
    """На что могут ссылаться пресеты: компоненты и другие пресеты по идентификатору."""

    registry: Registry
    presets: dict[str, dict[str, Json]]
    components: dict[str, Contract]

    def component(self, ident: str) -> Contract | None:
        return next((c for c in self.components.values() if c.id == ident), None)


@dataclass(frozen=True)
class _Node:
    """Узел модели варианта: компонент или вложенный пресет; ref — None, если пресета нет."""

    name: str
    ref: str | None
    at: str


@dataclass
class _Places:
    """Места пресета: id узла → узлы с этим id во всех вариантах."""

    nodes: dict[str, list[_Node]] = field(default_factory=dict)

    def add(self, ident: Json, node: _Node) -> None:
        if isinstance(ident, str):
            self.nodes.setdefault(ident, []).append(node)


def check_preset_files(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что в каталоге пресетов только описания и они совпадают с выводом генератора.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки расположения и устаревшие описания.
    """
    for path in sorted(path for path in repo.files if path.is_relative_to(PRESETS_DIR)):
        if path.parent != PRESETS_DIR or path.suffix != ".json":
            yield Problem(
                path,
                "в figma/presets/ только файлы <Имя>.json, без вложенных каталогов "
                "(docs/project/figma/presets.md, «Описание пресета»)",
            )
    for file, expected in preset_generator.generate().items():
        path = file.relative_to(ROOT)
        if path not in repo.files:
            yield Problem(path, "нет описания с генератором: запусти python3 tools/presets.py")
        elif path in repo.json and repo.json[path] != json.loads(expected):
            yield stale(
                path,
                dumps(repo.json[path]),
                expected,
                "описание не совпадает с выводом tools/presets.py: правь генератор и запусти его "
                "(docs/project/figma/presets.md, «Описание пресета»)",
            )


def check_presets(repo: Repo) -> Iterator[Problem]:
    """Проверяет описания пресетов: имя, корень, оси, варианты, примеры и места со swap.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки описаний.
    """
    catalog = _catalog(repo)
    for path, preset in repo.presets.items():
        places = _Places()
        if preset["name"] != path.stem:
            yield Problem(path, f"name «{preset['name']}» не совпадает с именем файла")
        if catalog.component(preset["root"]) is None:
            yield Problem(path, f"root «{preset['root']}»: нет такого компонента")
        for message in (
            *_layout_messages(preset),
            *_state_messages(preset),
            *_variant_messages(catalog, preset, places),
            *_example_messages(preset),
            *_swap_messages(catalog, preset, places),
        ):
            yield Problem(path, message)


def check_preset_cycles(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что пресеты не ссылаются друг на друга по кругу.

    Args:
        repo: Содержимое репозитория.

    Yields:
        По ошибке на цикл.
    """
    catalog = _catalog(repo)
    graph = {ident: _references(catalog, preset) for ident, preset in catalog.presets.items()}
    for cycle in cycles(graph):
        yield Problem(PRESETS_DIR, f"цикл ссылок между пресетами: {' → '.join(cycle)}")


def _catalog(repo: Repo) -> _Catalog:
    presets = {path.with_suffix("").as_posix(): preset for path, preset in repo.presets.items()}
    return _Catalog(repo.registry, presets, repo.registry.components())


def _references(catalog: _Catalog, preset: dict[str, Json]) -> set[str]:
    nested = {
        data.get("ref")
        for variant in preset["variants"]
        for name, data, _ in _model_nodes(variant["model"], catalog.components.keys(), "")
        if name == "preset" and isinstance(data, dict) and isinstance(data.get("ref"), str)
    }
    swaps = {ref for allowed in preset.get("swaps", {}).values() for ref in allowed if ref.startswith(PRESET_PREFIX)}
    return (nested & catalog.presets.keys()) | swaps


def _layout_messages(preset: dict[str, Json]) -> Iterator[str]:
    layout, axes = preset.get("layout"), preset["axes"]
    if layout is None:
        return
    used = [axis for value in layout.values() for axis in ([value] if isinstance(value, str) else value)]
    for axis in sorted(set(used) - set(axes)):
        yield f"layout: нет оси «{axis}»"
    for axis in duplicates(used):
        yield f"layout: ось «{axis}» указана больше одного раза"
    for axis in axes:
        if axis not in used:
            yield (
                f"layout: нет места для оси «{axis}» — в заданном layout все оси "
                "(docs/project/figma/presets.md, «Сборка плагином»)"
            )


def _state_messages(preset: dict[str, Json]) -> Iterator[str]:
    state = preset["axes"].get("state")
    if state is None:
        return
    if preset["root"] != PRESSABLE:
        yield (
            "axes.state: ось state — только у пресета с корнем Pressable "
            "(docs/project/figma/presets.md, «Описание пресета»)"
        )
    for value in state:
        if value not in CONTROL_STATES:
            yield (
                f"axes.state: «{value}» — не состояние контекста control "
                "(docs/project/figma/mapping.md, «Состояния оформления»)"
            )
    if "default" not in state:
        yield "axes.state: нет значения default (docs/project/figma/presets.md, «Описание пресета»)"
    known = [value for value in state if value in CONTROL_STATES]
    if known != sorted(known, key=CONTROL_STATES.index):
        yield (
            f"axes.state: порядок значений — {', '.join(CONTROL_STATES)} "
            "(docs/project/figma/mapping.md, «Состояния оформления»)"
        )


def _variant_messages(catalog: _Catalog, preset: dict[str, Json], places: _Places) -> Iterator[str]:
    seen = set()
    for i, variant in enumerate(preset["variants"]):
        at = f"variants[{i}]"
        yield from _axes_messages(preset["axes"], variant["axes"], f"{at}.axes")
        combination = tuple(variant["axes"].get(axis) for axis in preset["axes"])
        if combination in seen:
            yield f"{at}.axes: сочетание уже есть в другом варианте"
        seen.add(combination)
        yield from _root_messages(catalog, preset, variant["model"], f"{at}.model")
        yield from _node_messages(catalog, variant["model"], f"{at}.model", places)
        yield from _model_messages(catalog, variant["model"], f"{at}.model")


def _axes_messages(axes: dict[str, list[str]], values: dict[str, str], at: str) -> Iterator[str]:
    for axis in sorted(values.keys() - axes.keys()):
        yield f"{at}: нет оси «{axis}»"
    for axis in axes:
        if axis not in values:
            yield f"{at}: не задана ось «{axis}»"
    for axis, value in values.items():
        if axis in axes and value not in axes[axis]:
            yield f"{at}.{axis}: «{value}» нет среди значений оси"


def _root_messages(catalog: _Catalog, preset: dict[str, Json], model: dict[str, Json], at: str) -> Iterator[str]:
    root = catalog.component(preset["root"])
    if root is not None and list(model) != [root.name]:
        yield f"{at}: корень — компонент root «{root.name}»"
    pressable = model.get("Pressable")
    if "state" in preset["axes"] and isinstance(pressable, dict) and "enabled" in pressable:
        yield (
            f"{at}.Pressable.enabled: состояние задаёт ось state, enabled не задаётся "
            "(docs/project/figma/presets.md, «Описание пресета»)"
        )


def _node_messages(catalog: _Catalog, model: dict[str, Json], at: str, places: _Places) -> Iterator[str]:
    for number_at in _numbers(model, at):
        yield f"{number_at}: число — величина вместо имени (docs/project/figma/presets.md, «Правила пресета»)"
    for name, data, node_at in _model_nodes(model, catalog.components.keys(), at):
        if not isinstance(data, dict):
            continue
        if name == "preset":
            yield from _nested_messages(catalog, data, node_at)
            ref = data.get("ref")
            known = isinstance(ref, str) and ref in catalog.presets
            places.add(data.get("id"), _Node(name, ref if known else None, node_at))
        else:
            places.add(data.get("id"), _Node(name, catalog.components[name].id, node_at))


def _nested_messages(catalog: _Catalog, data: dict[str, Json], at: str) -> Iterator[str]:
    for extra in sorted(data.keys() - NESTED_FIELDS):
        yield f"{at}: поле «{extra}» не допускается"
    ref = data.get("ref")
    if not isinstance(ref, str) or ref not in catalog.presets:
        yield f"{at}.ref «{ref}»: нет такого пресета"
    elif all(variant["axes"] != data.get("axes") for variant in catalog.presets[ref]["variants"]):
        yield f"{at}.axes: нет такого варианта в {ref}"


def _model_messages(catalog: _Catalog, model: dict[str, Json], at: str) -> Iterator[str]:
    by_id = catalog.registry.by_id
    if COMPONENT in by_id and CONTAINER in by_id:  # без них модель не проверить: о них сообщает загрузка
        yield from catalog.registry.model_errors(_stand_in(catalog, model), by_id[COMPONENT], at)


def _example_messages(preset: dict[str, Json]) -> Iterator[str]:
    examples = preset.get("examples", [])
    for i, example in enumerate(examples):
        if example in examples[:i]:
            yield f"examples[{i}]: пример уже есть"
        elif all(variant["axes"] != example for variant in preset["variants"]):
            yield f"examples[{i}]: нет такого варианта пресета (docs/project/figma/presets.md, «Описание пресета»)"


def _swap_messages(catalog: _Catalog, preset: dict[str, Json], places: _Places) -> Iterator[str]:
    for place, allowed in preset.get("swaps", {}).items():
        for ref in allowed:
            if ref.startswith(PRESET_PREFIX):
                if ref not in catalog.presets:
                    yield f"swaps.{place}: «{ref}» — нет такого пресета"
            elif catalog.component(ref) is None or ref in FRAMES:
                yield f"swaps.{place}: «{ref}» — не компонент с Figma-компонентом"
        if place not in places.nodes:
            yield f"swaps.{place}: нет места с таким id ни в одном варианте"
        for node in places.nodes.get(place, []):
            if node.ref in FRAMES:
                yield f"{node.at}: место со swap — экземпляр, а не {node.name}"
            elif node.ref is not None and node.ref not in allowed:
                yield f"{node.at}: {node.ref} нет в swaps.{place}"


def _model_nodes(node: Json, components: set[str], at: str) -> Iterator[tuple[str, Json, str]]:
    """Обходит узлы модели: имя компонента или «preset», данные, путь; внутрь вложенного пресета не спускается."""
    if isinstance(node, list):
        for i, item in enumerate(node):
            yield from _model_nodes(item, components, f"{at}[{i}]")
    elif isinstance(node, dict):
        if len(node) == 1:
            name, data = next(iter(node.items()))
            if name in components or name == "preset":
                yield name, data, f"{at}.{name}"
            if name == "preset":
                return
        for key, value in node.items():
            yield from _model_nodes(value, components, f"{at}.{key}")


def _numbers(node: Json, at: str) -> Iterator[str]:
    """Находит числа в модели: величина пишется именем, а не числом."""
    if isinstance(node, (int, float)) and not isinstance(node, bool):
        yield at
    elif isinstance(node, list):
        for i, item in enumerate(node):
            yield from _numbers(item, f"{at}[{i}]")
    elif isinstance(node, dict):
        for key, value in node.items():
            yield from _numbers(value, f"{at}.{key}")


def _stand_in(catalog: _Catalog, node: Json) -> Json:
    """Заменяет вложенные пресеты min-образцом их корня с id и layout узла: сам пресет проверяется в его файле."""
    if isinstance(node, list):
        return [_stand_in(catalog, item) for item in node]
    if not isinstance(node, dict):
        return node
    if list(node) != ["preset"] or not isinstance(node["preset"], dict):
        return {key: _stand_in(catalog, value) for key, value in node.items()}
    data = node["preset"]
    ref = data.get("ref")
    target = catalog.presets.get(ref) if isinstance(ref, str) else None
    root = catalog.component(target["root"]) if target else None
    if root is None:
        return generate(catalog.registry, catalog.registry.by_id[CONTAINER], "min")
    body = generate(catalog.registry, root, "min")[root.name]
    own = {key: data[key] for key in ("id", "layout") if key in data}
    return {root.name: {key: value for key, value in body.items() if key != "id"} | own}
````

Изменить `tools/contracts.py`:

````diff
@@
 PRESSABLE = "components/pressable/Pressable"
 TEXT_FIELD = "components/textField/TextField"
+# Компоненты, которые в Figma рисуются фреймом: без Figma-компонента и figma.json
+# (docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»).
+FRAMES = {"components/container/Container", PRESSABLE, "components/scrollList/ScrollList"}
 # Объекты деревьев состояний: деревья одного объекта — состояния одного элемента
 # (contracts/components/pressable/README.md и textField/README.md, «Варианты»).
````

Изменить `tools/validation/repo.py`:

````diff
@@
         registry: Контракты с верной структурой.
         checklist: Чеклист готовности; None — файла нет или он битый.
+        presets: Описания пресетов с верной структурой.
     """
 
@@
     registry: Registry = field(default_factory=lambda: Registry([]))
     checklist: Json = None
+    presets: dict[Path, Json] = field(default_factory=dict)
````

Изменить `tools/validation/load.py`:

````diff
@@
 from jsonschema.exceptions import ValidationError, best_match
 
-from contracts import CHECKLIST, ROOT, Contract, Registry, is_contract, is_skipped
+from contracts import CHECKLIST, ROOT, Contract, Registry, is_contract, is_preset, is_skipped
 from samples import dumps
 from validation.problem import Problem
@@
 CONTRACT_SCHEMA = Path("schemas/contract.schema.json")
 CHECKLIST_SCHEMA = Path("schemas/releaseChecklist.schema.json")
+PRESET_SCHEMA = Path("schemas/preset.schema.json")
 CHECKLIST_FILE = CHECKLIST.relative_to(ROOT)
 
@@
     valid_contracts = _valid(contracts, CONTRACT_SCHEMA, data, problems)
     checklist = {path: value for path, value in data.items() if path == CHECKLIST_FILE}
+    presets = {path: value for path, value in data.items() if is_preset(ROOT / path)}
     repo = Repo(
         files=files,
@@
         registry=Registry([Contract(ROOT / path, value) for path, value in valid_contracts.items()]),
         checklist=_valid(checklist, CHECKLIST_SCHEMA, data, problems).get(CHECKLIST_FILE),
+        presets=_valid(presets, PRESET_SCHEMA, data, problems),
     )
     return repo, problems
````

Изменить `tools/validate.py`. Сначала удалить вместе с комментариями над ними:

- функции: `preset_id`, `model_nodes`, `numbers`, `stand_in`, `check_presets`, `presets_by_id`
- константы: `PRESET_SCHEMA`, `FRAMES`, `CONTROL_STATES`, `PRESET_FIELDS`

Затем (дифф — к файлу после удаления и `ruff format`):

````diff
@@
 
 import idea
-import presets as preset_generator
 from contracts import (
     APPEARANCE,
@@
     DEFINITIONS,
     DEMOS,
+    FRAMES,
     HOLE_KINDS,
-    PRESETS,
-    PRESSABLE,
     PREVIEW,
     ROOT,
@@
 )
 from samples import dumps, generate, render, required_samples
+from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
 from validation.check_releases import check_checklist, check_release_versions
 from validation.load import load
@@
     check_release_versions,
     check_checklist,
+    check_preset_files,
+    check_presets,
+    check_preset_cycles,
 )
 
@@
     registry = repo.registry
     found = {ROOT / path: data for path, data in repo.json.items()}
-    presets = {
-        path: data for path, data in found.items() if is_preset(path) and check_structure(path, data, PRESET_SCHEMA)
-    }
     values = {
         path: data
@@
     check_samples(registry)
     check_screens(registry)
-    check_presets(registry, presets)
     check_idea(registry)
````

Изменить `.coveragerc` (замер `pytest` другой — поставить его с округлением вниз и сообщить):

````diff
@@
 
 [report]
-fail_under = 22
+fail_under = 39
 # Скрипты в папках без __init__.py (PY-LINT-3): без этой строки непокрытый скрипт не попадает в отчёт.
 include_namespace_packages = True
````

- [x] 3. Запустить `pytest tests/test_check_presets.py --no-cov` — `20 passed`
- [x] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит «Проверки пресетов вынесены в модуль» — тест и код вместе

### Приёмка
- [x] Запустить `pytest` — тесты зелёные, порог `fail_under` пройден
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] В отчёте `pytest` у файлов `tools/validation/` нет непокрытых строк
- [x] В описании PR названы отличия от старого поведения: посторонний файл во вложенном каталоге `figma/presets/` называется файлом, а не каталогом; без `Component` или `Container` в реестре модели пресетов не проверяются, раньше — `KeyError`

## PR 3: контракты и значения проверяются отдельными модулями с тестами
**Объём:** `.coveragerc`, `tests/test_check_contracts.py`, `tests/test_check_values.py`, `tests/test_load.py`, `tools/contracts.py`, `tools/validate.py`, `tools/validation/check_contracts.py`, `tools/validation/check_values.py`, `tools/validation/load.py`, `tools/validation/repo.py`; 10 файлов

### Задача 6: Контракты — функции от `Repo`

`id_path(ident, files)` ищет по списку файлов, а не на диске. Других вызовов `id_path`, кроме удаляемой старой `check_refs`, нет.

- Создать: `tools/validation/check_contracts.py` — Проверки контрактов: ссылки, типы свойств, варианты, компоненты (docs/project/contracts/format.md)
- Изменить: `tools/contracts.py` — общий код без чтения диска
- Изменить: `tools/validate.py` — новые проверки в `CHECKS`, старые удалены
- Создать: `tests/test_check_contracts.py` — каждое сообщение модуля
- Изменить: `.coveragerc` — порог покрытия по замеру

- [x] 1. Тест

Создать `tests/test_check_contracts.py`:

````python
from pathlib import Path

import pytest

from contracts import ROOT, Contract, Registry
from validation.check_contracts import check_contracts, check_reference_cycles, check_refs
from validation.repo import Repo

IMAGE = "contracts/components/image/Image.json"
SOURCE = "contracts/components/image/definitions/ImageSource.json"
SIZE = "contracts/foundation/size/Size.json"
COMPONENT = ("contracts/core/component/Component.json", {"type": "base", "properties": []})
APPEARANCE = (
    "contracts/core/appearance/Appearance.json",
    {"type": "enum", "values": [{"name": "plain"}, {"name": "selectable"}]},
)
PROPERTIES = "(docs/project/contracts/format.md, «Свойства»)"
COMPONENTS = "(docs/project/contracts/format.md, «Компоненты и базовая модель»)"


def repo(*contracts: tuple[str, dict]) -> Repo:
    data = {Path(path): {"name": Path(path).stem, **value} for path, value in contracts}
    registry = Registry([Contract(ROOT / path, value) for path, value in data.items()])
    return Repo(files=frozenset(data), json=data, registry=registry)


def report(*contracts: tuple[str, dict]) -> list[str]:
    return [problem.message for problem in check_contracts(repo(*contracts))]


def size(*properties: dict, **changes: object) -> tuple[str, dict]:
    return SIZE, {"type": "object", "properties": list(properties)} | changes


def prop(name: str, *, required: bool = True, **kind: object) -> dict:
    return {"name": name, "required": required, **kind}


def image(*properties: dict, **changes: object) -> tuple[str, dict]:
    data = {"type": "object", "extends": "core/component/Component", "appearanceContext": ["plain"]}
    return IMAGE, data | {"properties": list(properties)} | changes


def test_valid_contracts() -> None:
    source = (
        SOURCE,
        {"type": "oneOf", "oneOf": [{"name": "url", "type": "string", "sample": "a"}], "sample": {"url": "b"}},
    )
    selected = prop("selected", type="boolean", default=False)
    contracts = (
        COMPONENT,
        APPEARANCE,
        source,
        image(prop("source", **{"$ref": "ImageSource"}), selected, appearanceContext=["selectable"]),
    )

    assert report(*contracts) == []
    assert list(check_refs(repo(*contracts))) == []


def test_name_and_unused_helper() -> None:
    assert report((SOURCE, {"name": "Source", "type": "enum", "values": []})) == [
        "name «Source» не совпадает с именем файла",
        "вспомогательное определение, на которое никто не ссылается",
    ]


def test_ref_format_and_target() -> None:
    nested = {"oneOf": [{"$ref": "size"}, {"$ref": "Lost"}]}

    assert [str(problem) for problem in check_refs(repo((SIZE, nested)))] == [
        (
            f"{SIZE}: $ref «size»: имя контракта или идентификатор <слой>/<сущность>/<Имя> "
            "(docs/project/contracts/format.md, «Ссылки на другие контракты»)"
        ),
        f"{SIZE}: $ref «Lost»: контракт не найден",
    ]


def test_refs_of_models_not_checked() -> None:
    model = {Path("screens/home.json"): {"$ref": "Lost"}, Path("schemas/a.schema.json"): {"$ref": "#/$defs/a"}}

    assert list(check_refs(Repo(json=model))) == []


def test_cycle_without_base() -> None:
    contracts = repo(size(prop("child", type="array", items={"$ref": "Size"})))

    assert [str(problem) for problem in check_reference_cycles(contracts)] == [
        (
            f"{SIZE}: цикл ссылок без базовой модели: foundation/size/Size → foundation/size/Size "
            "(docs/project/contracts/format.md, «Ссылки на другие контракты»)"
        )
    ]


def test_cycle_through_base() -> None:
    base = (COMPONENT[0], {"type": "base", "properties": [prop("child", **{"$ref": "foundation/size/Size"})]})

    assert list(check_reference_cycles(repo(base, size(prop("owner", **{"$ref": "core/component/Component"}))))) == []


def test_unique_variants_only_for_one_of() -> None:
    assert report(size(prop("tags", type="array", items={"type": "string"}, uniqueVariants=True))) == [
        "«tags»: uniqueVariants только у массива элементов oneOf (docs/project/contracts/format.md, «Массивы»)"
    ]


@pytest.mark.parametrize(
    ("other", "message"),
    [
        (prop("c", type="string"), f"«a»: defaultsTo — соседнее свойство этого объекта {PROPERTIES}"),
        (
            prop("b", required=False, type="string"),
            f"«a»: defaultsTo ссылается только на обязательное свойство {PROPERTIES}",
        ),
        (
            prop("b", type="integer"),
            "«a»: тип не совпадает с типом «b» (defaultsTo, docs/project/contracts/format.md, «Свойства»)",
        ),
    ],
)
def test_defaults_to(other: dict, message: str) -> None:
    assert report(size(prop("a", type="string", defaultsTo="b"), other)) == [message]


def test_defaults_to_chain() -> None:
    first, second = prop("a", type="string", defaultsTo="b"), prop("b", type="string", defaultsTo="c")

    assert report(size(first, second, prop("c", type="string"))) == [
        f"«a»: defaultsTo ссылается на «b» с defaultsTo — цепочек нет {PROPERTIES}"
    ]


def test_default_not_allowed() -> None:
    assert report(
        COMPONENT,
        size(prop("a", type="payload", default={}), prop("b", default={}, **{"$ref": "core/component/Component"})),
    ) == [f"«{name}»: default не указывается у array, ссылки на base и payload {PROPERTIES}" for name in ("a", "b")]


def test_default_of_wrong_type() -> None:
    assert report(size(prop("a", type="integer", default="s"))) == ["«a».default: 's' — не integer"]


def test_property_repeated() -> None:
    assert report(size(prop("a", type="string"), prop("a", type="string"))) == [
        "свойство «a» встречается больше одного раза (с учётом свойств базовой модели)"
    ]


def test_inline_only_for_enum() -> None:
    source = (SOURCE, {"type": "object", "properties": []})
    one_of = (SIZE, {"type": "oneOf", "oneOf": [{"$ref": "components/image/ImageSource", "inline": True}]})

    assert report(source, one_of) == [
        (
            "«components/image/ImageSource»: inline ссылается только на enum "
            "(docs/project/contracts/format.md, «Композиция типов»)"
        )
    ]


def test_variant_repeated() -> None:
    assert report((SIZE, {"type": "enum", "values": [{"name": "m"}, {"name": "m"}]})) == [
        "вариант «m» после разворачивания встречается больше одного раза"
    ]


def test_hints_of_wrong_type() -> None:
    one_of = (SIZE, {"type": "oneOf", "oneOf": [{"name": "fixed", "type": "integer", "sample": "s"}]})

    assert report(size(prop("a", type="string", sample=1), sample={})) == [
        "sample: нет обязательного поля «a»",
        "«a».sample: 1 — не string",
    ]
    assert report(one_of) == ["«fixed».sample: 's' — не integer"]


def test_component_without_extends() -> None:
    assert report((IMAGE, {"type": "object", "properties": []})) == [
        f"публичный контракт components/ указывает extends и appearanceContext {COMPONENTS}"
    ]


def test_extends_outside_components() -> None:
    assert report(COMPONENT, APPEARANCE, size(extends="core/component/Component", appearanceContext=["plain"])) == [
        f"extends допустим только у публичных контрактов components/ {COMPONENTS}"
    ]


def test_extends_not_base_and_unknown_context() -> None:
    assert report(image(extends="core/appearance/Appearance", appearanceContext=["glass"]), APPEARANCE) == [
        f"extends ссылается только на контракт типа base {COMPONENTS}",
        "appearanceContext: «glass» — не вариант Appearance",
    ]


def test_selectable_needs_selected() -> None:
    assert report(COMPONENT, APPEARANCE, image(appearanceContext=["selectable"])) == [
        "при контексте selectable нужно обязательное свойство selected типа boolean"
    ]
````

- [x] 2. Минимальный код

Создать `tools/validation/check_contracts.py`:

````python
"""Проверки контрактов: ссылки, типы свойств, варианты, компоненты (docs/project/contracts/format.md)."""

import re
from collections.abc import Iterator
from pathlib import Path

from contracts import (
    APPEARANCE,
    ROOT,
    Contract,
    Registry,
    id_path,
    is_element,
    is_preset,
    is_sample,
    is_screen,
    ref_id,
)
from validation.problem import Problem
from validation.repeats import cycles, duplicates
from validation.repo import Json, Repo, contract_path

# Ссылка: имя контракта в своей сущности или теме либо идентификатор
# (docs/project/contracts/format.md, «Ссылки на другие контракты»).
REF = re.compile(r"([a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/)?[A-Z][A-Za-z0-9]*")


def check_refs(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что ссылки `$ref` и `extends` записаны верно и ведут на существующий контракт.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки ссылок.
    """
    for path, key, ref in _refs(repo):
        if not REF.fullmatch(ref):
            yield Problem(
                path,
                f"{key} «{ref}»: имя контракта или идентификатор <слой>/<сущность>/<Имя> "
                "(docs/project/contracts/format.md, «Ссылки на другие контракты»)",
            )
        elif id_path(ref_id(ROOT / path, ref), repo.files) is None:
            yield Problem(path, f"{key} «{ref}»: контракт не найден")


def check_reference_cycles(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что цикл ссылок контрактов проходит через базовую модель; `extends` ссылкой не считается.

    Args:
        repo: Содержимое репозитория.

    Yields:
        По ошибке на цикл без базовой модели.
    """
    graph = {}
    for contract in repo.registry:
        if contract.type != "base":
            refs = [prop.get("$ref") or prop.get("items", {}).get("$ref") for prop in _properties(contract)]
            refs += [element.get("$ref") for element in contract.data.get("oneOf", [])]
            targets = [repo.registry.resolve(contract, ref) for ref in refs]
            graph[contract.id] = {target.id for target in targets if target and target.type != "base"}
    for cycle in cycles(graph):
        yield Problem(
            contract_path(repo.registry.by_id[cycle[0]]),
            f"цикл ссылок без базовой модели: {' → '.join(cycle)} "
            "(docs/project/contracts/format.md, «Ссылки на другие контракты»)",
        )


def check_contracts(repo: Repo) -> Iterator[Problem]:
    """Проверяет каждый контракт: имя, использование, свойства, варианты, подсказки `sample` и правила компонента.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки контрактов.
    """
    referenced = {ref_id(ROOT / path, ref) for path, _, ref in _refs(repo) if REF.fullmatch(ref)}
    for contract in repo.registry:
        if contract.name != contract.path.stem:
            yield Problem(contract_path(contract), f"name «{contract.name}» не совпадает с именем файла")
        if contract.kind == "helper" and contract.id not in referenced:
            yield Problem(contract_path(contract), "вспомогательное определение, на которое никто не ссылается")
        for message in (
            *_property_messages(repo.registry, contract),
            *_variant_messages(repo.registry, contract),
            *_hint_messages(repo.registry, contract),
            *_component_messages(repo.registry, contract),
        ):
            yield Problem(contract_path(contract), message)


def _refs(repo: Repo) -> Iterator[tuple[Path, str, str]]:
    for path, data in repo.json.items():
        file = ROOT / path
        if path.name.endswith(".schema.json") or any(
            skipped(file) for skipped in (is_sample, is_screen, is_element, is_preset)
        ):
            continue
        for node in _walk(data):
            for key in ("$ref", "extends"):
                if isinstance(node.get(key), str):
                    yield path, key, node[key]


def _walk(node: Json) -> Iterator[dict[str, Json]]:
    if isinstance(node, dict):
        yield node
        for value in node.values():
            yield from _walk(value)
    elif isinstance(node, list):
        for value in node:
            yield from _walk(value)


def _properties(contract: Contract) -> list[dict[str, Json]]:
    return contract.data.get("properties", [])


def _property_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    for prop in _properties(contract):
        if prop.get("uniqueVariants"):
            target = registry.resolve(contract, prop["items"].get("$ref"))
            if target is None or target.type != "oneOf":
                yield (
                    f"«{prop['name']}»: uniqueVariants только у массива элементов oneOf "
                    "(docs/project/contracts/format.md, «Массивы»)"
                )
        if "defaultsTo" in prop:
            yield from _defaults_to_messages(registry, contract, prop)
        if "default" in prop:
            yield from _default_messages(registry, contract, prop)
    for name in duplicates(prop["name"] for prop in registry.properties(contract)):
        yield f"свойство «{name}» встречается больше одного раза (с учётом свойств базовой модели)"


def _defaults_to_messages(registry: Registry, contract: Contract, prop: dict[str, Json]) -> Iterator[str]:
    where = "(docs/project/contracts/format.md, «Свойства»)"
    other = next((item for item in _properties(contract) if item["name"] == prop["defaultsTo"]), None)
    if other is None or other is prop:
        yield f"«{prop['name']}»: defaultsTo — соседнее свойство этого объекта {where}"
    elif not other["required"]:
        yield f"«{prop['name']}»: defaultsTo ссылается только на обязательное свойство {where}"
    elif "defaultsTo" in other:
        yield f"«{prop['name']}»: defaultsTo ссылается на «{other['name']}» с defaultsTo — цепочек нет {where}"
    elif _kind(registry, contract, prop) != _kind(registry, contract, other):
        yield (
            f"«{prop['name']}»: тип не совпадает с типом «{other['name']}» "
            "(defaultsTo, docs/project/contracts/format.md, «Свойства»)"
        )


def _kind(registry: Registry, contract: Contract, prop: dict[str, Json]) -> tuple:
    return prop.get("type"), prop.get("items"), registry.resolve(contract, prop.get("$ref"))


def _default_messages(registry: Registry, contract: Contract, prop: dict[str, Json]) -> Iterator[str]:
    target = registry.resolve(contract, prop.get("$ref"))
    if prop.get("type") in ("array", "payload") or (target is not None and target.type == "base"):
        yield (
            f"«{prop['name']}»: default не указывается у array, ссылки на base и payload "
            "(docs/project/contracts/format.md, «Свойства»)"
        )
    else:
        yield from registry.property_value_errors(contract, prop, prop["default"], f"«{prop['name']}».default")


def _variant_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    for element in contract.data.get("oneOf", []):
        target = registry.resolve(contract, element.get("$ref"))
        if element.get("inline") and target and target.type != "enum":
            yield (
                f"«{element['$ref']}»: inline ссылается только на enum "
                "(docs/project/contracts/format.md, «Композиция типов»)"
            )
    for name in duplicates(variant.name for variant in registry.variants(contract)):
        yield f"вариант «{name}» после разворачивания встречается больше одного раза"


def _hint_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    """Подсказки `sample` — допустимые значения своего типа (docs/project/contracts/files.md, «Образцы»)."""
    if "sample" in contract.data:
        yield from registry.value_errors(contract.data["sample"], contract, "sample")
    for prop in _properties(contract):
        if "sample" in prop:
            yield from registry.property_value_errors(contract, prop, prop["sample"], f"«{prop['name']}».sample")
    for element in contract.data.get("oneOf", []):
        if "sample" in element:
            yield from registry.value_errors(element["sample"], element["type"], f"«{element['name']}».sample")


def _component_messages(registry: Registry, contract: Contract) -> Iterator[str]:
    where = "(docs/project/contracts/format.md, «Компоненты и базовая модель»)"
    is_component = contract.kind == "public" and contract.layer == "components"
    if "extends" not in contract.data:
        if is_component:
            yield f"публичный контракт components/ указывает extends и appearanceContext {where}"
        return
    if not is_component:
        yield f"extends допустим только у публичных контрактов components/ {where}"
    if registry.base(contract) is None:
        yield f"extends ссылается только на контракт типа base {where}"
    appearance = registry.by_id.get(APPEARANCE)
    allowed = {variant.name for variant in registry.variants(appearance)} if appearance else set()
    for name in contract.data["appearanceContext"]:
        if name not in allowed:
            yield f"appearanceContext: «{name}» — не вариант Appearance"
    if "selectable" in contract.data["appearanceContext"]:
        selected = next((prop for prop in _properties(contract) if prop["name"] == "selected"), None)
        if not selected or selected.get("type") != "boolean" or not selected["required"]:
            yield "при контексте selectable нужно обязательное свойство selected типа boolean"
````

Изменить `tools/contracts.py`:

````diff
@@
 import re
 from collections import Counter
+from collections.abc import Collection
 from dataclasses import dataclass
 from pathlib import Path
@@
 
 
-def id_path(ident):  # noqa: ANN001, ANN201
-    """Файл контракта по идентификатору или None: в корне сущности, в её definitions/ или вне contracts/."""
-    *where, name = ident.split("/")
+def id_path(ident: str, files: Collection[Path]) -> Path | None:
+    """Находит файл контракта: в корне сущности, в её definitions/ или вне contracts/.
+
+    Args:
+        ident: Идентификатор `<слой>/<сущность>/<Имя>`.
+        files: Файлы репозитория, пути от его корня.
+
+    Returns:
+        Путь от корня репозитория или None, если файла нет.
+    """
+    folder, _, name = ident.rpartition("/")
     candidates = (
-        [
-            CONTRACTS.joinpath(*where, f"{name}.json"),
-            CONTRACTS.joinpath(*where, DEFINITIONS, f"{name}.json"),
-            ROOT.joinpath(*where, f"{name}.json"),
-        ]
-        if len(where) == 2  # noqa: PLR2004
-        else []
+        Path("contracts", folder, f"{name}.json"),
+        Path("contracts", folder, DEFINITIONS, f"{name}.json"),
+        Path(folder, f"{name}.json"),
     )
-    return next((p for p in candidates if p.is_file() and is_contract(p)), None)
+    return next((path for path in candidates if path in files and is_contract(ROOT / path)), None)
````

Изменить `tools/validate.py`. Сначала удалить вместе с комментариями над ними:

- функции: `check_refs`, `cycles`, `check_sample_hints`, `check_types`, `check_reference_cycles`, `check_component`

Затем (дифф — к файлу после удаления и `ruff format`):

````diff
@@
 import idea
 from contracts import (
-    APPEARANCE,
     COMPONENT,
     CONTRACTS,
@@
     fill,
     has_default,
-    id_path,
     is_element,
     is_preset,
@@
 )
 from samples import dumps, generate, render, required_samples
+from validation.check_contracts import check_contracts, check_reference_cycles, check_refs
 from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
 from validation.check_releases import check_checklist, check_release_versions
@@
 # Все проверки tools/validation/: проверку, забытую здесь, находит tests/test_validate.py.
 CHECKS = (
+    check_refs,
+    check_reference_cycles,
+    check_contracts,
     check_release_versions,
     check_checklist,
@@
         and not any(match(path) for match in (is_sample, is_screen, is_element, is_preset))
     }
-    for path, data in linked.items():
-        check_refs(path, data)
     check_files(registry, {ref for path, data in linked.items() for ref in refs(path, data)})
-    check_reference_cycles(registry)
     for contract in registry:
         check_figma_unrepresentable(registry, contract)
-        check_types(registry, contract)
-        check_sample_hints(registry, contract)
-        check_component(registry, contract)
     for path, data in values.items():
         check_values(registry, values, path, data)
````

Изменить `.coveragerc` (замер `pytest` другой — поставить его с округлением вниз и сообщить):

````diff
@@
 
 [report]
-fail_under = 39
+fail_under = 46
 # Скрипты в папках без __init__.py (PY-LINT-3): без этой строки непокрытый скрипт не попадает в отчёт.
 include_namespace_packages = True
````

- [x] 3. Запустить `pytest tests/test_check_contracts.py --no-cov` — `21 passed`
- [x] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит «Проверки контрактов вынесены в модуль» — тест и код вместе

### Задача 7: Значения — функции от `Repo`

В `Repo` появляются `values` и `svg`.

- Создать: `tools/validation/check_values.py` — Проверки файлов значений и тем (docs/project/contracts/values.md)
- Изменить: `tools/validation/repo.py` — содержимое репозитория для проверок
- Изменить: `tools/validation/load.py` — чтение диска и структура по схемам
- Изменить: `tools/validate.py` — новые проверки в `CHECKS`, старые удалены
- Создать: `tests/test_check_values.py` — каждое сообщение модуля
- Изменить: `tests/test_load.py` — чтение, раскладка, структура
- Изменить: `.coveragerc` — порог покрытия по замеру

- [x] 1. Тест

Создать `tests/test_check_values.py`:

````python
from pathlib import Path

import pytest

from contracts import ROOT, Contract, Registry
from validation.check_values import check_themes, check_values
from validation.repo import Repo

SIZE = Path("themes/default/Size.values.json")
DARK_SIZE = Path("themes/dark/Size.values.json")
PALETTE = Path("themes/default/Palette.values.json")
ICON = Path("themes/default/Icon.values.json")
SVG = Path("themes/default/icons/check.svg")
VALUES_DOC = "docs/project/contracts/values.md"


def enum(path: str, *names: str) -> Contract:
    data = {"name": Path(path).stem, "type": "enum", "values": [{"name": name} for name in names]}
    return Contract(ROOT / path, data)


REGISTRY = Registry(
    [
        enum("contracts/foundation/size/Size.json", "m"),
        enum("contracts/foundation/size/definitions/SizeScale.json", "m"),
        enum("themes/default/Palette.json", "blue", "green"),
        enum("contracts/foundation/icon/Icon.json", "check"),
        Contract(
            ROOT / "contracts/foundation/icon/definitions/IconValue.json",
            {
                "name": "IconValue",
                "type": "object",
                "properties": [{"name": "source", "type": "string", "required": True}],
            },
        ),
    ]
)


def values(ref: str, modes: dict[str, dict], kind: object = "integer") -> dict:
    return {"$ref": ref, "valueType": kind, "modes": [{"name": name, "values": v} for name, v in modes.items()]}


def size(value: object = 24, **changes: object) -> dict:
    return values("foundation/size/Size", {"light": {"m": value}}) | changes


def palette(blue: object, green: object = 2, **changes: object) -> dict:
    return values("Palette", {"light": {"blue": blue, "green": green}}) | changes


def alias(value: str) -> dict:
    return {"$ref": "themes/default/Palette", "value": value}


def report(files: dict[Path, dict], svg: str | None = None) -> list[str]:
    drawings = {} if svg is None else {SVG: svg}
    repo = Repo(files=frozenset(files.keys() | drawings.keys()), registry=REGISTRY, values=files, svg=drawings)
    return [str(problem) for problem in check_values(repo)]


def icon_report(svg: str | None) -> list[str]:
    data = values(
        "foundation/icon/Icon",
        {"light": {"check": {"source": "icons/check.svg"}}},
        {"$ref": "foundation/icon/IconValue"},
    )
    return [line.removeprefix(f"{ICON}: режим «light»: «check»: ") for line in report({ICON: data}, svg)]


def test_valid_values() -> None:
    assert report({SIZE: size(alias("blue")), PALETTE: palette(alias("green"))}) == []
    assert icon_report('<svg viewBox="0 0 24 24"><path fill="#000" style="stroke: none"/></svg>') == []


def test_unknown_contract_reported_by_refs() -> None:
    assert report({SIZE: values("foundation/lost/Lost", {"light": {}})}) == []


def test_location() -> None:
    folder = f"файл значений Size располагается в каталоге темы ({VALUES_DOC}, «Файл значений»)"

    assert report({Path("themes/Size.values.json"): size()}) == [f"themes/Size.values.json: {folder}"]
    assert report({Path("themes/default/Other.values.json"): size()}) == [f"themes/default/Other.values.json: {folder}"]


def test_internal_values_next_to_contract() -> None:
    path = Path("themes/dark/Palette.values.json")

    assert report({path: palette(1) | {"$ref": "themes/default/Palette"}}) == [
        (
            f"{path}: файл значений Palette располагается в каталоге темы рядом с контрактом "
            f"({VALUES_DOC}, «Файл значений»)"
        )
    ]


def test_helper_has_no_values() -> None:
    path = Path("themes/default/SizeScale.values.json")

    assert report({path: size() | {"$ref": "foundation/size/SizeScale"}}) == [
        f"{path}: $ref на вспомогательное определение SizeScale, а не на публичный или внутренний контракт"
    ]


def test_value_type_is_object() -> None:
    assert report({SIZE: size(valueType={"$ref": "foundation/icon/Icon"})}) == [
        f"{SIZE}: valueType ссылается на Icon типа enum, а не object"
    ]


def test_modes() -> None:
    data = size()
    data["modes"] = [{"name": "light", "values": {}}, {"name": "light", "values": {"m": 1, "xl": 2}}]

    assert report({SIZE: data}) == [
        f"{SIZE}: режим «light» встречается больше одного раза",
        f"{SIZE}: режим «light»: нет величин вариантов m",
        f"{SIZE}: режим «light»: не варианты без данных Size: xl",
    ]


def test_value_of_wrong_type() -> None:
    assert report({SIZE: size("big")}) == [f"{SIZE}: режим «light»: m: 'big' — не integer"]


@pytest.mark.parametrize(
    ("colors", "message"),
    [
        ({}, f"нет файла значений {PALETTE}"),
        ({PALETTE: palette("#000000", "#FFFFFF", valueType="color")}, "valueType цели алиаса ({where}) отличается"),
        ({PALETTE: palette(1) | {"modes": [{"name": "light", "values": {}}]}}, "нет варианта «blue» в {where}"),
        ({PALETTE: palette(alias("green"), alias("blue"))}, "циклическая ссылка алиасов через {where}"),
    ],
)
def test_alias(colors: dict[Path, dict], message: str) -> None:
    expected = f"{SIZE}: режим «light»: «m»: " + message.replace("{where}", f"{PALETTE}, режим «light»")

    assert expected in report({SIZE: size(alias("blue"))} | colors)


def test_alias_to_unknown_contract_reported_by_refs() -> None:
    assert report({SIZE: size({"$ref": "foundation/lost/Lost", "value": "m"})}) == []


def test_alias_without_mode_uses_first() -> None:
    dark = size(alias("blue"))
    dark["modes"][0]["name"] = "dark"

    assert report({DARK_SIZE: dark, PALETTE: palette(1)}) == []


def test_alias_falls_back_to_default_theme() -> None:
    data = palette({"$ref": "foundation/size/Size", "value": "m"})

    assert report({PALETTE: data, SIZE: size()}) == []


def test_resource_missing() -> None:
    assert icon_report(None) == ["нет файла icons/check.svg"]


def test_icon_drawing() -> None:
    svg = (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 16"><image/><linearGradient/>'
        '<path fill="red" style="stroke:blue"/></svg>'
    )

    assert icon_report(svg) == [
        f"icons/check.svg: {message}"
        for message in (
            "viewBox «0 0 24 16» не квадратный",
            "растровая вставка <image>",
            "заливка <linearGradient>: рисунок символа одноцветный",
            "несколько цветов: blue, red",
        )
    ]


def test_broken_svg() -> None:
    assert icon_report("<svg>") == ["icons/check.svg: некорректный SVG: no element found: line 1, column 5"]


def test_default_theme_has_all_foundation_values() -> None:
    problems = check_themes(Repo(registry=REGISTRY, values={ICON: values("foundation/icon/Icon", {})}))

    assert [str(problem) for problem in problems] == [
        f"contracts/foundation/size/Size.json: нет файла значений в теме default ({VALUES_DOC}, «Темы»)"
    ]


def test_theme_has_modes_of_default() -> None:
    default = values("foundation/size/Size", {"light": {}, "dark": {}})
    found = {SIZE: default, DARK_SIZE: size(), Path("themes/dark/New.values.json"): size()}

    assert [str(problem) for problem in check_themes(Repo(values=found))] == [
        f"{DARK_SIZE}: нет режимов темы default: dark ({VALUES_DOC}, «Темы»)"
    ]
````

Изменить `tests/test_load.py`:

````diff
@@
 
     assert report(root)[0].startswith("figma/releaseChecklist.json: некорректный JSON: 'utf-8' codec")
+
+
+def test_text_not_utf8_reported(root: Path) -> None:
+    (root / "themes").mkdir()
+    (root / "themes/plus.svg").write_bytes(b"\xff")
+
+    repo, problems = load(root)
+
+    assert str(problems[0]).startswith("themes/plus.svg: файл не в UTF-8: 'utf-8' codec")
+    assert repo.svg == {}
````

- [x] 2. Минимальный код

Создать `tools/validation/check_values.py`:

````python
"""Проверки файлов значений и тем (docs/project/contracts/values.md)."""

from collections.abc import Iterator
from dataclasses import dataclass
from pathlib import Path
from xml.etree import ElementTree as ET

from contracts import ROOT, THEMES, Contract, ref_id
from validation.problem import Problem
from validation.repeats import duplicates
from validation.repo import Json, Repo, contract_path

THEMES_DIR = THEMES.relative_to(ROOT)
DEFAULT_THEME = THEMES_DIR / "default"
# Символы: рисунки в теме проверяются как одноцветные SVG (foundation Icon, README).
ICON = "foundation/icon/Icon"
SVG_PAINTS = ("fill", "stroke", "stop-color", "color")
SVG_NO_PAINT = {"none", "currentcolor", "inherit", "transparent"}
SVG_GRADIENTS = {"linearGradient", "radialGradient", "pattern"}


@dataclass(frozen=True)
class _Place:
    """Величина в файле значений."""

    path: Path
    mode: str
    key: str

    def __str__(self) -> str:
        return f"режим «{self.mode}»: «{self.key}»"


def check_values(repo: Repo) -> Iterator[Problem]:
    """Проверяет файлы значений: расположение, режимы, величины вариантов, алиасы и файлы ресурсов.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки файлов значений.
    """
    for path, data in repo.values.items():
        target = repo.registry.by_id.get(ref_id(ROOT / path, data["$ref"]))
        if target is None:
            continue
        for message in _location_messages(path, target):
            yield Problem(path, message)
        kind = _value_type(repo, path)
        if isinstance(kind, Contract) and kind.type != "object":
            yield Problem(path, f"valueType ссылается на {kind.name} типа {kind.type}, а не object")
            continue
        for message in (*_mode_messages(repo, target, data), *_value_messages(repo, path, target)):
            yield Problem(path, message)


def check_themes(repo: Repo) -> Iterator[Problem]:
    """Проверяет темы: в default есть все величины foundation, в остальных — все режимы default.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки тем.
    """
    for contract in repo.registry:
        is_foundation = contract.kind == "public" and contract.layer == "foundation"
        if is_foundation and DEFAULT_THEME / f"{contract.name}.values.json" not in repo.values:
            yield Problem(
                contract_path(contract), "нет файла значений в теме default (docs/project/contracts/values.md, «Темы»)"
            )
    for path, data in repo.values.items():
        base = repo.values.get(DEFAULT_THEME / path.name)
        if path.parent.parent != THEMES_DIR or base is None:
            continue
        names = {mode["name"] for mode in data["modes"]}
        missing = [mode["name"] for mode in base["modes"] if mode["name"] not in names]
        if missing:
            yield Problem(
                path, f"нет режимов темы default: {', '.join(missing)} (docs/project/contracts/values.md, «Темы»)"
            )


def _location_messages(path: Path, target: Contract) -> Iterator[str]:
    if target.kind == "helper":
        yield f"$ref на вспомогательное определение {target.name}, а не на публичный или внутренний контракт"
    internal = target.kind == "internal"
    folder = contract_path(target).parent if internal else path.parent
    outside = target.kind == "public" and path.parent.parent != THEMES_DIR
    if path != folder / f"{target.name}.values.json" or outside:
        yield (
            f"файл значений {target.name} располагается в каталоге темы{' рядом с контрактом' if internal else ''} "
            "(docs/project/contracts/values.md, «Файл значений»)"
        )


def _mode_messages(repo: Repo, target: Contract, data: dict[str, Json]) -> Iterator[str]:
    keys = {variant.name for variant in repo.registry.variants(target) if not variant.has_data}
    for name in duplicates(mode["name"] for mode in data["modes"]):
        yield f"режим «{name}» встречается больше одного раза"
    for mode in data["modes"]:
        present = mode["values"].keys()
        if keys - present:
            yield f"режим «{mode['name']}»: нет величин вариантов {', '.join(sorted(keys - present))}"
        if present - keys:
            extra = ", ".join(sorted(present - keys))
            yield f"режим «{mode['name']}»: не варианты без данных {target.name}: {extra}"


def _value_messages(repo: Repo, path: Path, target: Contract) -> Iterator[str]:
    kind = _value_type(repo, path)
    for mode in repo.values[path]["modes"]:
        for key, value in mode["values"].items():
            place = _Place(path, mode["name"], key)
            if isinstance(value, dict) and "$ref" in value:
                yield from _alias_messages(repo, place, value)
            elif kind is not None:
                for message in repo.registry.value_errors(value, kind, key):
                    yield f"режим «{mode['name']}»: {message}"
                if isinstance(value, dict) and isinstance(value.get("source"), str):
                    yield from _resource_messages(repo, place, value["source"], is_icon=target.id == ICON)


def _alias_messages(repo: Repo, place: _Place, alias: dict[str, str]) -> Iterator[str]:
    """Идёт по алиасам до величины: цель есть, тип тот же, цикла нет (docs/project/contracts/values.md, «Алиасы»)."""
    path, kind, seen = place.path, _value_type(repo, place.path), set()
    while isinstance(alias, dict) and "$ref" in alias:
        target = repo.registry.by_id.get(ref_id(ROOT / path, alias["$ref"]))
        if target is None:
            return
        path = _values_file(repo, path, target)
        if path not in repo.values:
            yield f"{place}: нет файла значений {path.as_posix()}"
            return
        modes = repo.values[path]["modes"]
        mode = next((mode for mode in modes if mode["name"] == place.mode), modes[0])
        where = f"{path.as_posix()}, режим «{mode['name']}»"
        step = (path, mode["name"], alias["value"])
        problem = None
        if step in seen:
            problem = f"циклическая ссылка алиасов через {where}"
        elif _value_type(repo, path) != kind:
            problem = f"valueType цели алиаса ({where}) отличается"
        elif alias["value"] not in mode["values"]:
            problem = f"нет варианта «{alias['value']}» в {where}"
        if problem:
            yield f"{place}: {problem}"
            return
        seen.add(step)
        alias = mode["values"][alias["value"]]


def _resource_messages(repo: Repo, place: _Place, source: str, *, is_icon: bool) -> Iterator[str]:
    file = place.path.parent / source
    if file not in repo.files:
        yield f"{place}: нет файла {source}"
    elif is_icon and file in repo.svg:
        for problem in _svg_messages(repo.svg[file]):
            yield f"{place}: {source}: {problem}"


def _svg_messages(text: str) -> Iterator[str]:
    try:
        root = ET.fromstring(text)  # noqa: S314 рисунки темы лежат в репозитории, чужих нет
    except ET.ParseError as e:
        yield f"некорректный SVG: {e}"
        return
    box = (root.get("viewBox") or "").replace(",", " ").split()
    if len(box) != len(("x", "y", "width", "height")) or box[2] != box[3]:
        yield f"viewBox «{root.get('viewBox')}» не квадратный"
    tags = {node.tag.rsplit("}", 1)[-1] for node in root.iter()}
    if "image" in tags:
        yield "растровая вставка <image>"
    for tag in sorted(tags & SVG_GRADIENTS):
        yield f"заливка <{tag}>: рисунок символа одноцветный"
    colors = {color for node in root.iter() for color in _colors(node)}
    if len(colors) > 1:
        yield f"несколько цветов: {', '.join(sorted(colors))}"


def _colors(node: ET.Element) -> Iterator[str]:
    pairs = (part.split(":", 1) for part in (node.get("style") or "").split(";") if ":" in part)
    style = {key.strip(): value for key, value in pairs}
    for paint in SVG_PAINTS:
        color = (node.get(paint) or style.get(paint) or "").strip().lower()
        if color and color not in SVG_NO_PAINT:
            yield color


def _value_type(repo: Repo, path: Path) -> str | Contract | None:
    """Возвращает тип величин файла: примитивный тип или контракт; None — ссылка не разрешилась."""
    kind = repo.values[path]["valueType"]
    return kind if isinstance(kind, str) else repo.registry.by_id.get(ref_id(ROOT / path, kind["$ref"]))


def _values_file(repo: Repo, theme_file: Path, target: Contract) -> Path:
    name = f"{target.name}.values.json"
    if target.kind == "internal":
        return contract_path(target).with_name(name)
    own = theme_file.parent / name
    return own if own in repo.files else DEFAULT_THEME / name
````

Изменить `tools/validation/repo.py`:

````diff
@@
         checklist: Чеклист готовности; None — файла нет или он битый.
         presets: Описания пресетов с верной структурой.
+        values: Файлы значений с верной структурой.
+        svg: Текст рисунков SVG.
     """
 
@@
     checklist: Json = None
     presets: dict[Path, Json] = field(default_factory=dict)
+    values: dict[Path, Json] = field(default_factory=dict)
+    svg: dict[Path, str] = field(default_factory=dict)
````

Изменить `tools/validation/load.py`:

````diff
@@
 
 import json
-from collections.abc import Iterator
+from collections.abc import Iterable, Iterator
 from pathlib import Path
 
@@
 CHECKLIST_SCHEMA = Path("schemas/releaseChecklist.schema.json")
 PRESET_SCHEMA = Path("schemas/preset.schema.json")
+VALUES_SCHEMA = Path("schemas/values.schema.json")
 CHECKLIST_FILE = CHECKLIST.relative_to(ROOT)
 
@@
     checklist = {path: value for path, value in data.items() if path == CHECKLIST_FILE}
     presets = {path: value for path, value in data.items() if is_preset(ROOT / path)}
+    values = {path: value for path, value in data.items() if path.name.endswith(".values.json")}
     repo = Repo(
         files=files,
@@
         checklist=_valid(checklist, CHECKLIST_SCHEMA, data, problems).get(CHECKLIST_FILE),
         presets=_valid(presets, PRESET_SCHEMA, data, problems),
+        values=_valid(values, VALUES_SCHEMA, data, problems),
+        svg=_texts(root, (path for path in files if path.suffix == ".svg"), problems),
     )
     return repo, problems
@@
         else:
             yield path
+
+
+def _texts(root: Path, paths: Iterable[Path], problems: list[Problem]) -> dict[Path, str]:
+    texts = {}
+    for path in sorted(paths):
+        try:
+            texts[path] = (root / path).read_text(encoding="utf-8")
+        except UnicodeDecodeError as e:
+            problems.append(Problem(path, f"файл не в UTF-8: {e}"))
+    return texts
````

Изменить `tools/validate.py`. Сначала удалить вместе с комментариями над ними:

- функции: `check_structure`, `value_type`, `values_file`, `check_values`, `check_resource`, `svg_problems`, `check_alias`, `check_themes`
- константы: `VALUES_SCHEMA`, `ICON`, `SVG_PAINTS`, `SVG_NO_PAINT`

Затем (дифф — к файлу после удаления и `ruff format`):

````diff
@@
 import re
 import sys
-from xml.etree import ElementTree  # noqa: ICN001
 
 try:
-    from jsonschema import Draft202012Validator
-    from jsonschema.exceptions import best_match
-except ImportError:
-    sys.exit("Нет пакета jsonschema: python3 -m pip install -r tools/requirements.txt")
+    import jsonschema  # noqa: F401 проверка, что зависимости установлены
+except ImportError as e:
+    sys.exit(f"Нет пакета {e.name}: python3 -m pip install -r tools/requirements.txt")
 
 import idea
@@
     SERVICE_FILES,
     THEMES,
-    Contract,
     fill,
     has_default,
@@
 from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
 from validation.check_releases import check_checklist, check_release_versions
+from validation.check_values import check_themes, check_values
 from validation.load import load
 
@@
     check_release_versions,
     check_checklist,
+    check_values,
+    check_themes,
     check_preset_files,
     check_presets,
@@
     registry = repo.registry
     found = {ROOT / path: data for path, data in repo.json.items()}
-    values = {
-        path: data
-        for path, data in found.items()
-        if path.name.endswith(".values.json") and check_structure(path, data, VALUES_SCHEMA)
-    }
+    values = {ROOT / path: data for path, data in repo.values.items()}
     services = {path: data for path, data in found.items() if path.is_relative_to(CONTRACTS)}
     figma = {path: data for path, data in services.items() if path.name == "figma.json"}
@@
     for contract in registry:
         check_figma_unrepresentable(registry, contract)
-    for path, data in values.items():
-        check_values(registry, values, path, data)
-    check_themes(registry, values)
     check_figma_foundation(registry, values, figma)
     check_figma_components(registry, figma)
````

Изменить `.coveragerc` (замер `pytest` другой — поставить его с округлением вниз и сообщить):

````diff
@@
 
 [report]
-fail_under = 46
+fail_under = 52
 # Скрипты в папках без __init__.py (PY-LINT-3): без этой строки непокрытый скрипт не попадает в отчёт.
 include_namespace_packages = True
````

- [x] 3. Запустить `pytest tests/test_check_values.py tests/test_load.py --no-cov` — `31 passed`
- [x] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит «Проверки значений вынесены в модуль» — тест и код вместе

### Приёмка
- [x] Запустить `pytest` — тесты зелёные, порог `fail_under` пройден
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] В отчёте `pytest` у файлов `tools/validation/` нет непокрытых строк
- [x] В описании PR названы отличия от старого поведения: только порядок строк

## PR 4: раскладку и README проверяет отдельный модуль с тестами
**Объём:** `.coveragerc`, `tests/test_check_layout.py`, `tools/requirements.txt`, `tools/validate.py`, `tools/validation/check_layout.py`, `tools/validation/load.py`, `tools/validation/repo.py`; 7 файлов

### Задача 8: Раскладка и README — функции от `Repo`

README разбирает `markdown-it-py`, а не регулярные выражения. После правки `requirements.txt` запустить `python3 -m pip install -r tools/requirements.txt` — код выхода 0.

- Создать: `tools/validation/check_layout.py` — Проверки раскладки: каталоги contracts/ и themes/, README сущностей, схемы в IDE
- Изменить: `tools/validation/repo.py` — содержимое репозитория для проверок
- Изменить: `tools/validation/load.py` — чтение диска и структура по схемам
- Изменить: `tools/validate.py` — новые проверки в `CHECKS`, старые удалены
- Создать: `tests/test_check_layout.py` — каждое сообщение модуля
- Изменить: `tools/requirements.txt` — зависимости
- Изменить: `.coveragerc` — порог покрытия по замеру

- [x] 1. Тест

Создать `tests/test_check_layout.py`:

````python
from pathlib import Path

import pytest

import idea
from contracts import ROOT, Contract, Registry
from validation.check_layout import (
    README_SECTIONS,
    check_contract_folders,
    check_entities,
    check_ide_schemas,
    check_theme_names,
)
from validation.repo import Repo

ENTITY = "contracts/foundation/size"
README = Path(ENTITY, "README.md")
WHERE = "(docs/project/contracts/files.md, «Структура каталогов»)"
README_WHERE = "(docs/project/contracts/files.md, «README сущности»)"


def files(*paths: str) -> Repo:
    return Repo(files=frozenset(Path(path) for path in paths))


def folders(path: str) -> list[str]:
    return [str(problem) for problem in check_contract_folders(files(path))]


def readme(usage: str, sections: list[str] = README_SECTIONS) -> list[str]:
    text = "# Size\n\n" + "".join(
        f"## {title}\n\n{usage if i == 3 else 'Текст'}\n\n" for i, title in enumerate(sections)
    )
    repo = Repo(files=frozenset({Path(ENTITY, "Size.json"), README}), readmes={README: text})
    return [str(problem) for problem in check_entities(repo)]


def test_valid_folders() -> None:
    names = ("Size.json", "README.md", "figma.json", "definitions/SizeScale.json", "samples/min.json", "demos/all.json")
    repo = files(*(f"{ENTITY}/{name}" for name in names))

    assert list(check_contract_folders(repo)) == []


@pytest.mark.parametrize(
    ("path", "expected"),
    [
        ("contracts/a.md", f"contracts/a.md: в contracts/ только каталоги слоёв {WHERE}"),
        ("contracts/core/a.md", f"contracts/core/a.md: в каталоге слоя только каталоги сущностей {WHERE}"),
        (
            "contracts/themes/size/Size.json",
            "contracts/themes: слой themes не допускается: идентификаторы совпали бы с внутренними контрактами тем "
            + WHERE,
        ),
        (
            f"{ENTITY}/definitions/size.json",
            f"{ENTITY}/definitions/size.json: в definitions/ только файлы <Имя>.json, без вложенных каталогов {WHERE}",
        ),
        (
            f"{ENTITY}/definitions/old/A.json",
            f"{ENTITY}/definitions/old: в definitions/ только файлы <Имя>.json, без вложенных каталогов {WHERE}",
        ),
        (
            f"{ENTITY}/definitions/Size.json",
            f"{ENTITY}/definitions/Size.json: имя совпадает с главным контрактом Size.json {WHERE}",
        ),
        (f"{ENTITY}/samples/a.txt", f"{ENTITY}/samples/a.txt: в samples/ только файлы <имя>.json {WHERE}"),
        (f"{ENTITY}/demos/old/a.json", f"{ENTITY}/demos/old: в demos/ только файлы <имя>.json {WHERE}"),
    ],
)
def test_foreign_path(path: str, expected: str) -> None:
    assert folders(path) == [expected]


@pytest.mark.parametrize("name", ["notes.md", "old/a.json"])
def test_foreign_item_of_entity(name: str) -> None:
    assert folders(f"{ENTITY}/{name}") == [
        (
            f"{ENTITY}/{Path(name).parts[0]}: посторонний файл сущности, допустимы: Size.json, README.md, docs.json, "
            f"figma.json, preview.json, definitions/, demos/, samples/ {WHERE}"
        )
    ]


def test_entity_name_contract_and_readme() -> None:
    assert [
        str(problem) for problem in check_entities(files("contracts/core/Text_Field/figma.json", "contracts/core/a.md"))
    ] == [
        "contracts/core/Text_Field: имя каталога сущности не в lowerCamelCase",
        f"contracts/core/Text_Field: нет главного контракта Text_Field.json {WHERE}",
        f"contracts/core/Text_Field: нет README.md {README_WHERE}",
    ]


def test_readme_sections() -> None:
    assert readme("", ["Назначение", "Примеры"]) == [
        f"{README}: разделы ['Назначение', 'Примеры'], ожидаются {README_SECTIONS} {README_WHERE}"
    ]


def test_heading_inside_code_block_is_not_section() -> None:
    sections = ["Назначение\n\n```md\n## Лишний\n```", *README_SECTIONS[1:]]

    assert readme("Текст", sections) == []


def test_usage_allowed_markdown() -> None:
    assert readme("Абзац с `<b>` и **жирным**.\n\n- пункт [ссылка](a.md)\n  1. вложенный") == []


@pytest.mark.parametrize(
    ("usage", "line", "name"),
    [
        ("| a |\n|---|\n| b |", 17, "таблица"),
        ("```\na\n```", 17, "блок кода"),
        ("    отступ", 17, "блок кода"),
        ("### Ещё", 17, "подзаголовок"),
        ("- > цитата", 17, "цитата"),
        ("Строка\nвторая ![a](a.png)", 18, "картинка"),
        ("<div></div>", 17, "HTML"),
        ("Строка с <b>тегом", 17, "HTML"),
    ],
)
def test_usage_forbidden_markdown(usage: str, line: int, name: str) -> None:
    assert readme(usage) == [
        (
            f"{README}:{line}: {name} в разделе «Рекомендации по использованию» — только абзацы, списки, "
            f"код в строке, жирный и ссылки {README_WHERE}"
        )
    ]


def test_unreadable_readme_not_checked() -> None:
    assert list(check_entities(files(f"{ENTITY}/Size.json", f"{ENTITY}/README.md"))) == []


def test_theme_name() -> None:
    repo = files("themes/default/Size.values.json", "themes/Dark/Size.values.json", "themes/README.md")

    assert [str(problem) for problem in check_theme_names(repo)] == [
        "themes/Dark: имя темы не в lowerCamelCase (docs/project/contracts/values.md, «Темы»)"
    ]


def test_ide_schemas() -> None:
    registry = Registry([Contract(ROOT / ENTITY / "Size.json", {"name": "Size"})])

    assert list(check_ide_schemas(Repo(registry=registry, ide_schemas=idea.json_schemas(registry)))) == []
    assert str(next(check_ide_schemas(Repo(registry=registry)))).startswith(
        ".idea/jsonSchemas.xml: сопоставление схем в IDE устарело: python3 tools/sync.py\n"
    )
````

- [x] 2. Минимальный код

Создать `tools/validation/check_layout.py`:

````python
"""Проверки раскладки: каталоги contracts/ и themes/, README сущностей, схемы в IDE."""

import itertools
import re
from collections.abc import Iterator
from pathlib import Path

from markdown_it import MarkdownIt
from markdown_it.token import Token

import idea
from contracts import DEFINITIONS, DEMOS, ROOT, SERVICE_DIRS, SERVICE_FILES, pascal
from validation.problem import Problem
from validation.repo import Repo
from validation.stale import stale

WHERE = "(docs/project/contracts/files.md, «Структура каталогов»)"
README_WHERE = "(docs/project/contracts/files.md, «README сущности»)"
USAGE_SECTION = "Рекомендации по использованию"
README_SECTIONS = ["Назначение", "Состав", "Варианты", USAGE_SECTION, "Ограничения и открытые вопросы"]
# Разметка, которой нет в подмножестве Markdown раздела «Рекомендации по использованию»: токен markdown-it → название.
USAGE_FORBIDDEN = {
    "table_open": "таблица",
    "fence": "блок кода",
    "code_block": "блок кода",
    "heading_open": "подзаголовок",
    "blockquote_open": "цитата",
    "image": "картинка",
    "html_block": "HTML",
    "html_inline": "HTML",
}
LOWER_CAMEL = re.compile(r"[a-z][A-Za-z0-9]*")
PASCAL = re.compile(r"[A-Z][A-Za-z0-9]*")
LAYER_DEPTH, ENTITY_DEPTH, ITEM_DEPTH = 2, 3, 4  # частей в пути contracts/<слой>/<сущность>/<файл>
MARKDOWN = MarkdownIt("commonmark").enable("table")


def check_contract_folders(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что в contracts/ лежат только слои, сущности и файлы сущностей.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Посторонние файлы и каталоги.
    """
    for path in _folders(repo, "contracts", LAYER_DEPTH):
        if path in repo.files:
            yield Problem(path, f"в contracts/ только каталоги слоёв {WHERE}")
        elif path.name == "themes":
            yield Problem(
                path, f"слой themes не допускается: идентификаторы совпали бы с внутренними контрактами тем {WHERE}"
            )
    for path in _folders(repo, "contracts", ENTITY_DEPTH):
        if path in repo.files:
            yield Problem(path, f"в каталоге слоя только каталоги сущностей {WHERE}")
    for path in _folders(repo, "contracts", ITEM_DEPTH):
        main = f"{pascal(path.parent.name)}.json"
        if path.name not in (SERVICE_FILES | {main} if path in repo.files else SERVICE_DIRS):
            allowed = ", ".join([main, *sorted(SERVICE_FILES), *(f"{name}/" for name in sorted(SERVICE_DIRS))])
            yield Problem(path, f"посторонний файл сущности, допустимы: {allowed} {WHERE}")
    for path in _folders(repo, "contracts", ITEM_DEPTH + 1):
        yield from _service_folder_problems(repo, path)


def check_entities(repo: Repo) -> Iterator[Problem]:
    """Проверяет каждую сущность: имя каталога, главный контракт и README.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки сущностей.
    """
    for entity in _folders(repo, "contracts", ENTITY_DEPTH):
        if entity in repo.files:
            continue
        if not LOWER_CAMEL.fullmatch(entity.name):
            yield Problem(entity, "имя каталога сущности не в lowerCamelCase")
        main = f"{pascal(entity.name)}.json"
        if entity / main not in repo.files:
            yield Problem(entity, f"нет главного контракта {main} {WHERE}")
        readme = entity / "README.md"
        if readme not in repo.files:
            yield Problem(entity, f"нет README.md {README_WHERE}")
        elif readme in repo.readmes:
            yield from _readme_problems(readme, MARKDOWN.parse(repo.readmes[readme]))


def check_theme_names(repo: Repo) -> Iterator[Problem]:
    """Проверяет имена каталогов тем.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Темы с именем не в lowerCamelCase.
    """
    for theme in _folders(repo, "themes", LAYER_DEPTH):
        if theme not in repo.files and not LOWER_CAMEL.fullmatch(theme.name):
            yield Problem(theme, "имя темы не в lowerCamelCase (docs/project/contracts/values.md, «Темы»)")


def check_ide_schemas(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что сопоставление схем в IDE перечисляет все контракты.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибку, если файл устарел.
    """
    expected = idea.json_schemas(repo.registry)
    if repo.ide_schemas != expected:
        yield stale(
            idea.PATH.relative_to(ROOT),
            repo.ide_schemas,
            expected,
            "сопоставление схем в IDE устарело: python3 tools/sync.py",
        )


def _folders(repo: Repo, top: str, depth: int) -> list[Path]:
    """Возвращает файлы и каталоги на глубине depth от корня репозитория внутри top."""
    return sorted(
        {Path(*path.parts[:depth]) for path in repo.files if path.parts[0] == top and len(path.parts) >= depth}
    )


def _service_folder_problems(repo: Repo, path: Path) -> Iterator[Problem]:
    folder, entity = path.parent.name, path.parent.parent.name
    is_json = path in repo.files and path.suffix == ".json"
    if folder == DEFINITIONS:
        if not is_json or not PASCAL.fullmatch(path.stem):
            yield Problem(path, f"в {DEFINITIONS}/ только файлы <Имя>.json, без вложенных каталогов {WHERE}")
        elif path.stem == pascal(entity):
            yield Problem(path, f"имя совпадает с главным контрактом {path.name} {WHERE}")
    elif folder in ("samples", DEMOS) and not is_json:
        yield Problem(path, f"в {folder}/ только файлы <имя>.json {WHERE}")


def _readme_problems(path: Path, tokens: list[Token]) -> Iterator[Problem]:
    titles = {i: tokens[i + 1].content for i, token in enumerate(tokens) if token.tag == "h2" and token.nesting == 1}
    if list(titles.values()) != README_SECTIONS:
        yield Problem(path, f"разделы {list(titles.values())}, ожидаются {README_SECTIONS} {README_WHERE}")
    starts = [*titles, len(tokens)]
    for start, end in itertools.pairwise(starts):
        if titles[start] == USAGE_SECTION:
            yield from _usage_problems(path, tokens[start + 3 : end])  # 3 — токены самого заголовка


def _usage_problems(path: Path, tokens: list[Token]) -> Iterator[Problem]:
    """Находит в разделе разметку, которую плагин не переводит в модели."""
    for token in tokens:
        line = token.map[0] + 1 if token.map else 0
        for part in (token, *(token.children or ())):
            if part.type in ("softbreak", "hardbreak"):
                line += 1
            elif part.type in USAGE_FORBIDDEN:
                yield Problem(
                    path,
                    f"{USAGE_FORBIDDEN[part.type]} в разделе «{USAGE_SECTION}» — только абзацы, списки, "
                    f"код в строке, жирный и ссылки {README_WHERE}",
                    line=line,
                )
````

Изменить `tools/validation/repo.py`:

````diff
@@
         values: Файлы значений с верной структурой.
         svg: Текст рисунков SVG.
+        readmes: Текст файлов README.md.
+        ide_schemas: Текст .idea/jsonSchemas.xml; пустой, если файла нет.
     """
 
@@
     values: dict[Path, Json] = field(default_factory=dict)
     svg: dict[Path, str] = field(default_factory=dict)
+    readmes: dict[Path, str] = field(default_factory=dict)
+    ide_schemas: str = ""
````

Изменить `tools/validation/load.py`:

````diff
@@
 from jsonschema.exceptions import ValidationError, best_match
 
+import idea
 from contracts import CHECKLIST, ROOT, Contract, Registry, is_contract, is_preset, is_skipped
 from samples import dumps
@@
 VALUES_SCHEMA = Path("schemas/values.schema.json")
 CHECKLIST_FILE = CHECKLIST.relative_to(ROOT)
+IDE_SCHEMAS = idea.PATH.relative_to(ROOT)  # скрытый каталог: в Repo.files его нет
 
 
@@
         values=_valid(values, VALUES_SCHEMA, data, problems),
         svg=_texts(root, (path for path in files if path.suffix == ".svg"), problems),
+        readmes=_texts(root, (path for path in files if path.name == "README.md"), problems),
+        ide_schemas=(root / IDE_SCHEMAS).read_text(encoding="utf-8") if (root / IDE_SCHEMAS).is_file() else "",
     )
     return repo, problems
````

Изменить `tools/validate.py`. Сначала удалить вместе с комментариями над ними:

- функции: `walk`, `refs`, `entities`, `check_layout`, `check_files`, `check_usage`, `check_subset`, `check_idea`
- константы: `README_SECTIONS`, `PASCAL`, `REF`, `USAGE_SECTION`, `USAGE_FORBIDDEN`

Затем (дифф — к файлу после удаления и `ruff format`):

````diff
@@
 try:
     import jsonschema  # noqa: F401 проверка, что зависимости установлены
+    import markdown_it  # noqa: F401 проверка, что зависимости установлены
 except ImportError as e:
     sys.exit(f"Нет пакета {e.name}: python3 -m pip install -r tools/requirements.txt")
 
-import idea
 from contracts import (
     COMPONENT,
     CONTRACTS,
-    DEFINITIONS,
     DEMOS,
     FRAMES,
@@
     ROOT,
     SCREENS,
-    SERVICE_DIRS,
-    SERVICE_FILES,
     THEMES,
     fill,
     has_default,
     is_element,
-    is_preset,
-    is_sample,
-    is_screen,
-    pascal,
-    ref_id,
 )
 from samples import dumps, generate, render, required_samples
 from validation.check_contracts import check_contracts, check_reference_cycles, check_refs
+from validation.check_layout import check_contract_folders, check_entities, check_ide_schemas, check_theme_names
 from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
 from validation.check_releases import check_checklist, check_release_versions
@@
 # Все проверки tools/validation/: проверку, забытую здесь, находит tests/test_validate.py.
 CHECKS = (
+    check_contract_folders,
+    check_entities,
+    check_theme_names,
+    check_ide_schemas,
     check_refs,
     check_reference_cycles,
@@
     elements = {path: data for path, data in found.items() if is_element(path)}
     manifests = {path: data for path, data in services.items() if path.name == "docs.json"}
-    linked = {
-        path: data
-        for path, data in found.items()
-        if not path.name.endswith(".schema.json")
-        and not any(match(path) for match in (is_sample, is_screen, is_element, is_preset))
-    }
-    check_files(registry, {ref for path, data in linked.items() for ref in refs(path, data)})
     for contract in registry:
         check_figma_unrepresentable(registry, contract)
@@
     check_samples(registry)
     check_screens(registry)
-    check_idea(registry)
 
     for line in errors:
````

Изменить `tools/requirements.txt`:

````diff
@@
 jsonschema==4.23.0
+markdown-it-py==4.4.0
 pytest==9.2.0
 pytest-cov==7.1.0
````

Изменить `.coveragerc` (замер `pytest` другой — поставить его с округлением вниз и сообщить):

````diff
@@
 
 [report]
-fail_under = 52
+fail_under = 57
 # Скрипты в папках без __init__.py (PY-LINT-3): без этой строки непокрытый скрипт не попадает в отчёт.
 include_namespace_packages = True
````

- [x] 3. Запустить `pytest tests/test_check_layout.py --no-cov` — `26 passed`
- [x] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит «Проверки раскладки и README вынесены в модуль» — тест и код вместе

### Приёмка
- [x] Запустить `pytest` — тесты зелёные, порог `fail_under` пройден
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] В отчёте `pytest` у файлов `tools/validation/` нет непокрытых строк
- [x] В описании PR названы отличия от старого поведения: пустые каталоги не видны: каталоги выводятся из списка файлов; запрещённая разметка README: одна ошибка на конструкцию, место — `README.md:<строка>:` вместо «строка N:»; заголовки внутри блока кода не считаются разделами — ✋ вручную: описание PR пишет человек при создании PR

## PR 5: образцы и экраны проверяет отдельный модуль с тестами
**Объём:** `.coveragerc`, `tests/test_check_samples.py`, `tools/samples.py`, `tools/sync.py`, `tools/validate.py`, `tools/validation/check_samples.py`; 6 файлов

### Задача 9: Образцы и экраны — функции от `Repo`

`render(text, samples)` получает текст README и тексты образцов, а не читает диск; вызывают его `sync.py` и `check_sample_blocks`.

- Создать: `tools/validation/check_samples.py` — Проверки образцов, их показа в README и демо-экранов (docs/project/contracts/files.md, «Образцы»)
- Изменить: `tools/samples.py` — `render` от текста
- Изменить: `tools/sync.py` — передаёт `render` тексты
- Изменить: `tools/validate.py` — новые проверки в `CHECKS`, старые удалены
- Создать: `tests/test_check_samples.py` — каждое сообщение модуля
- Изменить: `.coveragerc` — порог покрытия по замеру

- [x] 1. Тест

Создать `tests/test_check_samples.py`:

````python
from pathlib import Path

import pytest

from contracts import ROOT, Contract, Registry
from validation.check_samples import check_sample_blocks, check_samples, check_screens
from validation.repo import Repo

FOLDER = Path("contracts/components/image")
MIN, MAX, ICON = (FOLDER / f"samples/{name}.json" for name in ("min", "max", "icon"))
README = FOLDER / "README.md"
HOME = Path("screens/home.json")
LINKS = "[min](samples/min.json) [max](samples/max.json)"
BLOCK = '<!-- sample: samples/icon.json -->\n```json\n{\n  "Image": {\n    "id": "icon"\n  }\n}\n```'
SMALL, FULL = {"Image": {"id": "id"}}, {"Image": {"id": "id", "label": "label"}}
VALID = {MIN: SMALL, MAX: FULL, ICON: {"Image": {"id": "icon"}}}
README_WHERE = "(docs/project/contracts/files.md, «README сущности»)"

BASE = Contract(
    ROOT / "contracts/core/component/Component.json",
    {"name": "Component", "type": "base", "properties": [{"name": "id", "type": "string", "required": True}]},
)
IMAGE = Contract(
    ROOT / FOLDER / "Image.json",
    {
        "name": "Image",
        "type": "object",
        "extends": "core/component/Component",
        "properties": [{"name": "label", "type": "string", "required": False}],
    },
)
HELPER = Contract(ROOT / FOLDER / "definitions/ImageSource.json", {"name": "ImageSource", "type": "enum", "values": []})
REGISTRY = Registry([BASE, IMAGE, HELPER])


def samples(json: dict[Path, object], *broken: Path) -> list[str]:
    repo = Repo(files=frozenset({*json, *broken}), registry=REGISTRY, json=json)
    return [str(problem) for problem in check_samples(repo)]


def blocks(text: str, *broken: Path) -> list[str]:
    repo = Repo(files=frozenset({*VALID, *broken}), registry=REGISTRY, json=VALID, readmes={README: text})
    return [str(problem) for problem in check_sample_blocks(repo)]


def screen(value: object, path: Path = HOME) -> list[str]:
    repo = Repo(files=frozenset({path}), registry=REGISTRY, json={path: value})
    return [str(problem) for problem in check_screens(repo)]


def test_valid_samples() -> None:
    assert samples(VALID) == []


def test_generated_samples_missing() -> None:
    assert samples({}) == [f"{path}: нет образца: python3 tools/sync.py" for path in (MIN, MAX)]


def test_broken_sample_reported_by_load() -> None:
    assert samples({MAX: FULL}, MIN) == []


def test_generated_samples_stale() -> None:
    found = samples({MIN: FULL, MAX: SMALL})

    assert found[0].startswith(f"{MIN}: образец устарел: python3 tools/sync.py\n--- {MIN} (в ветке)")
    assert found[1].startswith(f"{MAX}: образец устарел: python3 tools/sync.py\n--- {MAX} (в ветке)")
    assert found[2:] == [
        f"{MAX}: модель.Image: в max все свойства, нет: label",
        f"{MIN}: модель.Image: в min только обязательные свойства без default и defaultsTo, лишние: label",
    ]


def test_named_sample() -> None:
    path = FOLDER / "samples/Big.json"

    assert samples(VALID | {path: {"Image": {"id": 1}}}) == [
        f"{path}: имя образца не в lowerCamelCase",
        f"{path}: модель.Image.id: 1 — не string",
    ]


def test_component_sample_has_name_key() -> None:
    assert samples(VALID | {ICON: {"id": "icon"}}) == [
        f"{ICON}: образец компонента записывается объектом с ключом «Image»"
    ]


def test_readme_up_to_date() -> None:
    assert blocks(f"{LINKS}\n{BLOCK}") == []


def test_readme_without_links() -> None:
    assert blocks("") == [f"{README}: нет ссылки на samples/{name}.json {README_WHERE}" for name in ("min", "max")]


def test_readme_block_stale() -> None:
    assert blocks(f"{LINKS}\n{BLOCK}".replace('"icon"', '"old"'))[0].startswith(
        f"{README}: блок образца не совпадает с файлом: python3 tools/sync.py\n"
    )


@pytest.mark.parametrize(
    ("text", "message"),
    [
        ("```json\n{}\n```", f"строка 2: блок ```json без пометки <!-- sample: … --> {README_WHERE}"),
        (
            "<!-- sample: samples/min.json -->\n```json\n{}\n```",
            f"строка 2: samples/min.json показывается ссылкой, а не блоком {README_WHERE}",
        ),
        ("<!-- sample: samples/icon.json -->", "строка 2: после пометки нет блока ```json"),
        ("<!-- sample: samples/lost.json -->\n```json\n{}\n```", "строка 2: нет файла samples/lost.json"),
        ("[a](samples/lost.json)", "строка 2: ссылка на несуществующий образец samples/lost.json"),
    ],
)
def test_readme_markup(text: str, message: str) -> None:
    assert blocks(f"{LINKS}\n{text}") == [f"{README}: {message}"]


def test_readme_block_not_closed() -> None:
    assert blocks(f"{LINKS}\n<!-- sample: samples/icon.json -->\n```json\n{{}}") == [
        f"{README}: строка 3: блок ```json не закрыт",
        f"{README}: строка 3: блок ```json без пометки <!-- sample: … --> {README_WHERE}",
    ]


def test_readme_not_compared_with_broken_samples() -> None:
    assert blocks(f"{LINKS}\n[a](samples/lost.json)", FOLDER / "samples/broken.json") == []


def test_valid_screen() -> None:
    assert screen({"Image": {"id": "a"}}) == []


def test_screen_folder_and_name() -> None:
    assert screen({}, Path("screens/old/home.json")) == ["screens/old/home.json: в screens/ только файлы <имя>.json"]
    assert screen({"Image": {"id": "a"}}, Path("screens/Home.json")) == [
        "screens/Home.json: имя экрана не в lowerCamelCase"
    ]


def test_screen_root_and_model() -> None:
    assert screen([]) == [f"{HOME}: экран записывается объектом с одним ключом — компонентом: Image"]
    assert screen({"Image": {}}) == [f"{HOME}: модель.Image: нет обязательного поля «id»"]


def test_broken_screen_reported_by_load() -> None:
    assert list(check_screens(Repo(files=frozenset({HOME}), registry=REGISTRY))) == []
````

- [x] 2. Минимальный код

Создать `tools/validation/check_samples.py`:

````python
"""Проверки образцов, их показа в README и демо-экранов (docs/project/contracts/files.md, «Образцы»)."""

import re
from collections.abc import Iterator
from pathlib import Path

from contracts import COMPONENT, ROOT, SCREENS, Contract, Registry, has_default
from samples import dumps, generate, render, required_samples
from validation.problem import Problem
from validation.repo import Json, Repo, contract_path
from validation.stale import stale

SCREENS_DIR = SCREENS.relative_to(ROOT)
LOWER_CAMEL = re.compile(r"[a-z][A-Za-z0-9]*")


def check_samples(repo: Repo) -> Iterator[Problem]:
    """Проверяет образцы публичных контрактов: min и max совпадают с генератором, значения верны.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки образцов.
    """
    for contract in repo.registry:
        if contract.kind != "public":
            continue
        folder = contract_path(contract).parent / "samples"
        for name in required_samples(contract):
            yield from _generated_problems(repo, contract, folder / f"{name}.json")
        for path in _samples(repo, folder):
            if not LOWER_CAMEL.fullmatch(path.stem):
                yield Problem(path, "имя образца не в lowerCamelCase")
            if path in repo.json:
                for message in _value_messages(repo.registry, contract, path.stem, repo.json[path]):
                    yield Problem(path, message)


def check_sample_blocks(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что README ссылается на min и max, а блоки образцов совпадают с файлами.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки разметки и устаревшие README.
    """
    for contract in repo.registry:
        readme = contract_path(contract).with_name("README.md")
        if contract.kind != "public" or readme not in repo.readmes:
            continue
        text = repo.readmes[readme]
        for name in required_samples(contract):
            if f"](samples/{name}.json)" not in text:
                yield Problem(
                    readme, f"нет ссылки на samples/{name}.json (docs/project/contracts/files.md, «README сущности»)"
                )
        paths = _samples(repo, readme.parent / "samples")
        if any(path not in repo.json for path in paths):  # о битом образце сообщает загрузка
            continue
        expected, problems = render(text, {f"samples/{path.name}": dumps(repo.json[path]) for path in paths})
        for problem in problems:
            yield Problem(readme, problem)
        if not problems and text != expected:
            yield stale(readme, text, expected, "блок образца не совпадает с файлом: python3 tools/sync.py")


def check_screens(repo: Repo) -> Iterator[Problem]:
    """Проверяет демо-экраны: модель с корнем-компонентом (docs/project/architecture/bundle.md, «Демо-экраны»).

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки экранов.
    """
    roots = {c.name for c in repo.registry if c.kind == "public" and c.layer == "components"}
    for path in sorted(path for path in repo.files if path.is_relative_to(SCREENS_DIR)):
        if path.parent != SCREENS_DIR or path.suffix != ".json":
            yield Problem(path, "в screens/ только файлы <имя>.json")
            continue
        if not LOWER_CAMEL.fullmatch(path.stem):
            yield Problem(path, "имя экрана не в lowerCamelCase")
        if path not in repo.json:
            continue
        value = repo.json[path]
        if not (isinstance(value, dict) and len(value) == 1 and next(iter(value)) in roots):
            yield Problem(path, f"экран записывается объектом с одним ключом — компонентом: {', '.join(sorted(roots))}")
        elif COMPONENT in repo.registry.by_id:
            for message in repo.registry.model_errors(value, repo.registry.by_id[COMPONENT], "модель"):
                yield Problem(path, message)


def _samples(repo: Repo, folder: Path) -> list[Path]:
    return sorted(path for path in repo.files if path.parent == folder and path.suffix == ".json")


def _generated_problems(repo: Repo, contract: Contract, path: Path) -> Iterator[Problem]:
    if path not in repo.files:
        yield Problem(path, "нет образца: python3 tools/sync.py")
    elif path in repo.json:
        actual, expected = dumps(repo.json[path]), dumps(generate(repo.registry, contract, path.stem))
        if actual != expected:
            yield stale(path, actual, expected, "образец устарел: python3 tools/sync.py")


def _value_messages(registry: Registry, contract: Contract, name: str, value: Json) -> Iterator[str]:
    kind = registry.base(contract) or contract
    if kind is not contract and not (isinstance(value, dict) and list(value) == [contract.name]):
        yield f"образец компонента записывается объектом с ключом «{contract.name}»"
        return
    yield from registry.model_errors(value, kind, "модель")
    for owner, node, at in registry.objects(value, kind, "модель"):
        properties = registry.properties(owner)
        optional = [p["name"] for p in properties if (not p["required"] or has_default(p)) and p["name"] in node]
        missing = [p["name"] for p in properties if p["name"] not in node]
        if name == "min" and optional:
            yield f"{at}: в min только обязательные свойства без default и defaultsTo, лишние: {', '.join(optional)}"
        if name == "max" and missing:
            yield f"{at}: в max все свойства, нет: {', '.join(missing)}"
````

Изменить `tools/samples.py`:

````diff
@@
 import json
 import re
+from collections.abc import Mapping
+from pathlib import PurePosixPath
 
 from contracts import has_default
@@
 
 
-def render(readme):  # noqa: ANN001, ANN201, C901, PLR0912
-    """Текст README с блоками, заполненными из файлов образцов, и список ошибок разметки."""
-    lines = readme.read_text().split("\n")
+def render(text: str, samples: Mapping[str, str]) -> tuple[str, list[str]]:  # noqa: C901, PLR0912
+    """Заполняет блоки README из образцов.
+
+    Args:
+        text: Текст README.
+        samples: Путь образца от каталога сущности (`samples/<имя>.json`) → текст файла.
+
+    Returns:
+        Текст README с заполненными блоками и ошибки разметки.
+    """
+    lines = text.split("\n")
     result, problems, i = [], [], 0
     while i < len(lines):
@@
             )
         elif marker:
-            sample = readme.parent / marker.group(1)
-            if sample.stem in GENERATED:
+            sample = marker.group(1)
+            if PurePosixPath(sample).stem in GENERATED:
                 problems.append(
                     f"строка {i + 1}: {marker.group(1)} показывается ссылкой, а не блоком "
@@
             elif i + 1 >= len(lines) or lines[i + 1].strip() != "```json":
                 problems.append(f"строка {i + 1}: после пометки нет блока ```json")
-            elif not sample.is_file():
+            elif sample not in samples:
                 problems.append(f"строка {i + 1}: нет файла {marker.group(1)}")
                 result.append(lines[i + 1])
@@
                     problems.append(f"строка {i + 2}: блок ```json не закрыт")
                 else:
-                    result += ["```json", *sample.read_text().rstrip("\n").split("\n"), "```"]
+                    result += ["```json", *samples[sample].rstrip("\n").split("\n"), "```"]
                     i = end
         i += 1
     for number, line in enumerate(lines, 1):
         for target in LINK.findall(line):
-            if not (readme.parent / target).is_file():
+            if target not in samples:
                 problems.append(f"строка {number}: ссылка на несуществующий образец {target}")  # noqa: PERF401
     return "\n".join(result), problems
````

Изменить `tools/sync.py`:

````diff
@@
     failed = False
     for readme in sorted(CONTRACTS.glob("*/*/README.md")):
-        text, problems = render(readme)
+        samples = {f"samples/{path.name}": path.read_text() for path in readme.parent.glob("samples/*.json")}
+        text, problems = render(readme.read_text(), samples)
         for problem in problems:
             print(f"{readme.relative_to(ROOT)}: {problem}")
````

Изменить `tools/validate.py`. Сначала удалить вместе с комментариями над ними:

- функции: `visible`, `check_samples`, `check_screens`

Затем (дифф — к файлу после удаления и `ruff format`):

````diff
@@
     PREVIEW,
     ROOT,
-    SCREENS,
     THEMES,
     fill,
-    has_default,
     is_element,
 )
-from samples import dumps, generate, render, required_samples
+from samples import dumps, required_samples
 from validation.check_contracts import check_contracts, check_reference_cycles, check_refs
 from validation.check_layout import check_contract_folders, check_entities, check_ide_schemas, check_theme_names
 from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
 from validation.check_releases import check_checklist, check_release_versions
+from validation.check_samples import check_sample_blocks, check_samples, check_screens
 from validation.check_values import check_themes, check_values
 from validation.load import load
@@
     check_values,
     check_themes,
+    check_samples,
+    check_sample_blocks,
+    check_screens,
     check_preset_files,
     check_presets,
@@
     check_previews(registry, values, elements)
     check_manifests(registry, manifests, elements)
-    check_samples(registry)
-    check_screens(registry)
 
     for line in errors:
````

Изменить `.coveragerc` (замер `pytest` другой — поставить его с округлением вниз и сообщить):

````diff
@@
 
 [report]
-fail_under = 57
+fail_under = 63
 # Скрипты в папках без __init__.py (PY-LINT-3): без этой строки непокрытый скрипт не попадает в отчёт.
 include_namespace_packages = True
````

- [x] 3. Запустить `pytest tests/test_check_samples.py --no-cov` — `20 passed`
- [x] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит «Проверки образцов вынесены в модуль» — тест и код вместе

### Приёмка
- [x] Запустить `pytest` — тесты зелёные, порог `fail_under` пройден
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] В отчёте `pytest` у файлов `tools/validation/` нет непокрытых строк
- [x] В описании PR названы отличия от старого поведения: «формат … не канонический» удалено: ту же ошибку сообщает JSON-FMT-1; без `Component` в реестре модели не проверяются, раньше — `KeyError` — ✋ вручную: описание PR пишет основная сессия при создании PR

## PR 6: отображение в Figma проверяется схемой и модулем с тестами
**Объём:** `.coveragerc`, `.idea/jsonSchemas.xml`, `docs/project/architecture/README.md`, `schemas/figma.schema.json`, `tests/test_check_figma.py`, `tests/test_load.py`, `tools/idea.py`, `tools/validate.py`, `tools/validation/check_figma.py`, `tools/validation/load.py`, `tools/validation/repo.py`; 11 файлов

### Задача 10: Структуру `figma.json` проверяет схема

Переопределение строкой (`"content": "text"`) становится ошибкой `load`. Само падение `validate.py:1289` исчезает в задаче 11, вместе со старой проверкой.

- Создать: `schemas/figma.schema.json` — структура файла
- Изменить: `tools/validation/repo.py` — содержимое репозитория для проверок
- Изменить: `tools/validation/load.py` — чтение диска и структура по схемам
- Изменить: `tools/idea.py` — сопоставление новых схем
- Изменить: `tests/test_load.py` — чтение, раскладка, структура
- Изменить: `.idea/jsonSchemas.xml` — порождённый: схемы в IDE
- Изменить: `docs/project/architecture/README.md` — что где лежит

- [x] 1. Падающий тест

Изменить `tests/test_load.py`:

````diff
@@
 
 
+def test_figma_override_as_string(root: Path) -> None:
+    path = Path("contracts/components/image/figma.json")
+    write(root, path, dumps({"$ref": "Image", "sample": "icon", "properties": {"content": "text"}}))
+
+    repo, problems = load(root)
+
+    assert [str(problem) for problem in problems] == [f"{path}: properties/content: 'text' is not of type 'object'"]
+    assert repo.figma == {}
+
+
 def test_missing_schema_reported(root: Path) -> None:
     (root / "schemas/releaseChecklist.schema.json").unlink()
````

- [x] 2. Запустить `pytest tests/test_load.py --no-cov` — падает: `assert [] == […]` — старая `load` не сообщает об ошибке структуры

- [x] 3. Минимальный код

Создать `schemas/figma.schema.json`:

````json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "Отображение сущности в Figma",
  "description": "Файл figma.json рядом с публичным контрактом: docs/project/figma/figma-json.md. С полем scopes — файл foundation-сущности, без него — файл Figma-компонента. Связь с контрактом и образцами проверяет tools/validate.py.",
  "type": "object",
  "if": {
    "required": [
      "scopes"
    ]
  },
  "then": {
    "$ref": "#/$defs/foundation"
  },
  "else": {
    "$ref": "#/$defs/component"
  },
  "$defs": {
    "foundation": {
      "type": "object",
      "properties": {
        "$ref": {
          "$ref": "#/$defs/contractName"
        },
        "scopes": {
          "type": "array",
          "minItems": 1,
          "uniqueItems": true,
          "items": {
            "type": "string"
          },
          "description": "Области применения переменных (VariableScope Figma), допустимые для их типа."
        },
        "publish": {
          "type": "boolean",
          "description": "false скрывает переменные от публикации библиотеки; по умолчанию true."
        }
      },
      "required": [
        "$ref",
        "scopes"
      ],
      "additionalProperties": false
    },
    "component": {
      "type": "object",
      "properties": {
        "$ref": {
          "$ref": "#/$defs/contractName"
        },
        "sample": {
          "type": "string",
          "description": "Образец Figma-компонента без variant с образцами; задаётся либо sample, либо variants."
        },
        "variants": {
          "type": "object",
          "minProperties": 1,
          "maxProperties": 1,
          "additionalProperties": {
            "type": "object",
            "minProperties": 1,
            "additionalProperties": {
              "type": "string"
            }
          },
          "description": "Имя свойства или filled → значение variant → образец."
        },
        "iconSample": {
          "type": "string",
          "description": "Только у Text: образец компонента text/icon."
        },
        "properties": {
          "$ref": "#/$defs/overrides"
        }
      },
      "required": [
        "$ref"
      ],
      "additionalProperties": false
    },
    "contractName": {
      "type": "string",
      "description": "Имя публичного контракта своей сущности."
    },
    "overrides": {
      "type": "object",
      "additionalProperties": {
        "$ref": "#/$defs/override"
      },
      "description": "Имя свойства контракта → как оно отображается в Figma."
    },
    "override": {
      "type": "object",
      "properties": {
        "as": {
          "enum": [
            "variant",
            "mode",
            "override",
            "text",
            "state",
            "layer",
            "render"
          ],
          "description": "Вид свойства Figma: docs/project/figma/mapping.md, «Отображение свойств»."
        },
        "values": {
          "type": "array",
          "items": {
            "type": "string"
          },
          "description": "Отобранные значения variant-свойства."
        },
        "properties": {
          "$ref": "#/$defs/overrides"
        }
      },
      "required": [
        "as"
      ],
      "additionalProperties": false
    }
  }
}
````

Изменить `tools/validation/repo.py`:

````diff
@@
         presets: Описания пресетов с верной структурой.
         values: Файлы значений с верной структурой.
+        figma: Файлы figma.json с верной структурой.
         svg: Текст рисунков SVG.
         readmes: Текст файлов README.md.
@@
     presets: dict[Path, Json] = field(default_factory=dict)
     values: dict[Path, Json] = field(default_factory=dict)
+    figma: dict[Path, Json] = field(default_factory=dict)
     svg: dict[Path, str] = field(default_factory=dict)
     readmes: dict[Path, str] = field(default_factory=dict)
````

Изменить `tools/validation/load.py`:

````diff
@@
 PRESET_SCHEMA = Path("schemas/preset.schema.json")
 VALUES_SCHEMA = Path("schemas/values.schema.json")
+FIGMA_SCHEMA = Path("schemas/figma.schema.json")
 CHECKLIST_FILE = CHECKLIST.relative_to(ROOT)
 IDE_SCHEMAS = idea.PATH.relative_to(ROOT)  # скрытый каталог: в Repo.files его нет
@@
     presets = {path: value for path, value in data.items() if is_preset(ROOT / path)}
     values = {path: value for path, value in data.items() if path.name.endswith(".values.json")}
+    figma = {path: value for path, value in data.items() if path.name == "figma.json" and path.parts[0] == "contracts"}
     repo = Repo(
         files=files,
@@
         presets=_valid(presets, PRESET_SCHEMA, data, problems),
         values=_valid(values, VALUES_SCHEMA, data, problems),
+        figma=_valid(figma, FIGMA_SCHEMA, data, problems),
         svg=_texts(root, (path for path in files if path.suffix == ".svg"), problems),
         readmes=_texts(root, (path for path in files if path.name == "README.md"), problems),
````

Изменить `tools/idea.py`:

````diff
@@
 
 Маски IntelliJ не умеют исключать файлы, поэтому контракты перечисляются поимённо, а файлы значений — маской,
-описания пресетов — каталогом, чеклист — файлом.
+описания пресетов — каталогом, чеклист — файлом, файлы figma.json — по имени.
 """
 
@@
             "Чеклист готовности", "schemas/releaseChecklist.schema.json", [item("figma/releaseChecklist.json", "File")]
         )
+        + entry("Отображение в Figma", "schemas/figma.schema.json", [item("figma.json", "Pattern")])
         + "      </map>\n"
         "    </state>\n"
````

`.idea/jsonSchemas.xml` — порождённый, руками не править: запустить `python3 tools/sync.py` — `обновлён .idea/jsonSchemas.xml`

Изменить `docs/project/architecture/README.md`:

````diff
@@
 | Каталог | Что в нём | От чего зависит |
 |---------|-----------|-----------------|
-| `schemas/` | JSON-схемы контрактов, значений и пресетов | — |
+| `schemas/` | JSON-схемы контрактов, значений, пресетов, чеклиста и `figma.json` | — |
 | `contracts/` | сущности по слоям `foundation/`, `core/`, `components/`: контракт, README, образцы | `schemas/` |
 | `themes/` | величины foundation по темам, шрифты и символы | `contracts/foundation/` |
````

- [x] 4. Запустить `pytest tests/test_load.py --no-cov` — `12 passed`
- [x] 5. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 6. Коммит «Структуру figma.json проверяет схема» — тест и код вместе

### Задача 11: Отображение в Figma — функции от `Repo`

Проверки читают `repo.figma`: там только файлы с верной структурой, поэтому `AttributeError` невозможен.

- Создать: `tools/validation/check_figma.py` — Проверки отображения в Figma: файлы figma.json и непредставимые типы (docs/project/figma/figma-json.md)
- Изменить: `tools/validate.py` — новые проверки в `CHECKS`, старые удалены
- Создать: `tests/test_check_figma.py` — каждое сообщение модуля
- Изменить: `.coveragerc` — порог покрытия по замеру

- [x] 1. Тест

Создать `tests/test_check_figma.py`:

````python
from pathlib import Path

import pytest

from contracts import ROOT, Contract, Registry
from validation.check_figma import check_figma_components, check_figma_foundation, check_unrepresentable
from validation.repo import Repo

FOLDER = Path("contracts/components/image")
FIGMA = FOLDER / "figma.json"
SIZE = Path("contracts/foundation/size/Size.json")
SIZE_FIGMA = SIZE.with_name("figma.json")
SIZE_VALUES = Path("themes/default/Size.values.json")
FOUNDATION = "(docs/project/figma/figma-json.md, «Файл foundation-сущности»)"
COMPONENT = "(docs/project/figma/figma-json.md, «Файл Figma-компонента»)"
OVERRIDES = "(docs/project/figma/figma-json.md, «Переопределения свойств»)"
HIDDEN = {"figma": "willNotBeReleased"}


def prop(name: str, *, required: bool = True, **kind: object) -> dict:
    return {"name": name, "required": required, **kind}


def ref(name: str, target: str, *, required: bool = True, **kind: object) -> dict:
    return prop(name, required=required, **{"$ref": target}, **kind)


def contract(path: str | Path, **data: object) -> Contract:
    return Contract(ROOT / path, {"name": Path(path).stem, **data})


def helper(name: str, **data: object) -> Contract:
    return contract(FOLDER / f"definitions/{name}.json", **data)


HELPERS = [
    helper("Scale", type="enum", values=[{"name": "fit"}, {"name": "crop"}]),
    helper("Source", type="oneOf", oneOf=[{"name": "url", "type": "string"}, {"name": "icon", "$ref": "Scale"}]),
    helper("Fill", type="oneOf", oneOf=[{"name": "none", "$ref": "Scale", "inline": True}, {"$ref": "Frame"}]),
    helper("Frame", type="object", properties=[prop("width", type="integer")]),
    contract("contracts/core/event/Event.json", type="object", properties=[]),
    contract("contracts/components/text/Text.json", type="object", extends="Base", releaseVersions=HIDDEN),
]


def component(project: dict | None, *properties: dict, name: str = "Image", samples: dict | None = None) -> list[str]:
    main = contract(FOLDER / f"{name}.json", type="object", extends="Base", properties=list(properties))
    json = {FOLDER / f"samples/{key}.json": {name: model} for key, model in (samples or {"icon": {}}).items()}
    figma = {} if project is None else {FIGMA: {"$ref": name} | project}
    repo = Repo(files=frozenset({*json, *figma}), json=json, figma=figma, registry=Registry([main, *HELPERS]))
    return [str(problem) for problem in check_figma_components(repo)]


def foundation(project: dict | None, kind: object = "integer") -> list[str]:
    figma = {} if project is None else {SIZE_FIGMA: {"$ref": "Size"} | project}
    registry = Registry([contract(SIZE, type="enum", values=[]), *HELPERS])
    repo = Repo(files=frozenset(figma), figma=figma, registry=registry, values={SIZE_VALUES: {"valueType": kind}})
    return [str(problem) for problem in check_figma_foundation(repo)]


def test_unrepresentable_property() -> None:
    events = [ref("click", "core/event/Event"), ref("focus", "core/event/Event", releaseVersions=HIDDEN)]
    registry = Registry([*HELPERS, contract(FOLDER / "Image.json", type="object", properties=events)])

    assert [str(problem) for problem in check_unrepresentable(Repo(registry=registry))] == [
        f"{FOLDER}/Image.json: свойство «click» не отображается в Figma: нужен figma: willNotBeReleased"
    ]


def test_valid_foundation() -> None:
    assert foundation({"scopes": ["GAP"]}) == []


def test_foundation_file_only_for_primitive_values() -> None:
    assert foundation({"scopes": ["GAP"]}, {"$ref": "SizeStyle"}) == [
        f"{SIZE_FIGMA}: файл нужен только сущности с примитивным valueType {FOUNDATION}"
    ]
    assert foundation(None) == [f"{SIZE}: нет figma.json: scopes переменных {FOUNDATION}"]


def test_foundation_fields() -> None:
    assert foundation({"$ref": "Spacing", "scopes": ["ALL_FILLS"]}) == [
        f"{SIZE_FIGMA}: $ref «Spacing», ожидается «Size»",
        f"{SIZE_FIGMA}: scope «ALL_FILLS» недопустим для величин integer {FOUNDATION}",
    ]
    assert foundation({"sample": "icon"}) == [f"{SIZE_FIGMA}: нет поля scopes {FOUNDATION}"]


def test_valid_component() -> None:
    properties = [
        ref("source", "Source"),
        ref("scale", "Scale", required=False),
        ref("frame", "Frame"),
        ref("label", "components/text/Text"),
        prop("enabled", type="boolean"),
        prop("width", type="integer", releaseVersions=HIDDEN),
    ]
    overrides = {
        "source": {"as": "text"},
        "frame": {"as": "layer", "properties": {"width": {"as": "override"}}},
        "enabled": {"as": "state"},
    }
    project = {"variants": {"scale": {"fit": "fit", "none": "icon"}}, "properties": overrides}

    assert component(project, *properties, samples={"icon": {}, "fit": {"scale": "fit"}}) == []


def test_component_without_file() -> None:
    assert component(None) == [f"{FOLDER}/Image.json: нет figma.json: образец Figma-компонента {COMPONENT}"]


def test_file_left_out_by_load_is_not_missing() -> None:
    main = contract(FOLDER / "Image.json", type="object", extends="Base")

    assert list(check_figma_components(Repo(files=frozenset({FIGMA}), registry=Registry([main])))) == []


def test_component_fields() -> None:
    assert component({"$ref": "Badge", "iconSample": "lost"}) == [
        f"{FIGMA}: $ref «Badge», ожидается «Image»",
        f"{FIGMA}: задаётся ровно одно из полей sample и variants {COMPONENT}",
        f"{FIGMA}: iconSample — только у Text (docs/project/figma/render.md, «Текст с символами»)",
        f"{FIGMA}: iconSample: нет образца samples/lost.json",
    ]


def test_sample_with_indicators() -> None:
    assert component({"sample": "icon"}, samples={"icon": {"indicators": []}}) == [
        (
            f"{FIGMA}: sample: образец icon с индикаторами: они в Figma-компоненты не входят "
            "(docs/project/figma/figma-json.md, «Образцы»)"
        )
    ]


def test_reserved_property_name() -> None:
    assert component({"sample": "icon"}, prop("state", type="string")) == [
        (
            f"{FOLDER}/Image.json: свойство «state»: имя зарезервировано для variant Figma "
            "(docs/project/figma/mapping.md, «Состояния оформления»)"
        )
    ]


def test_variants() -> None:
    scale = ref("scale", "Scale")

    assert component({"variants": {"lost": {"a": "icon"}}}) == [f"{FIGMA}: variants: «lost» — не свойство Image"]
    assert component({"variants": {"scale": {"none": "icon", "crop": "lost", "fit": "icon"}}}, scale) == [
        f"{FIGMA}: variants.scale: «none» — не значение свойства (fit, crop)",
        f"{FIGMA}: variants.scale.crop: нет образца samples/lost.json",
        f"{FIGMA}: variants.scale.fit: у образца icon значение «none»",
    ]


def test_variant_with_data() -> None:
    project = {"variants": {"source": {"url": "icon"}}}

    assert component(project, ref("source", "Source"), samples={"icon": {"source": {"url": "a"}}}) == []


def test_filled() -> None:
    value, project = ref("value", "Source"), {"properties": {"value": {"as": "text"}}}
    samples = {"empty": {"value": {"url": ""}}, "full": {"value": {"url": "a"}}}

    assert component({"variants": {"filled": {"false": "full"}}}) == [
        f"{FIGMA}: variants.filled: только у компонента со свойством value — oneOf с вариантом string"
    ]
    valid = {"variants": {"filled": {"false": "empty", "true": "full"}}}
    assert component(project | valid, value, samples=samples) == []
    wrong = {"variants": {"filled": {"false": "full", "some": "full"}}}
    assert component(project | wrong, value, samples=samples) == [
        f"{FIGMA}: variants.filled.false: у образца full значение «true»",
        f"{FIGMA}: variants.filled: «some» — не значение свойства (false, true)",
    ]


def test_override_of_foreign_property_and_variant() -> None:
    project = {
        "variants": {"scale": {"none": "icon"}},
        "properties": {"lost": {"as": "text"}, "scale": {"as": "mode"}},
    }

    assert component(project, ref("scale", "Scale", required=False)) == [
        f"{FIGMA}: properties: «lost» — не собственное свойство Image",
        f"{FIGMA}: properties: «scale» уже задан в variants {OVERRIDES}",
    ]


@pytest.mark.parametrize(
    ("kind", "allowed"),
    [
        ({"type": "string"}, "нет"),
        ({"type": "float"}, "override, variant"),
        ({"type": "payload"}, "нет"),
        ({"$ref": "components/text/Text"}, "layer"),
        ({"$ref": "Fill"}, "override"),
    ],
)
def test_override_kind_not_allowed(kind: dict, allowed: str) -> None:
    project = {"sample": "icon", "properties": {"a": {"as": "state"}}}

    assert component(project, prop("a", **kind)) == [
        (
            f"{FIGMA}: properties.a: as «state» недопустимо, допустимо: {allowed} "
            "(docs/project/figma/mapping.md, «Отображение свойств»)"
        )
    ]


def test_nested_overrides_only_for_layer_of_object() -> None:
    project = {"sample": "icon", "properties": {"label": {"as": "layer", "properties": {}}}}

    assert component(project, ref("label", "components/text/Text")) == [
        f"{FIGMA}: properties.label: вложенные properties — только у as: layer объекта, не компонента {OVERRIDES}"
    ]


def test_property_without_mapping() -> None:
    project = {"sample": "icon", "properties": {"frame": {"as": "layer", "properties": {}}}}

    assert component(project, ref("frame", "Frame")) == [
        (
            f"{FIGMA}: properties.frame.properties: свойство «width» не отображается в Figma: нужно переопределение "
            "или figma: willNotBeReleased (docs/project/figma/mapping.md, «Правила отображения»)"
        )
    ]
````

- [x] 2. Минимальный код

Создать `tools/validation/check_figma.py`:

````python
"""Проверки отображения в Figma: файлы figma.json и непредставимые типы (docs/project/figma/figma-json.md)."""

from collections.abc import Iterator
from dataclasses import dataclass
from pathlib import Path

from contracts import FRAMES, ROOT, THEMES, Contract, Registry
from validation.problem import Problem
from validation.repo import Json, Repo, contract_path

# Типы, которые Figma не отображает (docs/project/figma/mapping.md, «Правила отображения»).
UNREPRESENTABLE = {"core/event/Event", "core/event/EventData"}
# Variant пустоты value (docs/project/figma/mapping.md, «Состояния оформления»).
FILLED = "filled"
RESERVED = {"state", FILLED}  # имена variant Figma, не свойств компонента (там же)
# Области применения по типу величин (docs/project/figma/figma-json.md, «Файл foundation-сущности»).
COLOR_SCOPES = {"ALL_FILLS", "FRAME_FILL", "SHAPE_FILL", "TEXT_FILL", "STROKE_COLOR", "EFFECT_COLOR"}
FLOAT_SCOPES = {
    "CORNER_RADIUS",
    "WIDTH_HEIGHT",
    "GAP",
    "STROKE_FLOAT",
    "EFFECT_FLOAT",
    "OPACITY",
    "FONT_WEIGHT",
    "FONT_SIZE",
    "LINE_HEIGHT",
    "LETTER_SPACING",
    "PARAGRAPH_SPACING",
    "PARAGRAPH_INDENT",
}
SCOPES = {
    "color": COLOR_SCOPES,
    "integer": FLOAT_SCOPES,
    "float": FLOAT_SCOPES,
    "string": {"TEXT_CONTENT", "FONT_FAMILY", "FONT_STYLE"},
    "boolean": set(),
}
WHERE_FOUNDATION = "(docs/project/figma/figma-json.md, «Файл foundation-сущности»)"
WHERE_COMPONENT = "(docs/project/figma/figma-json.md, «Файл Figma-компонента»)"
WHERE_OVERRIDES = "(docs/project/figma/figma-json.md, «Переопределения свойств»)"

Own = dict[str, tuple[Contract, dict[str, Json]]]  # имя свойства → контракт, где оно объявлено, и само свойство


@dataclass(frozen=True)
class _Component:
    """Компонент с разобранным figma.json."""

    repo: Repo
    contract: Contract
    project: dict[str, Json]
    own: Own

    @property
    def variants(self) -> dict[str, dict[str, str]]:
        return self.project.get("variants", {})


def check_unrepresentable(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что свойства типов, которых в Figma нет, отмечены `figma: willNotBeReleased`.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки свойств.
    """
    for contract in repo.registry:
        for prop in contract.data.get("properties", []):
            target = repo.registry.resolve(contract, prop.get("$ref") or prop.get("items", {}).get("$ref"))
            if target and target.id in UNREPRESENTABLE and not _hidden(prop):
                yield Problem(
                    contract_path(contract),
                    f"свойство «{prop['name']}» не отображается в Figma: нужен figma: willNotBeReleased",
                )


def check_figma_foundation(repo: Repo) -> Iterator[Problem]:
    """Проверяет figma.json foundation-сущностей с примитивным `valueType`.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки наличия файла и областей применения.
    """
    for contract in repo.registry:
        if contract.kind != "public" or contract.layer != "foundation":
            continue
        values = repo.values.get((THEMES / "default").relative_to(ROOT) / f"{contract.name}.values.json")
        path = _file(contract)
        if values is None or not isinstance(values["valueType"], str):
            if path in repo.files:
                yield Problem(path, f"файл нужен только сущности с примитивным valueType {WHERE_FOUNDATION}")
        elif path not in repo.files:
            yield Problem(contract_path(contract), f"нет {path.name}: scopes переменных {WHERE_FOUNDATION}")
        elif path in repo.figma:
            for message in _foundation_messages(contract, repo.figma[path], values["valueType"]):
                yield Problem(path, message)


def check_figma_components(repo: Repo) -> Iterator[Problem]:
    """Проверяет figma.json компонентов: образцы и переопределения свойств.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки наличия файла, образцов и переопределений.
    """
    for contract in repo.registry:
        if (
            contract.kind != "public"
            or "extends" not in contract.data
            or contract.id in FRAMES
            or _hidden(contract.data)
        ):
            continue
        path = _file(contract)
        if path not in repo.files:
            yield Problem(contract_path(contract), f"нет {path.name}: образец Figma-компонента {WHERE_COMPONENT}")
        if path not in repo.figma:
            continue
        own = {prop["name"]: (contract, prop) for prop in contract.data.get("properties", [])}
        component = _Component(repo, contract, repo.figma[path], own)
        for name in sorted(own.keys() & RESERVED):
            yield Problem(
                contract_path(contract),
                f"свойство «{name}»: имя зарезервировано для variant Figma "
                "(docs/project/figma/mapping.md, «Состояния оформления»)",
            )
        for message in (
            *_field_messages(component),
            *_variant_messages(component),
            *_override_messages(component, contract, own, component.project.get("properties", {}), "properties"),
        ):
            yield Problem(path, message)


def _file(contract: Contract) -> Path:
    return contract_path(contract).with_name("figma.json")


def _hidden(node: dict[str, Json]) -> bool:
    return node.get("releaseVersions", {}).get("figma") == "willNotBeReleased"


def _foundation_messages(contract: Contract, project: dict[str, Json], kind: str) -> Iterator[str]:
    if project["$ref"] != contract.name:
        yield f"$ref «{project['$ref']}», ожидается «{contract.name}»"
    if "scopes" not in project:
        yield f"нет поля scopes {WHERE_FOUNDATION}"
    for scope in project.get("scopes", []):
        if scope not in SCOPES[kind]:
            yield f"scope «{scope}» недопустим для величин {kind} {WHERE_FOUNDATION}"


def _field_messages(component: _Component) -> Iterator[str]:
    project, name = component.project, component.contract.name
    if project["$ref"] != name:
        yield f"$ref «{project['$ref']}», ожидается «{name}»"
    if ("sample" in project) == ("variants" in project):
        yield f"задаётся ровно одно из полей sample и variants {WHERE_COMPONENT}"
    if "iconSample" in project and name != "Text":
        yield "iconSample — только у Text (docs/project/figma/render.md, «Текст с символами»)"
    for key in ("sample", "iconSample"):
        if key in project:
            yield from _sample_messages(component, project[key], key)


def _sample_messages(component: _Component, name: str, at: str) -> Iterator[str]:
    """Образец существует, а его корень — без индикаторов (docs/project/figma/figma-json.md, «Образцы»)."""
    if _sample_path(component, name) not in component.repo.files:
        yield f"{at}: нет образца samples/{name}.json"
    elif "indicators" in _model(component, name):
        yield (
            f"{at}: образец {name} с индикаторами: они в Figma-компоненты не входят "
            "(docs/project/figma/figma-json.md, «Образцы»)"
        )


def _sample_path(component: _Component, name: str) -> Path:
    return contract_path(component.contract).parent / "samples" / f"{name}.json"


def _model(component: _Component, name: str) -> dict[str, Json]:
    sample = component.repo.json.get(_sample_path(component, name))
    model = sample.get(component.contract.name) if isinstance(sample, dict) else None
    return model if isinstance(model, dict) else {}


def _variant_messages(component: _Component) -> Iterator[str]:
    for name, samples in component.variants.items():
        if name != FILLED and name not in component.own:
            yield f"variants: «{name}» — не свойство {component.contract.name}"
            continue
        if name == FILLED and not _has_text_value(component):
            yield f"variants.{FILLED}: только у компонента со свойством value — oneOf с вариантом string"
            continue
        allowed = ["false", "true"] if name == FILLED else _variant_values(component, name)
        for value, sample in samples.items():
            at = f"variants.{name}.{value}"
            if value not in allowed:
                yield f"variants.{name}: «{value}» — не значение свойства ({', '.join(allowed)})"
                continue
            yield from _sample_messages(component, sample, at)
            if _sample_path(component, sample) in component.repo.json:
                actual = _filled(component, sample) if name == FILLED else _variant_value(component, name, sample)
                if actual != value:
                    yield f"{at}: у образца {sample} значение «{actual}»"


def _has_text_value(component: _Component) -> bool:
    target = _target(component.repo.registry, component.own, "value")
    return target is not None and any(v.target == "string" for v in component.repo.registry.variants(target))


def _target(registry: Registry, own: Own, name: str) -> Contract | None:
    owner, prop = own.get(name, (None, {}))
    return registry.resolve(owner, prop.get("$ref")) if owner else None


def _variant_values(component: _Component, name: str) -> list[str]:
    target = _target(component.repo.registry, component.own, name)
    names = [variant.name for variant in component.repo.registry.variants(target)] if target else []
    return names if component.own[name][1]["required"] else [*names, "none"]


def _variant_value(component: _Component, name: str, sample: str) -> str:
    value = _model(component, sample).get(name, component.own[name][1].get("default", "none"))
    return next(iter(value), "none") if isinstance(value, dict) else str(value)


def _filled(component: _Component, sample: str) -> str:
    text = _model(component, sample).get("value", component.own["value"][1].get("default"))
    return str(isinstance(text, dict) and any(isinstance(value, str) and value for value in text.values())).lower()


def _override_messages(
    component: _Component, owner: Contract, own: Own, overrides: dict[str, Json], at: str
) -> Iterator[str]:
    """Переопределения свойств, в том числе вложенные у `as: layer`."""
    registry = component.repo.registry
    variants = component.variants if owner is component.contract else {}
    for name, override in overrides.items():
        if name not in own:
            yield f"{at}: «{name}» — не собственное свойство {owner.name}"
            continue
        if name in variants:
            yield f"{at}: «{name}» уже задан в variants {WHERE_OVERRIDES}"
        _, allowed = _mapping(registry, *own[name])
        if override["as"] not in allowed:
            yield (
                f"{at}.{name}: as «{override['as']}» недопустимо, допустимо: {', '.join(sorted(allowed)) or 'нет'} "
                "(docs/project/figma/mapping.md, «Отображение свойств»)"
            )
        elif "properties" in override:
            target = _target(registry, own, name)
            if override["as"] != "layer" or "extends" in target.data:
                yield (
                    f"{at}.{name}: вложенные properties — только у as: layer объекта, не компонента {WHERE_OVERRIDES}"
                )
                continue
            nested = {prop["name"]: (target, prop) for prop in target.data["properties"]}
            yield from _override_messages(component, target, nested, override["properties"], f"{at}.{name}.properties")
    for name, (declared, prop) in own.items():
        default, _ = _mapping(registry, declared, prop)
        if default is None and not _hidden(prop) and name not in overrides and name not in variants:
            yield (
                f"{at}: свойство «{name}» не отображается в Figma: нужно переопределение или "
                "figma: willNotBeReleased (docs/project/figma/mapping.md, «Правила отображения»)"
            )


def _mapping(registry: Registry, owner: Contract, prop: dict[str, Json]) -> tuple[str | None, set[str]]:
    """Возвращает вид свойства Figma по умолчанию и допустимые переопределения (mapping.md, «Отображение свойств»)."""
    primitives = {
        "boolean": ("boolean", {"variant", "override", "state"}),
        "string": ("text", set()),
        "integer": (None, {"variant", "override"}),
        "float": (None, {"variant", "override"}),
    }
    if prop.get("type") in primitives:
        return primitives[prop["type"]]
    target = registry.resolve(owner, prop.get("$ref"))
    if target is None:
        return None, set()
    if "extends" in target.data:
        return "instanceSwap", {"layer"}
    if target.type in ("object", "base"):
        return None, {"override", "layer", "render"}
    variants = registry.variants(target)
    if any(variant.target == "string" for variant in variants):
        return None, {"text"}
    return (None, {"override"}) if any(v.has_data for v in variants) else ("variant", {"mode", "override"})
````

Изменить `tools/validate.py`. Сначала удалить вместе с комментариями над ними:

- функции: `check_figma_unrepresentable`, `check_figma_foundation`, `figma_mapping`, `check_filled`, `check_figma_components`, `check_figma_properties`
- константы: `FIGMA_UNREPRESENTABLE`, `FILLED`, `FIGMA_RESERVED`, `FIGMA_SCOPES`, `FIGMA_VARIABLE_TYPE`, `FIGMA_FOUNDATION_FIELDS`, `FIGMA_COMPONENT_FIELDS`

Затем (дифф — к файлу после удаления и `ruff format`):

````diff
@@
     CONTRACTS,
     DEMOS,
-    FRAMES,
     HOLE_KINDS,
     PREVIEW,
@@
 from samples import dumps, required_samples
 from validation.check_contracts import check_contracts, check_reference_cycles, check_refs
+from validation.check_figma import check_figma_components, check_figma_foundation, check_unrepresentable
 from validation.check_layout import check_contract_folders, check_entities, check_ide_schemas, check_theme_names
 from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
@@
     check_presets,
     check_preset_cycles,
+    check_unrepresentable,
+    check_figma_foundation,
+    check_figma_components,
 )
 
@@
     values = {ROOT / path: data for path, data in repo.values.items()}
     services = {path: data for path, data in found.items() if path.is_relative_to(CONTRACTS)}
-    figma = {path: data for path, data in services.items() if path.name == "figma.json"}
     elements = {path: data for path, data in found.items() if is_element(path)}
     manifests = {path: data for path, data in services.items() if path.name == "docs.json"}
-    for contract in registry:
-        check_figma_unrepresentable(registry, contract)
-    check_figma_foundation(registry, values, figma)
-    check_figma_components(registry, figma)
     check_elements(registry, elements)
     check_previews(registry, values, elements)
````

Изменить `.coveragerc` (замер `pytest` другой — поставить его с округлением вниз и сообщить):

````diff
@@
 
 [report]
-fail_under = 63
+fail_under = 72
 # Скрипты в папках без __init__.py (PY-LINT-3): без этой строки непокрытый скрипт не попадает в отчёт.
 include_namespace_packages = True
````

- [x] 3. Запустить `pytest tests/test_check_figma.py --no-cov` — `21 passed`
- [x] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит «Проверки Figma вынесены в модуль» — тест и код вместе

### Приёмка
- [x] Запустить `pytest` — тесты зелёные, порог `fail_under` пройден
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] В отчёте `pytest` у файлов `tools/validation/` нет непокрытых строк
- [x] В описании PR названы отличия от старого поведения: переопределение строкой — строка отчёта, а не `AttributeError`; ошибки структуры `figma.json` — текстом `jsonschema` с местом в файле; смысловые проверки такого файла не запускаются; `scope` сверяется с типом величин: «недопустим для величин integer» вместо «для переменных FLOAT» — ✋ вручную: не автоматизируется, проверяет человек
- [x] Новые схемы есть в `.idea/jsonSchemas.xml`: повторный `python3 tools/sync.py` не меняет файлы
- [x] Падение на переопределении строкой исправлено: запустить `pytest tests/test_load.py -k override_as_string --no-cov` — `1 passed`

## PR 7: документация проверяется схемами и модулем с тестами, глобального `errors` нет
**Объём:** `.coveragerc`, `.idea/jsonSchemas.xml`, `docs/project/architecture/README.md`, `schemas/docs.schema.json`, `schemas/element.schema.json`, `tests/test_check_documentation.py`, `tests/test_load.py`, `tests/test_validate.py`, `tools/idea.py`, `tools/validate.py`, `tools/validation/check_documentation.py`, `tools/validation/load.py`, `tools/validation/repo.py`; 13 файлов

### Задача 12: Структуру `docs.json` и шаблонов документации проверяют схемы

Две схемы: манифест и шаблон-модель (элемент оформления, превью, демонстрация).

- Создать: `schemas/docs.schema.json` — структура файла
- Создать: `schemas/element.schema.json` — структура файла
- Изменить: `tools/validation/repo.py` — содержимое репозитория для проверок
- Изменить: `tools/validation/load.py` — чтение диска и структура по схемам
- Изменить: `tools/idea.py` — сопоставление новых схем
- Изменить: `tests/test_load.py` — чтение, раскладка, структура
- Изменить: `.idea/jsonSchemas.xml` — порождённый: схемы в IDE
- Изменить: `docs/project/architecture/README.md` — что где лежит

- [x] 1. Падающий тест

Изменить `tests/test_load.py`:

````diff
@@
 
 
+def test_documentation_files_checked_by_schema(root: Path) -> None:
+    docs, demo = (Path(f"contracts/core/layout/{name}.json") for name in ("docs", "demos/sizing"))
+    write(root, docs, dumps({"$ref": "Layout", "sections": []}))
+    write(root, demo, dumps({"holes": {"text": {"kind": "text", "sample": 1}}, "model": {}}))
+
+    repo, problems = load(root)
+
+    assert [str(problem) for problem in problems] == [
+        f"{demo}: holes/text/sample: 1 is not of type 'string'",
+        f"{docs}: sections: [] should be non-empty",
+    ]
+    assert repo.elements == repo.manifests == {}
+
+
 def test_missing_schema_reported(root: Path) -> None:
     (root / "schemas/releaseChecklist.schema.json").unlink()
````

- [x] 2. Запустить `pytest tests/test_load.py --no-cov` — падает: `assert [] == […]` — старая `load` не сообщает об ошибке структуры

- [x] 3. Минимальный код

Создать `schemas/docs.schema.json`:

````json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "Манифест документации",
  "description": "Файл docs.json рядом с публичным контрактом: docs/project/figma/manifest.md. Состав секций по виду сущности, образцы и демонстрации проверяет tools/validate.py.",
  "type": "object",
  "properties": {
    "$ref": {
      "type": "string",
      "description": "Имя публичного контракта своей сущности."
    },
    "sections": {
      "type": "array",
      "minItems": 1,
      "items": {
        "$ref": "#/$defs/section"
      }
    }
  },
  "required": [
    "$ref",
    "sections"
  ],
  "additionalProperties": false,
  "$defs": {
    "section": {
      "type": "object",
      "properties": {
        "id": {
          "$ref": "#/$defs/id"
        },
        "type": {
          "enum": [
            "overview",
            "properties",
            "variants",
            "states",
            "layoutBehavior",
            "usage",
            "platformSupport"
          ]
        },
        "title": {
          "type": "string",
          "description": "Есть у каждой секции, кроме overview."
        },
        "examples": {
          "type": "array",
          "minItems": 1,
          "items": {
            "$ref": "#/$defs/example"
          }
        }
      },
      "required": [
        "id",
        "type"
      ],
      "additionalProperties": false
    },
    "example": {
      "type": "object",
      "properties": {
        "id": {
          "$ref": "#/$defs/id"
        },
        "sample": {
          "type": "string",
          "description": "У компонента: имя образца или «Контракт#имя»."
        },
        "demo": {
          "type": "string",
          "description": "У core: имя файла из demos/ сущности."
        },
        "caption": {
          "type": "string"
        }
      },
      "required": [
        "id"
      ],
      "additionalProperties": false
    },
    "id": {
      "type": "string",
      "pattern": "^[a-z][A-Za-z0-9]*$",
      "description": "Стабильный идентификатор: не меняется при правках текста и порядка."
    }
  }
}
````

Создать `schemas/element.schema.json`:

````json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "Шаблон-модель документации",
  "description": "Элемент оформления, превью величин или демонстрация: docs/project/figma/documentation.md, «Библиотека оформления». Дырки и модель с подставленными sample проверяет tools/validate.py.",
  "type": "object",
  "properties": {
    "holes": {
      "type": "object",
      "additionalProperties": {
        "$ref": "#/$defs/hole"
      },
      "description": "Дырки: имя → вид и значение для проверки; в модели дырка записана строкой «$имя»."
    },
    "model": {
      "type": "object",
      "description": "Модель компонента с дырками."
    }
  },
  "required": [
    "holes",
    "model"
  ],
  "additionalProperties": false,
  "$defs": {
    "hole": {
      "type": "object",
      "properties": {
        "kind": {
          "enum": [
            "text",
            "spans",
            "component",
            "items"
          ],
          "description": "text — строка, spans — фрагменты Text, component — одна модель, items — список моделей."
        },
        "sample": {
          "description": "Значение дырки для проверки; тип зависит от kind."
        }
      },
      "required": [
        "kind",
        "sample"
      ],
      "additionalProperties": false,
      "allOf": [
        {
          "if": {
            "properties": {
              "kind": {
                "const": "text"
              }
            }
          },
          "then": {
            "properties": {
              "sample": {
                "type": "string"
              }
            }
          }
        },
        {
          "if": {
            "properties": {
              "kind": {
                "const": "component"
              }
            }
          },
          "then": {
            "properties": {
              "sample": {
                "type": "object"
              }
            }
          }
        },
        {
          "if": {
            "properties": {
              "kind": {
                "enum": [
                  "spans",
                  "items"
                ]
              }
            }
          },
          "then": {
            "properties": {
              "sample": {
                "type": "array"
              }
            }
          }
        }
      ]
    }
  }
}
````

Изменить `tools/validation/repo.py`:

````diff
@@
         values: Файлы значений с верной структурой.
         figma: Файлы figma.json с верной структурой.
+        elements: Шаблоны-модели документации с верной структурой.
+        manifests: Файлы docs.json с верной структурой.
         svg: Текст рисунков SVG.
         readmes: Текст файлов README.md.
@@
     values: dict[Path, Json] = field(default_factory=dict)
     figma: dict[Path, Json] = field(default_factory=dict)
+    elements: dict[Path, Json] = field(default_factory=dict)
+    manifests: dict[Path, Json] = field(default_factory=dict)
     svg: dict[Path, str] = field(default_factory=dict)
     readmes: dict[Path, str] = field(default_factory=dict)
````

Изменить `tools/validation/load.py`:

````diff
@@
 
 import idea
-from contracts import CHECKLIST, ROOT, Contract, Registry, is_contract, is_preset, is_skipped
+from contracts import CHECKLIST, ROOT, Contract, Registry, is_contract, is_element, is_preset, is_skipped
 from samples import dumps
 from validation.problem import Problem
@@
 VALUES_SCHEMA = Path("schemas/values.schema.json")
 FIGMA_SCHEMA = Path("schemas/figma.schema.json")
+ELEMENT_SCHEMA = Path("schemas/element.schema.json")
+DOCS_SCHEMA = Path("schemas/docs.schema.json")
 CHECKLIST_FILE = CHECKLIST.relative_to(ROOT)
 IDE_SCHEMAS = idea.PATH.relative_to(ROOT)  # скрытый каталог: в Repo.files его нет
@@
     values = {path: value for path, value in data.items() if path.name.endswith(".values.json")}
     figma = {path: value for path, value in data.items() if path.name == "figma.json" and path.parts[0] == "contracts"}
+    elements = {path: value for path, value in data.items() if is_element(ROOT / path)}
+    manifests = {
+        path: value for path, value in data.items() if path.name == "docs.json" and path.parts[0] == "contracts"
+    }
     repo = Repo(
         files=files,
@@
         values=_valid(values, VALUES_SCHEMA, data, problems),
         figma=_valid(figma, FIGMA_SCHEMA, data, problems),
+        elements=_valid(elements, ELEMENT_SCHEMA, data, problems),
+        manifests=_valid(manifests, DOCS_SCHEMA, data, problems),
         svg=_texts(root, (path for path in files if path.suffix == ".svg"), problems),
         readmes=_texts(root, (path for path in files if path.name == "README.md"), problems),
````

Изменить `tools/idea.py`:

````diff
@@
 
 Маски IntelliJ не умеют исключать файлы, поэтому контракты перечисляются поимённо, а файлы значений — маской,
-описания пресетов — каталогом, чеклист — файлом, файлы figma.json — по имени.
+описания пресетов — каталогом, чеклист — файлом, файлы Figma и документации — по имени.
 """
 
@@
         )
         + entry("Отображение в Figma", "schemas/figma.schema.json", [item("figma.json", "Pattern")])
+        + entry(
+            "Шаблон-модель документации",
+            "schemas/element.schema.json",
+            [
+                item("figma/documentation/elements", "Directory"),
+                item("preview.json", "Pattern"),
+                item("contracts/*/demos/*.json", "Pattern"),
+            ],
+        )
+        + entry("Манифест документации", "schemas/docs.schema.json", [item("docs.json", "Pattern")])
         + "      </map>\n"
         "    </state>\n"
````

`.idea/jsonSchemas.xml` — порождённый, руками не править: запустить `python3 tools/sync.py` — `обновлён .idea/jsonSchemas.xml`

Изменить `docs/project/architecture/README.md`:

````diff
@@
 | Каталог | Что в нём | От чего зависит |
 |---------|-----------|-----------------|
-| `schemas/` | JSON-схемы контрактов, значений, пресетов, чеклиста и `figma.json` | — |
+| `schemas/` | JSON-схемы контрактов, значений, пресетов, чеклиста, `figma.json`, `docs.json` и шаблонов документации | — |
 | `contracts/` | сущности по слоям `foundation/`, `core/`, `components/`: контракт, README, образцы | `schemas/` |
 | `themes/` | величины foundation по темам, шрифты и символы | `contracts/foundation/` |
````

- [x] 4. Запустить `pytest tests/test_load.py --no-cov` — `13 passed`
- [x] 5. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [x] 6. Коммит «Структуру документации проверяют схемы» — тест и код вместе

### Задача 13: Документация — функции от `Repo`, глобального `errors` нет

Последние старые функции удаляются: `validate.py` заменяется целиком.

- Создать: `tools/validation/check_documentation.py` — Проверки документации Figma: шаблоны-модели и манифесты (docs/project/figma/manifest.md)
- Изменить: `tools/validate.py` — новые проверки в `CHECKS`, старые удалены
- Создать: `tests/test_check_documentation.py` — каждое сообщение модуля
- Изменить: `tests/test_validate.py` — отчёт и код выхода
- Изменить: `.coveragerc` — порог покрытия по замеру

- [ ] 1. Тест

Создать `tests/test_check_documentation.py`:

````python
from pathlib import Path

import pytest

from contracts import ROOT, Contract, Registry
from validation.check_documentation import check_elements, check_manifests, check_previews, check_unused_demos
from validation.repo import Repo

IMAGE = Path("contracts/components/image/Image.json")
LAYOUT = Path("contracts/core/layout/Layout.json")
SIZE = Path("contracts/foundation/size/Size.json")
PREVIEW = SIZE.with_name("preview.json")
DEMO = LAYOUT.parent / "demos/sizing.json"
ELEMENT = Path("figma/documentation/elements/heading.json")
SAMPLE = IMAGE.parent / "samples/icon.json"
LIBRARY = "(docs/project/figma/documentation.md, «Библиотека оформления»)"
SECTIONS = "(docs/project/figma/manifest.md, «Секции по видам сущностей»)"
PLATFORMS = {"id": "platformSupport", "type": "platformSupport", "title": "Platform Support"}


def contract(path: Path, **data: object) -> Contract:
    return Contract(ROOT / path, {"name": path.stem, **data})


BASE = contract(
    Path("contracts/core/component/Component.json"),
    type="base",
    properties=[],
    releaseVersions={"figma": "willNotBeReleased"},
)
HEADING = {"name": "label", "type": "string", "required": True}
REGISTRY = Registry(
    [
        BASE,
        contract(IMAGE, type="object", extends="core/component/Component", properties=[HEADING]),
        contract(LAYOUT, type="object", properties=[]),
        contract(SIZE, type="enum", values=[]),
    ]
)


def elements(found: dict[Path, dict]) -> list[str]:
    return [str(problem) for problem in check_elements(Repo(registry=REGISTRY, elements=found))]


def previews(*files: Path, **found: dict) -> list[str]:
    values = {Path("themes/default/Size.values.json"): {}}
    repo = Repo(files=frozenset(files), registry=REGISTRY, values=values, elements=found.get("elements", {}))
    return [str(problem) for problem in check_previews(repo)]


def manifest(path: Path, *sections: dict, name: str | None = None) -> list[str]:
    docs = path.with_name("docs.json")
    others = {other.with_name("docs.json") for other in (IMAGE, LAYOUT)}
    found = {docs: {"$ref": name or path.stem, "sections": list(sections)}}
    repo = Repo(files=frozenset({SAMPLE, DEMO, *others}), registry=REGISTRY, manifests=found)
    prefix = f"{docs}: "
    return [str(problem).removeprefix(prefix) for problem in check_manifests(repo)]


def section(kind: str, *examples: dict, **changes: object) -> dict:
    title = {} if kind == "overview" else {"title": kind}
    return {"id": kind, "type": kind} | title | ({"examples": list(examples)} if examples else {}) | changes


def test_valid_element() -> None:
    element = {"holes": {"text": {"kind": "text", "sample": "a"}}, "model": {"Image": {"label": "$text"}}}

    assert elements({ELEMENT: element}) == []


def test_element_name_and_holes() -> None:
    path = ELEMENT.with_name("Heading.json")
    element = {"holes": {"title": {"kind": "text", "sample": "a"}}, "model": {"Image": {"label": "$text"}}}

    assert elements({path: element}) == [
        f"{path}: имя элемента не в lowerCamelCase",
        f"{path}: дырка «$text» не объявлена в holes",
        f"{path}: дырка «title» не используется в model",
    ]


def test_demo_without_holes() -> None:
    element = {"holes": {"text": {"kind": "text", "sample": "a"}}, "model": {"Image": {"label": "$text"}}}

    assert elements({DEMO: element}) == [f"{DEMO}: у демонстрации нет дырок: holes пустой {LIBRARY}"]


def test_element_model() -> None:
    assert elements({ELEMENT: {"holes": {}, "model": {"Image": {}}}}) == [
        f"{ELEMENT}: с подставленными sample: модель.Image: нет обязательного поля «label»"
    ]


def test_previews() -> None:
    lost = IMAGE.with_name("preview.json")

    assert previews(PREVIEW, elements={PREVIEW: {"holes": {"value": {}}}, ELEMENT: {"holes": {}}}) == []
    assert previews() == [f"{SIZE}: нет превью величин {PREVIEW} {LIBRARY}"]
    assert previews(PREVIEW, elements={PREVIEW: {"holes": {}}, lost: {"holes": {}}}) == [
        f"{PREVIEW}: у превью одна дырка value — имя варианта",
        f"{lost}: превью без публичной foundation-сущности с файлом значений",
    ]


def test_valid_manifests() -> None:
    sample, demo = {"id": "icon", "sample": "icon"}, {"id": "sizing", "demo": "sizing"}
    other = {"id": "other", "sample": "Image#icon"}

    assert manifest(IMAGE, section("overview", sample), section("variants", sample, other), PLATFORMS) == []
    assert manifest(LAYOUT, section("overview"), section("states", demo), PLATFORMS) == []


def test_manifest_missing() -> None:
    assert [str(problem) for problem in check_manifests(Repo(registry=REGISTRY))] == [
        f"{path}: нет манифеста документации docs.json (docs/project/figma/manifest.md, «Структура»)"
        for path in (IMAGE, LAYOUT)
    ]


def test_manifest_of_other_entity() -> None:
    assert manifest(SIZE, PLATFORMS) == [
        (
            "манифест есть только у публичных компонентов и сущностей core, видимых в Figma "
            "(docs/project/figma/manifest.md, «Структура»)"
        )
    ]


def test_manifest_owner_and_platforms() -> None:
    usage = section("usage")

    assert manifest(IMAGE, usage, usage, name="Badge") == [
        "$ref «Badge»: ожидается «Image» — контракт рядом с манифестом",
        "id секции «usage» повторяется",
        f"секция platformSupport обязательна, одна и последняя {SECTIONS}",
    ]


@pytest.mark.parametrize(
    ("path", "wrong", "message"),
    [
        (
            IMAGE,
            section("states"),
            f"type из overview, platformSupport, properties, usage, variants {SECTIONS}",
        ),
        (LAYOUT, section("overview", title="a"), f"поле «title» не допускается в секции overview {SECTIONS}"),
        (IMAGE, {"id": "usage", "type": "usage"}, "нет title"),
        (
            LAYOUT,
            section("overview", {"id": "a", "demo": "sizing"}),
            f"поле «examples» не допускается в секции overview {SECTIONS}",
        ),
        (IMAGE, section("variants"), "нет примеров examples"),
        (
            IMAGE,
            section("overview", {"id": "a", "sample": "icon"}, {"id": "b", "sample": "icon"}),
            f"в Overview компонента ровно один основной пример {SECTIONS}",
        ),
        (
            IMAGE,
            section("variants", {"id": "a", "sample": "icon"}, {"id": "a", "sample": "icon"}),
            "id примера «a» повторяется",
        ),
    ],
)
def test_section(path: Path, wrong: dict, message: str) -> None:
    assert manifest(path, wrong, PLATFORMS) == [f"sections[0]: {message}"]


@pytest.mark.parametrize("name", ["min", "lost", "Lost#icon"])
def test_example_of_component(name: str) -> None:
    assert manifest(IMAGE, section("variants", {"id": "a", "sample": name, "demo": "sizing"}), PLATFORMS) == [
        (
            "sections[0].examples[0]: demo не допускается у компонента, пример — sample "
            "(docs/project/figma/manifest.md, «Примеры»)"
        ),
        (
            f"sections[0].examples[0]: sample «{name}» — нет образца компонента; min и max не используются "
            "(docs/project/figma/manifest.md, «Примеры компонентов»)"
        ),
    ]


def test_example_of_core() -> None:
    assert manifest(LAYOUT, section("variants", {"id": "a", "sample": "icon"}), PLATFORMS) == [
        (
            "sections[0].examples[0]: sample не допускается у core, пример — demo "
            "(docs/project/figma/manifest.md, «Примеры»)"
        ),
        (
            "sections[0].examples[0]: demo «» — нет файла в demos/ сущности "
            "(docs/project/figma/manifest.md, «Демонстрации»)"
        ),
    ]


def test_unused_demo() -> None:
    docs = LAYOUT.with_name("docs.json")
    used = {docs: {"sections": [section("states", {"id": "a", "demo": "sizing"})]}}
    found = {DEMO: {}, ELEMENT: {}}

    assert list(check_unused_demos(Repo(elements=found, manifests=used))) == []
    assert [str(problem) for problem in check_unused_demos(Repo(elements=found))] == [
        f"{DEMO}: демонстрация не используется ни одним манифестом"
    ]
    assert list(check_unused_demos(Repo(elements=found, files=frozenset({docs})))) == []
````

Изменить `tests/test_validate.py`:

````diff
@@
 import importlib
+import sys
 from pathlib import Path
+
+import pytest
 
 import validate
@@
     assert checks == set(validate.CHECKS)
     assert len(validate.CHECKS) == len(checks)
+
+
+def test_load_and_check_problems_in_one_report(root: Path) -> None:
+    (root / "figma").mkdir()
+    (root / "figma/releaseChecklist.json").write_text("{", encoding="utf-8")
+
+    lines = validate.report(root)
+
+    assert lines[0].startswith("figma/releaseChecklist.json: некорректный JSON")
+    assert "figma/presets/Button.json: нет описания с генератором: запусти python3 tools/presets.py" in lines
+
+
+@pytest.mark.parametrize(
+    ("lines", "code", "output"), [([], 0, "Ошибок нет\n"), (["a.json: нет поля"], 1, "a.json: нет поля\nОшибок: 1\n")]
+)
+def test_exit_code(
+    lines: list[str], code: int, output: str, monkeypatch: pytest.MonkeyPatch, capsys: pytest.CaptureFixture[str]
+) -> None:
+    monkeypatch.setattr(sys, "argv", ["validate.py"])
+    monkeypatch.setattr(validate, "report", lambda _root: lines)
+
+    assert validate.main() == code
+    assert capsys.readouterr().out == output
````

- [ ] 2. Минимальный код

Создать `tools/validation/check_documentation.py`:

````python
"""Проверки документации Figma: шаблоны-модели и манифесты (docs/project/figma/manifest.md)."""

import json
import re
from collections.abc import Iterator
from typing import TYPE_CHECKING

from contracts import COMPONENT, DEMOS, PREVIEW, ROOT, THEMES, Contract, fill
from samples import required_samples
from validation.problem import Problem
from validation.repeats import duplicates
from validation.repo import Json, Repo, contract_path

if TYPE_CHECKING:
    from pathlib import Path

DEFAULT_THEME = (THEMES / "default").relative_to(ROOT)
LOWER_CAMEL = re.compile(r"[a-z][A-Za-z0-9]*")
HOLE = re.compile(r'"\$([A-Za-z0-9]+)"')
WHERE_LIBRARY = "(docs/project/figma/documentation.md, «Библиотека оформления»)"
WHERE_SECTIONS = "(docs/project/figma/manifest.md, «Секции по видам сущностей»)"
# Секции по слою сущности: тип → есть ли в секции примеры.
SECTIONS = {
    "components": {"overview": True, "properties": False, "variants": True, "usage": False, "platformSupport": False},
    "core": {
        "overview": False,
        "properties": False,
        "variants": True,
        "states": True,
        "layoutBehavior": True,
        "usage": False,
        "platformSupport": False,
    },
}


def check_elements(repo: Repo) -> Iterator[Problem]:
    """Проверяет шаблоны-модели: дырки объявлены и используются, модель с подставленными `sample` верна.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки шаблонов.
    """
    for path, element in repo.elements.items():
        holes = element["holes"]
        if not LOWER_CAMEL.fullmatch(path.stem):
            yield Problem(path, "имя элемента не в lowerCamelCase")
        if path.parent.name == DEMOS and holes:
            yield Problem(path, f"у демонстрации нет дырок: holes пустой {WHERE_LIBRARY}")
        used = set(HOLE.findall(json.dumps(element["model"], ensure_ascii=False)))
        for name in sorted(used - holes.keys()):
            yield Problem(path, f"дырка «${name}» не объявлена в holes")
        for name in sorted(holes.keys() - used):
            yield Problem(path, f"дырка «{name}» не используется в model")
        if used <= holes.keys() and COMPONENT in repo.registry.by_id:
            model = fill(element["model"], {name: hole["sample"] for name, hole in holes.items()})
            for message in repo.registry.model_errors(model, repo.registry.by_id[COMPONENT], "модель"):
                yield Problem(path, f"с подставленными sample: {message}")


def check_previews(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что превью есть у каждой публичной foundation-сущности с файлом значений и только у неё.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки превью.
    """
    expected = {
        contract_path(contract).with_name(PREVIEW): contract
        for contract in repo.registry
        if contract.kind == "public"
        and contract.layer == "foundation"
        and DEFAULT_THEME / f"{contract.name}.values.json" in repo.values
    }
    for path, contract in sorted(expected.items()):
        if path not in repo.files:
            yield Problem(contract_path(contract), f"нет превью величин {path.as_posix()} {WHERE_LIBRARY}")
    for path, element in repo.elements.items():
        if path.name != PREVIEW:
            continue
        if path not in expected:
            yield Problem(path, "превью без публичной foundation-сущности с файлом значений")
        elif set(element["holes"]) != {"value"}:
            yield Problem(path, "у превью одна дырка value — имя варианта")


def check_manifests(repo: Repo) -> Iterator[Problem]:
    """Проверяет манифесты: есть у каждой сущности, видимой в Figma, секции и примеры по виду сущности.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки манифестов.
    """
    owners = {
        contract_path(contract).with_name("docs.json"): contract
        for contract in repo.registry
        if contract.kind == "public"
        and contract.layer in SECTIONS
        and contract.data.get("releaseVersions", {}).get("figma") != "willNotBeReleased"
    }
    for path, contract in sorted(owners.items()):
        if path not in repo.files:
            yield Problem(
                contract_path(contract),
                f"нет манифеста документации {path.name} (docs/project/figma/manifest.md, «Структура»)",
            )
    for path, manifest in repo.manifests.items():
        if path in owners:
            for message in _manifest_messages(repo, owners[path], manifest):
                yield Problem(path, message)
        else:
            yield Problem(
                path,
                "манифест есть только у публичных компонентов и сущностей core, видимых в Figma "
                "(docs/project/figma/manifest.md, «Структура»)",
            )


def check_unused_demos(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что каждую демонстрацию показывает манифест её сущности.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Неиспользуемые демонстрации.
    """
    used = {
        path.parent / DEMOS / f"{example.get('demo')}.json"
        for path, manifest in repo.manifests.items()
        for section in manifest["sections"]
        for example in section.get("examples", [])
    }
    for path in repo.elements:
        manifest = path.parent.with_name("docs.json")
        broken = manifest in repo.files and manifest not in repo.manifests  # о битом манифесте сообщает загрузка
        if path.parent.name == DEMOS and path not in used and not broken:
            yield Problem(path, "демонстрация не используется ни одним манифестом")


def _manifest_messages(repo: Repo, owner: Contract, manifest: dict[str, Json]) -> Iterator[str]:
    sections = manifest["sections"]
    if manifest["$ref"] != owner.name:
        yield f"$ref «{manifest['$ref']}»: ожидается «{owner.name}» — контракт рядом с манифестом"
    for i, section in enumerate(sections):
        yield from _section_messages(repo, owner, section, f"sections[{i}]")
    for name in duplicates(section["id"] for section in sections):
        yield f"id секции «{name}» повторяется"
    types = [section["type"] for section in sections]
    if types.count("platformSupport") != 1 or types[-1] != "platformSupport":
        yield f"секция platformSupport обязательна, одна и последняя {WHERE_SECTIONS}"


def _section_messages(repo: Repo, owner: Contract, section: dict[str, Json], at: str) -> Iterator[str]:
    kind, allowed = section["type"], SECTIONS[owner.layer]
    if kind not in allowed:
        yield f"{at}: type из {', '.join(sorted(allowed))} {WHERE_SECTIONS}"
        return
    if kind == "overview" and "title" in section:
        yield f"{at}: поле «title» не допускается в секции overview {WHERE_SECTIONS}"
    if kind != "overview" and "title" not in section:
        yield f"{at}: нет title"
    examples = section.get("examples", [])
    if not allowed[kind]:
        if examples:
            yield f"{at}: поле «examples» не допускается в секции {kind} {WHERE_SECTIONS}"
        return
    if not examples:
        yield f"{at}: нет примеров examples"
    if kind == "overview" and len(examples) > 1:
        yield f"{at}: в Overview компонента ровно один основной пример {WHERE_SECTIONS}"
    for j, example in enumerate(examples):
        yield from _example_messages(repo, owner, example, f"{at}.examples[{j}]")
    for name in duplicates(example["id"] for example in examples):
        yield f"{at}: id примера «{name}» повторяется"


def _example_messages(repo: Repo, owner: Contract, example: dict[str, str], at: str) -> Iterator[str]:
    is_component = owner.layer == "components"
    source, other = ("sample", "demo") if is_component else ("demo", "sample")
    if other in example:
        yield (
            f"{at}: {other} не допускается у {'компонента' if is_component else 'core'}, пример — {source} "
            "(docs/project/figma/manifest.md, «Примеры»)"
        )
    name = example.get(source, "")
    if is_component and not _sample_exists(repo, owner, name):
        yield (
            f"{at}: sample «{name}» — нет образца компонента; min и max не используются "
            "(docs/project/figma/manifest.md, «Примеры компонентов»)"
        )
    if not is_component and contract_path(owner).parent / DEMOS / f"{name}.json" not in repo.files:
        yield (f"{at}: demo «{name}» — нет файла в {DEMOS}/ сущности (docs/project/figma/manifest.md, «Демонстрации»)")


def _sample_exists(repo: Repo, owner: Contract, reference: str) -> bool:
    """Ищет образец по ссылке: `<имя>` своего компонента или `<Контракт>#<имя>`."""
    component, _, name = reference.rpartition("#")
    owners = [c for c in repo.registry if c.kind == "public" and c.layer == "components" and c.name == component]
    target: Contract | None = next(iter(owners), None) if component else owner
    if target is None or name in required_samples(target):
        return False
    path: Path = contract_path(target).parent / "samples" / f"{name}.json"
    return path in repo.files
````

Заменить `tools/validate.py` целиком:

````python
#!/usr/bin/env python3
"""Проверка контрактов, файлов значений и данных Figma.

Запуск: python3 tools/validate.py
Выход 1, если найдены ошибки. Зависимости: pip install -r tools/requirements.txt.
"""  # noqa: EXE001

import argparse
import sys
from pathlib import Path

try:
    import jsonschema  # noqa: F401 проверка, что зависимости установлены
    import markdown_it  # noqa: F401 проверка, что зависимости установлены
except ImportError as e:
    sys.exit(f"Нет пакета {e.name}: python3 -m pip install -r tools/requirements.txt")

from contracts import ROOT
from validation.check_contracts import check_contracts, check_reference_cycles, check_refs
from validation.check_documentation import check_elements, check_manifests, check_previews, check_unused_demos
from validation.check_figma import check_figma_components, check_figma_foundation, check_unrepresentable
from validation.check_layout import check_contract_folders, check_entities, check_ide_schemas, check_theme_names
from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
from validation.check_releases import check_checklist, check_release_versions
from validation.check_samples import check_sample_blocks, check_samples, check_screens
from validation.check_values import check_themes, check_values
from validation.load import load

# Все проверки tools/validation/: проверку, забытую здесь, находит tests/test_validate.py.
CHECKS = (
    check_contract_folders,
    check_entities,
    check_theme_names,
    check_ide_schemas,
    check_refs,
    check_reference_cycles,
    check_contracts,
    check_release_versions,
    check_checklist,
    check_values,
    check_themes,
    check_samples,
    check_sample_blocks,
    check_screens,
    check_preset_files,
    check_presets,
    check_preset_cycles,
    check_unrepresentable,
    check_figma_foundation,
    check_figma_components,
    check_elements,
    check_previews,
    check_manifests,
    check_unused_demos,
)


def report(root: Path) -> list[str]:
    """Проверяет репозиторий.

    Args:
        root: Корень репозитория.

    Returns:
        Строки ошибок без повторов: сначала ошибки чтения, затем проверок.
    """
    repo, problems = load(root)
    problems += [problem for check in CHECKS for problem in check(repo)]
    return list(dict.fromkeys(str(problem) for problem in problems))


def main() -> int:
    """Печатает ошибки репозитория.

    Returns:
        Код выхода: 1, если ошибки есть.
    """
    argparse.ArgumentParser(description=(__doc__ or "").splitlines()[0]).parse_args()
    lines = report(ROOT)
    for line in lines:
        print(line)
    print(f"Ошибок: {len(lines)}" if lines else "Ошибок нет")
    return 1 if lines else 0


if __name__ == "__main__":
    sys.exit(main())
````

Изменить `.coveragerc` (замер `pytest` другой — поставить его с округлением вниз и сообщить):

````diff
@@
 
 [report]
-fail_under = 72
+fail_under = 82
 # Скрипты в папках без __init__.py (PY-LINT-3): без этой строки непокрытый скрипт не попадает в отчёт.
 include_namespace_packages = True
````

- [ ] 3. Запустить `pytest tests/test_check_documentation.py tests/test_validate.py --no-cov` — `25 passed`
- [ ] 4. Запустить `ruff format --check` — `files already formatted`, `ruff check` — `All checks passed!`, `pytest` — порог покрытия пройден, `python3 tools/validate.py` — `Ошибок нет`
- [ ] 5. Коммит «Проверки документации вынесены, глобальный errors удалён» — тест и код вместе

### Приёмка
- [ ] Запустить `pytest` — тесты зелёные, порог `fail_under` пройден
- [ ] Запустить `ruff format --check` — `files already formatted`
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `python3 tools/bundle.py` — код выхода 0
- [ ] В отчёте `pytest` у файлов `tools/validation/` нет непокрытых строк
- [ ] В описании PR названы отличия от старого поведения: ошибки структуры `docs.json` и шаблонов — текстом `jsonschema` с местом в файле; смысловые проверки такого файла не запускаются; лишнее поле в дырке шаблона — ошибка, раньше не замечалось; «формат не канонический» удалено: ту же ошибку сообщает JSON-FMT-1
- [ ] Новые схемы есть в `.idea/jsonSchemas.xml`: повторный `python3 tools/sync.py` не меняет файлы
- [ ] Критерии цели:
  - [ ] каждая проверка — `check_*(repo)` из `CHECKS`: запустить `pytest tests/test_validate.py --no-cov` — `4 passed`
  - [ ] тест есть на каждое сообщение: в отчёте `pytest` у каждого `tools/validation/check_*.py` покрытие 100%
  - [ ] оба падения исправлены: запустить `pytest tests/test_load.py -k "broken_json or override_as_string" --no-cov` — `2 passed`
  - [ ] глобального `errors` нет: в `tools/validate.py` только `CHECKS`, `report`, `main`

## Открыто
- Нет

## После завершения
- Ручная проверка: в Android Studio открыть любой `figma.json` и `docs.json` — внизу окна указана схема «Отображение в Figma» и «Манифест документации».
