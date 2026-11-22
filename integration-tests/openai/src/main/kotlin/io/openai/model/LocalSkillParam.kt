package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class LocalSkillParam(
  public val name: String,
  public val description: String,
  public val path: String,
)

internal fun admitsLocalSkillParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["path"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "description", "path" -> true; else -> false } }
