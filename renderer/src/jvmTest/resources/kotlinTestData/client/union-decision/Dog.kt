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
public data class Dog(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bark: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: String? = null,
)

internal fun admitsDog(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["bark"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "bark", "name" -> true; else -> false } }
