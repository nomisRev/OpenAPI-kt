package io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class DeclaredName(
  public val `value`: String,
) {
  @SerialName("alpha")
  Alpha("alpha"),
  @SerialName("beta")
  Beta("beta"),
  ;
}
