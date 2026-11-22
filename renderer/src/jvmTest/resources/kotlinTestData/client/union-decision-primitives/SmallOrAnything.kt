package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Int
import kotlin.OptIn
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
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

@Serializable(with = SmallOrAnything.Serializer::class)
public sealed interface SmallOrAnything {
  @Serializable
  @JvmInline
  public value class CaseInt(
    public val `value`: Int,
  ) : SmallOrAnything

  @Serializable
  @JvmInline
  public value class CaseJsonElement(
    public val `value`: JsonElement,
  ) : SmallOrAnything

  public object Serializer : KSerializer<SmallOrAnything> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.SmallOrAnything", PolymorphicKind.SEALED) {
      element("CaseInt", Int.serializer().descriptor)
      element("CaseJsonElement", JsonElement.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): SmallOrAnything {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> when {
          value.intOrNull != null -> when {
            admitsInt(value, false) -> CaseInt(json.decodeCase("SmallOrAnything", "CaseInt", Int.serializer(), value))
            else -> CaseJsonElement(json.decodeCase("SmallOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
          }
          else -> when {
            admitsInt(value, false) -> CaseInt(json.decodeCase("SmallOrAnything", "CaseInt", Int.serializer(), value))
            else -> CaseJsonElement(json.decodeCase("SmallOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
          }
        }
        else -> when {
          admitsInt(value, false) -> CaseInt(json.decodeCase("SmallOrAnything", "CaseInt", Int.serializer(), value))
          else -> CaseJsonElement(json.decodeCase("SmallOrAnything", "CaseJsonElement", JsonElement.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: SmallOrAnything) {
      when(value) {
        is CaseInt -> encoder.encodeSerializableValue(Int.serializer(), value.value)
        is CaseJsonElement -> encoder.encodeSerializableValue(JsonElement.serializer(), value.value)
      }
    }
  }
}
