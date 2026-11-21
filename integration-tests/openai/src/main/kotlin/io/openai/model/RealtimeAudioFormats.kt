package io.openai.model

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class RealtimeAudioFormats(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val type: Type? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val rate: Rate? = null,
) {
  @Serializable(with = Rate.Serializer::class)
  public enum class Rate(
    public val `value`: Long,
  ) {
    `24000`(24_000L),
    ;

    internal object Serializer : KSerializer<Rate> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("Rate", PrimitiveKind.LONG)

      override fun serialize(encoder: Encoder, `value`: Rate) {
        encoder.encodeLong(value.value)
      }

      override fun deserialize(decoder: Decoder): Rate {
        val value = decoder.decodeLong()
        val member = Rate.entries.firstOrNull { it.value == value }
        return member ?: throw SerializationException("""Rate has no member with value $value""")
      }
    }
  }

  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("audio/pcm")
    AudioPcm("audio/pcm"),
    @SerialName("audio/pcmu")
    AudioPcmu("audio/pcmu"),
    @SerialName("audio/pcma")
    AudioPcma("audio/pcma"),
    ;
  }
}
