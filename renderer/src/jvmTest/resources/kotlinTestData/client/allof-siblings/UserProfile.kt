package io.github.nomisrev.render.test.client.allof.siblings

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * Represents a directory object.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class UserProfile(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val objectId: String? = null,
  public val objectType: String,
  public val nickname: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val bio: String? = null,
)
