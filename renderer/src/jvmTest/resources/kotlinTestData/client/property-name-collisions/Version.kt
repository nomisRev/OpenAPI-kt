package io.github.nomisrev.render.test.client.`property`.name.collisions

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Version(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val _version: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val version: String? = null,
)
