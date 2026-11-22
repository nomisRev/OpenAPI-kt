package io.github.nomisrev.render.test.client.json.pointer.response.body

import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Summary(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val user: Users.IdPath.Get.Response? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val order: Orders.Get.Response.OkBody? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val problem: Orders.Get.Response.NotFoundBody? = null,
)
