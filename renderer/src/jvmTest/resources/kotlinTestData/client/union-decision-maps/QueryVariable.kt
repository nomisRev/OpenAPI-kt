package io.github.nomisrev.render.test.client.union.decision.maps

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class QueryVariable(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val values: Values? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Values(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val query: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val language: String? = null,
  )
}
