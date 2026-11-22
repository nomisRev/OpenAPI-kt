package io.github.nomisrev.render.test.client.union.decision.ambiguous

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

@Serializable(with = CircleOrRound.Serializer::class)
public sealed interface CircleOrRound {
  @Serializable
  @JvmInline
  public value class CaseCircle(
    public val `value`: Circle,
  ) : CircleOrRound

  @Serializable
  @JvmInline
  public value class CaseRound(
    public val `value`: Round,
  ) : CircleOrRound

  public object Serializer : KSerializer<CircleOrRound> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.ambiguous.CircleOrRound", PolymorphicKind.SEALED) {
      element("CaseCircle", Circle.serializer().descriptor)
      element("CaseRound", Round.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): CircleOrRound {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return CaseCircle(json.decodeCase("CircleOrRound", "CaseCircle", Circle.serializer(), value))
    }

    override fun serialize(encoder: Encoder, `value`: CircleOrRound) {
      when(value) {
        is CaseCircle -> encoder.encodeSerializableValue(Circle.serializer(), value.value)
        is CaseRound -> encoder.encodeSerializableValue(Round.serializer(), value.value)
      }
    }
  }
}
