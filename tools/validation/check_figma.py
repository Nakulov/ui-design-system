"""Проверки отображения в Figma: файлы figma.json и непредставимые типы (docs/project/figma/figma-json.md)."""

from collections.abc import Iterator
from dataclasses import dataclass
from pathlib import Path

from registry.contracts import FRAMES, ROOT, THEMES, Contract, Registry
from validation.problem import Problem
from validation.repo import Json, Repo, contract_path

# Типы, которые Figma не отображает (docs/project/figma/mapping.md, «Правила отображения»).
UNREPRESENTABLE = {"core/event/Event", "core/event/definitions/EventData"}
# Variant пустоты value (docs/project/figma/mapping.md, «Состояния оформления»).
FILLED = "filled"
RESERVED = {"state", FILLED}  # имена variant Figma, не свойств компонента (там же)
# Области применения по типу величин (docs/project/figma/figma-json.md, «Файл foundation-сущности»).
COLOR_SCOPES = {"ALL_FILLS", "FRAME_FILL", "SHAPE_FILL", "TEXT_FILL", "STROKE_COLOR", "EFFECT_COLOR"}
FLOAT_SCOPES = {
    "CORNER_RADIUS",
    "WIDTH_HEIGHT",
    "GAP",
    "STROKE_FLOAT",
    "EFFECT_FLOAT",
    "OPACITY",
    "FONT_WEIGHT",
    "FONT_SIZE",
    "LINE_HEIGHT",
    "LETTER_SPACING",
    "PARAGRAPH_SPACING",
    "PARAGRAPH_INDENT",
}
SCOPES = {
    "color": COLOR_SCOPES,
    "integer": FLOAT_SCOPES,
    "float": FLOAT_SCOPES,
    "string": {"TEXT_CONTENT", "FONT_FAMILY", "FONT_STYLE"},
    "boolean": set(),
}
# Вид свойства Figma по умолчанию и допустимые переопределения для примитивов (docs/project/figma/mapping.md).
PRIMITIVES: dict[str, tuple[str | None, set[str]]] = {
    "boolean": ("boolean", {"variant", "override", "state"}),
    "string": ("text", set()),
    "integer": (None, {"variant", "override"}),
    "float": (None, {"variant", "override"}),
}
WHERE_FOUNDATION = "(docs/project/figma/figma-json.md, «Файл foundation-сущности»)"
WHERE_COMPONENT = "(docs/project/figma/figma-json.md, «Файл Figma-компонента»)"
WHERE_OVERRIDES = "(docs/project/figma/figma-json.md, «Переопределения свойств»)"
WHERE_FRAMES = "(docs/project/figma/mapping.md, «Контейнер, Pressable и ScrollList»)"

Own = dict[str, tuple[Contract, dict[str, Json]]]  # имя свойства → контракт, где оно объявлено, и само свойство


@dataclass(frozen=True)
class _Component:
    """Компонент с разобранным figma.json."""

    repo: Repo
    contract: Contract
    project: dict[str, Json]
    own: Own

    @property
    def variants(self) -> dict[str, dict[str, str]]:
        return self.project.get("variants", {})


def check_unrepresentable(repo: Repo) -> Iterator[Problem]:
    """Проверяет, что свойства типов, которых в Figma нет, отмечены `figma: willNotBeReleased`.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки свойств.
    """
    for contract in repo.registry:
        for prop in contract.data.get("properties", []):
            target = repo.registry.resolve(contract, prop.get("$ref") or prop.get("items", {}).get("$ref"))
            if target and target.id in UNREPRESENTABLE and not _hidden(prop):
                yield Problem(
                    contract_path(contract),
                    f"свойство «{prop['name']}» не отображается в Figma: нужен figma: willNotBeReleased",
                )


def check_figma_foundation(repo: Repo) -> Iterator[Problem]:
    """Проверяет figma.json foundation-сущностей с примитивным `valueType`.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки наличия файла и областей применения.
    """
    for contract in repo.registry:
        if contract.kind != "public" or contract.layer != "foundation":
            continue
        kind = _value_type(repo, contract)
        path = _file(contract)
        if not isinstance(kind, str):
            if path in repo.files:
                yield Problem(path, f"файл нужен только сущности с примитивным valueType {WHERE_FOUNDATION}")
        elif path not in repo.files:
            yield Problem(contract_path(contract), f"нет {path.name}: scopes переменных {WHERE_FOUNDATION}")
        elif path in repo.figma:
            for message in _foundation_messages(contract, repo.figma[path], kind):
                yield Problem(path, message)


def _value_type(repo: Repo, contract: Contract) -> object:
    """Тип величин foundation-сущности: `valueType` шкалы в контракте или файла значений темы default."""
    scale = repo.registry.scale(contract)
    if scale is not None:
        return repo.registry.value_type(scale)
    values = repo.values.get((THEMES / "default").relative_to(ROOT) / f"{contract.name}.values.json")
    return None if values is None else values["valueType"]


def check_figma_components(repo: Repo) -> Iterator[Problem]:
    """Проверяет figma.json компонентов: наличие, образцы и переопределения свойств.

    Args:
        repo: Содержимое репозитория.

    Yields:
        Ошибки лишнего файла у компонента-фрейма, недостающего файла, образцов и переопределений.
    """
    for contract in repo.registry:
        path = _file(contract)
        if contract.id in FRAMES and path in repo.files:
            yield Problem(path, f"компонент-фрейм без Figma-компонента: {path.name} не нужен {WHERE_FRAMES}")
        if not _needs_figma(contract):
            continue
        if path not in repo.files:
            yield Problem(contract_path(contract), f"нет {path.name}: образец Figma-компонента {WHERE_COMPONENT}")
        if path not in repo.figma:
            continue
        own = {prop["name"]: (contract, prop) for prop in contract.data.get("properties", [])}
        component = _Component(repo, contract, repo.figma[path], own)
        for message in _reserved_messages(component):
            yield Problem(contract_path(contract), message)
        for message in (
            *_field_messages(component),
            *_variant_messages(component),
            *_override_messages(component, contract, own, component.project.get("properties", {}), "properties"),
        ):
            yield Problem(path, message)


def _needs_figma(contract: Contract) -> bool:
    """Публичный компонент, который отображается в Figma и поэтому имеет figma.json."""
    return (
        contract.kind == "public"
        and "extends" in contract.data
        and contract.id not in FRAMES
        and not _hidden(contract.data)
    )


def _reserved_messages(component: _Component) -> Iterator[str]:
    for name in sorted(component.own.keys() & RESERVED):
        yield (
            f"свойство «{name}»: имя зарезервировано для variant Figma "
            "(docs/project/figma/mapping.md, «Состояния оформления»)"
        )


def _file(contract: Contract) -> Path:
    return contract_path(contract).with_name("figma.json")


def _hidden(node: dict[str, Json]) -> bool:
    return node.get("releaseVersions", {}).get("figma") == "willNotBeReleased"


def _foundation_messages(contract: Contract, project: dict[str, Json], kind: str) -> Iterator[str]:
    if project["$ref"] != contract.name:
        yield f"$ref «{project['$ref']}», ожидается «{contract.name}»"
    if "scopes" not in project:
        yield f"нет поля scopes {WHERE_FOUNDATION}"
    for scope in project.get("scopes", []):
        if scope not in SCOPES[kind]:
            yield f"scope «{scope}» недопустим для величин {kind} {WHERE_FOUNDATION}"


def _field_messages(component: _Component) -> Iterator[str]:
    project, name = component.project, component.contract.name
    if project["$ref"] != name:
        yield f"$ref «{project['$ref']}», ожидается «{name}»"
    if ("sample" in project) == ("variants" in project):
        yield f"задаётся ровно одно из полей sample и variants {WHERE_COMPONENT}"
    if "iconSample" in project and name != "Text":
        yield "iconSample — только у Text (docs/project/figma/render.md, «Текст с символами»)"
    for key in ("sample", "iconSample"):
        if key in project:
            yield from _sample_messages(component, project[key], key)


def _sample_messages(component: _Component, reference: str, at: str) -> Iterator[str]:
    """Сэмпл — файл из samples/ этого компонента, его корень — без индикаторов.

    Правило — docs/project/figma/figma-json.md, «Сэмплы».
    """
    folder = _samples_folder(component)
    if Path(reference).parent != folder:
        yield (
            f"{at}: «{reference}» — не сэмпл {component.contract.name}: "
            f"ожидается путь {folder.as_posix()}/<имя>.json (docs/project/figma/figma-json.md, «Сэмплы»)"
        )
    elif Path(reference) not in component.repo.files:
        yield f"{at}: нет сэмпла {reference}"
    elif "indicators" in _model(component, reference):
        yield (
            f"{at}: сэмпл {reference} с индикаторами: они в Figma-компоненты не входят "
            "(docs/project/figma/figma-json.md, «Сэмплы»)"
        )


def _samples_folder(component: _Component) -> Path:
    return contract_path(component.contract).parent / "samples"


def _model(component: _Component, reference: str) -> dict[str, Json]:
    sample = component.repo.json.get(Path(reference))
    model = sample.get(component.contract.name) if isinstance(sample, dict) else None
    return model if isinstance(model, dict) else {}


def _variant_messages(component: _Component) -> Iterator[str]:
    for name, samples in component.variants.items():
        if name != FILLED and name not in component.own:
            yield f"variants: «{name}» — не свойство {component.contract.name}"
            continue
        if name == FILLED and not _has_text_value(component):
            yield f"variants.{FILLED}: только у компонента со свойством value — oneOf с вариантом string"
            continue
        allowed = ["false", "true"] if name == FILLED else _variant_values(component, name)
        for value, sample in samples.items():
            at = f"variants.{name}.{value}"
            if value not in allowed:
                yield f"variants.{name}: «{value}» — не значение свойства ({', '.join(allowed)})"
                continue
            yield from _sample_messages(component, sample, at)
            if Path(sample).parent == _samples_folder(component) and Path(sample) in component.repo.json:
                actual = _filled(component, sample) if name == FILLED else _variant_value(component, name, sample)
                if actual != value:
                    yield f"{at}: у сэмпла {sample} значение «{actual}»"


def _has_text_value(component: _Component) -> bool:
    target = _target(component.repo.registry, component.own, "value")
    return target is not None and any(v.target == "string" for v in component.repo.registry.variants(target))


def _target(registry: Registry, own: Own, name: str) -> Contract | None:
    owner, prop = own.get(name, (None, {}))
    return registry.resolve(owner, prop.get("$ref")) if owner else None


def _variant_values(component: _Component, name: str) -> list[str]:
    target = _target(component.repo.registry, component.own, name)
    names = [variant.name for variant in component.repo.registry.variants(target)] if target else []
    return names if component.own[name][1]["required"] else [*names, "none"]


def _variant_value(component: _Component, name: str, sample: str) -> str:
    value = _model(component, sample).get(name, component.own[name][1].get("default", "none"))
    return next(iter(value), "none") if isinstance(value, dict) else str(value)


def _filled(component: _Component, sample: str) -> str:
    text = _model(component, sample).get("value", component.own["value"][1].get("default"))
    return str(isinstance(text, dict) and any(isinstance(value, str) and value for value in text.values())).lower()


def _override_messages(
    component: _Component, owner: Contract, own: Own, overrides: dict[str, Json], at: str
) -> Iterator[str]:
    """Переопределения свойств, в том числе вложенные у `as: layer`."""
    registry = component.repo.registry
    variants = component.variants if owner is component.contract else {}
    for name, override in overrides.items():
        if name not in own:
            yield f"{at}: «{name}» — не собственное свойство {owner.name}"
            continue
        if name in variants:
            yield f"{at}: «{name}» уже задан в variants {WHERE_OVERRIDES}"
        _, allowed = _mapping(registry, *own[name])
        if override["as"] not in allowed:
            yield (
                f"{at}.{name}: as «{override['as']}» недопустимо, допустимо: {', '.join(sorted(allowed)) or 'нет'} "
                "(docs/project/figma/mapping.md, «Отображение свойств»)"
            )
        elif "properties" in override:
            target = _target(registry, own, name)
            if override["as"] != "layer" or "extends" in target.data:
                yield (
                    f"{at}.{name}: вложенные properties — только у as: layer объекта, не компонента {WHERE_OVERRIDES}"
                )
                continue
            nested = {prop["name"]: (target, prop) for prop in target.data["properties"]}
            yield from _override_messages(component, target, nested, override["properties"], f"{at}.{name}.properties")
    yield from _unmapped_messages(registry, own, overrides.keys() | variants.keys(), at)


def _unmapped_messages(registry: Registry, own: Own, covered: set[str], at: str) -> Iterator[str]:
    """Свойства без отображения по умолчанию, у которых нет ни переопределения, ни variant."""
    for name, (declared, prop) in own.items():
        default, _ = _mapping(registry, declared, prop)
        if default is None and not _hidden(prop) and name not in covered:
            yield (
                f"{at}: свойство «{name}» не отображается в Figma: нужно переопределение или "
                "figma: willNotBeReleased (docs/project/figma/mapping.md, «Правила отображения»)"
            )


def _mapping(registry: Registry, owner: Contract, prop: dict[str, Json]) -> tuple[str | None, set[str]]:
    """Возвращает вид свойства Figma по умолчанию и допустимые переопределения (mapping.md, «Отображение свойств»).

    Именованный тип отображается как его примитив (docs/project/contracts/format.md, «Именованные типы»).
    """
    target = registry.primitive(owner, prop)
    if not isinstance(target, Contract):
        return PRIMITIVES.get(target, (None, set()))
    if "extends" in target.data:
        return "instanceSwap", {"layer"}
    if target.type in ("object", "base"):
        return None, {"override", "layer", "render"}
    variants = registry.variants(target)
    if any(variant.target == "string" for variant in variants):
        return None, {"text"}
    return (None, {"override"}) if any(v.has_data for v in variants) else ("variant", {"mode", "override"})
