package io.github.nomisrev.render.test.client.multipart.nullable.`field`

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Payment(
  public val account: String,
  public val redirect: String?,
  public val amount: Long?,
  public val meta: Meta?,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val note: String? = null,
) {
  @Serializable
  public data class Meta(
    public val tag: String,
  )
}
