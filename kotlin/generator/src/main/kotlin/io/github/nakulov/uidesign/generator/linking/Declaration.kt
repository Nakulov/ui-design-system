package io.github.nakulov.uidesign.generator.linking

// Описание типа без Kotlin: по одному на тип, который получает свой класс.
internal sealed interface Declaration {

    val name: Name
    val documentation: Documentation

    data class ObjectType(
        override val name: Name,
        val fields: List<Field>,
        override val documentation: Documentation = Documentation(),
        val parent: Name? = null,
        val bound: Name? = null,
    ) : Declaration

    data class BaseType(
        override val name: Name,
        val fields: List<Field>,
        override val documentation: Documentation = Documentation(),
    ) : Declaration

    data class EnumType(
        override val name: Name,
        val entries: List<Variant.Empty>,
        override val documentation: Documentation = Documentation(),
        val valueType: TypeUse? = null,
    ) : Declaration

    // `shared` — тип общей величины шкалы (format.md, «Композиция типов», правило 7); `parent` — открытый `oneOf`,
    // набор которого описывает тип (`TextEvent` — набор `Event`, правило 8).
    data class UnionType(
        override val name: Name,
        val variants: List<Variant>,
        override val documentation: Documentation = Documentation(),
        val shared: TypeUse? = null,
        val parent: Name? = null,
    ) : Declaration

    // Открытый `oneOf` (format.md, «Композиция типов», правило 8): варианты без данных и общие поля объекта элементов.
    data class OpenType(
        override val name: Name,
        val variants: List<Variant.Empty>,
        val fields: List<Field>,
        override val documentation: Documentation = Documentation(),
    ) : Declaration

    // Взаимодействие с реализацией (format.md, «Типы в коде»): вариант на вариант набора, поля `event` и `value`.
    data class InteractionType(
        override val name: Name,
        val variants: List<Variant.Data>,
        override val documentation: Documentation = Documentation(),
    ) : Declaration

    data class RoleType(
        override val name: Name,
        val valueType: TypeUse,
        val isCustom: Boolean,
        override val documentation: Documentation = Documentation(),
    ) : Declaration

    data class NamedType(
        override val name: Name,
        val kind: String,
        val bounds: Bounds,
        override val documentation: Documentation = Documentation(),
    ) : Declaration
}
