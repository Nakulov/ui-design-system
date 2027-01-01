package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Problem
import kotlinx.serialization.json.JsonArrayBuilder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

const val SPACING_ENTITY = "foundation/spacing"
const val SPACING_TYPE = "Spacing"
const val SPACING_SCALE_TYPE = "SpacingScale"
const val SPACING_CUSTOM_TYPE = "SpacingCustom"
const val ZERO_ENTRY = "zero"
const val XS2_ENTRY = "xs2"
const val COMPONENT_ENTITY = "core/component"
const val COMPONENT_TYPE = "Component"
const val COMPONENT_REF = "$COMPONENT_ENTITY/$COMPONENT_TYPE"
const val APPEARANCE_ENTITY = "core/appearance"
const val APPEARANCE_TYPE = "Appearance"
const val APPEARANCE_REF = "$APPEARANCE_ENTITY/$APPEARANCE_TYPE"
const val APPEARANCE_PLAIN_TYPE = "AppearancePlain"
const val APPEARANCE_PROP = "appearance"
const val PLAIN = "plain"
const val FILL_VARIANT = "fill"
const val CLIP_PROP = "clip"
const val PRESSABLE_ENTITY = "components/pressable"
const val PRESSABLE_TYPE = "Pressable"
const val PRESSABLE_STATES_TYPE = "PressableStates"
const val STATES_PROP = "states"
const val PRESSED_PROP = "pressed"
const val BROKEN_FILE = "contracts/core/a/A.json"
const val UNRELEASED_REF = "core/b/B"
const val FIRST_PROP = "x"
const val SECOND_PROP = "y"
const val THIRD_PROP = "z"
const val SKIPPED_REF = "core/d/D"
const val RELEASED = "released"
const val NOT_RELEASED = "notReleased"
const val RELEASE_VERSION = "1.5"
const val IOS = "ios"
const val FIGMA = "figma"
const val OFFSET_TYPE = "Offset"
const val OFFSET = "offset"
const val NO_VALUE_MESSAGE = "contracts/core/g/G.json, values[0]: у значения нет value"
const val KEPT = "kept"
const val DROPPED = "dropped"
const val TONE_ENTITY = "core/tone"
const val TONE_TYPE = "Tone"
const val TONES_PROP = "tones"
const val ALPHA_TYPE = "Alpha"
const val NAMED_TYPE = "Named"
const val TITLE_PROP = "title"
const val PALETTE_TYPE = "Palette"
const val SIZE_TYPE = "Size"
const val SIZE = "size"
const val BORDER_TYPE = "Border"
const val BORDER = "border"
const val WEIGHT = "weight"
const val LEFT_TYPE = "Left"
const val RIGHT_TYPE = "Right"
const val GESTURE_ENTITY = "core/gesture"
const val GESTURE_TYPE = "Gesture"
const val GESTURE_REF = "$GESTURE_ENTITY/$GESTURE_TYPE"
const val GESTURE_DATA_TYPE = "GestureData"
const val GESTURES_PROP = "gestures"
const val TAP = "tap"
const val HOLD = "hold"
const val TILE_ENTITY = "components/tile"
const val TILE_TYPE = "Tile"
const val DOT_ENTITY = "components/dot"
const val DOT_TYPE = "Dot"
const val TILE_OFFSET_TYPE = "TileOffset"
const val CARD_ENTITY = "components/card"
const val CARD_TYPE = "Card"
const val INTERACTION_TYPE = "Interaction"
const val COMPONENT_DESCRIPTION = "Базовая модель"
const val TITLE_DESCRIPTION = "Заголовок"
const val CARD_DESCRIPTION = "Карточка"
const val CARD_BEHAVIOR = "Нажатие открывает карточку."
const val WIDTH_DESCRIPTION = "Ширина карточки"
const val ZERO_DESCRIPTION = "Без отступа"
const val PLAIN_DESCRIPTION = "Оформление без состояний"
const val VARIANT_DESCRIPTION = "Назначение варианта"
const val NO_DESCRIPTION_MESSAGE = "contracts/core/h/H.json, oneOf[0].description: нет строки"
const val SPACING_SCALE_REF = "$SPACING_ENTITY/$SPACING_SCALE_TYPE"
const val SPACING_CUSTOM_REF = "$SPACING_ENTITY/$SPACING_CUSTOM_TYPE"
const val APPEARANCE_PLAIN_REF = "$APPEARANCE_ENTITY/$APPEARANCE_PLAIN_TYPE"
const val PRESSABLE_STATES_REF = "$PRESSABLE_ENTITY/$PRESSABLE_STATES_TYPE"
const val OFFSET_REF = "$TONE_ENTITY/$OFFSET_TYPE"
const val TONE_REF = "$TONE_ENTITY/$TONE_TYPE"
const val ALPHA_REF = "$TONE_ENTITY/$ALPHA_TYPE"
const val NAMED_REF = "$TONE_ENTITY/$NAMED_TYPE"
const val SIZE_REF = "$TONE_ENTITY/$SIZE_TYPE"
const val BORDER_REF = "$TONE_ENTITY/$BORDER_TYPE"
const val GESTURE_DATA_REF = "$GESTURE_ENTITY/$GESTURE_DATA_TYPE"
const val TILE_OFFSET_REF = "$TILE_ENTITY/$TILE_OFFSET_TYPE"

internal fun makeSpacingSources(): List<ContractSource> {
    return listOf(
        makeSource(id = "$SPACING_ENTITY/$SPACING_TYPE", isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.ONE_OF)
            putJsonArray(key = Constructs.ONE_OF) {
                add(makeReleasedScaleElement())
                add(makeElement(ref = SPACING_CUSTOM_REF, name = Constructs.CUSTOM))
            }
        },
        makeSource(id = SPACING_SCALE_REF) {
            put(key = Constructs.TYPE, value = Constructs.ENUM)
            put(key = Constructs.VALUE_TYPE, value = Constructs.INTEGER)
            putJsonArray(key = Constructs.VALUES) {
                add(makeZeroValue())
                add(
                    buildJsonObject {
                        put(key = Constructs.NAME, value = XS2_ENTRY)
                        put(key = Constructs.VALUE, value = 2)
                    },
                )
            }
        },
        makeSource(id = SPACING_CUSTOM_REF) {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(
                    makeProp(name = Constructs.VALUE) {
                        put(key = Constructs.TYPE, value = Constructs.INTEGER)
                        put(key = Constructs.MIN, value = 0)
                    },
                )
            }
        },
    )
}

private fun makeReleasedScaleElement(): JsonObject {
    return buildJsonObject {
        put(key = Constructs.REF, value = SPACING_SCALE_REF)
        put(key = Constructs.INLINE, value = true)
        putJsonObject(key = Constructs.RELEASE_VERSIONS) {
            put(key = Constructs.ANDROID, value = RELEASED)
            put(key = IOS, value = NOT_RELEASED)
        }
    }
}

// Платформы значения и `inline`-элемента совпадают частично: `android` — у обоих, `figma` и `ios` — у одного.
private fun makeZeroValue(): JsonObject {
    return buildJsonObject {
        put(key = Constructs.NAME, value = ZERO_ENTRY)
        put(key = Constructs.DESCRIPTION, value = ZERO_DESCRIPTION)
        put(key = Constructs.VALUE, value = 0)
        putJsonObject(key = Constructs.RELEASE_VERSIONS) {
            put(key = Constructs.ANDROID, value = NOT_RELEASED)
            put(key = FIGMA, value = RELEASED)
        }
    }
}

internal fun makeSpacingDeclarations(): List<Declaration> {
    val value = Field(
        name = Constructs.VALUE,
        type = TypeUse.Primitive(kind = Constructs.INTEGER),
        isRequired = true,
        bounds = Bounds(min = 0.0),
        isOverride = true,
    )
    return listOf(
        Declaration.UnionType(
            name = Name(directory = SPACING_ENTITY, simple = SPACING_TYPE),
            variants = listOf(
                Variant.Empty(
                    name = ZERO_ENTRY,
                    value = makeIntegerLiteral(number = 0),
                    documentation = makeZeroDocumentation(),
                ),
                Variant.Empty(
                    name = XS2_ENTRY,
                    value = makeIntegerLiteral(number = 2),
                    documentation = makeXs2Documentation(),
                ),
                Variant.Data(name = Constructs.CUSTOM, fields = listOf(value)),
            ),
            shared = TypeUse.Primitive(kind = Constructs.INTEGER),
        ),
    )
}

private fun makeZeroDocumentation(): Documentation {
    return Documentation(
        description = ZERO_DESCRIPTION,
        releases = listOf(
            Release(platform = Constructs.ANDROID, status = NOT_RELEASED),
            Release(platform = FIGMA, status = RELEASED),
            Release(platform = IOS, status = NOT_RELEASED),
        ),
    )
}

private fun makeXs2Documentation(): Documentation {
    return Documentation(
        releases = listOf(
            Release(platform = Constructs.ANDROID, status = RELEASED),
            Release(platform = IOS, status = NOT_RELEASED),
        ),
    )
}

internal fun makeComponentSources(): List<ContractSource> {
    return listOf(
        makeSource(id = COMPONENT_REF, isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.BASE)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(makeProp(name = APPEARANCE_PROP) { put(key = Constructs.REF, value = APPEARANCE_REF) })
            }
        },
        makeAppearanceSource(),
        makeSource(id = APPEARANCE_PLAIN_REF) {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
            put(key = Constructs.DESCRIPTION, value = PLAIN_DESCRIPTION)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(
                    makeProp(name = CLIP_PROP) {
                        put(key = Constructs.TYPE, value = Constructs.BOOLEAN)
                        put(key = Constructs.DEFAULT, value = false)
                    },
                )
            }
        },
        makePressableSource(),
        makeStatesSource(),
    )
}

internal fun makeComponentDeclarations(): List<Declaration> {
    return listOf(
        makePressableDeclaration(),
        makeStatesDeclaration(),
        makeAppearanceDeclaration(),
        Declaration.BaseType(
            name = makeComponentName(),
            fields = listOf(
                Field(
                    name = APPEARANCE_PROP,
                    type = TypeUse.Declared(name = makeAppearanceName()),
                    isRequired = true,
                ),
            ),
        ),
    )
}

private fun makeAppearanceSource(): ContractSource {
    return makeSource(id = APPEARANCE_REF, isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.ONE_OF)
        putJsonArray(key = Constructs.ONE_OF) {
            add(makeReleasedPlainElement())
            add(
                buildJsonObject {
                    put(key = Constructs.NAME, value = FILL_VARIANT)
                    put(key = Constructs.TYPE, value = Constructs.COLOR)
                    put(key = Constructs.DESCRIPTION, value = VARIANT_DESCRIPTION)
                },
            )
        }
    }
}

// Вариант со своим объектом: описание — у объекта, версии — у элемента.
private fun makeReleasedPlainElement(): JsonObject {
    return buildJsonObject {
        put(key = Constructs.REF, value = APPEARANCE_PLAIN_REF)
        put(key = Constructs.NAME, value = PLAIN)
        put(key = Constructs.RELEASE_VERSIONS, element = makeAndroidStatus(RELEASED))
    }
}

private fun makePressableSource(): ContractSource {
    return makeSource(id = "$PRESSABLE_ENTITY/$PRESSABLE_TYPE", isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.OBJECT)
        put(key = Constructs.EXTENDS, value = COMPONENT_REF)
        putJsonArray(key = Constructs.OVERRIDES) {
            add(
                buildJsonObject {
                    put(key = Constructs.NAME, value = APPEARANCE_PROP)
                    putJsonArray(key = Constructs.VARIANTS) { add(PLAIN) }
                    putJsonObject(key = Constructs.DEFAULT) { putJsonObject(key = PLAIN) {} }
                },
            )
        }
        putJsonArray(key = Constructs.PROPERTIES) {
            add(makeProp(name = STATES_PROP) { put(key = Constructs.REF, value = PRESSABLE_STATES_REF) })
        }
    }
}

private fun makeStatesSource(): ContractSource {
    return makeSource(id = PRESSABLE_STATES_REF) {
        put(key = Constructs.TYPE, value = Constructs.OBJECT)
        putJsonArray(key = Constructs.PROPERTIES) {
            add(makeProp(name = Constructs.DEFAULT) { put(key = Constructs.REF, value = COMPONENT_REF) })
            add(
                makeProp(name = PRESSED_PROP) {
                    put(key = Constructs.REF, value = COMPONENT_REF)
                    put(key = Constructs.DEFAULTS_TO, value = Constructs.DEFAULT)
                },
            )
        }
    }
}

private fun makeComponentName(): Name {
    return Name(directory = COMPONENT_ENTITY, simple = COMPONENT_TYPE)
}

private fun makeAppearanceName(): Name {
    return Name(directory = APPEARANCE_ENTITY, simple = APPEARANCE_TYPE)
}

private fun makeStatesName(): Name {
    return Name(directory = PRESSABLE_ENTITY, simple = PRESSABLE_STATES_TYPE)
}

private fun makePressableDeclaration(): Declaration {
    val plain = TypeUse.Declared(name = makeAppearanceName(), variant = PLAIN)
    return Declaration.ObjectType(
        name = Name(directory = PRESSABLE_ENTITY, simple = PRESSABLE_TYPE),
        fields = listOf(
            Field(
                name = APPEARANCE_PROP,
                type = plain,
                isRequired = true,
                isOverride = true,
                isNarrowed = true,
                default = Value.Construct(type = plain, arguments = emptyList()),
            ),
            Field(
                name = STATES_PROP,
                type = TypeUse.Declared(name = makeStatesName(), bound = makeComponentName()),
                isRequired = true,
            ),
        ),
        parent = makeComponentName(),
    )
}

private fun makeStatesDeclaration(): Declaration {
    return Declaration.ObjectType(
        name = makeStatesName(),
        fields = listOf(
            Field(
                name = Constructs.DEFAULT,
                type = TypeUse.Parameter,
                isRequired = true,
            ),
            Field(
                name = PRESSED_PROP,
                type = TypeUse.Parameter,
                isRequired = true,
                defaultsTo = Constructs.DEFAULT,
            ),
        ),
        bound = makeComponentName(),
    )
}

private fun makeAppearanceDeclaration(): Declaration {
    val clip = Field(
        name = CLIP_PROP,
        type = TypeUse.Primitive(kind = Constructs.BOOLEAN),
        isRequired = true,
        default = Value.Literal(kind = Constructs.BOOLEAN, json = JsonPrimitive(value = false)),
    )
    val fill = Field(
        name = Constructs.VALUE,
        type = TypeUse.Primitive(kind = Constructs.COLOR),
        isRequired = true,
    )
    return Declaration.UnionType(
        name = makeAppearanceName(),
        variants = listOf(
            Variant.Data(
                name = PLAIN,
                fields = listOf(clip),
                documentation = makeReleasedDocumentation(status = RELEASED).copy(description = PLAIN_DESCRIPTION),
            ),
            makeDescribedVariant(name = FILL_VARIANT, field = fill).copy(isValue = true),
        ),
    )
}

internal fun makeBrokenSources(): List<ContractSource> {
    return listOf(
        makeSource(id = "core/a/A", isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(makeProp(name = FIRST_PROP) { put(key = Constructs.REF, value = "Missing") })
                add(makeProp(name = SECOND_PROP) { put(key = Constructs.REF, value = UNRELEASED_REF) })
            }
        },
        makeSource(id = UNRELEASED_REF) {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
            putJsonObject(key = Constructs.RELEASE_VERSIONS) {
                put(key = Constructs.ANDROID, value = Constructs.WILL_NOT_BE_RELEASED)
            }
        },
    )
}

internal fun makeBrokenProblems(): List<Problem> {
    return listOf(
        Problem(
            file = BROKEN_FILE,
            place = "properties[0]",
            message = "контракт «Missing» не найден",
        ),
        Problem(
            file = BROKEN_FILE,
            place = "properties[1]",
            message = "«$UNRELEASED_REF» не выпускается на Android (willNotBeReleased)",
        ),
    )
}

internal fun makeSkippedSources(): List<ContractSource> {
    return listOf(
        makeSkippedPropsSource(),
        makeSource(id = SKIPPED_REF, isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
            put(key = Constructs.RELEASE_VERSIONS, element = makeAndroidStatus(Constructs.WILL_NOT_BE_RELEASED))
        },
        makeSource(id = "core/e/E", isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.ENUM)
            putJsonArray(key = Constructs.VALUES) {
                add(
                    buildJsonObject {
                        put(key = Constructs.NAME, value = KEPT)
                        put(key = Constructs.RELEASE_VERSIONS, element = makeAndroidVersioned(NOT_RELEASED))
                    },
                )
                add(makeSkippedNamed(name = DROPPED))
            }
        },
        makeSource(id = "core/f/F", isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.ONE_OF)
            putJsonArray(key = Constructs.ONE_OF) {
                add(makeReleasedIntegerElement(name = KEPT))
                add(makeSkippedNamed(name = DROPPED))
            }
        },
    )
}

// `released` и `notReleased` строкой и объектом остаются; пропущенное свойство ссылается на пропущенный контракт.
private fun makeSkippedPropsSource(): ContractSource {
    return makeSource(id = "core/c/C", isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.OBJECT)
        putJsonObject(key = Constructs.RELEASE_VERSIONS) {
            put(key = Constructs.ANDROID, value = RELEASED)
            put(key = IOS, value = NOT_RELEASED)
            put(key = FIGMA, value = Constructs.WILL_NOT_BE_RELEASED)
        }
        putJsonArray(key = Constructs.PROPERTIES) {
            add(
                makeProp(name = FIRST_PROP) {
                    put(key = Constructs.TYPE, value = Constructs.INTEGER)
                    put(key = Constructs.RELEASE_VERSIONS, element = makeAndroidVersioned(RELEASED))
                },
            )
            add(
                makeProp(name = SECOND_PROP) {
                    put(key = Constructs.REF, value = SKIPPED_REF)
                    put(
                        key = Constructs.RELEASE_VERSIONS,
                        element = makeAndroidVersioned(Constructs.WILL_NOT_BE_RELEASED),
                    )
                },
            )
            add(
                makeProp(name = THIRD_PROP) {
                    put(key = Constructs.TYPE, value = Constructs.INTEGER)
                    put(key = Constructs.RELEASE_VERSIONS, element = makeAndroidStatus(NOT_RELEASED))
                },
            )
        }
    }
}

internal fun makeSkippedDeclarations(): List<Declaration> {
    val integer = Field(
        name = Constructs.VALUE,
        type = TypeUse.Primitive(kind = Constructs.INTEGER),
        isRequired = true,
    )
    return listOf(
        Declaration.ObjectType(
            name = Name(directory = "core/c", simple = "C"),
            fields = listOf(
                integer.copy(
                    name = FIRST_PROP,
                    documentation = makeReleasedDocumentation(status = RELEASED, version = RELEASE_VERSION),
                ),
                integer.copy(name = THIRD_PROP, documentation = makeReleasedDocumentation(status = NOT_RELEASED)),
            ),
            documentation = makePlatformsDocumentation(),
        ),
        Declaration.EnumType(
            name = Name(directory = "core/e", simple = "E"),
            entries = listOf(
                Variant.Empty(
                    name = KEPT,
                    documentation = makeReleasedDocumentation(status = NOT_RELEASED, version = RELEASE_VERSION),
                ),
            ),
        ),
        Declaration.UnionType(
            name = Name(directory = "core/f", simple = "F"),
            variants = listOf(makeReleasedVariant(integer)),
        ),
    )
}

private fun makePlatformsDocumentation(): Documentation {
    return Documentation(
        releases = listOf(
            Release(platform = Constructs.ANDROID, status = RELEASED),
            Release(platform = IOS, status = NOT_RELEASED),
            Release(platform = FIGMA, status = Constructs.WILL_NOT_BE_RELEASED),
        ),
    )
}

private fun makeReleasedVariant(field: Field): Variant.Data {
    return Variant.Data(
        name = KEPT,
        fields = listOf(field),
        isValue = true,
        documentation = makeReleasedDocumentation(status = RELEASED).copy(description = VARIANT_DESCRIPTION),
    )
}

private fun makeReleasedDocumentation(status: String, version: String? = null): Documentation {
    val release = Release(
        platform = Constructs.ANDROID,
        status = status,
        version = version,
    )
    return Documentation(releases = listOf(release))
}

private fun makeReleasedIntegerElement(name: String): JsonObject {
    return buildJsonObject {
        put(key = Constructs.NAME, value = name)
        put(key = Constructs.TYPE, value = Constructs.INTEGER)
        put(key = Constructs.DESCRIPTION, value = VARIANT_DESCRIPTION)
        put(key = Constructs.RELEASE_VERSIONS, element = makeAndroidStatus(RELEASED))
    }
}

private fun makeDescribedElement(ref: String, name: String): JsonObject {
    return buildJsonObject {
        put(key = Constructs.REF, value = ref)
        put(key = Constructs.NAME, value = name)
        put(key = Constructs.DESCRIPTION, value = VARIANT_DESCRIPTION)
    }
}

private fun makeDescribedVariant(name: String, field: Field): Variant.Data {
    return Variant.Data(
        name = name,
        fields = listOf(field),
        documentation = Documentation(description = VARIANT_DESCRIPTION),
    )
}

private fun makeDescribedEntry(name: String): Variant.Empty {
    return Variant.Empty(name = name, documentation = Documentation(description = VARIANT_DESCRIPTION))
}

private fun makeAndroidStatus(status: String): JsonObject {
    return buildJsonObject { put(key = Constructs.ANDROID, value = status) }
}

private fun makeAndroidVersioned(status: String): JsonObject {
    return buildJsonObject {
        putJsonObject(key = Constructs.ANDROID) {
            put(key = Constructs.STATUS, value = status)
            put(key = Constructs.VERSION, value = RELEASE_VERSION)
        }
    }
}

// Элемент `oneOf` или значение `enum` с `willNotBeReleased` у Android: в описании его нет.
private fun makeSkippedNamed(name: String): JsonObject {
    return buildJsonObject {
        put(key = Constructs.NAME, value = name)
        put(key = Constructs.RELEASE_VERSIONS, element = makeAndroidStatus(Constructs.WILL_NOT_BE_RELEASED))
    }
}

internal fun makeValuelessSources(): List<ContractSource> {
    return listOf(
        makeSource(id = "core/g/G", isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.ENUM)
            put(key = Constructs.VALUE_TYPE, value = Constructs.INTEGER)
            putJsonArray(key = Constructs.VALUES) {
                add(buildJsonObject { put(key = Constructs.NAME, value = KEPT) })
            }
        },
    )
}

internal fun makeUndescribedSources(): List<ContractSource> {
    return listOf(
        makeSource(id = "core/h/H", isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.ONE_OF)
            putJsonArray(key = Constructs.ONE_OF) {
                add(
                    buildJsonObject {
                        put(key = Constructs.NAME, value = KEPT)
                        put(key = Constructs.TYPE, value = Constructs.INTEGER)
                    },
                )
            }
        },
    )
}

internal fun makeToneSources(): List<ContractSource> {
    return listOf(
        makeToneRoleSource(),
        makeAlphaSource(),
        makeNamedBaseSource(),
        makePaletteSource(),
        makeWeightSource(id = SIZE_REF, name = WIDTH),
        makeWeightSource(id = BORDER_REF, name = WEIGHT),
        makeWeightSource(id = OFFSET_REF, name = WEIGHT),
        makeSideSource(id = "$TONE_ENTITY/$LEFT_TYPE") {
            add(makeDescribedElement(ref = SIZE_REF, name = SIZE))
            add(
                buildJsonObject {
                    put(key = Constructs.REF, value = ALPHA_REF)
                    put(key = Constructs.DESCRIPTION, value = VARIANT_DESCRIPTION)
                },
            )
            add(makeElement(ref = BORDER_REF, name = BORDER))
            add(makeDescribedElement(ref = OFFSET_REF, name = OFFSET))
        },
        makeSideSource(id = "$TONE_ENTITY/$RIGHT_TYPE") {
            add(makeDescribedElement(ref = SIZE_REF, name = SIZE))
            add(makeDescribedElement(ref = OFFSET_REF, name = OFFSET))
        },
    )
}

internal fun makeToneDeclarations(): List<Declaration> {
    return listOf(
        Declaration.NamedType(
            name = makeToneName(simple = ALPHA_TYPE),
            kind = Constructs.FLOAT,
            bounds = Bounds(min = 0.0, max = 1.0),
        ),
        makeLeftDeclaration(),
        Declaration.BaseType(
            name = makeToneName(simple = NAMED_TYPE),
            fields = listOf(makeTitleField()),
        ),
        makePaletteDeclaration(),
        Declaration.UnionType(
            name = makeToneName(simple = RIGHT_TYPE),
            variants = listOf(
                makeDescribedVariant(name = SIZE, field = makeWeightField(name = WIDTH)),
                makeDescribedVariant(name = OFFSET, field = makeWeightField(name = WEIGHT)),
            ),
        ),
        Declaration.ObjectType(
            name = makeToneName(simple = SIZE_TYPE),
            fields = listOf(makeWeightField(name = WIDTH)),
        ),
        Declaration.RoleType(
            name = makeToneName(simple = TONE_TYPE),
            valueType = TypeUse.Primitive(kind = Constructs.COLOR),
            isCustom = true,
        ),
    )
}

private fun makeToneRoleSource(): ContractSource {
    return makeSource(id = TONE_REF, isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.ROLE)
        put(key = Constructs.VALUE_TYPE, value = Constructs.COLOR)
        put(key = Constructs.CUSTOM, value = true)
    }
}

private fun makeAlphaSource(): ContractSource {
    return makeSource(id = ALPHA_REF, isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.FLOAT)
        put(key = Constructs.MIN, value = 0)
        put(key = Constructs.MAX, value = 1)
    }
}

private fun makeNamedBaseSource(): ContractSource {
    return makeSource(id = NAMED_REF, isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.BASE)
        putJsonArray(key = Constructs.PROPERTIES) {
            add(makeProp(name = TITLE_PROP) { put(key = Constructs.TYPE, value = Constructs.STRING) })
        }
    }
}

// `tones` — массив, `size` — копия полей со своим классом, `border` — класс варианта; у обоих значения по умолчанию.
private fun makePaletteSource(): ContractSource {
    return makeSource(id = "$TONE_ENTITY/$PALETTE_TYPE", isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.OBJECT)
        put(key = Constructs.EXTENDS, value = NAMED_REF)
        putJsonArray(key = Constructs.PROPERTIES) {
            add(
                makeProp(name = TONES_PROP) {
                    put(key = Constructs.TYPE, value = Constructs.ARRAY)
                    putJsonObject(key = Constructs.ITEMS) { put(key = Constructs.REF, value = TONE_REF) }
                    put(key = Constructs.UNIQUE_VARIANTS, value = true)
                },
            )
            add(
                makeProp(name = SIZE) {
                    put(key = Constructs.REF, value = SIZE_REF)
                    putJsonObject(key = Constructs.DEFAULT) { put(key = WIDTH, value = 1) }
                },
            )
            add(
                makeProp(name = BORDER) {
                    put(key = Constructs.REF, value = BORDER_REF)
                    putJsonObject(key = Constructs.DEFAULT) { put(key = WEIGHT, value = 2) }
                },
            )
        }
    }
}

private fun makeWeightSource(id: String, name: String): ContractSource {
    return makeSource(id = id) {
        put(key = Constructs.TYPE, value = Constructs.OBJECT)
        putJsonArray(key = Constructs.PROPERTIES) {
            add(makeProp(name = name) { put(key = Constructs.TYPE, value = Constructs.INTEGER) })
        }
    }
}

private fun makeSideSource(id: String, contentConsumer: JsonArrayBuilder.() -> Unit): ContractSource {
    return makeSource(id = id, isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.ONE_OF)
        putJsonArray(key = Constructs.ONE_OF, builderAction = contentConsumer)
    }
}

private fun makeToneName(simple: String): Name {
    return Name(directory = TONE_ENTITY, simple = simple)
}

private fun makeTitleField(): Field {
    return Field(
        name = TITLE_PROP,
        type = TypeUse.Primitive(kind = Constructs.STRING),
        isRequired = true,
    )
}

private fun makeWeightField(name: String): Field {
    return Field(
        name = name,
        type = TypeUse.Primitive(kind = Constructs.INTEGER),
        isRequired = true,
    )
}

private fun makeLeftDeclaration(): Declaration {
    val alpha = Field(
        name = Constructs.VALUE,
        type = TypeUse.Declared(name = makeToneName(simple = ALPHA_TYPE)),
        isRequired = true,
    )
    return Declaration.UnionType(
        name = makeToneName(simple = LEFT_TYPE),
        variants = listOf(
            makeDescribedVariant(name = SIZE, field = makeWeightField(name = WIDTH)),
            makeDescribedVariant(name = "alpha", field = alpha).copy(isValue = true),
            Variant.Data(name = BORDER, fields = listOf(makeWeightField(name = WEIGHT))),
            makeDescribedVariant(name = OFFSET, field = makeWeightField(name = WEIGHT)),
        ),
    )
}

private fun makePaletteDeclaration(): Declaration {
    val tones = Field(
        name = TONES_PROP,
        type = TypeUse.Items(item = TypeUse.Declared(name = makeToneName(simple = TONE_TYPE)), isUnique = true),
        isRequired = true,
    )
    return Declaration.ObjectType(
        name = makeToneName(simple = PALETTE_TYPE),
        fields = listOf(
            makeTitleField().copy(isOverride = true),
            tones,
            makeSizeField(),
            makeBorderField(),
        ),
        parent = makeToneName(simple = NAMED_TYPE),
    )
}

private fun makeSizeField(): Field {
    val size = TypeUse.Declared(name = makeToneName(simple = SIZE_TYPE))
    return Field(
        name = SIZE,
        type = size,
        isRequired = true,
        default = Value.Construct(type = size, arguments = listOf(WIDTH to makeIntegerLiteral(number = 1))),
    )
}

private fun makeBorderField(): Field {
    val border = TypeUse.Declared(name = makeToneName(simple = LEFT_TYPE), variant = BORDER)
    return Field(
        name = BORDER,
        type = border,
        isRequired = true,
        default = Value.Construct(type = border, arguments = listOf(WEIGHT to makeIntegerLiteral(number = 2))),
    )
}

internal fun makeGestureSources(): List<ContractSource> {
    return listOf(
        makeSource(id = COMPONENT_REF, isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.BASE)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(
                    makeProp(name = GESTURES_PROP) {
                        put(key = Constructs.TYPE, value = Constructs.ARRAY)
                        putJsonObject(key = Constructs.ITEMS) { put(key = Constructs.REF, value = GESTURE_REF) }
                        put(key = Constructs.UNIQUE_VARIANTS, value = true)
                        put(key = Constructs.REQUIRED, value = false)
                    },
                )
            }
        },
        makeSource(id = GESTURE_REF, isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.ONE_OF)
            put(key = Constructs.OPEN, value = true)
            putJsonArray(key = Constructs.ONE_OF) {
                add(makeDescribedElement(ref = GESTURE_DATA_REF, name = TAP))
                add(makeDescribedElement(ref = GESTURE_DATA_REF, name = HOLD))
            }
        },
        makeSource(id = GESTURE_DATA_REF) {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(makeProp(name = Constructs.PAYLOAD) { put(key = Constructs.TYPE, value = Constructs.PAYLOAD) })
            }
        },
    ) + makeTileSources() + listOf(
        makeGestureOwnerSource(id = "$CARD_ENTITY/$CARD_TYPE", variantsConsumer = { add(TAP) }),
        makeGestureOwnerSource(id = "$DOT_ENTITY/$DOT_TYPE", variantsConsumer = {}),
    )
}

// Объект элементов открытого `oneOf` своего класса не получает: на него не ссылается ни одно поле.
internal fun makeGestureDeclarations(): List<Declaration> {
    val gesture = Name(directory = GESTURE_ENTITY, simple = GESTURE_TYPE)
    val payload = Field(
        name = Constructs.PAYLOAD,
        type = TypeUse.Primitive(kind = Constructs.PAYLOAD),
        isRequired = true,
    )
    val shared = payload.copy(isOverride = true)
    return makeCardDeclarations(gesture, shared) + listOf(
        makeGestureOwnerDeclaration(entity = DOT_ENTITY, simple = DOT_TYPE),
        Declaration.UnionType(
            name = Name(directory = DOT_ENTITY, simple = "$DOT_TYPE$GESTURE_TYPE"),
            variants = emptyList(),
            parent = gesture,
        ),
    ) + makeTileDeclarations(gesture, shared) + listOf(
        Declaration.BaseType(
            name = makeComponentName(),
            fields = listOf(
                Field(
                    name = GESTURES_PROP,
                    type = TypeUse.Items(item = TypeUse.Declared(name = gesture), isUnique = true),
                    isRequired = false,
                ),
            ),
        ),
        Declaration.OpenType(
            name = gesture,
            variants = listOf(makeDescribedEntry(name = TAP), makeDescribedEntry(name = HOLD)),
            fields = listOf(payload),
        ),
    )
}

// `Card` без `results`: у вариантов взаимодействия только поле `event`.
private fun makeCardDeclarations(gesture: Name, shared: Field): List<Declaration> {
    val subset = Name(directory = CARD_ENTITY, simple = "$CARD_TYPE$GESTURE_TYPE")
    return listOf(
        makeGestureOwnerDeclaration(entity = CARD_ENTITY, simple = CARD_TYPE),
        Declaration.UnionType(
            name = subset,
            variants = listOf(Variant.Data(name = TAP, fields = listOf(shared))),
            parent = gesture,
        ),
        Declaration.InteractionType(
            name = Name(directory = CARD_ENTITY, simple = "$CARD_TYPE$INTERACTION_TYPE"),
            variants = listOf(
                Variant.Data(name = TAP, fields = listOf(makeGestureEventField(subset, variant = TAP))),
            ),
        ),
    )
}

// Набор `Tile`: `tap` с результатом в `results`, `hold` — без.
private fun makeTileDeclarations(gesture: Name, shared: Field): List<Declaration> {
    return listOf(
        makeGestureOwnerDeclaration(entity = TILE_ENTITY, simple = TILE_TYPE),
        Declaration.UnionType(
            name = Name(directory = TILE_ENTITY, simple = "$TILE_TYPE$GESTURE_TYPE"),
            variants = listOf(
                Variant.Data(name = TAP, fields = listOf(shared)),
                Variant.Data(name = HOLD, fields = listOf(shared)),
            ),
            parent = gesture,
        ),
    ) + makeTileInteractionDeclarations()
}

// `Tile` с `results` и `TileOffset`, достижимый только через `results`.
private fun makeTileSources(): List<ContractSource> {
    return listOf(
        makeGestureOwnerSource(
            id = "$TILE_ENTITY/$TILE_TYPE",
            variantsConsumer = {
                add(TAP)
                add(HOLD)
            },
            overrideConsumer = {
                putJsonObject(key = Constructs.RESULTS) {
                    putJsonObject(key = TAP) { put(key = Constructs.REF, value = TILE_OFFSET_REF) }
                }
            },
        ),
        makeSource(id = TILE_OFFSET_REF) { put(key = Constructs.TYPE, value = Constructs.INTEGER) },
    )
}

// Взаимодействие `Tile`: `value` по `results` только у `tap`; у пустого набора `Dot` взаимодействия нет.
private fun makeTileInteractionDeclarations(): List<Declaration> {
    val offset = Name(directory = TILE_ENTITY, simple = TILE_OFFSET_TYPE)
    val subset = Name(directory = TILE_ENTITY, simple = "$TILE_TYPE$GESTURE_TYPE")
    return listOf(
        Declaration.InteractionType(
            name = Name(directory = TILE_ENTITY, simple = "$TILE_TYPE$INTERACTION_TYPE"),
            variants = listOf(
                Variant.Data(
                    name = TAP,
                    fields = listOf(
                        makeGestureEventField(subset, variant = TAP),
                        Field(
                            name = Constructs.VALUE,
                            type = TypeUse.Declared(name = offset),
                            isRequired = true,
                        ),
                    ),
                ),
                Variant.Data(name = HOLD, fields = listOf(makeGestureEventField(subset, variant = HOLD))),
            ),
        ),
        Declaration.NamedType(
            name = offset,
            kind = Constructs.INTEGER,
            bounds = Bounds(),
        ),
    )
}

private fun makeGestureEventField(subset: Name, variant: String): Field {
    return Field(
        name = "event",
        type = TypeUse.Declared(name = subset, variant = variant),
        isRequired = true,
        isOverride = true,
    )
}

private fun makeGestureOwnerSource(
    id: String,
    variantsConsumer: JsonArrayBuilder.() -> Unit,
    overrideConsumer: JsonObjectBuilder.() -> Unit = {},
): ContractSource {
    return makeSource(id = id, isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.OBJECT)
        put(key = Constructs.EXTENDS, value = COMPONENT_REF)
        putJsonArray(key = Constructs.OVERRIDES) {
            add(
                buildJsonObject {
                    put(key = Constructs.NAME, value = GESTURES_PROP)
                    putJsonArray(key = Constructs.VARIANTS, builderAction = variantsConsumer)
                    overrideConsumer()
                },
            )
        }
    }
}

internal fun makeDocumentedSources(): List<ContractSource> {
    return listOf(
        makeSource(id = COMPONENT_REF, isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.BASE)
            put(key = Constructs.DESCRIPTION, value = COMPONENT_DESCRIPTION)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(
                    makeProp(name = TITLE_PROP) {
                        put(key = Constructs.TYPE, value = Constructs.STRING)
                        put(key = Constructs.DESCRIPTION, value = TITLE_DESCRIPTION)
                    },
                )
            }
        },
        makeSource(id = "$CARD_ENTITY/$CARD_TYPE", isPublic = true) {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
            put(key = Constructs.EXTENDS, value = COMPONENT_REF)
            put(key = Constructs.DESCRIPTION, value = CARD_DESCRIPTION)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(
                    makeProp(name = WIDTH) {
                        put(key = Constructs.TYPE, value = Constructs.INTEGER)
                        put(key = Constructs.DESCRIPTION, value = WIDTH_DESCRIPTION)
                    },
                )
            }
        }.copy(behavior = CARD_BEHAVIOR),
    )
}

internal fun makeDocumentedDeclarations(): List<Declaration> {
    val title = makeTitleField().copy(documentation = Documentation(description = TITLE_DESCRIPTION))
    val width = makeWeightField(name = WIDTH).copy(documentation = Documentation(description = WIDTH_DESCRIPTION))
    return listOf(
        Declaration.ObjectType(
            name = Name(directory = CARD_ENTITY, simple = CARD_TYPE),
            fields = listOf(title.copy(isOverride = true), width),
            parent = makeComponentName(),
            documentation = Documentation(description = CARD_DESCRIPTION, behavior = CARD_BEHAVIOR),
        ),
        Declaration.BaseType(
            name = makeComponentName(),
            fields = listOf(title),
            documentation = Documentation(description = COMPONENT_DESCRIPTION),
        ),
    )
}

private fun makeGestureOwnerDeclaration(entity: String, simple: String): Declaration {
    val subset = TypeUse.Declared(name = Name(directory = entity, simple = "$simple$GESTURE_TYPE"))
    return Declaration.ObjectType(
        name = Name(directory = entity, simple = simple),
        fields = listOf(
            Field(
                name = GESTURES_PROP,
                type = TypeUse.Items(item = subset, isUnique = true),
                isRequired = false,
                isOverride = true,
            ),
        ),
        parent = makeComponentName(),
    )
}
