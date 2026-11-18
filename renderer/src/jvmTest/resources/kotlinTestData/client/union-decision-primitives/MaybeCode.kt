package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class MaybeCode(
  public val `value`: String,
) {
  `300`("300"),
  @SerialName("null")
  Null("null"),
  ;
}
