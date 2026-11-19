package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Card(
  public val type: Type,
  public val number: String,
) {
  @Serializable
  public enum class Type(
    public val `value`: String,
  ) {
    @SerialName("card")
    Card("card"),
    ;
  }
}
