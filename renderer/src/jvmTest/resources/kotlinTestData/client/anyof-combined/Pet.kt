package io.github.nomisrev.render.test.client.anyof.combined

import kotlin.Boolean
import kotlin.OptIn
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

@OptIn(ExperimentalSerializationApi::class)
@JsonClassDiscriminator("kind")
@Serializable
public sealed interface Pet {
  @SerialName("cat")
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Cat(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val meows: Boolean? = null,
  ) : Pet

  @SerialName("dog")
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Dog(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val barks: Boolean? = null,
  ) : Pet
}
