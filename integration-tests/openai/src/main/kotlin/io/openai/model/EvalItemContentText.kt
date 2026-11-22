package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * A text input to the model.
 *
 */
@JvmInline
@Serializable
public value class EvalItemContentText(
  public val `value`: String,
)

internal fun admitsEvalItemContentText(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsString(value, json, exact)
