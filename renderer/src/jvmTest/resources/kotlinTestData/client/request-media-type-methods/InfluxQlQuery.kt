package io.github.nomisrev.render.test.client.request.media.type.methods

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class InfluxQlQuery(
  public val influxQl: String,
)

internal fun admitsInfluxQlQuery(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["influxQl"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "influxQl" }
