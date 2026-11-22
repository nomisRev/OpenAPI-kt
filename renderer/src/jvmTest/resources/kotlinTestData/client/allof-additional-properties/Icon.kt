package io.github.nomisrev.render.test.client.allof.additional.properties

import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
public enum class Icon(
  public val `value`: String,
) {
  @SerialName("icon://appstore")
  IconAppstore("icon://appstore"),
  @SerialName("icon://bitcoin")
  IconBitcoin("icon://bitcoin"),
  ;
}

internal fun admitsIcon(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, Icon.serializer().descriptor)
