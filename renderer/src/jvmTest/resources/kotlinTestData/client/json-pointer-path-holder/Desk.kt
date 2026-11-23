package io.github.nomisrev.render.test.client.json.pointer.path.holder

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Desk(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val body: V1.Service.Post.Body? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val recipient: V1.Service.Post.Body.Recipient? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val sort: V1.Service.Post.Sort? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val service: Service? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val receipt: V1.Service.Post.Response.OkBody? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val owner: V1.Service.Post.Response.OkBody.Owner? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val problem: V1.Service.Post.Response.NotFoundBody? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val account: Accounts.Id.Post.Response? = null,
) {
  @Serializable
  public enum class Service(
    public val `value`: String,
  ) {
    @SerialName("payments")
    Payments("payments"),
    @SerialName("bulk")
    Bulk("bulk"),
    ;
  }
}
