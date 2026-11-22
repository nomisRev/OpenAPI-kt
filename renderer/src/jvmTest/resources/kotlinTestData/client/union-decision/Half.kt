package io.github.nomisrev.render.test.client.union.decision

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
public data class Half(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val x: String? = null,
  public val y: String,
)

internal fun admitsHalf(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["x"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["y"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "x", "y" -> true; else -> false } }
