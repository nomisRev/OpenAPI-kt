package io.github.nomisrev.render.test.client.union.decision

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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = Twin.Serializer::class)
public sealed interface Twin {
  @Serializable
  @JvmInline
  public value class CaseLeft(
    public val `value`: Left,
  ) : Twin

  @Serializable
  @JvmInline
  public value class CaseRight(
    public val `value`: Right,
  ) : Twin

  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : Twin

  public object Serializer : KSerializer<Twin> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.Twin", PolymorphicKind.SEALED) {
      element("CaseLeft", Left.serializer().descriptor)
      element("CaseRight", Right.serializer().descriptor)
      element("CaseLong", Long.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Twin {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> CaseLong(json.decodeFromJsonElement(Long.serializer(), value))
        value is JsonObject -> json.attemptDeserialize(
          value,
          CaseLeft::class to { CaseLeft(decodeFromJsonElement(Left.serializer(), it)) },
          CaseRight::class to { CaseRight(decodeFromJsonElement(Right.serializer(), it)) },
        )
        else -> throw UnionSerializationException(value, "expected a number or an object")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Twin) {
      when(value) {
        is CaseLeft -> encoder.encodeSerializableValue(Left.serializer(), value.value)
        is CaseRight -> encoder.encodeSerializableValue(Right.serializer(), value.value)
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
      }
    }
  }
}
