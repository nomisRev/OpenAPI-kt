package io.github.nomisrev.render.test.client.union.decision.ambiguous

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Detailed(
  public val message: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val detail: String? = null,
)
