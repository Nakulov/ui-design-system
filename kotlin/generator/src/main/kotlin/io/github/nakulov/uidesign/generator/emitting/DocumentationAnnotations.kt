package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.AnnotationSpec
import io.github.nakulov.uidesign.generator.linking.Documentation
import io.github.nakulov.uidesign.generator.linking.Release

private const val DOCUMENTATION_CLASS = "Documentation"
private const val DESCRIPTION_FORMAT = "description·=·%S"
private const val BEHAVIOR_FORMAT = "behavior·=·%L"
private const val RELEASE_CLASS = "Release"
private const val PLATFORM_CLASS = "Platform"
private const val STATUS_CLASS = "ReleaseStatus"
private const val PLATFORM_FORMAT = "platform·=·%T.%N"
private const val STATUS_FORMAT = "status·=·%T.%N"
private const val VERSION_FORMAT = "version·=·%S"
private const val WORD_FORMAT = "_$0"
private const val DOLLAR = "$"
private const val DOLLAR_CODE = "\${'$'}"
private const val MIDDLE_DOT = "·"
private const val MIDDLE_DOT_CODE = "\${'\\u00B7'}"
private const val RAW_QUOTES = "\"\"\""
private const val RAW_QUOTES_CODE = "\${\"\\\"\\\"\\\"\"}"
private val WORD_START = Regex(pattern = "[A-Z]")

// Документация контракта в выводе — аннотации пакета `runtime.documentation` (format.md, «Типы в коде»). `$` в описании
// экранирует `%S`; поведение — сырая строка: абзацы README читаются в исходнике модели.
internal class DocumentationAnnotations(
    private val names: KotlinNames,
) {

    fun getAnnotations(documentation: Documentation): List<AnnotationSpec> {
        val texts = documentation.description
            ?.let { description -> getDocumentation(description, documentation) }
        val releases = documentation.releases
            .map { release -> getRelease(release) }
        return listOfNotNull(texts) + releases
    }

    private fun getDocumentation(description: String, documentation: Documentation): AnnotationSpec {
        val builder = AnnotationSpec.builder(names.getDocumentationClass(DOCUMENTATION_CLASS))
            .addMember(DESCRIPTION_FORMAT, description)
        documentation.behavior
            ?.let { behavior -> builder.addMember(BEHAVIOR_FORMAT, getRawString(behavior)) }
        return builder.build()
    }

    // В сырой строке `\` не экранирует: `$` и `"""` — вставкой константы; `·` KotlinPoet заменил бы пробелом.
    private fun getRawString(text: String): String {
        val escaped = text.replace(DOLLAR, DOLLAR_CODE)
            .replace(RAW_QUOTES, RAW_QUOTES_CODE)
            .replace(MIDDLE_DOT, MIDDLE_DOT_CODE)
        return "$RAW_QUOTES\n$escaped\n$RAW_QUOTES"
    }

    private fun getRelease(release: Release): AnnotationSpec {
        val builder = AnnotationSpec.builder(names.getDocumentationClass(RELEASE_CLASS))
            .addMember(
                PLATFORM_FORMAT,
                names.getDocumentationClass(PLATFORM_CLASS),
                getConstant(release.platform),
            )
            .addMember(
                STATUS_FORMAT,
                names.getDocumentationClass(STATUS_CLASS),
                getConstant(release.status),
            )
        release.version
            ?.let { version -> builder.addMember(VERSION_FORMAT, version) }
        return builder.build()
    }

    // Имя формата — константа перечисления: `notReleased` → `NOT_RELEASED`.
    private fun getConstant(name: String): String = name.replace(WORD_START, WORD_FORMAT)
        .uppercase()
}
