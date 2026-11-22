package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.Long
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Count(
  public val p: Long?,
  public val q: Long?,
)

internal fun admitsCount(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsNullable(value["p"], json, exact) { property -> admitsLong(property, exact) }
  && admitsNullable(value["q"], json, exact) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "p", "q" -> true; else -> false } }
