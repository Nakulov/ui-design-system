package io.github.nakulov.uidesign.runtime

import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

const val TREE_JSON = """{"items":[1,"два",{"три":true}]}"""

fun makeTreePayload(): JsonPayload {
    return JsonPayload(
        json = buildJsonObject {
            putJsonArray(key = "items") {
                add(value = 1)
                add(value = "два")
                addJsonObject { put(key = "три", value = true) }
            }
        },
    )
}
