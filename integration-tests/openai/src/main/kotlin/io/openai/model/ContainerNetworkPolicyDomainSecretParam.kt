package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class ContainerNetworkPolicyDomainSecretParam(
  public val domain: String,
  public val name: String,
  public val `value`: String,
)

internal fun admitsContainerNetworkPolicyDomainSecretParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["domain"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["value"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "domain", "name", "value" -> true; else -> false } }
