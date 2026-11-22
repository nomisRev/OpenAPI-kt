package io.openai.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@OptIn(ExperimentalSerializationApi::class)
@JsonClassDiscriminator("type")
@Serializable
public sealed interface ComputerAction {
  /**
   * A click action.
   */
  @SerialName("click")
  @Serializable
  public data class Click(
    public val button: ClickButtonType,
    public val x: Long,
    public val y: Long,
  ) : ComputerAction

  /**
   * A double click action.
   */
  @SerialName("double_click")
  @Serializable
  public data class DoubleClick(
    public val x: Long,
    public val y: Long,
  ) : ComputerAction

  /**
   * A drag action.
   */
  @SerialName("drag")
  @Serializable
  public data class Drag(
    public val path: List<CoordParam>,
  ) : ComputerAction

  /**
   * A collection of keypresses the model would like to perform.
   */
  @SerialName("keypress")
  @Serializable
  public data class Keypress(
    public val keys: List<String>,
  ) : ComputerAction

  /**
   * A mouse move action.
   */
  @SerialName("move")
  @Serializable
  public data class Move(
    public val x: Long,
    public val y: Long,
  ) : ComputerAction

  @Serializable
  @SerialName("screenshot")
  public data object Screenshot : ComputerAction

  /**
   * A scroll action.
   */
  @SerialName("scroll")
  @Serializable
  public data class Scroll(
    public val x: Long,
    public val y: Long,
    @SerialName("scroll_x")
    public val scrollX: Long,
    @SerialName("scroll_y")
    public val scrollY: Long,
  ) : ComputerAction

  /**
   * An action to type in text.
   */
  @SerialName("type")
  @Serializable
  public data class Type(
    public val text: String,
  ) : ComputerAction

  @Serializable
  @SerialName("wait")
  public data object Wait : ComputerAction
}

internal fun admitsComputerAction(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "click" -> admitsComputerAction_Click(body, json, exact)
    "double_click" -> admitsComputerAction_DoubleClick(body, json, exact)
    "drag" -> admitsComputerAction_Drag(body, json, exact)
    "keypress" -> admitsComputerAction_Keypress(body, json, exact)
    "move" -> admitsComputerAction_Move(body, json, exact)
    "screenshot" -> admitsUnit(body, json)
    "scroll" -> admitsComputerAction_Scroll(body, json, exact)
    "type" -> admitsComputerAction_Type(body, json, exact)
    "wait" -> admitsUnit(body, json)
    else -> false
  }
}

internal fun admitsComputerAction_Click(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["button"]) { property -> admitsClickButtonType(property, json, exact) }
  && admitsRequired(value["x"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["y"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "button", "x", "y" -> true; else -> false } }

internal fun admitsComputerAction_DoubleClick(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["x"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["y"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "x", "y" -> true; else -> false } }

internal fun admitsComputerAction_Drag(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["path"]) { property -> (property as? JsonArray)?.all { item -> admitsCoordParam(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "path" }

internal fun admitsComputerAction_Keypress(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["keys"]) { property -> (property as? JsonArray)?.all { item -> admitsString(item, json, exact) } == true }
  && admitsKeys(value, json) { key -> key == "keys" }

internal fun admitsComputerAction_Move(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["x"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["y"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "x", "y" -> true; else -> false } }

internal fun admitsComputerAction_Scroll(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["x"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["y"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["scroll_x"]) { property -> admitsLong(property, exact) }
  && admitsRequired(value["scroll_y"]) { property -> admitsLong(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "x", "y", "scroll_x", "scroll_y" -> true; else -> false } }

internal fun admitsComputerAction_Type(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "text" }
