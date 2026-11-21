package io.openai.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class ApproximateLocation(
  @Required
  public val type: Type = Type.Approximate,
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

internal fun admitsApproximateLocation(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsRequired(value["type"]) { property -> admitsApproximateLocation_Type(property, json) }
  && admitsOptional(value["country"]) { property -> admitsString(property, json) }
  && admitsOptional(value["region"]) { property -> admitsString(property, json) }
  && admitsOptional(value["city"]) { property -> admitsString(property, json) }
  && admitsOptional(value["timezone"]) { property -> admitsString(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "type", "country", "region", "city", "timezone" -> true; else -> false } }

internal fun admitsApproximateLocation_Type(`value`: JsonElement, json: Json): Boolean = admitsEnum(value, json, ApproximateLocation.Type.serializer().descriptor)
