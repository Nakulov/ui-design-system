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
