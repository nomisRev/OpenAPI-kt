package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class MessagePhase(
  public val `value`: String,
) {
  @SerialName("commentary")
  Commentary("commentary"),
  @SerialName("final_answer")
  FinalAnswer("final_answer"),
  ;
}

internal fun admitsMessagePhase(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, MessagePhase.serializer().descriptor)
