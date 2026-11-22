package io.github.nomisrev.render.test.client.union.admits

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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable(with = Animal.Serializer::class)
public sealed interface Animal {
  @SerialName("cat")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Cat.Serializer::class)
  public data class Cat(
    public val meow: String,
  ) : Animal {
    public object Serializer : TaggedCaseSerializer<Cat>(Cat.generatedSerializer(), "kind", "cat")
  }

  @SerialName("dog")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Dog.Serializer::class)
  public data class Dog(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val bark: String? = null,
  ) : Animal {
    public object Serializer : TaggedCaseSerializer<Dog>(Dog.generatedSerializer(), "kind", "dog")
  }

  public object Serializer : JsonContentPolymorphicSerializer<Animal>(Animal::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Animal> = when (val tag = element.discriminatorValue("kind")) {
      "cat" -> Cat.serializer()
      "dog" -> Dog.serializer()
      else -> throw SerializationException("'kind' of Animal selects none of cat, dog: " + tag)
    }
  }
}

internal fun admitsAnimal(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && when (admitsTag(value, "kind")) {
  "cat" -> admitsAnimal_Cat(value, json, exact)
  "dog" -> admitsAnimal_Dog(value, json, exact)
  else -> false
}


internal fun admitsAnimal_Cat(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsTag(value, "kind").let { tag -> tag == "cat" }
  && admitsRequired(value["meow"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "meow", "kind" -> true; else -> false } }

internal fun admitsAnimal_Dog(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsTag(value, "kind").let { tag -> tag == "dog" }
  && admitsOptional(value["bark"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "bark", "kind" -> true; else -> false } }
