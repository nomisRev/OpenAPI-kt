package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
public data class Valid(
  public val carrier: Carrier?,
  public val valid: Valid,
) {
  @Serializable(with = Valid.Serializer::class)
  public enum class Valid(
    public val `value`: Boolean,
  ) {
    True(true),
    ;

    internal object Serializer : KSerializer<Valid> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("Valid", PrimitiveKind.BOOLEAN)

      override fun serialize(encoder: Encoder, `value`: Valid) {
        encoder.encodeBoolean(value.value)
      }

      override fun deserialize(decoder: Decoder): Valid {
        val value = decoder.decodeBoolean()
        val member = Valid.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""Valid has no member with value $value""")
      }
    }
  }
}
