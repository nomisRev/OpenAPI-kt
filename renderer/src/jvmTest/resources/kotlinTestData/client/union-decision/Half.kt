package io.github.nomisrev.render.test.client.union.decision

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Half(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val x: String? = null,
  public val y: String,
)
