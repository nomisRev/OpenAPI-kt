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
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * A schema representing an evaluation run.
 *
 */
@Serializable
public data class EvalRun(
  @Required
  public val `object`: Object = Object.EvalRun,
  public val id: String,
  @SerialName("eval_id")
  public val evalId: String,
  public val status: String,
  public val model: String,
  public val name: String,
  @SerialName("created_at")
  public val createdAt: Long,
  @SerialName("report_url")
  public val reportUrl: String,
  @SerialName("result_counts")
  public val resultCounts: ResultCounts,
  @SerialName("per_model_usage")
  public val perModelUsage: List<PerModelUsage>,
  @SerialName("per_testing_criteria_results")
  public val perTestingCriteriaResults: List<PerTestingCriteriaResults>,
  @SerialName("data_source")
  public val dataSource: DataSource,
  public val metadata: Metadata?,
  public val error: EvalApiError,
) {
  /**
   * Information about the run's data source.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @JsonClassDiscriminator("type")
  @Serializable
  public sealed interface DataSource {
    /**
     * A JsonlRunDataSource object with that specifies a JSONL file that matches the eval 
     *
     */
    @SerialName("jsonl")
    @Serializable
    public data class Jsonl(
      public val source: Source,
    ) : DataSource {
      /**
       * Determines what populates the `item` namespace in the data source.
       */
      @OptIn(ExperimentalSerializationApi::class)
      @JsonClassDiscriminator("type")
      @Serializable
      public sealed interface Source {
        @SerialName("file_content")
        @Serializable
        public data class FileContent(
          public val content: List<Content>,
        ) : Source {
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class Content(
            public val item: JsonElement,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val sample: JsonElement? = null,
          )
        }

        @SerialName("file_id")
        @Serializable
        public data class FileId(
          public val id: String,
        ) : Source
      }
    }

    /**
     * A CompletionsRunDataSource object describing a model sampling configuration.
     *
     */
    @SerialName("completions")
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Completions(
      @SerialName("input_messages")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val inputMessages: InputMessages? = null,
      @SerialName("sampling_params")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val samplingParams: SamplingParams? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val model: String? = null,
      public val source: Source,
    ) : DataSource {
      /**
       * Used when sampling from a model. Dictates the structure of the messages passed into the model. Can either be a reference to a prebuilt trajectory (ie, `item.input_trajectory`), or a template with variable references to the `item` namespace.
       */
      @OptIn(ExperimentalSerializationApi::class)
      @JsonClassDiscriminator("type")
      @Serializable
      public sealed interface InputMessages {
        @SerialName("template")
        @Serializable
        public data class Template(
          public val template: List<Template>,
        ) : InputMessages {
          @Serializable(with = Template.Serializer::class)
          public sealed interface Template {
            /**
             * A message input to the model with a role indicating instruction following
             * hierarchy. Instructions given with the `developer` or `system` role take
             * precedence over instructions given with the `user` role. Messages with the
             * `assistant` role are presumed to have been generated by the model in previous
             * interactions.
             *
             */
            @OptIn(ExperimentalSerializationApi::class)
            @Serializable
            public data class EasyInputMessage(
              public val role: Role,
              public val content: Content,
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val phase: Optional<MessagePhase> = Optional.Absent,
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val type: Type? = null,
            ) : Template {
              /**
               * Text, image, or audio input to the model, used to generate a response.
               * Can also contain previous assistant responses.
               *
               */
              @Serializable(with = Content.Serializer::class)
              public sealed interface Content {
                @Serializable
                @JvmInline
                public value class CaseString(
                  public val `value`: String,
                ) : Content

                @Serializable
                @JvmInline
                public value class CaseInputMessageContentList(
                  public val `value`: InputMessageContentList,
                ) : Content

                public object Serializer : KSerializer<Content> {
                  @OptIn(
                    InternalSerializationApi::class,
                    ExperimentalSerializationApi::class,
                  )
                  override val descriptor: SerialDescriptor =
                      buildSerialDescriptor("io.openai.model.EvalRun.DataSource.Completions.InputMessages.Template.Template.EasyInputMessage.Content", PolymorphicKind.SEALED) {
                    element("CaseString", String.serializer().descriptor)
                    element("CaseInputMessageContentList", InputMessageContentList.serializer().descriptor)
                  }

                  override fun deserialize(decoder: Decoder): Content {
                    val value = decoder.decodeSerializableValue(JsonElement.serializer())
                    val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
                    return when {
                      value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template.EasyInputMessage.Content", "CaseString", String.serializer(), value))
                      value is JsonArray -> CaseInputMessageContentList(json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template.EasyInputMessage.Content", "CaseInputMessageContentList", InputMessageContentList.serializer(), value))
                      else -> throw UnionSerializationException(value, "expected a string or an array")
                    }
                  }

                  override fun serialize(encoder: Encoder, `value`: Content) {
                    when(value) {
                      is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
                      is CaseInputMessageContentList -> encoder.encodeSerializableValue(InputMessageContentList.serializer(), value.value)
                    }
                  }
                }
              }

              @Serializable
              public enum class Role(
                public val `value`: String,
              ) {
                @SerialName("user")
                User("user"),
                @SerialName("assistant")
                Assistant("assistant"),
                @SerialName("system")
                System("system"),
                @SerialName("developer")
                Developer("developer"),
                ;
              }

              @Serializable
              public enum class Type(
                public val `value`: String,
              ) {
                @SerialName("message")
                Message("message"),
                ;
              }
            }

            /**
             * A message input to the model with a role indicating instruction following
             * hierarchy. Instructions given with the `developer` or `system` role take
             * precedence over instructions given with the `user` role. Messages with the
             * `assistant` role are presumed to have been generated by the model in previous
             * interactions.
             *
             */
            @OptIn(ExperimentalSerializationApi::class)
            @Serializable
            public data class EvalItem(
              public val role: Role,
              public val content: EvalItemContent,
              @EncodeDefault(EncodeDefault.Mode.NEVER)
              public val type: Type? = null,
            ) : Template {
              @Serializable
              public enum class Role(
                public val `value`: String,
              ) {
                @SerialName("user")
                User("user"),
                @SerialName("assistant")
                Assistant("assistant"),
                @SerialName("system")
                System("system"),
                @SerialName("developer")
                Developer("developer"),
                ;
              }

              @Serializable
              public enum class Type(
                public val `value`: String,
              ) {
                @SerialName("message")
                Message("message"),
                ;
              }
            }

            public object Serializer : KSerializer<Template> {
              @OptIn(
                InternalSerializationApi::class,
                ExperimentalSerializationApi::class,
              )
              override val descriptor: SerialDescriptor =
                  buildSerialDescriptor("io.openai.model.EvalRun.DataSource.Completions.InputMessages.Template.Template", PolymorphicKind.SEALED) {
                element("EasyInputMessage", EasyInputMessage.serializer().descriptor)
                element("EvalItem", EvalItem.serializer().descriptor)
              }

              override fun deserialize(decoder: Decoder): Template {
                val value = decoder.decodeSerializableValue(JsonElement.serializer())
                val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
                if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
                return when ((value["role"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
                  "user", "assistant", "system", "developer" -> when {
                    "phase" in value -> when {
                      admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage(value, json, true) -> json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template", "EasyInputMessage", EasyInputMessage.serializer(), value)
                      admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EvalItem(value, json, true) -> json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template", "EvalItem", EvalItem.serializer(), value)
                      admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage(value, json, false) -> json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template", "EasyInputMessage", EasyInputMessage.serializer(), value)
                      admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EvalItem(value, json, false) -> json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template", "EvalItem", EvalItem.serializer(), value)
                      else -> json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template", "EasyInputMessage", EasyInputMessage.serializer(), value)
                    }
                    else -> when {
                      admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EvalItem(value, json, true) -> json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template", "EvalItem", EvalItem.serializer(), value)
                      admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage(value, json, true) -> json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template", "EasyInputMessage", EasyInputMessage.serializer(), value)
                      admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EvalItem(value, json, false) -> json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template", "EvalItem", EvalItem.serializer(), value)
                      admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage(value, json, false) -> json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template", "EasyInputMessage", EasyInputMessage.serializer(), value)
                      else -> json.decodeCase("EvalRun.DataSource.Completions.InputMessages.Template.Template", "EvalItem", EvalItem.serializer(), value)
                    }
                  }
                  else -> throw UnionSerializationException(value, "expected 'role' to be one of [user, assistant, system, developer]")
                }
              }

              override fun serialize(encoder: Encoder, `value`: Template) {
                when(value) {
                  is EasyInputMessage -> encoder.encodeSerializableValue(EasyInputMessage.serializer(), value)
                  is EvalItem -> encoder.encodeSerializableValue(EvalItem.serializer(), value)
                }
              }
            }
          }
        }

        @SerialName("item_reference")
        @Serializable
        public data class ItemReference(
          @SerialName("item_reference")
          public val itemReference: String,
        ) : InputMessages
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class SamplingParams(
        @SerialName("reasoning_effort")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val reasoningEffort: Optional<ReasoningEffort> = Optional.Absent,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val temperature: Double? = null,
        @SerialName("max_completion_tokens")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val maxCompletionTokens: Long? = null,
        @SerialName("top_p")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val topP: Double? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val seed: Long? = null,
        @SerialName("response_format")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val responseFormat: ResponseFormat? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val tools: List<ChatCompletionTool>? = null,
      ) {
        /**
         * An object specifying the format that the model must output.
         *
         * Setting to `{ "type": "json_schema", "json_schema": {...} }` enables
         * Structured Outputs which ensures the model will match your supplied JSON
         * schema. Learn more in the [Structured Outputs
         * guide](/docs/guides/structured-outputs).
         *
         * Setting to `{ "type": "json_object" }` enables the older JSON mode, which
         * ensures the message the model generates is valid JSON. Using `json_schema`
         * is preferred for models that support it.
         *
         */
        @OptIn(ExperimentalSerializationApi::class)
        @JsonClassDiscriminator("type")
        @Serializable
        public sealed interface ResponseFormat {
          @Serializable
          @SerialName("text")
          public data object Text : ResponseFormat

          /**
           * JSON Schema response format. Used to generate structured JSON responses.
           * Learn more about [Structured Outputs](/docs/guides/structured-outputs).
           *
           */
          @SerialName("json_schema")
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class JsonSchema(
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val description: String? = null,
            public val name: String,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val schema: ResponseFormatJsonSchemaSchema? = null,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val strict: Optional<Boolean> = Optional.Absent,
          ) : ResponseFormat

          @Serializable
          @SerialName("json_object")
          public data object JsonObject : ResponseFormat
        }
      }

      /**
       * Determines what populates the `item` namespace in this run's data source.
       */
      @OptIn(ExperimentalSerializationApi::class)
      @JsonClassDiscriminator("type")
      @Serializable
      public sealed interface Source {
        @SerialName("file_content")
        @Serializable
        public data class FileContent(
          public val content: List<Content>,
        ) : Source {
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class Content(
            public val item: JsonElement,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val sample: JsonElement? = null,
          )
        }

        @SerialName("file_id")
        @Serializable
        public data class FileId(
          public val id: String,
        ) : Source

        /**
         * A StoredCompletionsRunDataSource configuration describing a set of filters
         *
         */
        @SerialName("stored_completions")
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class StoredCompletions(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val metadata: Optional<Metadata> = Optional.Absent,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val model: Optional<String> = Optional.Absent,
          @SerialName("created_after")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val createdAfter: Optional<Long> = Optional.Absent,
          @SerialName("created_before")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val createdBefore: Optional<Long> = Optional.Absent,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val limit: Optional<Long> = Optional.Absent,
        ) : Source
      }
    }

    /**
     * A ResponsesRunDataSource object describing a model sampling configuration.
     *
     */
    @SerialName("responses")
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Responses(
      @SerialName("input_messages")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val inputMessages: InputMessages? = null,
      @SerialName("sampling_params")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val samplingParams: SamplingParams? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val model: String? = null,
      public val source: Source,
    ) : DataSource {
      /**
       * Used when sampling from a model. Dictates the structure of the messages passed into the model. Can either be a reference to a prebuilt trajectory (ie, `item.input_trajectory`), or a template with variable references to the `item` namespace.
       */
      @OptIn(ExperimentalSerializationApi::class)
      @JsonClassDiscriminator("type")
      @Serializable
      public sealed interface InputMessages {
        @SerialName("template")
        @Serializable
        public data class Template(
          public val template: List<Template>,
        ) : InputMessages {
          @Serializable(with = Template.Serializer::class)
          public sealed interface Template {
            @Serializable
            public data class CaseElse(
              public val role: String,
              public val content: String,
            ) : Template

            @Serializable
            @JvmInline
            public value class CaseEvalItem(
              public val `value`: EvalItem,
            ) : Template

            public object Serializer : KSerializer<Template> {
              @OptIn(
                InternalSerializationApi::class,
                ExperimentalSerializationApi::class,
              )
              override val descriptor: SerialDescriptor =
                  buildSerialDescriptor("io.openai.model.EvalRun.DataSource.Responses.InputMessages.Template.Template", PolymorphicKind.SEALED) {
                element("CaseElse", CaseElse.serializer().descriptor)
                element("CaseEvalItem", EvalItem.serializer().descriptor)
              }

              override fun deserialize(decoder: Decoder): Template {
                val value = decoder.decodeSerializableValue(JsonElement.serializer())
                val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
                return when {
                  value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
                  "type" in value -> when {
                    admitsEvalItem(value, json, true) -> CaseEvalItem(json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseEvalItem", EvalItem.serializer(), value))
                    admitsEvalRun_DataSource_Responses_InputMessages_Template_Template_CaseElse(value, json, true) -> json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseElse", CaseElse.serializer(), value)
                    admitsEvalItem(value, json, false) -> CaseEvalItem(json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseEvalItem", EvalItem.serializer(), value))
                    admitsEvalRun_DataSource_Responses_InputMessages_Template_Template_CaseElse(value, json, false) -> json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseElse", CaseElse.serializer(), value)
                    else -> CaseEvalItem(json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseEvalItem", EvalItem.serializer(), value))
                  }
                  else -> when (val role = value["role"]) {
                    null -> throw UnionSerializationException(value, "expected the key 'role'")
                    else -> when {
                      !(role is JsonPrimitive && role.isString) -> throw UnionSerializationException(value, "expected 'role' to be a string")
                      else -> when (role.content) {
                        "user", "assistant", "system", "developer" -> when {
                          admitsEvalItem(value, json, true) -> CaseEvalItem(json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseEvalItem", EvalItem.serializer(), value))
                          admitsEvalRun_DataSource_Responses_InputMessages_Template_Template_CaseElse(value, json, true) -> json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseElse", CaseElse.serializer(), value)
                          admitsEvalItem(value, json, false) -> CaseEvalItem(json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseEvalItem", EvalItem.serializer(), value))
                          admitsEvalRun_DataSource_Responses_InputMessages_Template_Template_CaseElse(value, json, false) -> json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseElse", CaseElse.serializer(), value)
                          else -> CaseEvalItem(json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseEvalItem", EvalItem.serializer(), value))
                        }
                        else -> when {
                          admitsEvalRun_DataSource_Responses_InputMessages_Template_Template_CaseElse(value, json, true) -> json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseElse", CaseElse.serializer(), value)
                          admitsEvalItem(value, json, true) -> CaseEvalItem(json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseEvalItem", EvalItem.serializer(), value))
                          admitsEvalRun_DataSource_Responses_InputMessages_Template_Template_CaseElse(value, json, false) -> json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseElse", CaseElse.serializer(), value)
                          admitsEvalItem(value, json, false) -> CaseEvalItem(json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseEvalItem", EvalItem.serializer(), value))
                          else -> json.decodeCase("EvalRun.DataSource.Responses.InputMessages.Template.Template", "CaseElse", CaseElse.serializer(), value)
                        }
                      }
                    }
                  }
                }
              }

              override fun serialize(encoder: Encoder, `value`: Template) {
                when(value) {
                  is CaseElse -> encoder.encodeSerializableValue(CaseElse.serializer(), value)
                  is CaseEvalItem -> encoder.encodeSerializableValue(EvalItem.serializer(), value.value)
                }
              }
            }
          }
        }

        @SerialName("item_reference")
        @Serializable
        public data class ItemReference(
          @SerialName("item_reference")
          public val itemReference: String,
        ) : InputMessages
      }

      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class SamplingParams(
        @SerialName("reasoning_effort")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val reasoningEffort: Optional<ReasoningEffort> = Optional.Absent,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val temperature: Double? = null,
        @SerialName("max_completion_tokens")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val maxCompletionTokens: Long? = null,
        @SerialName("top_p")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val topP: Double? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val seed: Long? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val tools: List<Tool>? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val text: Text? = null,
      ) {
        /**
         * Configuration options for a text response from the model. Can be plain
         * text or structured JSON data. Learn more:
         * - [Text inputs and outputs](/docs/guides/text)
         * - [Structured Outputs](/docs/guides/structured-outputs)
         *
         */
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Text(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val format: TextResponseFormatConfiguration? = null,
        )
      }

      /**
       * Determines what populates the `item` namespace in this run's data source.
       */
      @OptIn(ExperimentalSerializationApi::class)
      @JsonClassDiscriminator("type")
      @Serializable
      public sealed interface Source {
        @SerialName("file_content")
        @Serializable
        public data class FileContent(
          public val content: List<Content>,
        ) : Source {
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class Content(
            public val item: JsonElement,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val sample: JsonElement? = null,
          )
        }

        @SerialName("file_id")
        @Serializable
        public data class FileId(
          public val id: String,
        ) : Source

        /**
         * A EvalResponsesSource object describing a run data source configuration.
         *
         */
        @SerialName("responses")
        @OptIn(ExperimentalSerializationApi::class)
        @Serializable
        public data class Responses(
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val metadata: Optional<JsonElement> = Optional.Absent,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val model: Optional<String> = Optional.Absent,
          @SerialName("instructions_search")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val instructionsSearch: Optional<String> = Optional.Absent,
          @SerialName("created_after")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val createdAfter: Optional<Long> = Optional.Absent,
          @SerialName("created_before")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val createdBefore: Optional<Long> = Optional.Absent,
          @SerialName("reasoning_effort")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val reasoningEffort: Optional<ReasoningEffort> = Optional.Absent,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val temperature: Optional<Double> = Optional.Absent,
          @SerialName("top_p")
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val topP: Optional<Double> = Optional.Absent,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val users: Optional<List<String>> = Optional.Absent,
          @EncodeDefault(EncodeDefault.Mode.NEVER)
          public val tools: Optional<List<String>> = Optional.Absent,
        ) : Source
      }
    }
  }

  @Serializable
  public enum class Object(
    public val `value`: String,
  ) {
    @SerialName("eval.run")
    EvalRun("eval.run"),
    ;
  }

  @Serializable
  public data class PerModelUsage(
    @SerialName("model_name")
    public val modelName: String,
    @SerialName("invocation_count")
    public val invocationCount: Long,
    @SerialName("prompt_tokens")
    public val promptTokens: Long,
    @SerialName("completion_tokens")
    public val completionTokens: Long,
    @SerialName("total_tokens")
    public val totalTokens: Long,
    @SerialName("cached_tokens")
    public val cachedTokens: Long,
  )

  @Serializable
  public data class PerTestingCriteriaResults(
    @SerialName("testing_criteria")
    public val testingCriteria: String,
    public val passed: Long,
    public val failed: Long,
  )

  /**
   * Counters summarizing the outcomes of the evaluation run.
   */
  @Serializable
  public data class ResultCounts(
    public val total: Long,
    public val errored: Long,
    public val failed: Long,
    public val passed: Long,
  )
}

internal fun admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["role"]) { property -> admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage_Role(property, json, exact) }
  && admitsRequired(value["content"]) { property -> admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage_Content(property, json, exact) }
  && admitsOptionalEnum(value["phase"], json, exact) { property -> admitsMessagePhase(property, json, exact) }
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage_Type(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "role", "content", "phase", "type" -> true; else -> false } }

internal fun admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage_Content(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonArray -> admitsInputMessageContentList(value, json, exact)
  else -> false
}

internal fun admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage_Role(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, EvalRun.DataSource.Completions.InputMessages.Template.Template.EasyInputMessage.Role.serializer().descriptor)

internal fun admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EasyInputMessage_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, EvalRun.DataSource.Completions.InputMessages.Template.Template.EasyInputMessage.Type.serializer().descriptor)

internal fun admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EvalItem(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["role"]) { property -> admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EvalItem_Role(property, json, exact) }
  && admitsRequired(value["content"]) { property -> admitsEvalItemContent(property, json, exact) }
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EvalItem_Type(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "role", "content", "type" -> true; else -> false } }

internal fun admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EvalItem_Role(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, EvalRun.DataSource.Completions.InputMessages.Template.Template.EvalItem.Role.serializer().descriptor)

internal fun admitsEvalRun_DataSource_Completions_InputMessages_Template_Template_EvalItem_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, EvalRun.DataSource.Completions.InputMessages.Template.Template.EvalItem.Type.serializer().descriptor)

internal fun admitsEvalRun_DataSource_Responses_InputMessages_Template_Template_CaseElse(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["role"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["content"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "role", "content" -> true; else -> false } }
