package io.github.nomisrev.render.test.client.union.decision

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Card(
  public val method: Method,
  public val channel: Channel,
  public val number: String,
) {
  @Serializable
  public enum class Channel(
    public val `value`: String,
  ) {
    @SerialName("web")
    Web("web"),
    ;
  }

  @Serializable
  public enum class Method(
    public val `value`: String,
  ) {
    @SerialName("card")
    Card("card"),
    ;
  }
}
