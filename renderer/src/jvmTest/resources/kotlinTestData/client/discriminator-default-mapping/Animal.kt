package io.github.nomisrev.render.test.client.discriminator.default.mapping

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement

@Serializable(with = Animal.Serializer::class)
public sealed interface Animal {
  public val name: String?

  @SerialName("Animal")
  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Default(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val species: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val name: String? = null,
  ) : Animal

  @SerialName("feline")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Feline.Serializer::class)
  public data class Feline(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val name: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val meows: Boolean? = null,
  ) : Animal {
    public object Serializer : TaggedCaseSerializer<Feline>(Feline.generatedSerializer(), "species", "feline")
  }

  public object Serializer : JsonContentPolymorphicSerializer<Animal>(Animal::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Animal> = when (element.discriminatorValue("species")) {
      "feline" -> Feline.serializer()
      else -> Default.serializer()
    }
  }
}
