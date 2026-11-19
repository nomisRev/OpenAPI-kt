package io.github.nomisrev.render.test.client.drf.`enum`.branches

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class SourceEnum(
  public val `value`: String,
) {
  @SerialName("a")
  A("a"),
  @SerialName("b")
  B("b"),
  ;
}
