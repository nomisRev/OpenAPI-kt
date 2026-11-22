package io.github.nomisrev.render.test.client.json.pointer.request.body

import kotlin.Long
import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Parcel(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val recipient: Orders.Post.Recipient? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val quantity: Long? = null,
)
