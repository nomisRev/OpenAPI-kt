package io.github.nomisrev.render.test.client.union.decision.primitives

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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable(with = MaybeCodeOrCount.Serializer::class)
public sealed interface MaybeCodeOrCount {
  @Serializable
  @JvmInline
  public value class CaseMaybeCode(
    public val `value`: MaybeCode,
  ) : MaybeCodeOrCount

  @Serializable
  @JvmInline
  public value class CaseLong(
    public val `value`: Long,
  ) : MaybeCodeOrCount

  public object Serializer : KSerializer<MaybeCodeOrCount> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.primitives.MaybeCodeOrCount", PolymorphicKind.SEALED) {
      element("CaseMaybeCode", MaybeCode.serializer().descriptor)
      element("CaseLong", Long.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): MaybeCodeOrCount {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && !value.isString && value.doubleOrNull != null -> json.attemptDeserialize(
          value,
          CaseMaybeCode::class to { CaseMaybeCode(decodeFromJsonElement(MaybeCode.serializer(), it)) },
          CaseLong::class to { CaseLong(decodeFromJsonElement(Long.serializer(), it)) },
        )
        value is JsonNull -> CaseMaybeCode(json.decodeFromJsonElement(MaybeCode.serializer(), value))
        else -> throw UnionSerializationException(value, "expected a number or null")
      }
    }

    override fun serialize(encoder: Encoder, `value`: MaybeCodeOrCount) {
      when(value) {
        is CaseMaybeCode -> encoder.encodeSerializableValue(MaybeCode.serializer(), value.value)
        is CaseLong -> encoder.encodeSerializableValue(Long.serializer(), value.value)
      }
    }
  }
}
