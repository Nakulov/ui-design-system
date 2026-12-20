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
