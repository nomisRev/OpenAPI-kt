package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class DeleteEvent(
  public val ref: String,
  @SerialName("ref_type")
  public val refType: String,
  @SerialName("full_ref")
  public val fullRef: String,
  @SerialName("pusher_type")
  public val pusherType: String,
)

internal fun admitsDeleteEvent(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["ref"]) { property -> admitsString(property, json) }
  && admitsRequired(value["ref_type"]) { property -> admitsString(property, json) }
  && admitsRequired(value["full_ref"]) { property -> admitsString(property, json) }
  && admitsRequired(value["pusher_type"]) { property -> admitsString(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "ref", "ref_type", "full_ref", "pusher_type" -> true; else -> false } }
