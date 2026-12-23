package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node
import io.github.nakulov.uidesign.generator.reading.Problem

// Генерируется только достижимое от публичных контрактов Android: остальное в коде не нужно.
internal class ContractGraph(
    private val index: ContractIndex,
    private val sources: List<ContractSource>,
) {

    private val reachableSources: List<ContractSource> by lazy { findReachable() }
    private val uses: List<Pair<ContractSource, Node>> by lazy {
        reachableSources.flatMap { union -> findElements(union).map { element -> union to element } }
            .filterNot { (_, element) -> element.isFlag(Constructs.INLINE) }
    }

    // Порядок идентификаторов: от него зависит порядок вывода.
    fun getReachable(): List<ContractSource> = reachableSources

    fun findProblems(): List<Problem> = reachableSources.flatMap { source ->
        findRefs(source, isInlineIncluded = true).mapNotNull { use -> findRefProblem(source, use) }
    }

    // Свой класс — у публичного типа или у того, на который ссылаются не через `inline`.
    fun isEmitted(source: ContractSource): Boolean =
        source.isPublic || reachableSources.any { owner -> source in findTargets(owner, isInlineIncluded = false) }

    fun getPlacement(source: ContractSource): Placement {
        val variantUses = uses.filter { (union, element) -> findTarget(union, element) == source }
        val use = variantUses.singleOrNull()
        return when {
            source.isPublic || variantUses.isEmpty() -> Placement.Own
            use != null -> Placement.AsVariant(union = use.first, variant = index.getVariantName(use.first, use.second))
            else -> Placement.Copied(hasOwnClass = isFieldTarget(source))
        }
    }

    // Параметр типа `T`: ссылка на `base`, связанная `defaultsTo` (format.md, «Компоненты и базовая модель»).
    fun isParameter(owner: ContractSource, prop: Node): Boolean {
        val name = prop.findString(Constructs.NAME)
        val isLinked = prop.findString(Constructs.DEFAULTS_TO) != null ||
            owner.root
                .getChildren(Constructs.PROPERTIES)
                .any { sibling -> sibling.findString(Constructs.DEFAULTS_TO) == name }
        return isLinked && findTarget(owner, prop)?.root?.findString(Constructs.TYPE) == Constructs.BASE
    }

    fun findBound(source: ContractSource): Name? = source.root
        .getChildren(Constructs.PROPERTIES)
        .firstOrNull { prop -> isParameter(source, prop) }
        ?.let { prop -> findTarget(source, prop) }
        ?.let { base -> index.getName(base) }

    private fun findReachable(): List<ContractSource> {
        val found = sources.filter { source -> source.isPublic && !source.root.isSkipped }
            .toMutableSet()
        var frontier = found.toList()
        while (frontier.isNotEmpty()) {
            frontier = frontier.flatMap { source -> findTargets(source, isInlineIncluded = true) }
                .filter { target -> found.add(target) }
        }
        return found.sortedBy { source -> source.id }
    }

    private fun findTargets(owner: ContractSource, isInlineIncluded: Boolean): List<ContractSource> =
        findRefs(owner, isInlineIncluded).mapNotNull { (_, ref) -> index.findSource(owner, ref) }

    private fun findRefs(source: ContractSource, isInlineIncluded: Boolean): List<Pair<Node, String>> {
        val root = source.root
        val elements = findElements(source).filter { element -> isInlineIncluded || !element.isFlag(Constructs.INLINE) }
        val nodes = findFieldNodes(source) +
            findResultNodes(source) +
            listOfNotNull(root.findChild(Constructs.VALUE_TYPE)) +
            elements
        val parent = root.findString(Constructs.EXTENDS)
            ?.let { ref -> listOf(root to ref) }
            .orEmpty()
        return parent + nodes.mapNotNull { node -> node.findString(Constructs.REF)?.let { ref -> node to ref } }
    }

    private fun findFieldNodes(source: ContractSource): List<Node> = source.root
        .getUnskippedChildren(Constructs.PROPERTIES)
        .flatMap { prop -> listOfNotNull(prop, prop.findChild(Constructs.ITEMS)) }

    // Тип результата в `results` уточнения: достижим, как тип поля (format.md, «Компоненты и базовая модель»).
    private fun findResultNodes(source: ContractSource): List<Node> = source.root
        .getChildren(Constructs.OVERRIDES)
        .mapNotNull { item -> item.findChild(Constructs.RESULTS) }
        .flatMap { results -> results.keys.mapNotNull { variant -> results.findChild(variant) } }

    private fun findElements(source: ContractSource): List<Node> = source.root
        .getUnskippedChildren(Constructs.ONE_OF)

    private fun findTarget(owner: ContractSource, node: Node): ContractSource? =
        node.findString(Constructs.REF)?.let { ref -> index.findSource(owner, ref) }

    private fun isFieldTarget(source: ContractSource): Boolean =
        reachableSources.any { owner -> findFieldNodes(owner).any { node -> findTarget(owner, node) == source } }

    private fun findRefProblem(source: ContractSource, use: Pair<Node, String>): Problem? {
        val (node, ref) = use
        val target = index.findSource(source, ref)
        return when {
            target == null -> node.makeProblem(message = "контракт «$ref» не найден")

            target.root
                .isSkipped -> node.makeProblem(message = "«$ref» не выпускается на Android (willNotBeReleased)")

            else -> null
        }
    }
}
