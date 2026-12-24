package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

// Документация — из узла, который описывает тип, поле или вариант: контракта, свойства, значения, элемента `oneOf`.
internal class DocumentationLinker(
    private val index: ContractIndex,
    private val graph: ContractGraph,
) {

    fun getDocumentation(node: Node): Documentation =
        Documentation(description = node.findString(Constructs.DESCRIPTION))

    fun getTypeDocumentation(source: ContractSource): Documentation =
        getDocumentation(source.root).copy(behavior = source.behavior)

    // Вариант со своим объектом описывает объект, остальные — элемент (format.md, «Композиция типов», правило 9): без
    // `description` у такого элемента — остановка с его местом.
    fun getVariantDocumentation(union: ContractSource, element: Node): Documentation {
        val own = findOwnObject(union, element)
        val description = element.findString(Constructs.DESCRIPTION)
        return if (own == null || description != null) {
            Documentation(description = element.getText(Constructs.DESCRIPTION))
        } else {
            getDocumentation(own.root)
        }
    }

    private fun findOwnObject(union: ContractSource, element: Node): ContractSource? =
        element.findString(Constructs.REF)
            ?.let { ref -> index.getSource(union, ref) }
            ?.takeIf { target -> index.isVariantObject(target) && graph.getPlacement(target) is Placement.AsVariant }
}
