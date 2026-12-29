"""Набор данных плагина из прочитанного репозитория (docs/project/architecture/bundle.md)."""

import re
from pathlib import Path

from registry.contracts import (
    COLOR_ROLE,
    DEFAULT_THEME,
    DEMOS,
    DOCS,
    FRAMES,
    ICON,
    ROOT,
    SCREENS,
    Contract,
    Registry,
    element_id,
    ref_id,
)
from validation.repo import Json, Repo

SPEC_VERSIONS = Path("spec-versions.json")
SCREENS_DIR = SCREENS.relative_to(ROOT)
SECTION = re.compile(r"^## (.+)$", re.MULTILINE)
DEFAULT_MODE = "default"  # режим величин закрытой шкалы из контракта (bundle.md, «Значения»)


def collect(repo: Repo, source: dict[str, Json]) -> dict[str, Json]:
    """Собирает набор.

    Args:
        repo: Содержимое проверенного репозитория.
        source: Состояние репозитория для поля `source`.

    Returns:
        Набор; ссылки в нём — идентификаторы контрактов.
    """
    values = _values(repo)
    return {
        "specVersions": repo.json[SPEC_VERSIONS],
        "source": source,
        "theme": DEFAULT_THEME.name,
        "contracts": {c.id: _rewrite_refs(c.data, c.path) for c in sorted(repo.registry, key=lambda c: c.id)},
        "values": values,
        "figma": _figma(repo),
        "frames": sorted(FRAMES),
        "samples": _samples(repo),
        "screens": {path.stem: data for path, data in sorted(repo.json.items()) if path.parent == SCREENS_DIR},
        "presets": {path.with_suffix("").as_posix(): data for path, data in sorted(repo.presets.items())},
        "icons": _icons(repo, values),
        "texts": _texts(repo),
        "documentation": {element_id(ROOT / path): data for path, data in sorted(repo.elements.items())},
        "manifests": _manifests(repo),
        "checklist": repo.checklist,
    }


def _rewrite_refs(node: Json, file: Path) -> Json:
    """Копирует узел: $ref и extends — идентификаторы целевых контрактов (bundle.md, «Контракты»)."""
    if isinstance(node, list):
        return [_rewrite_refs(item, file) for item in node]
    if not isinstance(node, dict):
        return node
    result = {}
    for key, item in node.items():
        is_ref = key in ("$ref", "extends") and isinstance(item, str)
        result[key] = ref_id(file, item) if is_ref else _rewrite_refs(item, file)
    return result


def _values(repo: Repo) -> dict[str, Json]:
    result = {}
    for path, data in sorted(repo.values.items()):
        if path.parent != DEFAULT_THEME:
            continue
        file = ROOT / path
        result[ref_id(file, data["$ref"])] = {
            "valueType": _rewrite_refs(data["valueType"], file),
            "modes": [
                {"name": mode["name"], "values": {name: _value(item, file) for name, item in mode["values"].items()}}
                for mode in data["modes"]
            ],
        }
    for contract in repo.registry:
        scale = repo.registry.scale(contract)
        if contract.kind == "public" and scale is not None:
            result[contract.id] = _scale_values(repo.registry, scale)
    return result


def _scale_values(registry: Registry, scale: Contract) -> Json:
    """Величины закрытой шкалы из контракта — как файл значений (bundle.md, «Значения»).

    Режимы — `default`, а если в величине есть цвет `ColorRole` — режимы его пары `custom`.
    """
    colors = registry.color_fields(registry.value_type(scale))
    modes = _color_modes(registry) if colors else [DEFAULT_MODE]
    return {
        "valueType": _rewrite_refs(scale.data["valueType"], scale.path),
        "modes": [
            {
                "name": mode,
                "values": {item["name"]: _in_mode(item["value"], colors, mode) for item in scale.data["values"]},
            }
            for mode in modes
        ],
    }


def _color_modes(registry: Registry) -> list[str]:
    """Режимы цвета — свойства варианта `custom` у `ColorRole`."""
    custom = next(variant.target for variant in registry.variants(registry.by_id[COLOR_ROLE]) if variant.has_data)
    return [prop["name"] for prop in registry.properties(custom)]


def _in_mode(value: Json, colors: set[str], mode: str) -> Json:
    """Величина в режиме: пара `custom` заменена цветом режима; роль в величине шкалы запрещает валидатор."""
    if not colors:
        return value
    return {key: item["custom"][mode] if key in colors else item for key, item in value.items()}


def _value(node: Json, file: Path) -> Json:
    """Величина: алиас — ссылкой, пути ресурсов — от корня репозитория (bundle.md, «Значения»)."""
    if not isinstance(node, dict):
        return node
    if "$ref" in node and "value" in node:
        return {"alias": f"{ref_id(file, node['$ref'])}#{node['value']}"}
    folder = file.parent.relative_to(ROOT)
    return {key: (folder / item).as_posix() if key == "source" else item for key, item in node.items()}


def _figma(repo: Repo) -> dict[str, Json]:
    result = {}
    for path, data in sorted(repo.figma.items()):
        file = ROOT / path
        owner = repo.registry.by_id[ref_id(file, data["$ref"])]
        content = _sample_refs({key: item for key, item in data.items() if key != "$ref"}, owner)
        result[owner.id] = _rewrite_refs(content, file)
    return result


def _sample_refs(content: dict[str, Json], owner: Contract) -> dict[str, Json]:
    """Ссылки figma.json на сэмплы — пути от корня, ключи samples (bundle.md, «Отображение в Figma»).

    Нужна, пока ссылки в figma.json — имена файлов, а не пути.
    """
    result = {
        key: _sample_path(owner, item) if key in ("sample", "iconSample") else item for key, item in content.items()
    }
    if "variants" in result:
        result["variants"] = {
            name: {value: _sample_path(owner, sample) for value, sample in values.items()}
            for name, values in result["variants"].items()
        }
    return result


def _sample_path(owner: Contract, name: str) -> str:
    """Путь сэмпла от корня по имени файла без .json.

    Нужна, пока ссылки в docs.json и figma.json — имена файлов, а не пути.
    """
    return (owner.entity.relative_to(ROOT) / "samples" / f"{name}.json").as_posix()


def _samples(repo: Repo) -> dict[str, Json]:
    result = {}
    for path, data in sorted(repo.json.items()):
        owner = repo.registry.by_entity.get(ROOT / path.parent.parent)
        if path.parent.name == "samples" and owner is not None:
            result[path.as_posix()] = {"owner": owner.id, "model": data}
    return result


def _icons(repo: Repo, values: dict[str, Json]) -> dict[str, Json]:
    first_mode = values[ICON]["modes"][0]["values"]
    return {
        f"{ICON}#{name}": {"svg": repo.svg[Path(item["source"])], "mirrored": item["mirrored"]}
        for name, item in first_mode.items()
    }


def _texts(repo: Repo) -> dict[str, Json]:
    result = {}
    for path, text in sorted(repo.readmes.items()):
        owner = repo.registry.by_entity.get(ROOT / path.parent.parent)
        if path.parent.name == DOCS and owner is not None:
            result[owner.id] = _sections(text)
    return result


def _sections(text: str) -> dict[str, str]:
    """Разделы второго уровня: заголовок → текст в исходном Markdown без заголовка (bundle.md, «Тексты»)."""
    parts = [part.strip() for part in SECTION.split(text)[1:]]  # заголовок, текст, заголовок, текст…
    return dict(zip(parts[::2], parts[1::2], strict=True))


def _manifests(repo: Repo) -> dict[str, Json]:
    result = {}
    for path, data in sorted(repo.manifests.items()):
        owner = repo.registry.by_id[ref_id(ROOT / path, data["$ref"])]
        result[owner.id] = {"sections": [_section(repo.registry, owner, section) for section in data["sections"]]}
    return result


def _section(registry: Registry, owner: Contract, section: dict[str, Json]) -> dict[str, Json]:
    if "examples" not in section:
        return section
    return {**section, "examples": [_example(registry, owner, example) for example in section["examples"]]}


def _example(registry: Registry, owner: Contract, example: dict[str, Json]) -> dict[str, Json]:
    """Пример: demo — идентификатор демонстрации, sample — ключ образца (bundle.md, «Манифесты документации»)."""
    if "demo" in example:
        return {**example, "demo": element_id(owner.entity / DEMOS / f"{example['demo']}.json")}
    contract, _, name = example["sample"].rpartition("#")
    if contract:
        owner = next(c for c in registry if c.kind == "public" and c.layer == "components" and c.name == contract)
    return {**example, "sample": _sample_path(owner, name)}
