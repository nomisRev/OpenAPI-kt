package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Boolean
import kotlin.Long
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class NumberedOwner(
  public val id: Long,
)

internal fun admitsNumberedOwner(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsLong(property) }
  && admitsKeys(value, json) { key -> key == "id" }
