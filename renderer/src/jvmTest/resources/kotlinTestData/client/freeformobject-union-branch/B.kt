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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = B.Serializer::class)
public sealed interface B {
  @Serializable
  @JvmInline
  public value class CaseJsonObject(
    public val `value`: JsonObject,
  ) : B

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : B

  public object Serializer : KSerializer<B> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.freeformobject.union.branch.B", PolymorphicKind.SEALED) {
      element("CaseJsonObject", JsonObject.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): B {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("B", "CaseString", String.serializer(), value))
        value is JsonObject -> CaseJsonObject(json.decodeCase("B", "CaseJsonObject", JsonObject.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a string or an object")
      }
    }

    override fun serialize(encoder: Encoder, `value`: B) {
      when(value) {
        is CaseJsonObject -> encoder.encodeSerializableValue(JsonObject.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
      }
    }
  }
}
