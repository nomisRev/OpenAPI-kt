package io.github.model

import kotlin.Boolean
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Starred Repository
 */
@Serializable
public data class StarredRepository(
  @SerialName("starred_at")
  public val starredAt: Instant,
  public val repo: Repository,
)

internal fun admitsStarredRepository(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["starred_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsRequired(value["repo"]) { property -> admitsRepository(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "starred_at", "repo" -> true; else -> false } }
