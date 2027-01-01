from pathlib import Path

import pytest

from registry.contracts import ROOT, Contract, Registry, file_id
from validation.check_documentation import check_elements, check_manifests, check_previews, check_unused_demos
from validation.repo import Repo

IMAGE = Path("contracts/components/image/Image.json")
LAYOUT = Path("contracts/core/layout/Layout.json")
TEXT = Path("contracts/components/text/Text.json")
SIZE = Path("contracts/foundation/size/Size.json")
PREVIEW = SIZE.with_name("preview.json")
DEMO = LAYOUT.parent / "demos/sizing.json"
ELEMENT = Path("figma/documentation/elements/heading.json")
SAMPLE = IMAGE.parent / "samples/icon.json"
GENERATED_SAMPLE = IMAGE.parent / "samples/ImageSampleMin.json"
LIBRARY = "(docs/project/figma/documentation.md, «Библиотека оформления»)"
SECTIONS = "(docs/project/figma/manifest.md, «Секции по видам сущностей»)"
PLATFORMS = {"id": "platformSupport", "type": "platformSupport", "title": "Platform Support"}


def contract(path: Path, **data: object) -> Contract:
    return Contract(ROOT / path, {"name": path.stem, **data})


BASE = contract(
    Path("contracts/core/component/Component.json"),
    type="base",
    properties=[],
    releaseVersions={"figma": "willNotBeReleased"},
)
HEADING = {"name": "label", "type": "string", "required": True}
REGISTRY = Registry(
    [
        BASE,
        contract(IMAGE, type="object", extends="core/component/Component", properties=[HEADING]),
        contract(LAYOUT, type="object", properties=[]),
        contract(SIZE, type="enum", values=[]),
    ]
)


def elements(found: dict[Path, dict]) -> list[str]:
    return [str(problem) for problem in check_elements(Repo(registry=REGISTRY, elements=found))]


def previews(*files: Path, **found: dict) -> list[str]:
    values = {Path("themes/default/Size.values.json"): {}}
    repo = Repo(files=frozenset(files), registry=REGISTRY, values=values, elements=found.get("elements", {}))
    return [str(problem) for problem in check_previews(repo)]


def manifest(path: Path, *sections: dict, name: str | None = None) -> list[str]:
    docs = path.with_name("docs.json")
    others = {other.with_name("docs.json") for other in (IMAGE, LAYOUT)}
    found = {docs: {"$ref": name or file_id(ROOT / path), "sections": list(sections)}}
    repo = Repo(files=frozenset({SAMPLE, GENERATED_SAMPLE, DEMO, *others}), registry=REGISTRY, manifests=found)
    prefix = f"{docs}: "
    return [str(problem).removeprefix(prefix) for problem in check_manifests(repo)]


def section(kind: str, *examples: dict, **changes: object) -> dict:
    title = {} if kind == "overview" else {"title": kind}
    return {"id": kind, "type": kind} | title | ({"examples": list(examples)} if examples else {}) | changes


def test_valid_element() -> None:
    element = {"holes": {"text": {"kind": "text", "sample": "a"}}, "model": {"Image": {"label": "$text"}}}

    assert elements({ELEMENT: element}) == []


def test_element_name_and_holes() -> None:
    path = ELEMENT.with_name("Heading.json")
    element = {"holes": {"title": {"kind": "text", "sample": "a"}}, "model": {"Image": {"label": "$text"}}}

    assert elements({path: element}) == [
        f"{path}: имя элемента не в lowerCamelCase",
        f"{path}: дырка «$text» не объявлена в holes",
        f"{path}: дырка «title» не используется в model",
    ]


def test_demo_without_holes() -> None:
    element = {"holes": {"text": {"kind": "text", "sample": "a"}}, "model": {"Image": {"label": "$text"}}}

    assert elements({DEMO: element}) == [f"{DEMO}: у демонстрации нет дырок: holes пустой {LIBRARY}"]


def test_element_model() -> None:
    assert elements({ELEMENT: {"holes": {}, "model": {"Image": {}}}}) == [
        f"{ELEMENT}: с подставленными sample: модель.Image: нет обязательного поля «label»"
    ]


def test_previews() -> None:
    lost = IMAGE.with_name("preview.json")

    assert previews(PREVIEW, elements={PREVIEW: {"holes": {"value": {}}}, ELEMENT: {"holes": {}}}) == []
    assert previews() == [f"{SIZE}: нет превью величин {PREVIEW} {LIBRARY}"]
    assert previews(PREVIEW, elements={PREVIEW: {"holes": {}}, lost: {"holes": {}}}) == [
        f"{PREVIEW}: у превью одна дырка value — имя варианта",
        f"{lost}: превью без публичной foundation-сущности с файлом значений",
    ]


def test_preview_of_values_in_contract() -> None:
    scale = contract(SIZE, type="enum", valueType="integer", values=[])
    repo = Repo(registry=Registry([BASE, scale]))

    assert [str(problem) for problem in check_previews(repo)] == [
        f"{SIZE}: нет превью величин {PREVIEW.as_posix()} {LIBRARY}"
    ]


def test_valid_manifests() -> None:
    sample, demo = {"id": "icon", "sample": SAMPLE.as_posix()}, {"id": "sizing", "demo": "sizing"}

    assert manifest(IMAGE, section("overview", sample), section("variants", sample), PLATFORMS) == []
    assert manifest(LAYOUT, section("overview"), section("states", demo), PLATFORMS) == []


def test_example_of_other_component() -> None:
    label = TEXT.parent / "samples/TextLabelSample.json"
    own, other = {"id": "icon", "sample": SAMPLE.as_posix()}, {"id": "other", "sample": label.as_posix()}
    text = contract(TEXT, type="object", extends="core/component/Component", properties=[HEADING])
    docs = IMAGE.with_name("docs.json")
    files = {SAMPLE, label, DEMO, docs, LAYOUT.with_name("docs.json"), TEXT.with_name("docs.json")}
    manifests = {
        docs: {
            "$ref": "components/image/Image",
            "sections": [section("overview", own), section("variants", other), PLATFORMS],
        }
    }
    repo = Repo(files=frozenset(files), registry=Registry([*REGISTRY, text]), manifests=manifests)

    assert [str(problem) for problem in check_manifests(repo)] == []


def test_manifest_missing() -> None:
    assert [str(problem) for problem in check_manifests(Repo(registry=REGISTRY))] == [
        f"{path}: нет манифеста документации docs.json (docs/project/figma/manifest.md, «Структура»)"
        for path in (IMAGE, LAYOUT)
    ]


def test_manifest_of_other_entity() -> None:
    assert manifest(SIZE, PLATFORMS) == [
        (
            "манифест есть только у публичных компонентов и сущностей core, видимых в Figma "
            "(docs/project/figma/manifest.md, «Структура»)"
        )
    ]


def test_manifest_owner_and_platforms() -> None:
    usage = section("usage")

    assert manifest(IMAGE, usage, usage, name="components/text/Text") == [
        "$ref «components/text/Text»: ожидается «components/image/Image» — контракт рядом с манифестом",
        "id секции «usage» повторяется",
        f"секция platformSupport обязательна, одна и последняя {SECTIONS}",
    ]


@pytest.mark.parametrize(
    ("path", "wrong", "message"),
    [
        (
            IMAGE,
            section("states"),
            f"type из overview, platformSupport, properties, usage, variants {SECTIONS}",
        ),
        (LAYOUT, section("overview", title="a"), f"поле «title» не допускается в секции overview {SECTIONS}"),
        (IMAGE, {"id": "usage", "type": "usage"}, "нет title"),
        (
            LAYOUT,
            section("overview", {"id": "a", "demo": "sizing"}),
            f"поле «examples» не допускается в секции overview {SECTIONS}",
        ),
        (IMAGE, section("variants"), "нет примеров examples"),
        (
            IMAGE,
            section("overview", {"id": "a", "sample": SAMPLE.as_posix()}, {"id": "b", "sample": SAMPLE.as_posix()}),
            f"в Overview компонента ровно один основной пример {SECTIONS}",
        ),
        (
            IMAGE,
            section("variants", {"id": "a", "sample": SAMPLE.as_posix()}, {"id": "a", "sample": SAMPLE.as_posix()}),
            "id примера «a» повторяется",
        ),
    ],
)
def test_section(path: Path, wrong: dict, message: str) -> None:
    assert manifest(path, wrong, PLATFORMS) == [f"sections[0]: {message}"]


NOT_SAMPLE = "не сэмпл компонента: ожидается путь contracts/components/<сущность>/samples/<имя>.json"


@pytest.mark.parametrize(
    ("reference", "problem"),
    [
        ("icon", NOT_SAMPLE),
        ("contracts/core/layout/samples/LayoutSampleMin.json", NOT_SAMPLE),
        ("contracts/components/lost/samples/LostSample.json", NOT_SAMPLE),
        ("contracts/components/image/samples/ImageLostSample.json", "нет файла"),
        (GENERATED_SAMPLE.as_posix(), "сгенерированный сэмпл в документации не используется"),
    ],
)
def test_example_of_component(reference: str, problem: str) -> None:
    assert manifest(IMAGE, section("variants", {"id": "a", "sample": reference, "demo": "sizing"}), PLATFORMS) == [
        (
            "sections[0].examples[0]: demo не допускается у компонента, пример — sample "
            "(docs/project/figma/manifest.md, «Примеры»)"
        ),
        (
            f"sections[0].examples[0]: sample «{reference}» — {problem} "
            "(docs/project/figma/manifest.md, «Примеры компонентов»)"
        ),
    ]


def test_example_of_core() -> None:
    assert manifest(LAYOUT, section("variants", {"id": "a", "sample": "icon"}), PLATFORMS) == [
        (
            "sections[0].examples[0]: sample не допускается у core, пример — demo "
            "(docs/project/figma/manifest.md, «Примеры»)"
        ),
        (
            "sections[0].examples[0]: demo «» — нет файла в demos/ сущности "
            "(docs/project/figma/manifest.md, «Демонстрации»)"
        ),
    ]


def test_unused_demo() -> None:
    docs = LAYOUT.with_name("docs.json")
    used = {docs: {"sections": [section("states", {"id": "a", "demo": "sizing"})]}}
    found = {DEMO: {}, ELEMENT: {}}

    assert list(check_unused_demos(Repo(elements=found, manifests=used))) == []
    assert [str(problem) for problem in check_unused_demos(Repo(elements=found))] == [
        f"{DEMO}: демонстрация не используется ни одним манифестом"
    ]
    assert list(check_unused_demos(Repo(elements=found, files=frozenset({docs})))) == []
