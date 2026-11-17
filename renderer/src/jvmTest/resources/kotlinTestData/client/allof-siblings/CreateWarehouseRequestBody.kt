package io.github.nomisrev.render.test.client.allof.siblings

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class CreateWarehouseRequestBody(
  @SerialName("warehouse_id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val warehouseId: String? = null,
  public val name: String,
  @SerialName("origin_address")
  public val originAddress: Address,
)
