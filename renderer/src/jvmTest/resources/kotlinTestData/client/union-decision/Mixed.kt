package io.github.nomisrev.render.test.client.union.decision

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

@Serializable(with = Mixed.Serializer::class)
public sealed interface Mixed {
  @Serializable
  @JvmInline
  public value class CaseIcon(
    public val `value`: Icon,
  ) : Mixed

  @Serializable
  @JvmInline
  public value class CaseString(
    public val `value`: String,
  ) : Mixed

  @Serializable
  @JvmInline
  public value class CaseCircle(
    public val `value`: Circle,
  ) : Mixed

  @Serializable
  @JvmInline
  public value class CaseSquare(
    public val `value`: Square,
  ) : Mixed

  public object Serializer : KSerializer<Mixed> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.union.decision.Mixed", PolymorphicKind.SEALED) {
      element("CaseIcon", Icon.serializer().descriptor)
      element("CaseString", String.serializer().descriptor)
      element("CaseCircle", Circle.serializer().descriptor)
      element("CaseSquare", Square.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Mixed {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      return when {
        value is JsonPrimitive && value.isString -> when (value.content) {
          "icon://appstore", "icon://bitcoin" -> CaseIcon(json.decodeCase("Mixed", "CaseIcon", Icon.serializer(), value))
          else -> CaseString(json.decodeCase("Mixed", "CaseString", String.serializer(), value))
        }
        value is JsonObject -> when {
          "radius" in value -> when {
            admitsCircle(value, json, true) -> CaseCircle(json.decodeCase("Mixed", "CaseCircle", Circle.serializer(), value))
            admitsSquare(value, json, true) -> CaseSquare(json.decodeCase("Mixed", "CaseSquare", Square.serializer(), value))
            admitsCircle(value, json, false) -> CaseCircle(json.decodeCase("Mixed", "CaseCircle", Circle.serializer(), value))
            admitsSquare(value, json, false) -> CaseSquare(json.decodeCase("Mixed", "CaseSquare", Square.serializer(), value))
            else -> CaseCircle(json.decodeCase("Mixed", "CaseCircle", Circle.serializer(), value))
          }
          "side" in value -> when {
            admitsSquare(value, json, true) -> CaseSquare(json.decodeCase("Mixed", "CaseSquare", Square.serializer(), value))
            admitsCircle(value, json, true) -> CaseCircle(json.decodeCase("Mixed", "CaseCircle", Circle.serializer(), value))
            admitsSquare(value, json, false) -> CaseSquare(json.decodeCase("Mixed", "CaseSquare", Square.serializer(), value))
            admitsCircle(value, json, false) -> CaseCircle(json.decodeCase("Mixed", "CaseCircle", Circle.serializer(), value))
            else -> CaseSquare(json.decodeCase("Mixed", "CaseSquare", Square.serializer(), value))
          }
          else -> throw UnionSerializationException(value, "expected one of the keys [radius, side]")
        }
        else -> throw UnionSerializationException(value, "expected a string or an object")
      }
    }

    override fun serialize(encoder: Encoder, `value`: Mixed) {
      when(value) {
        is CaseIcon -> encoder.encodeSerializableValue(Icon.serializer(), value.value)
        is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
        is CaseCircle -> encoder.encodeSerializableValue(Circle.serializer(), value.value)
        is CaseSquare -> encoder.encodeSerializableValue(Square.serializer(), value.value)
      }
    }
  }
}
