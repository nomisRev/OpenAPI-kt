package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Color-coded labels help you categorize and filter your issues (just like labels in Gmail).
 */
@Serializable
public data class Label(
  public val id: Long,
  @SerialName("node_id")
  public val nodeId: String,
  public val url: String,
  public val name: String,
  public val description: String?,
  public val color: String,
  public val default: Boolean,
)

internal fun admitsLabel(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["node_id"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["description"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["color"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["default"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "node_id", "url", "name", "description", "color", "default" -> true; else -> false } }
