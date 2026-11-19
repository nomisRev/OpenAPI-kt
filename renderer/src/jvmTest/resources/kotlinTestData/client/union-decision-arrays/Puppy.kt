package io.github.nomisrev.render.test.client.union.decision.arrays

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Puppy(
  public val name: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val tricks: Long? = null,
)
