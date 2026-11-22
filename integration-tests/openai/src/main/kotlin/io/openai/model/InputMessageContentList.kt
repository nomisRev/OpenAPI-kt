package io.openai.model

import kotlin.Boolean
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement

/**
 * A list of one or many input items to the model, containing different content 
 * types.
 *
 */
@JvmInline
@Serializable
public value class InputMessageContentList(
  public val items: List<InputContent>,
)

internal fun admitsInputMessageContentList(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = (value as? JsonArray)?.all { item -> admitsInputContent(item, json, exact) } == true
