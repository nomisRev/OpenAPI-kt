package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class Names(
  public val items: List<String>,
)

internal fun admitsNames(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = (value as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true
