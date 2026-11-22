package io.github.nomisrev.render.test.client.union.decision

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Right(
  public val x: String,
)

internal fun admitsRight(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["x"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "x" }
