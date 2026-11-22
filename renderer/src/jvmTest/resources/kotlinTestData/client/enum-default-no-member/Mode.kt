package io.github.nomisrev.render.test.client.`enum`.default.no.member

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class Mode(
  public val `value`: String,
) {
  @SerialName("fast")
  Fast("fast"),
  @SerialName("slow")
  Slow("slow"),
  ;
}
