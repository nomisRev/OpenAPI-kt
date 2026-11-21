package io.github.nomisrev.render.test.client.union.decision.properties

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
public data class Custom(
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val level: String? = null,
)

internal fun admitsCustom(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json) }
  && admitsOptional(value["level"]) { property -> admitsString(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "name", "level" -> true; else -> false } }
