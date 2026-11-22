package io.github.nomisrev.render.test.client.union.decision.free.form

import kotlin.Boolean
import kotlin.Double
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
public data class Circle(
  public val radius: Double,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val label: String? = null,
)

internal fun admitsCircle(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["radius"]) { property -> admitsDouble(property, json, exact) }
  && admitsOptional(value["label"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "radius", "label" -> true; else -> false } }
