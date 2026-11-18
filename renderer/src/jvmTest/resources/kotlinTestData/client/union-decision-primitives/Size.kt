package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class Size(
  public val `value`: String,
) {
  @SerialName("small")
  Small("small"),
  @SerialName("large")
  Large("large"),
  ;
}
