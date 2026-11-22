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
import kotlinx.serialization.json.longOrNull

@Serializable(with = WholeOrFraction.Serializer::class)
public sealed interface WholeOrFraction {
  @Serializable
  @JvmInline
  public value class CaseWhole(
    public val `value`: Whole,
  ) : WholeOrFraction

  @Serializable
  @JvmInline
  public value class CaseFraction(
    public val `value`: Fraction,
  ) : WholeOrFraction

  public object Serializer : KSerializer<WholeOrFraction> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.WholeOrFraction", PolymorphicKind.SEALED) {
      element("CaseWhole", Whole.serializer().descriptor)
      element("CaseFraction", Fraction.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): WholeOrFraction {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val total = value["total"]) {
        null, JsonNull -> when {
          admitsWhole(value, json, true) -> CaseWhole(json.decodeCase("WholeOrFraction", "CaseWhole", Whole.serializer(), value))
          admitsFraction(value, json, true) -> CaseFraction(json.decodeCase("WholeOrFraction", "CaseFraction", Fraction.serializer(), value))
          admitsWhole(value, json, false) -> CaseWhole(json.decodeCase("WholeOrFraction", "CaseWhole", Whole.serializer(), value))
          admitsFraction(value, json, false) -> CaseFraction(json.decodeCase("WholeOrFraction", "CaseFraction", Fraction.serializer(), value))
          else -> CaseWhole(json.decodeCase("WholeOrFraction", "CaseWhole", Whole.serializer(), value))
        }
        else -> when {
          !(total is JsonPrimitive && !total.isString && total.doubleOrNull != null) -> throw UnionSerializationException(value, "expected 'total' to be a number")
          else -> when {
            total.longOrNull != null -> CaseWhole(json.decodeCase("WholeOrFraction", "CaseWhole", Whole.serializer(), value))
            else -> CaseFraction(json.decodeCase("WholeOrFraction", "CaseFraction", Fraction.serializer(), value))
          }
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: WholeOrFraction) {
      when(value) {
        is CaseWhole -> encoder.encodeSerializableValue(Whole.serializer(), value.value)
        is CaseFraction -> encoder.encodeSerializableValue(Fraction.serializer(), value.value)
      }
    }
  }
}
