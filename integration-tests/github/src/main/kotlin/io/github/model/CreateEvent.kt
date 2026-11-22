package io.github.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class CreateEvent(
  public val ref: String,
  @SerialName("ref_type")
  public val refType: String,
  @SerialName("full_ref")
  public val fullRef: String,
  @SerialName("master_branch")
  public val masterBranch: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val description: Optional<String> = Optional.Absent,
  @SerialName("pusher_type")
  public val pusherType: String,
)

internal fun admitsCreateEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["ref"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["ref_type"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["full_ref"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["master_branch"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["pusher_type"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "ref", "ref_type", "full_ref", "master_branch", "description", "pusher_type" -> true; else -> false } }
