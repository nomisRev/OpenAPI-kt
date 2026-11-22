package io.github.model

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
 * Validation Error Simple
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class ValidationErrorSimple(
  public val message: String,
  @SerialName("documentation_url")
  public val documentationUrl: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val errors: List<String>? = null,
)

internal fun admitsValidationErrorSimple(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["documentation_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["errors"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "message", "documentation_url", "errors" -> true; else -> false } }
