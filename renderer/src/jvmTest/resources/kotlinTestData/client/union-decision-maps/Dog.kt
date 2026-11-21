package io.github.nomisrev.render.test.client.union.decision.maps

import kotlin.Boolean
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Dog(
  public val barks: Boolean,
)

internal fun admitsDog(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["barks"]) { property -> admitsBoolean(property) }
  && admitsKeys(value, json) { key -> key == "barks" }
