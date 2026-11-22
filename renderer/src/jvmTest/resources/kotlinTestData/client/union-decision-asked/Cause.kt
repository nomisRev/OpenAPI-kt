package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Cause(
  public val code: String,
)

internal fun admitsCause(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["code"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "code" }
