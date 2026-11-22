package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Interaction limit settings.
 */
@Serializable
public data class InteractionLimitResponse(
  public val limit: InteractionGroup,
  public val origin: String,
  @SerialName("expires_at")
  public val expiresAt: Instant,
)

internal fun admitsInteractionLimitResponse(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["limit"]) { property -> admitsInteractionGroup(property, json, exact) }
  && admitsRequired(value["origin"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["expires_at"]) { property -> admitsInstant(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "limit", "origin", "expires_at" -> true; else -> false } }
