"""Сопоставление JSON-схем в Android Studio и других IDE JetBrains (.idea/jsonSchemas.xml).

Маски IntelliJ не умеют исключать файлы, поэтому контракты перечисляются поимённо, а файлы значений — маской,
описания пресетов — каталогом, чеклист — файлом, файлы Figma и документации — по имени.
"""

from xml.sax.saxutils import quoteattr

from registry.contracts import ROOT

PATH = ROOT / ".idea" / "jsonSchemas.xml"


def item(path, kind):  # noqa: ANN001, ANN201, D103
    pattern = '                    <option name="pattern" value="true" />\n' if kind == "Pattern" else ""
    return (
        f"                  <Item>\n"
        f"{pattern}"
        f'                    <option name="path" value={quoteattr(path)} />\n'
        f'                    <option name="mappingKind" value="{kind}" />\n'
        f"                  </Item>\n"
    )


def entry(name, schema, items):  # noqa: ANN001, ANN201, D103
    return (
        f'        <entry key="{name}">\n'
        f"          <value>\n"
        f"            <SchemaInfo>\n"
        f'              <option name="name" value="{name}" />\n'
        f'              <option name="relativePathToSchema" value="{schema}" />\n'
        f'              <option name="patterns">\n'
        f"                <list>\n"
        f"{''.join(items)}"
        f"                </list>\n"
        f"              </option>\n"
        f"            </SchemaInfo>\n"
        f"          </value>\n"
        f"        </entry>\n"
    )


def json_schemas(registry):  # noqa: ANN001, ANN201
    """Текст .idea/jsonSchemas.xml: контракты — по файлу, файлы значений — по маске, пресеты — по каталогу."""
    contracts = sorted(c.path.relative_to(ROOT).as_posix() for c in registry)
    return (
        '<?xml version="1.0" encoding="UTF-8"?>\n'
        '<project version="4">\n'
        '  <component name="JsonSchemaMappingsProjectConfiguration">\n'
        "    <state>\n"
        "      <map>\n"
        + entry("Контракт", "schemas/contract.schema.json", [item(p, "File") for p in contracts])
        + entry("Файл значений", "schemas/values.schema.json", [item("*.values.json", "Pattern")])
        + entry("Описание пресета", "schemas/preset.schema.json", [item("figma/presets", "Directory")])
        + entry(
            "Чеклист готовности", "schemas/releaseChecklist.schema.json", [item("figma/releaseChecklist.json", "File")]
        )
        + entry("Отображение в Figma", "schemas/figma.schema.json", [item("figma.json", "Pattern")])
        + entry(
            "Шаблон-модель документации",
            "schemas/element.schema.json",
            [
                item("figma/documentation/elements", "Directory"),
                item("preview.json", "Pattern"),
                item("contracts/*/demos/*.json", "Pattern"),
            ],
        )
        + entry("Манифест документации", "schemas/docs.schema.json", [item("docs.json", "Pattern")])
        + "      </map>\n"
        "    </state>\n"
        "  </component>\n"
        "</project>\n"
    )
