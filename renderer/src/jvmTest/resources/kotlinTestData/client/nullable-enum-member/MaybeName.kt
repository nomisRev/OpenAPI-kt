package io.github.nomisrev.render.test.client.nullable.`enum`.member

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class MaybeName(
  public val `value`: String,
) {
  @SerialName("alpha")
  Alpha("alpha"),
  @SerialName("beta")
  Beta("beta"),
  ;
}
