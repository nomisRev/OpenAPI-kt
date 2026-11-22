package io.github.nomisrev.render.test.client.union.decision

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Unlabeled(
  public val event: String,
  public val label: String,
  public val `by`: String,
)

internal fun admitsUnlabeled(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["event"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["label"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["by"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "event", "label", "by" -> true; else -> false } }
