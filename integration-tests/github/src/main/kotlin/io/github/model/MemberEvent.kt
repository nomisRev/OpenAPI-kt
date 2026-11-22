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

internal fun admitsMemberEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["action"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["member"]) { property -> admitsSimpleUser(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "action", "member" -> true; else -> false } }
