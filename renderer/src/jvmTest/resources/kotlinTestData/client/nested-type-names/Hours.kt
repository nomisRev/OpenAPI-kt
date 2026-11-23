package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Hours(
  @SerialName("0")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val _0: Hours0? = null,
  @SerialName("1")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val _1: Hours1? = null,
  @SerialName("14")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val _14: Hours14? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Hours0(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val `open`: String? = null,
  )

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Hours1(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val close: String? = null,
    @SerialName("2")
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val _2: Hours12? = null,
  ) {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Hours12(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val note: String? = null,
    )
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Hours14(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val `open`: String? = null,
  )
}
