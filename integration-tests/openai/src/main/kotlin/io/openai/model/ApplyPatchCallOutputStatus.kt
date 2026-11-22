package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class ApplyPatchCallOutputStatus(
  public val `value`: String,
) {
  @SerialName("completed")
  Completed("completed"),
  @SerialName("failed")
  Failed("failed"),
  ;
}

internal fun admitsApplyPatchCallOutputStatus(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, ApplyPatchCallOutputStatus.serializer().descriptor)
