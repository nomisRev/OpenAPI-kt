package io.openai.model

import kotlin.Boolean
import kotlin.Double
import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class RankingOptions(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val ranker: RankerVersionType? = null,
  @SerialName("score_threshold")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val scoreThreshold: Double? = null,
  @SerialName("hybrid_search")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val hybridSearch: HybridSearchOptions? = null,
)

internal fun admitsRankingOptions(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsOptionalEnum(value["ranker"], json) { property -> admitsRankerVersionType(property, json) }
  && admitsOptional(value["score_threshold"]) { property -> admitsDouble(property, json) }
  && admitsOptional(value["hybrid_search"]) { property -> admitsHybridSearchOptions(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "ranker", "score_threshold", "hybrid_search" -> true; else -> false } }
