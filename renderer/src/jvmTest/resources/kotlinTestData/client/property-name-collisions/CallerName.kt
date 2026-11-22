package io.github.nomisrev.render.test.client.`property`.name.collisions

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class CallerName(
  @SerialName("caller-name")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val callerName: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val caller_name: String? = null,
)
