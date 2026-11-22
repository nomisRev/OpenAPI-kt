package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * An image input block used within EvalItem content arrays.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class EvalItemInputImage(
  public val type: Type,
  @SerialName("image_url")
  public val imageUrl: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val detail: String? = null,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("input_image")
    InputImage("input_image"),
    ;
  }
}

internal fun admitsEvalItemInputImage(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsEvalItemInputImage_Type(property, json, exact) }
  && admitsRequired(value["image_url"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["detail"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "image_url", "detail" -> true; else -> false } }

internal fun admitsEvalItemInputImage_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, EvalItemInputImage.Type.serializer().descriptor)
