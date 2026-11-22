package io.github.nomisrev.render.test.client.union.decision.free.form

import kotlin.Boolean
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
import kotlinx.serialization.json.Json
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

  @Serializable
  @JvmInline
  public value class CaseTriangle(
    public val `value`: Triangle,
  ) : Shape

  public object Serializer : KSerializer<Shape> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.free.form.Shape", PolymorphicKind.SEALED) {
      element("CaseCircle", Circle.serializer().descriptor)
      element("CaseSquare", Square.serializer().descriptor)
      element("CaseTriangle", Triangle.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Shape {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      fun admitted(exact: Boolean): Shape? = when {
        admitsCircle(value, json, exact) -> CaseCircle(json.decodeCase("Shape", "CaseCircle", Circle.serializer(), value))
        admitsSquare(value, json, exact) -> CaseSquare(json.decodeCase("Shape", "CaseSquare", Square.serializer(), value))
        admitsTriangle(value, json, exact) -> CaseTriangle(json.decodeCase("Shape", "CaseTriangle", Triangle.serializer(), value))
        else -> null
      }
      return when {
        value !is JsonObject -> throw UnionSerializationException(value, "expected an object")
        "radius" in value -> when {
          admitsCircle(value, json, true) -> CaseCircle(json.decodeCase("Shape", "CaseCircle", Circle.serializer(), value))
          else -> admitted(true) ?: when {
            admitsCircle(value, json, false) -> CaseCircle(json.decodeCase("Shape", "CaseCircle", Circle.serializer(), value))
            else -> admitted(false) ?: CaseCircle(json.decodeCase("Shape", "CaseCircle", Circle.serializer(), value))
          }
        }
        "side" in value -> when {
          admitsSquare(value, json, true) -> CaseSquare(json.decodeCase("Shape", "CaseSquare", Square.serializer(), value))
          else -> admitted(true) ?: when {
            admitsSquare(value, json, false) -> CaseSquare(json.decodeCase("Shape", "CaseSquare", Square.serializer(), value))
            else -> admitted(false) ?: CaseSquare(json.decodeCase("Shape", "CaseSquare", Square.serializer(), value))
          }
        }
        "base" in value -> when {
          admitsTriangle(value, json, true) -> CaseTriangle(json.decodeCase("Shape", "CaseTriangle", Triangle.serializer(), value))
          else -> admitted(true) ?: when {
            admitsTriangle(value, json, false) -> CaseTriangle(json.decodeCase("Shape", "CaseTriangle", Triangle.serializer(), value))
            else -> admitted(false) ?: CaseTriangle(json.decodeCase("Shape", "CaseTriangle", Triangle.serializer(), value))
          }
        }
        else -> throw UnionSerializationException(value, "expected one of the keys [radius, side, base]")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Shape) {
      when(value) {
        is CaseCircle -> encoder.encodeSerializableValue(Circle.serializer(), value.value)
        is CaseSquare -> encoder.encodeSerializableValue(Square.serializer(), value.value)
        is CaseTriangle -> encoder.encodeSerializableValue(Triangle.serializer(), value.value)
      }
    }
  }
}

internal fun admitsShape(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean {
  fun anyAdmits(): Boolean = admitsCircle(value, json, exact) || admitsSquare(value, json, exact) || admitsTriangle(value, json, exact)
  return when {
    value !is JsonObject -> false
    "radius" in value -> when {
      admitsCircle(value, json, exact) -> true
      else -> anyAdmits()
    }
    "side" in value -> when {
      admitsSquare(value, json, exact) -> true
      else -> anyAdmits()
    }
    "base" in value -> when {
      admitsTriangle(value, json, exact) -> true
      else -> anyAdmits()
    }
    else -> false
  }
}
