package io.github.nomisrev.render.test.client.union.decision.ambiguous

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Plain(
  public val message: String,
)

internal fun admitsPlain(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "message" }
