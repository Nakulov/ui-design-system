package io.github.nakulov.uidesign.generator

import io.github.nakulov.uidesign.generator.files.DiskFiles
import io.github.nakulov.uidesign.generator.reading.Constructs
import kotlin.io.path.Path
import kotlin.system.exitProcess

private const val ARGUMENT_COUNT = 4
private const val USAGE = "Запуск: generator <папка contracts> <contract.schema.json> <папка вывода> <пакет>"

/** Генератор моделей Kotlin: контракты и схема → файлы Kotlin в папке вывода; ошибки — в stderr и код 1. */
fun main(args: Array<String>) {
    if (args.size != ARGUMENT_COUNT) {
        System.err.println(USAGE)
        exitProcess(status = 1)
    }
    val (contracts, schema, output) = args
    val basePackage = args.last()
    val files = DiskFiles(
        contracts = Path(contracts),
        schema = Path(schema),
        output = Path(output),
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
