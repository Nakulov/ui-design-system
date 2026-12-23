# README сущностей написаны по единому шаблону

**Цель:** 20 README сущностей в `contracts/` отвечают на то, чего не видно из контракта, по одному шаблону, который записан в правилах проекта и проверяется валидатором.
**Архитектура:** шаблон и правило `CTR-FILE-3` — в `docs/project/contracts/files.md`, проверка — в новом модуле `tools/validation/check_readmes.py`. На время перевода README старого формата узнаётся по разделу «Назначение» и проверяется старым кодом; после перевода старый код удаляется.
**Стек:** Markdown, Python 3.11, markdown-it-py, pytest, ruff; команды `task`.

---

## Ограничения
- Не трогать до слияния #413 в `dev`: `contracts/core/event/README.md`, `contracts/components/*/README.md` — #413 правит README `Event`, `Pressable` и `TextField`.
- Не трогать: код `figma-plugin/src/documentation.ts` (кроме комментария в строке 42, согласовано на ревью плана), секции `usage` в `docs.json` — раздел Usage в Figma станет пустым, описания в Figma — отдельная задача.
- Не менять контракты, образцы и `themes/`: README описывает то, что есть. README и контракт расходятся — вопрос пользователю.
- PR 2, 3 и 4 выполняются в диалоге с пользователем, не через `/execute` (решение 13 груминга): текст README меняется только после ответа «да».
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
  - плагин собирается и строит документацию без ошибок.

## Контекст
- Задействованные файлы:
  - `tools/validation/check_layout.py:18-31`, `:80-86`, `:132-157` — разделы старого README и разметка раздела «Рекомендации по использованию»;
  - `tools/validation/check_samples.py:38-65` — ссылки на `min` и `max`, блоки образцов;
  - `tools/generation/samples.py:95-153` — `render`: вставка образцов в README; `tools/sync.py:27-36` — её вызов;
  - `tools/validation/load.py:82` — `Repo.readmes`: все `README.md` репозитория, не только сущностей;
  - `tools/validate.py:28` — `CHECKS`; забытую проверку ловит `tests/test_validate.py:12`.
- Паттерны: проверка — функция `check_*(repo) -> Iterator[Problem]`; ошибка — `Problem(path, message, line)` (`tools/validation/problem.py`); тест на каждое сообщение.
- Зависимости: #413 (In progress) блокирует PR 4 и PR 5. Она правит и `files.md` («Образцы»), `check_samples.py`, `samples.py`, `contracts.py`, `format.md`, но не места этого плана. #417 — исследование о платформах — уже заведено.
- Исходное состояние: `validate.py` — «Ошибок нет», `pytest` — 417 тестов. В корне репозитория `pytest` сейчас падает по покрытию (36 %): замер захватывает копии в `.worktrees/`. Выполняй в ворктри (замер там — только её файлы) или когда `.worktrees/` пуст.

## Структура файлов

PR 1 — шаблон и проверка:
- Создать: `tools/validation/check_readmes.py` — проверка README сущностей по шаблону; вход: `check_readmes(repo: Repo) -> Iterator[Problem]`, `is_old(text: str) -> bool`
- Создать: `tests/test_check_readmes.py` — тест на каждое сообщение
- Изменить: `tools/validation/check_layout.py:85` — старые разделы проверяются только у README старого формата
- Изменить: `tools/validation/check_samples.py:49` — блоки образцов проверяются только у README старого формата
- Изменить: `tests/test_check_layout.py`, `tests/test_check_samples.py:41` — README по шаблону старые проверки пропускают
- Изменить: `tools/validate.py:22`, `:30` — `check_readmes` в `CHECKS`
- Изменить: `.coveragerc` — `fail_under`, если замер вырос до целого процента (и в PR 5)
- Изменить: `docs/project/contracts/files.md:134-172`, конец файла — шаблон, `CTR-FILE-3`
- Изменить: `docs/project/README.md:9` — строка таблицы ведёт к шаблону и при правке одного README
- Изменить: `docs/project/contracts/new-component.md:3`, `:12`, конец — ссылка на шаблон, компонент-фрейм
- Изменить: `docs/project/figma/manifest.md:77-80` — подмножество Markdown раздела Usage
- Изменить: `docs/project/figma/documentation.md:53`, `:152` — когда Usage не выводится, ссылка на подмножество Markdown
- Изменить: `docs/project/figma/render.md:133`, `:185`, `:190`, `:249` — факты из README, которых там нет

PR 2, 3, 4 — README:
- Изменить: `contracts/foundation/{borderWidth,colorRole,cornerRadius,elevation,icon,size,spacing,typographyRole}/README.md`
- Изменить: `contracts/core/{appearance,component,layout,padding}/README.md`
- Изменить: `contracts/core/event/README.md`, `contracts/components/{badge,container,image,pressable,scrollList,text,textField}/README.md`

PR 5 — уборка:
- Изменить: `tools/validation/check_readmes.py`, `check_layout.py`, `check_samples.py`, `tools/validate.py`, `tools/generation/samples.py`, `tools/sync.py` — старый формат удалён
- Изменить: `tests/test_check_readmes.py`, `tests/test_check_layout.py`, `tests/test_check_samples.py` — его тесты удалены
- Изменить: `docs/project/contracts/files.md` — строка о переходе удалена
- Изменить: `docs/project/contracts/format.md`, `docs/project/figma/render.md` — ссылки `#варианты` → `#поведение`
- Изменить: `tools/registry/contracts.py`, `figma-plugin/src/render.ts` — «Варианты» → «Поведение» в комментариях и сообщении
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
- Как вписывается в систему: набор плагина (`texts`) по-прежнему содержит разделы README, меняются их заголовки; формат набора прежний.
- Обратная совместимость: не нужна — README читают люди, агенты и плагин; плагин без раздела «Рекомендации по использованию» работает (`figma-plugin/src/documentation.ts:163`, `:303`).
- Запасной: свои заголовки `##` у сущности — переходим, если при переводе README факт не ложится ни в один раздел шаблона; решает пользователь.
- Отклонено: свои заголовки-вопросы у каждой сущности — это не шаблон, README разойдутся.

## Технические детали

### Перевод одного README (PR 2, 3 и 4)

Блоки выполняются в диалоге. Агент `plan-executor`, получивший задачу этих блоков, ничего не меняет и отвечает «⚠️ ошибка в плане: блок выполняется в диалоге».

Начало блока k — новая сессия в основной папке, рабочая папка чистая:
1. `task start 416 entity-readme-template --long`
2. `task start 416 entity-readme-template-pr<k> --from long/416-entity-readme-template`

Для каждой сущности:
1. Прочитать её README, контракт, `definitions/`, именованные образцы и раздел «README сущности» в `docs/project/contracts/files.md`.
2. Показать пользователю в одном сообщении:
   - новый README целиком;
   - таблицу «что удалено → куда ушло»: раздел шаблона, `render.md`, #417, задача или «удалено — видно из контракта»;
   - вопросы из строк «Разобрать» задачи и те, на которые не отвечают ни README, ни контракт.
3. Дождаться «да». Замечания — поправить текст и показать снова.
4. Записать README через Write. Факт об отрисовке в Figma, которого нет в `docs/project/figma/render.md` и `mapping.md`, — туда же, в этот PR. Новая задача — `task new`, после «да» на её текст.
5. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — «Ошибок нет».
6. Закоммитить: `task commit --message-file <файл>`, в сообщении — строка «Задача плана: <заголовок>».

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

Конец блока: `task pr --part --title «…» --body-file <файл> --check «…»` с командами приёмки; к ревью переводит пользователь — `task pr --ready`.

## Состав работ
**Шаги реализации** (в этой кодовой базе):
- PR 1: шаблон README сущности записан в правилах и проверяется
  - [ ] Задача 1: Валидатор проверяет README по шаблону
  - [ ] Задача 2: Шаблон и правило в документации проекта
  - [ ] Задача 3: Факты об отрисовке в Figma — в `render.md`
  - [ ] Приёмка
- PR 2: README `foundation` — по шаблону (в диалоге)
  - [ ] Задача 4: README `foundation`
  - [ ] Приёмка
- PR 3: README `core` без `Event` — по шаблону (в диалоге)
  - [ ] Задача 5: README `Padding`
  - [ ] Задача 6: README `Layout`
  - [ ] Задача 7: README `Appearance`
  - [ ] Задача 8: README `Component`
  - [ ] Приёмка
- PR 4: README `Event` и компонентов — по шаблону (в диалоге, после слияния #413)
  - [ ] Задача 9: `dev` с #413 — в long-ветке
  - [ ] Задача 10: README `Event`
  - [ ] Задача 11: README `Badge`
  - [ ] Задача 12: README `Image`
  - [ ] Задача 13: README `Text`
  - [ ] Задача 14: README `Container`
  - [ ] Задача 15: README `Pressable`
  - [ ] Задача 16: README `TextField`
  - [ ] Задача 17: README `ScrollList`
  - [ ] Приёмка
- PR 5: старого формата README в репозитории нет
  - [ ] Задача 18: Валидатор и `sync.py` без старого формата
  - [ ] Задача 19: Ссылки и описания — на новые разделы
  - [ ] Приёмка

**После завершения** (внешнее, без чекбоксов):
- запуск плагина в Figma: документация строится без ошибок

## PR 1: шаблон README сущности записан в правилах и проверяется
**Объём:** `tools/validation/`, `tools/validate.py`, `tests/` — проверка; `docs/project/` — шаблон, правило, факты о Figma; ≈ 14–15 файлов

### Задача 1: Валидатор проверяет README по шаблону
- Создать: `tools/validation/check_readmes.py` — проверка README сущностей по шаблону
- Создать: `tests/test_check_readmes.py` — тест на каждое сообщение
- Изменить: `tools/validation/check_layout.py:85`, `tools/validation/check_samples.py:49`, `tools/validate.py:22` — старые проверки только для старых README, новая — в `CHECKS`
- Изменить: `tests/test_check_layout.py`, `tests/test_check_samples.py` — README по шаблону старые проверки пропускают; README в тестах блоков — старого формата
- Изменить: `.coveragerc` — только если замер вырос до целого процента

- [ ] 1. Тест: `tests/test_check_readmes.py`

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

- [ ] 2. Минимальный код: `tools/validation/check_readmes.py`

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

- [ ] 3. Падающие тесты: старые проверки пропускают README по шаблону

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

- [ ] 4. Запустить `pytest tests/test_check_layout.py tests/test_check_samples.py --no-cov -k by_template` — `2 failed`: «разделы ['Когда использовать'], ожидаются ['Назначение', …]» и «нет ссылки на samples/min.json»
- [ ] 5. Подключить проверку и оставить старые проверки старым README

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

- [ ] 6. Запустить `pytest tests/test_check_readmes.py tests/test_check_layout.py tests/test_check_samples.py tests/test_validate.py --no-cov` — `passed`, упавших нет
- [ ] 7. Запустить `ruff format --check` — `98 files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `437 passed`, покрытие ≥ 94 % (на копии — 94,57 %); `python3 tools/validate.py` — `Ошибок нет`
- [ ] 8. Замер ≥ 95 % — поднять `fail_under` в `.coveragerc` до замера с округлением вниз; меньше — не менять
- [ ] 9. Коммит — тест и код вместе

### Задача 2: Шаблон и правило в документации проекта
- Изменить: `docs/project/contracts/files.md:134-172` — раздел «README сущности» заменяется целиком; `CTR-FILE-3` — в конец файла
- Изменить: `docs/project/README.md:9`, `docs/project/contracts/new-component.md`, `docs/project/figma/manifest.md:77-80`, `docs/project/figma/documentation.md:53`, `:152`

Тест: не применим — документация без логики; проверки языка не применимы.

- [ ] 1. `docs/project/contracts/files.md`: раздел `## README сущности` до `## Правила` заменить на:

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

- [ ] 2. `docs/project/contracts/files.md`: в конец файла добавить:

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

- [ ] 3. `docs/project/README.md:9`: первую ячейку строки «обсуждаешь или меняешь модель в `contracts/`» заменить на «обсуждаешь, добавляешь или меняешь сущность в `contracts/`: модель или README»; остальные ячейки прежние
- [ ] 4. `docs/project/contracts/new-component.md`:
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

- [ ] 5. `docs/project/figma/manifest.md`, «Источники текстов»:
  - пункт 2 заменить на: «2. Раздел README находится по заголовку «Рекомендации по использованию». [Шаблон README](../contracts/files.md#readme-сущности) такого раздела не содержит: у README по шаблону секция Usage не выводится.»;
  - первое предложение пункта 5 заменить на: «5. Раздел «Рекомендации по использованию» записан подмножеством Markdown: абзацы, маркированные и нумерованные списки, код в строке, жирный текст и ссылки. Таблиц, блоков кода, подзаголовков, цитат, картинок и HTML в нём нет.»;
  - в таблице источников у строки «Рекомендации по использованию» убрать ссылку в скобках: `Раздел README «Рекомендации по использованию»`
- [ ] 6. `docs/project/figma/documentation.md`: в строке 53 «Пустой раздел не выводится.» заменить на «Раздела нет или он пуст — Usage не выводится.»; в строке 152 ссылку `[README сущности](../contracts/files.md#readme-сущности)` заменить на `[Источники текстов](manifest.md#источники-текстов)`
- [ ] 7. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] 8. Коммит

### Задача 3: Факты об отрисовке в Figma — в `render.md`
- Изменить: `docs/project/figma/render.md:133`, `:185`, `:190`, `:249` — факты, которые есть только в README `Container`, `Text` и `TextField`

Название «Сборка макетов в Figma» не менять: на него ссылается пункт 12 в `figma/releaseChecklist.json:112`.

Тест: не применим — документация без логики. Остальные факты о Figma из README сверены с `render.md` и `mapping.md`: они там есть.

- [ ] 1. «Контейнер», после пункта 2 добавить:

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

- [ ] 2. «Текст с символами», в конец пункта 2 («Размер символа») добавить: «Замена текстового стиля в экземпляре размер символа не меняет: тогда его задают вручную.»
- [ ] 3. «Текст с символами», после пункта 4 добавить:

  ```md
  5. **Чего нет в Figma.** `truncation` не отображается: многоточие только в конце текста. По вертикали текст прижат к
     верху слоя (`textAlignVertical = TOP`).
  ```

- [ ] 4. «Поле ввода», в конец пункта 8 («Свойства Figma») добавить: «Свойств Figma для `color.highlighted`, `clearButton.visibility`, `autofocus`, `keyboard` и `events` нет.»
- [ ] 5. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] 6. Коммит

### Приёмка
- [ ] Запустить `ruff format --check` — `files already formatted`
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `pytest` — `437 passed`, покрытие ≥ 94 %
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `grep -q 'CTR-FILE-3' docs/project/contracts/files.md` — код выхода 0
- [ ] Что даёт этот PR — проверено: README по шаблону проходит, README со старыми разделами проходит, смешанный — нет
- [ ] Крайние случаи обработаны: README вне `contracts/`, ссылка на каталог, ссылка внутри файла, внешняя ссылка

## PR 2: README `foundation` — по шаблону
**Объём:** `contracts/foundation/*/README.md` — перевод; ≈ 8 файлов

Выполняется в диалоге: «Технические детали», «Перевод одного README».

### Задача 4: README `foundation`
- Изменить: `contracts/foundation/{borderWidth,colorRole,cornerRadius,elevation,icon,size,spacing,typographyRole}/README.md`

Восемь README показываются группой: тексты короткие и похожие. Тест — `validate.py`.

Обязательно сохранить:
- `ColorRole`: раздел «Поведение» с правилом пары `light` и `dark` у `custom` — на него ссылается `figma-plugin/src/render.ts:15`;
- `Icon`: требования к рисунку SVG — в «Поведении», на README ссылается `tools/registry/contracts.py:44`.

Разобрать с пользователем:
- `ColorRole`: `inverseSurface` и `inverseOnSurface` в теме `default` одинаковы в режимах `light` и `dark` — намеренно ли;
- `CornerRadius`: ограничение `full` половиной меньшей стороны не проверено на платформах — в #417 этого вопроса нет, добавить ли;
- `Elevation`: граница размытия не выражается форматом; `spread` не поддерживается в SwiftUI — в #417 этого нет, добавить ли; тень из нескольких слоёв;
- `Icon`: иллюстрации и генерация ресурсов платформ из SVG — задачи или удалить;
- `TypographyRole`: Dynamic Type и сопоставление ролей со стилями iOS; OpenType-функции роли — задачи или удалить;
- величины темы `default` и таблицы ролей — видно ли это из контракта и темы.

- [ ] 1. Показать пользователю 8 новых README, таблицу «удалено → куда ушло» и вопросы выше; дождаться «да»
- [ ] 2. Записать README; задачи, на которые пользователь согласился, — `task new`; добавления в #417 — после «да» на текст
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Приёмка
- [ ] Запустить `sh -c 'test -z "$(python3 tools/sync.py)"'` — код выхода 0: менять нечего
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `sh -c '! grep -rlx "## Назначение" contracts/foundation'` — код выхода 0: старых README нет
- [ ] Запустить `python3 tools/bundle.py` — код выхода 0
- [ ] Что даёт этот PR — проверено: по каждому README понятно, когда брать сущность и чем её заменить

## PR 3: README `core` без `Event` — по шаблону
**Объём:** `contracts/core/{padding,layout,appearance,component}/README.md` — перевод; ≈ 4 файла

Выполняется в диалоге: «Технические детали», «Перевод одного README». Одна задача — один README, порядок — от простого к сложному. Тест — `validate.py`.

### Задача 5: README `Padding`
- Изменить: `contracts/core/padding/README.md`

Разобрать: `start` и `end` вместо `left` и `right` — в «Почему так»; значение по умолчанию `{ "all": "zero" }` — видно из `Component.json`, удалить ли.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Задача 6: README `Layout`
- Изменить: `contracts/core/layout/README.md`

Разобрать: почему нет `x`/`y`, Scale и связей между соседями — в «Почему так»; закреплённые дети в потоковых контейнерах не поддерживаются — в «Поведение» или задача. Именованных образцов нет — раздела «Примеры» нет.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Задача 7: README `Appearance`
- Изменить: `contracts/core/appearance/README.md`

Разобрать: стили оформления вместо повтора полей в состояниях, `gradient`, анимация перехода между состояниями — задачи или удалить; порядок слоёв оформления — в «Поведение».

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Задача 8: README `Component`
- Изменить: `contracts/core/component/README.md`

Обязательно сохранить: подраздел «### Поле `id`» внутри «Поведения» — на `#поле-id` ссылаются `docs/project/figma/presets.md:70` и `contracts/components/scrollList/README.md:104`, на его название — `tools/registry/contracts.py`; подраздел «### Индикаторы» там же — на него по названию ссылается `docs/project/figma/figma-json.md:89-90`. Схема индикатора заменяется текстом.

Разобрать: «остальные поля базовой модели обсуждаются» — удалить ли; `fill` у содержимого индикатора и повтор угла — уже #37; компоненты разных размеров — уже #47; индикаторы в библиотеке Figma — задача или удалить.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Приёмка
- [ ] Запустить `sh -c 'test -z "$(python3 tools/sync.py)"'` — код выхода 0: менять нечего
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `sh -c 'grep -rlx "## Назначение" contracts/core | grep -v event/ | wc -l | grep -qw 0'` — код выхода 0: старый README в `core` только у `Event`
- [ ] Запустить `grep -q '^### Поле .id.$' contracts/core/component/README.md` — код выхода 0
- [ ] Запустить `python3 tools/bundle.py` — код выхода 0
- [ ] Что даёт этот PR — проверено: README `core` понятны без кода и схем

## PR 4: README `Event` и компонентов — по шаблону
**Объём:** `contracts/core/event/README.md`, `contracts/components/*/README.md` — перевод; ≈ 8 файлов

Выполняется в диалоге: «Технические детали», «Перевод одного README». Одна задача — один README. Тест — `validate.py`.

### Задача 9: `dev` с #413 — в long-ветке
Файлов плана не меняет: README из #413 должны быть в ветке до их перевода.

- [ ] 1. Запустить `gh issue view 413 --json state --jq .state` — `CLOSED`; `OPEN` — остановиться: блок ждёт #413
- [ ] 2. Запустить `task start 416 entity-readme-template --long`, затем `git fetch origin` и `git merge origin/dev` — без конфликтов; конфликт — показать пользователю
- [ ] 3. Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Запустить `git push origin long/416-entity-readme-template` — код выхода 0; отказ — остановиться и спросить пользователя
- [ ] 5. Запустить `task start 416 entity-readme-template-pr4 --from long/416-entity-readme-template` — ветка блока создана

### Задача 10: README `Event`
- Изменить: `contracts/core/event/README.md`

Обязательно сохранить: событие не из набора компонента валидатор отклоняет (текст #413). Образцы в «Примерах»: `change`, `click`, `focus`, `longPress`, `reachEnd`, `submit`, `unfocus`.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Задача 11: README `Badge`
- Изменить: `contracts/components/badge/README.md`

Обязательно сохранить: статусные плашки и теги — не бейджи; ширина не меньше высоты; типовая геометрия — таблица-правило. Образцы: `count`, `dot`, `icon`.

Разобрать: вид из темы (`tone`) — задача или удалить.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Задача 12: README `Image`
- Изменить: `contracts/components/image/README.md`

Обязательно сохранить: картинка на фоне — `Container` с `overlay`; почему нет `tint` и `alpha`; рекомендуемые форматы. Образцы: `appIcon`, `avatarOnline`, `icon`, `productPhoto`.

Разобрать: подпись для экранного диктора, анимированная заглушка — задачи или удалить; правило `https://` держится только на README — нарушает `CTR-MODEL-2`, задача ли.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Задача 13: README `Text`
- Изменить: `contracts/components/text/README.md`

Обязательно сохранить: поведение символа при обрезке и переносе; многоточие в начале и середине — только при одной строке; почему нет `justify`. Образцы: `iconLabel`, `inStock`, `label`, `priceWithLink`.

Разобрать: фуригана, язык фрагмента, `gradient`, «`spans` не пуст» — задачи или удалить.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Задача 14: README `Container`
- Изменить: `contracts/components/container/README.md`

Обязательно сохранить: `baseline` только у строки и как выравнивается ребёнок без текста; почему нет `spaceAround`, `spaceEvenly`, `maxLines`; почему один контейнер, а не `Row`, `Column` и `Overlay`. «Сборка макетов в Figma» уже в `render.md` (задача 3) — удалить. Образцы: `productCard`, `promoBanner`, `tagCloud`.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Задача 15: README `Pressable`
- Изменить: `contracts/components/pressable/README.md`

Обязательно сохранить: выключенный `Pressable` не перехватывает нажатие; срабатывает самый глубокий кликабельный элемент; таблица «состояние — когда активно — какое дерево»; одинаковый `id` в деревьях — один элемент; события — `click` и `longPress` (текст #413). Образцы: `defaultOnly`, `insufficientFunds`, `pressedLabel`, `productCard`.

Разобрать: выбор (`selected`), вибро-отклик — задачи или удалить.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Задача 16: README `TextField`
- Изменить: `contracts/components/textField/README.md`

Обязательно сохранить: правила, на которые ссылаются `tools/registry/contracts.py` и `figma-plugin/src/render.ts` (одно `autofocus`, запреты при `multi`, цвета и деревья по состояниям), — в «Поведении»; там же таблица вывода `auto` для `capitalization` и `autocorrect` — это правило, а не копия контракта: на неё ссылаются `definitions/Capitalization.json:8` и `definitions/Autocorrect.json:8`, а `format.md:312` требует описывать её в README; почему `disabled` обязателен и почему его тип шире, чем у `PressableStates`, — в «Почему так». Образцы: `amount`, `disabledFilled`, `email`, `emailEmpty`, `message`, `password`, `search`, `smsCode`.

Разобрать: форматированный ввод, маски, выделяемый текст без редактирования — есть ли задачи; ограничения, которые не выражаются форматом, — задача или удалить.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Задача 17: README `ScrollList`
- Изменить: `contracts/components/scrollList/README.md`

Обязательно сохранить: ключ элемента и повтор `id`; `padding` против `contentPadding`; когда срабатывает `reachEnd`; доля окна, расстановка в сетке, адаптивные колонки, страница пейджера — темы «Поведения», на них ссылается `render.md`; вложенная прокрутка; почему `ScrollList`, а не `List`. «Не проверено» — уже в #417, событие смены страницы — уже #219. Образцы: `carousel`, `chat`, `gallery`, `onboarding`, `search`, `settings`, `shelf`, `videoFeed`.

- [ ] 1. Показать новый README, «удалено → куда ушло» и вопросы; дождаться «да»
- [ ] 2. Записать README
- [ ] 3. Запустить `python3 tools/sync.py` — вывод пуст, затем `python3 tools/validate.py` — `Ошибок нет`
- [ ] 4. Коммит

### Приёмка
- [ ] Запустить `sh -c 'test -z "$(python3 tools/sync.py)"'` — код выхода 0: менять нечего
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `sh -c '! grep -rlx "## Назначение" contracts'` — код выхода 0: старых README нет
- [ ] Запустить `python3 tools/bundle.py` — код выхода 0
- [ ] Что даёт этот PR — проверено: ответ на вопрос «кнопка `Pressable` выключена, куда уйдёт нажатие?» находится по заголовку в «Поведении»

## PR 5: старого формата README в репозитории нет
**Объём:** `tools/`, `tests/` — удаление старого кода; `docs/project/`, `figma-plugin/src/render.ts`, `figma/releaseChecklist.json` — ссылки и описания; ≈ 18–19 файлов

Перед блоком: все README переведены (приёмка PR 4). Выполняет `/execute`.

### Задача 18: Валидатор и `sync.py` без старого формата
- Изменить: `tools/validation/check_readmes.py`, `tools/validation/check_layout.py`, `tools/validation/check_samples.py`, `tools/validate.py`, `tools/generation/samples.py`, `tools/sync.py`
- Изменить: `tests/test_check_readmes.py`, `tests/test_check_layout.py`, `tests/test_check_samples.py`
- Изменить: `docs/project/contracts/files.md`, `docs/project/architecture/README.md`
- Изменить: `.coveragerc` — только если замер вырос до целого процента

Рефакторинг: поведение проверок по шаблону прежнее, удаляется код, у которого не осталось входа.

- [ ] 1. Тесты:
  - `tests/test_check_readmes.py`: `test_other_and_old_readmes_not_checked` заменить на:
```python
def test_other_readmes_not_checked() -> None:
    assert list(check_readmes(Repo(readmes={Path("docs/README.md"): "# Docs\n"}))) == []
```
  - `tests/test_check_layout.py`: удалить импорт `README_SECTIONS`, константу `README`, функцию `readme`, тесты `test_readme_sections`, `test_readme_by_template_skipped`, `test_heading_inside_code_block_is_not_section`, `test_usage_allowed_markdown`, `test_usage_forbidden_markdown`, `test_unreadable_readme_not_checked`; `README_WHERE` остаётся — его использует `test_entity_name_contract_and_readme`;
  - `tests/test_check_samples.py`: удалить импорты `pytest`, `OLD_SECTION` и `check_sample_blocks`, константы `README`, `LINKS`, `BLOCK`, `README_WHERE`, функцию `blocks` и тесты от `test_readme_up_to_date` до `test_readme_not_compared_with_broken_samples` включительно, вместе с `test_readme_by_template_skipped`. `pytest` уже нужен другому тесту файла (его мог добавить #413) — импорт оставить
- [ ] 2. `tools/validation/check_readmes.py`: удалить `OLD_SECTION` с комментарием над ней и функцию `is_old`; условие в `check_readmes` —
```python
        if path.parts[0] != "contracts":
            continue
```
- [ ] 3. `tools/validation/check_layout.py`: удалить импорты `itertools`, `MarkdownIt`, `Token`, `is_old`; константы `USAGE_SECTION`, `README_SECTIONS`, `USAGE_FORBIDDEN` с комментарием, `MARKDOWN`; функции `_readme_problems` и `_usage_problems`. Первая строка модуля и конец цикла `check_entities`:
```python
"""Проверки раскладки: каталоги contracts/ и themes/, наличие README, схемы в IDE."""
```
```python
        if entity / "README.md" not in repo.files:
            yield Problem(entity, f"нет README.md {README_WHERE}")
```
- [ ] 4. `tools/validation/check_samples.py`: удалить функцию `check_sample_blocks`, импорты `render` и `is_old`; первая строка модуля:
```python
"""Проверки образцов и демо-экранов (docs/project/contracts/files.md, «Образцы»)."""
```
  `tools/validate.py`: убрать `check_sample_blocks` из импорта и `CHECKS`
- [ ] 5. `tools/generation/samples.py`: удалить `MARKER`, `LINK`, `GENERATED`, `render`, импорты `re`, `Mapping`, `PurePosixPath`; докстринг модуля:
```python
"""Образцы: генерация min и max, формат файлов (docs/project/contracts/files.md, «Образцы»)."""
```
- [ ] 6. `tools/sync.py` целиком:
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
- [ ] 7. Документация: в `docs/project/contracts/files.md` удалить абзац «README, которые ещё не переведены на шаблон (#416), …»; в `docs/project/architecture/README.md` в строке `tools/sync.py` «обновляет `min.json` и `max.json`, образцы в README, `.idea/jsonSchemas.xml`» заменить на «обновляет `min.json` и `max.json`, `.idea/jsonSchemas.xml`»
- [ ] 8. Запустить `pytest tests/test_check_readmes.py tests/test_check_layout.py tests/test_check_samples.py tests/test_samples.py tests/test_validate.py --no-cov` — `passed`, упавших нет
- [ ] 9. Запустить `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; `pytest` — `passed`, покрытие ≥ 94 %; `python3 tools/validate.py` — `Ошибок нет`; `python3 tools/sync.py` — вывод пуст
- [ ] 10. Замер ≥ 95 % — поднять `fail_under` в `.coveragerc` до замера с округлением вниз; меньше — не менять
- [ ] 11. Коммит — тесты и код вместе

### Задача 19: Ссылки и описания — на новые разделы
- Изменить: `docs/project/contracts/format.md`, `docs/project/figma/render.md`, `docs/project/architecture/bundle.md`
- Изменить: `tools/registry/contracts.py`, `figma-plugin/src/render.ts` — комментарии и текст сообщения
- Изменить: `figma-plugin/src/documentation.ts:42` — только комментарий
- Изменить: `figma/releaseChecklist.json` — текст пункта 13

Тест: не применим — ссылки, комментарии и тексты без логики; сообщение об `autofocus` тестами дословно не проверяется.

- [ ] 1. Ссылки: `README.md#варианты` → `README.md#поведение` — `docs/project/contracts/format.md` (1 место, `Pressable`), `docs/project/figma/render.md` (6 мест: `Pressable`, `TextField`, четыре раза `ScrollList`)
- [ ] 2. Комментарии и сообщение: «Варианты» → «Поведение» рядом с путём README —
  - `tools/registry/contracts.py` — комментарий у `STATE_TREES`, докстринги и сообщение об `autofocus` (5 мест: строки 51, 700, 707, 743, 765 до #413);
  - `figma-plugin/src/render.ts` — строки 15, 41, 46, 51, 55, 60, 63, 1562 (8 мест);
  - `figma-plugin/src/documentation.ts:42` — `(docs/project/contracts/files.md, «README сущности»)` → `(docs/project/figma/manifest.md, «Источники текстов»)`; код не менять
- [ ] 3. `docs/project/architecture/bundle.md:44`: `{ "Назначение": "…", "Рекомендации по использованию": "…" }` → `{ "Когда использовать": "…", "Поведение": "…" }`
- [ ] 4. `figma/releaseChecklist.json`, пункт 13: `"text": "README написан по шаблону и понятен без контракта.",`
- [ ] 5. Запустить `git grep -nE 'README\.md#варианты|README\.md[^|]*«Варианты»' -- docs tools figma-plugin/src contracts` — вывод пуст, код выхода 1
- [ ] 6. Запустить `ruff format --check` — `files already formatted`; `ruff check` — `All checks passed!`; `python3 tools/validate.py` — `Ошибок нет`; `npm --prefix figma-plugin run typecheck` и `npm --prefix figma-plugin run build` — код выхода 0
- [ ] 7. Коммит

### Приёмка
- [ ] Запустить `ruff format --check` — `files already formatted`
- [ ] Запустить `ruff check` — `All checks passed!`
- [ ] Запустить `pytest` — `passed`, покрытие ≥ 94 %
- [ ] Запустить `python3 tools/validate.py` — `Ошибок нет`
- [ ] Запустить `python3 tools/bundle.py` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run typecheck` — код выхода 0
- [ ] Запустить `npm --prefix figma-plugin run build` — код выхода 0
- [ ] Запустить `sh -c '! git grep -nE "README_SECTIONS|check_sample_blocks|OLD_SECTION" -- tools tests'` — код выхода 0
- [ ] Критерии цели из «Обзора» — по пунктам
- [ ] Порог `fail_under` в `.coveragerc` не снижен

## Открыто
- Открытые вопросы старых README (строки «Разобрать» задач 4–17): задача, #417 или удалить — пользователь — до записи каждого README
- Слияние #413 в `dev` — пользователь — до PR 4

## После завершения
- Ручная проверка: собрать плагин, открыть его в Figma с набором из ветки и построить документацию — страницы `foundation`, `core` и компонентов строятся без ошибок в отчёте, секции Usage нет.
