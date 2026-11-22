package io.openai.model

import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Execute a shell command.
 */
@Serializable
public data class FunctionShellAction(
  public val commands: List<String>,
  @SerialName("timeout_ms")
  public val timeoutMs: Long?,
  @SerialName("max_output_length")
  public val maxOutputLength: Long?,
)

internal fun admitsFunctionShellAction(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["commands"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsNullable(value["timeout_ms"], json, exact) { property -> admitsLong(property, exact) }
  && admitsNullable(value["max_output_length"], json, exact) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "commands", "timeout_ms", "max_output_length" -> true; else -> false } }
