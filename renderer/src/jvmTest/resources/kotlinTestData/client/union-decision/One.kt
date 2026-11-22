package io.github.nomisrev.render.test.client.union.decision

import kotlin.Boolean
import kotlin.Long
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class One(
  public val a: Long,
)

internal fun admitsOne(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["a"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> key == "a" }
