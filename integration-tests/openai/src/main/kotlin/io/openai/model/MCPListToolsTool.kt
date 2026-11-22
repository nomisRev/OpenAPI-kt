package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A tool available on an MCP server.
 *
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class MCPListToolsTool(
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val description: Optional<String> = Optional.Absent,
  @SerialName("input_schema")
  public val inputSchema: JsonElement,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val annotations: Optional<JsonElement> = Optional.Absent,
)

internal fun admitsMCPListToolsTool(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["input_schema"]) { property -> true }
  && admitsKeys(value, json) { key -> when (key) { "name", "description", "input_schema", "annotations" -> true; else -> false } }
