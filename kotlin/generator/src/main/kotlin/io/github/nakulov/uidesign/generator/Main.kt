package io.github.nakulov.uidesign.generator

import io.github.nakulov.uidesign.generator.files.DiskFiles
import io.github.nakulov.uidesign.generator.reading.Constructs
import kotlin.io.path.Path
import kotlin.system.exitProcess

private const val ARGUMENT_COUNT = 6
private const val CONTRACTS_INDEX = 0
private const val SCHEMA_INDEX = 1
private const val THEMES_INDEX = 2
private const val OUTPUT_INDEX = 3
private const val TEST_OUTPUT_INDEX = 4
private const val PACKAGE_INDEX = 5
private const val USAGE = "Запуск: generator <папка contracts> <contract.schema.json> <папка темы> <папка вывода> " +
    "<папка тестового вывода> <пакет>"

/**
 * Генератор моделей Kotlin: контракты, схема и имена ролей темы → модели в папке вывода и спека образцов в папке
 * тестового вывода; ошибки — в stderr и код 1.
 */
fun main(args: Array<String>) {
    if (args.size != ARGUMENT_COUNT) {
        System.err.println(USAGE)
        exitProcess(status = 1)
    }
    val basePackage = args[PACKAGE_INDEX]
    val files = DiskFiles(
        contracts = Path(args[CONTRACTS_INDEX]),
        schema = Path(args[SCHEMA_INDEX]),
        themes = Path(args[THEMES_INDEX]),
        output = Path(args[OUTPUT_INDEX]),
        testOutput = Path(args[TEST_OUTPUT_INDEX]),
    )
    val generator = Generator(
        files,
        basePackage,
        sections = Constructs.schema,
    )
    val problems = generator.generate()
    problems.forEach { problem -> System.err.println(problem.toLine()) }
    if (problems.isNotEmpty()) {
        exitProcess(status = 1)
    }
}
