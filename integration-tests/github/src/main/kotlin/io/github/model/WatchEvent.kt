package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class WatchEvent(
  public val action: String,
)

internal fun admitsWatchEvent(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json) }
  && admitsKeys(value, json) { key -> key == "action" }
