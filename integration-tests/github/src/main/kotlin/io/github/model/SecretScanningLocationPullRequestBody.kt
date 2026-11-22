package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Represents a 'pull_request_body' secret scanning location type. This location type shows that a secret was detected in the body of a pull request.
 */
@Serializable
public data class SecretScanningLocationPullRequestBody(
  @SerialName("pull_request_body_url")
  public val pullRequestBodyUrl: String,
)

internal fun admitsSecretScanningLocationPullRequestBody(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["pull_request_body_url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "pull_request_body_url" }
