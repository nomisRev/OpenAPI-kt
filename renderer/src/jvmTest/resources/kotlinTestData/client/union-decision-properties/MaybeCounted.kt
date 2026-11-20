package io.github.nomisrev.render.test.client.union.decision.properties

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class MaybeCounted(
  public val amount: Long?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val note: String? = null,
)
