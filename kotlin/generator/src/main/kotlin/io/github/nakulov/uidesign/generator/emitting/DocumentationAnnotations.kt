package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.AnnotationSpec
import io.github.nakulov.uidesign.generator.linking.Documentation

private const val DOCUMENTATION_CLASS = "Documentation"
private const val DESCRIPTION_FORMAT = "description·=·%S"

// Документация контракта в выводе — аннотации пакета `runtime.documentation` (format.md, «Типы в коде»); `$` в тексте
// экранирует `%S`.
internal class DocumentationAnnotations(
    private val names: KotlinNames,
) {

    fun getAnnotations(documentation: Documentation): List<AnnotationSpec> = listOfNotNull(
        documentation.description
            ?.let { description -> getDocumentation(description) },
    )

    private fun getDocumentation(description: String): AnnotationSpec =
        AnnotationSpec.builder(names.getDocumentationClass(DOCUMENTATION_CLASS))
            .addMember(DESCRIPTION_FORMAT, description)
            .build()
}
