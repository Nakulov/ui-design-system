package io.github.nakulov.uidesign.generator

import io.github.nakulov.uidesign.generator.emitting.KotlinOutput
import io.github.nakulov.uidesign.generator.emitting.RenderersOutput
import io.github.nakulov.uidesign.generator.emitting.RenderersSpecOutput
import io.github.nakulov.uidesign.generator.emitting.SamplesSpecOutput
import io.github.nakulov.uidesign.generator.files.GeneratorFiles
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.formatting.KotlinFormatter
import io.github.nakulov.uidesign.generator.launch.GeneratorTarget
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Linker
import io.github.nakulov.uidesign.generator.reading.Checked
import io.github.nakulov.uidesign.generator.reading.ContractReader
import io.github.nakulov.uidesign.generator.reading.Problem
import io.github.nakulov.uidesign.generator.reading.SchemaCheck
import io.github.nakulov.uidesign.generator.reading.ThemeReader

// Чтение → связывание → имена ролей темы → вывод по цели запуска: модели и спека образцов или интерфейс отрисовки
// и спека `Render`; при ошибках вывод не трогается. Стиль — перед записью: сбой форматирования вывод не портит.
internal class Generator(
    private val files: GeneratorFiles,
    private val formatter: KotlinFormatter,
    private val basePackage: String,
    private val target: GeneratorTarget,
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
        val linkProblems = linked.problems
        return if (linkProblems.isEmpty()) {
            val themes = readRoleNames(linked.value)
            val themeProblems = themes.problems
            // Роль без имён в теме — ошибка, вывод не трогается.
            if (themeProblems.isEmpty()) {
                write(linked.value, contracts, themes.value)
            }
            themeProblems
        } else {
            linkProblems
        }
    }

    private fun readRoleNames(declarations: List<Declaration>): Checked<Map<String, List<String>>> {
        val roles = declarations.filterIsInstance<Declaration.RoleType>()
            .map { role ->
                role.name
                    .simple
            }
        return ThemeReader().read(files.readThemes(), roles)
    }

    private fun write(
        declarations: List<Declaration>,
        contracts: List<TextFile>,
        roleNames: Map<String, List<String>>,
    ) {
        when (target) {
            GeneratorTarget.MODELS -> writeModels(
                declarations,
                contracts,
                roleNames,
            )

            GeneratorTarget.RENDERERS -> writeRenderers(
                declarations,
                contracts,
                roleNames,
            )
        }
    }

    private fun writeModels(
        declarations: List<Declaration>,
        contracts: List<TextFile>,
        roleNames: Map<String, List<String>>,
    ) {
        val samples = SamplesSpecOutput(
            basePackage = basePackage,
            declarations = declarations,
            roleNames = roleNames,
            contractPaths = contracts.map { file -> file.path },
        )
        replaceOutputs(KotlinOutput(basePackage, declarations).makeFiles(), samples.makeFiles())
    }

    private fun writeRenderers(
        declarations: List<Declaration>,
        contracts: List<TextFile>,
        roleNames: Map<String, List<String>>,
    ) {
        val spec = RenderersSpecOutput(
            basePackage = basePackage,
            declarations = declarations,
            roleNames = roleNames,
            contractPaths = contracts.map { file -> file.path },
        )
        replaceOutputs(RenderersOutput(basePackage, declarations).makeFiles(), spec.makeFiles())
    }

    private fun replaceOutputs(output: List<TextFile>, testOutput: List<TextFile>) {
        val formatted = formatter.format(output)
        val formattedTest = formatter.format(testOutput)
        files.replaceOutput(formatted)
        files.replaceTestOutput(formattedTest)
    }
}
