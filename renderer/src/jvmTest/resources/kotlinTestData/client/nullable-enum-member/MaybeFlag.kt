package io.github.nomisrev.render.test.client.nullable.`enum`.member

import kotlin.Boolean
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = MaybeFlag.Serializer::class)
public enum class MaybeFlag(
  public val `value`: Boolean,
) {
  True(true),
  ;

  internal object Serializer : KSerializer<MaybeFlag> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("MaybeFlag", PrimitiveKind.BOOLEAN)

    override fun serialize(encoder: Encoder, `value`: MaybeFlag) {
      encoder.encodeBoolean(value.value)
    }

    override fun deserialize(decoder: Decoder): MaybeFlag {
      val value = decoder.decodeBoolean()
      val member = MaybeFlag.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""MaybeFlag has no member with value $value""")
    }
  }
}
