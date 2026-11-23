package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.Int
import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Vrrp(
  @SerialName("{vrrp_group}")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val vrrpGroup: VrrpGroup? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class VrrpGroup(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val priority: Int? = null,
  )
}
