package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.jvm.JvmInline
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@JvmInline
@Serializable
public value class Day(
  public val `value`: LocalDate,
)

internal fun admitsDay(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsLocalDate(value, json, exact)
