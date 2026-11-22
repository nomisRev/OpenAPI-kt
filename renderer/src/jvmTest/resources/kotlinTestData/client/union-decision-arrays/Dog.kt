package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Dog(
  public val bark: String,
)

internal fun admitsDog(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["bark"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "bark" }
