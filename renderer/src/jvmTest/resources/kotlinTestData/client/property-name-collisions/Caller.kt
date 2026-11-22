package io.github.nomisrev.render.test.client.`property`.name.collisions

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Caller(
  @SerialName("caller-type")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val callerType: CallerType? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val caller_type: Caller_type? = null,
  @SerialName("caller-info")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val callerInfo: CallerInfo? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val caller_info: Caller_info? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class CallerInfo(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val first: String? = null,
  )

  @Serializable
  public enum class CallerType(
    public val `value`: String,
  ) {
    @SerialName("business")
    Business("business"),
    @SerialName("consumer")
    Consumer("consumer"),
    ;
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Caller_info(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val second: String? = null,
  )

  @Serializable
  public enum class Caller_type(
    public val `value`: String,
  ) {
    @SerialName("landline")
    Landline("landline"),
    @SerialName("mobile")
    Mobile("mobile"),
    ;
  }
}
