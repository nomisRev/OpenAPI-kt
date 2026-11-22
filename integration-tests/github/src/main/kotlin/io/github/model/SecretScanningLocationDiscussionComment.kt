package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Represents a 'discussion_comment' secret scanning location type. This location type shows that a secret was detected in a comment on a discussion.
 */
@Serializable
public data class SecretScanningLocationDiscussionComment(
  @SerialName("discussion_comment_url")
  public val discussionCommentUrl: String,
)

internal fun admitsSecretScanningLocationDiscussionComment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["discussion_comment_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "discussion_comment_url" }
