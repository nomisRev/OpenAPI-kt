package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Detailed(
  public val errors: List<Cause>,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val note: Long? = null,
)

internal fun admitsDetailed(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["errors"]) { property -> (property as? JsonArray)?.all { item -> admitsCause(item, json, exact) } == true }
  && admitsOptional(value["note"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "errors", "note" -> true; else -> false } }
