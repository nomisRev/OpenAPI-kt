package io.github.model

import kotlin.Boolean
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class PublicEvent(
  public val `value`: JsonElement,
)

internal fun admitsPublicEvent(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = true
