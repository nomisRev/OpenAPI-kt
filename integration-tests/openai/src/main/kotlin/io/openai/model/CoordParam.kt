package io.openai.model

import kotlin.Boolean
import kotlin.Long
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * An x/y coordinate pair, e.g. `{ x: 100, y: 200 }`.
 */
@Serializable
public data class CoordParam(
  public val x: Long,
  public val y: Long,
)

internal fun admitsCoordParam(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["x"]) { property -> admitsLong(property) }
  && admitsRequired(value["y"]) { property -> admitsLong(property) }
  && admitsKeys(value, json) { key -> when (key) { "x", "y" -> true; else -> false } }
