package io.github.nakulov.uidesign.generator.formatting

import com.pinterest.ktlint.rule.engine.api.Code
import com.pinterest.ktlint.rule.engine.api.EditorConfigDefaults
import com.pinterest.ktlint.rule.engine.api.EditorConfigOverride
import com.pinterest.ktlint.rule.engine.api.KtLintParseException
import com.pinterest.ktlint.rule.engine.api.KtLintRuleEngine
import com.pinterest.ktlint.rule.engine.core.api.AutocorrectDecision
import com.pinterest.ktlint.rule.engine.core.api.RuleId
import com.pinterest.ktlint.rule.engine.core.api.RuleProvider
import com.pinterest.ktlint.rule.engine.core.api.propertyTypes
import com.pinterest.ktlint.ruleset.standard.StandardRuleSetProvider
import com.pinterest.ktlint.ruleset.standard.rules.FunctionSignatureRule
import io.github.nakulov.uidesign.generator.files.TextFile
import java.nio.file.Path
import kotlin.io.path.isRegularFile

private const val MULTILINE_PARAMETERS = 3
private val CLASS_SIGNATURE = RuleId(value = "standard:class-signature")
private val INDENT = RuleId(value = "standard:indent")

// Стиль вывода — `.editorconfig` репозитория. Порога KT-FMT-10 в нём нет, он задан здесь; `class-signature` выключен:
// параметры конструктора столбиком пишет KotlinPoet, а у спек правило переносит супертип.
// Нарушение, которое ktlint не исправляет сам, генерацию не останавливает: его находит detekt.
internal class KtlintFormatter(
    editorConfig: Path,
) : KotlinFormatter {

    private val engine = makeEngine(editorConfig)

    override fun format(files: List<TextFile>): List<TextFile> = files.map { file ->
        file.copy(text = formatText(file))
    }

    // Сначала — только отступы: KotlinPoet сдвигает инициализатор свойства глубже, и ktlint перенёс бы аргументы
    // строки, которая после правки отступа помещается.
    private fun formatText(file: TextFile): String = try {
        val indented = engine.format(Code.fromSnippet(file.text)) { error ->
            if (error.ruleId == INDENT) {
                AutocorrectDecision.ALLOW_AUTOCORRECT
            } else {
                AutocorrectDecision.NO_AUTOCORRECT
            }
        }
        engine.format(Code.fromSnippet(indented)) { _ -> AutocorrectDecision.ALLOW_AUTOCORRECT }
    } catch (exception: KtLintParseException) {
        val message = "${file.path}: вывод генератора не разобран — ${exception.message}"
        throw IllegalStateException(message, exception)
    }

    // Без проверки файла ktlint молча берёт свои настройки.
    private fun makeEngine(editorConfig: Path): KtLintRuleEngine {
        require(editorConfig.isRegularFile()) { "нет файла настроек форматирования: $editorConfig" }
        val providers = StandardRuleSetProvider().getRuleProviders()
            .filterNot { provider -> provider.ruleId == CLASS_SIGNATURE }
            .toSet() + RuleProvider { BlankFirstLineRule() }
        val threshold = FunctionSignatureRule.FORCE_MULTILINE_WHEN_PARAMETER_COUNT_GREATER_OR_EQUAL_THAN_PROPERTY
        return KtLintRuleEngine(
            ruleProviders = providers,
            editorConfigDefaults = EditorConfigDefaults.load(
                path = editorConfig,
                propertyTypes = providers.propertyTypes(),
            ),
            editorConfigOverride = EditorConfigOverride.from(threshold to MULTILINE_PARAMETERS),
        )
    }
}
