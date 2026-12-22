package io.github.nakulov.uidesign.generator.reading

import kotlinx.serialization.json.JsonObject

const val NODE_FILE = "contracts/core/empty/Empty.json"
const val NODE_NO_TEXT_MESSAGE = "$NODE_FILE, name: нет строки"
const val NODE_NO_CHILD_MESSAGE = "$NODE_FILE, items: нет объекта"

internal fun makeEmptyNode(): Node {
    return Node(
        json = JsonObject(emptyMap()),
        file = NODE_FILE,
        place = "",
    )
}
