package io.github.nomisrev.render.test.client.json.pointer.definitions

import kotlin.Double
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Customer(
  public val id: Long,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val home: Address? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val role: Role? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Address(
    public val city: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val geo: Geo? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val country: Country? = null,
  ) {
    @Serializable
    public data class Geo(
      public val lat: Double,
    )
  }

  @Serializable
  public enum class Role(
    public val `value`: String,
  ) {
    @SerialName("admin")
    Admin("admin"),
    @SerialName("member")
    Member("member"),
    ;
  }
}
