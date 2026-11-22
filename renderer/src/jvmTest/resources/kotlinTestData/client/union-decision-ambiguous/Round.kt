package io.github.nomisrev.render.test.client.union.decision.ambiguous

import kotlin.Boolean
import kotlin.Long
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Round(
  public val radius: Long,
)

internal fun admitsRound(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["radius"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "radius" }
