package io.openai.model

import kotlin.Boolean
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement

/**
 * Flattened batched actions for `computer_use`. Each action includes an
 * `type` discriminator and action-specific fields.
 *
 */
@JvmInline
@Serializable
public value class ComputerActionList(
  public val items: List<ComputerAction>,
)

internal fun admitsComputerActionList(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = (value as? JsonArray)?.all { item -> admitsComputerAction(item, json, exact) } == true
