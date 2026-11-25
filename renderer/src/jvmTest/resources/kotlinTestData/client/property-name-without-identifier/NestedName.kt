package io.github.nomisrev.render.test.client.`property`.name.without.identifier

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class NestedName(
  @SerialName("...")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val property0: Property0? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Property0(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val a: String? = null,
  )
}
