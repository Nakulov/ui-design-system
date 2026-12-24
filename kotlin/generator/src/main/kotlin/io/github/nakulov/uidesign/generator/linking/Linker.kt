package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Checked
import io.github.nakulov.uidesign.generator.reading.ContractSource

// Битые ссылки — ошибки, тогда описаний нет: вывод не пишется по неполному графу.
internal class Linker {

    fun makeDeclarations(sources: List<ContractSource>): Checked<List<Declaration>> {
        val index = ContractIndex(sources)
        val graph = ContractGraph(index, sources)
        val problems = graph.findProblems()
        if (problems.isNotEmpty()) {
            return Checked(value = emptyList(), problems = problems)
        }
        val resolver = TypeResolver(index, graph)
        val values = ValueLinker(index, resolver)
        val documentation = DocumentationLinker(index, graph)
        val fields = FieldLinker(
            index = index,
            graph = graph,
            resolver = resolver,
            values = values,
            documentation = documentation,
        )
        val variants = VariantLinker(
            index = index,
            resolver = resolver,
            fields = fields,
            values = values,
            documentation = documentation,
        )
        val declarations = DeclarationLinker(
            index = index,
            graph = graph,
            resolver = resolver,
            fields = fields,
            variants = variants,
            documentation = documentation,
        )
        return Checked(
            value = graph.getReachable()
                .flatMap { source ->
                    listOfNotNull(declarations.findDeclaration(source)) + declarations.findNarrowedTypes(source)
                },
            problems = emptyList(),
        )
    }
}
