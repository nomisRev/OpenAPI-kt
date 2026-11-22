package io.github.nomisrev.render.test.client.union.decision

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

@Serializable(with = Coord.Serializer::class)
public sealed interface Coord {
  @Serializable
  @JvmInline
  public value class CaseFull(
    public val `value`: Full,
  ) : Coord

  @Serializable
  @JvmInline
  public value class CaseHalf(
    public val `value`: Half,
  ) : Coord

  public object Serializer : KSerializer<Coord> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.Coord", PolymorphicKind.SEALED) {
      element("CaseFull", Full.serializer().descriptor)
      element("CaseHalf", Half.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Coord {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "x" in value -> when {
          admitsFull(value, json, true) -> CaseFull(json.decodeCase("Coord", "CaseFull", Full.serializer(), value))
          admitsHalf(value, json, true) -> CaseHalf(json.decodeCase("Coord", "CaseHalf", Half.serializer(), value))
          admitsFull(value, json, false) -> CaseFull(json.decodeCase("Coord", "CaseFull", Full.serializer(), value))
          admitsHalf(value, json, false) -> CaseHalf(json.decodeCase("Coord", "CaseHalf", Half.serializer(), value))
          else -> CaseFull(json.decodeCase("Coord", "CaseFull", Full.serializer(), value))
        }
        else -> when {
          admitsHalf(value, json, true) -> CaseHalf(json.decodeCase("Coord", "CaseHalf", Half.serializer(), value))
          admitsFull(value, json, true) -> CaseFull(json.decodeCase("Coord", "CaseFull", Full.serializer(), value))
          admitsHalf(value, json, false) -> CaseHalf(json.decodeCase("Coord", "CaseHalf", Half.serializer(), value))
          admitsFull(value, json, false) -> CaseFull(json.decodeCase("Coord", "CaseFull", Full.serializer(), value))
          else -> CaseHalf(json.decodeCase("Coord", "CaseHalf", Half.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Coord) {
      when(value) {
        is CaseFull -> encoder.encodeSerializableValue(Full.serializer(), value.value)
        is CaseHalf -> encoder.encodeSerializableValue(Half.serializer(), value.value)
      }
    }
  }
}
