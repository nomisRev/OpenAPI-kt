package io.github.nomisrev.render.test.client.union.decision.ambiguous

import kotlin.Boolean
import kotlin.String
import kotlin.collections.Map
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@JvmInline
@Serializable
public value class Texts(
  public val values: Map<String, String>,
)

internal fun admitsTexts(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = (value as? JsonObject)?.values?.all { item -> admitsString(item, json, exact) } == true
