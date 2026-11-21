package io.github.model

import kotlin.Boolean
import kotlin.Long
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class PushEvent(
  @SerialName("repository_id")
  public val repositoryId: Long,
  @SerialName("push_id")
  public val pushId: Long,
  public val ref: String,
  public val head: String,
  public val before: String,
)

internal fun admitsPushEvent(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["repository_id"]) { property -> admitsLong(property) }
  && admitsRequired(value["push_id"]) { property -> admitsLong(property) }
  && admitsRequired(value["ref"]) { property -> admitsString(property, json) }
  && admitsRequired(value["head"]) { property -> admitsString(property, json) }
  && admitsRequired(value["before"]) { property -> admitsString(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "repository_id", "push_id", "ref", "head", "before" -> true; else -> false } }
