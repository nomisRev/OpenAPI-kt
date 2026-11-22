package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class ByNumber(
  public val owner: NumberedOwner,
)

internal fun admitsByNumber(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["owner"]) { property -> admitsNumberedOwner(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "owner" }
