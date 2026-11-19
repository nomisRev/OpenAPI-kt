package io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30

import kotlin.Long
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = PlainCode.Serializer::class)
public enum class PlainCode(
  public val `value`: Long,
) {
  `300`(300L),
  `600`(600L),
  ;

  internal object Serializer : KSerializer<PlainCode> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("PlainCode", PrimitiveKind.LONG)

    override fun serialize(encoder: Encoder, `value`: PlainCode) {
      encoder.encodeLong(value.value)
    }

    override fun deserialize(decoder: Decoder): PlainCode {
      val value = decoder.decodeLong()
      val member = PlainCode.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""PlainCode has no member with value $value""")
    }
  }
}
