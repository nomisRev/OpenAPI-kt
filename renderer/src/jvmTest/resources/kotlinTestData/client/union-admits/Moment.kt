package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.jvm.JvmInline
import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class Moment(
  public val `value`: Instant,
)

internal fun admitsMoment(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsInstant(value, json, exact)
