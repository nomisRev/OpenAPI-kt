package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class BothContexts(
  @SerialName("@context")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val atContext: AtContext? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val context: Context? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class AtContext(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val vocab: String? = null,
  )

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Context(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val plain: String? = null,
  )
}
