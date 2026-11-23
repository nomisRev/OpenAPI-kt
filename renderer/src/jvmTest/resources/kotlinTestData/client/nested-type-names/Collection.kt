package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Collection(
  @SerialName("2a9b8fa8-88b7-4f6e-a2d1-0f0a5b3c9d1e")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val _2a9b8fa888b74f6eA2d10f0a5b3c9d1e: Collection2a9b8fa888b74f6eA2d10f0a5b3c9d1e? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Collection2a9b8fa888b74f6eA2d10f0a5b3c9d1e(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val name: String? = null,
  )
}
