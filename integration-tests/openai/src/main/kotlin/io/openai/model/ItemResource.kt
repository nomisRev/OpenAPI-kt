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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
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
            value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("ItemResource.FunctionCallOutput.Output", "CaseString", String.serializer(), value))
            value is JsonArray -> CaseFunctionAndCustomToolCallOutputList(json.decodeCase("ItemResource.FunctionCallOutput.Output", "CaseFunctionAndCustomToolCallOutputList", ListSerializer(FunctionAndCustomToolCallOutput.serializer()), value))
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
      fun admitted(exact: Boolean): ItemResource? = when {
        admitsItemResource_InputMessageResource(value, json, exact) -> json.decodeCase("ItemResource", "InputMessageResource", InputMessageResource.serializer(), value)
        admitsItemResource_OutputMessage(value, json, exact) -> json.decodeCase("ItemResource", "OutputMessage", OutputMessage.serializer(), value)
        admitsItemResource_FileSearchCall(value, json, exact) -> json.decodeCase("ItemResource", "FileSearchCall", FileSearchCall.serializer(), value)
        admitsItemResource_ComputerCall(value, json, exact) -> json.decodeCase("ItemResource", "ComputerCall", ComputerCall.serializer(), value)
        admitsItemResource_ComputerCallOutput(value, json, exact) -> json.decodeCase("ItemResource", "ComputerCallOutput", ComputerCallOutput.serializer(), value)
        admitsItemResource_WebSearchCall(value, json, exact) -> json.decodeCase("ItemResource", "WebSearchCall", WebSearchCall.serializer(), value)
        admitsItemResource_FunctionCall(value, json, exact) -> json.decodeCase("ItemResource", "FunctionCall", FunctionCall.serializer(), value)
        admitsItemResource_FunctionCallOutput(value, json, exact) -> json.decodeCase("ItemResource", "FunctionCallOutput", FunctionCallOutput.serializer(), value)
        admitsItemResource_ToolSearchCall(value, json, exact) -> json.decodeCase("ItemResource", "ToolSearchCall", ToolSearchCall.serializer(), value)
        admitsItemResource_ToolSearchOutput(value, json, exact) -> json.decodeCase("ItemResource", "ToolSearchOutput", ToolSearchOutput.serializer(), value)
        admitsItemResource_ImageGenerationCall(value, json, exact) -> json.decodeCase("ItemResource", "ImageGenerationCall", ImageGenerationCall.serializer(), value)
        admitsItemResource_CodeInterpreterCall(value, json, exact) -> json.decodeCase("ItemResource", "CodeInterpreterCall", CodeInterpreterCall.serializer(), value)
        admitsItemResource_LocalShellCall(value, json, exact) -> json.decodeCase("ItemResource", "LocalShellCall", LocalShellCall.serializer(), value)
        admitsItemResource_LocalShellCallOutput(value, json, exact) -> json.decodeCase("ItemResource", "LocalShellCallOutput", LocalShellCallOutput.serializer(), value)
        admitsItemResource_ShellCall(value, json, exact) -> json.decodeCase("ItemResource", "ShellCall", ShellCall.serializer(), value)
        admitsItemResource_ShellCallOutput(value, json, exact) -> json.decodeCase("ItemResource", "ShellCallOutput", ShellCallOutput.serializer(), value)
        admitsItemResource_ApplyPatchCall(value, json, exact) -> json.decodeCase("ItemResource", "ApplyPatchCall", ApplyPatchCall.serializer(), value)
        admitsItemResource_ApplyPatchCallOutput(value, json, exact) -> json.decodeCase("ItemResource", "ApplyPatchCallOutput", ApplyPatchCallOutput.serializer(), value)
        admitsItemResource_McpListTools(value, json, exact) -> json.decodeCase("ItemResource", "McpListTools", McpListTools.serializer(), value)
        admitsItemResource_McpApprovalRequest(value, json, exact) -> json.decodeCase("ItemResource", "McpApprovalRequest", McpApprovalRequest.serializer(), value)
        admitsItemResource_McpApprovalResponse(value, json, exact) -> json.decodeCase("ItemResource", "McpApprovalResponse", McpApprovalResponse.serializer(), value)
        admitsItemResource_McpCall(value, json, exact) -> json.decodeCase("ItemResource", "McpCall", McpCall.serializer(), value)
        else -> null
      }
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "type" in value -> when ((value["type"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
          "message" -> when ((value["role"] as? JsonPrimitive)?.takeIf { it.isString }?.content) {
            "user", "system", "developer" -> json.decodeCase("ItemResource", "InputMessageResource", InputMessageResource.serializer(), value)
            "assistant" -> json.decodeCase("ItemResource", "OutputMessage", OutputMessage.serializer(), value)
            else -> throw UnionSerializationException(value, "expected 'role' to be one of [user, system, developer, assistant]")
          }
          "file_search_call" -> json.decodeCase("ItemResource", "FileSearchCall", FileSearchCall.serializer(), value)
          "computer_call" -> json.decodeCase("ItemResource", "ComputerCall", ComputerCall.serializer(), value)
          "computer_call_output" -> json.decodeCase("ItemResource", "ComputerCallOutput", ComputerCallOutput.serializer(), value)
          "web_search_call" -> json.decodeCase("ItemResource", "WebSearchCall", WebSearchCall.serializer(), value)
          "function_call" -> json.decodeCase("ItemResource", "FunctionCall", FunctionCall.serializer(), value)
          "function_call_output" -> json.decodeCase("ItemResource", "FunctionCallOutput", FunctionCallOutput.serializer(), value)
          "tool_search_call" -> json.decodeCase("ItemResource", "ToolSearchCall", ToolSearchCall.serializer(), value)
          "tool_search_output" -> json.decodeCase("ItemResource", "ToolSearchOutput", ToolSearchOutput.serializer(), value)
          "image_generation_call" -> json.decodeCase("ItemResource", "ImageGenerationCall", ImageGenerationCall.serializer(), value)
          "code_interpreter_call" -> json.decodeCase("ItemResource", "CodeInterpreterCall", CodeInterpreterCall.serializer(), value)
          "local_shell_call" -> json.decodeCase("ItemResource", "LocalShellCall", LocalShellCall.serializer(), value)
          "local_shell_call_output" -> json.decodeCase("ItemResource", "LocalShellCallOutput", LocalShellCallOutput.serializer(), value)
          "shell_call" -> json.decodeCase("ItemResource", "ShellCall", ShellCall.serializer(), value)
          "shell_call_output" -> json.decodeCase("ItemResource", "ShellCallOutput", ShellCallOutput.serializer(), value)
          "apply_patch_call" -> json.decodeCase("ItemResource", "ApplyPatchCall", ApplyPatchCall.serializer(), value)
          "apply_patch_call_output" -> json.decodeCase("ItemResource", "ApplyPatchCallOutput", ApplyPatchCallOutput.serializer(), value)
          "mcp_list_tools" -> json.decodeCase("ItemResource", "McpListTools", McpListTools.serializer(), value)
          "mcp_approval_request" -> json.decodeCase("ItemResource", "McpApprovalRequest", McpApprovalRequest.serializer(), value)
          "mcp_approval_response" -> json.decodeCase("ItemResource", "McpApprovalResponse", McpApprovalResponse.serializer(), value)
          "mcp_call" -> json.decodeCase("ItemResource", "McpCall", McpCall.serializer(), value)
          else -> throw UnionSerializationException(value, "expected 'type' to be one of [message, file_search_call, computer_call, computer_call_output, web_search_call, function_call, function_call_output, tool_search_call, tool_search_output, image_generation_call, code_interpreter_call, local_shell_call, local_shell_call_output, shell_call, shell_call_output, apply_patch_call, apply_patch_call_output, mcp_list_tools, mcp_approval_request, mcp_approval_response, mcp_call]")
        }
        else -> when {
          admitsItemResource_InputMessageResource(value, json, true) -> json.decodeCase("ItemResource", "InputMessageResource", InputMessageResource.serializer(), value)
          else -> admitted(true) ?: when {
            admitsItemResource_InputMessageResource(value, json, false) -> json.decodeCase("ItemResource", "InputMessageResource", InputMessageResource.serializer(), value)
            else -> admitted(false) ?: json.decodeCase("ItemResource", "InputMessageResource", InputMessageResource.serializer(), value)
          }
        }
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

internal fun admitsItemResource_InputMessageResource(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsItemResource_InputMessageResource_Type(property, json, exact) }
  && admitsRequired(value["role"]) { property -> admitsItemResource_InputMessageResource_Role(property, json, exact) }
  && admitsOptionalEnum(value["status"], json, exact) { property -> admitsItemResource_InputMessageResource_Status(property, json, exact) }
  && admitsRequired(value["content"]) { property -> admitsInputMessageContentList(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "role", "status", "content", "id" -> true; else -> false } }

internal fun admitsItemResource_InputMessageResource_Role(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.InputMessageResource.Role.serializer().descriptor)

internal fun admitsItemResource_InputMessageResource_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.InputMessageResource.Status.serializer().descriptor)

internal fun admitsItemResource_InputMessageResource_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.InputMessageResource.Type.serializer().descriptor)

internal fun admitsItemResource_OutputMessage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsItemResource_OutputMessage_Type(property, json, exact) }
  && admitsRequired(value["role"]) { property -> admitsItemResource_OutputMessage_Role(property, json, exact) }
  && admitsRequired(value["content"]) { property -> (property as? JsonArray)?.all { item -> admitsOutputMessageContent(item, json, exact) } == true }
  && admitsOptionalEnum(value["phase"], json, exact) { property -> admitsMessagePhase(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsItemResource_OutputMessage_Status(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "type", "role", "content", "phase", "status" -> true; else -> false } }

internal fun admitsItemResource_OutputMessage_Role(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.OutputMessage.Role.serializer().descriptor)

internal fun admitsItemResource_OutputMessage_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.OutputMessage.Status.serializer().descriptor)

internal fun admitsItemResource_OutputMessage_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.OutputMessage.Type.serializer().descriptor)

internal fun admitsItemResource_FileSearchCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsItemResource_FileSearchCall_Type(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsItemResource_FileSearchCall_Status(property, json, exact) }
  && admitsRequired(value["queries"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["results"]) { property -> (property as? JsonArray)?.all { item -> admitsItemResource_FileSearchCall_Results(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "id", "type", "status", "queries", "results" -> true; else -> false } }

internal fun admitsItemResource_FileSearchCall_Results(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["file_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["filename"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["attributes"]) { property -> admitsVectorStoreFileAttributes(property, json, exact) }
  && admitsOptional(value["score"]) { property -> admitsFloat(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "file_id", "text", "filename", "attributes", "score" -> true; else -> false } }

internal fun admitsItemResource_FileSearchCall_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.FileSearchCall.Status.serializer().descriptor)

internal fun admitsItemResource_FileSearchCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.FileSearchCall.Type.serializer().descriptor)

internal fun admitsItemResource_ComputerCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_ComputerCall_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["call_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["action"]) { property -> admitsComputerAction(property, json, exact) }
  && admitsOptional(value["actions"]) { property -> admitsComputerActionList(property, json, exact) }
  && admitsRequired(value["pending_safety_checks"]) { property -> (property as? JsonArray)?.all { item -> admitsComputerCallSafetyCheckParam(item, json, exact) } == true }
  && admitsRequired(value["status"]) { property -> admitsItemResource_ComputerCall_Status(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "call_id", "action", "actions", "pending_safety_checks", "status" -> true; else -> false } }

internal fun admitsItemResource_ComputerCall_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ComputerCall.Status.serializer().descriptor)

internal fun admitsItemResource_ComputerCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ComputerCall.Type.serializer().descriptor)

internal fun admitsItemResource_ComputerCallOutput(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_ComputerCallOutput_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["call_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["acknowledged_safety_checks"]) { property -> (property as? JsonArray)?.all { item -> admitsComputerCallSafetyCheckParam(item, json, exact) } == true }
  && admitsRequired(value["output"]) { property -> admitsComputerScreenshotImage(property, json, exact) }
  && admitsOptionalEnum(value["status"], json, exact) { property -> admitsItemResource_ComputerCallOutput_Status(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "call_id", "acknowledged_safety_checks", "output", "status" -> true; else -> false } }

internal fun admitsItemResource_ComputerCallOutput_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ComputerCallOutput.Status.serializer().descriptor)

internal fun admitsItemResource_ComputerCallOutput_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ComputerCallOutput.Type.serializer().descriptor)

internal fun admitsItemResource_WebSearchCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsItemResource_WebSearchCall_Type(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsItemResource_WebSearchCall_Status(property, json, exact) }
  && admitsRequired(value["action"]) { property -> admitsItemResource_WebSearchCall_Action(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "type", "status", "action" -> true; else -> false } }

internal fun admitsItemResource_WebSearchCall_Action(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "search" -> admitsItemResource_WebSearchCall_Action_Search(body, json, exact)
    "open_page" -> admitsItemResource_WebSearchCall_Action_OpenPage(body, json, exact)
    "find_in_page" -> admitsItemResource_WebSearchCall_Action_FindInPage(body, json, exact)
    else -> false
  }
}

internal fun admitsItemResource_WebSearchCall_Action_Search(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["query"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["queries"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["sources"]) { property -> (property as? JsonArray)?.all { item -> admitsItemResource_WebSearchCall_Action_Search_Sources(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "query", "queries", "sources" -> true; else -> false } }

internal fun admitsItemResource_WebSearchCall_Action_Search_Sources(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_WebSearchCall_Action_Search_Sources_Type(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "url" -> true; else -> false } }

internal fun admitsItemResource_WebSearchCall_Action_Search_Sources_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.WebSearchCall.Action.Search.Sources.Type.serializer().descriptor)

internal fun admitsItemResource_WebSearchCall_Action_OpenPage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "url" }

internal fun admitsItemResource_WebSearchCall_Action_FindInPage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["pattern"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "url", "pattern" -> true; else -> false } }

internal fun admitsItemResource_WebSearchCall_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.WebSearchCall.Status.serializer().descriptor)

internal fun admitsItemResource_WebSearchCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.WebSearchCall.Type.serializer().descriptor)

internal fun admitsItemResource_FunctionCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsItemResource_FunctionCall_Type(property, json, exact) }
  && admitsRequired(value["call_id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["namespace"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["arguments"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["status"], json, exact) { property -> admitsItemResource_FunctionCall_Status(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "type", "call_id", "namespace", "name", "arguments", "status" -> true; else -> false } }

internal fun admitsItemResource_FunctionCall_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.FunctionCall.Status.serializer().descriptor)

internal fun admitsItemResource_FunctionCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.FunctionCall.Type.serializer().descriptor)

internal fun admitsItemResource_FunctionCallOutput(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["type"]) { property -> admitsItemResource_FunctionCallOutput_Type(property, json, exact) }
  && admitsRequired(value["call_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["output"]) { property -> admitsItemResource_FunctionCallOutput_Output(property, json, exact) }
  && admitsOptionalEnum(value["status"], json, exact) { property -> admitsItemResource_FunctionCallOutput_Status(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "type", "call_id", "output", "status" -> true; else -> false } }

internal fun admitsItemResource_FunctionCallOutput_Output(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsString(value, json, exact)
  value is JsonArray -> (value as? JsonArray)?.all { item -> admitsFunctionAndCustomToolCallOutput(item, json, exact) } == true
  else -> false
}

internal fun admitsItemResource_FunctionCallOutput_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.FunctionCallOutput.Status.serializer().descriptor)

internal fun admitsItemResource_FunctionCallOutput_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.FunctionCallOutput.Type.serializer().descriptor)

internal fun admitsItemResource_ToolSearchCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_ToolSearchCall_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["call_id"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["execution"]) { property -> admitsToolSearchExecutionType(property, json, exact) }
  && admitsRequired(value["arguments"]) { property -> true }
  && admitsRequired(value["status"]) { property -> admitsFunctionCallStatus(property, json, exact) }
  && admitsOptional(value["created_by"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "call_id", "execution", "arguments", "status", "created_by" -> true; else -> false } }

internal fun admitsItemResource_ToolSearchCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ToolSearchCall.Type.serializer().descriptor)

internal fun admitsItemResource_ToolSearchOutput(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_ToolSearchOutput_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["call_id"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["execution"]) { property -> admitsToolSearchExecutionType(property, json, exact) }
  && admitsRequired(value["tools"]) { property -> (property as? JsonArray)?.all { item -> admitsTool(item, json, exact) } == true }
  && admitsRequired(value["status"]) { property -> admitsFunctionCallOutputStatusEnum(property, json, exact) }
  && admitsOptional(value["created_by"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "call_id", "execution", "tools", "status", "created_by" -> true; else -> false } }

internal fun admitsItemResource_ToolSearchOutput_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ToolSearchOutput.Type.serializer().descriptor)

internal fun admitsItemResource_ImageGenerationCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_ImageGenerationCall_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsItemResource_ImageGenerationCall_Status(property, json, exact) }
  && admitsNullable(value["result"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "status", "result" -> true; else -> false } }

internal fun admitsItemResource_ImageGenerationCall_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ImageGenerationCall.Status.serializer().descriptor)

internal fun admitsItemResource_ImageGenerationCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ImageGenerationCall.Type.serializer().descriptor)

internal fun admitsItemResource_CodeInterpreterCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_CodeInterpreterCall_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsItemResource_CodeInterpreterCall_Status(property, json, exact) }
  && admitsRequired(value["container_id"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["code"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["outputs"], json, exact) { property -> (property as? JsonArray)?.all { item -> admitsItemResource_CodeInterpreterCall_Outputs(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "status", "container_id", "code", "outputs" -> true; else -> false } }

internal fun admitsItemResource_CodeInterpreterCall_Outputs(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "logs" -> admitsItemResource_CodeInterpreterCall_Outputs_Logs(body, json, exact)
    "image" -> admitsItemResource_CodeInterpreterCall_Outputs_Image(body, json, exact)
    else -> false
  }
}

internal fun admitsItemResource_CodeInterpreterCall_Outputs_Logs(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["logs"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "logs" }

internal fun admitsItemResource_CodeInterpreterCall_Outputs_Image(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "url" }

internal fun admitsItemResource_CodeInterpreterCall_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.CodeInterpreterCall.Status.serializer().descriptor)

internal fun admitsItemResource_CodeInterpreterCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.CodeInterpreterCall.Type.serializer().descriptor)

internal fun admitsItemResource_LocalShellCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_LocalShellCall_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["call_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["action"]) { property -> admitsLocalShellExecAction(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsItemResource_LocalShellCall_Status(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "call_id", "action", "status" -> true; else -> false } }

internal fun admitsItemResource_LocalShellCall_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.LocalShellCall.Status.serializer().descriptor)

internal fun admitsItemResource_LocalShellCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.LocalShellCall.Type.serializer().descriptor)

internal fun admitsItemResource_LocalShellCallOutput(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_LocalShellCallOutput_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["output"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["status"], json, exact) { property -> admitsItemResource_LocalShellCallOutput_Status(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "output", "status" -> true; else -> false } }

internal fun admitsItemResource_LocalShellCallOutput_Status(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.LocalShellCallOutput.Status.serializer().descriptor)

internal fun admitsItemResource_LocalShellCallOutput_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.LocalShellCallOutput.Type.serializer().descriptor)

internal fun admitsItemResource_ShellCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_ShellCall_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["call_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["action"]) { property -> admitsFunctionShellAction(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsLocalShellCallStatus(property, json, exact) }
  && admitsNullable(value["environment"], json, exact) { property -> admitsItemResource_ShellCall_Environment(property, json, exact) }
  && admitsOptional(value["created_by"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "call_id", "action", "status", "environment", "created_by" -> true; else -> false } }

internal fun admitsItemResource_ShellCall_Environment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "local" -> admitsUnit(body, json)
    "container_reference" -> admitsItemResource_ShellCall_Environment_ContainerReference(body, json, exact)
    else -> false
  }
}

internal fun admitsItemResource_ShellCall_Environment_ContainerReference(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["container_id"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "container_id" }

internal fun admitsItemResource_ShellCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ShellCall.Type.serializer().descriptor)

internal fun admitsItemResource_ShellCallOutput(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_ShellCallOutput_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["call_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsLocalShellCallOutputStatusEnum(property, json, exact) }
  && admitsRequired(value["output"]) { property -> (property as? JsonArray)?.all { item -> admitsFunctionShellCallOutputContent(item, json, exact) } == true }
  && admitsNullable(value["max_output_length"], json, exact) { property -> admitsLong(property, exact) }
  && admitsOptional(value["created_by"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "call_id", "status", "output", "max_output_length", "created_by" -> true; else -> false } }

internal fun admitsItemResource_ShellCallOutput_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ShellCallOutput.Type.serializer().descriptor)

internal fun admitsItemResource_ApplyPatchCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_ApplyPatchCall_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["call_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsApplyPatchCallStatus(property, json, exact) }
  && admitsRequired(value["operation"]) { property -> admitsItemResource_ApplyPatchCall_Operation(property, json, exact) }
  && admitsOptional(value["created_by"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "call_id", "status", "operation", "created_by" -> true; else -> false } }

internal fun admitsItemResource_ApplyPatchCall_Operation(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "create_file" -> admitsItemResource_ApplyPatchCall_Operation_CreateFile(body, json, exact)
    "delete_file" -> admitsItemResource_ApplyPatchCall_Operation_DeleteFile(body, json, exact)
    "update_file" -> admitsItemResource_ApplyPatchCall_Operation_UpdateFile(body, json, exact)
    else -> false
  }
}

internal fun admitsItemResource_ApplyPatchCall_Operation_CreateFile(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["diff"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "path", "diff" -> true; else -> false } }

internal fun admitsItemResource_ApplyPatchCall_Operation_DeleteFile(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "path" }

internal fun admitsItemResource_ApplyPatchCall_Operation_UpdateFile(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["diff"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "path", "diff" -> true; else -> false } }

internal fun admitsItemResource_ApplyPatchCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ApplyPatchCall.Type.serializer().descriptor)

internal fun admitsItemResource_ApplyPatchCallOutput(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_ApplyPatchCallOutput_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["call_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["status"]) { property -> admitsApplyPatchCallOutputStatus(property, json, exact) }
  && admitsOptional(value["output"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["created_by"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "call_id", "status", "output", "created_by" -> true; else -> false } }

internal fun admitsItemResource_ApplyPatchCallOutput_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.ApplyPatchCallOutput.Type.serializer().descriptor)

internal fun admitsItemResource_McpListTools(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_McpListTools_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["server_label"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["tools"]) { property -> (property as? JsonArray)?.all { item -> admitsMCPListToolsTool(item, json, exact) } == true }
  && admitsOptional(value["error"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "server_label", "tools", "error" -> true; else -> false } }

internal fun admitsItemResource_McpListTools_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.McpListTools.Type.serializer().descriptor)

internal fun admitsItemResource_McpApprovalRequest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_McpApprovalRequest_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["server_label"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["arguments"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "server_label", "name", "arguments" -> true; else -> false } }

internal fun admitsItemResource_McpApprovalRequest_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.McpApprovalRequest.Type.serializer().descriptor)

internal fun admitsItemResource_McpApprovalResponse(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_McpApprovalResponse_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["approval_request_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["approve"]) { property -> admitsBoolean(property, exact) }
  && admitsOptional(value["reason"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "approval_request_id", "approve", "reason" -> true; else -> false } }

internal fun admitsItemResource_McpApprovalResponse_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.McpApprovalResponse.Type.serializer().descriptor)

internal fun admitsItemResource_McpCall(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsItemResource_McpCall_Type(property, json, exact) }
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["server_label"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["arguments"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["output"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["error"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["status"], json, exact) { property -> admitsMCPToolCallStatus(property, json, exact) }
  && admitsOptional(value["approval_request_id"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "id", "server_label", "name", "arguments", "output", "error", "status", "approval_request_id" -> true; else -> false } }

internal fun admitsItemResource_McpCall_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ItemResource.McpCall.Type.serializer().descriptor)
