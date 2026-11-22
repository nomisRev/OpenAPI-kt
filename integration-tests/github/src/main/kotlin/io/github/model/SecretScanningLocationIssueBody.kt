package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Represents an 'issue_body' secret scanning location type. This location type shows that a secret was detected in the body of an issue.
 */
@Serializable
public data class SecretScanningLocationIssueBody(
  @SerialName("issue_body_url")
  public val issueBodyUrl: String,
)

internal fun admitsSecretScanningLocationIssueBody(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["issue_body_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "issue_body_url" }
