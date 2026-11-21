package io.openai.model

import kotlin.Boolean
import kotlin.Float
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
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Content item used to generate a response.
 *
 */
@Serializable(with = ItemResource.Serializer::class)
public sealed interface ItemResource {
  /**
   * A message input to the model with a role indicating instruction following
   * hierarchy. Instructions given with the `developer` or `system` role take
   * precedence over instructions given with the `user` role.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class InputMessageResource(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val type: Type? = null,
    public val role: Role,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val status: Status? = null,
    public val content: InputMessageContentList,
    public val id: String,
  ) : ItemResource {
    @Serializable
    public enum class Role(
      public val `value`: String,
    ) {
      @SerialName("user")
      User("user"),
      @SerialName("system")
      System("system"),
      @SerialName("developer")
      Developer("developer"),
      ;
    }

    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("incomplete")
      Incomplete("incomplete"),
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
   * An output message from the model.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class OutputMessage(
    public val id: String,
    public val type: Type,
    public val role: Role,
    public val content: List<OutputMessageContent>,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val phase: Optional<MessagePhase> = Optional.Absent,
    public val status: Status,
  ) : ItemResource {
    @Serializable
    public enum class Role(
      public val `value`: String,
    ) {
      @SerialName("assistant")
      Assistant("assistant"),
      ;
    }

    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("incomplete")
      Incomplete("incomplete"),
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
   * The results of a file search tool call. See the
   * [file search guide](/docs/guides/tools-file-search) for more information.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class FileSearchCall(
    public val id: String,
    public val type: Type,
    public val status: Status,
    public val queries: List<String>,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val results: Optional<List<Results>> = Optional.Absent,
  ) : ItemResource {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Results(
      @SerialName("file_id")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val fileId: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val text: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val filename: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val attributes: Optional<VectorStoreFileAttributes> = Optional.Absent,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val score: Float? = null,
    )

    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("searching")
      Searching("searching"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("incomplete")
      Incomplete("incomplete"),
      @SerialName("failed")
      Failed("failed"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("file_search_call")
      FileSearchCall("file_search_call"),
      ;
    }
  }

  /**
   * A tool call to a computer use tool. See the
   * [computer use guide](/docs/guides/tools-computer-use) for more information.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ComputerCall(
    @Required
    public val type: Type = Type.ComputerCall,
    public val id: String,
    @SerialName("call_id")
    public val callId: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val action: ComputerAction? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val actions: ComputerActionList? = null,
    @SerialName("pending_safety_checks")
    public val pendingSafetyChecks: List<ComputerCallSafetyCheckParam>,
    public val status: Status,
  ) : ItemResource {
    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("incomplete")
      Incomplete("incomplete"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("computer_call")
      ComputerCall("computer_call"),
      ;
    }
  }

  /**
   * The output of a computer tool call.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ComputerCallOutput(
    @Required
    public val type: Type = Type.ComputerCallOutput,
    public val id: String,
    @SerialName("call_id")
    public val callId: String,
    @SerialName("acknowledged_safety_checks")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val acknowledgedSafetyChecks: List<ComputerCallSafetyCheckParam>? = null,
    public val output: ComputerScreenshotImage,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val status: Status? = null,
  ) : ItemResource {
    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("incomplete")
      Incomplete("incomplete"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("computer_call_output")
      ComputerCallOutput("computer_call_output"),
      ;
    }
  }

  /**
   * The results of a web search tool call. See the
   * [web search guide](/docs/guides/tools-web-search) for more information.
   *
   */
  @Serializable
  public data class WebSearchCall(
    public val id: String,
    public val type: Type,
    public val status: Status,
    public val action: Action,
  ) : ItemResource {
    /**
     * An object describing the specific action taken in this web search call.
     * Includes details on how the model used the web (search, open_page, find_in_page).
     *
     */
    @OptIn(ExperimentalSerializationApi::class)
    @JsonClassDiscriminator("type")
    @Serializable
    public sealed interface Action {
      /**
       * Action type "search" - Performs a web search query.
       *
       */
      @SerialName("search")
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Search(
        public val query: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val queries: List<String>? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val sources: List<Sources>? = null,
      ) : Action {
        /**
         * A source used in the search.
         *
         */
        @Serializable
        public data class Sources(
          public val type: Type,
          public val url: String,
        ) {
          @Serializable
          public enum class Type(
            public val `value`: String,
          ) {
            @SerialName("url")
            Url("url"),
            ;
          }
        }
      }

      /**
       * Action type "open_page" - Opens a specific URL from search results.
       *
       */
      @SerialName("open_page")
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class OpenPage(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val url: Optional<String> = Optional.Absent,
      ) : Action

      /**
       * Action type "find_in_page": Searches for a pattern within a loaded page.
       *
       */
      @SerialName("find_in_page")
      @Serializable
      public data class FindInPage(
        public val url: String,
        public val pattern: String,
      ) : Action
    }

    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("searching")
      Searching("searching"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("failed")
      Failed("failed"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("web_search_call")
      WebSearchCall("web_search_call"),
      ;
    }
  }

  /**
   * A tool call to run a function. See the 
   * [function calling guide](/docs/guides/function-calling) for more information.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class FunctionCall(
    public val id: String,
    public val type: Type,
    @SerialName("call_id")
    public val callId: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val namespace: String? = null,
    public val name: String,
    public val arguments: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val status: Status? = null,
  ) : ItemResource {
    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("incomplete")
      Incomplete("incomplete"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("function_call")
      FunctionCall("function_call"),
      ;
    }
  }

  /**
   * The output of a function tool call.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class FunctionCallOutput(
    public val id: String,
    public val type: Type,
    @SerialName("call_id")
    public val callId: String,
    public val output: Output,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val status: Status? = null,
  ) : ItemResource {
    /**
     * The output from the function call generated by your code.
     * Can be a string or an list of output content.
     *
     */
    @Serializable(with = Output.Serializer::class)
    public sealed interface Output {
      @Serializable
      @JvmInline
      public value class CaseString(
        public val `value`: String,
      ) : Output

      @Serializable
      @JvmInline
      public value class CaseFunctionAndCustomToolCallOutputList(
        public val `value`: List<FunctionAndCustomToolCallOutput>,
      ) : Output

      public object Serializer : KSerializer<Output> {
        @OptIn(
          InternalSerializationApi::class,
          ExperimentalSerializationApi::class,
        )
        override val descriptor: SerialDescriptor =
            buildSerialDescriptor("io.openai.model.ItemResource.FunctionCallOutput.Output", PolymorphicKind.SEALED) {
          element("CaseString", String.serializer().descriptor)
          element("CaseFunctionAndCustomToolCallOutputList", ListSerializer(FunctionAndCustomToolCallOutput.serializer()).descriptor)
        }

        override fun deserialize(decoder: Decoder): Output {
          val value = decoder.decodeSerializableValue(JsonElement.serializer())
          val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
          return when {
            value is JsonPrimitive && value.isString -> CaseString(json.decodeFromJsonElement(String.serializer(), value))
            value is JsonArray -> CaseFunctionAndCustomToolCallOutputList(json.decodeFromJsonElement(ListSerializer(FunctionAndCustomToolCallOutput.serializer()), value))
            else -> throw UnionSerializationException(value, "expected a string or an array")
          }
        }

        override fun serialize(encoder: Encoder, `value`: Output) {
          when(value) {
            is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
            is CaseFunctionAndCustomToolCallOutputList -> encoder.encodeSerializableValue(ListSerializer(FunctionAndCustomToolCallOutput.serializer()), value.value)
          }
        }
      }
    }

    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("incomplete")
      Incomplete("incomplete"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("function_call_output")
      FunctionCallOutput("function_call_output"),
      ;
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ToolSearchCall(
    @Required
    public val type: Type = Type.ToolSearchCall,
    public val id: String,
    @SerialName("call_id")
    public val callId: String?,
    public val execution: ToolSearchExecutionType,
    public val arguments: JsonElement,
    public val status: FunctionCallStatus,
    @SerialName("created_by")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val createdBy: String? = null,
  ) : ItemResource {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("tool_search_call")
      ToolSearchCall("tool_search_call"),
      ;
    }
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ToolSearchOutput(
    @Required
    public val type: Type = Type.ToolSearchOutput,
    public val id: String,
    @SerialName("call_id")
    public val callId: String?,
    public val execution: ToolSearchExecutionType,
    public val tools: List<Tool>,
    public val status: FunctionCallOutputStatusEnum,
    @SerialName("created_by")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val createdBy: String? = null,
  ) : ItemResource {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("tool_search_output")
      ToolSearchOutput("tool_search_output"),
      ;
    }
  }

  /**
   * An image generation request made by the model.
   *
   */
  @Serializable
  public data class ImageGenerationCall(
    public val type: Type,
    public val id: String,
    public val status: Status,
    public val result: String?,
  ) : ItemResource {
    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("generating")
      Generating("generating"),
      @SerialName("failed")
      Failed("failed"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("image_generation_call")
      ImageGenerationCall("image_generation_call"),
      ;
    }
  }

  /**
   * A tool call to run code.
   *
   */
  @Serializable
  public data class CodeInterpreterCall(
    @Required
    public val type: Type = Type.CodeInterpreterCall,
    public val id: String,
    public val status: Status,
    @SerialName("container_id")
    public val containerId: String,
    public val code: String?,
    public val outputs: List<Outputs>?,
  ) : ItemResource {
    @OptIn(ExperimentalSerializationApi::class)
    @JsonClassDiscriminator("type")
    @Serializable
    public sealed interface Outputs {
      /**
       * The logs output from the code interpreter.
       */
      @SerialName("logs")
      @Serializable
      public data class Logs(
        public val logs: String,
      ) : Outputs

      /**
       * The image output from the code interpreter.
       */
      @SerialName("image")
      @Serializable
      public data class Image(
        public val url: String,
      ) : Outputs
    }

    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("incomplete")
      Incomplete("incomplete"),
      @SerialName("interpreting")
      Interpreting("interpreting"),
      @SerialName("failed")
      Failed("failed"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("code_interpreter_call")
      CodeInterpreterCall("code_interpreter_call"),
      ;
    }
  }

  /**
   * A tool call to run a command on the local shell.
   *
   */
  @Serializable
  public data class LocalShellCall(
    public val type: Type,
    public val id: String,
    @SerialName("call_id")
    public val callId: String,
    public val action: LocalShellExecAction,
    public val status: Status,
  ) : ItemResource {
    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("incomplete")
      Incomplete("incomplete"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("local_shell_call")
      LocalShellCall("local_shell_call"),
      ;
    }
  }

  /**
   * The output of a local shell tool call.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class LocalShellCallOutput(
    public val type: Type,
    public val id: String,
    public val output: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val status: Optional<Status> = Optional.Absent,
  ) : ItemResource {
    @Serializable
    public enum class Status(
      public val `value`: String,
    ) {
      @SerialName("in_progress")
      InProgress("in_progress"),
      @SerialName("completed")
      Completed("completed"),
      @SerialName("incomplete")
      Incomplete("incomplete"),
      ;
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("local_shell_call_output")
      LocalShellCallOutput("local_shell_call_output"),
      ;
    }
  }

  /**
   * A tool call that executes one or more shell commands in a managed environment.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ShellCall(
    @Required
    public val type: Type = Type.ShellCall,
    public val id: String,
    @SerialName("call_id")
    public val callId: String,
    public val action: FunctionShellAction,
    public val status: LocalShellCallStatus,
    public val environment: Environment?,
    @SerialName("created_by")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val createdBy: String? = null,
  ) : ItemResource {
    @OptIn(ExperimentalSerializationApi::class)
    @JsonClassDiscriminator("type")
    @Serializable
    public sealed interface Environment {
      @Serializable
      @SerialName("local")
      public data object Local : Environment

      /**
       * Represents a container created with /v1/containers.
       */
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
      @SerialName("shell_call")
      ShellCall("shell_call"),
      ;
    }
  }

  /**
   * The output of a shell tool call that was emitted.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ShellCallOutput(
    @Required
    public val type: Type = Type.ShellCallOutput,
    public val id: String,
    @SerialName("call_id")
    public val callId: String,
    public val status: LocalShellCallOutputStatusEnum,
    public val output: List<FunctionShellCallOutputContent>,
    @SerialName("max_output_length")
    public val maxOutputLength: Long?,
    @SerialName("created_by")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val createdBy: String? = null,
  ) : ItemResource {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("shell_call_output")
      ShellCallOutput("shell_call_output"),
      ;
    }
  }

  /**
   * A tool call that applies file diffs by creating, deleting, or updating files.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ApplyPatchCall(
    @Required
    public val type: Type = Type.ApplyPatchCall,
    public val id: String,
    @SerialName("call_id")
    public val callId: String,
    public val status: ApplyPatchCallStatus,
    public val operation: Operation,
    @SerialName("created_by")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val createdBy: String? = null,
  ) : ItemResource {
    /**
     * One of the create_file, delete_file, or update_file operations applied via apply_patch.
     */
    @OptIn(ExperimentalSerializationApi::class)
    @JsonClassDiscriminator("type")
    @Serializable
    public sealed interface Operation {
      /**
       * Instruction describing how to create a file via the apply_patch tool.
       */
      @SerialName("create_file")
      @Serializable
      public data class CreateFile(
        public val path: String,
        public val diff: String,
      ) : Operation

      /**
       * Instruction describing how to delete a file via the apply_patch tool.
       */
      @SerialName("delete_file")
      @Serializable
      public data class DeleteFile(
        public val path: String,
      ) : Operation

      /**
       * Instruction describing how to update a file via the apply_patch tool.
       */
      @SerialName("update_file")
      @Serializable
      public data class UpdateFile(
        public val path: String,
        public val diff: String,
      ) : Operation
    }

    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("apply_patch_call")
      ApplyPatchCall("apply_patch_call"),
      ;
    }
  }

  /**
   * The output emitted by an apply patch tool call.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class ApplyPatchCallOutput(
    @Required
    public val type: Type = Type.ApplyPatchCallOutput,
    public val id: String,
    @SerialName("call_id")
    public val callId: String,
    public val status: ApplyPatchCallOutputStatus,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val output: Optional<String> = Optional.Absent,
    @SerialName("created_by")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val createdBy: String? = null,
  ) : ItemResource {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("apply_patch_call_output")
      ApplyPatchCallOutput("apply_patch_call_output"),
      ;
    }
  }

  /**
   * A list of tools available on an MCP server.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class McpListTools(
    public val type: Type,
    public val id: String,
    @SerialName("server_label")
    public val serverLabel: String,
    public val tools: List<MCPListToolsTool>,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val error: Optional<String> = Optional.Absent,
  ) : ItemResource {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("mcp_list_tools")
      McpListTools("mcp_list_tools"),
      ;
    }
  }

  /**
   * A request for human approval of a tool invocation.
   *
   */
  @Serializable
  public data class McpApprovalRequest(
    public val type: Type,
    public val id: String,
    @SerialName("server_label")
    public val serverLabel: String,
    public val name: String,
    public val arguments: String,
  ) : ItemResource {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("mcp_approval_request")
      McpApprovalRequest("mcp_approval_request"),
      ;
    }
  }

  /**
   * A response to an MCP approval request.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class McpApprovalResponse(
    public val type: Type,
    public val id: String,
    @SerialName("approval_request_id")
    public val approvalRequestId: String,
    public val approve: Boolean,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val reason: Optional<String> = Optional.Absent,
  ) : ItemResource {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("mcp_approval_response")
      McpApprovalResponse("mcp_approval_response"),
      ;
    }
  }

  /**
   * An invocation of a tool on an MCP server.
   *
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class McpCall(
    public val type: Type,
    public val id: String,
    @SerialName("server_label")
    public val serverLabel: String,
    public val name: String,
    public val arguments: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val output: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val error: Optional<String> = Optional.Absent,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val status: MCPToolCallStatus? = null,
    @SerialName("approval_request_id")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val approvalRequestId: Optional<String> = Optional.Absent,
  ) : ItemResource {
    @Serializable
    public enum class Type(
      public val `value`: String,
    ) {
      @SerialName("mcp_call")
      McpCall("mcp_call"),
      ;
    }
  }

  public object Serializer : KSerializer<ItemResource> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.openai.model.ItemResource", PolymorphicKind.SEALED) {
      element("InputMessageResource", InputMessageResource.serializer().descriptor)
      element("OutputMessage", OutputMessage.serializer().descriptor)
      element("FileSearchCall", FileSearchCall.serializer().descriptor)
      element("ComputerCall", ComputerCall.serializer().descriptor)
      element("ComputerCallOutput", ComputerCallOutput.serializer().descriptor)
      element("WebSearchCall", WebSearchCall.serializer().descriptor)
      element("FunctionCall", FunctionCall.serializer().descriptor)
      element("FunctionCallOutput", FunctionCallOutput.serializer().descriptor)
      element("ToolSearchCall", ToolSearchCall.serializer().descriptor)
      element("ToolSearchOutput", ToolSearchOutput.serializer().descriptor)
      element("ImageGenerationCall", ImageGenerationCall.serializer().descriptor)
      element("CodeInterpreterCall", CodeInterpreterCall.serializer().descriptor)
      element("LocalShellCall", LocalShellCall.serializer().descriptor)
      element("LocalShellCallOutput", LocalShellCallOutput.serializer().descriptor)
      element("ShellCall", ShellCall.serializer().descriptor)
      element("ShellCallOutput", ShellCallOutput.serializer().descriptor)
      element("ApplyPatchCall", ApplyPatchCall.serializer().descriptor)
      element("ApplyPatchCallOutput", ApplyPatchCallOutput.serializer().descriptor)
      element("McpListTools", McpListTools.serializer().descriptor)
      element("McpApprovalRequest", McpApprovalRequest.serializer().descriptor)
      element("McpApprovalResponse", McpApprovalResponse.serializer().descriptor)
      element("McpCall", McpCall.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): ItemResource {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "type" in value -> when ((value["type"] as? JsonPrimitive)?.content) {
          "message" -> when ((value["role"] as? JsonPrimitive)?.takeIf { it.isString }?.content) {
            "user", "system", "developer" -> json.decodeFromJsonElement(InputMessageResource.serializer(), value)
            "assistant" -> json.decodeFromJsonElement(OutputMessage.serializer(), value)
            else -> throw UnionSerializationException(value, "expected 'role' to be one of [user, system, developer, assistant]")
          }
          "file_search_call" -> json.decodeFromJsonElement(FileSearchCall.serializer(), value)
          "computer_call" -> json.decodeFromJsonElement(ComputerCall.serializer(), value)
          "computer_call_output" -> json.decodeFromJsonElement(ComputerCallOutput.serializer(), value)
          "web_search_call" -> json.decodeFromJsonElement(WebSearchCall.serializer(), value)
          "function_call" -> json.decodeFromJsonElement(FunctionCall.serializer(), value)
          "function_call_output" -> json.decodeFromJsonElement(FunctionCallOutput.serializer(), value)
          "tool_search_call" -> json.decodeFromJsonElement(ToolSearchCall.serializer(), value)
          "tool_search_output" -> json.decodeFromJsonElement(ToolSearchOutput.serializer(), value)
          "image_generation_call" -> json.decodeFromJsonElement(ImageGenerationCall.serializer(), value)
          "code_interpreter_call" -> json.decodeFromJsonElement(CodeInterpreterCall.serializer(), value)
          "local_shell_call" -> json.decodeFromJsonElement(LocalShellCall.serializer(), value)
          "local_shell_call_output" -> json.decodeFromJsonElement(LocalShellCallOutput.serializer(), value)
          "shell_call" -> json.decodeFromJsonElement(ShellCall.serializer(), value)
          "shell_call_output" -> json.decodeFromJsonElement(ShellCallOutput.serializer(), value)
          "apply_patch_call" -> json.decodeFromJsonElement(ApplyPatchCall.serializer(), value)
          "apply_patch_call_output" -> json.decodeFromJsonElement(ApplyPatchCallOutput.serializer(), value)
          "mcp_list_tools" -> json.decodeFromJsonElement(McpListTools.serializer(), value)
          "mcp_approval_request" -> json.decodeFromJsonElement(McpApprovalRequest.serializer(), value)
          "mcp_approval_response" -> json.decodeFromJsonElement(McpApprovalResponse.serializer(), value)
          "mcp_call" -> json.decodeFromJsonElement(McpCall.serializer(), value)
          else -> throw UnionSerializationException(value, "expected 'type' to be one of [message, file_search_call, computer_call, computer_call_output, web_search_call, function_call, function_call_output, tool_search_call, tool_search_output, image_generation_call, code_interpreter_call, local_shell_call, local_shell_call_output, shell_call, shell_call_output, apply_patch_call, apply_patch_call_output, mcp_list_tools, mcp_approval_request, mcp_approval_response, mcp_call]")
        }
        else -> json.decodeFromJsonElement(InputMessageResource.serializer(), value)
      }
    }

    override fun serialize(encoder: Encoder, `value`: ItemResource) {
      when(value) {
        is InputMessageResource -> encoder.encodeSerializableValue(InputMessageResource.serializer(), value)
        is OutputMessage -> encoder.encodeSerializableValue(OutputMessage.serializer(), value)
        is FileSearchCall -> encoder.encodeSerializableValue(FileSearchCall.serializer(), value)
        is ComputerCall -> encoder.encodeSerializableValue(ComputerCall.serializer(), value)
        is ComputerCallOutput -> encoder.encodeSerializableValue(ComputerCallOutput.serializer(), value)
        is WebSearchCall -> encoder.encodeSerializableValue(WebSearchCall.serializer(), value)
        is FunctionCall -> encoder.encodeSerializableValue(FunctionCall.serializer(), value)
        is FunctionCallOutput -> encoder.encodeSerializableValue(FunctionCallOutput.serializer(), value)
        is ToolSearchCall -> encoder.encodeSerializableValue(ToolSearchCall.serializer(), value)
        is ToolSearchOutput -> encoder.encodeSerializableValue(ToolSearchOutput.serializer(), value)
        is ImageGenerationCall -> encoder.encodeSerializableValue(ImageGenerationCall.serializer(), value)
        is CodeInterpreterCall -> encoder.encodeSerializableValue(CodeInterpreterCall.serializer(), value)
        is LocalShellCall -> encoder.encodeSerializableValue(LocalShellCall.serializer(), value)
        is LocalShellCallOutput -> encoder.encodeSerializableValue(LocalShellCallOutput.serializer(), value)
        is ShellCall -> encoder.encodeSerializableValue(ShellCall.serializer(), value)
        is ShellCallOutput -> encoder.encodeSerializableValue(ShellCallOutput.serializer(), value)
        is ApplyPatchCall -> encoder.encodeSerializableValue(ApplyPatchCall.serializer(), value)
        is ApplyPatchCallOutput -> encoder.encodeSerializableValue(ApplyPatchCallOutput.serializer(), value)
        is McpListTools -> encoder.encodeSerializableValue(McpListTools.serializer(), value)
        is McpApprovalRequest -> encoder.encodeSerializableValue(McpApprovalRequest.serializer(), value)
        is McpApprovalResponse -> encoder.encodeSerializableValue(McpApprovalResponse.serializer(), value)
        is McpCall -> encoder.encodeSerializableValue(McpCall.serializer(), value)
      }
    }
  }
}
