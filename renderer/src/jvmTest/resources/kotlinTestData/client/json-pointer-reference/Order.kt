package io.github.nomisrev.render.test.client.json.pointer.reference

import kotlin.Long
import kotlin.OptIn
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Order(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val buyer: Long? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val shipping: User.Address? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val role: User.Role? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val tags: List<User.Tags>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val firstTag: User.Tags? = null,
)
