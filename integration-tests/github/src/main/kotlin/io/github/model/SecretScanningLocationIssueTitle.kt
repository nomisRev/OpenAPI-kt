package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Represents an 'issue_title' secret scanning location type. This location type shows that a secret was detected in the title of an issue.
 */
@Serializable
public data class SecretScanningLocationIssueTitle(
  @SerialName("issue_title_url")
  public val issueTitleUrl: String,
)

internal fun admitsSecretScanningLocationIssueTitle(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["issue_title_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "issue_title_url" }
