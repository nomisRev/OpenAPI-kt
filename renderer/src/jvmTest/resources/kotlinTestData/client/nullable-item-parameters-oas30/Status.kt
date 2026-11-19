package io.github.nomisrev.render.test.client.nullable.item.parameters.oas30

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class Status(
  public val `value`: String,
) {
  @SerialName("open")
  Open("open"),
  @SerialName("closed")
  Closed("closed"),
  ;
}
