package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * The log probability of a token.
 */
@Serializable
public data class LogProb(
  public val token: String,
  public val logprob: Double,
  public val bytes: List<Long>,
  @SerialName("top_logprobs")
  public val topLogprobs: List<TopLogProb>,
)

internal fun admitsLogProb(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["token"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["logprob"]) { property -> admitsDouble(property, json, exact) }
  && admitsRequired(value["bytes"]) { property -> (property as? JsonArray)?.all { item -> admitsLong(item, exact) } == true }
  && admitsRequired(value["top_logprobs"]) { property -> (property as? JsonArray)?.all { item -> admitsTopLogProb(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "token", "logprob", "bytes", "top_logprobs" -> true; else -> false } }
