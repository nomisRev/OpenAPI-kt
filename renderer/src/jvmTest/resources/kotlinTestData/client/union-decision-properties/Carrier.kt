package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Carrier(
  public val name: String?,
)

internal fun admitsCarrier(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsNullable(value["name"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "name" }
