package io.github.nomisrev.render.test.client.list.default

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class State(
  public val `value`: String,
) {
  @SerialName("on")
  On("on"),
  @SerialName("off")
  Off("off"),
  ;
}
