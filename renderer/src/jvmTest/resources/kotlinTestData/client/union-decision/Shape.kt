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

@Serializable(with = Shape.Serializer::class)
public sealed interface Shape {
  @Serializable
  @JvmInline
  public value class CaseCircle(
    public val `value`: Circle,
  ) : Shape

  @Serializable
  @JvmInline
  public value class CaseSquare(
    public val `value`: Square,
  ) : Shape

  public object Serializer : KSerializer<Shape> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.Shape", PolymorphicKind.SEALED) {
      element("CaseCircle", Circle.serializer().descriptor)
      element("CaseSquare", Square.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Shape {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "radius" in value -> when {
          admitsCircle(value, json, true) -> CaseCircle(json.decodeCase("Shape", "CaseCircle", Circle.serializer(), value))
          admitsSquare(value, json, true) -> CaseSquare(json.decodeCase("Shape", "CaseSquare", Square.serializer(), value))
          admitsCircle(value, json, false) -> CaseCircle(json.decodeCase("Shape", "CaseCircle", Circle.serializer(), value))
          admitsSquare(value, json, false) -> CaseSquare(json.decodeCase("Shape", "CaseSquare", Square.serializer(), value))
          else -> CaseCircle(json.decodeCase("Shape", "CaseCircle", Circle.serializer(), value))
        }
        "side" in value -> when {
          admitsSquare(value, json, true) -> CaseSquare(json.decodeCase("Shape", "CaseSquare", Square.serializer(), value))
          admitsCircle(value, json, true) -> CaseCircle(json.decodeCase("Shape", "CaseCircle", Circle.serializer(), value))
          admitsSquare(value, json, false) -> CaseSquare(json.decodeCase("Shape", "CaseSquare", Square.serializer(), value))
          admitsCircle(value, json, false) -> CaseCircle(json.decodeCase("Shape", "CaseCircle", Circle.serializer(), value))
          else -> CaseSquare(json.decodeCase("Shape", "CaseSquare", Square.serializer(), value))
        }
        else -> throw UnionSerializationException(value, "expected one of the keys [radius, side]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Shape) {
      when(value) {
        is CaseCircle -> encoder.encodeSerializableValue(Circle.serializer(), value.value)
        is CaseSquare -> encoder.encodeSerializableValue(Square.serializer(), value.value)
      }
    }
  }
}
