package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Double
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = Ratio.Serializer::class)
public enum class Ratio(
  public val `value`: Double,
) {
  `05`(0.5),
  `15`(1.5),
  ;

  internal object Serializer : KSerializer<Ratio> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Ratio", PrimitiveKind.DOUBLE)

    override fun serialize(encoder: Encoder, `value`: Ratio) {
      encoder.encodeDouble(value.value)
    }

    override fun deserialize(decoder: Decoder): Ratio {
      val value = decoder.decodeDouble()
      val member = Ratio.entries.firstOrNull { it.value == value }
      return member ?: throw SerializationException("""Ratio has no member with value $value""")
    }
  }
}
