package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Float
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = Quarter.Serializer::class)
public enum class Quarter(
  public val `value`: Float,
) {
  `025`(0.25f),
  ;

  internal object Serializer : KSerializer<Quarter> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Quarter", PrimitiveKind.FLOAT)

    override fun serialize(encoder: Encoder, `value`: Quarter) {
      encoder.encodeFloat(value.value)
    }

    override fun deserialize(decoder: Decoder): Quarter {
      val value = decoder.decodeFloat()
      val member = Quarter.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""Quarter has no member with value $value""")
    }
  }
}
