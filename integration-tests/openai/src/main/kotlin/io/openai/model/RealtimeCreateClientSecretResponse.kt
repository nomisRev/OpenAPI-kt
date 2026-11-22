package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlin.Long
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
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * Response from creating a session and client secret for the Realtime API.
 *
 */
@Serializable
public data class RealtimeCreateClientSecretResponse(
  public val `value`: String,
  @SerialName("expires_at")
  public val expiresAt: Long,
  public val session: Session,
) {
  /**
   * The session configuration for either a realtime or transcription session.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @JsonClassDiscriminator("type")
  @Serializable
  public sealed interface Session {
    /**
     * A new Realtime session configuration, with an ephemeral key. Default TTL
     * for keys is one minute.
     *
     */
    @SerialName("realtime")
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Realtime(
      @SerialName("client_secret")
      public val clientSecret: ClientSecret,
      @SerialName("output_modalities")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val outputModalities: List<OutputModalities>? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val model: Model? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val instructions: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val audio: Audio? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val include: List<Include>? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val tracing: Optional<Tracing> = Optional.Absent,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val tools: List<Tools>? = null,
      @SerialName("tool_choice")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val toolChoice: ToolChoice? = null,
      @SerialName("max_output_tokens")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val maxOutputTokens: MaxOutputTokens? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val truncation: RealtimeTruncation? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val prompt: Optional<Prompt> = Optional.Absent,
    ) : Session {
      /**
       * Configuration for input and output audio.
       *
       */
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Audio(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val input: Input? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val output: Output? = null,
      ) {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Input(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val format: RealtimeAudioFormats? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val transcription: AudioTranscription? = null,
          @SerialName("noise_reduction")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val noiseReduction: NoiseReduction? = null,
          @SerialName("turn_detection")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val turnDetection: Optional<RealtimeTurnDetection> = Optional.Absent,
        ) {
          /**
           * Configuration for input audio noise reduction. This can be set to `null` to turn off.
           * Noise reduction filters audio added to the input audio buffer before it is sent to VAD and the model.
           * Filtering the audio can improve VAD and turn detection accuracy (reducing false positives) and model performance by improving perception of the input audio.
           *
           */
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class NoiseReduction(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val type: NoiseReductionType? = null,
          )
        }

        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Output(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val format: RealtimeAudioFormats? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val voice: VoiceIdsShared? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val speed: Double? = null,
        )
      }

      /**
       * Ephemeral key returned by the API.
       */
      @Serializable
      public data class ClientSecret(
        public val `value`: String,
        @SerialName("expires_at")
        public val expiresAt: Long,
      )

      @Serializable
      public enum class Include(
        public val `value`: String,
      ) {
        @SerialName("item.input_audio_transcription.logprobs")
        ItemInputAudioTranscriptionLogprobs("item.input_audio_transcription.logprobs"),
        ;
      }

      /**
       * Maximum number of output tokens for a single assistant response,
       * inclusive of tool calls. Provide an integer between 1 and 4096 to
       * limit output tokens, or `inf` for the maximum available tokens for a
       * given model. Defaults to `inf`.
       *
       */
      @Serializable(with = MaxOutputTokens.Serializer::class)
      public sealed interface MaxOutputTokens {
        @Serializable
        @JvmInline
        public value class CaseLong(
          public val `value`: Long,
        ) : MaxOutputTokens

        @Serializable
        public enum class Inf(
          public val `value`: String,
        ) : MaxOutputTokens {
          @SerialName("inf")
          Inf("inf"),
          ;
        }

        public object Serializer : KSerializer<MaxOutputTokens> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.openai.model.RealtimeCreateClientSecretResponse.Session.Realtime.MaxOutputTokens", PolymorphicKind.SEALED) {
            element("CaseLong", Long.serializer().descriptor)
            element("Inf", Inf.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): MaxOutputTokens {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.MaxOutputTokens", "Inf", Inf.serializer(), value)
              value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.MaxOutputTokens", "CaseLong", Long.serializer(), value))
              else -> throw UnionSerializationException(value, "expected a string or a number")
            }
          }

          override fun serialize(encoder: Encoder, `value`: MaxOutputTokens) {
            when(value) {
              is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
              is Inf -> encoder.encodeSerializableValue(Inf.serializer(), value)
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
          @SerialName("gpt-realtime")
          GptRealtime("gpt-realtime"),
          @SerialName("gpt-realtime-1.5")
          GptRealtime15("gpt-realtime-1.5"),
          @SerialName("gpt-realtime-2025-08-28")
          GptRealtime20250828("gpt-realtime-2025-08-28"),
          @SerialName("gpt-4o-realtime-preview")
          Gpt4oRealtimePreview("gpt-4o-realtime-preview"),
          @SerialName("gpt-4o-realtime-preview-2024-10-01")
          Gpt4oRealtimePreview20241001("gpt-4o-realtime-preview-2024-10-01"),
          @SerialName("gpt-4o-realtime-preview-2024-12-17")
          Gpt4oRealtimePreview20241217("gpt-4o-realtime-preview-2024-12-17"),
          @SerialName("gpt-4o-realtime-preview-2025-06-03")
          Gpt4oRealtimePreview20250603("gpt-4o-realtime-preview-2025-06-03"),
          @SerialName("gpt-4o-mini-realtime-preview")
          Gpt4oMiniRealtimePreview("gpt-4o-mini-realtime-preview"),
          @SerialName("gpt-4o-mini-realtime-preview-2024-12-17")
          Gpt4oMiniRealtimePreview20241217("gpt-4o-mini-realtime-preview-2024-12-17"),
          @SerialName("gpt-realtime-mini")
          GptRealtimeMini("gpt-realtime-mini"),
          @SerialName("gpt-realtime-mini-2025-10-06")
          GptRealtimeMini20251006("gpt-realtime-mini-2025-10-06"),
          @SerialName("gpt-realtime-mini-2025-12-15")
          GptRealtimeMini20251215("gpt-realtime-mini-2025-12-15"),
          @SerialName("gpt-audio-1.5")
          GptAudio15("gpt-audio-1.5"),
          @SerialName("gpt-audio-mini")
          GptAudioMini("gpt-audio-mini"),
          @SerialName("gpt-audio-mini-2025-10-06")
          GptAudioMini20251006("gpt-audio-mini-2025-10-06"),
          @SerialName("gpt-audio-mini-2025-12-15")
          GptAudioMini20251215("gpt-audio-mini-2025-12-15"),
          ;
        }

        public object Serializer : KSerializer<Model> {
          override val descriptor: SerialDescriptor = String.serializer().descriptor

          override fun serialize(encoder: Encoder, `value`: Model) {
            when(value) {
              CaseEnum.GptRealtime -> encoder.encodeString("gpt-realtime")
              CaseEnum.GptRealtime15 -> encoder.encodeString("gpt-realtime-1.5")
              CaseEnum.GptRealtime20250828 -> encoder.encodeString("gpt-realtime-2025-08-28")
              CaseEnum.Gpt4oRealtimePreview -> encoder.encodeString("gpt-4o-realtime-preview")
              CaseEnum.Gpt4oRealtimePreview20241001 -> encoder.encodeString("gpt-4o-realtime-preview-2024-10-01")
              CaseEnum.Gpt4oRealtimePreview20241217 -> encoder.encodeString("gpt-4o-realtime-preview-2024-12-17")
              CaseEnum.Gpt4oRealtimePreview20250603 -> encoder.encodeString("gpt-4o-realtime-preview-2025-06-03")
              CaseEnum.Gpt4oMiniRealtimePreview -> encoder.encodeString("gpt-4o-mini-realtime-preview")
              CaseEnum.Gpt4oMiniRealtimePreview20241217 -> encoder.encodeString("gpt-4o-mini-realtime-preview-2024-12-17")
              CaseEnum.GptRealtimeMini -> encoder.encodeString("gpt-realtime-mini")
              CaseEnum.GptRealtimeMini20251006 -> encoder.encodeString("gpt-realtime-mini-2025-10-06")
              CaseEnum.GptRealtimeMini20251215 -> encoder.encodeString("gpt-realtime-mini-2025-12-15")
              CaseEnum.GptAudio15 -> encoder.encodeString("gpt-audio-1.5")
              CaseEnum.GptAudioMini -> encoder.encodeString("gpt-audio-mini")
              CaseEnum.GptAudioMini20251006 -> encoder.encodeString("gpt-audio-mini-2025-10-06")
              CaseEnum.GptAudioMini20251215 -> encoder.encodeString("gpt-audio-mini-2025-12-15")
              is CaseString -> encoder.encodeString(value.value)
            }
          }

          override fun deserialize(decoder: Decoder): Model = when(val value = decoder.decodeString()) {
            "gpt-realtime" -> CaseEnum.GptRealtime
            "gpt-realtime-1.5" -> CaseEnum.GptRealtime15
            "gpt-realtime-2025-08-28" -> CaseEnum.GptRealtime20250828
            "gpt-4o-realtime-preview" -> CaseEnum.Gpt4oRealtimePreview
            "gpt-4o-realtime-preview-2024-10-01" -> CaseEnum.Gpt4oRealtimePreview20241001
            "gpt-4o-realtime-preview-2024-12-17" -> CaseEnum.Gpt4oRealtimePreview20241217
            "gpt-4o-realtime-preview-2025-06-03" -> CaseEnum.Gpt4oRealtimePreview20250603
            "gpt-4o-mini-realtime-preview" -> CaseEnum.Gpt4oMiniRealtimePreview
            "gpt-4o-mini-realtime-preview-2024-12-17" -> CaseEnum.Gpt4oMiniRealtimePreview20241217
            "gpt-realtime-mini" -> CaseEnum.GptRealtimeMini
            "gpt-realtime-mini-2025-10-06" -> CaseEnum.GptRealtimeMini20251006
            "gpt-realtime-mini-2025-12-15" -> CaseEnum.GptRealtimeMini20251215
            "gpt-audio-1.5" -> CaseEnum.GptAudio15
            "gpt-audio-mini" -> CaseEnum.GptAudioMini
            "gpt-audio-mini-2025-10-06" -> CaseEnum.GptAudioMini20251006
            "gpt-audio-mini-2025-12-15" -> CaseEnum.GptAudioMini20251215
            else -> CaseString(value)
          }
        }
      }

      @Serializable
      public enum class OutputModalities(
        public val `value`: String,
      ) {
        @SerialName("text")
        Text("text"),
        @SerialName("audio")
        Audio("audio"),
        ;
      }

      /**
       * How the model chooses tools. Provide one of the string modes or force a specific
       * function/MCP tool.
       *
       */
      @Serializable(with = ToolChoice.Serializer::class)
      public sealed interface ToolChoice {
        @Serializable
        @JvmInline
        public value class CaseToolChoiceOptions(
          public val `value`: ToolChoiceOptions,
        ) : ToolChoice

        @Serializable
        @JvmInline
        public value class CaseToolChoiceFunction(
          public val `value`: ToolChoiceFunction,
        ) : ToolChoice

        @Serializable
        @JvmInline
        public value class CaseToolChoiceMCP(
          public val `value`: ToolChoiceMCP,
        ) : ToolChoice

        public object Serializer : KSerializer<ToolChoice> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.openai.model.RealtimeCreateClientSecretResponse.Session.Realtime.ToolChoice", PolymorphicKind.SEALED) {
            element("CaseToolChoiceOptions", ToolChoiceOptions.serializer().descriptor)
            element("CaseToolChoiceFunction", ToolChoiceFunction.serializer().descriptor)
            element("CaseToolChoiceMCP", ToolChoiceMCP.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): ToolChoice {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> CaseToolChoiceOptions(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.ToolChoice", "CaseToolChoiceOptions", ToolChoiceOptions.serializer(), value))
              value is JsonObject -> when ((value["type"] as? JsonPrimitive)?.takeIf { it.isString }?.content) {
                "function" -> CaseToolChoiceFunction(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.ToolChoice", "CaseToolChoiceFunction", ToolChoiceFunction.serializer(), value))
                "mcp" -> CaseToolChoiceMCP(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.ToolChoice", "CaseToolChoiceMCP", ToolChoiceMCP.serializer(), value))
                else -> throw UnionSerializationException(value, "expected 'type' to be one of [function, mcp]")
              }
              else -> throw UnionSerializationException(value, "expected a string or an object")
            }
          }

          override fun serialize(encoder: Encoder, `value`: ToolChoice) {
            when(value) {
              is CaseToolChoiceOptions -> encoder.encodeSerializableValue(ToolChoiceOptions.serializer(), value.value)
              is CaseToolChoiceFunction -> encoder.encodeSerializableValue(ToolChoiceFunction.serializer(), value.value)
              is CaseToolChoiceMCP -> encoder.encodeSerializableValue(ToolChoiceMCP.serializer(), value.value)
            }
          }
        }
      }

      @Serializable(with = Tools.Serializer::class)
      public sealed interface Tools {
        @Serializable
        @JvmInline
        public value class CaseRealtimeFunctionTool(
          public val `value`: RealtimeFunctionTool,
        ) : Tools

        @Serializable
        @JvmInline
        public value class CaseMCPTool(
          public val `value`: MCPTool,
        ) : Tools

        public object Serializer : KSerializer<Tools> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.openai.model.RealtimeCreateClientSecretResponse.Session.Realtime.Tools", PolymorphicKind.SEALED) {
            element("CaseRealtimeFunctionTool", RealtimeFunctionTool.serializer().descriptor)
            element("CaseMCPTool", MCPTool.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Tools {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
              "server_label" in value -> when {
                admitsMCPTool(value, json, true) -> CaseMCPTool(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tools", "CaseMCPTool", MCPTool.serializer(), value))
                admitsRealtimeFunctionTool(value, json, true) -> CaseRealtimeFunctionTool(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tools", "CaseRealtimeFunctionTool", RealtimeFunctionTool.serializer(), value))
                admitsMCPTool(value, json, false) -> CaseMCPTool(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tools", "CaseMCPTool", MCPTool.serializer(), value))
                admitsRealtimeFunctionTool(value, json, false) -> CaseRealtimeFunctionTool(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tools", "CaseRealtimeFunctionTool", RealtimeFunctionTool.serializer(), value))
                else -> CaseMCPTool(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tools", "CaseMCPTool", MCPTool.serializer(), value))
              }
              else -> when {
                admitsRealtimeFunctionTool(value, json, true) -> CaseRealtimeFunctionTool(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tools", "CaseRealtimeFunctionTool", RealtimeFunctionTool.serializer(), value))
                admitsMCPTool(value, json, true) -> CaseMCPTool(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tools", "CaseMCPTool", MCPTool.serializer(), value))
                admitsRealtimeFunctionTool(value, json, false) -> CaseRealtimeFunctionTool(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tools", "CaseRealtimeFunctionTool", RealtimeFunctionTool.serializer(), value))
                admitsMCPTool(value, json, false) -> CaseMCPTool(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tools", "CaseMCPTool", MCPTool.serializer(), value))
                else -> CaseRealtimeFunctionTool(json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tools", "CaseRealtimeFunctionTool", RealtimeFunctionTool.serializer(), value))
              }
            }
          }

          override fun serialize(encoder: Encoder, `value`: Tools) {
            when(value) {
              is CaseRealtimeFunctionTool -> encoder.encodeSerializableValue(RealtimeFunctionTool.serializer(), value.value)
              is CaseMCPTool -> encoder.encodeSerializableValue(MCPTool.serializer(), value.value)
            }
          }
        }
      }

      /**
       * Realtime API can write session traces to the [Traces Dashboard](/logs?api=traces). Set to null to disable tracing. Once
       * tracing is enabled for a session, the configuration cannot be modified.
       *
       * `auto` will create a trace for the session with default values for the
       * workflow name, group id, and metadata.
       *
       */
      @Serializable(with = Tracing.Serializer::class)
      public sealed interface Tracing {
        @Serializable
        public enum class Auto(
          public val `value`: String,
        ) : Tracing {
          @SerialName("auto")
          Auto("auto"),
          ;
        }

        /**
         * Granular configuration for tracing.
         *
         */
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class TracingConfiguration(
          @SerialName("workflow_name")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val workflowName: String? = null,
          @SerialName("group_id")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val groupId: String? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val metadata: JsonElement? = null,
        ) : Tracing

        public object Serializer : KSerializer<Tracing> {
          @OptIn(
            InternalSerializationApi::class,
            ExperimentalSerializationApi::class,
          )
          override val descriptor: SerialDescriptor =
              buildSerialDescriptor("io.openai.model.RealtimeCreateClientSecretResponse.Session.Realtime.Tracing", PolymorphicKind.SEALED) {
            element("Auto", Auto.serializer().descriptor)
            element("TracingConfiguration", TracingConfiguration.serializer().descriptor)
          }

          override fun deserialize(decoder: Decoder): Tracing {
            val value = decoder.decodeSerializableValue(JsonElement.serializer())
            val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
            return when {
              value is JsonPrimitive && value.isString -> json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tracing", "Auto", Auto.serializer(), value)
              value is JsonObject -> json.decodeCase("RealtimeCreateClientSecretResponse.Session.Realtime.Tracing", "TracingConfiguration", TracingConfiguration.serializer(), value)
              else -> throw UnionSerializationException(value, "expected a string or an object")
            }
          }

          override fun serialize(encoder: Encoder, `value`: Tracing) {
            when(value) {
              is Auto -> encoder.encodeSerializableValue(Auto.serializer(), value)
              is TracingConfiguration -> encoder.encodeSerializableValue(TracingConfiguration.serializer(), value)
            }
          }
        }
      }
    }

    /**
     * A Realtime transcription session configuration object.
     *
     */
    @SerialName("transcription")
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Transcription(
      public val id: String,
      public val `object`: String,
      @SerialName("expires_at")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val expiresAt: Long? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val include: List<Include>? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val audio: Audio? = null,
    ) : Session {
      /**
       * Configuration for input audio for the session.
       *
       */
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Audio(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val input: Input? = null,
      ) {
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Input(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val format: RealtimeAudioFormats? = null,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val transcription: AudioTranscription? = null,
          @SerialName("noise_reduction")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val noiseReduction: NoiseReduction? = null,
          @SerialName("turn_detection")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val turnDetection: TurnDetection? = null,
        ) {
          /**
           * Configuration for input audio noise reduction.
           *
           */
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class NoiseReduction(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val type: NoiseReductionType? = null,
          )

          /**
           * Configuration for turn detection. Can be set to `null` to turn off. Server
           * VAD means that the model will detect the start and end of speech based on
           * audio volume and respond at the end of user speech.
           *
           */
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class TurnDetection(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val type: String? = null,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val threshold: Double? = null,
            @SerialName("prefix_padding_ms")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val prefixPaddingMs: Long? = null,
            @SerialName("silence_duration_ms")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val silenceDurationMs: Long? = null,
          )
        }
      }

      @Serializable
      public enum class Include(
        public val `value`: String,
      ) {
        @SerialName("item.input_audio_transcription.logprobs")
        ItemInputAudioTranscriptionLogprobs("item.input_audio_transcription.logprobs"),
        ;
      }
    }
  }
}

internal fun admitsRealtimeCreateClientSecretResponse_Session_Realtime_Model_CaseEnum(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, RealtimeCreateClientSecretResponse.Session.Realtime.Model.CaseEnum.serializer().descriptor)
