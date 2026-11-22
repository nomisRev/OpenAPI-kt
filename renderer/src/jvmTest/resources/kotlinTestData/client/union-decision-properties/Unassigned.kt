package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Unassigned(
  public val assignee: String,
  public val app: String?,
)

internal fun admitsUnassigned(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["assignee"]) { property -> admitsString(property, json, exact) }
  && admitsNullable(value["app"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "assignee", "app" -> true; else -> false } }
