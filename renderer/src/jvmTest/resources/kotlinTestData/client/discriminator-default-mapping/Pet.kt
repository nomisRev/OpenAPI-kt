package io.github.nomisrev.render.test.client.discriminator.default.mapping

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Pet.Serializer::class)
public sealed interface Pet {
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Cat.Serializer::class)
  public data class Cat(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val meows: Boolean? = null,
  ) : Pet {
    public object Serializer : TaggedCaseSerializer<Cat>(Cat.generatedSerializer(), "petType", "cat")
  }

  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Dog.Serializer::class)
  public data class Dog(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val barks: Boolean? = null,
  ) : Pet {
    public object Serializer : TaggedCaseSerializer<Dog>(Dog.generatedSerializer(), "petType", "dog")
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class OtherPet(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val petType: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val name: String? = null,
  ) : Pet

  public object Serializer : KSerializer<Pet> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.discriminator.default.mapping.Pet", PolymorphicKind.SEALED) {
      element("Cat", Cat.serializer().descriptor)
      element("Dog", Dog.serializer().descriptor)
      element("OtherPet", OtherPet.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Pet {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["petType"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "cat" -> json.decodeCase("Pet", "Cat", Cat.serializer(), value)
        "dog" -> json.decodeCase("Pet", "Dog", Dog.serializer(), value)
        else -> when {
          "petType" !in value || admitsPet_OtherPet(value, json, false) -> json.decodeCase("Pet", "OtherPet", OtherPet.serializer(), value)
          else -> throw UnionSerializationException(value, "expected 'petType' to be one of [cat, dog]")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Pet) {
      when(value) {
        is Cat -> encoder.encodeSerializableValue(Cat.serializer(), value)
        is Dog -> encoder.encodeSerializableValue(Dog.serializer(), value)
        is OtherPet -> encoder.encodeSerializableValue(OtherPet.serializer(), value)
      }
    }
  }
}

internal fun admitsPet_Cat(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsTag(value, "petType").let { tag -> tag == "cat" }
  && admitsOptional(value["meows"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "meows", "petType" -> true; else -> false } }

internal fun admitsPet_Dog(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsTag(value, "petType").let { tag -> tag == "dog" }
  && admitsOptional(value["barks"]) { property -> admitsBoolean(property, exact) }
  && admitsKeys(value, json) { key -> when (key) { "barks", "petType" -> true; else -> false } }

internal fun admitsPet_OtherPet(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["petType"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["name"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "petType", "name" -> true; else -> false } }
