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
public data class Bio(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nick: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val about: String? = null,
)

internal fun admitsBio(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["nick"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["about"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "nick", "about" -> true; else -> false } }
