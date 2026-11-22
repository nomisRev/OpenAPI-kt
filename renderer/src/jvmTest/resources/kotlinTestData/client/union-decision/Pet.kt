package io.github.nomisrev.render.test.client.union.decision

import kotlin.OptIn
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable(with = Pet.Serializer::class)
public sealed interface Pet {
  @Serializable
  @JvmInline
  public value class CaseCat(
    public val `value`: Cat,
  ) : Pet

  @Serializable
  @JvmInline
  public value class CaseDog(
    public val `value`: Dog,
  ) : Pet

  public object Serializer : KSerializer<Pet> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.Pet", PolymorphicKind.SEALED) {
      element("CaseCat", Cat.serializer().descriptor)
      element("CaseDog", Dog.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Pet {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "meow" in value -> when {
          admitsCat(value, json, true) -> CaseCat(json.decodeCase("Pet", "CaseCat", Cat.serializer(), value))
          admitsDog(value, json, true) -> CaseDog(json.decodeCase("Pet", "CaseDog", Dog.serializer(), value))
          admitsCat(value, json, false) -> CaseCat(json.decodeCase("Pet", "CaseCat", Cat.serializer(), value))
          admitsDog(value, json, false) -> CaseDog(json.decodeCase("Pet", "CaseDog", Dog.serializer(), value))
          else -> CaseCat(json.decodeCase("Pet", "CaseCat", Cat.serializer(), value))
        }
        "bark" in value -> when {
          admitsDog(value, json, true) -> CaseDog(json.decodeCase("Pet", "CaseDog", Dog.serializer(), value))
          admitsCat(value, json, true) -> CaseCat(json.decodeCase("Pet", "CaseCat", Cat.serializer(), value))
          admitsDog(value, json, false) -> CaseDog(json.decodeCase("Pet", "CaseDog", Dog.serializer(), value))
          admitsCat(value, json, false) -> CaseCat(json.decodeCase("Pet", "CaseCat", Cat.serializer(), value))
          else -> CaseDog(json.decodeCase("Pet", "CaseDog", Dog.serializer(), value))
        }
        else -> when {
          admitsCat(value, json, true) -> CaseCat(json.decodeCase("Pet", "CaseCat", Cat.serializer(), value))
          admitsDog(value, json, true) -> CaseDog(json.decodeCase("Pet", "CaseDog", Dog.serializer(), value))
          admitsCat(value, json, false) -> CaseCat(json.decodeCase("Pet", "CaseCat", Cat.serializer(), value))
          admitsDog(value, json, false) -> CaseDog(json.decodeCase("Pet", "CaseDog", Dog.serializer(), value))
          else -> CaseCat(json.decodeCase("Pet", "CaseCat", Cat.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Pet) {
      when(value) {
        is CaseCat -> encoder.encodeSerializableValue(Cat.serializer(), value.value)
        is CaseDog -> encoder.encodeSerializableValue(Dog.serializer(), value.value)
      }
    }
  }
}
