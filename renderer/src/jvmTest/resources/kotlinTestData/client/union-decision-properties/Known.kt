package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Known(
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val level: Level? = null,
) {
  @Serializable
  public enum class Level(
    public val `value`: String,
  ) {
    @SerialName("low")
    Low("low"),
    @SerialName("high")
    High("high"),
    ;
  }
}
