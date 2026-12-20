"""Проверки описаний пресетов (docs/project/figma/presets.md)."""

import json
from collections.abc import Iterator
from dataclasses import dataclass, field

from generation import presets as preset_generator
from generation.samples import dumps, generate
from registry.contracts import COMPONENT, CONTAINER, FRAMES, PRESETS, PRESSABLE, ROOT, Contract, Registry
from validation.problem import Problem
from validation.repeats import cycles, duplicates
from validation.repo import Json, Repo
from validation.stale import stale

PRESETS_DIR = PRESETS.relative_to(ROOT)
PRESET_PREFIX = f"{PRESETS_DIR.as_posix()}/"
# Контекст control (docs/project/figma/mapping.md, «Состояния оформления»).
CONTROL_STATES = ["default", "pressed", "disabled"]
# Узел вложенного пресета (docs/project/figma/presets.md, «Описание пресета»).
NESTED_FIELDS = {"ref", "axes", "id", "layout"}


@dataclass(frozen=True)
class _Catalog:
    """На что могут ссылаться пресеты: компоненты и другие пресеты по идентификатору."""

    registry: Registry
    presets: dict[str, dict[str, Json]]
    components: dict[str, Contract]

    def component(self, ident: str) -> Contract | None:
        return next((c for c in self.components.values() if c.id == ident), None)


@dataclass(frozen=True)
class _Node:
    """Узел модели варианта: компонент или вложенный пресет; ref — None, если пресета нет."""

    name: str
    ref: str | None
    at: str


@dataclass
class _Places:
    """Места пресета: id узла → узлы с этим id во всех вариантах."""

    nodes: dict[str, list[_Node]] = field(default_factory=dict)

    def add(self, ident: Json, node: _Node) -> None:
        if isinstance(ident, str):
            self.nodes.setdefault(ident, []).append(node)


def check_preset_files(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что в каталоге пресетов только описания и они совпадают с выводом генератора.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки расположения и устаревшие описания.
    """
    for path in sorted(path for path in repo.files if path.is_relative_to(PRESETS_DIR)):
        if path.parent != PRESETS_DIR or path.suffix != ".json":
            yield Problem(
                path,
                "в figma/presets/ только файлы <Имя>.json, без вложенных каталогов "
                "(docs/project/figma/presets.md, «Описание пресета»)",
            )
    for file, expected in preset_generator.generate().items():
        path = file.relative_to(ROOT)
        if path not in repo.files:
            yield Problem(path, "нет описания с генератором: запусти python3 tools/presets.py")
        elif path in repo.json and repo.json[path] != json.loads(expected):
            yield stale(
                path,
                dumps(repo.json[path]),
                expected,
                "описание не совпадает с генератором: правь tools/generation/presets.py "
                "и запусти python3 tools/presets.py (docs/project/figma/presets.md, «Описание пресета»)",
            )


def check_presets(repo: Repo) -> Iterator[Problem]:
    """Проверяет описания пресетов: имя, корень, оси, варианты, примеры и места со swap.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки описаний.
    """
    catalog = _catalog(repo)
    for path, preset in repo.presets.items():
        places = _Places()
        if preset["name"] != path.stem:
            yield Problem(path, f"name «{preset['name']}» не совпадает с именем файла")
        if catalog.component(preset["root"]) is None:
            yield Problem(path, f"root «{preset['root']}»: нет такого компонента")
        for message in (
            *_layout_messages(preset),
            *_state_messages(preset),
            *_variant_messages(catalog, preset, places),
            *_example_messages(preset),
            *_swap_messages(catalog, preset, places),
        ):
            yield Problem(path, message)


def check_preset_cycles(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что пресеты не ссылаются друг на друга по кругу.

    Args:
        repo: Содержимое репозитория.

    Yields:
        По ошибке на цикл.
    """
    catalog = _catalog(repo)
    graph = {ident: _references(catalog, preset) for ident, preset in catalog.presets.items()}
    for cycle in cycles(graph):
        yield Problem(PRESETS_DIR, f"цикл ссылок между пресетами: {' → '.join(cycle)}")


def _catalog(repo: Repo) -> _Catalog:
    presets = {path.with_suffix("").as_posix(): preset for path, preset in repo.presets.items()}
    return _Catalog(repo.registry, presets, repo.registry.components())


def _references(catalog: _Catalog, preset: dict[str, Json]) -> set[str]:
    nested = {
        data.get("ref")
        for variant in preset["variants"]
        for name, data, _ in _model_nodes(variant["model"], catalog.components.keys(), "")
        if name == "preset" and isinstance(data, dict) and isinstance(data.get("ref"), str)
    }
    swaps = {ref for allowed in preset.get("swaps", {}).values() for ref in allowed if ref.startswith(PRESET_PREFIX)}
    return (nested & catalog.presets.keys()) | swaps


def _layout_messages(preset: dict[str, Json]) -> Iterator[str]:
    layout, axes = preset.get("layout"), preset["axes"]
    if layout is None:
        return
    used = [axis for value in layout.values() for axis in ([value] if isinstance(value, str) else value)]
    for axis in sorted(set(used) - set(axes)):
        yield f"layout: нет оси «{axis}»"
    for axis in duplicates(used):
        yield f"layout: ось «{axis}» указана больше одного раза"
    for axis in axes:
        if axis not in used:
            yield (
                f"layout: нет места для оси «{axis}» — в заданном layout все оси "
                "(docs/project/figma/presets.md, «Сборка плагином»)"
            )


def _state_messages(preset: dict[str, Json]) -> Iterator[str]:
    state = preset["axes"].get("state")
    if state is None:
        return
    if preset["root"] != PRESSABLE:
        yield (
            "axes.state: ось state — только у пресета с корнем Pressable "
            "(docs/project/figma/presets.md, «Описание пресета»)"
        )
    for value in state:
        if value not in CONTROL_STATES:
            yield (
                f"axes.state: «{value}» — не состояние контекста control "
                "(docs/project/figma/mapping.md, «Состояния оформления»)"
            )
    if "default" not in state:
        yield "axes.state: нет значения default (docs/project/figma/presets.md, «Описание пресета»)"
    known = [value for value in state if value in CONTROL_STATES]
    if known != sorted(known, key=CONTROL_STATES.index):
        yield (
            f"axes.state: порядок значений — {', '.join(CONTROL_STATES)} "
            "(docs/project/figma/mapping.md, «Состояния оформления»)"
        )


def _variant_messages(catalog: _Catalog, preset: dict[str, Json], places: _Places) -> Iterator[str]:
    seen = set()
    for i, variant in enumerate(preset["variants"]):
        at = f"variants[{i}]"
        yield from _axes_messages(preset["axes"], variant["axes"], f"{at}.axes")
        combination = tuple(variant["axes"].get(axis) for axis in preset["axes"])
        if combination in seen:
            yield f"{at}.axes: сочетание уже есть в другом варианте"
        seen.add(combination)
        yield from _root_messages(catalog, preset, variant["model"], f"{at}.model")
        yield from _node_messages(catalog, variant["model"], f"{at}.model", places)
        yield from _model_messages(catalog, variant["model"], f"{at}.model")


def _axes_messages(axes: dict[str, list[str]], values: dict[str, str], at: str) -> Iterator[str]:
    for axis in sorted(values.keys() - axes.keys()):
        yield f"{at}: нет оси «{axis}»"
    for axis in axes:
        if axis not in values:
            yield f"{at}: не задана ось «{axis}»"
    for axis, value in values.items():
        if axis in axes and value not in axes[axis]:
            yield f"{at}.{axis}: «{value}» нет среди значений оси"


def _root_messages(catalog: _Catalog, preset: dict[str, Json], model: dict[str, Json], at: str) -> Iterator[str]:
    root = catalog.component(preset["root"])
    if root is not None and list(model) != [root.name]:
        yield f"{at}: корень — компонент root «{root.name}»"
    pressable = model.get("Pressable")
    if "state" in preset["axes"] and isinstance(pressable, dict) and "enabled" in pressable:
        yield (
            f"{at}.Pressable.enabled: состояние задаёт ось state, enabled не задаётся "
            "(docs/project/figma/presets.md, «Описание пресета»)"
        )


def _node_messages(catalog: _Catalog, model: dict[str, Json], at: str, places: _Places) -> Iterator[str]:
    for number_at in _numbers(model, at):
        yield f"{number_at}: число — величина вместо имени (docs/project/figma/presets.md, «Правила пресета»)"
    for name, data, node_at in _model_nodes(model, catalog.components.keys(), at):
        if not isinstance(data, dict):
            continue
        if name == "preset":
            yield from _nested_messages(catalog, data, node_at)
            ref = data.get("ref")
            known = isinstance(ref, str) and ref in catalog.presets
            places.add(data.get("id"), _Node(name, ref if known else None, node_at))
        else:
            places.add(data.get("id"), _Node(name, catalog.components[name].id, node_at))


def _nested_messages(catalog: _Catalog, data: dict[str, Json], at: str) -> Iterator[str]:
    for extra in sorted(data.keys() - NESTED_FIELDS):
        yield f"{at}: поле «{extra}» не допускается"
    ref = data.get("ref")
    if not isinstance(ref, str) or ref not in catalog.presets:
        yield f"{at}.ref «{ref}»: нет такого пресета"
    elif all(variant["axes"] != data.get("axes") for variant in catalog.presets[ref]["variants"]):
        yield f"{at}.axes: нет такого варианта в {ref}"


def _model_messages(catalog: _Catalog, model: dict[str, Json], at: str) -> Iterator[str]:
    by_id = catalog.registry.by_id
    if COMPONENT in by_id and CONTAINER in by_id:  # без них модель не проверить: о них сообщает загрузка
        yield from catalog.registry.model_errors(_stand_in(catalog, model), by_id[COMPONENT], at)


def _example_messages(preset: dict[str, Json]) -> Iterator[str]:
    examples = preset.get("examples", [])
    for i, example in enumerate(examples):
        if example in examples[:i]:
            yield f"examples[{i}]: пример уже есть"
        elif all(variant["axes"] != example for variant in preset["variants"]):
            yield f"examples[{i}]: нет такого варианта пресета (docs/project/figma/presets.md, «Описание пресета»)"


def _swap_messages(catalog: _Catalog, preset: dict[str, Json], places: _Places) -> Iterator[str]:
    for place, allowed in preset.get("swaps", {}).items():
        for ref in allowed:
            if ref.startswith(PRESET_PREFIX):
                if ref not in catalog.presets:
                    yield f"swaps.{place}: «{ref}» — нет такого пресета"
            elif catalog.component(ref) is None or ref in FRAMES:
                yield f"swaps.{place}: «{ref}» — не компонент с Figma-компонентом"
        if place not in places.nodes:
            yield f"swaps.{place}: нет места с таким id ни в одном варианте"
        for node in places.nodes.get(place, []):
            if node.ref in FRAMES:
                yield f"{node.at}: место со swap — экземпляр, а не {node.name}"
            elif node.ref is not None and node.ref not in allowed:
                yield f"{node.at}: {node.ref} нет в swaps.{place}"


def _model_nodes(node: Json, components: set[str], at: str) -> Iterator[tuple[str, Json, str]]:
    """Обходит узлы модели: имя компонента или «preset», данные, путь; внутрь вложенного пресета не спускается."""
    if isinstance(node, list):
        for i, item in enumerate(node):
            yield from _model_nodes(item, components, f"{at}[{i}]")
    elif isinstance(node, dict):
        if len(node) == 1:
            name, data = next(iter(node.items()))
            if name in components or name == "preset":
                yield name, data, f"{at}.{name}"
            if name == "preset":
                return
        for key, value in node.items():
            yield from _model_nodes(value, components, f"{at}.{key}")


def _numbers(node: Json, at: str) -> Iterator[str]:
    """Находит числа в модели: величина пишется именем, а не числом."""
    if isinstance(node, (int, float)) and not isinstance(node, bool):
        yield at
    elif isinstance(node, list):
        for i, item in enumerate(node):
            yield from _numbers(item, f"{at}[{i}]")
    elif isinstance(node, dict):
        for key, value in node.items():
            yield from _numbers(value, f"{at}.{key}")


def _stand_in(catalog: _Catalog, node: Json) -> Json:
    """Заменяет вложенные пресеты min-образцом их корня с id и layout узла: сам пресет проверяется в его файле."""
    if isinstance(node, list):
        return [_stand_in(catalog, item) for item in node]
    if not isinstance(node, dict):
        return node
    if list(node) != ["preset"] or not isinstance(node["preset"], dict):
        return {key: _stand_in(catalog, value) for key, value in node.items()}
    data = node["preset"]
    ref = data.get("ref")
    target = catalog.presets.get(ref) if isinstance(ref, str) else None
    root = catalog.component(target["root"]) if target else None
    if root is None:
        return generate(catalog.registry, catalog.registry.by_id[CONTAINER], "min")
    body = generate(catalog.registry, root, "min")[root.name]
    own = {key: data[key] for key in ("id", "layout") if key in data}
    return {root.name: {key: value for key, value in body.items() if key != "id"} | own}
