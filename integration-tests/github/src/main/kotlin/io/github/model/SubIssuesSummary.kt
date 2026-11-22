package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class SubIssuesSummary(
  public val total: Long,
  public val completed: Long,
  @SerialName("percent_completed")
  public val percentCompleted: Long,
)

internal fun admitsSubIssuesSummary(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["total"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["completed"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["percent_completed"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "total", "completed", "percent_completed" -> true; else -> false } }
