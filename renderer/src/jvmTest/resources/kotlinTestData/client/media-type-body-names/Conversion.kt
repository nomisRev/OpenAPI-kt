package io.github.nomisrev.render.test.client.media.type.body.names

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Conversion(
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val protocol: Protocol? = null,
) {
  @Serializable
  public enum class Protocol(
    public val `value`: String,
  ) {
    @SerialName("http")
    Http("http"),
    @SerialName("https")
    Https("https"),
    ;
  }
}
