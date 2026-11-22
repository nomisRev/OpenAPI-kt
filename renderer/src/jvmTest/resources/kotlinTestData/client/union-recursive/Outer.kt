package io.github.nomisrev.render.test.client.union.recursive

import kotlin.Boolean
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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

@Serializable(with = Outer.Serializer::class)
public sealed interface Outer {
  @Serializable
  @JvmInline
  public value class CaseBoolean(
    public val `value`: Boolean,
  ) : Outer

  @Serializable
  @JvmInline
  public value class CaseInner(
    public val `value`: Inner,
  ) : Outer

  public object Serializer : KSerializer<Outer> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.recursive.Outer", PolymorphicKind.SEALED) {
      element("CaseBoolean", Boolean.serializer().descriptor)
      element("CaseInner", deferredDescriptor { Inner.serializer().descriptor })
    }

    override fun deserialize(decoder: Decoder): Outer {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseInner(json.decodeCase("Outer", "CaseInner", Inner.serializer(), value))
        value is JsonPrimitive && !value.isString && value.booleanOrNull != null -> CaseBoolean(json.decodeCase("Outer", "CaseBoolean", Boolean.serializer(), value))
        value is JsonArray -> CaseInner(json.decodeCase("Outer", "CaseInner", Inner.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a string, a boolean or an array")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Outer) {
      when(value) {
        is CaseBoolean -> encoder.encodeSerializableValue(Boolean.serializer(), value.value)
        is CaseInner -> encoder.encodeSerializableValue(Inner.serializer(), value.value)
      }
    }
  }
}
