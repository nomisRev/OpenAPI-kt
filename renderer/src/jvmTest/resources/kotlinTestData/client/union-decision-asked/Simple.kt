package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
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
public data class Simple(
  public val errors: List<String>,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val note: String? = null,
)

internal fun admitsSimple(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["errors"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["note"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "errors", "note" -> true; else -> false } }
