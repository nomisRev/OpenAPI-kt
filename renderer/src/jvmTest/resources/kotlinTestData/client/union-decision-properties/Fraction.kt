package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Double
import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Fraction(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val total: Double? = null,
)
