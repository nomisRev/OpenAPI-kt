package io.openai.model

import kotlin.Boolean
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class EmptyModelParam(
  public val `value`: JsonElement,
)

internal fun admitsEmptyModelParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = true
