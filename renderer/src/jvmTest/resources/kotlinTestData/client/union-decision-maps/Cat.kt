package io.github.nomisrev.render.test.client.union.decision.maps

import kotlin.Boolean
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Cat(
  public val meows: Boolean,
)

internal fun admitsCat(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["meows"]) { property -> admitsBoolean(property) }
  && admitsKeys(value, json) { key -> key == "meows" }
