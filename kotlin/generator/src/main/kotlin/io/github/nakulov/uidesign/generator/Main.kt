package io.github.nakulov.uidesign.generator

import io.github.nakulov.uidesign.generator.files.DiskFiles
import io.github.nakulov.uidesign.generator.formatting.KtlintFormatter
import io.github.nakulov.uidesign.generator.launch.ArgumentReader
import io.github.nakulov.uidesign.generator.reading.Constructs
import kotlin.io.path.Path
import kotlin.system.exitProcess

private const val USAGE = "Запуск: generator --target <models | renderers> --contracts <папка contracts> " +
    "--schema <contract.schema.json> --themes <папка темы> --editorconfig <файл .editorconfig> " +
    "--output <папка вывода> --test-output <папка тестового вывода> --package <пакет>"

/**
 * Генератор кода Kotlin по контрактам: `--target models` — модели в папке вывода и спека образцов в папке тестового
 * вывода, `--target renderers` — интерфейс отрисовки; ошибки — в stderr и код 1.
 */
fun main(args: Array<String>) {
    val arguments = ArgumentReader().read(args.toList())
    if (arguments == null) {
        System.err.println(USAGE)
        exitProcess(status = 1)
    }
    val files = DiskFiles(
        contracts = Path(arguments.contracts),
        schema = Path(arguments.schema),
        themes = Path(arguments.themes),
        output = Path(arguments.output),
        testOutput = Path(arguments.testOutput),
    )
    val generator = Generator(
        files = files,
        formatter = KtlintFormatter(Path(arguments.editorConfig)),
        basePackage = arguments.basePackage,
        target = arguments.target,
        sections = Constructs.schema,
    )
    val problems = generator.generate()
    problems.forEach { problem -> System.err.println(problem.toLine()) }
    if (problems.isNotEmpty()) {
        exitProcess(status = 1)
    }
}
