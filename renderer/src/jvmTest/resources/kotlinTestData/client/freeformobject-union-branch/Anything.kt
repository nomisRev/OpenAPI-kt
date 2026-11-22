package io.github.nomisrev.render.test.client.freeformobject.union.branch

import kotlin.OptIn
import kotlin.String
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Anything.Serializer::class)
public sealed interface Anything {
  @Serializable
  @JvmInline
  public value class CaseJsonElement(
    public val `value`: JsonElement,
  ) : Anything

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : Anything

  public object Serializer : KSerializer<Anything> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.freeformobject.union.branch.Anything", PolymorphicKind.SEALED) {
      element("CaseJsonElement", JsonElement.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Anything {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> when {
          admitsString(value, json, false) -> CaseString(json.decodeCase("Anything", "CaseString", String.serializer(), value))
          else -> CaseJsonElement(json.decodeCase("Anything", "CaseJsonElement", JsonElement.serializer(), value))
        }
        else -> when {
          admitsString(value, json, false) -> CaseString(json.decodeCase("Anything", "CaseString", String.serializer(), value))
          else -> CaseJsonElement(json.decodeCase("Anything", "CaseJsonElement", JsonElement.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Anything) {
      when(value) {
        is CaseJsonElement -> encoder.encodeSerializableValue(JsonElement.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
      }
    }
  }
}
