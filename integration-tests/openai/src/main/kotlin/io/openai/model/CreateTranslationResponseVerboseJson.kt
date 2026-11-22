package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class CreateTranslationResponseVerboseJson(
  public val language: String,
  public val duration: Double,
  public val text: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val segments: List<TranscriptionSegment>? = null,
)

internal fun admitsCreateTranslationResponseVerboseJson(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["language"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["duration"]) { property -> admitsDouble(property, json, exact) }
  && admitsRequired(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["segments"]) { property -> (property as? JsonArray)?.all { item -> admitsTranscriptionSegment(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "language", "duration", "text", "segments" -> true; else -> false } }
