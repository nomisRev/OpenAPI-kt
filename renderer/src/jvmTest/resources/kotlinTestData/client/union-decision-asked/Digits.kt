package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.Long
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
public data class Digits(
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val next: Digits? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val digit: Long? = null,
)

internal fun admitsDigits(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json) }
  && admitsOptional(value["next"]) { property -> admitsDigits(property, json) }
  && admitsOptional(value["digit"]) { property -> admitsLong(property) }
  && admitsKeys(value, json) { key -> when (key) { "name", "next", "digit" -> true; else -> false } }
