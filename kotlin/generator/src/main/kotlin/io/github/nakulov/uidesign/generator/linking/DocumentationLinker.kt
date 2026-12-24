package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

// Документация — из узла, который описывает тип, поле или вариант: контракта, свойства, значения, элемента `oneOf`.
internal class DocumentationLinker(
    private val index: ContractIndex,
    private val graph: ContractGraph,
) {

    fun getDocumentation(node: Node): Documentation = Documentation(
        description = node.findString(Constructs.DESCRIPTION),
        releases = getReleases(node),
    )

    fun getTypeDocumentation(source: ContractSource): Documentation =
        getDocumentation(source.root).copy(behavior = source.behavior)

    // Вариант со своим объектом описывает объект, остальные — элемент (format.md, «Композиция типов», правило 9): без
    // `description` у такого элемента — остановка с его местом. Версии — только у элемента: у объекта их не бывает
    // (release.md, «Наследование статусов»).
    fun getVariantDocumentation(union: ContractSource, element: Node): Documentation {
        val own = findOwnObject(union, element)
        val description = element.findString(Constructs.DESCRIPTION)
        val documentation = if (own == null || description != null) {
            Documentation(description = element.getText(Constructs.DESCRIPTION))
        } else {
            getDocumentation(own.root)
        }
        return documentation.copy(releases = getReleases(element))
    }

    // Значение перечисления в `inline`-элементе: платформы, о которых оно молчит, — из элемента.
    fun getInlineDocumentation(entry: Documentation, element: Node): Documentation = entry.copy(
        releases = (entry.releases + getReleases(element)).distinctBy { release -> release.platform },
    )

    private fun findOwnObject(union: ContractSource, element: Node): ContractSource? =
        element.findString(Constructs.REF)
            ?.let { ref -> index.getSource(union, ref) }
            ?.takeIf { target -> index.isVariantObject(target) && graph.getPlacement(target) is Placement.AsVariant }

    // Ровно то, что записано в контракте: недостающие платформы не дописываются (release.md, «Наследование статусов»).
    private fun getReleases(node: Node): List<Release> {
        val versions = node.findChild(Constructs.RELEASE_VERSIONS) ?: return emptyList()
        return versions.keys
            .map { platform ->
                val versioned = versions.findChild(platform)
                Release(
                    platform = platform,
                    status = versioned?.getText(Constructs.STATUS) ?: versions.getText(platform),
                    version = versioned?.findString(Constructs.VERSION),
                )
            }
    }
}
