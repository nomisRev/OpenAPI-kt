package io.github.nomisrev.render.test.client.`property`.name.collisions

import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Control(
  @SerialName("first-name")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val firstName: String? = null,
  @SerialName("last_name")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val lastName: String? = null,
  @SerialName("@id")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val id: String? = null,
)
