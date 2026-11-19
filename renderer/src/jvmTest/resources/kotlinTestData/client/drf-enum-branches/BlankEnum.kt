package io.github.nomisrev.render.test.client.drf.`enum`.branches

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class BlankEnum(
  public val `value`: String,
) {
  @SerialName("")
  Empty(""),
  ;
}
