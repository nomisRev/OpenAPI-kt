package io.github.nomisrev.render.test.client.union.decision.properties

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

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Known(
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val level: Level? = null,
) {
  @Serializable
  public enum class Level(
    public val `value`: String,
  ) {
    @SerialName("low")
    Low("low"),
    @SerialName("high")
    High("high"),
    ;
  }
}

internal fun admitsKnown(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["level"], json, exact) { property -> admitsKnown_Level(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "name", "level" -> true; else -> false } }

internal fun admitsKnown_Level(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Known.Level.serializer().descriptor)
