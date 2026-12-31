package io.github.nakulov.uidesign.generator.launch

private const val PREFIX = "--"
private const val PAIR_SIZE = 2
private const val TARGET = "target"
private const val CONTRACTS = "contracts"
private const val SCHEMA = "schema"
private const val THEMES = "themes"
private const val EDITOR_CONFIG = "editorconfig"
private const val OUTPUT = "output"
private const val TEST_OUTPUT = "test-output"
private const val PACKAGE = "package"
private val NAMES = setOf(
    TARGET,
    CONTRACTS,
    SCHEMA,
    THEMES,
    EDITOR_CONFIG,
    OUTPUT,
    TEST_OUTPUT,
    PACKAGE,
)

// Аргументы запуска — пары `--<имя> <значение>` в любом порядке: каждое имя ровно один раз, цель — значение одной из
// `GeneratorTarget`; иначе null — Main печатает подсказку.
internal class ArgumentReader {

    fun read(args: List<String>): GeneratorArguments? {
        val values = getValues(args)
        val target = values?.let { found -> findTarget(found.getValue(TARGET)) }
        if (values == null || target == null) return null
        return GeneratorArguments(
            target = target,
            contracts = values.getValue(CONTRACTS),
            schema = values.getValue(SCHEMA),
            themes = values.getValue(THEMES),
            editorConfig = values.getValue(EDITOR_CONFIG),
            output = values.getValue(OUTPUT),
            testOutput = values.getValue(TEST_OUTPUT),
            basePackage = values.getValue(PACKAGE),
        )
    }

    // Пара без `--` или без значения выпадает, повтор имени схлопывается: размер карты меньше числа пар — null.
    private fun getValues(args: List<String>): Map<String, String>? {
        val pairs = args.chunked(size = PAIR_SIZE)
        val values = pairs.filter { pair -> isPair(pair) }
            .associate { pair ->
                pair.first()
                    .removePrefix(PREFIX) to pair.last()
            }
        return values.takeIf { found -> found.size == pairs.size && found.keys == NAMES }
    }

    private fun isPair(pair: List<String>): Boolean = pair.size == PAIR_SIZE && pair.first()
        .startsWith(PREFIX)

    private fun findTarget(argument: String): GeneratorTarget? = GeneratorTarget.entries
        .firstOrNull { entry -> entry.argument == argument }
}
