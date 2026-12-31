package io.github.nakulov.uidesign.generator.formatting

import com.pinterest.ktlint.rule.engine.core.api.AutocorrectDecision
import com.pinterest.ktlint.rule.engine.core.api.ElementType
import com.pinterest.ktlint.rule.engine.core.api.Rule
import com.pinterest.ktlint.rule.engine.core.api.RuleAutocorrectApproveHandler
import com.pinterest.ktlint.rule.engine.core.api.RuleId
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.com.intellij.psi.impl.source.tree.LeafElement

private const val RULE_ID = "uidesign:blank-first-line"
private const val MESSAGE = "KT-FMT-3: тело класса начинается с пустой строки"
private const val LINE_BREAK = "\n"

// Тело класса, кроме enum, начинается с пустой строки (KT-FMT-3): в наборе ktlint такого правила нет, KotlinPoet
// пустую строку не пишет.
internal class BlankFirstLineRule :
    Rule(ruleId = RuleId(RULE_ID), about = About()),
    RuleAutocorrectApproveHandler {

    override fun beforeVisitChildNodes(
        node: ASTNode,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> AutocorrectDecision,
    ) {
        val space = findFirstBreak(node) ?: return
        val decision = emit(
            space.startOffset,
            MESSAGE,
            /* canBeAutoCorrected = */ true,
        )
        if (decision == AutocorrectDecision.ALLOW_AUTOCORRECT) {
            space.rawReplaceWithText(/* newText = */ "$LINE_BREAK${space.text}")
        }
    }

    // Перенос после `{` без пустой строки; у пустого тела и у enum — null.
    private fun findFirstBreak(node: ASTNode): LeafElement? {
        val isEnum = node.findChildByType(ElementType.ENUM_ENTRY) != null
        if (node.elementType != ElementType.CLASS_BODY || isEnum) return null
        return node.firstChildNode
            .treeNext
            .takeIf { next -> next.treeNext != null && next.isSingleBreak() } as? LeafElement
    }
}

private fun ASTNode.isSingleBreak(): Boolean = text.isBlank() && text.count { char -> char == LINE_BREAK.single() } == 1
