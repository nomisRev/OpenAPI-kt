package io.github.nomisrev.render.test.client.schema.names.same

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
public data class Metadata2(
  public val kind: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val b: String? = null,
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

internal fun admitsMetadata2(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["kind"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["b"]) { property -> admitsString(property, json, exact) }
  && admitsOptionalEnum(value["level"], json, exact) { property -> admitsMetadata2_Level(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "kind", "b", "level" -> true; else -> false } }

internal fun admitsMetadata2_Level(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Metadata2.Level.serializer().descriptor)
