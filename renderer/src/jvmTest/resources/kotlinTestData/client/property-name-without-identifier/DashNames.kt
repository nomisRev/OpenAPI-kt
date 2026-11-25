package io.github.nomisrev.render.test.client.`property`.name.without.identifier

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class DashNames(
  @SerialName("--")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val property0: String? = null,
  @SerialName("_")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val property1: String? = null,
)
