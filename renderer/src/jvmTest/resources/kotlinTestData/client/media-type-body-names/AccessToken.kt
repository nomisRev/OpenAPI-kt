package io.github.nomisrev.render.test.client.media.type.body.names

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class AccessToken(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val code: String? = null,
)
