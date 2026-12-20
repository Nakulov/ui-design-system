from pathlib import Path

import pytest

from generation import presets
from generation.samples import dumps
from registry.contracts import ROOT, Contract, Registry
from validation.check_presets import check_preset_cycles, check_preset_files, check_presets
from validation.repo import Repo

CARD = Path("figma/presets/Card.json")
OTHER = Path("figma/presets/Other.json")
IMAGE = "components/image/Image"
PRESSABLE = "components/pressable/Pressable"
MODEL = {"Image": {"id": "icon"}}


def component(name: str, *properties: dict) -> Contract:
    entity = name[:1].lower() + name[1:]
    data = {"name": name, "type": "object", "extends": "core/component/Component", "properties": list(properties)}
    return Contract(ROOT / f"contracts/components/{entity}/{name}.json", data)


def optional(name: str, **kind: object) -> dict:
    return {"name": name, "required": False, **kind}


BASE = Contract(
    ROOT / "contracts/core/component/Component.json",
    {"name": "Component", "type": "base", "properties": [optional("id", type="string")]},
)
CHILDREN = optional("children", type="array", items={"$ref": "core/component/Component"})
REGISTRY = Registry(
    [
        BASE,
        component("Image", optional("size", type="integer")),
        component("Pressable", optional("enabled", type="boolean")),
        component("Container", CHILDREN),
    ]
)


def preset(name: str = "Card", model: dict | None = None, **changes: object) -> dict:
    variants = [{"axes": {"size": "m"}, "model": model or MODEL}]
    return {"name": name, "root": IMAGE, "axes": {"size": ["m"]}, "variants": variants} | changes


def container(*children: dict) -> dict:
    return preset(root="components/container/Container", model={"Container": {"children": list(children)}})


def report(card: dict, other: dict | None = None) -> list[str]:
    found = {CARD: card} | ({OTHER: other} if other else {})
    return [problem.message for problem in check_presets(Repo(registry=REGISTRY, presets=found))]


def test_valid_presets() -> None:
    nested = {"preset": {"ref": "figma/presets/Other", "axes": {"size": "m"}, "id": "icon"}}
    swaps = {"icon": ["figma/presets/Other", IMAGE]}

    assert report(container(nested) | {"swaps": swaps, "layout": {"rows": "size"}}, preset("Other")) == []


def test_name_and_root() -> None:
    assert report(preset("Button", root="components/button/Button")) == [
        "name «Button» не совпадает с именем файла",
        "root «components/button/Button»: нет такого компонента",
    ]


def test_layout_axes() -> None:
    axes = {"size": ["m"], "icon": ["none"]}
    variants = [{"axes": {"size": "m", "icon": "none"}, "model": MODEL}]

    assert report(preset(axes=axes, variants=variants, layout={"rows": ["size", "level"], "columns": "size"})) == [
        "layout: нет оси «level»",
        "layout: ось «size» указана больше одного раза",
        (
            "layout: нет места для оси «icon» — в заданном layout все оси "
            "(docs/project/figma/presets.md, «Сборка плагином»)"
        ),
    ]


def test_state_axis_without_pressable() -> None:
    variants = [{"axes": {"state": state}, "model": MODEL} for state in ("pressed", "hover")]

    assert report(preset(axes={"state": ["pressed", "hover"]}, variants=variants)) == [
        (
            "axes.state: ось state — только у пресета с корнем Pressable "
            "(docs/project/figma/presets.md, «Описание пресета»)"
        ),
        "axes.state: «hover» — не состояние контекста control (docs/project/figma/mapping.md, «Состояния оформления»)",
        "axes.state: нет значения default (docs/project/figma/presets.md, «Описание пресета»)",
    ]


def test_state_order_and_enabled() -> None:
    states = ["pressed", "default"]
    variants = [{"axes": {"state": state}, "model": {"Pressable": {"enabled": True}}} for state in states]
    enabled = (
        "model.Pressable.enabled: состояние задаёт ось state, enabled не задаётся "
        "(docs/project/figma/presets.md, «Описание пресета»)"
    )

    assert report(preset(root=PRESSABLE, axes={"state": states}, variants=variants)) == [
        (
            "axes.state: порядок значений — default, pressed, disabled "
            "(docs/project/figma/mapping.md, «Состояния оформления»)"
        ),
        f"variants[0].{enabled}",
        f"variants[1].{enabled}",
    ]


def test_variant_axes() -> None:
    variants = [{"axes": axes, "model": MODEL} for axes in ({"size": "l"}, {"level": "a"}, {"size": "l"})]

    assert report(preset(variants=variants)) == [
        "variants[0].axes.size: «l» нет среди значений оси",
        "variants[1].axes: нет оси «level»",
        "variants[1].axes: не задана ось «size»",
        "variants[2].axes.size: «l» нет среди значений оси",
        "variants[2].axes: сочетание уже есть в другом варианте",
    ]


def test_model_root() -> None:
    assert report(preset(model={"Pressable": {}})) == ["variants[0].model: корень — компонент root «Image»"]


def test_number_in_model() -> None:
    assert report(container({"Image": {"size": 24}})) == [
        (
            "variants[0].model.Container.children[0].Image.size: число — величина вместо имени "
            "(docs/project/figma/presets.md, «Правила пресета»)"
        )
    ]


def test_model_checked_by_contract() -> None:
    assert report(preset(model={"Image": {"color": "red"}})) == [
        "variants[0].model.Image: поле «color» не определено в Image"
    ]


def test_component_without_object_skipped() -> None:
    assert report(preset(model={"Image": "icon"})) == ["variants[0].model.Image: ожидается объект Image"]


def test_model_not_checked_without_base_contracts() -> None:
    assert [problem.message for problem in check_presets(Repo(presets={CARD: preset()}))] == [
        f"root «{IMAGE}»: нет такого компонента"
    ]


@pytest.mark.parametrize("ref", ["figma/presets/Lost", None])
def test_nested_preset_unknown(ref: str | None) -> None:
    at = "variants[0].model.Container.children[0].preset"

    assert report(container({"preset": {"ref": ref, "gap": "s"}})) == [
        f"{at}: поле «gap» не допускается",
        f"{at}.ref «{ref}»: нет такого пресета",
    ]


def test_nested_preset_without_variant() -> None:
    assert report(container({"preset": {"ref": "figma/presets/Other", "axes": {}}}), preset("Other")) == [
        "variants[0].model.Container.children[0].preset.axes: нет такого варианта в figma/presets/Other"
    ]


def test_examples() -> None:
    assert report(preset(examples=[{"size": "m"}, {"size": "m"}, {"size": "l"}])) == [
        "examples[1]: пример уже есть",
        "examples[2]: нет такого варианта пресета (docs/project/figma/presets.md, «Описание пресета»)",
    ]


def test_swap_values() -> None:
    swaps = {"icon": ["figma/presets/Lost", "components/lost/Lost", PRESSABLE, IMAGE], "label": [IMAGE]}

    assert report(preset(swaps=swaps)) == [
        "swaps.icon: «figma/presets/Lost» — нет такого пресета",
        "swaps.icon: «components/lost/Lost» — не компонент с Figma-компонентом",
        f"swaps.icon: «{PRESSABLE}» — не компонент с Figma-компонентом",
        "swaps.label: нет места с таким id ни в одном варианте",
    ]


def test_swap_place_is_allowed_instance() -> None:
    card = container({"Pressable": {"id": "action"}}, {"Image": {"id": "icon"}})

    assert report(card | {"swaps": {"action": [IMAGE], "icon": ["figma/presets/Other"]}}, preset("Other")) == [
        "variants[0].model.Container.children[0].Pressable: место со swap — экземпляр, а не Pressable",
        f"variants[0].model.Container.children[1].Image: {IMAGE} нет в swaps.icon",
    ]


def test_cycle_between_presets() -> None:
    card = container({"preset": {"ref": "figma/presets/Other", "axes": {"size": "m"}}})
    other = preset("Other", swaps={"icon": ["figma/presets/Card"]})

    problems = check_preset_cycles(Repo(registry=REGISTRY, presets={CARD: card, OTHER: other}))

    assert [str(problem) for problem in problems] == [
        "figma/presets: цикл ссылок между пресетами: figma/presets/Card → figma/presets/Other → figma/presets/Card"
    ]


def test_files_in_presets_folder(monkeypatch: pytest.MonkeyPatch) -> None:
    monkeypatch.setattr(presets, "generate", dict)
    files = frozenset({CARD, Path("figma/presets/notes.md"), Path("figma/presets/old/Card.json")})

    assert [str(problem) for problem in check_preset_files(Repo(files=files))] == [
        f"{path}: в figma/presets/ только файлы <Имя>.json, без вложенных каталогов "
        "(docs/project/figma/presets.md, «Описание пресета»)"
        for path in ("figma/presets/notes.md", "figma/presets/old/Card.json")
    ]


def test_generated_presets(monkeypatch: pytest.MonkeyPatch) -> None:
    broken = Path("figma/presets/Broken.json")
    expected = {
        ROOT / path: dumps({"name": path.stem}) for path in (CARD, OTHER, broken, Path("figma/presets/New.json"))
    }
    monkeypatch.setattr(presets, "generate", lambda: expected)
    files = frozenset({CARD, OTHER, broken})

    problems = list(check_preset_files(Repo(files=files, json={CARD: {"name": "Card"}, OTHER: {"name": "Old"}})))

    assert [problem.path for problem in problems] == [OTHER, Path("figma/presets/New.json")]
    assert problems[0].message.startswith(
        "описание не совпадает с генератором: правь tools/generation/presets.py и запусти python3 tools/presets.py "
    )
    assert problems[1].message == "нет описания с генератором: запусти python3 tools/presets.py"
