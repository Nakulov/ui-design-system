package io.github.nakulov.uidesign.generator.linking

import kotlinx.serialization.json.JsonPrimitive

internal sealed interface Value {

    data class Literal(
        val kind: String,
        val json: JsonPrimitive,
    ) : Value

    data class Single(
        val type: TypeUse.Declared,
    ) : Value

    data class Construct(
        val type: TypeUse.Declared,
        val arguments: List<Pair<String, Value>>,
    ) : Value
}
