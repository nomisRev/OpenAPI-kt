package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.Float
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class Fraction(
  public val `value`: Float,
)

internal fun admitsFraction(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsFloat(value, json, exact)
