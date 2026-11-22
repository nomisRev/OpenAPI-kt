package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class IssueDependenciesSummary(
  @SerialName("blocked_by")
  public val blockedBy: Long,
  public val blocking: Long,
  @SerialName("total_blocked_by")
  public val totalBlockedBy: Long,
  @SerialName("total_blocking")
  public val totalBlocking: Long,
)

internal fun admitsIssueDependenciesSummary(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["blocked_by"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["blocking"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["total_blocked_by"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["total_blocking"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "blocked_by", "blocking", "total_blocked_by", "total_blocking" -> true; else -> false } }
