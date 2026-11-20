package io.github.nomisrev.render.test.client.union.sibling.properties

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

@OptIn(ExperimentalSerializationApi::class)
@JsonClassDiscriminator("kind")
@Serializable
public sealed interface Record {
  @SerialName("A")
  @Serializable
  public data class A(
    public val `value`: String,
  ) : Record

  @SerialName("MX")
  @Serializable
  public data class MX(
    public val priority: Long,
  ) : Record
}
