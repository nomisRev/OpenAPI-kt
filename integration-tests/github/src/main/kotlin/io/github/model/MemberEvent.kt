package io.github.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class MemberEvent(
  public val action: String,
  public val member: SimpleUser,
)

internal fun admitsMemberEvent(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json) }
  && admitsRequired(value["member"]) { property -> admitsSimpleUser(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "action", "member" -> true; else -> false } }
