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

internal fun admitsCount(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsNullable(value["p"], json) { property -> admitsLong(property) }
  && admitsNullable(value["q"], json) { property -> admitsLong(property) }
  && admitsKeys(value, json) { key -> when (key) { "p", "q" -> true; else -> false } }
