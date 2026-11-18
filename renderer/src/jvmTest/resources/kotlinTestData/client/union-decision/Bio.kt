package io.github.nomisrev.render.test.client.union.decision

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Bio(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val nick: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val about: String? = null,
)
