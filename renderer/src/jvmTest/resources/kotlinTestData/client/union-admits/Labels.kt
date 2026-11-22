package io.github.nomisrev.render.test.client.union.admits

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
public value class Labels(
  public val values: Map<String, Owner>,
)

internal fun admitsLabels(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = (value as? JsonObject)?.values?.all { item -> admitsOwner(item, json, exact) } == true
