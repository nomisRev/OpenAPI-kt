package io.github.model

import kotlin.Boolean
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Stargazer
 */
@Serializable
public data class Stargazer(
  @SerialName("starred_at")
  public val starredAt: Instant,
  public val user: NullableSimpleUser?,
)

internal fun admitsStargazer(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["starred_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsNullable(value["user"], json, exact) { property -> admitsNullableSimpleUser(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "starred_at", "user" -> true; else -> false } }
