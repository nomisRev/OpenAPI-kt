package io.openai.model

import kotlin.Boolean
import kotlin.Float
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class TranscriptionWord(
  public val word: String,
  public val start: Float,
  public val end: Float,
)

internal fun admitsTranscriptionWord(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["word"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["start"]) { property -> admitsFloat(property, json, exact) }
  && admitsRequired(value["end"]) { property -> admitsFloat(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "word", "start", "end" -> true; else -> false } }
