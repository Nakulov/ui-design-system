from pathlib import Path

from registry.contracts import ROOT, Contract, Registry
from validation.check_samples import check_samples, check_screens
from validation.repo import Repo

FOLDER = Path("contracts/components/image")
MIN, MAX, ICON = (FOLDER / f"samples/{name}.json" for name in ("ImageSampleMin", "ImageSampleMax", "icon"))
HOME = Path("screens/home.json")
SMALL, FULL = {"Image": {"id": "id"}}, {"Image": {"id": "id", "label": "label"}}
VALID = {MIN: SMALL, MAX: FULL, ICON: {"Image": {"id": "icon"}}}
TEXT = Path("contracts/components/text")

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


def text_samples(variants: list[str]) -> list[str]:
    base = Contract(
        ROOT / "contracts/core/component/Component.json",
        {
            "name": "Component",
            "type": "base",
            "properties": [
                {"name": "id", "type": "string", "required": True},
                {
                    "name": "marks",
                    "type": "array",
                    "items": {"$ref": "core/component/definitions/Look"},
                    "required": False,
                },
            ],
        },
    )
    look = Contract(
        ROOT / "contracts/core/component/definitions/Look.json",
        {"name": "Look", "type": "enum", "values": [{"name": "plain"}]},
    )
    text = Contract(
        ROOT / TEXT / "Text.json",
        {
            "name": "Text",
            "type": "object",
            "extends": "core/component/Component",
            "overrides": [{"name": "marks", "variants": variants}],
        },
    )
    json = {TEXT / f"samples/{name}.json": {"Text": {"id": "id"}} for name in ("TextSampleMin", "TextSampleMax")}
    repo = Repo(files=frozenset(json), registry=Registry([base, look, text]), json=json)
    return [str(problem) for problem in check_samples(repo)]


def test_max_without_array_of_empty_variants() -> None:
    assert text_samples([]) == []


def test_max_requires_array_of_variants() -> None:
    found = text_samples(["plain"])
    max_path = TEXT / "samples/TextSampleMax.json"

    assert found[0].startswith(f"{max_path}: образец устарел: python3 tools/sync.py\n")
    assert found[1:] == [f"{max_path}: модель.Text: в max все свойства, нет: marks"]


def test_named_sample() -> None:
    path = FOLDER / "samples/ImageBigSample.json"

    assert samples(VALID | {path: {"Image": {"id": 1}}}) == [f"{path}: модель.Image.id: 1 — не string"]


def test_component_sample_has_name_key() -> None:
    assert samples(VALID | {ICON: {"id": "icon"}}) == [
        f"{ICON}: образец компонента записывается объектом с ключом «Image»"
    ]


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
