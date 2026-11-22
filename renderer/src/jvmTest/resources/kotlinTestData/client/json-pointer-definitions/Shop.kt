package io.github.nomisrev.render.test.client.json.pointer.definitions

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Shop(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val address: Address? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val billing: Address2? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Address(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val street: String? = null,
  )

  @Serializable
  public data class Address2(
    public val city: String,
  )
}
