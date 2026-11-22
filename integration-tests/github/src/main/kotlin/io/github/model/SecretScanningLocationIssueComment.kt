package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Represents an 'issue_comment' secret scanning location type. This location type shows that a secret was detected in a comment on an issue.
 */
@Serializable
public data class SecretScanningLocationIssueComment(
  @SerialName("issue_comment_url")
  public val issueCommentUrl: String,
)

internal fun admitsSecretScanningLocationIssueComment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["issue_comment_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "issue_comment_url" }
