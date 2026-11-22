package io.github.nomisrev.render.test.client.union.decision.primitives

import kotlin.Int
import kotlin.Long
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
import kotlinx.serialization.json.longOrNull

@Serializable(with = SmallOrBig.Serializer::class)
public sealed interface SmallOrBig {
  @Serializable
  @JvmInline
  public value class CaseInt(
    public val `value`: Int,
  ) : SmallOrBig

  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : SmallOrBig

  public object Serializer : KSerializer<SmallOrBig> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.SmallOrBig", PolymorphicKind.SEALED) {
      element("CaseInt", Int.serializer().descriptor)
      element("CaseLong", Long.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): SmallOrBig {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (!(value is JsonPrimitive && !value.isString && value.doubleOrNull != null)) throw UnionSerializationException(value, "expected a number")
      return when {
        value.intOrNull != null -> CaseInt(json.decodeCase("SmallOrBig", "CaseInt", Int.serializer(), value))
        value.longOrNull != null -> CaseLong(json.decodeCase("SmallOrBig", "CaseLong", Long.serializer(), value))
        else -> throw UnionSerializationException(value, "expected an integer")
      }
    }

    override fun serialize(encoder: Encoder, `value`: SmallOrBig) {
      when(value) {
        is CaseInt -> encoder.encodeSerializableValue(Int.serializer(), value.value)
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
      }
    }
  }
}
