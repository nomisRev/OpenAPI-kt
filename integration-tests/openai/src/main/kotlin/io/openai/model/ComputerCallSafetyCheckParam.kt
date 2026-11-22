package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * A pending safety check for the computer call.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class ComputerCallSafetyCheckParam(
  public val id: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val code: Optional<String> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val message: Optional<String> = Optional.Absent,
)

internal fun admitsComputerCallSafetyCheckParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["code"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "code", "message" -> true; else -> false } }
