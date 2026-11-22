package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A filter object to specify which tools are allowed.
 *
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class MCPToolFilter(
  @SerialName("tool_names")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val toolNames: List<String>? = null,
  @SerialName("read_only")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val readOnly: Boolean? = null,
)

internal fun admitsMCPToolFilter(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["tool_names"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["read_only"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "tool_names", "read_only" -> true; else -> false } }
