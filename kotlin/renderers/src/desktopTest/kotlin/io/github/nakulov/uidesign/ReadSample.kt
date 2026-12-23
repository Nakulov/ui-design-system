package io.github.nakulov.uidesign

import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

// Исключение KT-TEST-6 (docs/project/architecture/README.md, «Правила»): спеке Render нужна сама модель образца
// contracts/, а KotestKit разбирает ресурс только внутри своих проверок формата. Путь — от contracts/, как в
// SamplesSpec :models; ресурс — через загрузчик классов потока, как читает KotestKit.
internal inline fun <reified T : Any> Json.readSample(resource: String): T {
    val stream = Thread.currentThread()
        .contextClassLoader
        .getResourceAsStream(resource)
    val text = requireNotNull(stream) { "нет образца $resource" }.use { input ->
        input.readBytes()
            .decodeToString()
    }
    return decodeFromString(serializer<T>(), text)
}
