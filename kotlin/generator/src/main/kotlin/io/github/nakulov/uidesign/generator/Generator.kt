package io.github.nakulov.uidesign.generator

import io.github.nakulov.uidesign.generator.emitting.KotlinOutput
import io.github.nakulov.uidesign.generator.emitting.SamplesSpecOutput
import io.github.nakulov.uidesign.generator.files.GeneratorFiles
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Linker
import io.github.nakulov.uidesign.generator.reading.ContractReader
import io.github.nakulov.uidesign.generator.reading.Problem
import io.github.nakulov.uidesign.generator.reading.SchemaCheck
import io.github.nakulov.uidesign.generator.reading.ThemeReader

// Чтение → связывание → имена ролей темы → вывод моделей и спеки образцов; при ошибках вывод не трогается.
internal class Generator(
    private val files: GeneratorFiles,
    private val basePackage: String,
    private val sections: Map<String, Set<String>>,
) {

    fun generate(): List<Problem> {
        val schemaProblems = SchemaCheck(sections).findProblems(files.readSchema())
        val contracts = files.readContracts()
        val read = ContractReader().read(contracts)
        if (schemaProblems.isNotEmpty() || read.problems.isNotEmpty()) {
            return schemaProblems + read.problems
        }
        val linked = Linker().makeDeclarations(read.value)
        return if (linked.problems.isEmpty()) {
            write(linked.value, contracts)
        } else {
            linked.problems
        }
    }

    // Имена ролей темы → модели и спека образцов; роль без имён в теме — ошибка, вывод не трогается.
    private fun write(declarations: List<Declaration>, contracts: List<TextFile>): List<Problem> {
        val roles = declarations.filterIsInstance<Declaration.RoleType>()
            .map { role -> role.name.simple }
        val themes = ThemeReader().read(files.readThemes(), roles)
        if (themes.problems.isEmpty()) {
            files.replaceOutput(KotlinOutput(basePackage, declarations).makeFiles())
            val samples = SamplesSpecOutput(
                basePackage = basePackage,
                declarations = declarations,
                roleNames = themes.value,
                contractPaths = contracts.map { file -> file.path },
            )
            files.replaceTestOutput(samples.makeFiles())
        }
        return themes.problems
    }
}
