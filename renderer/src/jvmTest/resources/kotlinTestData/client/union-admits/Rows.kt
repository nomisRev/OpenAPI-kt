package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

@JvmInline
@Serializable
public value class Rows(
  public val items: List<List<String?>>,
)

internal fun admitsRows(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = (value as? JsonArray)?.all { item -> (item as? JsonArray)?.all { item1 -> (item1 is JsonNull || admitsString(item1, json, exact)) } == true } == true
