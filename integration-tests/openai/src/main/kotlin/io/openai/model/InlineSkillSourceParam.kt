package io.openai.model

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Inline skill payload
 */
@Serializable
public data class InlineSkillSourceParam(
  @Required
  public val type: Type = Type.Base64,
  @SerialName("media_type")
  @Required
  public val mediaType: MediaType = MediaType.ApplicationZip,
  public val `data`: String,
) {
  @Serializable
  public enum class MediaType(
    public val `value`: String,
  ) {
    @SerialName("application/zip")
    ApplicationZip("application/zip"),
    ;
  }

  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("base64")
    Base64("base64"),
    ;
  }
}

internal fun admitsInlineSkillSourceParam(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsInlineSkillSourceParam_Type(property, json, exact) }
  && admitsRequired(value["media_type"]) { property -> admitsInlineSkillSourceParam_MediaType(property, json, exact) }
  && admitsRequired(value["data"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "media_type", "data" -> true; else -> false } }

internal fun admitsInlineSkillSourceParam_MediaType(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, InlineSkillSourceParam.MediaType.serializer().descriptor)

internal fun admitsInlineSkillSourceParam_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, InlineSkillSourceParam.Type.serializer().descriptor)
