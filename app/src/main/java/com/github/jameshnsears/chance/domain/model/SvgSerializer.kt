package com.github.jameshnsears.chance.domain.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Suppress("MagicNumber")
object SvgSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Svg", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: String,
    ) {
        encoder.encodeString(SvgConverter.escape(value))
    }

    override fun deserialize(decoder: Decoder): String {
        val value = SvgConverter.unescape(decoder.decodeString())
        require(value.length <= SvgConverter.MAX_SVG_LENGTH) {
            "SVG length ${value.length} exceeds maximum allowed ${SvgConverter.MAX_SVG_LENGTH}"
        }
        return value
    }
}
