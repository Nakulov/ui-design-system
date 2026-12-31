package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.joinToCode
import io.github.nakulov.uidesign.generator.linking.Documentation
import io.github.nakulov.uidesign.generator.linking.Release

private const val DOCUMENTATION_CLASS = "Documentation"
private const val DESCRIPTION_FORMAT = "description·=·%L"
private const val WRAPPED_DESCRIPTION_FORMAT = "\n⇥description·=·%L,\n⇤"
private const val BEHAVIOR_FORMAT = "behavior·=·%L"
private const val RELEASE_CLASS = "Release"
private const val PLATFORM_CLASS = "Platform"
private const val STATUS_CLASS = "ReleaseStatus"
private const val PLATFORM_FORMAT = "platform·=·%T.%N"
private const val STATUS_FORMAT = "status·=·%T.%N"
private const val VERSION_FORMAT = "version·=·%S"
private const val PART_SEPARATOR = "·+\n"
private const val DOLLAR = "$"
private const val DOLLAR_CODE = "\${'$'}"
private const val MIDDLE_DOT = "·"
private const val MIDDLE_DOT_CODE = "\${'\\u00B7'}"
private const val RAW_QUOTES = "\"\"\""
private const val RAW_QUOTES_CODE = "\${\"\\\"\\\"\\\"\"}"

// Часть описания вместе с отступом, `description = `, кавычками и ` +` помещается в 120 символов (KT-FMT-12). Разрыв —
// после пробела; слово длиннее части остаётся целым.
private val DESCRIPTION_PART = Regex(pattern = "[\\s\\S]{1,88}(?:\\s|$)|\\s*\\S+\\s?")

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
        val parts = getDescriptionParts(description)
        val behavior = documentation.behavior
        // Единственный член аннотации KotlinPoet пишет в одной строке с её именем, и ktlint перенёс бы описание из
        // частей после `=`.
        val format = if (parts.size > 1 && behavior == null) {
            WRAPPED_DESCRIPTION_FORMAT
        } else {
            DESCRIPTION_FORMAT
        }
        val builder = AnnotationSpec.builder(names.getDocumentationClass(DOCUMENTATION_CLASS))
            .addMember(format, parts.joinToCode(separator = PART_SEPARATOR))
        behavior?.let { text -> builder.addMember(BEHAVIOR_FORMAT, getRawString(text)) }
        return builder.build()
    }

    private fun getDescriptionParts(text: String): List<CodeBlock> = DESCRIPTION_PART.findAll(text)
        .map { part -> CodeBlock.of(KotlinNames.STRING_FORMAT, part.value) }
        .toList()

    // В сырой строке `\` не экранирует: `$` и `"""` — вставкой константы; `·` KotlinPoet заменил бы пробелом.
    private fun getRawString(text: String): String {
        val escaped = text.replace(DOLLAR, DOLLAR_CODE)
            .replace(RAW_QUOTES, RAW_QUOTES_CODE)
            .replace(MIDDLE_DOT, MIDDLE_DOT_CODE)
        return "$RAW_QUOTES\n$escaped\n$RAW_QUOTES"
    }

    private fun getRelease(release: Release): AnnotationSpec {
        val platform = CodeBlock.of(
            PLATFORM_FORMAT,
            names.getDocumentationClass(PLATFORM_CLASS),
            KotlinNames.toConstant(release.platform),
        )
        val status = CodeBlock.of(
            STATUS_FORMAT,
            names.getDocumentationClass(STATUS_CLASS),
            KotlinNames.toConstant(release.status),
        )
        val builder = AnnotationSpec.builder(names.getDocumentationClass(RELEASE_CLASS))
        val version = release.version
        // Каждый член аннотации KotlinPoet пишет с новой строки; два аргумента — одной строкой (KT-FMT-11), поэтому
        // без версии член один.
        if (version == null) {
            builder.addMember(listOf(platform, status).joinToCode(separator = KotlinNames.ARGUMENT_SEPARATOR))
        } else {
            builder.addMember(platform)
                .addMember(status)
                .addMember(VERSION_FORMAT, version)
        }
        return builder.build()
    }
}
