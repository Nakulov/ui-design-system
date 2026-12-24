package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

// Документация — из узла, который описывает тип или поле: контракта или свойства.
internal class DocumentationLinker {

    fun getDocumentation(node: Node): Documentation =
        Documentation(description = node.findString(Constructs.DESCRIPTION))

    fun getTypeDocumentation(source: ContractSource): Documentation = getDocumentation(source.root)
}
