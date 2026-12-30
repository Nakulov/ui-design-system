package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.linking.Declaration

private const val SAMPLES = "samples"
private const val SAMPLE_DEPTH = 4
private const val SAMPLES_INDEX = 2
private const val PATH_SEPARATOR = "/"

// Образцы контрактов: `<слой>/<сущность>/samples/<имя>.json` → путь ресурса от contracts/ и публичный тип сущности,
// в порядке путей контрактов.
internal class ContractSamples(
    private val declarations: List<Declaration>,
    private val contractPaths: List<String>,
) {

    fun getSamples(): List<Pair<String, Declaration>> {
        val types = declarations.filter { declaration -> isEntityType(declaration) }
            .associateBy { declaration -> declaration.name.directory }
        return contractPaths.map { path -> path.split(PATH_SEPARATOR) }
            .filter { parts -> parts.size == SAMPLE_DEPTH && parts[SAMPLES_INDEX] == SAMPLES }
            .map { parts -> parts.joinToString(separator = PATH_SEPARATOR) to types.getValue(getEntity(parts)) }
    }

    private fun getEntity(parts: List<String>): String = parts.take(n = SAMPLES_INDEX)
        .joinToString(separator = PATH_SEPARATOR)

    // Публичный тип сущности — с именем сущности: `components/textField` → `TextField`, `core/event` → `Event`;
    // у типа из `definitions/` последняя папка каталога — не имя сущности.
    private fun isEntityType(declaration: Declaration): Boolean {
        val name = declaration.name
        val folder = name.directory
            .substringAfterLast(delimiter = PATH_SEPARATOR)
        return name.simple == KotlinNames.toPascal(folder)
    }
}
