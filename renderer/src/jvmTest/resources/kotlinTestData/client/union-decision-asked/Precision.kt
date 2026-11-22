package io.github.nomisrev.render.test.client.union.decision.asked

import kotlin.Boolean
import kotlin.Double
import kotlin.Float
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = Precision.Serializer::class)
public sealed interface Precision {
  @Serializable
  @JvmInline
  public value class CaseFloat(
    public val `value`: Float,
  ) : Precision

  @Serializable
  @JvmInline
  public value class CaseDouble(
    public val `value`: Double,
  ) : Precision

  public object Serializer : KSerializer<Precision> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.asked.Precision", PolymorphicKind.SEALED) {
      element("CaseFloat", Float.serializer().descriptor)
      element("CaseDouble", Double.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Precision {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && !value.isString && value.doubleOrNull != null)) throw UnionSerializationException(value, "expected a number")
      return CaseFloat(json.decodeCase("Precision", "CaseFloat", Float.serializer(), value))
    }

    override fun serialize(encoder: Encoder, `value`: Precision) {
      when(value) {
        is CaseFloat -> encoder.encodeSerializableValue(Float.serializer(), value.value)
        is CaseDouble -> encoder.encodeSerializableValue(Double.serializer(), value.value)
      }
    }
  }
}

internal fun admitsPrecision(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  if (!(value is JsonPrimitive && !value.isString && value.doubleOrNull != null)) return false
  return admitsFloat(value, json, exact)
}
