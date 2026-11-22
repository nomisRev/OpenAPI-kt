package io.github.nomisrev.render.test.client.union.decision.ambiguous

import kotlin.Boolean
import kotlin.Double
import kotlin.String
import kotlin.collections.Map
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@JvmInline
@Serializable
public value class Numbers(
  public val values: Map<String, Double>,
)

internal fun admitsNumbers(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = (value as? JsonObject)?.values?.all { item -> admitsDouble(item, json, exact) } == true
