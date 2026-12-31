package io.github.nakulov.uidesign.generator.linking

// Каталог файла контракта от contracts/ хранится отдельно от имени: из него — пакет Kotlin и serial name.
internal data class Name(
    val directory: String,
    val simple: String,
) {

    companion object {

        fun toPascal(name: String): String = name.replaceFirstChar { char -> char.uppercaseChar() }
    }

    // Тип варианта открытого интерфейса — рядом с ним, а не внутри (KT-CLASS-9): `Event` и `click` — `EventClick`,
    // `ColorRole` и `custom` — `ColorRoleCustom`.
    fun getVariantTypeName(variant: String): Name = copy(simple = "$simple${toPascal(variant)}")
}
