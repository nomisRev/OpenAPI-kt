package io.openai.model

import kotlin.Boolean
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement

/**
 * A list of inputs, each of which may be either an input text, output text, input
 * image, or input audio object.
 *
 */
@JvmInline
@Serializable
public value class EvalItemContentArray(
  public val items: List<EvalItemContentItem>,
)

internal fun admitsEvalItemContentArray(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = (value as? JsonArray)?.all { item -> admitsEvalItemContentItem(item, json, exact) } == true
