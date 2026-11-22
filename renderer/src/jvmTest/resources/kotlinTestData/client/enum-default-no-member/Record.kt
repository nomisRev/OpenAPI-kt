package io.github.nomisrev.render.test.client.`enum`.default.no.member

import kotlin.String
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Record(
  public val status: Status,
  @Required
  public val kind: Kind = Kind.A,
) {
  @Serializable
  public enum class Kind(
    public val `value`: String,
  ) {
    @SerialName("a")
    A("a"),
    @SerialName("b")
    B("b"),
    ;
  }

  @Serializable
  public enum class Status(
    public val `value`: String,
  ) {
    @SerialName("delivered")
    Delivered("delivered"),
    @SerialName("expired")
    Expired("expired"),
    ;
  }
}
