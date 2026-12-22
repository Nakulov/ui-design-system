package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.ContractSource

// Где живёт класс объекта (docs/project/contracts/format.md, «Типы в коде»).
internal sealed interface Placement {

    data object Own : Placement

    data class AsVariant(
        val union: ContractSource,
        val variant: String,
    ) : Placement

    data class Copied(
        val hasOwnClass: Boolean,
    ) : Placement
}
