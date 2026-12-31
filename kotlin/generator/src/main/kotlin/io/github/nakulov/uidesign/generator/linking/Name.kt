package io.github.nakulov.uidesign.generator.linking

// Сущность `<слой>/<сущность>` хранится отдельно от имени: из неё — пакет Kotlin.
internal data class Name(
    val entity: String,
    val simple: String,
) {

    // Тип варианта открытого интерфейса — рядом с ним, а не внутри (KT-CLASS-9): `Event` и `click` — `EventClick`,
    // `ColorRole` и `custom` — `ColorRoleCustom`.
    fun getVariantName(variant: String): Name {
        val suffix = variant.replaceFirstChar { char -> char.uppercaseChar() }
        return Name(entity = entity, simple = "$simple$suffix")
    }
}
