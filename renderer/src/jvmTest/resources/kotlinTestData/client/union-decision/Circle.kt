package io.github.nomisrev.render.test.client.union.decision

import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Circle(
  public val radius: Double,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val color: String? = null,
)
