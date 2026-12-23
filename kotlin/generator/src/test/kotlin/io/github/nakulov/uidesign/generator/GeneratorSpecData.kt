package io.github.nakulov.uidesign.generator

import io.github.nakulov.uidesign.generator.files.SCHEMA_FILE_NAME
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.Problem

const val SAMPLE_PATH = "core/sample/Sample.json"
const val SAMPLE_JSON_PATH = "core/sample/samples/min.json"
const val SAMPLE_JSON = """{"value": 0}"""
const val SCHEMA_SECTION = "/properties"
const val UNKNOWN_SCHEMA = """{"properties": {"name": {}, "alias": {}}}"""
const val SAMPLE_CONTRACT = """{"name": "Sample", "type": "integer", "min": 0}"""
const val UNKNOWN_CONTRACT = """{"name": "Sample", "type": "integer", "alias": 1}"""
const val BROKEN_CONTRACT = """{"name": "Broken", "type": "object", "extends": "Missing"}"""
const val SAMPLE_KOTLIN = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.sample

import kotlin.jvm.JvmInline
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class Sample(
    @SerialName("value")
    public val `value`: Int,
) {
    init {
        require(`value` >= 0) { "value: меньше 0" }
    }
}
"""
const val SAMPLE_ENTRY_KOTLIN = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.runtime.json.UiDesignJsonBuilder
import kotlinx.serialization.json.Json

/**
 * Json моделей дизайн-системы: реализации библиотеки уже зарегистрированы, продукт добавляет
 * свои в [configureConsumer] — `component<…>()`, роли шкал, `payload<…>()`. Повтор регистрации —
 * [IllegalArgumentException]; ошибки разбора и записи — `SerializationException`, наследник
 * [IllegalArgumentException].
 */
public object UiDesignJson {
    public operator fun invoke(configureConsumer: UiDesignJsonBuilder.() -> Unit = {}): Json {
        val builder = UiDesignJsonBuilder()
        configureConsumer(builder)
        return builder.build()
    }
}
"""

const val ROLE_PATH = "foundation/tint/Tint.json"
const val ROLE_CONTRACT = """{"name": "Tint", "type": "role", "valueType": "color"}"""
const val SAMPLE_SPEC_KOTLIN = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign

import io.github.nakulov.kotestkit.serialization.withJson
import io.github.nakulov.uidesign.core.sample.Sample
import io.github.nakulov.uidesign.runtime.JsonPayload
import io.kotest.core.spec.style.BehaviorSpec

public class SamplesSpec : BehaviorSpec({
    withJson(
        json = UiDesignJson {
            payload<JsonPayload>()
        },
    ) {
        shouldRoundTripTest<Sample>(resource = "core/sample/samples/min.json")
    }
})
"""

internal fun makeSampleTestOutput(): List<TextFile> {
    return listOf(TextFile(path = "io/github/nakulov/uidesign/SamplesSpec.kt", text = SAMPLE_SPEC_KOTLIN))
}

internal fun makeRoleContracts(): List<TextFile> {
    return listOf(TextFile(path = ROLE_PATH, text = ROLE_CONTRACT))
}

internal fun makeThemeProblems(): List<Problem> {
    return listOf(
        Problem(
            file = "themes/default/Tint.values.json",
            place = "",
            message = "нет имён ролей: ожидается modes[0].values",
        ),
    )
}

internal fun makeGeneratorSchema(): TextFile {
    return TextFile(path = SCHEMA_FILE_NAME, text = "{}")
}

internal fun makeUnknownSchema(): TextFile {
    return TextFile(path = SCHEMA_FILE_NAME, text = UNKNOWN_SCHEMA)
}

internal fun makeGeneratorSections(): Map<String, Set<String>> {
    return mapOf(SCHEMA_SECTION to setOf(Constructs.NAME))
}

internal fun makeSchemaProblems(): List<Problem> {
    return listOf(makeSchemaProblem())
}

internal fun makeSchemaAndReadProblems(): List<Problem> {
    return listOf(makeSchemaProblem()) + makeUnknownProblems()
}

private fun makeSchemaProblem(): Problem {
    return Problem(
        file = SCHEMA_FILE_NAME,
        place = SCHEMA_SECTION,
        message = "генератор не знает «alias»",
    )
}

internal fun makeSampleContracts(): List<TextFile> {
    return listOf(
        TextFile(path = SAMPLE_PATH, text = SAMPLE_CONTRACT),
        TextFile(path = SAMPLE_JSON_PATH, text = SAMPLE_JSON),
    )
}

internal fun makeSampleOutput(): List<TextFile> {
    return listOf(
        TextFile(path = "io/github/nakulov/uidesign/UiDesignJson.kt", text = SAMPLE_ENTRY_KOTLIN),
        TextFile(path = "io/github/nakulov/uidesign/core/sample/Sample.kt", text = SAMPLE_KOTLIN),
    )
}

internal fun makeUnknownContracts(): List<TextFile> {
    return listOf(TextFile(path = SAMPLE_PATH, text = UNKNOWN_CONTRACT))
}

internal fun makeUnknownProblems(): List<Problem> {
    return listOf(
        Problem(
            file = "contracts/$SAMPLE_PATH",
            place = "alias",
            message = "неизвестное поле «alias»",
        ),
    )
}

internal fun makeBrokenContracts(): List<TextFile> {
    return listOf(TextFile(path = "core/broken/Broken.json", text = BROKEN_CONTRACT))
}

internal fun makeBrokenGeneratorProblems(): List<Problem> {
    return listOf(
        Problem(
            file = "contracts/core/broken/Broken.json",
            place = "",
            message = "контракт «Missing» не найден",
        ),
    )
}
