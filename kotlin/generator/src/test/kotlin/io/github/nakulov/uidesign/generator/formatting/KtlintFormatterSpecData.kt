package io.github.nakulov.uidesign.generator.formatting

import io.github.nakulov.uidesign.generator.files.TextFile

const val KOTLIN_PATH = "io/example/Sample.kt"
const val NO_CONFIG_PATH = "missing/.editorconfig"
const val NO_CONFIG_MESSAGE = "нет файла настроек форматирования: missing/.editorconfig"
const val BROKEN_CODE = "package io.example\n\npublic interface {\n"
const val BROKEN_CODE_MESSAGE = "$KOTLIN_PATH: вывод генератора не разобран — 3:17 Name expected"
const val CLASS_CODE = """package io.example

public interface Sample {
    public val name: String
}
"""
const val CLASS_FORMATTED = """package io.example

public interface Sample {

    public val name: String
}
"""
const val ENUM_CODE = """package io.example

public enum class Sample {
    First,
    Second,
}
"""
const val EMPTY_BODY_CODE = """package io.example

public val sample: Any = object : Any() {}
"""
const val TWO_PARAMETERS_CODE = """package io.example

public fun sample(first: Int, second: Int): Int = first + second
"""
const val THREE_PARAMETERS_CODE = """package io.example

public fun sample(first: Int, second: Int, third: Int): Int = first + second + third
"""
const val THREE_PARAMETERS_FORMATTED = """package io.example

public fun sample(
    first: Int,
    second: Int,
    third: Int,
): Int = first + second + third
"""
const val SHIFTED_CODE = """package io.example

public val sample: Sample = Sample(
                                        value = Colors(light = Color(argb = "0x00000000"), dark = Color(argb = "0x00000000")),
)
"""
const val SHIFTED_FORMATTED = """package io.example

public val sample: Sample = Sample(
    value = Colors(light = Color(argb = "0x00000000"), dark = Color(argb = "0x00000000")),
)
"""
const val SPEC_CODE = """package io.example

public class SampleSpec : BehaviorSpec({
    sampleTest()
})
"""

internal fun makeKotlinFiles(text: String): List<TextFile> {
    return listOf(TextFile(path = KOTLIN_PATH, text = text))
}

internal fun makeOrderedFiles(): List<TextFile> {
    return listOf(
        TextFile(path = "io/example/B.kt", text = "package io.example\n\npublic interface B\n"),
        TextFile(path = "io/example/A.kt", text = "package io.example\n\npublic interface A\n"),
    )
}
