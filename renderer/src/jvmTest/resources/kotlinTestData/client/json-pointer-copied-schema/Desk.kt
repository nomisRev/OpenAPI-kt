package io.github.nomisrev.render.test.client.json.pointer.copied.schema

import kotlin.Long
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
  public val member: Member? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val item: Item? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val problem: Problem? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val order: Order? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val created: Created? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val vendor: Vendor? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val sort: Users.Get.Sort? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val `field`: Users.Get.Fields? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val pkg: Packages.PkgPath.Pkg? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val rank: Teams.Rank? = null,
) {
  @Serializable
  public data class Created(
    public val title: String,
  )

  @Serializable
  public data class Item(
    public val label: String,
  )

  @Serializable
  public data class Member(
    public val office: Office,
  ) {
    @Serializable
    public data class Office(
      public val floor: Long,
    )
  }

  @Serializable
  public enum class Order(
    public val `value`: String,
  ) {
    @SerialName("asc")
    Asc("asc"),
    @SerialName("desc")
    Desc("desc"),
    ;
  }

  @Serializable
  public data class Problem(
    public val message: String,
  )

  @Serializable
  public enum class Vendor {
    TESLA,
    BMW,
  }
}
