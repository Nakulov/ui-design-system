package io.github.nakulov.uidesign.generator.linking

// Сущность `<слой>/<сущность>` хранится отдельно от имени: из неё — пакет Kotlin.
internal data class Name(
    val entity: String,
    val simple: String,
) {

    companion object {

        fun toPascal(name: String): String = name.replaceFirstChar { char -> char.uppercaseChar() }
    }

    // Тип варианта открытого интерфейса — рядом с ним, а не внутри (KT-CLASS-9): `Event` и `click` — `EventClick`,
    // `ColorRole` и `custom` — `ColorRoleCustom`.
    fun getVariantTypeName(variant: String): Name = Name(entity = entity, simple = "$simple${toPascal(variant)}")
}
