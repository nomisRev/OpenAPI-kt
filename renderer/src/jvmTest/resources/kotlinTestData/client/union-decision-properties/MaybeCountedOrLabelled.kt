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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = MaybeCountedOrLabelled.Serializer::class)
public sealed interface MaybeCountedOrLabelled {
  @Serializable
  @JvmInline
  public value class CaseMaybeCounted(
    public val `value`: MaybeCounted,
  ) : MaybeCountedOrLabelled

  @Serializable
  @JvmInline
  public value class CaseLabelled(
    public val `value`: Labelled,
  ) : MaybeCountedOrLabelled

  public object Serializer : KSerializer<MaybeCountedOrLabelled> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.MaybeCountedOrLabelled", PolymorphicKind.SEALED) {
      element("CaseMaybeCounted", MaybeCounted.serializer().descriptor)
      element("CaseLabelled", Labelled.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): MaybeCountedOrLabelled {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val amount = value["amount"]) {
        null -> throw UnionSerializationException(value, "expected the key 'amount'")
        else -> when {
          amount is JsonPrimitive && amount.isString -> CaseLabelled(json.decodeCase("MaybeCountedOrLabelled", "CaseLabelled", Labelled.serializer(), value))
          (amount is JsonPrimitive && !amount.isString && amount.doubleOrNull != null) || amount is JsonNull -> CaseMaybeCounted(json.decodeCase("MaybeCountedOrLabelled", "CaseMaybeCounted", MaybeCounted.serializer(), value))
          else -> throw UnionSerializationException(value, "expected 'amount' to be a string, a number or null")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: MaybeCountedOrLabelled) {
      when(value) {
        is CaseMaybeCounted -> encoder.encodeSerializableValue(MaybeCounted.serializer(), value.value)
        is CaseLabelled -> encoder.encodeSerializableValue(Labelled.serializer(), value.value)
      }
    }
  }
}
