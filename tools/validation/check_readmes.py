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
    for path, text in sorted(repo.readmes.items()):
        if path.parts[0] != "contracts" or is_old(text):
            continue
        tokens = MARKDOWN.parse(text)
        sections = _sections(tokens)
        yield from _structure_problems(path, tokens, sections)
        yield from _code_problems(path, tokens)
        yield from _example_problems(repo, path, sections)
        yield from _link_problems(repo, path, tokens)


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


def _link_problems(repo: Repo, path: Path, tokens: list[Token]) -> Iterator[Problem]:
    folders = {parent for file in repo.files for parent in file.parents}
    for target in _links(tokens):
        if not EXTERNAL.match(target) and _resolve(path, target) not in repo.files | folders:
            yield Problem(path, f"ссылка на несуществующий файл {target} {WHERE}")


def _links(tokens: list[Token]) -> list[str]:
    """Цели ссылок и картинок в порядке текста."""
    parts = [part for token in tokens for part in (token.children or ())]
    return [str(part.attrs.get("href", part.attrs.get("src"))) for part in parts if part.type in ("link_open", "image")]


def _resolve(readme: Path, target: str) -> Path:
    """Путь цели ссылки от корня репозитория; ссылка внутри файла — сам README."""
    file = unquote(target.partition("#")[0])
    return Path(posixpath.normpath((readme.parent / file).as_posix())) if file else readme
