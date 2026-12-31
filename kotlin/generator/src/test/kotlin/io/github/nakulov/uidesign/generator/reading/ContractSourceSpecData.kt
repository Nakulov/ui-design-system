package io.github.nakulov.uidesign.generator.reading

import kotlinx.serialization.json.JsonObject

const val SOURCE_PUBLIC_ID = "components/text/Text"
const val SOURCE_HELPER_ID = "components/text/definitions/TextColor"
const val SOURCE_NESTED_ID = "components/text/definitions/rich/TextRichColor"
const val SOURCE_ENTITY = "components/text"
const val SOURCE_DEFINITIONS = "components/text/definitions"
const val SOURCE_NESTED_DEFINITIONS = "components/text/definitions/rich"
const val SOURCE_FILE = "contracts/components/text/Text.json"

internal fun makeSource(id: String): ContractSource {
    return ContractSource(
        id = id,
        root = Node(
            json = JsonObject(content = emptyMap()),
            file = SOURCE_FILE,
            place = "",
        ),
        isPublic = true,
    )
}
