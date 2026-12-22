package io.github.nakulov.uidesign.generator

import io.github.nakulov.uidesign.generator.emitting.KotlinOutput
import io.github.nakulov.uidesign.generator.files.GeneratorFiles
import io.github.nakulov.uidesign.generator.linking.Linker
import io.github.nakulov.uidesign.generator.reading.ContractReader
import io.github.nakulov.uidesign.generator.reading.Problem
import io.github.nakulov.uidesign.generator.reading.SchemaCheck

// Чтение → связывание → вывод; при ошибках вывод не трогается.
internal class Generator(
    private val files: GeneratorFiles,
    private val basePackage: String,
    private val sections: Map<String, Set<String>>,
) {

    fun generate(): List<Problem> {
        val schemaProblems = SchemaCheck(sections).findProblems(files.readSchema())
        val read = ContractReader().read(files.readContracts())
        if (schemaProblems.isNotEmpty() || read.problems.isNotEmpty()) {
            return schemaProblems + read.problems
        }
        val linked = Linker().makeDeclarations(read.value)
        if (linked.problems.isEmpty()) {
            files.replaceOutput(KotlinOutput(basePackage, linked.value).makeFiles())
        }
        return linked.problems
    }
}
