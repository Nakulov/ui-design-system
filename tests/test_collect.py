from pathlib import Path

from bundling.collect import collect
from registry.contracts import ICON, ROOT, Contract, Registry
from validation.repo import Json, Repo

IMAGE = "components/image/Image"
TEXT = "components/text/Text"
ICON_VALUES = {
    "$ref": ICON,
    "valueType": {"$ref": "themes/default/IconValue"},
    "modes": [{"name": "light", "values": {"check": {"source": "icons/check.svg", "mirrored": False}}}],
}


def contract(path: str, **data: Json) -> Contract:
    return Contract(ROOT / path, {"name": Path(path).stem, "type": "object"} | data)


REGISTRY = Registry(
    [
        contract("contracts/components/text/Text.json"),
        contract(
            "contracts/components/image/Image.json",
            extends="core/component/Component",
            properties=[{"name": "content", "$ref": "components/image/ImageContent"}],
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


def test_frames_sorted() -> None:
    assert bundle()["frames"] == [
        "components/container/Container",
        "components/pressable/Pressable",
        "components/scrollList/ScrollList",
    ]


def test_contracts_sorted_as_is() -> None:
    contracts = bundle()["contracts"]

    assert list(contracts) == [IMAGE, TEXT]
    assert contracts[IMAGE] == {
        "name": "Image",
        "type": "object",
        "extends": "core/component/Component",
        "properties": [{"name": "content", "$ref": "components/image/ImageContent"}],
    }


def test_sections_sorted_by_path() -> None:
    size = {"$ref": "foundation/size/Size", "valueType": "integer", "modes": []}
    count = size | {"$ref": "foundation/count/Count"}
    section = [{"id": "overview"}]
    result = bundle(
        {
            "screens/b.json": {"Container": {}},
            "screens/a.json": {"Container": {}},
            "contracts/components/text/samples/min.json": {"Text": {}},
            "contracts/components/image/samples/min.json": {"Image": {}},
        },
        values={
            Path("themes/default/Size.values.json"): size,
            Path("themes/default/Icon.values.json"): ICON_VALUES,
            Path("themes/default/Count.values.json"): count,
        },
        figma={
            Path("contracts/components/text/figma.json"): {"$ref": "components/text/Text"},
            Path("contracts/components/image/figma.json"): {"$ref": "components/image/Image"},
        },
        presets={Path("figma/presets/B.json"): {}, Path("figma/presets/A.json"): {}},
        elements={
            Path("contracts/core/layout/demos/b.json"): {},
            Path("contracts/core/layout/demos/a.json"): {},
        },
        manifests={
            Path("contracts/components/text/docs.json"): {"$ref": "components/text/Text", "sections": section},
            Path("contracts/components/image/docs.json"): {"$ref": "components/image/Image", "sections": section},
        },
    )

    assert list(result["values"]) == ["foundation/count/Count", ICON, "foundation/size/Size"]
    assert list(result["figma"]) == [IMAGE, TEXT]
    assert list(result["samples"]) == [
        "contracts/components/image/samples/min.json",
        "contracts/components/text/samples/min.json",
    ]
    assert list(result["screens"]) == ["a", "b"]
    assert list(result["presets"]) == ["figma/presets/A", "figma/presets/B"]
    assert list(result["documentation"]) == ["core/layout/demos/a", "core/layout/demos/b"]
    assert list(result["manifests"]) == [IMAGE, TEXT]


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


def test_values_from_contract() -> None:
    folder = ROOT / "contracts/foundation/spacing"
    scale = {"name": "SpacingScale", "type": "enum", "valueType": "integer"}
    registry = Registry(
        [
            Contract(
                folder / "Spacing.json",
                {
                    "name": "Spacing",
                    "type": "oneOf",
                    "oneOf": [{"$ref": "foundation/spacing/definitions/SpacingScale", "inline": True}],
                },
            ),
            Contract(
                folder / "definitions/SpacingScale.json",
                scale | {"values": [{"name": "s", "value": 8}, {"name": "m", "value": 12}]},
            ),
        ]
    )
    values = bundle(registry=registry)["values"]

    assert values["foundation/spacing/Spacing"] == {
        "valueType": "integer",
        "modes": [{"name": "default", "values": {"s": 8, "m": 12}}],
    }
    assert "foundation/spacing/definitions/SpacingScale" not in values


def foundation(path: str, **data: Json) -> Contract:
    return Contract(ROOT / "contracts/foundation" / path, {"name": Path(path).stem} | data)


SHADOW = {"blur": 3, "color": {"custom": {"light": "#0000001F", "dark": "#00000052"}}}
SHADOWS = Registry(
    [
        foundation(
            "color/ColorRole.json",
            type="role",
            valueType={"$ref": "foundation/color/definitions/ThemedColor"},
            custom=True,
        ),
        foundation(
            "color/definitions/ThemedColor.json",
            type="object",
            properties=[{"name": "light", "type": "color"}, {"name": "dark", "type": "color"}],
        ),
        foundation(
            "elevation/Elevation.json",
            type="oneOf",
            oneOf=[{"$ref": "foundation/elevation/definitions/ElevationScale", "inline": True}],
        ),
        foundation(
            "elevation/definitions/ElevationScale.json",
            type="enum",
            valueType={"$ref": "foundation/elevation/definitions/ElevationStyle"},
            values=[{"name": "s", "value": SHADOW}],
        ),
        foundation(
            "elevation/definitions/ElevationStyle.json",
            type="object",
            properties=[{"name": "blur", "type": "float"}, {"name": "color", "$ref": "foundation/color/ColorRole"}],
        ),
    ],
    {"foundation/color/ColorRole": ["shadow"]},
)


def test_scale_colors_by_mode() -> None:
    assert bundle(registry=SHADOWS)["values"]["foundation/elevation/Elevation"] == {
        "valueType": {"$ref": "foundation/elevation/definitions/ElevationStyle"},
        "modes": [
            {"name": "light", "values": {"s": {"blur": 3, "color": "#0000001F"}}},
            {"name": "dark", "values": {"s": {"blur": 3, "color": "#00000052"}}},
        ],
    }


def test_icons_with_drawings() -> None:
    assert bundle()["icons"] == {f"{ICON}#check": {"svg": "<svg/>", "mirrored": False}}


def test_figma_without_own_ref() -> None:
    files = {
        Path("contracts/components/image/figma.json"): {
            "$ref": "components/image/Image",
            "parts": [{"$ref": "components/image/ImageContent"}],
        }
    }

    assert bundle(figma=files)["figma"] == {IMAGE: {"parts": [{"$ref": "components/image/ImageContent"}]}}


def test_samples_of_known_entities() -> None:
    files = {
        "contracts/components/image/samples/min.json": {"Image": {}},
        "contracts/components/image/demos/min.json": {"Image": {"id": "demo"}},
        "contracts/components/lost/samples/min.json": {"Lost": {}},
    }

    assert bundle(files)["samples"] == {
        "contracts/components/image/samples/min.json": {"owner": IMAGE, "model": {"Image": {}}}
    }


def test_figma_sample_refs_as_is() -> None:
    sample = "contracts/components/image/samples/ImageDotSample.json"
    files = {
        Path("contracts/components/image/figma.json"): {
            "$ref": "components/image/Image",
            "variants": {"content": {"none": sample}},
        }
    }

    assert bundle(figma=files)["figma"] == {IMAGE: {"variants": {"content": {"none": sample}}}}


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
        Path("contracts/components/image/samples/README.md"): "## Образцы\n",
        Path("contracts/components/image/docs/README.md"): (
            "# Image\n\n## Назначение\n\nМетка.\n\n### Вид\n\n## Варианты\n"
        ),
        Path("contracts/components/text/docs/README.md"): "# Text\n",
    }

    assert bundle(readmes=readmes)["texts"] == {
        IMAGE: {"Назначение": "Метка.\n\n### Вид", "Варианты": ""},
        TEXT: {},
    }


def test_manifest_examples_by_id() -> None:
    count, label = (
        "contracts/components/image/samples/ImageCountSample.json",
        "contracts/components/text/samples/TextLabelSample.json",
    )
    examples = [{"demo": "sizes", "title": "Размеры"}, {"sample": count}, {"sample": label}]
    sections = [{"id": "overview"}, {"id": "usage", "examples": examples}]
    files = {Path("contracts/components/image/docs.json"): {"$ref": "components/image/Image", "sections": sections}}

    assert bundle(manifests=files)["manifests"] == {
        IMAGE: {
            "sections": [
                {"id": "overview"},
                {
                    "id": "usage",
                    "examples": [
                        {"demo": "components/image/demos/sizes", "title": "Размеры"},
                        {"sample": count},
                        {"sample": label},
                    ],
                },
            ]
        }
    }
