package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Wrapped(
  public val `value`: String,
)

internal fun admitsWrapped(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["value"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "value" }
