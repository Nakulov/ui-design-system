package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.AnnotationSpec
import io.github.nakulov.uidesign.generator.linking.Name

private const val WITH_FORMAT = "with·=·%T::class"

// Аннотации kotlinx.serialization в выводе: ключ JSON — имя из контракта (KT-CLASS-11), свой сериализатор — `with`.
internal class SerialAnnotations(
    private val names: KotlinNames,
) {

    fun getSerialName(name: String): AnnotationSpec = AnnotationSpec.builder(KotlinNames.SERIAL_NAME)
        .addMember(KotlinNames.STRING_FORMAT, name)
        .build()

    fun getSerializable(): AnnotationSpec = AnnotationSpec.builder(KotlinNames.SERIALIZABLE)
        .build()

    fun getSerializableWith(name: Name, variant: String? = null): AnnotationSpec =
        AnnotationSpec.builder(KotlinNames.SERIALIZABLE)
            .addMember(WITH_FORMAT, names.getSerializerName(name, variant))
            .build()
}
