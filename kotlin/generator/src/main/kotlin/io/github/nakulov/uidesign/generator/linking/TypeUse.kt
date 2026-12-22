package io.github.nakulov.uidesign.generator.linking

internal sealed interface TypeUse {

    data class Primitive(
        val kind: String,
    ) : TypeUse

    // `variant` — класс варианта (`Appearance.Plain`), `bound` — `X<out Bound>` у обобщённого.
    data class Declared(
        val name: Name,
        val variant: String? = null,
        val bound: Name? = null,
    ) : TypeUse

    data class Items(
        val item: TypeUse,
        val isUnique: Boolean,
    ) : TypeUse

    data object Parameter : TypeUse
}
