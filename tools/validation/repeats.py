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
