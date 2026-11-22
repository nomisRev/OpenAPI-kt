package io.github.nomisrev.render.test.client.json.pointer.definitions

import kotlin.Long
import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Order(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val buyer: Long? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val shipTo: Customer.Address? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val geo: Customer.Address.Geo? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val role: Customer.Role? = null,
)
