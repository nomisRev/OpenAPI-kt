package io.github.nomisrev.render.test.client.discriminated.additional.properties

import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.Set
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject

@Serializable(with = Pet.Serializer::class)
public sealed interface Pet {
  public val name: String

  @SerialName("Pet")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Default.Serializer::class)
  public data class Default(
    override val name: String,
    public val additional: JsonObject? = null,
  ) : Pet {
    public object AdditionalPropertiesSerializer : KSerializer<Default> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("name")

      override fun serialize(encoder: Encoder, `value`: Default) {
        val json = (encoder as JsonEncoder).json
        val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
        val content = mutableMapOf<String, JsonElement>()
        known.forEach {
          if (it.key != "additional") {
            content[it.key] = it.value
          }
        }
        value.additional?.forEach {
          require(it.key !in knownNames) {
            "Default.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): Default {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }

    public object Serializer : TaggedCaseSerializer<Default>(AdditionalPropertiesSerializer, "petType", "Pet")
  }

  @SerialName("cat")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Cat.Serializer::class)
  public data class Cat(
    override val name: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val huntingSkill: String? = null,
    public val additional: JsonObject? = null,
  ) : Pet {
    public object AdditionalPropertiesSerializer : KSerializer<Cat> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("name", "huntingSkill")

      override fun serialize(encoder: Encoder, `value`: Cat) {
        val json = (encoder as JsonEncoder).json
        val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
        val content = mutableMapOf<String, JsonElement>()
        known.forEach {
          if (it.key != "additional") {
            content[it.key] = it.value
          }
        }
        value.additional?.forEach {
          require(it.key !in knownNames) {
            "Cat.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): Cat {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }

    public object Serializer : TaggedCaseSerializer<Cat>(AdditionalPropertiesSerializer, "petType", "cat")
  }

  @SerialName("dog")
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Dog.Serializer::class)
  public data class Dog(
    override val name: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val packSize: Long? = null,
    public val additional: JsonObject? = null,
  ) : Pet {
    public object AdditionalPropertiesSerializer : KSerializer<Dog> {
      override val descriptor: SerialDescriptor = generatedSerializer().descriptor

      private val knownNames: Set<String> = setOf("name", "packSize")

      override fun serialize(encoder: Encoder, `value`: Dog) {
        val json = (encoder as JsonEncoder).json
        val known = json.encodeToJsonElement(generatedSerializer(), value.copy(additional = null)) as JsonObject
        val content = mutableMapOf<String, JsonElement>()
        known.forEach {
          if (it.key != "additional") {
            content[it.key] = it.value
          }
        }
        value.additional?.forEach {
          require(it.key !in knownNames) {
            "Dog.additional contains declared JSON property '" + it.key + "'"
          }
          content[it.key] = it.value
        }
        encoder.encodeSerializableValue(JsonObject.serializer(), JsonObject(content))
      }

      override fun deserialize(decoder: Decoder): Dog {
        val json = (decoder as JsonDecoder).json
        val element = decoder.decodeSerializableValue(JsonObject.serializer())
        val known = json.decodeFromJsonElement(generatedSerializer(), JsonObject(element.filterKeys { it in knownNames }))
        val additional = JsonObject(element - knownNames).ifEmpty { null }
        return known.copy(additional = additional)
      }
    }

    public object Serializer : TaggedCaseSerializer<Dog>(AdditionalPropertiesSerializer, "petType", "dog")
  }

  public object Serializer : JsonContentPolymorphicSerializer<Pet>(Pet::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Pet> = when (val tag = element.discriminatorValue("petType")) {
      "Pet" -> Default.serializer()
      "cat" -> Cat.serializer()
      "dog" -> Dog.serializer()
      else -> throw SerializationException("'petType' of Pet selects none of Pet, cat, dog: " + tag)
    }
  }
}
