package io.github.nomisrev.render.test.client.union.decision.write.only

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class PasswordWrite(
  public val secret: String,
  public val login: String,
)

internal fun admitsPasswordWrite(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["secret"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["login"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "secret", "login" -> true; else -> false } }
