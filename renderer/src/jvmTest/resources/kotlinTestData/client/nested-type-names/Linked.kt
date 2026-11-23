package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Linked(
  @SerialName("@context")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val context: Context? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: String? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Context(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val vocab: String? = null,
  )
}
