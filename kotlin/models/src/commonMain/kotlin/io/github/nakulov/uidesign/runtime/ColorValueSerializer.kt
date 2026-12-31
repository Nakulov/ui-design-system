package io.github.nakulov.uidesign.runtime

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Цвет в JSON — строка `#RRGGBB` или `#RRGGBBAA`: разбирает конструктор [ColorValue], пишет [ColorValue.toHex]. */
public object ColorValueSerializer : KSerializer<ColorValue> {

    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(
        serialName = "io.github.nakulov.uidesign.runtime.ColorValue",
        kind = PrimitiveKind.STRING,
    )

    override fun serialize(encoder: Encoder, value: ColorValue) {
        encoder.encodeString(value.toHex())
    }

    override fun deserialize(decoder: Decoder): ColorValue = ColorValue(hex = decoder.decodeString())
}
