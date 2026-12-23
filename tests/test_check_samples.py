from pathlib import Path

import pytest

from registry.contracts import ROOT, Contract, Registry
from validation.check_readmes import OLD_SECTION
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
BADGE = Path("contracts/components/badge")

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
    readmes = {README: f"{text}\n{OLD_SECTION}"}
    repo = Repo(files=frozenset({*VALID, *broken}), registry=REGISTRY, json=VALID, readmes=readmes)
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


def badge_samples(variants: list[str]) -> list[str]:
    base = Contract(
        ROOT / "contracts/core/component/Component.json",
        {
            "name": "Component",
            "type": "base",
            "properties": [
                {"name": "id", "type": "string", "required": True},
                {"name": "marks", "type": "array", "items": {"$ref": "Look"}, "required": False},
            ],
        },
    )
    look = Contract(
        ROOT / "contracts/core/component/definitions/Look.json",
        {"name": "Look", "type": "enum", "values": [{"name": "plain"}]},
    )
    badge = Contract(
        ROOT / BADGE / "Badge.json",
        {
            "name": "Badge",
            "type": "object",
            "extends": "core/component/Component",
            "overrides": [{"name": "marks", "variants": variants}],
        },
    )
    json = {BADGE / f"samples/{name}.json": {"Badge": {"id": "id"}} for name in ("min", "max")}
    repo = Repo(files=frozenset(json), registry=Registry([base, look, badge]), json=json)
    return [str(problem) for problem in check_samples(repo)]


def test_max_without_array_of_empty_variants() -> None:
    assert badge_samples([]) == []


def test_max_requires_array_of_variants() -> None:
    found = badge_samples(["plain"])
    max_path = BADGE / "samples/max.json"

    assert found[0].startswith(f"{max_path}: образец устарел: python3 tools/sync.py\n")
    assert found[1:] == [f"{max_path}: модель.Badge: в max все свойства, нет: marks"]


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


def test_readme_by_template_skipped() -> None:
    repo = Repo(files=frozenset(VALID), registry=REGISTRY, json=VALID, readmes={README: "# Image\n"})

    assert [str(problem) for problem in check_sample_blocks(repo)] == []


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
