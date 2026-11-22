package io.openai.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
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
 * A tool that can be used to generate a response.
 *
 */
@Serializable(with = Tool.Serializer::class)
public sealed interface Tool {
  /**
   * Defines a function in your own code the model can choose to call. Learn more about [function calling](https://platform.openai.com/docs/guides/function-calling).
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Function(
    @Required
    public val type: Type = Type.Function,
    public val name: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val description: Optional<String> = Optional.Absent,
    public val parameters: JsonObject?,
    public val strict: Boolean?,
    @SerialName("defer_loading")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val deferLoading: Boolean? = null,
  ) : Tool {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("function")
      Function("function"),
      ;
    }
  }

  /**
   * A tool that searches for relevant content from uploaded files. Learn more about the [file search tool](https://platform.openai.com/docs/guides/tools-file-search).
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class FileSearch(
    @Required
    public val type: Type = Type.FileSearch,
    @SerialName("vector_store_ids")
    public val vectorStoreIds: List<String>,
    @SerialName("max_num_results")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val maxNumResults: Long? = null,
    @SerialName("ranking_options")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val rankingOptions: RankingOptions? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val filters: Optional<Filters> = Optional.Absent,
  ) : Tool {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("file_search")
      FileSearch("file_search"),
      ;
    }
  }

  /**
   * A tool that controls a virtual computer. Learn more about the [computer tool](https://platform.openai.com/docs/guides/tools-computer-use).
   */
  @Serializable
  public data class Computer(
    @Required
    public val type: Type = Type.Computer,
  ) : Tool {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("computer")
      Computer("computer"),
      ;
    }
  }

  /**
   * A tool that controls a virtual computer. Learn more about the [computer tool](https://platform.openai.com/docs/guides/tools-computer-use).
   */
  @Serializable
  public data class ComputerUsePreview(
    @Required
    public val type: Type = Type.ComputerUsePreview,
    public val environment: ComputerEnvironment,
    @SerialName("display_width")
    public val displayWidth: Long,
    @SerialName("display_height")
    public val displayHeight: Long,
  ) : Tool {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("computer_use_preview")
      ComputerUsePreview("computer_use_preview"),
      ;
    }
  }

  /**
   * Search the Internet for sources related to the prompt. Learn more about the
   * [web search tool](/docs/guides/tools-web-search).
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class WebSearchTool(
    @Required
    public val type: Type = Type.WebSearch,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val filters: Optional<Filters> = Optional.Absent,
    @SerialName("user_location")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val userLocation: Optional<WebSearchApproximateLocation> = Optional.Absent,
    @SerialName("search_context_size")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val searchContextSize: SearchContextSize? = null,
  ) : Tool {
    /**
     * Filters for the search.
     *
     */
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Filters(
      @SerialName("allowed_domains")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val allowedDomains: Optional<List<String>> = Optional.Absent,
    )

    @Serializable
    public enum class SearchContextSize(
      public val `value`: String,
    ) {
      @SerialName("low")
      Low("low"),
      @SerialName("medium")
      Medium("medium"),
      @SerialName("high")
      High("high"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("web_search")
      WebSearch("web_search"),
      @SerialName("web_search_2025_08_26")
      WebSearch20250826("web_search_2025_08_26"),
      ;
    }
  }

  /**
   * Give the model access to additional tools via remote Model Context Protocol
   * (MCP) servers. [Learn more about MCP](/docs/guides/tools-remote-mcp).
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Mcp(
    public val type: Type,
    @SerialName("server_label")
    public val serverLabel: String,
    @SerialName("server_url")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val serverUrl: String? = null,
    @SerialName("connector_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val connectorId: ConnectorId? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val authorization: String? = null,
    @SerialName("server_description")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val serverDescription: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val headers: Optional<Map<String, String>> = Optional.Absent,
    @SerialName("allowed_tools")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val allowedTools: Optional<AllowedTools> = Optional.Absent,
    @SerialName("require_approval")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val requireApproval: Optional<RequireApproval> = Optional.Absent,
    @SerialName("defer_loading")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val deferLoading: Boolean? = null,
  ) : Tool {
    /**
     * List of allowed tool names or a filter object.
     *
     */
    @Serializable(with = AllowedTools.Serializer::class)
    public sealed interface AllowedTools {
      @Serializable
      @JvmInline
      public value class CaseStrings(
        public val `value`: List<String>,
      ) : AllowedTools

      @Serializable
      @JvmInline
      public value class CaseMCPToolFilter(
        public val `value`: MCPToolFilter,
      ) : AllowedTools

      public object Serializer : KSerializer<AllowedTools> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.openai.model.Tool.Mcp.AllowedTools", PolymorphicKind.SEALED) {
          element("CaseStrings", ListSerializer(String.serializer()).descriptor)
          element("CaseMCPToolFilter", MCPToolFilter.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): AllowedTools {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonArray -> CaseStrings(json.decodeCase("Tool.Mcp.AllowedTools", "CaseStrings", ListSerializer(String.serializer()), value))
            value is JsonObject -> CaseMCPToolFilter(json.decodeCase("Tool.Mcp.AllowedTools", "CaseMCPToolFilter", MCPToolFilter.serializer(), value))
            else -> throw UnionSerializationException(value, "expected an array or an object")
          }
        }

        override fun serialize(encoder: Encoder, `value`: AllowedTools) {
          when(value) {
            is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
            is CaseMCPToolFilter -> encoder.encodeSerializableValue(MCPToolFilter.serializer(), value.value)
          }
        }
      }
    }

    @Serializable
    public enum class ConnectorId(
      public val `value`: String,
    ) {
      @SerialName("connector_dropbox")
      ConnectorDropbox("connector_dropbox"),
      @SerialName("connector_gmail")
      ConnectorGmail("connector_gmail"),
      @SerialName("connector_googlecalendar")
      ConnectorGooglecalendar("connector_googlecalendar"),
      @SerialName("connector_googledrive")
      ConnectorGoogledrive("connector_googledrive"),
      @SerialName("connector_microsoftteams")
      ConnectorMicrosoftteams("connector_microsoftteams"),
      @SerialName("connector_outlookcalendar")
      ConnectorOutlookcalendar("connector_outlookcalendar"),
      @SerialName("connector_outlookemail")
      ConnectorOutlookemail("connector_outlookemail"),
      @SerialName("connector_sharepoint")
      ConnectorSharepoint("connector_sharepoint"),
      ;
    }

    /**
     * Specify which of the MCP server's tools require approval.
     */
    @Serializable(with = RequireApproval.Serializer::class)
    public sealed interface RequireApproval {
      /**
       * Specify which of the MCP server's tools require approval. Can be
       * `always`, `never`, or a filter object associated with tools
       * that require approval.
       *
       */
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class MCPToolApprovalFilter(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val always: MCPToolFilter? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val never: MCPToolFilter? = null,
      ) : RequireApproval

      @Serializable
      public enum class MCPToolApprovalSetting(
        public val `value`: String,
      ) : RequireApproval {
        @SerialName("always")
        Always("always"),
        @SerialName("never")
        Never("never"),
        ;
      }

      public object Serializer : KSerializer<RequireApproval> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.openai.model.Tool.Mcp.RequireApproval", PolymorphicKind.SEALED) {
          element("MCPToolApprovalFilter", MCPToolApprovalFilter.serializer().descriptor)
          element("MCPToolApprovalSetting", MCPToolApprovalSetting.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): RequireApproval {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonPrimitive && value.isString -> json.decodeCase("Tool.Mcp.RequireApproval", "MCPToolApprovalSetting", MCPToolApprovalSetting.serializer(), value)
            value is JsonObject -> json.decodeCase("Tool.Mcp.RequireApproval", "MCPToolApprovalFilter", MCPToolApprovalFilter.serializer(), value)
            else -> throw UnionSerializationException(value, "expected a string or an object")
          }
        }

        override fun serialize(encoder: Encoder, `value`: RequireApproval) {
          when(value) {
            is MCPToolApprovalFilter -> encoder.encodeSerializableValue(MCPToolApprovalFilter.serializer(), value)
            is MCPToolApprovalSetting -> encoder.encodeSerializableValue(MCPToolApprovalSetting.serializer(), value)
          }
        }
      }
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("mcp")
      Mcp("mcp"),
      ;
    }
  }

  /**
   * A tool that runs Python code to help generate a response to a prompt.
   *
   */
  @Serializable
  public data class CodeInterpreter(
    public val type: Type,
    public val container: Container,
  ) : Tool {
    /**
     * The code interpreter container. Can be a container ID or an object that
     * specifies uploaded file IDs to make available to your code, along with an
     * optional `memory_limit` setting.
     *
     */
    @Serializable(with = Container.Serializer::class)
    public sealed interface Container {
      @Serializable
      @JvmInline
      public value class CaseString(
        public val `value`: String,
      ) : Container

      @Serializable
      @JvmInline
      public value class CaseAutoCodeInterpreterToolParam(
        public val `value`: AutoCodeInterpreterToolParam,
      ) : Container

      public object Serializer : KSerializer<Container> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.openai.model.Tool.CodeInterpreter.Container", PolymorphicKind.SEALED) {
          element("CaseString", String.serializer().descriptor)
          element("CaseAutoCodeInterpreterToolParam", AutoCodeInterpreterToolParam.serializer().descriptor)
        }

        override fun deserialize(decoder: Decoder): Container {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Tool.CodeInterpreter.Container", "CaseString", String.serializer(), value))
            value is JsonObject -> CaseAutoCodeInterpreterToolParam(json.decodeCase("Tool.CodeInterpreter.Container", "CaseAutoCodeInterpreterToolParam", AutoCodeInterpreterToolParam.serializer(), value))
            else -> throw UnionSerializationException(value, "expected a string or an object")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Container) {
          when(value) {
            is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
            is CaseAutoCodeInterpreterToolParam -> encoder.encodeSerializableValue(AutoCodeInterpreterToolParam.serializer(), value.value)
          }
        }
      }
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("code_interpreter")
      CodeInterpreter("code_interpreter"),
      ;
    }
  }

  /**
   * A tool that generates images using the GPT image models.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ImageGeneration(
    public val type: Type,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val model: Model? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val quality: Quality? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val size: Size? = null,
    @SerialName("output_format")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val outputFormat: OutputFormat? = null,
    @SerialName("output_compression")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val outputCompression: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val moderation: Moderation? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val background: Background? = null,
    @SerialName("input_fidelity")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val inputFidelity: Optional<InputFidelity> = Optional.Absent,
    @SerialName("input_image_mask")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val inputImageMask: InputImageMask? = null,
    @SerialName("partial_images")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val partialImages: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val action: ImageGenActionEnum? = null,
  ) : Tool {
    @Serializable
    public enum class Background(
      public val `value`: String,
    ) {
      @SerialName("transparent")
      Transparent("transparent"),
      @SerialName("opaque")
      Opaque("opaque"),
      @SerialName("auto")
      Auto("auto"),
      ;
    }

    /**
     * Optional mask for inpainting. Contains `image_url`
     * (string, optional) and `file_id` (string, optional).
     *
     */
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class InputImageMask(
      @SerialName("image_url")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val imageUrl: String? = null,
      @SerialName("file_id")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val fileId: String? = null,
    )

    @Serializable(with = Model.Serializer::class)
    public sealed interface Model {
      public val `value`: String

      @Serializable
      @JvmInline
      public value class CaseString(
        override val `value`: String,
      ) : Model

      @Serializable
      public enum class GptImage1OrGptImage1MiniOrGptImage15(
        override val `value`: String,
      ) : Model {
        @SerialName("gpt-image-1")
        GptImage1("gpt-image-1"),
        @SerialName("gpt-image-1-mini")
        GptImage1Mini("gpt-image-1-mini"),
        @SerialName("gpt-image-1.5")
        GptImage15("gpt-image-1.5"),
        ;
      }

      public object Serializer : KSerializer<Model> {
        override val descriptor: SerialDescriptor = String.serializer().descriptor

        override fun serialize(encoder: Encoder, `value`: Model) {
          when(value) {
            GptImage1OrGptImage1MiniOrGptImage15.GptImage1 -> encoder.encodeString("gpt-image-1")
            GptImage1OrGptImage1MiniOrGptImage15.GptImage1Mini -> encoder.encodeString("gpt-image-1-mini")
            GptImage1OrGptImage1MiniOrGptImage15.GptImage15 -> encoder.encodeString("gpt-image-1.5")
            is CaseString -> encoder.encodeString(value.value)
          }
        }

        override fun deserialize(decoder: Decoder): Model = when(val value = decoder.decodeString()) {
          "gpt-image-1" -> GptImage1OrGptImage1MiniOrGptImage15.GptImage1
          "gpt-image-1-mini" -> GptImage1OrGptImage1MiniOrGptImage15.GptImage1Mini
          "gpt-image-1.5" -> GptImage1OrGptImage1MiniOrGptImage15.GptImage15
          else -> CaseString(value)
        }
      }
    }

    @Serializable
    public enum class Moderation(
      public val `value`: String,
    ) {
      @SerialName("auto")
      Auto("auto"),
      @SerialName("low")
      Low("low"),
      ;
    }

    @Serializable
    public enum class OutputFormat(
      public val `value`: String,
    ) {
      @SerialName("png")
      Png("png"),
      @SerialName("webp")
      Webp("webp"),
      @SerialName("jpeg")
      Jpeg("jpeg"),
      ;
    }

    @Serializable
    public enum class Quality(
      public val `value`: String,
    ) {
      @SerialName("low")
      Low("low"),
      @SerialName("medium")
      Medium("medium"),
      @SerialName("high")
      High("high"),
      @SerialName("auto")
      Auto("auto"),
      ;
    }

    @Serializable
    public enum class Size(
      public val `value`: String,
    ) {
      `1024x1024`("1024x1024"),
      `1024x1536`("1024x1536"),
      `1536x1024`("1536x1024"),
      @SerialName("auto")
      Auto("auto"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("image_generation")
      ImageGeneration("image_generation"),
      ;
    }
  }

  /**
   * A tool that allows the model to execute shell commands in a local environment.
   */
  @Serializable
  public data class LocalShell(
    @Required
    public val type: Type = Type.LocalShell,
  ) : Tool {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("local_shell")
      LocalShell("local_shell"),
      ;
    }
  }

  /**
   * A tool that allows the model to execute shell commands.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Shell(
    @Required
    public val type: Type = Type.Shell,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val environment: Optional<Environment> = Optional.Absent,
  ) : Tool {
    @OptIn(ExperimentalSerializationApi::class)
    @JsonClassDiscriminator("type")
    @Serializable
    public sealed interface Environment {
      @SerialName("container_auto")
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class ContainerAuto(
        @SerialName("file_ids")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val fileIds: List<String>? = null,
        @SerialName("memory_limit")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val memoryLimit: Optional<ContainerMemoryLimit> = Optional.Absent,
        @SerialName("network_policy")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val networkPolicy: NetworkPolicy? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val skills: List<Skills>? = null,
      ) : Environment {
        /**
         * Network access policy for the container.
         */
        @OptIn(ExperimentalSerializationApi::class)
        @JsonClassDiscriminator("type")
        @Serializable
        public sealed interface NetworkPolicy {
          @Serializable
          @SerialName("disabled")
          public data object Disabled : NetworkPolicy

          @SerialName("allowlist")
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class Allowlist(
            @SerialName("allowed_domains")
            public val allowedDomains: List<String>,
            @SerialName("domain_secrets")
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val domainSecrets: List<ContainerNetworkPolicyDomainSecretParam>? = null,
          ) : NetworkPolicy
        }

        @OptIn(ExperimentalSerializationApi::class)
        @JsonClassDiscriminator("type")
        @Serializable
        public sealed interface Skills {
          @SerialName("skill_reference")
          @OptIn(ExperimentalSerializationApi::class)
          @Serializable
          public data class SkillReference(
            @SerialName("skill_id")
            public val skillId: String,
            @EncodeDefault(EncodeDefault.Mode.NEVER)
            public val version: String? = null,
          ) : Skills

          @SerialName("inline")
          @Serializable
          public data class Inline(
            public val name: String,
            public val description: String,
            public val source: InlineSkillSourceParam,
          ) : Skills
        }
      }

      @SerialName("local")
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Local(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val skills: List<LocalSkillParam>? = null,
      ) : Environment

      @SerialName("container_reference")
      @Serializable
      public data class ContainerReference(
        @SerialName("container_id")
        public val containerId: String,
      ) : Environment
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("shell")
      Shell("shell"),
      ;
    }
  }

  /**
   * A custom tool that processes input using a specified format. Learn more about   [custom tools](/docs/guides/function-calling#custom-tools)
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Custom(
    @Required
    public val type: Type = Type.Custom,
    public val name: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val description: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val format: Format? = null,
    @SerialName("defer_loading")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val deferLoading: Boolean? = null,
  ) : Tool {
    /**
     * The input format for the custom tool. Default is unconstrained text.
     */
    @OptIn(ExperimentalSerializationApi::class)
    @JsonClassDiscriminator("type")
    @Serializable
    public sealed interface Format {
      @Serializable
      @SerialName("text")
      public data object Text : Format

      /**
       * A grammar defined by the user.
       */
      @SerialName("grammar")
      @Serializable
      public data class Grammar(
        public val syntax: GrammarSyntax1,
        public val definition: String,
      ) : Format
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("custom")
      Custom("custom"),
      ;
    }
  }

  /**
   * Groups function/custom tools under a shared namespace.
   */
  @Serializable
  public data class Namespace(
    @Required
    public val type: Type = Type.Namespace,
    public val name: String,
    public val description: String,
    public val tools: List<Tools>,
  ) : Tool {
    /**
     * A function or custom tool that belongs to a namespace.
     */
    @OptIn(ExperimentalSerializationApi::class)
    @JsonClassDiscriminator("type")
    @Serializable
    public sealed interface Tools {
      @SerialName("function")
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Function(
        public val name: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val description: Optional<String> = Optional.Absent,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val parameters: Optional<EmptyModelParam> = Optional.Absent,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val strict: Optional<Boolean> = Optional.Absent,
      ) : Tools

      /**
       * A custom tool that processes input using a specified format. Learn more about   [custom tools](/docs/guides/function-calling#custom-tools)
       */
      @SerialName("custom")
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Custom(
        public val name: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val description: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val format: Format? = null,
        @SerialName("defer_loading")
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val deferLoading: Boolean? = null,
      ) : Tools {
        /**
         * The input format for the custom tool. Default is unconstrained text.
         */
        @OptIn(ExperimentalSerializationApi::class)
        @JsonClassDiscriminator("type")
        @Serializable
        public sealed interface Format {
          @Serializable
          @SerialName("text")
          public data object Text : Format

          /**
           * A grammar defined by the user.
           */
          @SerialName("grammar")
          @Serializable
          public data class Grammar(
            public val syntax: GrammarSyntax1,
            public val definition: String,
          ) : Format
        }
      }
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("namespace")
      Namespace("namespace"),
      ;
    }
  }

  /**
   * Hosted or BYOT tool search configuration for deferred tools.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ToolSearch(
    @Required
    public val type: Type = Type.ToolSearch,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val execution: ToolSearchExecutionType? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val description: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val parameters: Optional<EmptyModelParam> = Optional.Absent,
  ) : Tool {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("tool_search")
      ToolSearch("tool_search"),
      ;
    }
  }

  /**
   * This tool searches the web for relevant results to use in a response. Learn more about the [web search tool](https://platform.openai.com/docs/guides/tools-web-search).
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class WebSearchPreviewTool(
    @Required
    public val type: Type = Type.WebSearchPreview,
    @SerialName("user_location")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val userLocation: Optional<ApproximateLocation> = Optional.Absent,
    @SerialName("search_context_size")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val searchContextSize: SearchContextSize? = null,
    @SerialName("search_content_types")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val searchContentTypes: List<SearchContentType>? = null,
  ) : Tool {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("web_search_preview")
      WebSearchPreview("web_search_preview"),
      @SerialName("web_search_preview_2025_03_11")
      WebSearchPreview20250311("web_search_preview_2025_03_11"),
      ;
    }
  }

  /**
   * Allows the assistant to create, delete, or update files using unified diffs.
   */
  @Serializable
  public data class ApplyPatch(
    @Required
    public val type: Type = Type.ApplyPatch,
  ) : Tool {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("apply_patch")
      ApplyPatch("apply_patch"),
      ;
    }
  }

  public object Serializer : KSerializer<Tool> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.openai.model.Tool", PolymorphicKind.SEALED) {
      element("Function", Function.serializer().descriptor)
      element("FileSearch", FileSearch.serializer().descriptor)
      element("Computer", Computer.serializer().descriptor)
      element("ComputerUsePreview", ComputerUsePreview.serializer().descriptor)
      element("WebSearchTool", WebSearchTool.serializer().descriptor)
      element("Mcp", Mcp.serializer().descriptor)
      element("CodeInterpreter", CodeInterpreter.serializer().descriptor)
      element("ImageGeneration", ImageGeneration.serializer().descriptor)
      element("LocalShell", LocalShell.serializer().descriptor)
      element("Shell", Shell.serializer().descriptor)
      element("Custom", Custom.serializer().descriptor)
      element("Namespace", Namespace.serializer().descriptor)
      element("ToolSearch", ToolSearch.serializer().descriptor)
      element("WebSearchPreviewTool", WebSearchPreviewTool.serializer().descriptor)
      element("ApplyPatch", ApplyPatch.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Tool {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "function" -> json.decodeCase("Tool", "Function", Function.serializer(), value)
        "file_search" -> json.decodeCase("Tool", "FileSearch", FileSearch.serializer(), value)
        "computer" -> json.decodeCase("Tool", "Computer", Computer.serializer(), value)
        "computer_use_preview" -> json.decodeCase("Tool", "ComputerUsePreview", ComputerUsePreview.serializer(), value)
        "web_search", "web_search_2025_08_26" -> json.decodeCase("Tool", "WebSearchTool", WebSearchTool.serializer(), value)
        "mcp" -> json.decodeCase("Tool", "Mcp", Mcp.serializer(), value)
        "code_interpreter" -> json.decodeCase("Tool", "CodeInterpreter", CodeInterpreter.serializer(), value)
        "image_generation" -> json.decodeCase("Tool", "ImageGeneration", ImageGeneration.serializer(), value)
        "local_shell" -> json.decodeCase("Tool", "LocalShell", LocalShell.serializer(), value)
        "shell" -> json.decodeCase("Tool", "Shell", Shell.serializer(), value)
        "custom" -> json.decodeCase("Tool", "Custom", Custom.serializer(), value)
        "namespace" -> json.decodeCase("Tool", "Namespace", Namespace.serializer(), value)
        "tool_search" -> json.decodeCase("Tool", "ToolSearch", ToolSearch.serializer(), value)
        "web_search_preview", "web_search_preview_2025_03_11" -> json.decodeCase("Tool", "WebSearchPreviewTool", WebSearchPreviewTool.serializer(), value)
        "apply_patch" -> json.decodeCase("Tool", "ApplyPatch", ApplyPatch.serializer(), value)
        else -> throw UnionSerializationException(value, "expected 'type' to be one of [function, file_search, computer, computer_use_preview, web_search, web_search_2025_08_26, mcp, code_interpreter, image_generation, local_shell, shell, custom, namespace, tool_search, web_search_preview, web_search_preview_2025_03_11, apply_patch]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Tool) {
      when(value) {
        is Function -> encoder.encodeSerializableValue(Function.serializer(), value)
        is FileSearch -> encoder.encodeSerializableValue(FileSearch.serializer(), value)
        is Computer -> encoder.encodeSerializableValue(Computer.serializer(), value)
        is ComputerUsePreview -> encoder.encodeSerializableValue(ComputerUsePreview.serializer(), value)
        is WebSearchTool -> encoder.encodeSerializableValue(WebSearchTool.serializer(), value)
        is Mcp -> encoder.encodeSerializableValue(Mcp.serializer(), value)
        is CodeInterpreter -> encoder.encodeSerializableValue(CodeInterpreter.serializer(), value)
        is ImageGeneration -> encoder.encodeSerializableValue(ImageGeneration.serializer(), value)
        is LocalShell -> encoder.encodeSerializableValue(LocalShell.serializer(), value)
        is Shell -> encoder.encodeSerializableValue(Shell.serializer(), value)
        is Custom -> encoder.encodeSerializableValue(Custom.serializer(), value)
        is Namespace -> encoder.encodeSerializableValue(Namespace.serializer(), value)
        is ToolSearch -> encoder.encodeSerializableValue(ToolSearch.serializer(), value)
        is WebSearchPreviewTool -> encoder.encodeSerializableValue(WebSearchPreviewTool.serializer(), value)
        is ApplyPatch -> encoder.encodeSerializableValue(ApplyPatch.serializer(), value)
      }
    }
  }
}

internal fun admitsTool(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (value !is JsonObject) return false
  return when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
    "function" -> admitsTool_Function(value, json, exact)
    "file_search" -> admitsTool_FileSearch(value, json, exact)
    "computer" -> admitsTool_Computer(value, json, exact)
    "computer_use_preview" -> admitsTool_ComputerUsePreview(value, json, exact)
    "web_search", "web_search_2025_08_26" -> admitsTool_WebSearchTool(value, json, exact)
    "mcp" -> admitsTool_Mcp(value, json, exact)
    "code_interpreter" -> admitsTool_CodeInterpreter(value, json, exact)
    "image_generation" -> admitsTool_ImageGeneration(value, json, exact)
    "local_shell" -> admitsTool_LocalShell(value, json, exact)
    "shell" -> admitsTool_Shell(value, json, exact)
    "custom" -> admitsTool_Custom(value, json, exact)
    "namespace" -> admitsTool_Namespace(value, json, exact)
    "tool_search" -> admitsTool_ToolSearch(value, json, exact)
    "web_search_preview", "web_search_preview_2025_03_11" -> admitsTool_WebSearchPreviewTool(value, json, exact)
    "apply_patch" -> admitsTool_ApplyPatch(value, json, exact)
    else -> false
  }
}

internal fun admitsTool_Function(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_Function_Type(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["parameters"], json, exact) { property -> property is JsonObject }
  && admitsNullable(value["strict"], json, exact) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["defer_loading"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "name", "description", "parameters", "strict", "defer_loading" -> true; else -> false } }

internal fun admitsTool_Function_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.Function.Type.serializer().descriptor)

internal fun admitsTool_FileSearch(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_FileSearch_Type(property, json, exact) }
  && admitsRequired(value["vector_store_ids"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["max_num_results"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["ranking_options"]) { property -> admitsRankingOptions(property, json, exact) }
  && admitsOptional(value["filters"]) { property -> admitsFilters(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "vector_store_ids", "max_num_results", "ranking_options", "filters" -> true; else -> false } }

internal fun admitsTool_FileSearch_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.FileSearch.Type.serializer().descriptor)

internal fun admitsTool_Computer(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_Computer_Type(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "type" }

internal fun admitsTool_Computer_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.Computer.Type.serializer().descriptor)

internal fun admitsTool_ComputerUsePreview(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_ComputerUsePreview_Type(property, json, exact) }
  && admitsRequired(value["environment"]) { property -> admitsComputerEnvironment(property, json, exact) }
  && admitsRequired(value["display_width"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["display_height"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "environment", "display_width", "display_height" -> true; else -> false } }

internal fun admitsTool_ComputerUsePreview_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.ComputerUsePreview.Type.serializer().descriptor)

internal fun admitsTool_WebSearchTool(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_WebSearchTool_Type(property, json, exact) }
  && admitsOptional(value["filters"]) { property -> admitsTool_WebSearchTool_Filters(property, json, exact) }
  && admitsOptional(value["user_location"]) { property -> admitsWebSearchApproximateLocation(property, json, exact) }
  && admitsOptionalEnum(value["search_context_size"], json, exact) { property -> admitsTool_WebSearchTool_SearchContextSize(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "filters", "user_location", "search_context_size" -> true; else -> false } }

internal fun admitsTool_WebSearchTool_Filters(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["allowed_domains"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "allowed_domains" }

internal fun admitsTool_WebSearchTool_SearchContextSize(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.WebSearchTool.SearchContextSize.serializer().descriptor)

internal fun admitsTool_WebSearchTool_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.WebSearchTool.Type.serializer().descriptor)

internal fun admitsTool_Mcp(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_Mcp_Type(property, json, exact) }
  && admitsRequired(value["server_label"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["server_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["connector_id"], json, exact) { property -> admitsTool_Mcp_ConnectorId(property, json, exact) }
  && admitsOptional(value["authorization"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["server_description"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["headers"]) { property -> (property as? JsonObject)?.values?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["allowed_tools"]) { property -> admitsTool_Mcp_AllowedTools(property, json, exact) }
  && admitsOptional(value["require_approval"]) { property -> admitsTool_Mcp_RequireApproval(property, json, exact) }
  && admitsOptional(value["defer_loading"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "server_label", "server_url", "connector_id", "authorization", "server_description", "headers", "allowed_tools", "require_approval", "defer_loading" -> true; else -> false } }

internal fun admitsTool_Mcp_AllowedTools(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonArray -> (value as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true
  value is JsonObject -> admitsMCPToolFilter(value, json, exact)
  else -> false
}

internal fun admitsTool_Mcp_ConnectorId(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.Mcp.ConnectorId.serializer().descriptor)

internal fun admitsTool_Mcp_RequireApproval(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsTool_Mcp_RequireApproval_MCPToolApprovalSetting(value, json, exact)
  value is JsonObject -> admitsTool_Mcp_RequireApproval_MCPToolApprovalFilter(value, json, exact)
  else -> false
}

internal fun admitsTool_Mcp_RequireApproval_MCPToolApprovalFilter(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["always"]) { property -> admitsMCPToolFilter(property, json, exact) }
  && admitsOptional(value["never"]) { property -> admitsMCPToolFilter(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "always", "never" -> true; else -> false } }

internal fun admitsTool_Mcp_RequireApproval_MCPToolApprovalSetting(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.Mcp.RequireApproval.MCPToolApprovalSetting.serializer().descriptor)

internal fun admitsTool_Mcp_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.Mcp.Type.serializer().descriptor)

internal fun admitsTool_CodeInterpreter(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_CodeInterpreter_Type(property, json, exact) }
  && admitsRequired(value["container"]) { property -> admitsTool_CodeInterpreter_Container(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "container" -> true; else -> false } }

internal fun admitsTool_CodeInterpreter_Container(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonObject -> admitsAutoCodeInterpreterToolParam(value, json, exact)
  else -> false
}

internal fun admitsTool_CodeInterpreter_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.CodeInterpreter.Type.serializer().descriptor)

internal fun admitsTool_ImageGeneration(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_ImageGeneration_Type(property, json, exact) }
  && admitsOptional(value["model"]) { property -> admitsTool_ImageGeneration_Model(property, json, exact) }
  && admitsOptionalEnum(value["quality"], json, exact) { property -> admitsTool_ImageGeneration_Quality(property, json, exact) }
  && admitsOptionalEnum(value["size"], json, exact) { property -> admitsTool_ImageGeneration_Size(property, json, exact) }
  && admitsOptionalEnum(value["output_format"], json, exact) { property -> admitsTool_ImageGeneration_OutputFormat(property, json, exact) }
  && admitsOptional(value["output_compression"]) { property -> admitsLong(property, exact) }
  && admitsOptionalEnum(value["moderation"], json, exact) { property -> admitsTool_ImageGeneration_Moderation(property, json, exact) }
  && admitsOptionalEnum(value["background"], json, exact) { property -> admitsTool_ImageGeneration_Background(property, json, exact) }
  && admitsOptionalEnum(value["input_fidelity"], json, exact) { property -> admitsInputFidelity(property, json, exact) }
  && admitsOptional(value["input_image_mask"]) { property -> admitsTool_ImageGeneration_InputImageMask(property, json, exact) }
  && admitsOptional(value["partial_images"]) { property -> admitsLong(property, exact) }
  && admitsOptionalEnum(value["action"], json, exact) { property -> admitsImageGenActionEnum(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "model", "quality", "size", "output_format", "output_compression", "moderation", "background", "input_fidelity", "input_image_mask", "partial_images", "action" -> true; else -> false } }

internal fun admitsTool_ImageGeneration_Background(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.ImageGeneration.Background.serializer().descriptor)

internal fun admitsTool_ImageGeneration_InputImageMask(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["image_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["file_id"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "image_url", "file_id" -> true; else -> false } }

internal fun admitsTool_ImageGeneration_Model(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsString(value, json, exact)

internal fun admitsTool_ImageGeneration_Model_GptImage1OrGptImage1MiniOrGptImage15(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.ImageGeneration.Model.GptImage1OrGptImage1MiniOrGptImage15.serializer().descriptor)

internal fun admitsTool_ImageGeneration_Moderation(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.ImageGeneration.Moderation.serializer().descriptor)

internal fun admitsTool_ImageGeneration_OutputFormat(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.ImageGeneration.OutputFormat.serializer().descriptor)

internal fun admitsTool_ImageGeneration_Quality(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.ImageGeneration.Quality.serializer().descriptor)

internal fun admitsTool_ImageGeneration_Size(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.ImageGeneration.Size.serializer().descriptor)

internal fun admitsTool_ImageGeneration_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.ImageGeneration.Type.serializer().descriptor)

internal fun admitsTool_LocalShell(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_LocalShell_Type(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "type" }

internal fun admitsTool_LocalShell_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.LocalShell.Type.serializer().descriptor)

internal fun admitsTool_Shell(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_Shell_Type(property, json, exact) }
  && admitsOptional(value["environment"]) { property -> admitsTool_Shell_Environment(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "environment" -> true; else -> false } }

internal fun admitsTool_Shell_Environment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "container_auto" -> admitsTool_Shell_Environment_ContainerAuto(body, json, exact)
    "local" -> admitsTool_Shell_Environment_Local(body, json, exact)
    "container_reference" -> admitsTool_Shell_Environment_ContainerReference(body, json, exact)
    else -> false
  }
}

internal fun admitsTool_Shell_Environment_ContainerAuto(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["file_ids"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptionalEnum(value["memory_limit"], json, exact) { property -> admitsContainerMemoryLimit(property, json, exact) }
  && admitsOptional(value["network_policy"]) { property -> admitsTool_Shell_Environment_ContainerAuto_NetworkPolicy(property, json, exact) }
  && admitsOptional(value["skills"]) { property -> (property as? JsonArray)?.all { item -> admitsTool_Shell_Environment_ContainerAuto_Skills(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "file_ids", "memory_limit", "network_policy", "skills" -> true; else -> false } }

internal fun admitsTool_Shell_Environment_ContainerAuto_NetworkPolicy(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "disabled" -> admitsUnit(body, json)
    "allowlist" -> admitsTool_Shell_Environment_ContainerAuto_NetworkPolicy_Allowlist(body, json, exact)
    else -> false
  }
}

internal fun admitsTool_Shell_Environment_ContainerAuto_NetworkPolicy_Allowlist(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["allowed_domains"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["domain_secrets"]) { property -> (property as? JsonArray)?.all { item -> admitsContainerNetworkPolicyDomainSecretParam(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "allowed_domains", "domain_secrets" -> true; else -> false } }

internal fun admitsTool_Shell_Environment_ContainerAuto_Skills(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "skill_reference" -> admitsTool_Shell_Environment_ContainerAuto_Skills_SkillReference(body, json, exact)
    "inline" -> admitsTool_Shell_Environment_ContainerAuto_Skills_Inline(body, json, exact)
    else -> false
  }
}

internal fun admitsTool_Shell_Environment_ContainerAuto_Skills_SkillReference(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["skill_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["version"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "skill_id", "version" -> true; else -> false } }

internal fun admitsTool_Shell_Environment_ContainerAuto_Skills_Inline(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["source"]) { property -> admitsInlineSkillSourceParam(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "description", "source" -> true; else -> false } }

internal fun admitsTool_Shell_Environment_Local(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["skills"]) { property -> (property as? JsonArray)?.all { item -> admitsLocalSkillParam(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "skills" }

internal fun admitsTool_Shell_Environment_ContainerReference(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["container_id"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "container_id" }

internal fun admitsTool_Shell_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.Shell.Type.serializer().descriptor)

internal fun admitsTool_Custom(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_Custom_Type(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["format"]) { property -> admitsTool_Custom_Format(property, json, exact) }
  && admitsOptional(value["defer_loading"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "name", "description", "format", "defer_loading" -> true; else -> false } }

internal fun admitsTool_Custom_Format(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "text" -> admitsUnit(body, json)
    "grammar" -> admitsTool_Custom_Format_Grammar(body, json, exact)
    else -> false
  }
}

internal fun admitsTool_Custom_Format_Grammar(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["syntax"]) { property -> admitsGrammarSyntax1(property, json, exact) }
  && admitsRequired(value["definition"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "syntax", "definition" -> true; else -> false } }

internal fun admitsTool_Custom_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.Custom.Type.serializer().descriptor)

internal fun admitsTool_Namespace(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_Namespace_Type(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["tools"]) { property -> (property as? JsonArray)?.all { item -> admitsTool_Namespace_Tools(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "type", "name", "description", "tools" -> true; else -> false } }

internal fun admitsTool_Namespace_Tools(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "function" -> admitsTool_Namespace_Tools_Function(body, json, exact)
    "custom" -> admitsTool_Namespace_Tools_Custom(body, json, exact)
    else -> false
  }
}

internal fun admitsTool_Namespace_Tools_Function(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["parameters"]) { property -> admitsEmptyModelParam(property, json, exact) }
  && admitsOptional(value["strict"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "description", "parameters", "strict" -> true; else -> false } }

internal fun admitsTool_Namespace_Tools_Custom(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["format"]) { property -> admitsTool_Namespace_Tools_Custom_Format(property, json, exact) }
  && admitsOptional(value["defer_loading"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "description", "format", "defer_loading" -> true; else -> false } }

internal fun admitsTool_Namespace_Tools_Custom_Format(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "text" -> admitsUnit(body, json)
    "grammar" -> admitsTool_Namespace_Tools_Custom_Format_Grammar(body, json, exact)
    else -> false
  }
}

internal fun admitsTool_Namespace_Tools_Custom_Format_Grammar(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["syntax"]) { property -> admitsGrammarSyntax1(property, json, exact) }
  && admitsRequired(value["definition"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "syntax", "definition" -> true; else -> false } }

internal fun admitsTool_Namespace_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.Namespace.Type.serializer().descriptor)

internal fun admitsTool_ToolSearch(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_ToolSearch_Type(property, json, exact) }
  && admitsOptionalEnum(value["execution"], json, exact) { property -> admitsToolSearchExecutionType(property, json, exact) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["parameters"]) { property -> admitsEmptyModelParam(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "execution", "description", "parameters" -> true; else -> false } }

internal fun admitsTool_ToolSearch_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.ToolSearch.Type.serializer().descriptor)

internal fun admitsTool_WebSearchPreviewTool(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_WebSearchPreviewTool_Type(property, json, exact) }
  && admitsOptional(value["user_location"]) { property -> admitsApproximateLocation(property, json, exact) }
  && admitsOptionalEnum(value["search_context_size"], json, exact) { property -> admitsSearchContextSize(property, json, exact) }
  && admitsOptional(value["search_content_types"]) { property -> (property as? JsonArray)?.all { item -> admitsSearchContentType(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "type", "user_location", "search_context_size", "search_content_types" -> true; else -> false } }

internal fun admitsTool_WebSearchPreviewTool_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.WebSearchPreviewTool.Type.serializer().descriptor)

internal fun admitsTool_ApplyPatch(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsTool_ApplyPatch_Type(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "type" }

internal fun admitsTool_ApplyPatch_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Tool.ApplyPatch.Type.serializer().descriptor)
