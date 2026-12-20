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
