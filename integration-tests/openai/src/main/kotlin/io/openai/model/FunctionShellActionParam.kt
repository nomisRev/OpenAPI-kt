package io.openai.model

import kotlin.Boolean
import kotlin.Long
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
 * Commands and limits describing how to run the shell tool call.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class FunctionShellActionParam(
  public val commands: List<String>,
  @SerialName("timeout_ms")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val timeoutMs: Optional<Long> = Optional.Absent,
  @SerialName("max_output_length")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val maxOutputLength: Optional<Long> = Optional.Absent,
)

internal fun admitsFunctionShellActionParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["commands"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["timeout_ms"]) { property -> admitsLong(property, exact) }
  && admitsOptional(value["max_output_length"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "commands", "timeout_ms", "max_output_length" -> true; else -> false } }
