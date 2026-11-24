package io.github.nomisrev.render.test.client.list.default

import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Required
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Schedule(
  @Required
  public val active: List<Active?> = listOf(null, Active.Start),
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: String? = null,
) {
  @Serializable
  public enum class Active(
    public val `value`: String,
  ) {
    @SerialName("start")
    Start("start"),
    @SerialName("stop")
    Stop("stop"),
    ;
  }
}
