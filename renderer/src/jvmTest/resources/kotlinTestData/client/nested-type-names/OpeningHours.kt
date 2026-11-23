package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class OpeningHours(
  @SerialName("0")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val _0: List<OpeningHours0>? = null,
  @SerialName("6")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val _6: List<OpeningHours6>? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class OpeningHours0(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val `open`: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val close: String? = null,
  )

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class OpeningHours6(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val `open`: String? = null,
  )
}
