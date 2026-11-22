package io.github.nomisrev.render.test.union.collection.item.union

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
public data class CreateModerationRequest(
  public val input: Input,
) {
  @Serializable(with = Input.Serializer::class)
  public sealed interface Input {
    @Serializable
    @JvmInline
    public value class CaseString(
      public val `value`: String,
    ) : Input

    @Serializable
    @JvmInline
    public value class CaseStrings(
      public val `value`: List<String>,
    ) : Input

    @Serializable
    @JvmInline
    public value class CaseImageUrlOrTextList(
      public val `value`: List<ImageUrlOrText>,
    ) : Input

    @OptIn(ExperimentalSerializationApi::class)
    @JsonClassDiscriminator("type")
    @Serializable
    public sealed interface ImageUrlOrText {
      @SerialName("image_url")
      @Serializable
      public data class ImageUrl(
        public val url: String,
      ) : ImageUrlOrText

      @SerialName("text")
      @Serializable
      public data class Text(
        public val text: String,
      ) : ImageUrlOrText
    }

    public object Serializer : KSerializer<Input> {
      @OptIn(
        InternalSerializationApi::class,
        ExperimentalSerializationApi::class,
      )
      override val descriptor: SerialDescriptor =
          buildSerialDescriptor("io.github.nomisrev.render.test.union.collection.item.union.CreateModerationRequest.Input", PolymorphicKind.SEALED) {
        element("CaseString", String.serializer().descriptor)
        element("CaseStrings", ListSerializer(String.serializer()).descriptor)
        element("CaseImageUrlOrTextList", ListSerializer(ImageUrlOrText.serializer()).descriptor)
      }

      override fun deserialize(decoder: Decoder): Input {
        val value = decoder.decodeSerializableValue(JsonElement.serializer())
        val json = requireNotNull(decoder as? JsonDecoder) { "Complex unions currently only supported for Json" }.json
        return when {
          value is JsonPrimitive && value.isString -> CaseString(json.decodeCase("CreateModerationRequest.Input", "CaseString", String.serializer(), value))
          value is JsonArray -> when (val first = value.firstOrNull()) {
            null -> CaseStrings(json.decodeCase("CreateModerationRequest.Input", "CaseStrings", ListSerializer(String.serializer()), value))
            else -> when {
              first is JsonPrimitive && first.isString -> CaseStrings(json.decodeCase("CreateModerationRequest.Input", "CaseStrings", ListSerializer(String.serializer()), value))
              first is JsonObject -> CaseImageUrlOrTextList(json.decodeCase("CreateModerationRequest.Input", "CaseImageUrlOrTextList", ListSerializer(ImageUrlOrText.serializer()), value))
              else -> throw UnionSerializationException(value, "expected the first element to be a string or an object")
            }
          }
          else -> throw UnionSerializationException(value, "expected a string or an array")
        }
      }

      override fun serialize(encoder: Encoder, `value`: Input) {
        when(value) {
          is CaseString -> encoder.encodeSerializableValue(String.serializer(), value.value)
          is CaseStrings -> encoder.encodeSerializableValue(ListSerializer(String.serializer()), value.value)
          is CaseImageUrlOrTextList -> encoder.encodeSerializableValue(ListSerializer(ImageUrlOrText.serializer()), value.value)
        }
      }
    }
  }
}

internal fun admitsCreateModerationRequest_Input_ImageUrlOrText(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject && JsonObject(value - "type").let { body ->
  when (admitsTag(value, "type")) {
    "image_url" -> admitsCreateModerationRequest_Input_ImageUrlOrText_ImageUrl(body, json, exact)
    "text" -> admitsCreateModerationRequest_Input_ImageUrlOrText_Text(body, json, exact)
    else -> false
  }
}

internal fun admitsCreateModerationRequest_Input_ImageUrlOrText_ImageUrl(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["url"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "url" }

internal fun admitsCreateModerationRequest_Input_ImageUrlOrText_Text(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["text"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "text" }
