package io.github.nomisrev.render.test.client.discriminator.default.mapping

import kotlin.Boolean
import kotlin.Double
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = Shape.Serializer::class)
public sealed interface Shape {
  @OptIn(ExperimentalSerializationApi::class)
  @KeepGeneratedSerializer
  @Serializable(with = Circle.Serializer::class)
  public data class Circle(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val radius: Double? = null,
  ) : Shape {
    public object Serializer : TaggedCaseSerializer<Circle>(Circle.generatedSerializer(), "kind", "circle")
  }

  @OptIn(ExperimentalSerializationApi::class)
  @Serializable
  public data class Unknown(
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val label: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    public val kind: String? = null,
  ) : Shape

  public object Serializer : KSerializer<Shape> {
    @OptIn(
      InternalSerializationApi::class,
      ExperimentalSerializationApi::class,
    )
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("io.github.nomisrev.render.test.client.discriminator.default.mapping.Shape", PolymorphicKind.SEALED) {
      element("Circle", Circle.serializer().descriptor)
      element("Unknown", Unknown.serializer().descriptor)
    }

    override fun deserialize(decoder: Decoder): Shape {
      val value = decoder.decodeSerializableValue(JsonElement.serializer())
      val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
      if (value !is JsonObject) throw UnionSerializationException(value, "expected an object")
      return when ((value["kind"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content) {
        "circle" -> json.decodeCase("Shape", "Circle", Circle.serializer(), value)
        else -> when {
          "kind" !in value || admitsShape_Unknown(value, json, false) -> json.decodeCase("Shape", "Unknown", Unknown.serializer(), value)
          else -> throw UnionSerializationException(value, "expected 'kind' to be one of [circle]")
        }
      }
    }

    override fun serialize(encoder: Encoder, `value`: Shape) {
      when(value) {
        is Circle -> encoder.encodeSerializableValue(Circle.serializer(), value)
        is Unknown -> encoder.encodeSerializableValue(Unknown.serializer(), value)
      }
    }
  }
}

internal fun admitsShape_Circle(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsTag(value, "kind").let { tag -> tag == "circle" }
  && admitsOptional(value["radius"]) { property -> admitsDouble(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "radius", "kind" -> true; else -> false } }

internal fun admitsShape_Unknown(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsOptional(value["label"]) { property -> admitsString(property, json, exact) }
  && admitsOptional(value["kind"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> when (key) { "label", "kind" -> true; else -> false } }
