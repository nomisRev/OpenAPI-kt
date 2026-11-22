package io.github.nomisrev.render.test.client.union.token.kind.dispatch

import kotlin.Boolean
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class PlainString(
  public val `value`: String,
)

internal fun admitsPlainString(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsString(value, json, exact)
