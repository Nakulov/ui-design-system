package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node
import kotlinx.serialization.json.JsonObject

const val INDEX_FILE = "contracts/components/text/Text.json"
const val INDEX_TEXT_REF = "components/text/Text"
const val INDEX_RICH_REF = "components/text/definitions/rich/TextRichColor"
const val INDEX_HELPER_REF = "components/text/definitions/TextColor"
const val INDEX_OLD_HELPER_REF = "components/text/TextColor"
const val INDEX_EVENT_REF = "core/event/Event"

internal fun makeIndexSources(): List<ContractSource> {
    return listOf(
        makeTextSource(),
        makeTextColorSource(),
        makeTextRichColorSource(),
        makeEventSource(),
    )
}

internal fun makeTextSource(): ContractSource {
    return makeIndexSource(id = INDEX_TEXT_REF, isPublic = true)
}

internal fun makeTextColorSource(): ContractSource {
    return makeIndexSource(id = INDEX_HELPER_REF, isPublic = false)
}

internal fun makeTextRichColorSource(): ContractSource {
    return makeIndexSource(id = INDEX_RICH_REF, isPublic = false)
}

internal fun makeEventSource(): ContractSource {
    return makeIndexSource(id = INDEX_EVENT_REF, isPublic = true)
}

private fun makeIndexSource(id: String, isPublic: Boolean): ContractSource {
    return ContractSource(
        id = id,
        root = Node(
            json = JsonObject(content = emptyMap()),
            file = INDEX_FILE,
            place = "",
        ),
        isPublic = isPublic,
    )
}
