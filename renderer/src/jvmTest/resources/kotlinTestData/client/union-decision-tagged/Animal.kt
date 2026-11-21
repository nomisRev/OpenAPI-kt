package io.github.nomisrev.render.test.client.union.decision.tagged

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement

@Serializable(with = Animal.Serializer::class)
public sealed interface Animal {
  public val name: String?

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

  @SerialName("canine")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Canine.Serializer::class)
  public data class Canine(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    override val name: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val barks: Boolean? = null,
  ) : Animal {
    public object Serializer : TaggedCaseSerializer<Canine>(Canine.generatedSerializer(), "species", "canine")
  }

  public object Serializer : JsonContentPolymorphicSerializer<Animal>(Animal::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Animal> = when (val tag = element.discriminatorValue("species")) {
      "feline" -> Feline.serializer()
      "canine" -> Canine.serializer()
      else -> throw SerializationException("'species' of Animal selects none of feline, canine: " + tag)
    }
  }
}
