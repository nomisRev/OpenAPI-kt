package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Represents a 'pull_request_title' secret scanning location type. This location type shows that a secret was detected in the title of a pull request.
 */
@Serializable
public data class SecretScanningLocationPullRequestTitle(
  @SerialName("pull_request_title_url")
  public val pullRequestTitleUrl: String,
)

internal fun admitsSecretScanningLocationPullRequestTitle(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["pull_request_title_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "pull_request_title_url" }
