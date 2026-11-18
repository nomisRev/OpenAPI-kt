package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class Color(
  public val `value`: String,
) {
  @SerialName("red")
  Red("red"),
  @SerialName("green")
  Green("green"),
  ;
}
