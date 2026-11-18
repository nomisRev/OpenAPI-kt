package io.github.nomisrev.render.test.client.union.decision

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Bank(
  public val method: Method,
  public val channel: Channel,
  public val iban: String,
) {
  @Serializable
  public enum class Channel(
    public val `value`: String,
  ) {
    @SerialName("branch")
    Branch("branch"),
    ;
  }

  @Serializable
  public enum class Method(
    public val `value`: String,
  ) {
    @SerialName("bank")
    Bank("bank"),
    ;
  }
}
