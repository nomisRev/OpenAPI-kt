package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class HybridSearchOptions(
  @SerialName("embedding_weight")
  public val embeddingWeight: Double,
  @SerialName("text_weight")
  public val textWeight: Double,
)

internal fun admitsHybridSearchOptions(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["embedding_weight"]) { property -> admitsDouble(property, json, exact) }
  && admitsRequired(value["text_weight"]) { property -> admitsDouble(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "embedding_weight", "text_weight" -> true; else -> false } }
