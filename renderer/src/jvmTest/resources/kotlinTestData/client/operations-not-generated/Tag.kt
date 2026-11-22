package io.github.nomisrev.render.test.client.operations.not.generated

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Tag(
  @SerialName("Key")
  public val key: String,
  @SerialName("Value")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val `value`: String? = null,
)
