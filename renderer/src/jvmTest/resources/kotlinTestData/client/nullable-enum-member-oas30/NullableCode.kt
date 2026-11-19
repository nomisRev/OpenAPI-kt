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

@Serializable(with = NullableCode.Serializer::class)
public enum class NullableCode(
  public val `value`: Long,
) {
  `300`(300L),
  `600`(600L),
  ;

  internal object Serializer : KSerializer<NullableCode> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("NullableCode", PrimitiveKind.LONG)

    override fun serialize(encoder: Encoder, `value`: NullableCode) {
      encoder.encodeLong(value.value)
    }

    override fun deserialize(decoder: Decoder): NullableCode {
      val value = decoder.decodeLong()
      val member = NullableCode.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""NullableCode has no member with value $value""")
    }
  }
}
