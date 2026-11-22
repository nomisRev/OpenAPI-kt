package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.Int
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class Count(
  public val `value`: Int,
)

internal fun admitsCount(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsInt(value, exact)
