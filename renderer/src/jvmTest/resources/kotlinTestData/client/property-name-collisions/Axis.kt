package io.github.nomisrev.render.test.client.`property`.name.collisions

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Axis(
  @SerialName("x-axis")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val xAxis2: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val xAxis: String? = null,
)
