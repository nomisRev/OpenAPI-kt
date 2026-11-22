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
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class CreateAssistantRequest(
  public val model: Model,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: Optional<String> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val description: Optional<String> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val instructions: Optional<String> = Optional.Absent,
  @SerialName("reasoning_effort")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val reasoningEffort: Optional<ReasoningEffort> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val tools: List<Tools>? = null,
  @SerialName("tool_resources")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val toolResources: Optional<ToolResources> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val metadata: Optional<Metadata> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val temperature: Optional<Double> = Optional.Absent,
  @SerialName("top_p")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val topP: Optional<Double> = Optional.Absent,
  @SerialName("response_format")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val responseFormat: Optional<AssistantsApiResponseFormatOption> = Optional.Absent,
) {
  /**
   * ID of the model to use. You can use the [List models](/docs/api-reference/models/list) API to see all of your available models, or see our [Model overview](/docs/models) for descriptions of them.
   *
   */
  @Serializable(with = Model.Serializer::class)
  public sealed interface Model {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Model

    @Serializable
    @JvmInline
    public value class CaseAssistantSupportedModels(
      public val `value`: AssistantSupportedModels,
    ) : Model

    public object Serializer : KSerializer<Model> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.openai.model.CreateAssistantRequest.Model", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseAssistantSupportedModels", AssistantSupportedModels.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): Model {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        if (!(value is JsonPrimitive && value.isString)) throw UnionSerializationException(value, "expected a string")
        return when (value.content) {
          "gpt-5", "gpt-5-mini", "gpt-5-nano", "gpt-5-2025-08-07", "gpt-5-mini-2025-08-07", "gpt-5-nano-2025-08-07", "gpt-4.1", "gpt-4.1-mini", "gpt-4.1-nano", "gpt-4.1-2025-04-14", "gpt-4.1-mini-2025-04-14", "gpt-4.1-nano-2025-04-14", "o3-mini", "o3-mini-2025-01-31", "o1", "o1-2024-12-17", "gpt-4o", "gpt-4o-2024-11-20", "gpt-4o-2024-08-06", "gpt-4o-2024-05-13", "gpt-4o-mini", "gpt-4o-mini-2024-07-18", "gpt-4.5-preview", "gpt-4.5-preview-2025-02-27", "gpt-4-turbo", "gpt-4-turbo-2024-04-09", "gpt-4-0125-preview", "gpt-4-turbo-preview", "gpt-4-1106-preview", "gpt-4-vision-preview", "gpt-4", "gpt-4-0314", "gpt-4-0613", "gpt-4-32k", "gpt-4-32k-0314", "gpt-4-32k-0613", "gpt-3.5-turbo", "gpt-3.5-turbo-16k", "gpt-3.5-turbo-0613", "gpt-3.5-turbo-1106", "gpt-3.5-turbo-0125", "gpt-3.5-turbo-16k-0613" -> CaseAssistantSupportedModels(json.decodeCase("CreateAssistantRequest.Model", "CaseAssistantSupportedModels", AssistantSupportedModels.serializer(), value))
          else -> CaseString(json.decodeCase("CreateAssistantRequest.Model", "CaseString", String.serializer(), value))
        }
      }

      override fun serialize(encoder: Encoder, `value`: Model) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseAssistantSupportedModels -> encoder.encodeSerializableValue(AssistantSupportedModels.serializer(), value.value)
        }
      }
    }
  }

  /**
   * A set of resources that are used by the assistant's tools. The resources are specific to the type of tool. For example, the `code_interpreter` tool requires a list of file IDs, while the `file_search` tool requires a list of vector store IDs.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ToolResources(
    @SerialName("code_interpreter")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val codeInterpreter: CodeInterpreter? = null,
    @SerialName("file_search")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val fileSearch: FileSearch? = null,
  ) {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class CodeInterpreter(
      @SerialName("file_ids")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val fileIds: List<String>? = null,
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class FileSearch(
      @SerialName("vector_store_ids")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val vectorStoreIds: List<String>? = null,
      @SerialName("vector_stores")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val vectorStores: List<VectorStores>? = null,
    ) {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class VectorStores(
        @SerialName("file_ids")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val fileIds: List<String>? = null,
        @SerialName("chunking_strategy")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val chunkingStrategy: ChunkingStrategy? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val metadata: Optional<Metadata> = Optional.Absent,
      ) {
        /**
         * The chunking strategy used to chunk the file(s). If not set, will use the `auto` strategy.
         */
        @OptIn(ExperimentalSerializationApi::class)
        @JsonClassDiscriminator("type")
        @Serializable
        public sealed interface ChunkingStrategy {
          @Serializable
          @SerialName("auto")
          public data object Auto : ChunkingStrategy

          @SerialName("static")
          @Serializable
          public data class Static(
            @SerialName("max_chunk_size_tokens")
            public val maxChunkSizeTokens: Long,
            @SerialName("chunk_overlap_tokens")
            public val chunkOverlapTokens: Long,
          ) : ChunkingStrategy
        }
      }
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @JsonClassDiscriminator("type")
  @Serializable
  public sealed interface Tools {
    @Serializable
    @SerialName("code_interpreter")
    public data object CodeInterpreter : Tools

    @SerialName("file_search")
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class FileSearch(
      @SerialName("file_search")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val fileSearch: FileSearch? = null,
    ) : Tools {
      /**
       * Overrides for the file search tool.
       */
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class FileSearch(
        @SerialName("max_num_results")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val maxNumResults: Long? = null,
        @SerialName("ranking_options")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val rankingOptions: FileSearchRankingOptions? = null,
      )
    }

    @SerialName("function")
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Function(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val description: String? = null,
      public val name: String,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val parameters: FunctionParameters? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val strict: Optional<Boolean> = Optional.Absent,
    ) : Tools
  }
}
