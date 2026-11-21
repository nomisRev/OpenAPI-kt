package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class GrammarSyntax1(
  public val `value`: String,
) {
  @SerialName("lark")
  Lark("lark"),
  @SerialName("regex")
  Regex("regex"),
  ;
}

internal fun admitsGrammarSyntax1(`value`: JsonElement, json: Json): Boolean = admitsEnum(value, json, GrammarSyntax1.serializer().descriptor)
