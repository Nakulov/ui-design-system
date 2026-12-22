package io.github.nakulov.uidesign.generator.reading

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

// Объект JSON контракта с файлом и местом в нём: по ним ошибка указывает, что исправить.
internal data class Node(
    val json: JsonObject,
    val file: String,
    val place: String,
) {

    val keys: Set<String>
        get() = json.keys

    // Статус Android `willNotBeReleased`: генератор такое не выпускает (docs/project/contracts/release.md).
    val isSkipped: Boolean
        get() {
            val android = findChild(Constructs.RELEASE_VERSIONS)?.findElement(Constructs.ANDROID)
            val status = (android as? JsonObject)?.get(Constructs.STATUS) ?: android
            return (status as? JsonPrimitive)?.content == Constructs.WILL_NOT_BE_RELEASED
        }

    fun findElement(key: String): JsonElement? = json[key]

    fun findString(key: String): String? = (json[key] as? JsonPrimitive)?.takeIf { primitive -> primitive.isString }
        ?.content

    fun getText(key: String): String = findString(key)
        ?: error(message = makeProblem(message = "нет строки", key = key).toLine())

    fun isFlag(key: String): Boolean = (json[key] as? JsonPrimitive)?.booleanOrNull == true

    fun findNumber(key: String): Double? = (json[key] as? JsonPrimitive)?.doubleOrNull

    fun findChild(key: String): Node? = (json[key] as? JsonObject)?.let { obj ->
        Node(
            json = obj,
            file = file,
            place = getPlace(key),
        )
    }

    fun getChild(key: String): Node = findChild(key)
        ?: error(message = makeProblem(message = "нет объекта", key = key).toLine())

    fun getChildren(key: String): List<Node> = (json[key] as? JsonArray).orEmpty()
        .mapIndexedNotNull { index, item ->
            (item as? JsonObject)?.let { obj ->
                Node(
                    json = obj,
                    file = file,
                    place = getPlace(key = "$key[$index]"),
                )
            }
        }

    fun getUnskippedChildren(key: String): List<Node> = getChildren(key)
        .filterNot { child -> child.isSkipped }

    fun makeProblem(message: String, key: String? = null): Problem = Problem(
        file = file,
        place = key?.let { name -> getPlace(name) } ?: place,
        message = message,
    )

    private fun getPlace(key: String): String = if (place.isEmpty()) {
        key
    } else {
        "$place.$key"
    }
}
