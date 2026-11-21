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

internal fun admitsDiscussionEvent(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json) }
  && admitsRequired(value["discussion"]) { property -> admitsDiscussion(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "action", "discussion" -> true; else -> false } }
