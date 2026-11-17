package io.github.nomisrev.render.test.client.allof.siblings

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * Active Directory user information.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class User(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val objectId: String? = null,
  public val objectType: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val accountEnabled: Boolean? = null,
  public val displayName: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val manager: Manager? = null,
) {
  /**
   * Represents a directory object.
   */
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Manager(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val objectId: String? = null,
    public val objectType: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val level: Long? = null,
  )
}
