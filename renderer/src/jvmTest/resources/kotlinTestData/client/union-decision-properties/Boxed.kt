package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlin.Long
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Boxed(
  public val `value`: Long,
)

internal fun admitsBoxed(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["value"]) { property -> admitsLong(property) }
  && admitsKeys(value, json) { key -> key == "value" }
