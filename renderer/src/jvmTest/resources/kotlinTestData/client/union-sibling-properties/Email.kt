package io.github.nomisrev.render.test.client.union.sibling.properties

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
public data class Email(
  public val id: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val sent: Boolean? = null,
  public val address: String,
)

internal fun admitsEmail(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["sent"]) { property -> admitsBoolean(property, exact) }
  && admitsRequired(value["address"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "id", "sent", "address" -> true; else -> false } }
