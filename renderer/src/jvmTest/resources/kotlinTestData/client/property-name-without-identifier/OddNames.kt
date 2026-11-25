package io.github.nomisrev.render.test.client.`property`.name.without.identifier

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class OddNames(
  @SerialName("")
  public val property0: String,
  @SerialName("...")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val property1: Long? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: String? = null,
)
