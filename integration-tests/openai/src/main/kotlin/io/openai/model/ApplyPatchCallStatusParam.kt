package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class ApplyPatchCallStatusParam(
  public val `value`: String,
) {
  @SerialName("in_progress")
  InProgress("in_progress"),
  @SerialName("completed")
  Completed("completed"),
  ;
}

internal fun admitsApplyPatchCallStatusParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ApplyPatchCallStatusParam.serializer().descriptor)
