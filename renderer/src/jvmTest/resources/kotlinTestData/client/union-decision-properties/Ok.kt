package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Ok(
  public val success: Success,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val `data`: Optional<String> = Optional.Absent,
) {
  @Serializable(with = Success.Serializer::class)
  public enum class Success(
    public val `value`: Boolean,
  ) {
    True(true),
    ;

    internal object Serializer : KSerializer<Success> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("Success", PrimitiveKind.BOOLEAN)

      override fun serialize(encoder: Encoder, `value`: Success) {
        encoder.encodeBoolean(value.value)
      }

      override fun deserialize(decoder: Decoder): Success {
        val value = decoder.decodeBoolean()
        val member = Success.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""Success has no member with value $value""")
      }
    }
  }
}
