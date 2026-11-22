package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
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
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Give the model access to additional tools via remote Model Context Protocol
 * (MCP) servers. [Learn more about MCP](/docs/guides/tools-remote-mcp).
 *
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class MCPTool(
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
) {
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
          buildSerialDescriptor("io.openai.model.MCPTool.AllowedTools", PolymorphicKind.SEALED) {
        element("CaseStrings", ListSerializer(String.serializer()).descriptor)
        element("CaseMCPToolFilter", MCPToolFilter.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): AllowedTools {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonArray -> CaseStrings(json.decodeCase("MCPTool.AllowedTools", "CaseStrings", ListSerializer(String.serializer()), value))
          value is JsonObject -> CaseMCPToolFilter(json.decodeCase("MCPTool.AllowedTools", "CaseMCPToolFilter", MCPToolFilter.serializer(), value))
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
          buildSerialDescriptor("io.openai.model.MCPTool.RequireApproval", PolymorphicKind.SEALED) {
        element("MCPToolApprovalFilter", MCPToolApprovalFilter.serializer().descriptor)
        element("MCPToolApprovalSetting", MCPToolApprovalSetting.serializer().descriptor)
      }

      override fun deserialize(decoder: Decoder): RequireApproval {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> json.decodeCase("MCPTool.RequireApproval", "MCPToolApprovalSetting", MCPToolApprovalSetting.serializer(), value)
          value is JsonObject -> json.decodeCase("MCPTool.RequireApproval", "MCPToolApprovalFilter", MCPToolApprovalFilter.serializer(), value)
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

internal fun admitsMCPTool(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsMCPTool_Type(property, json, exact) }
  && admitsRequired(value["server_label"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["server_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["connector_id"], json, exact) { property -> admitsMCPTool_ConnectorId(property, json, exact) }
  && admitsOptional(value["authorization"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["server_description"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["headers"]) { property -> (property as? JsonObject)?.values?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["allowed_tools"]) { property -> admitsMCPTool_AllowedTools(property, json, exact) }
  && admitsOptional(value["require_approval"]) { property -> admitsMCPTool_RequireApproval(property, json, exact) }
  && admitsOptional(value["defer_loading"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "server_label", "server_url", "connector_id", "authorization", "server_description", "headers", "allowed_tools", "require_approval", "defer_loading" -> true; else -> false } }

internal fun admitsMCPTool_AllowedTools(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonArray -> (value as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true
  value is JsonObject -> admitsMCPToolFilter(value, json, exact)
  else -> false
}

internal fun admitsMCPTool_ConnectorId(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, MCPTool.ConnectorId.serializer().descriptor)

internal fun admitsMCPTool_RequireApproval(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = when {
  value is JsonPrimitive && value.isString -> admitsMCPTool_RequireApproval_MCPToolApprovalSetting(value, json, exact)
  value is JsonObject -> admitsMCPTool_RequireApproval_MCPToolApprovalFilter(value, json, exact)
  else -> false
}

internal fun admitsMCPTool_RequireApproval_MCPToolApprovalFilter(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["always"]) { property -> admitsMCPToolFilter(property, json, exact) }
  && admitsOptional(value["never"]) { property -> admitsMCPToolFilter(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "always", "never" -> true; else -> false } }

internal fun admitsMCPTool_RequireApproval_MCPToolApprovalSetting(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, MCPTool.RequireApproval.MCPToolApprovalSetting.serializer().descriptor)

internal fun admitsMCPTool_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, MCPTool.Type.serializer().descriptor)
