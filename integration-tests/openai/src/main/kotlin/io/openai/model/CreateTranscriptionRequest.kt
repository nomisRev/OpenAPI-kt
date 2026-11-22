package io.openai.model

import kotlin.Boolean
import kotlin.ByteArray
import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class CreateTranscriptionRequest(
  public val `file`: ByteArray,
  public val model: Model,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val language: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val prompt: String? = null,
  @SerialName("response_format")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val responseFormat: AudioResponseFormat? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val temperature: Double? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val include: List<TranscriptionInclude>? = null,
  @SerialName("timestamp_granularities")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val timestampGranularities: List<TimestampGranularities>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val stream: Optional<Boolean> = Optional.Absent,
  @SerialName("chunking_strategy")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val chunkingStrategy: Optional<ChunkingStrategy> = Optional.Absent,
  @SerialName("known_speaker_names")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val knownSpeakerNames: List<String>? = null,
  @SerialName("known_speaker_references")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val knownSpeakerReferences: List<String>? = null,
) {
  /**
   * Controls how the audio is cut into chunks. When set to `"auto"`, the server first normalizes loudness and then uses voice activity detection (VAD) to choose boundaries. `server_vad` object can be provided to tweak VAD detection parameters manually. If unset, the audio is transcribed as a single block. Required when using `gpt-4o-transcribe-diarize` for inputs longer than 30 seconds. 
   */
  @Serializable(with = ChunkingStrategy.Serializer::class)
  public sealed interface ChunkingStrategy {
    @Serializable
    public enum class Auto(
      public val `value`: String,
    ) : ChunkingStrategy {
      @SerialName("auto")
      Auto("auto"),
      ;
    }

    @Serializable
    @JvmInline
    public value class CaseVadConfig(
      public val `value`: VadConfig,
    ) : ChunkingStrategy

    public object Serializer : KSerializer<ChunkingStrategy> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.openai.model.CreateTranscriptionRequest.ChunkingStrategy", PolymorphicKind.SEALED) {
        element("Auto", Auto.serializer().descriptor)
        element("CaseVadConfig", VadConfig.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): ChunkingStrategy {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> json.decodeCase("CreateTranscriptionRequest.ChunkingStrategy", "Auto", Auto.serializer(), value)
          value is JsonObject -> CaseVadConfig(json.decodeCase("CreateTranscriptionRequest.ChunkingStrategy", "CaseVadConfig", VadConfig.serializer(), value))
          else -> throw UnionSerializationException(value, "expected a string or an object")
        }
      }

      override fun serialize(encoder: Encoder, `value`: ChunkingStrategy) {
        when(value) {
          is Auto -> encoder.encodeSerializableValue(Auto.serializer(), value)
          is CaseVadConfig -> encoder.encodeSerializableValue(VadConfig.serializer(), value.value)
        }
      }
    }
  }

  @Serializable(with = Model.Serializer::class)
  public sealed interface Model {
    public val `value`: String

    @Serializable
    @JvmInline
    public value class CaseString(
      override val `value`: String,
    ) : Model

    @Serializable
    public enum class CaseEnum(
      override val `value`: String,
    ) : Model {
      @SerialName("whisper-1")
      Whisper1("whisper-1"),
      @SerialName("gpt-4o-transcribe")
      Gpt4oTranscribe("gpt-4o-transcribe"),
      @SerialName("gpt-4o-mini-transcribe")
      Gpt4oMiniTranscribe("gpt-4o-mini-transcribe"),
      @SerialName("gpt-4o-mini-transcribe-2025-12-15")
      Gpt4oMiniTranscribe20251215("gpt-4o-mini-transcribe-2025-12-15"),
      @SerialName("gpt-4o-transcribe-diarize")
      Gpt4oTranscribeDiarize("gpt-4o-transcribe-diarize"),
      ;
    }

    public object Serializer : KSerializer<Model> {
      override val descriptor: SerialDescriptor = String.serializer().descriptor

      override fun serialize(encoder: Encoder, `value`: Model) {
        when(value) {
          CaseEnum.Whisper1 -> encoder.encodeString("whisper-1")
          CaseEnum.Gpt4oTranscribe -> encoder.encodeString("gpt-4o-transcribe")
          CaseEnum.Gpt4oMiniTranscribe -> encoder.encodeString("gpt-4o-mini-transcribe")
          CaseEnum.Gpt4oMiniTranscribe20251215 -> encoder.encodeString("gpt-4o-mini-transcribe-2025-12-15")
          CaseEnum.Gpt4oTranscribeDiarize -> encoder.encodeString("gpt-4o-transcribe-diarize")
          is CaseString -> encoder.encodeString(value.value)
        }
      }

      override fun deserialize(decoder: Decoder): Model = when(val value = decoder.decodeString()) {
        "whisper-1" -> CaseEnum.Whisper1
        "gpt-4o-transcribe" -> CaseEnum.Gpt4oTranscribe
        "gpt-4o-mini-transcribe" -> CaseEnum.Gpt4oMiniTranscribe
        "gpt-4o-mini-transcribe-2025-12-15" -> CaseEnum.Gpt4oMiniTranscribe20251215
        "gpt-4o-transcribe-diarize" -> CaseEnum.Gpt4oTranscribeDiarize
        else -> CaseString(value)
      }
    }
  }

  @Serializable
  public enum class TimestampGranularities(
    public val `value`: String,
  ) {
    @SerialName("word")
    Word("word"),
    @SerialName("segment")
    Segment("segment"),
    ;
  }
}

internal fun admitsCreateTranscriptionRequest_Model_CaseEnum(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, CreateTranscriptionRequest.Model.CaseEnum.serializer().descriptor)
