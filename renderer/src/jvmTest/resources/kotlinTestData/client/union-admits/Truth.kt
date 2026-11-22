package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class Truth(
  public val `value`: Boolean,
)

internal fun admitsTruth(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsBoolean(value, exact)
