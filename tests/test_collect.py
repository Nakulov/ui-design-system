from pathlib import Path

from bundling.collect import collect
from registry.contracts import ICON, ROOT, Contract, Registry
from validation.repo import Json, Repo

BADGE = "components/badge/Badge"
TEXT = "components/text/Text"
ICON_VALUES = {
    "$ref": ICON,
    "valueType": {"$ref": "IconValue"},
    "modes": [{"name": "light", "values": {"check": {"source": "icons/check.svg", "mirrored": False}}}],
}


def contract(path: str, **data: Json) -> Contract:
    return Contract(ROOT / path, {"name": Path(path).stem, "type": "object"} | data)


REGISTRY = Registry(
    [
        contract("contracts/components/text/Text.json"),
        contract(
            "contracts/components/badge/Badge.json",
            extends="core/component/Component",
            properties=[{"name": "content", "$ref": "BadgeContent"}],
        ),
    ]
)


def bundle(files: dict[str, Json] | None = None, **content: object) -> dict[str, Json]:
    json = {"spec-versions.json": {"bundleFormat": "1"}} | (files or {})
    repo = {
        "json": {Path(path): data for path, data in json.items()},
        "registry": REGISTRY,
        "values": {Path("themes/default/Icon.values.json"): ICON_VALUES},
        "svg": {Path("themes/default/icons/check.svg"): "<svg/>"},
    }
    return collect(Repo(**(repo | content)), {"commit": "abc"})


def test_sections_copied_as_is() -> None:
    result = bundle(checklist={"items": []})

    assert result["specVersions"] == {"bundleFormat": "1"}
    assert result["source"] == {"commit": "abc"}
    assert result["theme"] == "default"
    assert result["checklist"] == {"items": []}


def test_contracts_sorted_with_resolved_refs() -> None:
    contracts = bundle()["contracts"]

    assert list(contracts) == [BADGE, TEXT]
    assert contracts[BADGE] == {
        "name": "Badge",
        "type": "object",
        "extends": "core/component/Component",
        "properties": [{"name": "content", "$ref": "components/badge/BadgeContent"}],
    }


def test_values_of_default_theme() -> None:
    size = {
        "$ref": "foundation/size/Size",
        "valueType": "integer",
        "modes": [{"name": "light", "values": {"m": 24, "l": {"$ref": "themes/default/Scale", "value": "x2"}}}],
    }
    files = {
        Path("themes/default/Icon.values.json"): ICON_VALUES,
        Path("themes/default/Size.values.json"): size,
        Path("themes/dark/Size.values.json"): size | {"modes": []},
    }

    assert bundle(values=files)["values"] == {
        ICON: {
            "valueType": {"$ref": "themes/default/IconValue"},
            "modes": [
                {
                    "name": "light",
                    "values": {"check": {"source": "themes/default/icons/check.svg", "mirrored": False}},
                }
            ],
        },
        "foundation/size/Size": {
            "valueType": "integer",
            "modes": [{"name": "light", "values": {"m": 24, "l": {"alias": "themes/default/Scale#x2"}}}],
        },
    }


def test_icons_with_drawings() -> None:
    assert bundle()["icons"] == {f"{ICON}#check": {"svg": "<svg/>", "mirrored": False}}


def test_figma_without_own_ref() -> None:
    files = {Path("contracts/components/badge/figma.json"): {"$ref": "Badge", "parts": [{"$ref": "BadgeContent"}]}}

    assert bundle(figma=files)["figma"] == {BADGE: {"parts": [{"$ref": "components/badge/BadgeContent"}]}}


def test_samples_of_known_entities() -> None:
    files = {
        "contracts/components/badge/samples/min.json": {"Badge": {}},
        "contracts/components/badge/demos/min.json": {"Badge": {"id": "demo"}},
        "contracts/components/lost/samples/min.json": {"Lost": {}},
    }

    assert bundle(files)["samples"] == {f"{BADGE}#min": {"Badge": {}}}


def test_screens_by_file_name() -> None:
    assert bundle({"screens/messages.json": {"Container": {}}})["screens"] == {"messages": {"Container": {}}}


def test_presets_and_elements_by_path() -> None:
    result = bundle(
        presets={Path("figma/presets/Button.json"): {"name": "Button"}},
        elements={
            Path("contracts/core/layout/demos/width.json"): {"holes": {}},
            Path("figma/documentation/elements/heading.json"): {"model": {}},
        },
    )

    assert result["presets"] == {"figma/presets/Button": {"name": "Button"}}
    assert result["documentation"] == {
        "core/layout/demos/width": {"holes": {}},
        "figma/documentation/elements/heading": {"model": {}},
    }


def test_texts_by_readme_section() -> None:
    readmes = {
        Path("README.md"): "## Запуск\n",
        Path("contracts/components/badge/README.md"): "# Badge\n\n## Назначение\n\nМетка.\n\n### Вид\n\n## Варианты\n",
        Path("contracts/components/text/README.md"): "# Text\n",
    }

    assert bundle(readmes=readmes)["texts"] == {
        BADGE: {"Назначение": "Метка.\n\n### Вид", "Варианты": ""},
        TEXT: {},
    }


def test_manifest_examples_by_id() -> None:
    examples = [{"demo": "sizes", "title": "Размеры"}, {"sample": "min"}, {"sample": "Text#label"}]
    sections = [{"id": "overview"}, {"id": "usage", "examples": examples}]
    files = {Path("contracts/components/badge/docs.json"): {"$ref": "Badge", "sections": sections}}

    assert bundle(manifests=files)["manifests"] == {
        BADGE: {
            "sections": [
                {"id": "overview"},
                {
                    "id": "usage",
                    "examples": [
                        {"demo": "components/badge/demos/sizes", "title": "Размеры"},
                        {"sample": f"{BADGE}#min"},
                        {"sample": f"{TEXT}#label"},
                    ],
                },
            ]
        }
    }
