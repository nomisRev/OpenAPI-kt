package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.OptIn
import kotlin.jvm.JvmInline
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@OptIn(ExperimentalUuidApi::class)
@Serializable
public value class Key(
  public val `value`: Uuid,
)

internal fun admitsKey(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsUuid(value, json, exact)
