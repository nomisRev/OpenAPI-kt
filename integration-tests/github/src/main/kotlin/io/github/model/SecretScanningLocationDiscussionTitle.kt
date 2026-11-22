package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Represents a 'discussion_title' secret scanning location type. This location type shows that a secret was detected in the title of a discussion.
 */
@Serializable
public data class SecretScanningLocationDiscussionTitle(
  @SerialName("discussion_title_url")
  public val discussionTitleUrl: String,
)

internal fun admitsSecretScanningLocationDiscussionTitle(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["discussion_title_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "discussion_title_url" }
