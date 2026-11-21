package io.github.model

import kotlin.Boolean
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Context around who pinned an issue comment and when it was pinned.
 */
@Serializable
public data class NullablePinnedIssueComment(
  @SerialName("pinned_at")
  public val pinnedAt: Instant,
  @SerialName("pinned_by")
  public val pinnedBy: NullableSimpleUser?,
)

internal fun admitsNullablePinnedIssueComment(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["pinned_at"]) { property -> admitsInstant(property, json) }
  && admitsNullable(value["pinned_by"], json) { property -> admitsNullableSimpleUser(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "pinned_at", "pinned_by" -> true; else -> false } }
