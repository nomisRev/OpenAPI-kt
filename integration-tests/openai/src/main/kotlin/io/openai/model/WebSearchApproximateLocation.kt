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
 * The approximate location of the user.
 *
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class WebSearchApproximateLocation(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val type: Type? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val country: Optional<String> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val region: Optional<String> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val city: Optional<String> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val timezone: Optional<String> = Optional.Absent,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("approximate")
    Approximate("approximate"),
    ;
  }
}

internal fun admitsWebSearchApproximateLocation(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptionalEnum(value["type"], json, exact) { property -> admitsWebSearchApproximateLocation_Type(property, json, exact) }
  && admitsOptional(value["country"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["region"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["city"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["timezone"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "type", "country", "region", "city", "timezone" -> true; else -> false } }

internal fun admitsWebSearchApproximateLocation_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, WebSearchApproximateLocation.Type.serializer().descriptor)
