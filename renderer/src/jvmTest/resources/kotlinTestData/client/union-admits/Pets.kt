package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class Pets(
  public val items: List<Owner>,
)

internal fun admitsPets(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = (value as? JsonArray)?.all { item -> admitsOwner(item, json, exact) } == true
