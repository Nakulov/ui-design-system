import json
from pathlib import Path

import pytest

from generation.samples import dumps
from registry.contracts import ROOT
from validation.load import load, structure_problems

CHECKLIST = Path("figma/releaseChecklist.json")
SIZE = Path("contracts/foundation/size/Size.json")
SPACING = Path("contracts/foundation/spacing/Spacing.json")
ITEM = {"number": 1, "kind": "auto", "text": "Собрано", "appliesTo": ["core"]}
ENUM = {"name": "Size", "type": "enum", "description": "Размер", "values": [{"name": "m", "description": "Средний"}]}
CONTRACT_ID = "^[a-z][A-Za-z0-9]*/[a-z][A-Za-z0-9]*/[A-Z][A-Za-z0-9]*$"


def write(root: Path, path: Path, text: str) -> None:
    (root / path).parent.mkdir(parents=True, exist_ok=True)
    (root / path).write_text(text, encoding="utf-8")


def report(root: Path) -> list[str]:
    return [str(problem) for problem in load(root)[1]]


def test_valid_files_loaded(root: Path) -> None:
    write(root, CHECKLIST, dumps({"items": [ITEM]}))
    write(root, SIZE, dumps(ENUM))

    repo, problems = load(root)

    assert problems == []
    assert repo.checklist == {"items": [ITEM]}
    assert [contract.id for contract in repo.registry] == ["foundation/size/Size"]


def test_broken_json_reported_and_left_out(root: Path) -> None:
    write(root, CHECKLIST, "{")

    repo, problems = load(root)

    assert [str(problem) for problem in problems] == [
        (
            "figma/releaseChecklist.json: некорректный JSON: "
            "Expecting property name enclosed in double quotes: line 1 column 2 (char 1)"
        )
    ]
    assert CHECKLIST in repo.files
    assert CHECKLIST not in repo.json
    assert repo.checklist is None


def test_not_utf8_reported(root: Path) -> None:
    (root / "figma").mkdir()
    (root / CHECKLIST).write_bytes(b'"\xff"')

    assert report(root)[0].startswith("figma/releaseChecklist.json: некорректный JSON: 'utf-8' codec")


def test_text_not_utf8_reported(root: Path) -> None:
    (root / "themes").mkdir()
    (root / "themes/plus.svg").write_bytes(b"\xff")

    repo, problems = load(root)

    assert str(problems[0]).startswith("themes/plus.svg: файл не в UTF-8: 'utf-8' codec")
    assert repo.svg == {}


def test_field_not_allowed_here() -> None:
    schema = {"not": {"required": ["default"]}}

    assert [str(problem) for problem in structure_problems(SIZE, {"default": 1}, schema)] == [
        f"{SIZE}: корень: поле «default» здесь не допускается"
    ]


@pytest.mark.parametrize("schema", ["contract.schema.json", "values.schema.json"])
@pytest.mark.parametrize(
    "ref",
    [
        "components/text/Text",
        "components/text/definitions/TextColor",
        "components/text/definitions/rich/TextRichColor",
    ],
)
def test_ref_pattern_allows_file_path(schema: str, ref: str) -> None:
    defs = json.loads((ROOT / "schemas" / schema).read_text(encoding="utf-8"))["$defs"]

    assert list(structure_problems(SIZE, ref, {"$ref": "#/$defs/ref", "$defs": defs})) == []


@pytest.mark.parametrize("schema", ["contract.schema.json", "values.schema.json"])
@pytest.mark.parametrize(
    "ref",
    [
        "TextColor",
        "Size",
        "components/Text",
        "/components/text/Text",
        "components/text/Text.json",
        "../text/Text",
        "components/text/Definitions/TextColor",
    ],
)
def test_ref_pattern_rejects_malformed(schema: str, ref: str) -> None:
    defs = json.loads((ROOT / "schemas" / schema).read_text(encoding="utf-8"))["$defs"]
    pattern = defs["ref"]["pattern"]

    assert [str(problem) for problem in structure_problems(SIZE, ref, {"$ref": "#/$defs/ref", "$defs": defs})] == [
        f"{SIZE}: корень: {ref!r} does not match {pattern!r}"
    ]


def test_layout_names_first_different_line(root: Path) -> None:
    write(root, CHECKLIST, json.dumps({"items": [ITEM]}, ensure_ascii=False, indent=4) + "\n")

    assert report(root) == [
        (
            "figma/releaseChecklist.json:2: раскладка не по JSON-FMT-1 — "
            'json.dumps(data, ensure_ascii=False, indent=2) + "\\n"'
        )
    ]


def test_layout_extra_line_at_the_end(root: Path) -> None:
    write(root, Path("spec-versions.json"), "{}\n\n")

    assert report(root)[0].startswith("spec-versions.json:2: раскладка")


def test_structure_error_leaves_file_out(root: Path) -> None:
    write(root, CHECKLIST, dumps({"items": [ITEM | {"number": 0}]}))

    repo, problems = load(root)

    assert [str(problem) for problem in problems] == [
        "figma/releaseChecklist.json: items/0/number: 0 is less than the minimum of 1"
    ]
    assert repo.checklist is None


def test_structure_error_at_root(root: Path) -> None:
    write(root, CHECKLIST, dumps({}))

    assert report(root) == ["figma/releaseChecklist.json: корень: 'items' is a required property"]


def test_figma_override_as_string(root: Path) -> None:
    path = Path("contracts/components/image/figma.json")
    write(root, path, dumps({"$ref": "components/image/Image", "sample": "icon", "properties": {"content": "text"}}))

    repo, problems = load(root)

    assert [str(problem) for problem in problems] == [f"{path}: properties/content: 'text' is not of type 'object'"]
    assert repo.figma == {}


def test_documentation_files_checked_by_schema(root: Path) -> None:
    docs, demo = (Path(f"contracts/core/layout/{name}.json") for name in ("docs", "demos/sizing"))
    write(root, docs, dumps({"$ref": "core/layout/Layout", "sections": []}))
    write(root, demo, dumps({"holes": {"text": {"kind": "text", "sample": 1}}, "model": {}}))

    repo, problems = load(root)

    assert [str(problem) for problem in problems] == [
        f"{demo}: holes/text/sample: 1 is not of type 'string'",
        f"{docs}: sections: [] should be non-empty",
    ]
    assert repo.elements == repo.manifests == {}


@pytest.mark.parametrize(
    ("path", "data"),
    [
        ("contracts/components/image/figma.json", {"$ref": "Image"}),
        ("contracts/components/image/figma.json", {"$ref": "components/image/definitions/ImageSource"}),
        (
            "contracts/core/layout/docs.json",
            {
                "$ref": "Layout",
                "sections": [{"id": "platformSupport", "type": "platformSupport", "title": "Platform Support"}],
            },
        ),
        (
            "contracts/core/layout/docs.json",
            {
                "$ref": "core/layout/definitions/LayoutSize",
                "sections": [{"id": "platformSupport", "type": "platformSupport", "title": "Platform Support"}],
            },
        ),
    ],
)
def test_manifest_ref_not_contract_id_rejected(root: Path, path: str, data: dict) -> None:
    write(root, Path(path), dumps(data))

    _, problems = load(root)

    assert [str(problem) for problem in problems] == [f"{path}: $ref: {data['$ref']!r} does not match {CONTRACT_ID!r}"]


def test_missing_schema_reported(root: Path) -> None:
    (root / "schemas/releaseChecklist.schema.json").unlink()

    assert report(root) == [
        "schemas/releaseChecklist.schema.json: нет схемы или она не разобралась: файлы по ней не проверены"
    ]


def test_skipped_folders_not_read(root: Path) -> None:
    write(root, Path("figma-plugin/package.json"), "{")
    write(root, Path(".idea/a.json"), "{")
    write(root, Path("kotlin/generator/src/test/fixtures/input/contracts/core/sample/Sample.json"), "{")
    write(root, Path("kotlin/models/build/generated/a.json"), "{")

    repo, problems = load(root)

    assert problems == []
    assert {path.parts[0] for path in repo.files} == {"schemas"}


@pytest.mark.parametrize(
    ("bounds", "message"),
    [
        ({"type": "string", "min": 1}, "/type: 'string' is not one of ['integer', 'float']"),
        ({"type": "integer", "min": 1, "exclusiveMin": 0}, ": поле «min» здесь не допускается"),
        ({"type": "integer", "min": 1, "max": 2}, None),
    ],
)
def test_number_bounds_checked_by_schema(root: Path, bounds: dict, message: str | None) -> None:
    prop = {"name": "value", "required": True, "description": "Число", **bounds}
    data = {"type": "object", "description": "Размер"}
    write(root, SIZE, dumps({"name": "Size", **data, "properties": [prop]}))
    element = {"name": "value", **bounds}
    write(root, SPACING, dumps({"name": "Spacing", **data, "type": "oneOf", "oneOf": [element]}))

    expected = [f"{SIZE}: properties/0{message}", f"{SPACING}: oneOf/0{message}"] if message else []

    assert report(root) == expected


@pytest.mark.parametrize(
    ("data", "messages"),
    [
        ({"type": "string", "sample": "checkout.payButton"}, []),
        ({"type": "integer", "min": 0, "max": 100}, []),
        ({"type": "boolean"}, ["type: 'boolean' is not one of ['object', 'base', 'enum', 'oneOf', 'role']"]),
        ({"type": "string", "min": 1}, ["type: 'string' is not one of ['integer', 'float']"]),
        ({"type": "float", "min": 0, "exclusiveMin": 0}, ["корень: поле «min» здесь не допускается"]),
        ({"type": "string", "values": [ENUM["values"][0]]}, ["корень: поле «values» здесь не допускается"]),
        (
            {"type": "string", "properties": [{"name": "a", "type": "string", "required": True, "description": "a"}]},
            ["корень: поле «properties» здесь не допускается"],
        ),
        (
            {"type": "string", "oneOf": [{"name": "a", "type": "string"}]},
            ["корень: поле «oneOf» здесь не допускается"],
        ),
        (
            {
                "type": "integer",
                "extends": "core/component/Component",
                "overrides": [{"name": "layout", "default": {}}],
            },
            ["корень: поле «extends» здесь не допускается", "корень: поле «overrides» здесь не допускается"],
        ),
        ({"type": "enum", "values": ENUM["values"], "max": 1}, ["type: 'enum' is not one of ['integer', 'float']"]),
    ],
)
def test_named_type_checked_by_schema(root: Path, data: dict, messages: list[str]) -> None:
    write(root, SIZE, dumps({"name": "Size", "description": "Размер", **data}))

    assert report(root) == [f"{SIZE}: {message}" for message in messages]


SCALE_VALUE = {"name": "m", "description": "Средний", "value": 12}
PRIMITIVE_NAMES = "['string', 'boolean', 'integer', 'float', 'color', 'payload']"


@pytest.mark.parametrize(
    ("data", "messages"),
    [
        ({"valueType": "integer", "values": [SCALE_VALUE]}, []),
        ({"valueType": {"$ref": "foundation/size/definitions/SizeStyle"}, "values": [SCALE_VALUE | {"value": {}}]}, []),
        ({"valueType": "integer"}, ["values/0: 'value' is a required property"]),
        ({"values": [SCALE_VALUE]}, ["values/0: поле «value» здесь не допускается"]),
        (
            {"valueType": "integer", "values": [SCALE_VALUE | {"value": None}]},
            ["values/0/value: None should not be valid under {'type': 'null'}"],
        ),
        ({"valueType": "bogus", "values": [SCALE_VALUE]}, [f"valueType: 'bogus' is not one of {PRIMITIVE_NAMES}"]),
        (
            {
                "valueType": {"$ref": "foundation/size/definitions/SizeStyle", "extra": 1},
                "values": [SCALE_VALUE | {"value": {}}],
            },
            [
                (
                    "valueType: {'$ref': 'foundation/size/definitions/SizeStyle', 'extra': 1} "
                    f"is not one of {PRIMITIVE_NAMES}"
                )
            ],
        ),
    ],
)
def test_value_type_checked_by_schema(root: Path, data: dict, messages: list[str]) -> None:
    write(root, SIZE, dumps(ENUM | data))

    assert report(root) == [f"{SIZE}: {message}" for message in messages]


def test_value_type_only_for_enum(root: Path) -> None:
    data = {"name": "Size", "type": "oneOf", "description": "Размер", "valueType": "integer"}
    write(root, SIZE, dumps(data | {"oneOf": [{"name": "a", "type": "integer"}]}))

    assert report(root) == [f"{SIZE}: корень: поле «valueType» здесь не допускается"]


def test_open_only_for_one_of(root: Path) -> None:
    write(root, SIZE, dumps(ENUM | {"open": True}))

    assert report(root) == [f"{SIZE}: type: 'oneOf' was expected"]


EXTENDS = {"extends": "core/component/Component"}


@pytest.mark.parametrize(
    ("override", "extends", "messages"),
    [
        ({"name": "gap", "default": 1}, EXTENDS, []),
        ({"name": "gap", "variants": ["a"]}, EXTENDS, []),
        ({"name": "gap", "default": 1}, {}, ["корень: 'extends' is a dependency of 'overrides'"]),
        ({"name": "gap", "variants": []}, EXTENDS, []),
        (
            {"name": "gap", "variants": ["a", "a"]},
            EXTENDS,
            ["overrides/0/variants: ['a', 'a'] has non-unique elements"],
        ),
        (
            {"name": "gap", "default": None},
            EXTENDS,
            ["overrides/0/default: None should not be valid under {'type': 'null'}"],
        ),
        ({"name": "gap"}, EXTENDS, ["overrides/0: 'variants' is a required property"]),
        (
            {"name": "gap", "default": 1, "min": 0},
            EXTENDS,
            ["overrides/0: Additional properties are not allowed ('min' was unexpected)"],
        ),
        (
            {"name": "Gap_x", "default": 1},
            EXTENDS,
            ["overrides/0/name: 'Gap_x' does not match '^[a-z][A-Za-z0-9]*$'"],
        ),
        ({"name": "gap", "variants": ["a"], "results": {"a": {"type": "string"}}}, EXTENDS, []),
        (
            {"name": "gap", "default": 1, "results": {"a": {"type": "string"}}},
            EXTENDS,
            ["overrides/0: 'variants' is a dependency of 'results'"],
        ),
        (
            {"name": "gap", "variants": ["a"], "results": {}},
            EXTENDS,
            ["overrides/0/results: {} should be non-empty"],
        ),
    ],
)
def test_overrides_checked_by_schema(root: Path, override: dict, extends: dict, messages: list[str]) -> None:
    data = {"name": "Size", "description": "Размер", "type": "object", "overrides": [override]}
    write(root, SIZE, dumps(data | extends))

    assert report(root) == [f"{SIZE}: {message}" for message in messages]


@pytest.mark.parametrize(
    ("prop", "element", "expected"),
    [
        ({"max": 2}, {}, [f"{SIZE}: properties/0: 'type' is a required property"] * 2),
        ({"type": "integer", "notLessThan": "low"}, {}, []),
        (
            {"type": "integer", "notLessThan": "low_value"},
            {},
            [f"{SIZE}: properties/0/notLessThan: 'low_value' does not match '^[a-z][A-Za-z0-9]*$'"],
        ),
        (
            {"type": "integer"},
            {"notLessThan": "low"},
            [f"{SPACING}: oneOf/0: Additional properties are not allowed ('notLessThan' was unexpected)"],
        ),
    ],
)
def test_not_less_than_checked_by_schema(root: Path, prop: dict, element: dict, expected: list[str]) -> None:
    data = {"type": "object", "description": "Размер"}
    properties = [{"name": "value", "required": True, "description": "Число", **prop}]
    write(root, SIZE, dumps({"name": "Size", **data, "properties": properties}))
    variant = {"name": "value", "type": "integer", **element}
    write(root, SPACING, dumps({"name": "Spacing", **data, "type": "oneOf", "oneOf": [variant]}))

    assert report(root) == expected


ROLE = {"name": "Size", "type": "role", "description": "Размер"}
ROLE_PROPERTY = {"name": "m", "type": "integer", "required": True, "description": "Средний"}


@pytest.mark.parametrize(
    ("data", "messages"),
    [
        ({"valueType": "integer"}, []),
        ({"valueType": {"$ref": "foundation/size/definitions/SizeStyle"}, "custom": True, "sample": "m"}, []),
        ({}, ["корень: 'valueType' is a required property"]),
        (
            {"valueType": "integer", "values": [{"name": "m", "description": "Средний"}]},
            ["корень: поле «values» здесь не допускается"],
        ),
        (
            {"valueType": "integer", "oneOf": [{"name": "a", "type": "integer"}]},
            ["корень: поле «oneOf» здесь не допускается"],
        ),
        ({"valueType": "integer", "properties": [ROLE_PROPERTY]}, ["корень: поле «properties» здесь не допускается"]),
        ({"valueType": "integer", "custom": False}, ["custom: True was expected"]),
        (
            {"valueType": "integer", "extends": "core/component/Component"},
            ["корень: поле «extends» здесь не допускается"],
        ),
        (
            {"valueType": "integer", "overrides": [{"name": "gap", "default": 1}]},
            ["корень: 'extends' is a dependency of 'overrides'", "корень: поле «overrides» здесь не допускается"],
        ),
    ],
)
def test_role_checked_by_schema(root: Path, data: dict, messages: list[str]) -> None:
    write(root, SIZE, dumps(ROLE | data))

    assert report(root) == [f"{SIZE}: {message}" for message in messages]


def test_custom_only_for_role(root: Path) -> None:
    write(root, SIZE, dumps(ENUM | {"custom": True}))

    assert report(root) == [f"{SIZE}: корень: поле «custom» здесь не допускается"]


def test_role_names_from_default_theme(root: Path) -> None:
    sizes = {"$ref": "foundation/size/Size", "valueType": "integer", "modes": [{"name": "default", "values": {"m": 1}}]}
    write(root, Path("themes/default/Size.values.json"), dumps(sizes))

    assert load(root)[0].registry.roles == {"foundation/size/Size": ["m"]}
