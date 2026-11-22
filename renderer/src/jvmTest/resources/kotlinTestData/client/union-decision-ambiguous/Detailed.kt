package io.github.nomisrev.render.test.client.union.decision.ambiguous

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Detailed(
  public val message: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val detail: String? = null,
)

internal fun admitsDetailed(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["detail"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "message", "detail" -> true; else -> false } }
