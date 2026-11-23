package io.github.nomisrev.render.test.client.nested.type.names

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class DollarId(
  @SerialName("${'$'}id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val dollarId: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val id: String? = null,
)
