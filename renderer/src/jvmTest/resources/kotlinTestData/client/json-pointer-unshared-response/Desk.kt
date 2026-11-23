package io.github.nomisrev.render.test.client.json.pointer.unshared.response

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
  public val volume: Volume? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val region: Region? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val detail: Detail? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val snapshot: Snapshots.Get.Response? = null,
) {
  @Serializable
  public data class Detail(
    public val detail: String,
  )

  @Serializable
  public enum class Region(
    public val `value`: String,
  ) {
    @SerialName("ams")
    Ams("ams"),
    @SerialName("nyc")
    Nyc("nyc"),
    ;
  }

  @Serializable
  public data class Volume(
    public val id: String,
    public val region: Region,
  ) {
    @Serializable
    public enum class Region(
      public val `value`: String,
    ) {
      @SerialName("ams")
      Ams("ams"),
      @SerialName("nyc")
      Nyc("nyc"),
      ;
    }
  }
}
