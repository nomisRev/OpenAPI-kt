package io.github.nomisrev.render.test.client.union.admits

import kotlin.Boolean
import kotlin.Double
import kotlin.Int
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Pet(
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val age: Int? = null,
  public val tag: String?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nick: Optional<String> = Optional.Absent,
  @Required
  public val home: String = "kennel",
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val weight: Double? = null,
  public val state: Color,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val mood: Color? = null,
  public val maybeMood: MaybeMood?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val laterMood: Optional<LaterMood> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val owner: Owner? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val toys: List<String>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val scores: Map<String, Int>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val anything: JsonElement? = null,
) {
  @Serializable
  public enum class LaterMood(
    public val `value`: String,
  ) {
    @SerialName("happy")
    Happy("happy"),
    @SerialName("sad")
    Sad("sad"),
    ;
  }

  @Serializable
  public enum class MaybeMood(
    public val `value`: String,
  ) {
    @SerialName("happy")
    Happy("happy"),
    @SerialName("sad")
    Sad("sad"),
    ;
  }
}

internal fun admitsPet(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["age"]) { property -> admitsInt(property, exact) }
  && admitsNullable(value["tag"], json, exact) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["nick"]) { property -> admitsString(property, json, exact) }
  && admitsRequired(value["home"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["weight"]) { property -> admitsDouble(property, json, exact) }
  && admitsRequired(value["state"]) { property -> admitsColor(property, json, exact) }
  && admitsOptionalEnum(value["mood"], json, exact) { property -> admitsColor(property, json, exact) }
  && admitsNullableEnum(value["maybeMood"], json, exact) { property -> admitsPet_MaybeMood(property, json, exact) }
  && admitsOptionalEnum(value["laterMood"], json, exact) { property -> admitsPet_LaterMood(property, json, exact) }
  && admitsOptional(value["owner"]) { property -> admitsOwner(property, json, exact) }
  && admitsOptional(value["toys"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsOptional(value["scores"]) { property -> (property as? JsonObject)?.values?.all { item -> admitsInt(item, exact) } == true }
  && admitsKeys(value, json) { key -> when (key) { "name", "age", "tag", "nick", "home", "weight", "state", "mood", "maybeMood", "laterMood", "owner", "toys", "scores", "anything" -> true; else -> false } }

internal fun admitsPet_LaterMood(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Pet.LaterMood.serializer().descriptor)

internal fun admitsPet_MaybeMood(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Pet.MaybeMood.serializer().descriptor)
