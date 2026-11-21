package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Sms(
  public val id: String,
  public val sent: Boolean,
  public val number: String,
)

internal fun admitsSms(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["id"]) { property -> admitsString(property, json) }
  && admitsRequired(value["sent"]) { property -> admitsBoolean(property) }
  && admitsRequired(value["number"]) { property -> admitsString(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "id", "sent", "number" -> true; else -> false } }
