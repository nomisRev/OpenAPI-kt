package io.github.model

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
 * Basic Error
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class BasicError(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val message: String? = null,
  @SerialName("documentation_url")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val documentationUrl: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val url: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val status: String? = null,
)

internal fun admitsBasicError(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["documentation_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["status"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "message", "documentation_url", "url", "status" -> true; else -> false } }
