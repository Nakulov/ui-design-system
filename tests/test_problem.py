from pathlib import Path

from validation.problem import Problem


def test_problem_without_line() -> None:
    assert str(Problem(Path("figma/a.json"), "нет поля")) == "figma/a.json: нет поля"


def test_problem_with_line() -> None:
    assert str(Problem(Path("figma/a.json"), "раскладка", line=3)) == "figma/a.json:3: раскладка"
