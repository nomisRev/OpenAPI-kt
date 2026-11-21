package io.openai.model

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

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

  @Serializable(with = Type.Serializer::class)
  public sealed interface Type {
    @Serializable
    public enum class AudioPcm(
      public val `value`: String,
    ) : Type {
      @SerialName("audio/pcm")
      AudioPcm("audio/pcm"),
      ;
    }

    @Serializable
    public enum class AudioPcmu(
      public val `value`: String,
    ) : Type {
      @SerialName("audio/pcmu")
      AudioPcmu("audio/pcmu"),
      ;
    }

    @Serializable
    public enum class AudioPcma(
      public val `value`: String,
    ) : Type {
      @SerialName("audio/pcma")
      AudioPcma("audio/pcma"),
      ;
    }

    public object Serializer : KSerializer<Type> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.openai.model.RealtimeAudioFormats.Type", PolymorphicKind.SEALED) {
        element("AudioPcm", AudioPcm.serializer().descriptor)
        element("AudioPcmu", AudioPcmu.serializer().descriptor)
        element("AudioPcma", AudioPcma.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Type {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
        return when (value.content) {
          "audio/pcm" -> json.decodeFromJsonElement(AudioPcm.serializer(), value)
          "audio/pcmu" -> json.decodeFromJsonElement(AudioPcmu.serializer(), value)
          "audio/pcma" -> json.decodeFromJsonElement(AudioPcma.serializer(), value)
          else -> throw UnionSerializationException(value, "expected one of [audio/pcm, audio/pcmu, audio/pcma]")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Type) {
        when(value) {
          is AudioPcm -> encoder.encodeSerializableValue(AudioPcm.serializer(), value)
          is AudioPcmu -> encoder.encodeSerializableValue(AudioPcmu.serializer(), value)
          is AudioPcma -> encoder.encodeSerializableValue(AudioPcma.serializer(), value)
        }
      }
    }
  }
}
