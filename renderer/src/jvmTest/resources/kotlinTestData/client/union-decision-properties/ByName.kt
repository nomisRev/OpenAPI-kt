package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class ByName(
  public val owner: NamedOwner,
)

internal fun admitsByName(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["owner"]) { property -> admitsNamedOwner(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "owner" }
