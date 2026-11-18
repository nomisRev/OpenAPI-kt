package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class Light(
  public val `value`: String,
) {
  @SerialName("green")
  Green("green"),
  @SerialName("amber")
  Amber("amber"),
  ;
}
