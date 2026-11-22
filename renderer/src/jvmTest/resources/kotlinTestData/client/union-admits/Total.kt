package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.Long
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class Total(
  public val `value`: Long,
)

internal fun admitsTotal(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsLong(value, exact)
