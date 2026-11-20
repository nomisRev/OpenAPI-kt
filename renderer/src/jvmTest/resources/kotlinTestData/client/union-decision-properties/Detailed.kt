package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Detailed(
  public val message: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val errors: List<Problem>? = null,
)
