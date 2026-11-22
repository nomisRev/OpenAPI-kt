package io.github.nomisrev.render.test.client.union.recursive

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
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

@Serializable(with = Nested.Serializer::class)
public sealed interface Nested {
  @Serializable
  @JvmInline
  public value class CaseBoolean(
    public val `value`: Boolean,
  ) : Nested

  @Serializable(with = StringOrArray.Serializer::class)
  public sealed interface StringOrArray : Nested {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : StringOrArray

    @Serializable
    @JvmInline
    public value class CaseNestedList(
      public val `value`: List<Nested>,
    ) : StringOrArray

    public object Serializer : KSerializer<StringOrArray> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.client.union.recursive.Nested.StringOrArray", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseNestedList", deferredDescriptor { ListSerializer(Nested.serializer()).descriptor })
      }

      override fun deserialize(decoder: Decoder): StringOrArray {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("Nested.StringOrArray", "CaseString", String.serializer(), value))
          value is JsonArray -> CaseNestedList(json.decodeCase("Nested.StringOrArray", "CaseNestedList", ListSerializer(Nested.serializer()), value))
          else -> throw UnionSerializationException(value, "expected a string or an array")
        }
      }

      override fun serialize(encoder: Encoder, `value`: StringOrArray) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseNestedList -> encoder.encodeSerializableValue(ListSerializer(Nested.serializer()), value.value)
        }
      }
    }
  }

  public object Serializer : KSerializer<Nested> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.recursive.Nested", PolymorphicKind.SEALED) {
      element("CaseBoolean", Boolean.serializer().descriptor)
      element("StringOrArray", deferredDescriptor { StringOrArray.serializer().descriptor })
    }

    override fun deserialize(decoder: Decoder): Nested {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> json.decodeCase("Nested", "StringOrArray", StringOrArray.serializer(), value)
        value is JsonPrimitive && !value.isString && value.booleanOrNull != null -> CaseBoolean(json.decodeCase("Nested", "CaseBoolean", Boolean.serializer(), value))
        value is JsonArray -> json.decodeCase("Nested", "StringOrArray", StringOrArray.serializer(), value)
        else -> throw UnionSerializationException(value, "expected a string, a boolean or an array")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Nested) {
      when(value) {
        is CaseBoolean -> encoder.encodeSerializableValue(Boolean.serializer(), value.value)
        is StringOrArray -> encoder.encodeSerializableValue(StringOrArray.serializer(), value)
      }
    }
  }
}
