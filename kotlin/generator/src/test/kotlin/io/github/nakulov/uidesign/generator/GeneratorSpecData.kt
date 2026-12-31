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

const val COMPONENT_PATH = "core/component/Component.json"
const val BOX_PATH = "components/box/Box.json"
const val BOX_SAMPLE_PATH = "components/box/samples/min.json"
const val COMPONENT_CONTRACT = """{"name": "Component", "type": "base", "properties": []}"""
const val BOX_CONTRACT = """{"name": "Box", "type": "object", "extends": "core/component/Component",
    "properties": []}"""
const val BOX_SAMPLE_JSON = """{}"""
const val BOX_RENDERERS_KOTLIN = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.components.box.Box
import io.github.nakulov.uidesign.runtime.Interaction

public interface ComponentRenderers {
    @Composable
    public fun Box(
        component: Box,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )

    @Composable
    public fun Other(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )
}

@Composable
public fun ComponentRenderers.Render(
    component: Component,
    modifier: Modifier,
    interactionConsumer: (Interaction) -> Unit,
) {
    val context = ComponentRenderContext(modifier = modifier, interactionConsumer = interactionConsumer)
    when (component) {
        is Box -> RenderBox(component, context)
        else -> RenderOther(component, context)
    }
}

@Composable
private fun ComponentRenderers.RenderBox(component: Box, context: ComponentRenderContext) {
    Box(
        component,
        context.modifier,
        context.interactionConsumer,
    )
}

@Composable
private fun ComponentRenderers.RenderOther(component: Component, context: ComponentRenderContext) {
    Other(
        component,
        context.modifier,
        context.interactionConsumer,
    )
}
"""
const val BOX_RENDER_CONTEXT_KOTLIN = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.runtime.Interaction

internal data class ComponentRenderContext(
    public val modifier: Modifier,
    public val interactionConsumer: (Interaction) -> Unit,
)
"""
const val BOX_SAMPLE_JSON_KOTLIN = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.runtime.JsonPayload
import kotlinx.serialization.json.Json

internal object SampleJson {
    public val json: Json = UiDesignJson {
                payload<JsonPayload>()
            }
}
"""
const val BOX_RENDER_CALLS_KOTLIN = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.runtime.Interaction

internal interface ComponentRenderCalls {
    public fun box(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )

    public fun other(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )
}
"""
const val BOX_RENDERERS_BRIDGE_KOTLIN = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.components.box.Box
import io.github.nakulov.uidesign.runtime.Interaction

internal class ComponentRenderersBridge(
    private val calls: ComponentRenderCalls,
) : ComponentRenderers {
    @Composable
    override fun Box(
        component: Box,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    ) {
        calls.box(
            component,
            modifier,
            interactionConsumer,
        )
    }

    @Composable
    override fun Other(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    ) {
        calls.other(
            component,
            modifier,
            interactionConsumer,
        )
    }
}
"""
const val BOX_RENDERERS_SPEC_KOTLIN = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.ui.Modifier
import io.github.nakulov.kotestkit.`when`
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.then
import io.github.nakulov.kotestkit.withGivens
import io.github.nakulov.uidesign.SampleJson
import io.github.nakulov.uidesign.composeOnce
import io.github.nakulov.uidesign.readSample
import io.github.nakulov.uidesign.runtime.Interaction
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.mockk.mockk
import io.mockk.verifySequence

public class ComponentRenderersSpec : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerRoot

    val json = SampleJson.json
    val modifier: Modifier = object : Modifier.Element {}
    val interactionConsumer = mockk<(Interaction) -> Unit>()
    val calls = mockk<ComponentRenderCalls>(relaxUnitFun = true)
    val renderers = ComponentRenderersBridge(calls)
    val boxConsumer = { component: Component ->
        calls.box(
            component,
            modifier,
            interactionConsumer,
        )
    }

    withGivens(
        nameFn = { case -> "Render: ${'$'}{case.arg1}" },
        case(arg1 = "components/box/samples/min.json", arg2 = boxConsumer),
    ) { resource, callConsumer ->
        val component = json.readSample<Component>(resource)
        `when` {
            composeOnce {
                renderers.Render(
                    component,
                    modifier,
                    interactionConsumer,
                )
            }
            then {
                verifySequence {
                    callConsumer(component)
                }
            }
        }
    }

    given(name = "компонент продукта → Other") {
        val sample = json.readSample<Component>(resource = "components/box/samples/min.json")
        val component = object : Component by sample {}
        `when` {
            composeOnce {
                renderers.Render(
                    component,
                    modifier,
                    interactionConsumer,
                )
            }
            then {
                verifySequence {
                    calls.other(
                        component,
                        modifier,
                        interactionConsumer,
                    )
                }
            }
        }
    }
})
"""

internal fun makeRenderedContracts(): List<TextFile> {
    return listOf(
        TextFile(path = BOX_PATH, text = BOX_CONTRACT),
        TextFile(path = BOX_SAMPLE_PATH, text = BOX_SAMPLE_JSON),
        TextFile(path = COMPONENT_PATH, text = COMPONENT_CONTRACT),
    )
}

internal fun makeRenderersOutput(): List<TextFile> {
    return listOf(
        TextFile(
            path = "io/github/nakulov/uidesign/core/component/ComponentRenderContext.kt",
            text = BOX_RENDER_CONTEXT_KOTLIN,
        ),
        TextFile(
            path = "io/github/nakulov/uidesign/core/component/ComponentRenderers.kt",
            text = BOX_RENDERERS_KOTLIN,
        ),
    )
}

internal fun makeRenderersTestOutput(): List<TextFile> {
    return listOf(
        TextFile(path = "io/github/nakulov/uidesign/SampleJson.kt", text = BOX_SAMPLE_JSON_KOTLIN),
        TextFile(
            path = "io/github/nakulov/uidesign/core/component/ComponentRenderCalls.kt",
            text = BOX_RENDER_CALLS_KOTLIN,
        ),
        TextFile(
            path = "io/github/nakulov/uidesign/core/component/ComponentRenderersBridge.kt",
            text = BOX_RENDERERS_BRIDGE_KOTLIN,
        ),
        TextFile(
            path = "io/github/nakulov/uidesign/core/component/ComponentRenderersSpec.kt",
            text = BOX_RENDERERS_SPEC_KOTLIN,
        ),
    )
}

internal fun makeSampleTestOutput(): List<TextFile> {
    return listOf(TextFile(path = "io/github/nakulov/uidesign/SamplesSpec.kt", text = SAMPLE_SPEC_KOTLIN))
}

internal fun makeFormattedOutput(): List<TextFile> {
    return listOf(TextFile(path = "io/example/Formatted.kt", text = "interface Formatted\n"))
}

internal fun makeFormattedTestOutput(): List<TextFile> {
    return listOf(TextFile(path = "io/example/FormattedSpec.kt", text = "class FormattedSpec\n"))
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
