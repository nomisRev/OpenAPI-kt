package io.github.nomisrev.render.test.client.union.decision.write.only

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Token(
  public val token: String,
)

internal fun admitsToken(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["token"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "token" }
