package io.github.nomisrev.render.test.client.nullable.`enum`.member

import kotlin.Long
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = MaybeCode.Serializer::class)
public enum class MaybeCode(
  public val `value`: Long,
) {
  `300`(300L),
  `600`(600L),
  ;

  internal object Serializer : KSerializer<MaybeCode> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("MaybeCode", PrimitiveKind.LONG)

    override fun serialize(encoder: Encoder, `value`: MaybeCode) {
      encoder.encodeLong(value.value)
    }

    override fun deserialize(decoder: Decoder): MaybeCode {
      val value = decoder.decodeLong()
      val member = MaybeCode.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""MaybeCode has no member with value $value""")
    }
  }
}
