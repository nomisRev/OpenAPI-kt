package io.github.nomisrev.render.test.client.union.decision.properties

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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = CountedOrLabelled.Serializer::class)
public sealed interface CountedOrLabelled {
  @Serializable
  @JvmInline
  public value class CaseCounted(
    public val `value`: Counted,
  ) : CountedOrLabelled

  @Serializable
  @JvmInline
  public value class CaseLabelled(
    public val `value`: Labelled,
  ) : CountedOrLabelled

  public object Serializer : KSerializer<CountedOrLabelled> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.CountedOrLabelled", PolymorphicKind.SEALED) {
      element("CaseCounted", Counted.serializer().descriptor)
      element("CaseLabelled", Labelled.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): CountedOrLabelled {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val amount = value["amount"]) {
        null -> throw UnionSerializationException(value, "expected the key 'amount'")
        else -> when {
          amount is JsonPrimitive && amount.isString -> CaseLabelled(json.decodeCase("CountedOrLabelled", "CaseLabelled", Labelled.serializer(), value))
          amount is JsonPrimitive && !amount.isString && amount.doubleOrNull != null -> CaseCounted(json.decodeCase("CountedOrLabelled", "CaseCounted", Counted.serializer(), value))
          else -> throw UnionSerializationException(value, "expected 'amount' to be a string or a number")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: CountedOrLabelled) {
      when(value) {
        is CaseCounted -> encoder.encodeSerializableValue(Counted.serializer(), value.value)
        is CaseLabelled -> encoder.encodeSerializableValue(Labelled.serializer(), value.value)
      }
    }
  }
}
