package io.github.nakulov.uidesign.generator.reading

// Конструкции формата контрактов (docs/project/contracts/format.md), которые знает генератор.
internal object Constructs {

    const val NAME = "name"
    const val TYPE = "type"
    const val REF = "\$ref"
    const val DESCRIPTION = "description"
    const val SAMPLE = "sample"
    const val RELEASE_VERSIONS = "releaseVersions"
    const val PROPERTIES = "properties"
    const val VALUES = "values"
    const val ONE_OF = "oneOf"
    const val VALUE_TYPE = "valueType"
    const val CUSTOM = "custom"
    const val OPEN = "open"
    const val EXTENDS = "extends"
    const val OVERRIDES = "overrides"
    const val MIN = "min"
    const val EXCLUSIVE_MIN = "exclusiveMin"
    const val MAX = "max"
    const val NOT_LESS_THAN = "notLessThan"
    const val REQUIRED = "required"
    const val ITEMS = "items"
    const val UNIQUE_VARIANTS = "uniqueVariants"
    const val DEFAULT = "default"
    const val DEFAULTS_TO = "defaultsTo"
    const val VARIANTS = "variants"
    const val RESULTS = "results"
    const val INLINE = "inline"
    const val VALUE = "value"
    const val STATUS = "status"
    const val VERSION = "version"
    const val ANDROID = "android"
    const val WILL_NOT_BE_RELEASED = "willNotBeReleased"
    const val OBJECT = "object"
    const val BASE = "base"
    const val ENUM = "enum"
    const val ROLE = "role"
    const val ARRAY = "array"
    const val STRING = "string"
    const val BOOLEAN = "boolean"
    const val INTEGER = "integer"
    const val FLOAT = "float"
    const val COLOR = "color"
    const val PAYLOAD = "payload"

    val rootKeys = setOf(
        NAME,
        TYPE,
        DESCRIPTION,
        SAMPLE,
        RELEASE_VERSIONS,
        PROPERTIES,
        VALUES,
        ONE_OF,
        VALUE_TYPE,
        CUSTOM,
        OPEN,
        EXTENDS,
        OVERRIDES,
        MIN,
        EXCLUSIVE_MIN,
        MAX,
    )
    val kinds = setOf(
        OBJECT,
        BASE,
        ENUM,
        ONE_OF,
        ROLE,
    )
    val named = setOf(
        STRING,
        INTEGER,
        FLOAT,
    )
    val primitives = setOf(
        STRING,
        BOOLEAN,
        INTEGER,
        FLOAT,
        COLOR,
        PAYLOAD,
    )
    val propertyKeys = setOf(
        NAME,
        TYPE,
        REF,
        MIN,
        EXCLUSIVE_MIN,
        MAX,
        NOT_LESS_THAN,
        DESCRIPTION,
        REQUIRED,
        ITEMS,
        UNIQUE_VARIANTS,
        DEFAULT,
        DEFAULTS_TO,
        SAMPLE,
        RELEASE_VERSIONS,
    )
    val overrideKeys = setOf(
        NAME,
        VARIANTS,
        RESULTS,
        DEFAULT,
    )
    val itemKeys = setOf(TYPE, REF)
    val valueKeys = setOf(
        NAME,
        DESCRIPTION,
        VALUE,
        RELEASE_VERSIONS,
    )
    val elementKeys = setOf(
        REF,
        TYPE,
        INLINE,
        NAME,
        DESCRIPTION,
        MIN,
        EXCLUSIVE_MIN,
        MAX,
        SAMPLE,
        RELEASE_VERSIONS,
    )
    val referenceKeys = setOf(REF)
    val platforms = setOf(
        "figma",
        ANDROID,
        "ios",
    )
    val versionedKeys = setOf(STATUS, VERSION)
    val statuses = setOf(
        "released",
        "notReleased",
        WILL_NOT_BE_RELEASED,
    )

    // Разделы схемы контракта (указатель JSON) и что генератор в них знает.
    val schema: Map<String, Set<String>> = mapOf(
        "/properties" to rootKeys,
        "/properties/type/anyOf/0/enum" to kinds,
        "/\$defs/namedType/enum" to named,
        "/\$defs/primitiveType/enum" to primitives,
        "/\$defs/property/properties" to propertyKeys,
        "/\$defs/override/properties" to overrideKeys,
        "/\$defs/arrayItems/properties" to itemKeys,
        "/\$defs/enumValue/properties" to valueKeys,
        "/\$defs/oneOfItem/properties" to elementKeys,
        "/\$defs/valueType/anyOf/1/properties" to referenceKeys,
        "/\$defs/releaseVersions/properties" to platforms,
        "/\$defs/versionedStatus/anyOf/1/properties" to versionedKeys,
        "/\$defs/status/enum" to statuses,
    )
}
