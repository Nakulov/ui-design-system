package io.github.nakulov.uidesign.generator.reading

import kotlinx.serialization.json.JsonObject

const val SOURCE_PUBLIC_ID = "components/text/Text"
const val SOURCE_HELPER_ID = "components/text/TextColor"
const val SOURCE_ENTITY = "components/text"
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
