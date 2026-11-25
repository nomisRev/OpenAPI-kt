package io.github.nomisrev.render.test.client.json.pointer.through.reference

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Branding(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val logo: Logo? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Logo(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val full: Full? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val square: Full? = null,
  ) {
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Full(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val image: Image? = null,
    ) {
      @OptIn(ExperimentalSerializationApi::class)
      @Serializable
      public data class Image(
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        public val src: String? = null,
      )
    }
  }
}
