package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Represents a 'discussion_body' secret scanning location type. This location type shows that a secret was detected in the body of a discussion.
 */
@Serializable
public data class SecretScanningLocationDiscussionBody(
  @SerialName("discussion_body_url")
  public val discussionBodyUrl: String,
)

internal fun admitsSecretScanningLocationDiscussionBody(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["discussion_body_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "discussion_body_url" }
