package io.github.nomisrev.render.test.client.union.decision.properties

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
public data class Detailed(
  public val message: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val errors: List<Problem>? = null,
)

internal fun admitsDetailed(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["message"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["errors"]) { property -> (property as? JsonArray)?.all { item -> admitsProblem(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "message", "errors" -> true; else -> false } }
