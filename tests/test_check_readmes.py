from pathlib import Path

import pytest

from validation.check_readmes import SECTIONS, check_readmes
from validation.repo import Repo

FOLDER = Path("contracts/components/badge")
README = FOLDER / "docs" / "README.md"
WHERE = "(docs/project/contracts/files.md, «README сущности»)"
INTRO = "# Badge\n\nМетка на углу.\n"
WHEN = "\n## Когда использовать\n\nСчётчик.\n"
EXAMPLES = "\n## Примеры\n\n- [Счётчик](../samples/count.json)\n"


def report(text: str, *samples: str) -> list[str]:
    docs = {Path("docs/a.md"), Path("docs/Общий файл.md")}
    files = {README, *docs, *(FOLDER / "samples" / f"{name}.json" for name in samples)}
    return [str(problem) for problem in check_readmes(Repo(files=frozenset(files), readmes={README: text}))]


def test_full_readme() -> None:
    text = f"{INTRO}{WHEN}\n## Поведение\n\n### Нажатие\n\nНет.\n\n## Почему так\n\nПросто.\n{EXAMPLES}"

    assert report(text, "count", "BadgeSampleMin", "BadgeSampleMax") == []


def test_only_required_parts() -> None:
    assert report(INTRO + WHEN) == []


@pytest.mark.parametrize("text", ["# Badge\n", "# Badge\n\n- пункт\n"])
def test_no_intro(text: str) -> None:
    assert report(text + WHEN) == [f"{README}: под заголовком нет вводного абзаца {WHERE}"]


@pytest.mark.parametrize("text", ["", "# Badge\n"])
def test_no_content(text: str) -> None:
    assert report(text) == [
        f"{README}: под заголовком нет вводного абзаца {WHERE}",
        f"{README}: нет раздела «Когда использовать» {WHERE}",
    ]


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


@pytest.mark.parametrize("text", [INTRO + WHEN, f"{INTRO}{WHEN}\n[Счётчик](../samples/count.json)\n"])
def test_sample_not_in_examples(text: str) -> None:
    assert report(text, "count") == [f"{README}: в разделе «Примеры» нет ссылки на samples/count.json {WHERE}"]


def test_links() -> None:
    text = "[a](../../../../docs/a.md#раздел) [b](#поведение) [c](https://example.com) [d](../../badge)"

    assert report(f"{INTRO}{WHEN}\n{text}\n") == []


def test_link_with_encoded_path() -> None:
    assert report(f"{INTRO}{WHEN}\n[a](<../../../../docs/Общий файл.md>)\n") == []


@pytest.mark.parametrize("target", ["../samples/lost.json", "../../../../../a.md"])
def test_broken_link(target: str) -> None:
    assert report(f"{INTRO}{WHEN}\n![a]({target})\n") == [f"{README}: ссылка на несуществующий файл {target} {WHERE}"]


def test_other_readmes_not_checked() -> None:
    assert list(check_readmes(Repo(readmes={Path("docs/README.md"): "# Docs\n"}))) == []
