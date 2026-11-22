package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Text(
  public val p: String?,
  public val q: String?,
)

internal fun admitsText(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsNullable(value["p"], json) { property -> admitsString(property, json) }
  && admitsNullable(value["q"], json) { property -> admitsString(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "p", "q" -> true; else -> false } }
