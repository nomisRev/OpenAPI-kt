package io.github.nomisrev.render.test.union.references

import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
public data class Company(
  public val name: String,
  public val employeeCount: Int,
)

internal fun admitsCompany(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["employeeCount"]) { property -> admitsInt(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "employeeCount" -> true; else -> false } }
