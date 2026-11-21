package io.github.model

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class ProjectsV2FieldSingleSelectOption(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val color: Color? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val description: String? = null,
) {
  @Serializable
  public enum class Color {
    BLUE,
    GRAY,
    GREEN,
    ORANGE,
    PINK,
    PURPLE,
    RED,
    YELLOW,
  }
}

internal fun admitsProjectsV2FieldSingleSelectOption(`value`: JsonElement, json: Json): Boolean = value is JsonObject
  && admitsOptional(value["name"]) { property -> admitsString(property, json) }
  && admitsOptionalEnum(value["color"], json) { property -> admitsProjectsV2FieldSingleSelectOption_Color(property, json) }
  && admitsOptional(value["description"]) { property -> admitsString(property, json) }
  && admitsKeys(value, json) { key -> when (key) { "name", "color", "description" -> true; else -> false } }

internal fun admitsProjectsV2FieldSingleSelectOption_Color(`value`: JsonElement, json: Json): Boolean = admitsEnum(value, json, ProjectsV2FieldSingleSelectOption.Color.serializer().descriptor)
