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

@Serializable(with = BoxedOrWrapped.Serializer::class)
public sealed interface BoxedOrWrapped {
  @Serializable
  @JvmInline
  public value class CaseBoxed(
    public val `value`: Boxed,
  ) : BoxedOrWrapped

  @Serializable
  @JvmInline
  public value class CaseWrapped(
    public val `value`: Wrapped,
  ) : BoxedOrWrapped

  public object Serializer : KSerializer<BoxedOrWrapped> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.properties.BoxedOrWrapped", PolymorphicKind.SEALED) {
      element("CaseBoxed", Boxed.serializer().descriptor)
      element("CaseWrapped", Wrapped.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): BoxedOrWrapped {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when (val valueProperty = value["value"]) {
        null -> throw UnionSerializationException(value, "expected the key 'value'")
        else -> when {
          valueProperty is JsonPrimitive && valueProperty.isString -> CaseWrapped(json.decodeCase("BoxedOrWrapped", "CaseWrapped", Wrapped.serializer(), value))
          valueProperty is JsonPrimitive && !valueProperty.isString && valueProperty.doubleOrNull != null -> CaseBoxed(json.decodeCase("BoxedOrWrapped", "CaseBoxed", Boxed.serializer(), value))
          else -> throw UnionSerializationException(value, "expected 'value' to be a string or a number")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: BoxedOrWrapped) {
      when(value) {
        is CaseBoxed -> encoder.encodeSerializableValue(Boxed.serializer(), value.value)
        is CaseWrapped -> encoder.encodeSerializableValue(Wrapped.serializer(), value.value)
      }
    }
  }
}
