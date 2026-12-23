# README сущностей написаны по единому шаблону

**Цель:** 20 README сущностей в `contracts/` отвечают на то, чего не видно из контракта, по одному шаблону, который записан в правилах проекта и проверяется валидатором.
**Архитектура:** шаблон и правило `CTR-FILE-3` — в `docs/project/contracts/files.md`, проверка — в новом модуле `tools/validation/check_readmes.py`. На время перевода README старого формата узнаётся по разделу «Назначение» и проверяется старым кодом; после перевода старый код удаляется.
**Стек:** Markdown, Python 3.11, markdown-it-py, pytest, ruff; команды `task`.

---

## Ограничения
- В `long/416-entity-readme-template` напрямую не отправлять: правило репозитория пускает только PR с проверкой `check`.
- Не трогать: код `figma-plugin/src/documentation.ts` (кроме комментария в строке 42, согласовано на ревью плана), секции `usage` в `docs.json` — раздел Usage в Figma станет пустым, описания в Figma — отдельная задача.
- Не менять контракты, образцы и `themes/`: README описывает то, что есть. README и контракт расходятся — вопрос пользователю. Исключение — описание `enabled` в `contracts/components/pressable/Pressable.json:43` (задача 21; груминг, 2026-12-24, пункт 6/8): иначе README и контракт противоречат друг другу.
- Текст README меняется только после ответа «да» пользователя (решение 13 груминга). Тексты PR 3, PR 4 и PR 5 согласованы (груминг и план, 2026-12-23 и 2026-12-24), блоки выполняет `/execute`; они переносятся дословно.
<!-- Упёрся в ограничение — остановись, новый круг обсуждения с пользователем. -->

## Обзор
- Что реализуется: шаблон README сущности, его проверка, перевод всех README, удаление старого формата и вставки образцов.
- Какую проблему решает: 10 859 строк README, из них ≈ 8 340 — вставленный JSON и ≈ 490 — Kotlin, который расходится с контрактом. Ответ на вопрос «кнопка выключена, куда уйдёт нажатие?» стоит седьмым пунктом после таблиц и кода.
- Как встраивается: скиллы и агенты начинают с `docs/project/README.md`; его строка о сущностях ведёт в `files.md`, где лежит шаблон. Забытый шаблон ловит `validate.py`.
- Критерии цели:
  - шаблон и `CTR-FILE-3` записаны в `docs/project/contracts/files.md`, туда ведут `docs/project/README.md` и `new-component.md`;
  - все 20 README написаны по шаблону;
  - `validate.py` отклоняет README не по шаблону, старого формата в валидаторе нет;
  - `tools/sync.py` не меняет README;
  - факты об отрисовке в Figma, которых не было в `render.md`, перенесены туда;
  - каждый открытый вопрос старых README — в задаче или удалён с согласия пользователя;
  - плагин собирается и строит документацию без ошибок;
  - итоговый PR сливается в `dev` без конфликтов.

## Контекст
- Задействованные файлы:
  - `tools/validation/check_layout.py:18-31`, `:80-86`, `:132-157` — разделы старого README и разметка раздела «Рекомендации по использованию»;
  - `tools/validation/check_samples.py:38-65` — ссылки на `min` и `max`, блоки образцов;
  - `tools/generation/samples.py:95-153` — `render`: вставка образцов в README; `tools/sync.py:27-36` — её вызов;
  - `tools/validation/load.py:82` — `Repo.readmes`: все `README.md` репозитория, не только сущностей;
  - `tools/validate.py:28` — `CHECKS`; забытую проверку ловит `tests/test_validate.py:12`.
- Паттерны: проверка — функция `check_*(repo) -> Iterator[Problem]`; ошибка — `Problem(path, message, line)` (`tools/validation/problem.py`); тест на каждое сообщение.
- Зависимости: #413 закрыта, её изменения в `dev` — `b5cc78c` (#424); в long-ветку они приходят в PR 2. Она правит и `files.md` («Образцы»), `check_samples.py`, `samples.py`, `contracts.py`, `format.md`; с правками плана пересекается только импорт в `check_samples.py` (задача 4). #417 — исследование о платформах — уже заведено.
- Свежий `dev` (2026-12-24): в нём #434 — генератор и модуль `kotlin/renderers`. Репозиторий сливает PR только через squash, поэтому git не знает, что #424 уже в long-ветке, и обычное слияние `dev` даёт конфликты. `dev` вливается один раз, в ветке итогового PR: «После завершения».
- Исходное состояние: `validate.py` — «Ошибок нет», `pytest` — 417 тестов. В корне репозитория `pytest` сейчас падает по покрытию (36 %): замер захватывает копии в `.worktrees/`. Выполняй в ворктри (замер там — только её файлы) или когда `.worktrees/` пуст.

## Структура файлов

PR 1 — шаблон и проверка:
- Создать: `tools/validation/check_readmes.py` — проверка README сущностей по шаблону; вход: `check_readmes(repo: Repo) -> Iterator[Problem]`, `is_old(text: str) -> bool`
- Создать: `tests/test_check_readmes.py` — тест на каждое сообщение
- Изменить: `tools/validation/check_layout.py:85` — старые разделы проверяются только у README старого формата
- Изменить: `tools/validation/check_samples.py:49` — блоки образцов проверяются только у README старого формата
- Изменить: `tests/test_check_layout.py`, `tests/test_check_samples.py:41` — README по шаблону старые проверки пропускают
- Изменить: `tools/validate.py:22`, `:30` — `check_readmes` в `CHECKS`
- Изменить: `.coveragerc` — `fail_under`, если замер вырос до целого процента (и в PR 6)
- Изменить: `docs/project/contracts/files.md:134-172`, конец файла — шаблон, `CTR-FILE-3`
- Изменить: `docs/project/README.md:9` — строка таблицы ведёт к шаблону и при правке одного README
- Изменить: `docs/project/contracts/new-component.md:3`, `:12`, конец — ссылка на шаблон, компонент-фрейм
- Изменить: `docs/project/figma/manifest.md:77-80` — подмножество Markdown раздела Usage
- Изменить: `docs/project/figma/documentation.md:53`, `:152` — когда Usage не выводится, ссылка на подмножество Markdown
- Изменить: `docs/project/figma/render.md:133`, `:185`, `:190`, `:249` — факты из README, которых там нет

PR 2 — свежий `dev`:
- Изменить: `tools/validation/check_samples.py:7` — конфликт импорта: нужны и `is_old`, и `takes_no_items`; остальные файлы приходят из `dev` без правок

PR 3, 4, 5 — README:
- Изменить: `contracts/foundation/{borderWidth,colorRole,cornerRadius,elevation,icon,size,spacing,typographyRole}/README.md`
- Изменить: `contracts/core/{appearance,component,layout,padding}/README.md`
- Изменить: `contracts/foundation/{borderWidth,cornerRadius,elevation}/README.md` — ещё раз, в PR 4: «Когда использовать» без повтора описаний шкалы
- Изменить: `contracts/core/event/README.md`, `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/README.md`
- Изменить: `contracts/components/pressable/Pressable.json:43` — в PR 5: нажатие на выключенный `Pressable` не уходит к внешнему
- Изменить: `docs/project/contracts/files.md:218-219` — в PR 5: пример `CTR-FILE-3` о том же

PR 6 — уборка:
- Изменить: `tools/validation/check_readmes.py`, `check_layout.py`, `check_samples.py`, `tools/validate.py`, `tools/generation/samples.py`, `tools/sync.py` — старый формат удалён
- Изменить: `tests/test_check_readmes.py`, `tests/test_check_layout.py`, `tests/test_check_samples.py` — его тесты удалены
- Изменить: `docs/project/contracts/files.md` — строка о переходе удалена
- Изменить: `docs/project/contracts/format.md`, `docs/project/figma/render.md` — ссылки `#варианты` → новые разделы README или файл контракта
- Изменить: `docs/project/figma/manifest.md:89` — пример разметки без ссылки на README `Badge`: такого пункта в нём больше нет
- Изменить: `tools/registry/contracts.py`, `figma-plugin/src/render.ts` — комментарии, докстринги и сообщение ведут в новые разделы README, а правила, которых в README нет, — в файл контракта; в `contracts.py:44` — ссылка на проверку рисунка вместо README `Icon`
- Изменить: `.coveragerc` — `fail_under` 94 → 95
- Изменить: `figma-plugin/src/documentation.ts:42` — только комментарий: где описано подмножество Markdown
- Изменить: `docs/project/architecture/README.md`, `docs/project/architecture/bundle.md:44`, `figma/releaseChecklist.json:121` — описания старого README

## Прогресс
- `[x]` — сразу после завершения; ➕ — новая задача (только с согласия пользователя); ⚠️ — проблема или блокер.
- Отклонение от объёма — обнови план. Всё — не молча: сообщай пользователю.
- План синхронен с фактической работой.
- Вставки Markdown (блоки `md`) сдвинуты на 2 пробела, чтобы их заголовки не путались с заголовками плана: при переносе в файл этот отступ убирается.

## Обзор решения
- Подходы: из груминга — постоянные разделы по вопросам читателя.
- Решения:
  - Проверка — в отдельном модуле `check_readmes.py`, а не в `check_layout.py` и `check_samples.py` (изменено при плане, решения 11 и 14): у модуля одна ответственность, меньше конфликтов с #413, а уборка — удаление старого кода.
  - README старого формата узнаётся по строке `## Назначение`: смешанный README не проходит ни старую, ни новую проверку.
  - Пустой раздел — ошибка валидатора (дополнение к решению 11): иначе правило «пустой раздел не пишется» держалось бы на ревью.
  - README не перечисляет значения шкалы с их назначением, если оно уже есть в `description` контракта (груминг, 2026-12-23, спор из PR 3): `CTR-FILE-3` действует без исключений. Отклонено: оставить списки и записать исключение в `files.md` — назначение осталось бы в двух местах.
- Как вписывается в систему: набор плагина (`texts`) по-прежнему содержит разделы README, меняются их заголовки; формат набора прежний.
- Обратная совместимость: не нужна — README читают люди, агенты и плагин; плагин без раздела «Рекомендации по использованию» работает (`figma-plugin/src/documentation.ts:163`, `:303`).
- Запасной: свои заголовки `##` у сущности — переходим, если при переводе README факт не ложится ни в один раздел шаблона; решает пользователь.
- Отклонено: свои заголовки-вопросы у каждой сущности — это не шаблон, README разойдутся.

## Технические детали

### Перевод README

Тексты всех README согласованы с пользователем и лежат в задачах плана целиком. В README нет тем и ролей темы `default`: роли и их величины «задаёт продукт» (груминг, 2026-12-23).

Куда идёт содержимое старых разделов:

| Было | Стало |
|------|-------|
| «Назначение» | вводный абзац и «Когда использовать» |
| «Состав», таблицы полей и величин, Kotlin, JSON-образцы | удаляется: видно из каталога и контракта |
| колонки Compose и SwiftUI, приёмы платформ | удаляется: найденные ловушки уже в #417 |
| правила под таблицами «Вариантов» | «Поведение», подразделы `###` по темам |
| «Рекомендации по использованию» | «Когда использовать» или «Поведение» — по смыслу |
| причины («нет, потому что…») | «Почему так» |
| «Не проверено», «пока», «предполагается» | #417, задача или удалить — решает пользователь |

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: шаблон README сущности записан в правилах и проверяется
  - [x] Задача 1: Валидатор проверяет README по шаблону
  - [x] Задача 2: Шаблон и правило в документации проекта
  - [x] Задача 3: Факты об отрисовке в Figma — в `render.md`
  - [x] Приёмка
- PR 2: long-ветка содержит свежий `dev`
  - [x] Задача 4: `dev` с #413 — в long-ветке
  - [x] Приёмка
- PR 3: README `foundation` — по шаблону
  - [x] Задача 5: README `foundation`
  - [x] Приёмка
- PR 4: README `core` без `Event` — по шаблону, README шкал не повторяют описания значений
  - [x] Задача 6: README `Padding`
  - [x] Задача 7: README `Layout`
  - [x] Задача 8: README `Appearance`
  - [x] Задача 9: README `Component`
  - [x] Задача 20: README `Elevation`, `BorderWidth`, `CornerRadius` без повтора контракта
  - [x] Приёмка
- PR 5: README `Event` и компонентов — по шаблону
  - [x] Задача 10: README `Event`
  - [x] Задача 11: README `Badge`
  - [x] Задача 12: README `Image`
  - [x] Задача 13: README `Text`
  - [x] Задача 14: README `Container`
  - [x] Задача 15: README `Pressable`
  - [x] Задача 16: README `TextField`
  - [x] Задача 17: README `ScrollList`
  - [x] Задача 21: Нажатие на выключенный `Pressable` — в контракте и правилах
  - [x] Приёмка
- PR 6: старого формата README в репозитории нет
  - [x] Задача 18: Валидатор и `sync.py` без старого формата
  - [x] Задача 19: Ссылки и описания — на новые разделы
  - [x] Приёмка

**После завершения** (внешнее, без чекбоксов):
- слияние свежего `dev` в ветке итогового PR `task/416-final`
- запуск плагина в Figma: документация строится без ошибок

## PR 1: шаблон README сущности записан в правилах и проверяется
**Объём:** `tools/validation/`, `tools/validate.py`, `tests/` — проверка; `docs/project/` — шаблон, правило, факты о Figma; ≈ 14–15 файлов

### Задача 1: Валидатор проверяет README по шаблону
- Создать: `tools/validation/check_readmes.py` — проверка README сущностей по шаблону
- Создать: `tests/test_check_readmes.py` — тест на каждое сообщение
- Изменить: `tools/validation/check_layout.py:85`, `tools/validation/check_samples.py:49`, `tools/validate.py:22` — старые проверки только для старых README, новая — в `CHECKS`
- Изменить: `tests/test_check_layout.py`, `tests/test_check_samples.py` — README по шаблону старые проверки пропускают; README в тестах блоков — старого формата
- Изменить: `.coveragerc` — только если замер вырос до целого процента

- [x] 1. Тест: `tests/test_check_readmes.py`

```python
from pathlib import Path

import pytest

from validation.check_readmes import SECTIONS, check_readmes
from validation.repo import Repo

FOLDER = Path("contracts/components/badge")
README = FOLDER / "README.md"
WHERE = "(docs/project/contracts/files.md, «README сущности»)"
INTRO = "# Badge\n\nМетка на углу.\n"
WHEN = "\n## Когда использовать\n\nСчётчик.\n"
EXAMPLES = "\n## Примеры\n\n- [Счётчик](samples/count.json)\n"


def report(text: str, *samples: str) -> list[str]:
    files = {README, Path("docs/a.md"), *(FOLDER / "samples" / f"{name}.json" for name in samples)}
    return [str(problem) for problem in check_readmes(Repo(files=frozenset(files), readmes={README: text}))]


def test_full_readme() -> None:
    text = f"{INTRO}{WHEN}\n## Поведение\n\n### Нажатие\n\nНет.\n\n## Почему так\n\nПросто.\n{EXAMPLES}"

    assert report(text, "count", "min", "max") == []


def test_only_required_parts() -> None:
    assert report(INTRO + WHEN) == []


@pytest.mark.parametrize("text", ["# Badge\n", "# Badge\n\n- пункт\n"])
def test_no_intro(text: str) -> None:
    assert report(text + WHEN) == [f"{README}: под заголовком нет вводного абзаца {WHERE}"]


@pytest.mark.parametrize(
    "titles",
    [
        ["Когда использовать", "Состав"],
        ["Поведение", "Когда использовать"],
        ["Когда использовать", "Поведение", "Поведение"],
    ],
)
def test_foreign_sections(titles: list[str]) -> None:
    text = INTRO + "".join(f"\n## {title}\n\nТекст.\n" for title in titles)

    assert report(text) == [f"{README}: разделы {titles}, допустимы по порядку {SECTIONS} {WHERE}"]


def test_no_required_section() -> None:
    assert report(f"{INTRO}\n## Поведение\n\nТекст.\n") == [f"{README}: нет раздела «Когда использовать» {WHERE}"]


def test_empty_section() -> None:
    assert report(f"{INTRO}{WHEN}\n## Поведение\n") == [
        f"{README}: раздел «Поведение» пуст: пустой раздел не пишется {WHERE}"
    ]


@pytest.mark.parametrize("block", ["```json\n{}\n```", "    отступ", "- пункт\n\n  ```\n  a\n  ```"])
def test_code_block(block: str) -> None:
    line = 11 if block.startswith("-") else 9

    assert report(f"{INTRO}{WHEN}\n{block}\n") == [f"{README}:{line}: блок кода: в README только код в строке {WHERE}"]


@pytest.mark.parametrize("text", [INTRO + WHEN, f"{INTRO}{WHEN}\n[Счётчик](samples/count.json)\n"])
def test_sample_not_in_examples(text: str) -> None:
    assert report(text, "count") == [f"{README}: в разделе «Примеры» нет ссылки на samples/count.json {WHERE}"]


def test_links() -> None:
    text = "[a](../../../docs/a.md#раздел) [b](#поведение) [c](https://example.com) [d](../badge)"

    assert report(f"{INTRO}{WHEN}\n{text}\n") == []


@pytest.mark.parametrize("target", ["samples/lost.json", "../../../../a.md"])
def test_broken_link(target: str) -> None:
    assert report(f"{INTRO}{WHEN}\n![a]({target})\n") == [f"{README}: ссылка на несуществующий файл {target} {WHERE}"]


def test_other_and_old_readmes_not_checked() -> None:
    texts = {Path("docs/README.md"): "# Docs\n", README: "# Badge\n\n## Назначение\n"}

    assert list(check_readmes(Repo(readmes=texts))) == []
```

- [x] 2. Минимальный код: `tools/validation/check_readmes.py`

```python
"""Проверки README сущностей по шаблону (docs/project/contracts/files.md, «README сущности»)."""

import itertools
import posixpath
import re
from collections.abc import Iterator
from pathlib import Path
from urllib.parse import unquote

from markdown_it import MarkdownIt
from markdown_it.token import Token

from validation.problem import Problem
from validation.repo import Repo

WHERE = "(docs/project/contracts/files.md, «README сущности»)"
REQUIRED_SECTION = "Когда использовать"
EXAMPLES_SECTION = "Примеры"
SECTIONS = [REQUIRED_SECTION, "Поведение", "Почему так", EXAMPLES_SECTION]
GENERATED = ("min", "max")  # образцы из контракта: в README о них сказать нечего
CODE_BLOCKS = ("fence", "code_block")
EXTERNAL = re.compile(r"[a-z][a-z0-9+.-]*:")
HEADING_TOKENS = 3  # открытие, текст и закрытие заголовка
MARKDOWN = MarkdownIt("commonmark").enable("table")
# До конца перевода README (#416): по этому разделу узнаётся README старого формата.
OLD_SECTION = "## Назначение"


def is_old(text: str) -> bool:
    """Узнаёт README старого формата: его проверяют check_layout и check_samples.

    Args:
        text: Текст README.

    Returns:
        True, если README ещё не переведён на шаблон.
    """
    return OLD_SECTION in text.splitlines()


def check_readmes(repo: Repo) -> Iterator[Problem]:
    """Проверяет README сущностей: вводный абзац, разделы, блоки кода, образцы и ссылки.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Отступления от шаблона.
    """
    folders = {parent for path in repo.files for parent in path.parents}
    for path, text in sorted(repo.readmes.items()):
        if path.parts[0] != "contracts" or is_old(text):
            continue
        tokens = MARKDOWN.parse(text)
        sections = _sections(tokens)
        yield from _structure_problems(path, tokens, sections)
        yield from _code_problems(path, tokens)
        yield from _example_problems(repo, path, sections)
        for target in _links(tokens):
            if not EXTERNAL.match(target) and _resolve(path, target) not in repo.files | folders:
                yield Problem(path, f"ссылка на несуществующий файл {target} {WHERE}")


def _sections(tokens: list[Token]) -> list[tuple[str, list[Token]]]:
    """Разделы второго уровня по порядку: заголовок и токены текста под ним."""
    starts = [i for i, token in enumerate(tokens) if token.type == "heading_open" and token.tag == "h2"]
    return [
        (tokens[start + 1].content, tokens[start + HEADING_TOKENS : end])
        for start, end in itertools.pairwise([*starts, len(tokens)])
    ]


def _structure_problems(path: Path, tokens: list[Token], sections: list[tuple[str, list[Token]]]) -> Iterator[Problem]:
    if len(tokens) <= HEADING_TOKENS or tokens[HEADING_TOKENS].type != "paragraph_open":
        yield Problem(path, f"под заголовком нет вводного абзаца {WHERE}")
    titles = [title for title, _ in sections]
    if titles != [title for title in SECTIONS if title in titles]:
        yield Problem(path, f"разделы {titles}, допустимы по порядку {SECTIONS} {WHERE}")
    if REQUIRED_SECTION not in titles:
        yield Problem(path, f"нет раздела «{REQUIRED_SECTION}» {WHERE}")
    for title, content in sections:
        if not content:
            yield Problem(path, f"раздел «{title}» пуст: пустой раздел не пишется {WHERE}")


def _code_problems(path: Path, tokens: list[Token]) -> Iterator[Problem]:
    for token in tokens:
        if token.type in CODE_BLOCKS:
            yield Problem(path, f"блок кода: в README только код в строке {WHERE}", line=(token.map or [0])[0] + 1)


def _example_problems(repo: Repo, path: Path, sections: list[tuple[str, list[Token]]]) -> Iterator[Problem]:
    shown = {
        _resolve(path, target) for title, content in sections if title == EXAMPLES_SECTION for target in _links(content)
    }
    for sample in sorted(file for file in repo.files if file.parent == path.parent / "samples"):
        if sample.stem not in GENERATED and sample not in shown:
            yield Problem(path, f"в разделе «{EXAMPLES_SECTION}» нет ссылки на samples/{sample.name} {WHERE}")


def _links(tokens: list[Token]) -> list[str]:
    """Цели ссылок и картинок в порядке текста."""
    parts = [part for token in tokens for part in (token.children or ())]
    return [str(part.attrs.get("href", part.attrs.get("src"))) for part in parts if part.type in ("link_open", "image")]


def _resolve(readme: Path, target: str) -> Path:
    """Путь цели ссылки от корня репозитория; ссылка внутри файла — сам README."""
    file = unquote(target.partition("#")[0])
    return Path(posixpath.normpath((readme.parent / file).as_posix())) if file else readme
```

- [x] 3. Падающие тесты: старые проверки пропускают README по шаблону

`tests/test_check_layout.py`, после `test_readme_sections`:
```python
def test_readme_by_template_skipped() -> None:
    assert readme("", ["Когда использовать"]) == []
```

`tests/test_check_samples.py`, после `test_readme_without_links`:
```python
def test_readme_by_template_skipped() -> None:
    repo = Repo(files=frozenset(VALID), registry=REGISTRY, json=VALID, readmes={README: "# Image\n"})

    assert [str(problem) for problem in check_sample_blocks(repo)] == []
```

- [x] 4. Запустить `pytest tests/test_check_layout.py tests/test_check_samples.py --no-cov -k by_template` — `2 failed`: «разделы ['Когда использовать'], ожидаются ['Назначение', …]» и «нет ссылки на samples/min.json»
- [x] 5. Подключить проверку и оставить старые проверки старым README

`tools/validate.py` — импорт после `check_presets`, строка в `CHECKS` после `check_entities`:
```python
from validation.check_readmes import check_readmes
```
```python
    check_entities,
    check_readmes,
    check_theme_names,
```

`tools/validation/check_layout.py` — импорт перед `from validation.problem import Problem` и условие в `check_entities`:
```python
from validation.check_readmes import is_old
```
```python
        elif is_old(repo.readmes.get(readme, "")):
            yield from _readme_problems(readme, MARKDOWN.parse(repo.readmes[readme]))
```

`tools/validation/check_samples.py` — тот же импорт и условие в `check_sample_blocks`:
```python
        if contract.kind != "public" or not is_old(repo.readmes.get(readme, "")):
            continue
```

`tests/test_check_samples.py` — импорт перед `from validation.check_samples import …` и функция `blocks`; строка в конце не сдвигает номера строк в ожидаемых сообщениях:
```python
from validation.check_readmes import OLD_SECTION
```
```python
def blocks(text: str, *broken: Path) -> list[str]:
    readmes = {README: f"{text}\n{OLD_SECTION}"}
    repo = Repo(files=frozenset({*VALID, *broken}), registry=REGISTRY, json=VALID, readmes=readmes)
    return [str(problem) for problem in check_sample_blocks(repo)]
```

- [x] 6. Запустить `pytest tests/test_check_readmes.py tests/test_check_layout.py tests/test_check_samples.py tests/test_validate.py --no-cov` — `passed`, упавших нет
- [x] 7. Запустить `ruff format --check` — `98 files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `437 passed`, покрытие ≥ 94 % (на копии — 94,57 %); `python3 tools/validate.py` — `Ошибок нет`
- [x] 8. Замер ≥ 95 % — поднять `fail_under` в `.coveragerc` до замера с округлением вниз; меньше — не менять
- [x] 9. Коммит — тест и код вместе

### Задача 2: Шаблон и правило в документации проекта
- Изменить: `docs/project/contracts/files.md:134-172` — раздел «README сущности» заменяется целиком; `CTR-FILE-3` — в конец файла
- Изменить: `docs/project/README.md:9`, `docs/project/contracts/new-component.md`, `docs/project/figma/manifest.md:77-80`, `docs/project/figma/documentation.md:53`, `:152`

Тест: не применим — документация без логики; проверки языка не применимы.

- [x] 1. `docs/project/contracts/files.md`: раздел `## README сущности` до `## Правила` заменить на:

  `````md
  ## README сущности

  Каждый каталог сущности содержит `README.md`. Он отвечает человеку и агенту на то, чего не видно из контракта: когда
  брать сущность, как она себя ведёт и почему сделана так. Новый README — копия заготовки:

  ````md
  # <Имя контракта>

  <Что это — одна-две фразы.>

  ## Когда использовать

  <Типичные случаи. Если случай не подходит — что взять вместо.>

  ## Поведение

  ### <Тема, например «Нажатие»>

  <Что произойдёт в ситуации, на которую контракт не отвечает.>

  ## Почему так

  <Решение, которое удивляет, и его причина.>

  ## Примеры

  - [<Что показывает>](samples/<случай>.json) — <на что смотреть>.
  ````

  | Часть | Вопрос читателя | Когда пишется |
  |-------|-----------------|---------------|
  | абзац под заголовком | Что это? | всегда |
  | «Когда использовать» | Мой ли это случай, а если нет — что взять? | всегда |
  | «Поведение» | Что произойдёт, если…? Подразделы `###` — по темам. | есть что сказать сверх контракта |
  | «Почему так» | Почему не иначе? | есть неочевидное решение |
  | «Примеры» | Где посмотреть готовую модель? | есть именованные образцы: ссылка на каждый и фраза о нём |

  1. Названия и порядок разделов — как в заготовке, пустой раздел не пишется, других разделов `##` нет. Это проверяет
     валидатор, вместе с вводным абзацем, блоками кода, ссылками на именованные образцы и целями ссылок.
  2. Шаблон один для `foundation`, `core` и `components`.
  3. Чего в README нет и где это лежит:

     | Не пишется | Где лежит |
     |------------|-----------|
     | блоки кода и JSON; фрагмент значения — кодом в строке: `"content": { "plain": "Привет" }` | `samples/` |
     | список файлов каталога | сам каталог, [Структура каталогов](#структура-каталогов) |
     | поля, типы, величины, статусы платформ | контракт и [темы](values.md#темы) |
     | реализация на Compose и SwiftUI | библиотека компонентов платформы. Описанное поведение на платформе невыполнимо — повод пересмотреть компонент |
     | открытые вопросы и планы | задачи на GitHub |
     | отрисовка в Figma | [render.md](../figma/render.md) |

     Таблица в README допустима, если это правило, а не копия контракта: например, какое дерево рисуется в каком состоянии.

  README, которые ещё не переведены на шаблон (#416), узнаются по разделу «Назначение» и проверяются по прежним правилам.
  `````

- [x] 2. `docs/project/contracts/files.md`: в конец файла добавить:

  ````md

  ### CTR-FILE-3. README сущности отвечает на то, чего не видно из контракта
  Почему: копия контракта расходится с ним, а ответ на вопрос читателя теряется среди таблиц.
  Проверка: `validate.py` — разделы, блоки кода, ссылки; ревью — повтор контракта и пересказ реализации

  ```text
  // Запрещено — повтор контракта и реализация на платформе
  `enabled` — boolean, по умолчанию `true`. Compose: `Modifier.clickable(enabled, …)`.

  // Разрешено — ответ на вопрос «кнопка выключена, куда уйдёт нажатие?»
  Выключенный `Pressable` нажатие не перехватывает: оно уходит к внешнему `Pressable`, а кликабельные узлы дерева
  `disabled` работают.
  ```
  ````

- [x] 3. `docs/project/README.md:9`: первую ячейку строки «обсуждаешь или меняешь модель в `contracts/`» заменить на «обсуждаешь, добавляешь или меняешь сущность в `contracts/`: модель или README»; остальные ячейки прежние
- [x] 4. `docs/project/contracts/new-component.md`:
  - в строке 3 предложение «Компонент, который рисуется фреймом и не имеет `figma.json`, — отдельный перечень мест в README самого компонента (`Container`, `Pressable`, `ScrollList`).» заменить на «Компонент, который рисуется фреймом и не имеет `figma.json`, — ещё и [Компонент-фрейм](#компонент-фрейм).»;
  - строку `| README компонента, «Варианты» | описать поведение и реализацию на платформах |` заменить на `| README компонента | заполнить по [шаблону](files.md#readme-сущности) |`;
  - в конец файла добавить:

  ```md

  ## Компонент-фрейм

  Компонент без `figma.json`, который рисуется фреймом: `Container`, `Pressable`, `ScrollList`. Имя добавляется вручную:

  | Где | Что сделать |
  |-----|-------------|
  | `tools/registry/contracts.py`, `FRAMES` | добавить идентификатор контракта |
  | `figma-plugin/src/checklist.ts`, `FRAMES` | добавить идентификатор контракта |
  | `figma-plugin/src/render.ts`, `FRAMES` | добавить имя |
  | описания, где такие компоненты перечислены поимённо | найти: `git grep -nE "Pressable.*ScrollList" -- "*.md"` |
  ```

- [x] 5. `docs/project/figma/manifest.md`, «Источники текстов»:
  - пункт 2 заменить на: «2. Раздел README находится по заголовку «Рекомендации по использованию». [Шаблон README](../contracts/files.md#readme-сущности) такого раздела не содержит: у README по шаблону секция Usage не выводится.»;
  - первое предложение пункта 5 заменить на: «5. Раздел «Рекомендации по использованию» записан подмножеством Markdown: абзацы, маркированные и нумерованные списки, код в строке, жирный текст и ссылки. Таблиц, блоков кода, подзаголовков, цитат, картинок и HTML в нём нет.»;
  - в таблице источников у строки «Рекомендации по использованию» убрать ссылку в скобках: `Раздел README «Рекомендации по использованию»`
- [x] 6. `docs/project/figma/documentation.md`: в строке 53 «Пустой раздел не выводится.» заменить на «Раздела нет или он пуст — Usage не выводится.»; в строке 152 ссылку `[README сущности](../contracts/files.md#readme-сущности)` заменить на `[Источники текстов](manifest.md#источники-текстов)`
- [x] 7. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] 8. Коммит

### Задача 3: Факты об отрисовке в Figma — в `render.md`
- Изменить: `docs/project/figma/render.md:133`, `:185`, `:190`, `:249` — факты, которые есть только в README `Container`, `Text` и `TextField`

Название «Сборка макетов в Figma» не менять: на него ссылается пункт 12 в `figma/releaseChecklist.json:112`.

Тест: не применим — документация без логики. Остальные факты о Figma из README сверены с `render.md` и `mapping.md`: они там есть.

- [x] 1. «Контейнер», после пункта 2 добавить:

  ```md

  ### Сборка макетов в Figma

  Дизайнер собирает макет из тех же слоёв, что рисует плагин:

  - Раскладка — фреймы с Auto Layout: строка, колонка, перенос; наложение — фрейм без Auto Layout. Такой фрейм и есть
    контейнер.
  - Внутри — только экземпляры компонентов библиотеки и такие же фреймы. Прямоугольники, группы и тексты без компонента
    `Text` на платформах не отрисовываются.
  - Промежутки и отступы — переменными `Spacing`, заливка и обводка — `ColorRole`, скругление — `CornerRadius`, тень —
    стилем `Elevation`. Числа без переменных в модель не переносятся.
  - Настройки фрейма, которых нет в свойствах контейнера, на платформах не воспроизводятся.
  - Слой называется по компоненту: `Container`, `Text`, `Badge`. Смысловое имя — через ` · `: `Container · header`. Оно
    становится `id` модели, поэтому пишется camelCase латиницей и не повторяется в макете. Элементам без `id` (например,
    повторяющимся в списке) имя не нужно.
  ```

- [x] 2. «Текст с символами», в конец пункта 2 («Размер символа») добавить: «Замена текстового стиля в экземпляре размер символа не меняет: тогда его задают вручную.»
- [x] 3. «Текст с символами», после пункта 4 добавить:

  ```md
  5. **Чего нет в Figma.** `truncation` не отображается: многоточие только в конце текста. По вертикали текст прижат к
     верху слоя (`textAlignVertical = TOP`).
  ```

- [x] 4. «Поле ввода», в конец пункта 8 («Свойства Figma») добавить: «Свойств Figma для `color.highlighted`, `clearButton.visibility`, `autofocus`, `keyboard` и `events` нет.»
- [x] 5. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] 6. Коммит

### Приёмка
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `437 passed`, покрытие ≥ 94 %
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `grep -q 'CTR-FILE-3' docs/project/contracts/files.md` — код выхода 0
- [x] Что даёт этот PR — проверено: README по шаблону проходит, README со старыми разделами проходит, смешанный — нет
- [x] Крайние случаи обработаны: README вне `contracts/`, ссылка на каталог, ссылка внутри файла, внешняя ссылка

## PR 2: long-ветка содержит свежий `dev`
**Объём:** слияние `origin/dev` с #424 (события компонентов, #413); своих правок — 1 файл, `tools/validation/check_samples.py`

Остальные файлы диффа уже прошли ревью и слиты в `dev`: в этом блоке их не правят, замечания к ним — не к этому PR.

### Задача 4: `dev` с #413 — в long-ветке
- Изменить: `tools/validation/check_samples.py:7` — конфликт импорта

Тест: новых нет — поведение не меняется; обе стороны конфликта покрыты: `is_old` — `tests/test_check_samples.py::test_readme_by_template_skipped`, `takes_no_items` — тесты #424 в том же файле.

- [x] 1. Запустить `git fetch origin`, затем `git merge --no-commit origin/dev` — `CONFLICT (content): Merge conflict in tools/validation/check_samples.py`. Конфликт в другом файле — `git merge --abort` и остановиться: вопрос пользователю
- [x] 2. В `tools/validation/check_samples.py` вместо всего блока конфликта, вместе с маркерами, — две строки:
```python
from registry.contracts import COMPONENT, LOWER_CAMEL, ROOT, SCREENS, Contract, Registry, has_default, takes_no_items
from validation.check_readmes import is_old
```
- [x] 3. Запустить `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `465 passed` или больше, покрытие ≥ 94 %; `python3 tools/validate.py` — `Ошибок нет`; `python3 tools/sync.py` — вывод пуст
- [x] 4. Завершить слияние: `git add tools/validation/check_samples.py`, затем `git commit --no-edit`. `task commit` здесь не подходит: git не коммитит часть файлов во время слияния
- [x] 5. Коммит отметок плана — `task commit`, в «Файлах» — `plans/entity-readme-template.md`

### Приёмка
- [x] Запустить `git merge-base --is-ancestor b5cc78c HEAD` — код выхода 0: `dev` с #424 в ветке
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `passed`, покрытие ≥ 94 %
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `sh -c 'test -z "$(python3 tools/sync.py)"'` — код выхода 0: менять нечего
- [x] Что даёт этот PR — проверено: README `Event` и компонентов в ветке — в версии с #413

## PR 3: README `foundation` — по шаблону
**Объём:** `contracts/foundation/*/README.md` — перевод; ≈ 8 файлов

Выполняет `/execute`: тексты согласованы на груминге 2026-12-23.

### Задача 5: README `foundation`
- Изменить: `contracts/foundation/{borderWidth,colorRole,cornerRadius,elevation,icon,size,spacing,typographyRole}/README.md`

Тест: не применим — документация без логики; формат проверяет `validate.py`.

Каждый README заменяется целиком. Тексты переносятся дословно, отступ в 2 пробела убирается. Текст не проходит проверку или расходится с контрактом — не правь его сам, это вопрос пользователю.

Решено на груминге:
- тем, ролей темы `default` и таблиц ролей в README нет;
- требований к рисунку SVG в README `Icon` нет, комментарий `tools/registry/contracts.py:44` поправит задача 19;
- `figma-plugin/src/render.ts:15` ссылается на пару `light` и `dark` у `custom` — она в «Поведении» README `ColorRole`;
- открытые вопросы: проверки на платформах — #417, `inverseSurface` — #425, Dynamic Type — #323, генерация иконок — #355, остальные удалены с согласия пользователя.

- [x] 1. Шкалы:
  `contracts/foundation/borderWidth/README.md`:
  ```md
  # BorderWidth

  Толщина обводок и разделителей: одна шкала для всех компонентов.

  ## Когда использовать

  - `s` — обычная обводка: поля ввода, карточки, разделители.
  - `m` — выделение состояния: фокус, выбранный элемент.
  - `l` — акцент и индикаторы, например активная вкладка.
  - `zero` — явно отключить обводку.
  - `custom` — исключение: ни одно значение шкалы не подходит.

  Цвет обводки задаёт роль `ColorRole`.
  ```
  `contracts/foundation/cornerRadius/README.md`:
  ```md
  # CornerRadius

  Радиус скругления углов: одна шкала для всех компонентов.

  ## Когда использовать

  - `zero` — прямые углы.
  - `xs`–`xl` — скруглённые углы: от едва заметного до сильного.
  - `full` — полностью скруглённые края, например у кнопки-«таблетки» или круглого аватара.
  - `custom` — исключение: ни одно значение шкалы не подходит.

  ## Поведение

  ### Полное скругление

  При `full` короткие стороны становятся полукругами. Круг получается, только если ширина и высота равны.
  ```
  `contracts/foundation/size/README.md`:
  ```md
  # Size

  Конкретный размер компонента по ширине или высоте: одна шкала для всех компонентов.

  ## Когда использовать

  - Ширина или высота компонента фиксированная — `fixed` в `Layout`.
  - Размер зависит от содержимого или свободного места, но ограничен — `min` и `max` в `Layout`.
  - Число колонок сетки зависит от размера окна — `adaptive` в `ScrollList`.
  - `custom` — исключение: ни одно значение шкалы не подходит.

  Что взять вместо:

  - размер по содержимому или по свободному месту — `hug` и `fill` в `Layout`;
  - отступ или промежуток — `Spacing`.
  ```
  `contracts/foundation/spacing/README.md`:
  ```md
  # Spacing

  Отступы внутри компонентов и промежутки между ними: одна шкала для всех видов отступов.

  ## Когда использовать

  - Внутренний отступ компонента, промежуток между детьми контейнера, сдвиг закреплённого элемента.
  - Значения шкалы держат единый ритм интерфейса; `custom` — исключение, когда ни одно не подходит.

  Размер самого элемента — `Size`.
  ```
  `contracts/foundation/elevation/README.md`:
  ```md
  # Elevation

  Тень под элементом. Она показывает, что элемент лежит выше остальных: чем выше уровень, тем сильнее тень.

  ## Когда использовать

  - `s` — карточки.
  - `m` — плавающие кнопки и приподнятые элементы.
  - `l` — меню и выпадающие списки.
  - `xl` — диалоги и нижние листы.
  - `zero` — тени нет.
  - `custom` — исключение: ни один уровень не подходит.

  ## Почему так

  - **В тёмном режиме тень плотнее.** Иначе на тёмном фоне её не видно.
  ```
- [x] 2. Открытые шкалы:
  `contracts/foundation/colorRole/README.md`:
  ```md
  # ColorRole

  Роль цвета: для чего нужен цвет в интерфейсе, а не сам цвет. Это
  [открытая шкала](../../../docs/project/contracts/format.md#открытые-шкалы): роли и их цвета задаёт продукт.

  ## Когда использовать

  - Роль — для любого цвета в модели: фона, обводки, текста, символа, тени.
  - `custom` — исключение: подходящей роли нет.

  ## Поведение

  ### Светлый и тёмный режим

  У каждой роли два цвета: для светлого режима и для тёмного. В модели указана только роль, а нужный цвет выбирается по
  текущему режиму.

  `custom` устроен так же, но оба цвета записаны прямо в модели: `light` и `dark`.

  ## Почему так

  - **В `custom` нельзя задать один цвет.** Цвет, подобранный для светлого режима, может быть не виден в тёмном. Нужен
    одинаковый цвет в обоих режимах — он записывается дважды.
  ```
  `contracts/foundation/icon/README.md`:
  ```md
  # Icon

  Символ: одноцветный векторный рисунок. Это
  [открытая шкала](../../../docs/project/contracts/format.md#открытые-шкалы): имена и рисунки задаёт продукт.

  ## Когда использовать

  - Служебные знаки интерфейса: крестик «закрыть», шеврон «раскрыть», стрелка «назад», галочка, лупа.
  - Фотография, иллюстрация или многоцветный логотип — не символ, а картинка по адресу в `Image`.

  ## Поведение

  ### Где показывается

  `Icon` — только имя рисунка, сам он на экране не появляется. Отдельный символ показывает `Image`, символ внутри
  строки — `Text`.

  ### Цвет

  Цвет задаётся рядом с именем символа. В `Image` он обязателен. В `Text` его можно не указывать, тогда символ
  того же цвета, что и текст.

  ### Размер

  - В `Image` — размер самого рисунка. Если в `Layout` задан другой размер, рисунок вписывается в него без искажения.
  - В `Text` — размер шрифта.
  ```
  `contracts/foundation/typographyRole/README.md`:
  ```md
  # TypographyRole

  Роль текста: для чего нужен текст в интерфейсе, например заголовок или подпись кнопки. Это
  [открытая шкала](../../../docs/project/contracts/format.md#открытые-шкалы): роли и их стили задаёт продукт.

  ## Когда использовать

  Для любого текста в модели: содержимого `Text`, ввода и подсказки `TextField`, метки `Badge`.

  ## Поведение

  ### Системный размер шрифта

  Если пользователь увеличил шрифт в настройках телефона, текст становится крупнее.

  ## Почему так

  - **Нет `custom`, как у `ColorRole`.** Шрифт, размер и интервалы подбираются вместе. Нужен другой стиль — продукт
    заводит новую роль.
  ```
- [x] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 4. Коммит

### Приёмка
- [x] Запустить `sh -c 'test -z "$(python3 tools/sync.py)"'` — код выхода 0: менять нечего
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `sh -c '! grep -rlx "## Назначение" contracts/foundation'` — код выхода 0: старых README нет
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Что даёт этот PR — проверено: по каждому README понятно, когда брать сущность и чем её заменить

## PR 4: README `core` без `Event` — по шаблону
**Объём:** `contracts/core/{padding,layout,appearance,component}/README.md` — перевод; `contracts/foundation/{borderWidth,cornerRadius,elevation}/README.md` — без повтора описаний шкалы; ≈ 7 файлов

Выполняет `/execute`: тексты согласованы на груминге и при плане 2026-12-23.

Для всех задач блока:
- тест: не применим — документация без логики; формат проверяет `validate.py`;
- README задач 6–9 заменяется целиком. Тексты переносятся дословно, отступ в 2 пробела убирается;
- текст не проходит проверку или расходится с контрактом — не правь его сам, это вопрос пользователю;
- открытые вопросы старых README разобраны на груминге: перенесены в #323, #417, #429 или удалены с согласия пользователя. Именованных образцов у этих сущностей нет, поэтому нет и раздела «Примеры».

Задача 20 добавлена позже остальных, поэтому её номер не по порядку: номера задач 10–19 прежние, на них ссылается журнал груминга.

### Задача 6: README `Padding`
- Изменить: `contracts/core/padding/README.md` — перевод на шаблон

Текст отличается от журнала груминга (изменено при плане, 2026-12-23): отступ нужен не только контейнеру — его явно задают образцы бейджа и поля ввода. Верен текст плана.

- [x] 1. Записать README:
  ```md
  # Padding

  Внутренние отступы компонента: расстояние от его краёв до содержимого.

  ## Когда использовать

  Содержимое не должно прилегать к краям: у контейнера, кнопки, поля ввода, бейджа с текстом. У `Text` и `Image` отступ
  нужен редко: расстояние вокруг них задаёт контейнер.

  Что взять вместо:

  - расстояние между соседними компонентами — промежуток `gap` в `Container`;
  - отступ вокруг содержимого списка, при котором элементы доезжают до края окна при прокрутке, — `contentPadding` в
    `ScrollList`.

  ## Почему так

  - **Внешних отступов нет.** Расстояние между компонентами задаёт контейнер, как в Figma Auto Layout.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 7: README `Layout`
- Изменить: `contracts/core/layout/README.md` — перевод на шаблон

- [x] 1. Записать README:
  ```md
  # Layout

  Размеры компонента и его место внутри родителя.

  ## Когда использовать

  - Размер по умолчанию не подходит: у каждого компонента он свой.
  - Компонент лежит поверх других и закреплён у края или в центре родителя — `pinned` у ребёнка `Container` с `overlay`.

  Что взять вместо:

  - расстояние от краёв до содержимого — `Padding`;
  - расстояние между соседями и их выравнивание — поля `Container`;
  - положение относительно соседа — вложенный `Container`.

  ## Поведение

  ### Обе оси сразу

  Свой `layout` заменяет размеры по умолчанию целиком. Нужна другая ширина — высота тоже указывается.

  ### Заполнение места

  `fill` вдоль направления контейнера занимает свободное место и делит его с другими `fill`. Поперёк направления и в
  `overlay` компонент растягивается на всё доступное место родителя.

  ## Почему так

  - **Нет общего размера по умолчанию.** Тексту нужна вся ширина, бейджу — ширина по содержимому.
  - **Нет координат `x` и `y` и масштабирования вместе с родителем.** Те же случаи покрывает `pinned` со смещением.
  - **Нет связей между соседями.** Их нет и в Figma Auto Layout, поэтому сложная раскладка собирается вложенными
    контейнерами.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 8: README `Appearance`
- Изменить: `contracts/core/appearance/README.md` — перевод на шаблон

- [x] 1. Записать README:
  ```md
  # Appearance

  Вид корня компонента в каждом его состоянии: фон, тень, углы, обводка, наложение.

  ## Когда использовать

  - Компоненту нужен фон, обводка, тень или скругление.
  - Содержимое закрывает фон, например картинка в баннере: отклик на нажатие и приглушение выключенного задаёт `overlay`.
  - Содержимое не должно выходить за скруглённые углы — `clip`.

  Что взять вместо:

  - затемнение картинки под текстом — отдельный слой между ними в `Container`: `overlay` ляжет и на текст;
  - вид нажатия у текста, картинки или карточки — `Pressable` вокруг них.

  ## Поведение

  ### Состояния

  `Appearance` описывает только вид. В каком состоянии компонент, решают его поля, например `enabled`, и действия
  пользователя: нажатие, фокус.

  Каждое состояние описывается полностью и ничего не берёт из соседнего. Если скругление задано только в `default`, при
  нажатии углы станут прямыми.

  ### Порядок слоёв

  Снизу вверх: тень, фон, содержимое, наложение, обводка.

  ### Форма наложения

  Наложение обрезается по скруглению всегда, даже если `clip` выключен.

  ## Почему так

  - **Вариант определяет компонент, а не автор модели.** Поэтому у кнопки нельзя задать вид «выбрана», а у текста —
    «нажат».
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 9: README `Component`
- Изменить: `contracts/core/component/README.md` — перевод на шаблон

Названия подразделов не менять: на «### Поле `id`» ссылаются `docs/project/figma/presets.md:70`, `contracts/components/scrollList/README.md:104` и `tools/registry/contracts.py`, на «### Индикаторы» — `docs/project/figma/figma-json.md:89-90`.

Текст отличается от журнала груминга (изменено при плане, 2026-12-23): убраны две фразы, которые повторяли `description` в `definitions/ComponentIndicator.json`, — «Индикатор лежит поверх и места не занимает» и «Индикатор выступает за границы носителя»; фраза о повторе `id` не повторяет `Component.json` и называет край `TextField`, а не всё поле: у `leading` и `trailing` свои наборы деревьев (`tools/registry/contracts.py:742-754`). Верен текст плана.

- [x] 1. Записать README:
  ```md
  # Component

  Общая часть всех компонентов: поля, которые есть у каждого. Экран — дерево компонентов.

  ## Когда использовать

  - Сам по себе `Component` в модели не встречается: на его месте всегда конкретный компонент, например `Text` или
    `Container`.
  - Отметка у угла компонента — `indicators`: точка «в сети» на аватаре, счётчик на символе вкладки, галочка на фото.
  - Подпись под аватаром или кнопка рядом с ним — не индикатор: им нужно своё место, поэтому аватар и подпись кладут
    вместе в `Container`.

  ## Поведение

  ### Поле `id`

  Повторять `id` можно только в деревьях состояний одного `Pressable` или одного края `TextField`: там он означает один и
  тот же элемент.

  ### Индикаторы

  - Вырез проходит через всё, что рисует носитель: фон, содержимое, наложение и обводку. `clip` на это не влияет.
  - Родитель с `clip` обрежет часть индикатора, которая выступает за границы носителя.
  - В одном углу — один индикатор: два перекрылись бы. Порядок в массиве — порядок слоёв.
  - Нажатие на индикатор получают его собственные `events`. Нажатие на вырез до носителя не доходит.
  - `position` у содержимого индикатора не действует, сдвинуть его от угла нельзя.

  ## Почему так

  - **В модели только данные, без кода отрисовки.** Модели приходят и с сервера.
  - **Индикатор принадлежит носителю, а не контейнеру.** Носитель сам вырезает зазор из своей формы, и сквозь него видно
    то, что лежит ниже.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 20: README `Elevation`, `BorderWidth`, `CornerRadius` без повтора контракта
- Изменить: `contracts/foundation/elevation/README.md:7-12` — «Когда использовать»
- Изменить: `contracts/foundation/borderWidth/README.md:7-11` — «Когда использовать»
- Изменить: `contracts/foundation/cornerRadius/README.md:7-10` — «Когда использовать»

Меняется только список в «Когда использовать», остальное в файлах прежнее.

- [x] 1. `contracts/foundation/elevation/README.md`: список из шести пунктов заменить на:
  ```md
  Элемент лежит выше остальных: карточка, меню, диалог. Для чего какой уровень — в описаниях
  [значений шкалы](definitions/ElevationScale.json).

  `custom` — исключение: ни один уровень не подходит.
  ```
- [x] 2. `contracts/foundation/borderWidth/README.md`: список из пяти пунктов заменить на текст ниже; абзац «Цвет обводки задаёт роль `ColorRole`.» после него остаётся:
  ```md
  Обводка поля ввода или карточки, разделитель, индикатор активной вкладки. Для чего какая толщина — в описаниях
  [значений шкалы](definitions/BorderWidthScale.json).

  `custom` — исключение: ни одно значение шкалы не подходит.
  ```
- [x] 3. `contracts/foundation/cornerRadius/README.md`: список из четырёх пунктов заменить на текст ниже; раздел «Поведение» остаётся:
  ```md
  - `full` — кнопка-«таблетка» или круглый аватар.
  - `custom` — исключение: ни одно значение шкалы не подходит.
  ```
- [x] 4. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 5. Коммит

### Приёмка
- [x] Запустить `sh -c 'test -z "$(python3 tools/sync.py)"'` — код выхода 0: менять нечего
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `sh -c 'grep -rlx "## Назначение" contracts/core | grep -v event/ | wc -l | grep -qw 0'` — код выхода 0: старый README в `core` только у `Event`
- [x] Запустить `grep -q '^### Поле .id.$' contracts/core/component/README.md` — код выхода 0
- [x] Запустить `grep -q '^### Индикаторы$' contracts/core/component/README.md` — код выхода 0
- [x] Запустить `sh -c '! grep -E "^- .(zero|xs|s|m|l|xl)." contracts/foundation/elevation/README.md contracts/foundation/borderWidth/README.md contracts/foundation/cornerRadius/README.md'` — код выхода 0: значения шкалы в README не перечислены
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Что даёт этот PR — проверено: README `core` понятны без кода и схем

## PR 5: README `Event` и компонентов — по шаблону
**Объём:** `contracts/core/event/README.md`, `contracts/components/*/README.md` — перевод; `contracts/components/pressable/Pressable.json`, `docs/project/contracts/files.md` — нажатие на выключенный `Pressable`; ≈ 10 файлов

Выполняет `/execute`: тексты согласованы на груминге 2026-12-24.

Для всех задач блока:
- тест: не применим — документация без логики; формат проверяет `validate.py`;
- README задач 10–17 заменяется целиком. Тексты переносятся дословно, отступ в 2 пробела убирается;
- текст не проходит проверку или расходится с контрактом — не правь его сам, это вопрос пользователю;
- открытые вопросы старых README разобраны на груминге: они в других задачах или удалены с согласия пользователя.

Задача 21 добавлена позже остальных, поэтому её номер не по порядку.

### Задача 10: README `Event`
- Изменить: `contracts/core/event/README.md` — перевод на шаблон

- [x] 1. Записать README:
  ```md
  # Event

  Событие: на что компонент реагирует и что при этом нужно сделать приложению. Это открытый набор: продукт добавляет
  свои события у своих компонентов, например `swipe` у баннера.

  ## Когда использовать

  - Приложение должно ответить на действие пользователя: нажатие, ввод текста, прокрутку до конца списка.
  - В `payload` пишется действие приложения, а не деталь интерфейса: `openProfile`, а не `avatarClicked`.
  - `longPress` — только дополнительный способ: о долгом нажатии трудно догадаться, и оно хуже доступно. То же действие
    должно выполняться и иначе.

  Если у компонента нет нужного нажатия, например у `Badge`, он кладётся в `Pressable`.

  ## Поведение

  ### Когда срабатывает

  - `click` — нажатие.
  - `longPress` — долгое нажатие; `click` после него не приходит.
  - `change` — изменился текст поля ввода.
  - `submit` — нажата клавиша Return в однострочном поле ввода.
  - `focus` и `unfocus` — поле ввода получило и потеряло фокус.
  - `reachEnd` — список долистали до конца.

  ### Чужое событие

  Каждый компонент принимает только свой набор событий. Модель с другим событием, например `change` у `Text`, не проходит
  проверку.

  ## Примеры

  - [Нажатие](samples/click.json) — в `payload` действие и его данные: чей профиль открыть.
  - [Долгое нажатие](samples/longPress.json) — скопировать ссылку.
  - [Изменение текста](samples/change.json) — обновить поисковый запрос.
  - [Отправка](samples/submit.json) — войти по клавише Return.
  - [Получение фокуса](samples/focus.json) — записать в аналитику, какое поле выбрано.
  - [Потеря фокуса](samples/unfocus.json) — проверить адрес почты, когда ввод закончен.
  - [Конец списка](samples/reachEnd.json) — загрузить следующую порцию заказов.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 11: README `Badge`
- Изменить: `contracts/components/badge/README.md` — перевод на шаблон

- [x] 1. Записать README:
  ```md
  # Badge

  Метка внимания: счётчик, точка «есть новое», галочка или флаг на аватаре.

  ## Когда использовать

  - Отметка у угла другого компонента, например «9» на колокольчике, — `Badge` в поле `indicators` этого компонента.
  - Счётчик или точка в строке рядом с текстом — `Badge` в `Container`.
  - Короткая метка: «Новинка», «Оплачен», «Скидка 20%».

  Метку нужно нажимать — `Badge` кладётся в `Pressable`.

  ## Поведение

  ### Размер

  Типовые размеры:

  | Вид | Ширина | Высота | Отступ |
  |-----|--------|--------|--------|
  | точка | `fixed` `xs2` | `fixed` `xs2` | `zero` |
  | счётчик | `hug` | `fixed` `xs` | `xs` по горизонтали |
  | символ | `hug` | `hug` | `xs2` |

  - Кругом или таблеткой бейдж делает `cornerRadius` `full`. Без него углы прямые.
  - У точки нет содержимого, поэтому при `hug` её размер равен отступам.
  - Для картинки по адресу размер бейджа — `fixed`: до загрузки её собственный размер неизвестен.

  ### Нажатие

  Бейдж на нажатие не отвечает. Если он стоит у угла кнопки или аватара, нажатие на него получает кнопка или аватар.

  ## Почему так

  - **Ширина не меньше высоты.** Иначе бейдж с узким знаком, например «1», был бы вытянут вверх, а не круглым.

  ## Примеры

  - [Счётчик](samples/count.json) — «99+»: высота задана, ширина растёт по тексту.
  - [Точка](samples/dot.json) — без содержимого, размер `fixed`.
  - [Символ](samples/icon.json) — галочка, размер по символу и отступу.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 12: README `Image`
- Изменить: `contracts/components/image/README.md` — перевод на шаблон

- [x] 1. Записать README:
  ```md
  # Image

  Изображение: символ или картинка, которая загружается по адресу.

  ## Когда использовать

  - Символ, например крестик «закрыть», — `resource`: он показывается сразу.
  - Фото, обложка, логотип, многоцветная иллюстрация — `remote`: картинка загружается.
  - Картинка на фоне с текстом поверх — `Image` первым ребёнком `Container` с `overlay`.

  ## Поведение

  ### Размер до загрузки

  Пока картинка не загрузилась, её собственный размер неизвестен. Если задан `hug`, место под неё появится только после
  загрузки, и соседние компоненты сдвинутся. При `fixed` и `fill` этого не происходит.

  ### Заглушка и ошибка

  Символ заглушки или ошибки не растягивается под размер компонента: маленький символ останется маленьким и на большом
  баннере. Вокруг него виден фон из `appearance`.

  ## Почему так

  - **Символ и картинка — один компонент.** Символ можно заменить картинкой, не меняя компонент.
  - **Картинки нет среди фонов в `appearance`.** Адрес картинки — данные, а не оформление.
  - **Нет общего цвета и прозрачности.** Цвет есть только у символа: загружаемая картинка показывается как есть.

  ## Примеры

  - [Символ](samples/icon.json) — крестик в собственном размере.
  - [Фото товара](samples/productPhoto.json) — `crop`, заглушка, символ ошибки и фон под ними.
  - [Аватар «в сети»](samples/avatarOnline.json) — круглое фото с точкой у нижнего угла.
  - [Иконка приложения](samples/appIcon.json) — символ на цветном фоне со счётчиком у верхнего угла.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 13: README `Text`
- Изменить: `contracts/components/text/README.md` — перевод на шаблон

- [x] 1. Записать README:
  ```md
  # Text

  Текст: простой или из фрагментов с разным стилем, ссылками и символами.

  ## Когда использовать

  - Одинаковый стиль у всего текста — `plain`.
  - Часть текста отличается цветом или шрифтом, нажимается как ссылка, или среди слов стоит символ — `rich`.

  ## Поведение

  ### Фрагменты

  - Пробел между фрагментами сам не появляется: он входит в текст фрагмента, например `" В наличии"`.
  - Если у фрагментов строки разный размер шрифта, высоту строки задаёт самый крупный.

  ### Нажатие на ссылку

  - Если `click` задан и у фрагмента, и у всего `Text`, нажатие на фрагмент получает только фрагмент.
  - Символ внутри текста не нажимается, даже если стоит рядом со ссылкой.

  ### Символ в тексте

  - По высоте символ стоит по центру строчных букв.
  - При обрезке символ либо виден целиком, либо скрыт вместе с соседним текстом: «Доставка завтра ⓘ» превращается в
    «Доставка зав…».

  ### Свободная высота

  Если компонент выше своего текста, текст прижат к верху.

  ## Примеры

  - [Цена со ссылкой](samples/priceWithLink.json) — зачёркнутая старая цена, новая цена и ссылка «Условия».
  - [Наличие товара](samples/inStock.json) — галочка своего цвета перед текстом.
  - [Подпись](samples/label.json) — простой текст в одном стиле.
  - [Подпись с символами](samples/iconLabel.json) — символы с обеих сторон, цвет и размер — как у текста.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 14: README `Container`
- Изменить: `contracts/components/container/README.md` — перевод на шаблон

- [x] 1. Записать README:
  ```md
  # Container

  Контейнер: располагает компоненты в строку, в колонку или друг поверх друга. Экран собирается из вложенных контейнеров.

  ## Когда использовать

  - Несколько компонентов стоят рядом или один под другим — `horizontal` или `vertical`.
  - Компоненты не помещаются в один ряд и переходят на следующий, например метки товара, — `horizontalWrap` или
    `verticalWrap`.
  - Компоненты лежат друг на друге, например текст поверх картинки, — `overlay`.
  - Нужен цветной блок или разделитель без содержимого — `Container` без `children`.

  ## Примеры

  - [Карточка товара](samples/productCard.json) — фото, название и цена в колонке, крестик в углу.
  - [Промо-баннер](samples/promoBanner.json) — заголовок поверх картинки, углы скруглены у контейнера.
  - [Метки товара](samples/tagCloud.json) — `Badge` в строку с переносом.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 15: README `Pressable`
- Изменить: `contracts/components/pressable/README.md` — перевод на шаблон

- [x] 1. Записать README:
  ```md
  # Pressable

  Нажимаемый элемент: кнопка, карточка товара или строка списка, которая меняет вид при нажатии и может быть выключена.

  ## Когда использовать

  - Элемент должен показать, что его нажали: потемнеть или сменить цвет подписи.
  - Элемент бывает недоступен, например «Оплатить», когда не хватает денег.

  ## Поведение

  ### Нажатие

  - Срабатывает самый глубокий нажимаемый элемент. Нажали на кнопку внутри карточки — сработала кнопка, а карточка не
    сработала и не изменила вид.
  - Если `Pressable` целиком занят другим `Pressable`, все нажатия получает внутренний.

  ### Нажатие на выключенный

  - Ничего не происходит: действие не срабатывает и не уходит к внешнему `Pressable`. Например, нажатие на выключенную
    кнопку в карточке не открывает карточку.
  - Чтобы ответить на такое нажатие, например подсказкой, почему кнопка недоступна, действие задаётся в `events` внутри
    дерева `disabled`.
  - Если `disabled` не задан, показывается дерево `default` вместе с его событиями. Поэтому действие кнопки задаётся в
    `events` самого `Pressable`: событие внутри `default` сработает и у выключенной кнопки.

  ### Вид при нажатии

  Подложка меняется через `appearance`, а содержимое, например текст или цвет подписи, — через дерево `pressed`.

  ### Размер

  - Если содержимое меньше самого `Pressable`, например короткая подпись в широкой кнопке, оно стоит по центру.
  - При `hug` размер зависит от показанного дерева. Если деревья разного размера, `Pressable` изменит размер при нажатии.

  ## Примеры

  - [Кнопка с одним деревом](samples/defaultOnly.json) — при нажатии меняется только подложка.
  - [Другой цвет подписи](samples/pressedLabel.json) — для нажатия задано своё дерево.
  - [Недостаточно средств](samples/insufficientFunds.json) — у выключенной кнопки другая подпись, нажатие показывает
    подсказку.
  - [Карточка с кнопкой](samples/productCard.json) — карточка открывает товар, выключенная кнопка «Нет в наличии» на
    нажатие не отвечает.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 16: README `TextField`
- Изменить: `contracts/components/textField/README.md` — перевод на шаблон

Таблица в «Заглавных буквах и автоисправлении» — правило, а не копия контракта: на неё ссылаются `definitions/Capitalization.json:8` и `definitions/Autocorrect.json:8`. От журнала груминга текст отличается только переносом строки в «Скрытом пароле»: строка была длиннее 120 символов.

- [x] 1. Записать README:
  ```md
  # TextField

  Поле ввода: область, в которой пользователь вводит и редактирует текст.

  ## Когда использовать

  Пользователь вводит текст: почту, пароль, поисковый запрос, сообщение, сумму, код из SMS.

  ## Поведение

  ### Введённый текст

  Введённый текст хранит само поле. Приложение получает его вместе с каждым событием: `change`, `submit`, `focus`,
  `unfocus`.

  Пример: в `value` было «Анна», пользователь исправил на «Анна Петрова», затем пришла новая модель.

  - `value` в ней прежний, «Анна», — в поле остаётся «Анна Петрова».
  - `value` в ней другой, «Мария», — в поле появляется «Мария». Событие `change` не приходит: текст изменил не
    пользователь.

  ### Фокус

  - `autofocus` ставит фокус один раз, когда поле появилось. Новая модель фокус не меняет.
  - `returnKey` `next` переводит фокус к следующему доступному полю, а если его нет, скрывает клавиатуру. Событие
    `submit` приходит и в этом случае.

  ### Несколько строк

  В поле с `multi` клавиша Return переносит строку. Поэтому `submit` не приходит, `returnKey` может быть только `default`,
  а скрытый ввод `secure` недоступен.

  ### Содержимое по краям

  - `leading` и `trailing` не прокручиваются вместе с текстом. Текст занимает оставшуюся ширину.
  - Если выключить поле, кнопка внутри него, например глазок у пароля, продолжит нажиматься. Чтобы этого не было, в
    дереве `disabled` вместо кнопки задаётся символ.

  ### Скрытый пароль

  Кнопка «показать пароль» — `Pressable` в `trailing`. По нажатию приложение присылает модель с `secure` `false`,
  введённый текст остаётся.

  ### Заглавные буквы и автоисправление

  При `auto` поле выбирает их само по тому, что в него вводят. Это видно из `type` и `contentType`; действует первая
  подходящая строка:

  | Что вводят | Заглавные буквы | Автоисправление |
  |------------|-----------------|-----------------|
  | число, телефон, почта, адрес сайта | нет | нет |
  | логин, пароль, код из SMS, почтовый индекс, данные карты, дата рождения | нет | нет |
  | имя, фамилия, улица, город, страна | в каждом слове | нет |
  | любой другой текст | в начале предложения | да |

  ## Примеры

  - [Пустое поле почты](samples/emailEmpty.json) — подсказка; кнопка очистки появится вместе с текстом.
  - [Заполненное поле почты](samples/email.json) — то же поле с текстом.
  - [Пароль](samples/password.json) — скрытый ввод и кнопка «показать пароль».
  - [Поиск](samples/search.json) — лупа меняет цвет по состоянию поля, на клавиатуре «Найти».
  - [Сообщение](samples/message.json) — от одной до пяти строк, кнопка отправки прижата к низу.
  - [Сумма](samples/amount.json) — текст у правого края, знак валюты, цифровая клавиатура.
  - [Код из SMS](samples/smsCode.json) — текст по центру, фокус сразу при появлении.
  - [Выключенное поле](samples/disabledFilled.json) — текст виден, изменить его нельзя.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 17: README `ScrollList`
- Изменить: `contracts/components/scrollList/README.md` — перевод на шаблон

Текст отличается от журнала груминга (изменено при плане, 2026-12-24): в «Страницах» нет пункта об `initialPage` — он повторял `definitions/ScrollListPager.json:19` (`CTR-FILE-3`). Верен текст плана.

- [x] 1. Записать README:
  ```md
  # ScrollList

  Прокручиваемый список: элементы идут друг за другом, сеткой или страницами.

  ## Когда использовать

  - Лента, чат, экран настроек, карусель карточек — `vertical` или `horizontal`.
  - Плитки в несколько колонок — `verticalGrid` или `horizontalGrid`.
  - Баннеры, онбординг, видео на весь экран, где один жест листает одну страницу, — `verticalPager` или
    `horizontalPager`.

  ## Поведение

  ### Подгрузка

  - `reachEnd` приходит, когда список долистали до последнего элемента. После новой порции событие придёт снова, у нового
    конца.
  - Если все элементы сразу помещаются на экране, `reachEnd` приходит при первом показе.

  ### Чат

  При `reversed` первый элемент модели стоит внизу, и список открывается на нём. Поэтому новые сообщения идут в начале
  `children`, а старые добавляются в конец. `reachEnd` приходит, когда долистали до верха.

  ### Обновление списка

  По `id` список узнаёт свой элемент в новой модели.

  - Пример: в третьем элементе пользователь набрал текст, а сверху добавился новый элемент. Если `id` заданы, текст
    останется у своего элемента. Без них элемент узнаётся по номеру, и текст окажется у соседнего.
  - Если сервер прислал два элемента с одинаковым `id`, второй узнаётся по номеру.

  ### Отступы

  - `padding` уменьшает само окно: при прокрутке элементы обрезаются, не доходя до края списка.
  - `contentPadding` добавляет место перед первым и после последнего элемента. При прокрутке элементы доходят до края
    списка.

  ### Доля окна

  `viewportFraction` считается от окна без `contentPadding`. Окно 360, отступы по 16, доля 0,4 — ширина элемента
  (360 − 32) × 0,4 ≈ 131.

  ### Сетка

  - Элемент, которому не хватило места в строке, переходит на новую.
  - Колонки не растягиваются, если элементов мало: две плитки при четырёх колонках займут половину строки.
  - `adaptive` задаёт наименьшую ширину колонки. Колонок будет столько, сколько поместится, а остаток ширины делится между
    ними.
  - Если `span` больше числа колонок, элемент занимает всю строку.

  В `horizontalGrid` то же самое, только элементы заполняют столбцы сверху вниз.

  ### Страницы

  Без `contentPadding` страница занимает всё окно. С ним страница уже окна, и по бокам видны края соседних.

  ### Размер по содержимому

  Если вдоль прокрутки задан `hug`, размер окна неизвестен. `viewportFraction` не действует, а страницы и элементы берут
  размер из своего `layout`.

  ### Список внутри списка

  - Карусель внутри вертикальной ленты прокручивается как обычно.
  - Если оба списка прокручиваются в одну сторону, внутренний показывается целиком и сам не прокручивается.

  ## Примеры

  - [Экран настроек](samples/settings.json) — разделы с прилипающими заголовками.
  - [Чат](samples/chat.json) — новые сообщения внизу, история подгружается вверх.
  - [Карусель](samples/carousel.json) — карточки по 0,4 окна, после жеста список останавливается на карточке.
  - [Экран поиска](samples/search.json) — плитки в четыре колонки и строки на всю ширину в одном списке.
  - [Галерея](samples/gallery.json) — число колонок зависит от ширины экрана.
  - [Полка](samples/shelf.json) — горизонтальная сетка в три строки.
  - [Онбординг](samples/onboarding.json) — видны края соседних страниц, открывается вторая.
  - [Лента видео](samples/videoFeed.json) — страница на всё окно, следующая порция по `reachEnd`.
  ```
- [x] 2. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 3. Коммит

### Задача 21: Нажатие на выключенный `Pressable` — в контракте и правилах
- Изменить: `contracts/components/pressable/Pressable.json:43` — описание `enabled`
- Изменить: `docs/project/contracts/files.md:218-219` — пример «Разрешено» правила `CTR-FILE-3`

Контракт и пример говорят обратное тексту задачи 15: нажатие уходит к внешнему `Pressable`. Решение изменено на груминге 2026-12-24 (пункт 6/8).

- [x] 1. `contracts/components/pressable/Pressable.json:43`: описание заменить на:
  ```json
  "description": "Доступность: false — состояние disabled, нажатие не обрабатывается и не уходит к внешнему нажимаемому элементу"
  ```
- [x] 2. `docs/project/contracts/files.md`, `CTR-FILE-3`: две строки под «// Разрешено — ответ на вопрос «кнопка выключена, куда уйдёт нажатие?»» заменить на:
  ```text
  Нажатие на выключенный `Pressable` не уходит к внешнему. Срабатывает только действие, заданное в дереве `disabled`.
  ```
- [x] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [x] 4. Дописать #417 (подтверждено пользователем на груминге): прочитать тело — `gh issue view 417 --json body --jq .body`, записать его через Write во временный файл, в конец таблицы «Не проверено» добавить строки, затем `gh issue edit 417 --body-file <файл>`. Остальное тело не меняется:
  ```md
  | 15 | `Event` | не приходит ли `click` после `longPress` |
  | 16 | `Badge` | получает ли нажатие на бейдж у угла компонент под ним |
  | 17 | `Text` | получает ли нажатие только фрагмент, если `click` задан и у фрагмента, и у всего `Text` |
  | 18 | `Pressable` | не уходит ли нажатие на выключенный к внешнему `Pressable` и срабатывает ли действие из дерева `disabled` |
  | 19 | `TextField` | не приходит ли `change`, когда `value` поменяла модель |
  | 20 | `ScrollList` | приходит ли `reachEnd` при первом показе, если все элементы сразу видны |
  ```
- [x] 5. Дописать #429 (подтверждено пользователем на груминге) тем же способом — в конец раздела «Проблема», отдельным абзацем:
  ```md
  Такая ошибка уже есть в образце `contracts/components/container/samples/productCard.json`: `pinned` стоит у ребёнка `vertical`. Образец нужно исправить вместе с проверкой, иначе `validate.py` его отклонит.
  ```
- [x] 6. Коммит

### Приёмка
- [x] Запустить `sh -c 'test -z "$(python3 tools/sync.py)"'` — код выхода 0: менять нечего
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `sh -c '! grep -rlx "## Назначение" contracts'` — код выхода 0: старых README нет
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `grep -q '^### Нажатие на выключенный$' contracts/components/pressable/README.md` — код выхода 0
- [x] Запустить `grep -q 'не уходит к внешнему нажимаемому элементу' contracts/components/pressable/Pressable.json` — код выхода 0
- [x] #417 и #429 дописаны
- [x] Что даёт этот PR — проверено: ответ на вопрос «кнопка `Pressable` выключена, куда уйдёт нажатие?» находится по заголовку в «Поведении»

## PR 6: старого формата README в репозитории нет
**Объём:** `tools/`, `tests/` — удаление старого кода; `docs/project/`, `figma-plugin/src/render.ts`, `figma/releaseChecklist.json` — ссылки и описания; `.coveragerc` — порог; 20 файлов

Перед блоком: все README переведены (приёмка PR 5). Выполняет `/execute`.

### Задача 18: Валидатор и `sync.py` без старого формата
- Изменить: `tools/validation/check_readmes.py`, `tools/validation/check_layout.py`, `tools/validation/check_samples.py`, `tools/validate.py`, `tools/generation/samples.py`, `tools/sync.py`
- Изменить: `tests/test_check_readmes.py`, `tests/test_check_layout.py`, `tests/test_check_samples.py`
- Изменить: `docs/project/contracts/files.md`, `docs/project/architecture/README.md`
- Изменить: `.coveragerc` — `fail_under` 94 → 95

Рефакторинг: поведение проверок по шаблону прежнее, удаляется код, у которого не осталось входа.

- [x] 1. Тесты:
  - `tests/test_check_readmes.py`: `test_other_and_old_readmes_not_checked` заменить на:
```python
def test_other_readmes_not_checked() -> None:
    assert list(check_readmes(Repo(readmes={Path("docs/README.md"): "# Docs\n"}))) == []
```
  - `tests/test_check_layout.py`: удалить импорт `README_SECTIONS`, константу `README`, функцию `readme`, тесты `test_readme_sections`, `test_readme_by_template_skipped`, `test_heading_inside_code_block_is_not_section`, `test_usage_allowed_markdown`, `test_usage_forbidden_markdown`, `test_unreadable_readme_not_checked`; `README_WHERE` остаётся — его использует `test_entity_name_contract_and_readme`;
  - `tests/test_check_samples.py`: удалить импорты `pytest`, `OLD_SECTION` и `check_sample_blocks`, константы `README`, `LINKS`, `BLOCK`, `README_WHERE`, функцию `blocks` и тесты от `test_readme_up_to_date` до `test_readme_not_compared_with_broken_samples` включительно, вместе с `test_readme_by_template_skipped`
- [x] 2. `tools/validation/check_readmes.py`: удалить `OLD_SECTION` с комментарием над ней и функцию `is_old`; условие в `check_readmes` —
```python
        if path.parts[0] != "contracts":
            continue
```
- [x] 3. `tools/validation/check_layout.py`: удалить импорты `itertools`, `MarkdownIt`, `Token`, `is_old`; константы `USAGE_SECTION`, `README_SECTIONS`, `USAGE_FORBIDDEN` с комментарием, `MARKDOWN`; функции `_readme_problems` и `_usage_problems`. Первая строка модуля и конец цикла `check_entities`:
```python
"""Проверки раскладки: каталоги contracts/ и themes/, наличие README, схемы в IDE."""
```
```python
        if entity / "README.md" not in repo.files:
            yield Problem(entity, f"нет README.md {README_WHERE}")
```
- [x] 4. `tools/validation/check_samples.py`: удалить функцию `check_sample_blocks`, импорты `render` и `is_old`; первая строка модуля:
```python
"""Проверки образцов и демо-экранов (docs/project/contracts/files.md, «Образцы»)."""
```
  `tools/validate.py`: убрать `check_sample_blocks` из импорта и `CHECKS`
- [x] 5. `tools/generation/samples.py`: удалить `MARKER`, `LINK`, `GENERATED`, `render`, импорты `re`, `Mapping`, `PurePosixPath`; докстринг модуля:
```python
"""Образцы: генерация min и max, формат файлов (docs/project/contracts/files.md, «Образцы»)."""
```
- [x] 6. `tools/sync.py` целиком:
```python
#!/usr/bin/env python3
"""Обновление производных файлов: образцы min и max, сопоставление схем в IDE.

Запуск: python3 tools/sync.py
Запускается после изменения контрактов или образцов; валидатор проверяет, что всё актуально
(docs/project/contracts/files.md, «Образцы»).
"""  # noqa: EXE001

from generation import idea
from generation.samples import dumps, generate, required_samples
from registry.contracts import ROOT, load_registry


def write(path, text):  # noqa: ANN001, ANN201, D103
    if not path.is_file() or path.read_text() != text:
        path.parent.mkdir(exist_ok=True)
        path.write_text(text)
        print(f"обновлён {path.relative_to(ROOT)}")


def main():  # noqa: ANN201, D103
    registry = load_registry()
    for contract in registry:
        for mode in required_samples(contract):
            write(contract.path.parent / "samples" / f"{mode}.json", dumps(generate(registry, contract, mode)))
    write(idea.PATH, idea.json_schemas(registry))


if __name__ == "__main__":
    main()
```
- [x] 7. Документация: в `docs/project/contracts/files.md` удалить абзац «README, которые ещё не переведены на шаблон (#416), …»; в `docs/project/architecture/README.md` в строке `tools/sync.py` «обновляет `min.json` и `max.json`, образцы в README, `.idea/jsonSchemas.xml`» заменить на «обновляет `min.json` и `max.json`, `.idea/jsonSchemas.xml`»
- [x] 8. Запустить `pytest tests/test_check_readmes.py tests/test_check_layout.py tests/test_check_samples.py tests/test_samples.py tests/test_validate.py --no-cov` — `passed`, упавших нет
- [x] 9. Запустить `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `441 passed`, покрытие 95,07 %; `python3 tools/validate.py` — `Ошибок нет`; `python3 tools/sync.py` — вывод пуст
- [x] 10. `.coveragerc`: `fail_under = 94` → `fail_under = 95`. Замер меньше 95 % — не менять и сообщить пользователю
- [x] 11. Коммит — тесты и код вместе

### Задача 19: Ссылки и описания — на новые разделы
- Изменить: `docs/project/contracts/format.md`, `docs/project/figma/render.md`, `docs/project/figma/manifest.md`, `docs/project/architecture/bundle.md`
- Изменить: `tools/registry/contracts.py`, `figma-plugin/src/render.ts` — комментарии и текст сообщения
- Изменить: `figma-plugin/src/documentation.ts:42` — только комментарий
- Изменить: `figma/releaseChecklist.json` — текст пункта 13

Тест: не применим — ссылки, комментарии и тексты без логики; сообщение об `autofocus` тестами дословно не проверяется.

Правил о деревьях состояний, об одном `autofocus`, о подсказке и кнопке очистки в новых README нет: они в описаниях контракта, ссылки ведут туда.

- [x] 1. Ссылки в документации:
  - `docs/project/contracts/format.md:306` — `pressable/README.md#варианты` → `pressable/definitions/PressableStates.json`;
  - `docs/project/figma/render.md:212`, `:231`, `:272` — `README.md#варианты` → `README.md#поведение` (`Pressable`, `TextField`, `ScrollList`);
  - `docs/project/figma/render.md:315` — `scrollList/README.md#варианты` → `scrollList/README.md#доля-окна`;
  - `docs/project/figma/render.md:322` — `scrollList/README.md#варианты` → `scrollList/README.md#сетка`;
  - `docs/project/figma/render.md:331` — `scrollList/README.md#варианты` → `scrollList/README.md#страницы`;
  - `docs/project/figma/manifest.md:89` — «Например, пункт README `Badge` «- Цвет» → «Например, пункт «- Цвет», остальное в строке прежнее
- [x] 2. Комментарии, докстринги и сообщение; код не менять —
  - `tools/registry/contracts.py:44` — в README `Icon` требований к рисунку нет: `(foundation Icon, README)` → `(tools/validation/check_values.py)`;
  - `tools/registry/contracts.py:51`, вторая строка комментария над `STATE_TREES`:
```python
# (contracts/components/pressable/definitions/PressableStates.json,
# contracts/components/textField/definitions/TextFieldStates.json).
```
  - `tools/registry/contracts.py:718-720`, докстринг `model_errors`:
```python
        """Ошибки модели: запись значений (docs/project/contracts/format.md, «Запись значений») и правила дерева
        (contracts/core/component/README.md, «Поле `id`»;
        contracts/components/pressable/definitions/PressableStates.json).
        """  # noqa: D205
```
  - `tools/registry/contracts.py:725-729`, докстринг `tree_errors`:
```python
        """Правила дерева модели, заданные словами (contracts/core/component/README.md, «Поле `id`»;
        contracts/components/pressable/definitions/PressableStates.json,
        contracts/components/textField/definitions/TextFieldStates.json): `id` уникален в
        дереве, где деревья одного объекта состояний (`PressableStates`, `TextFieldStates`) учитываются по максимуму;
        корень дерева состояния `Pressable` — только `plain`; правила `TextField`.
        """  # noqa: D205
```
  - `tools/registry/contracts.py:762`, сообщение об `autofocus`: `(contracts/components/textField/README.md, «Варианты»)` → `(contracts/components/textField/TextField.json)`;
  - `tools/registry/contracts.py:784`, докстринг `text_field_errors`:
```python
        """Правила TextField, которые описания контракта и README задают словами (contracts/components/textField/)."""
```
  - `figma-plugin/src/render.ts` — ссылка в скобках в конце комментария (слева — номер строки):

    | Строка | Было | Стало |
    |--------|------|-------|
    | 15 | `contracts/foundation/colorRole/README.md, «Варианты»` | `contracts/foundation/colorRole/README.md, «Светлый и тёмный режим»` |
    | 41 | `contracts/components/scrollList/README.md, «Варианты»` | `contracts/components/scrollList/README.md, «Поведение»` |
    | 46 | `contracts/components/scrollList/README.md, «Варианты»` | `contracts/components/scrollList/README.md, «Сетка»` |
    | 51 | `contracts/components/scrollList/README.md, «Варианты»` | `contracts/components/scrollList/README.md, «Страницы»` |
    | 55 | `contracts/components/pressable/README.md, «Варианты»` | `contracts/components/pressable/definitions/PressableStates.json` |
    | 60 | `contracts/components/textField/README.md, «Варианты»` | `contracts/components/textField/definitions/TextFieldColor.json` |
    | 63 | `contracts/components/textField/README.md, «Варианты»` | `contracts/components/textField/definitions/TextFieldStates.json` |
    | 1562 | `contracts/components/textField/README.md, «Варианты»` | `contracts/components/textField/definitions/PlaceholderColor.json` |

  - `figma-plugin/src/documentation.ts:42` — `(docs/project/contracts/files.md, «README сущности»)` → `(docs/project/figma/manifest.md, «Источники текстов»)`
- [x] 3. `docs/project/architecture/bundle.md:44`: `{ "Назначение": "…", "Рекомендации по использованию": "…" }` → `{ "Когда использовать": "…", "Поведение": "…" }`
- [x] 4. `figma/releaseChecklist.json`, пункт 13: `"text": "README написан по шаблону и понятен без контракта.",`
- [x] 5. Запустить `git grep -nE 'README\.md#варианты|README\.md[^|]*«Варианты»' -- docs tools figma-plugin/src contracts` — вывод пуст, код выхода 1
- [x] 6. Запустить `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; `python3 tools/validate.py` — `Ошибок нет`; `npm --prefix figma-plugin run typecheck` и `npm --prefix figma-plugin run build` — код выхода 0
- [x] 7. Коммит

### Приёмка
- [x] Запустить `ruff format --check` — `files already formatted`
- [x] Запустить `ruff check` — `All checks passed!`
- [x] Запустить `pytest` — `passed`, покрытие ≥ 95 %
- [x] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [x] Запустить `python3 tools/bundle.py` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [x] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [x] Запустить `sh -c '! git grep -nE "README_SECTIONS|check_sample_blocks|OLD_SECTION" -- tools tests'` — код выхода 0
- [x] Критерии цели из «Обзора» — по пунктам — ✋ вручную: документация в Figma и слияние итогового PR в `dev` не автоматизируются здесь, проверяет человек («После завершения»); остальные пункты проверены
- [x] Порог `fail_under` в `.coveragerc` не снижен

## Открыто
Нет.

## После завершения
- Свежий `dev` в итоговом PR: после первого `task final 416` перейти в рабочую папку ветки `task/416-final` и выполнить по одной команде. Порядок проверен в клоне 2026-12-24 на `dev` с #434: конфликтов нет, от `dev` ветка отличается только файлами задачи.
  1. `git fetch origin`.
  2. `git diff --quiet b5cc78c HEAD -- kotlin` — код выхода 0: #424 в ветке целиком, его пропускает следующий шаг. Код 1 — остановиться: вопрос пользователю.
  3. `git merge -s ours --no-edit b5cc78c` — `Merge made by the 'ours' strategy.`: git отмечает #424 влитым, файлы не меняются.
  4. `git merge --no-edit origin/dev` — `Merge made by the 'ort' strategy.` Конфликт — `git merge --abort` и вопрос пользователю.
  5. `git diff --quiet origin/dev HEAD -- kotlin` — код выхода 0: Kotlin из `dev` не потерян.
  6. Проверки: `ruff format --check`, `ruff check`, `pytest`, `python3 tools/validate.py`, `python3 tools/bundle.py`, `kotlin/gradlew -p kotlin build` — код выхода 0.
  7. Повторить `task final 416` с теми же аргументами — PR обновлён.
- Ручная проверка: собрать плагин, открыть его в Figma с набором из ветки и построить документацию — страницы `foundation`, `core` и компонентов строятся без ошибок в отчёте, секции Usage нет.
