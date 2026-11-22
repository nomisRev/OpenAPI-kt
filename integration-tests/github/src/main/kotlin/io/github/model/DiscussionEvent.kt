package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class DiscussionEvent(
  public val action: String,
  public val discussion: Discussion,
)

internal fun admitsDiscussionEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["discussion"]) { property -> admitsDiscussion(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "action", "discussion" -> true; else -> false } }
