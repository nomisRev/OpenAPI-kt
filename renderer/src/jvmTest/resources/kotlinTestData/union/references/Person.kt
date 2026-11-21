package io.github.nomisrev.render.test.union.references

import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Person(
  public val name: String,
  public val age: Int,
)

internal fun admitsPerson(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json) }
  && admitsRequired(value["age"]) { property -> admitsInt(property) }
  && admitsKeys(value, json) { key -> when (key) { "name", "age" -> true; else -> false } }
