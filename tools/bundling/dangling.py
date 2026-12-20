"""Ссылки набора на отсутствующие сущности (docs/project/architecture/bundle.md, «Сборка»)."""

from collections.abc import Collection, Iterator

from validation.repo import Json


def dangling(bundle: dict[str, Json]) -> Iterator[str]:
    """Находит ссылки, которые никуда не ведут.

    Args:
        bundle: Набор из `collect`.

    Yields:
        По сообщению на ссылку.
    """
    contracts = bundle["contracts"]
    for key, contract in contracts.items():
        yield from _missing_refs(contract, key, contracts)
    for key in bundle["figma"]:
        if key not in contracts:
            yield f"figma: {key} — нет контракта"
    for key, manifest in bundle["manifests"].items():
        yield from _missing_examples(key, manifest, bundle)
    for key, data in bundle["values"].items():
        if key not in contracts:
            yield f"values: {key} — нет контракта"
        yield from _missing_refs(data["valueType"], key, contracts)
        yield from _missing_aliases(key, data, bundle["values"])


def _missing_refs(node: Json, at: str, contracts: Collection[str]) -> Iterator[str]:
    if isinstance(node, list):
        for item in node:
            yield from _missing_refs(item, at, contracts)
    elif isinstance(node, dict):
        for key, item in node.items():
            if key in ("$ref", "extends") and isinstance(item, str) and item not in contracts:
                yield f"{at}: {key} «{item}» не найден"
            else:
                yield from _missing_refs(item, at, contracts)


def _missing_examples(key: str, manifest: dict[str, Json], bundle: dict[str, Json]) -> Iterator[str]:
    for example in (example for section in manifest["sections"] for example in section.get("examples", [])):
        if "demo" in example and example["demo"] not in bundle["documentation"]:
            yield f"manifests: {key} — демонстрация «{example['demo']}» не найдена"
        if "sample" in example and example["sample"] not in bundle["samples"]:
            yield f"manifests: {key} — образец «{example['sample']}» не найден"


def _missing_aliases(key: str, data: dict[str, Json], values: dict[str, Json]) -> Iterator[str]:
    for mode in data["modes"]:
        for name, item in mode["values"].items():
            if not isinstance(item, dict) or "alias" not in item:
                continue
            target, variant = item["alias"].split("#", 1)
            if all(variant not in m["values"] for m in values.get(target, {}).get("modes", [])):
                yield f"{key}, режим «{mode['name']}», «{name}»: алиас «{item['alias']}» не найден"
