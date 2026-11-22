package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.Double
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class Amount(
  public val `value`: Double,
)

internal fun admitsAmount(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsDouble(value, json, exact)
