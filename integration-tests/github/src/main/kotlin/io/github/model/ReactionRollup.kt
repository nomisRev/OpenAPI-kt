package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class ReactionRollup(
  public val url: String,
  @SerialName("total_count")
  public val totalCount: Long,
  public val `+1`: Long,
  public val `-1`: Long,
  public val laugh: Long,
  public val confused: Long,
  public val heart: Long,
  public val hooray: Long,
  public val eyes: Long,
  public val rocket: Long,
)

internal fun admitsReactionRollup(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["total_count"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["+1"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["-1"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["laugh"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["confused"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["heart"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["hooray"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["eyes"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["rocket"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "url", "total_count", "+1", "-1", "laugh", "confused", "heart", "hooray", "eyes", "rocket" -> true; else -> false } }
