package io.github.nomisrev.render.test.client.response.collection.element

import kotlin.Boolean
import kotlin.Long
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class B(
  public val b: Long,
)

internal fun admitsB(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["b"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "b" }
