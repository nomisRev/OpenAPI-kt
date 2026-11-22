package io.openai.model

import kotlin.Boolean
import kotlin.Float
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class TranscriptionSegment(
  public val id: Long,
  public val seek: Long,
  public val start: Float,
  public val end: Float,
  public val text: String,
  public val tokens: List<Long>,
  public val temperature: Float,
  @SerialName("avg_logprob")
  public val avgLogprob: Float,
  @SerialName("compression_ratio")
  public val compressionRatio: Float,
  @SerialName("no_speech_prob")
  public val noSpeechProb: Float,
)

internal fun admitsTranscriptionSegment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["seek"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["start"]) { property -> admitsFloat(property, json, exact) }
  && admitsRequired(value["end"]) { property -> admitsFloat(property, json, exact) }
  && admitsRequired(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["tokens"]) { property -> (property as? JsonArray)?.all { item -> admitsLong(item, exact) } == true }
  && admitsRequired(value["temperature"]) { property -> admitsFloat(property, json, exact) }
  && admitsRequired(value["avg_logprob"]) { property -> admitsFloat(property, json, exact) }
  && admitsRequired(value["compression_ratio"]) { property -> admitsFloat(property, json, exact) }
  && admitsRequired(value["no_speech_prob"]) { property -> admitsFloat(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "seek", "start", "end", "text", "tokens", "temperature", "avg_logprob", "compression_ratio", "no_speech_prob" -> true; else -> false } }
