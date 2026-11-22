package io.github.nomisrev.render.test.client.json.pointer.reference

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class User(
  public val id: Long,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val name: String? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val address: Address? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val role: Role? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val tags: List<Tags>? = null,
) {
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Address(
    public val city: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val street: String? = null,
  )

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

  @Serializable
  public data class Tags(
    public val label: String,
  )
}
