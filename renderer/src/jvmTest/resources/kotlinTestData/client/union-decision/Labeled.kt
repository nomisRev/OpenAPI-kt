package io.github.nomisrev.render.test.client.union.decision

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Labeled(
  public val event: String,
  public val label: String,
  public val color: String,
)

internal fun admitsLabeled(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["event"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["label"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["color"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "event", "label", "color" -> true; else -> false } }
