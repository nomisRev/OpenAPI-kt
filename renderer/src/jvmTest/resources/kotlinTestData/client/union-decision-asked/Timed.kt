package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Timed(
  public val at: Instant,
)

internal fun admitsTimed(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["at"]) { property -> admitsInstant(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "at" }
