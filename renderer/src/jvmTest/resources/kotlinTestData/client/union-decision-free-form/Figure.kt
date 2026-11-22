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

@Serializable(with = Figure.Serializer::class)
public sealed interface Figure {
  @Serializable
  @JvmInline
  public value class CaseCircle(
    public val `value`: Circle,
  ) : Figure

  @Serializable
  @JvmInline
  public value class CaseSquare(
    public val `value`: Square,
  ) : Figure

  @Serializable
  @JvmInline
  public value class CaseJsonElement(
    public val `value`: JsonElement,
  ) : Figure

  public object Serializer : KSerializer<Figure> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.free.form.Figure", PolymorphicKind.SEALED) {
      element("CaseCircle", Circle.serializer().descriptor)
      element("CaseSquare", Square.serializer().descriptor)
      element("CaseJsonElement", JsonElement.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Figure {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonObject -> when {
          "radius" in value -> when {
            admitsCircle(value, json, true) -> CaseCircle(json.decodeCase("Figure", "CaseCircle", Circle.serializer(), value))
            admitsSquare(value, json, true) -> CaseSquare(json.decodeCase("Figure", "CaseSquare", Square.serializer(), value))
            admitsCircle(value, json, false) -> CaseCircle(json.decodeCase("Figure", "CaseCircle", Circle.serializer(), value))
            admitsSquare(value, json, false) -> CaseSquare(json.decodeCase("Figure", "CaseSquare", Square.serializer(), value))
            else -> CaseJsonElement(json.decodeCase("Figure", "CaseJsonElement", JsonElement.serializer(), value))
          }
          "side" in value -> when {
            admitsSquare(value, json, true) -> CaseSquare(json.decodeCase("Figure", "CaseSquare", Square.serializer(), value))
            admitsCircle(value, json, true) -> CaseCircle(json.decodeCase("Figure", "CaseCircle", Circle.serializer(), value))
            admitsSquare(value, json, false) -> CaseSquare(json.decodeCase("Figure", "CaseSquare", Square.serializer(), value))
            admitsCircle(value, json, false) -> CaseCircle(json.decodeCase("Figure", "CaseCircle", Circle.serializer(), value))
            else -> CaseJsonElement(json.decodeCase("Figure", "CaseJsonElement", JsonElement.serializer(), value))
          }
          else -> when {
            admitsCircle(value, json, true) -> CaseCircle(json.decodeCase("Figure", "CaseCircle", Circle.serializer(), value))
            admitsSquare(value, json, true) -> CaseSquare(json.decodeCase("Figure", "CaseSquare", Square.serializer(), value))
            admitsCircle(value, json, false) -> CaseCircle(json.decodeCase("Figure", "CaseCircle", Circle.serializer(), value))
            admitsSquare(value, json, false) -> CaseSquare(json.decodeCase("Figure", "CaseSquare", Square.serializer(), value))
            else -> CaseJsonElement(json.decodeCase("Figure", "CaseJsonElement", JsonElement.serializer(), value))
          }
        }
        else -> when {
          admitsCircle(value, json, true) -> CaseCircle(json.decodeCase("Figure", "CaseCircle", Circle.serializer(), value))
          admitsSquare(value, json, true) -> CaseSquare(json.decodeCase("Figure", "CaseSquare", Square.serializer(), value))
          admitsCircle(value, json, false) -> CaseCircle(json.decodeCase("Figure", "CaseCircle", Circle.serializer(), value))
          admitsSquare(value, json, false) -> CaseSquare(json.decodeCase("Figure", "CaseSquare", Square.serializer(), value))
          else -> CaseJsonElement(json.decodeCase("Figure", "CaseJsonElement", JsonElement.serializer(), value))
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Figure) {
      when(value) {
        is CaseCircle -> encoder.encodeSerializableValue(Circle.serializer(), value.value)
        is CaseSquare -> encoder.encodeSerializableValue(Square.serializer(), value.value)
        is CaseJsonElement -> encoder.encodeSerializableValue(JsonElement.serializer(), value.value)
      }
    }
  }
}

internal fun admitsFigure(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = true
