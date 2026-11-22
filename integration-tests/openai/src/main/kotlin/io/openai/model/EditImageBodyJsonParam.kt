package io.openai.model

import kotlin.Boolean
import kotlin.Long
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.jvm.JvmInline
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * JSON request body for image edits.
 *
 * Use `images` (array of `ImageRefParam`) instead of multipart `image` uploads.
 * You can reference images via external URLs, data URLs, or uploaded file IDs.
 * JSON edits support GPT image models only; DALL-E edits require multipart (`dall-e-2` only).
 *
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class EditImageBodyJsonParam(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val model: Optional<Model> = Optional.Absent,
  public val images: List<ImageRefParam>,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val mask: ImageRefParam? = null,
  public val prompt: String,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val n: Optional<Long> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val quality: Optional<Quality> = Optional.Absent,
  @SerialName("input_fidelity")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val inputFidelity: Optional<InputFidelity> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val size: Optional<Size> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val user: String? = null,
  @SerialName("output_format")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val outputFormat: Optional<OutputFormat> = Optional.Absent,
  @SerialName("output_compression")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val outputCompression: Optional<Long> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val moderation: Optional<Moderation> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val background: Optional<Background> = Optional.Absent,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val stream: Optional<Boolean> = Optional.Absent,
  @SerialName("partial_images")
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val partialImages: Optional<PartialImages> = Optional.Absent,
) {
  @Serializable
  public enum class Background(
    public val `value`: String,
  ) {
    @SerialName("transparent")
    Transparent("transparent"),
    @SerialName("opaque")
    Opaque("opaque"),
    @SerialName("auto")
    Auto("auto"),
    ;
  }

  @Serializable
  public enum class InputFidelity(
    public val `value`: String,
  ) {
    @SerialName("high")
    High("high"),
    @SerialName("low")
    Low("low"),
    ;
  }

  @Serializable(with = Model.Serializer::class)
  public sealed interface Model {
    public val `value`: String

    @Serializable
    @JvmInline
    public value class CaseString(
      override val `value`: String,
    ) : Model

    @Serializable
    public enum class GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest(
      override val `value`: String,
    ) : Model {
      @SerialName("gpt-image-1.5")
      GptImage15("gpt-image-1.5"),
      @SerialName("gpt-image-1")
      GptImage1("gpt-image-1"),
      @SerialName("gpt-image-1-mini")
      GptImage1Mini("gpt-image-1-mini"),
      @SerialName("chatgpt-image-latest")
      ChatgptImageLatest("chatgpt-image-latest"),
      ;
    }

    public object Serializer : KSerializer<Model> {
      override val descriptor: SerialDescriptor = String.serializer().descriptor

      override fun serialize(encoder: Encoder, `value`: Model) {
        when(value) {
          GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest.GptImage15 -> encoder.encodeString("gpt-image-1.5")
          GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest.GptImage1 -> encoder.encodeString("gpt-image-1")
          GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest.GptImage1Mini -> encoder.encodeString("gpt-image-1-mini")
          GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest.ChatgptImageLatest -> encoder.encodeString("chatgpt-image-latest")
          is CaseString -> encoder.encodeString(value.value)
        }
      }

      override fun deserialize(decoder: Decoder): Model = when(val value = decoder.decodeString()) {
        "gpt-image-1.5" -> GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest.GptImage15
        "gpt-image-1" -> GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest.GptImage1
        "gpt-image-1-mini" -> GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest.GptImage1Mini
        "chatgpt-image-latest" -> GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest.ChatgptImageLatest
        else -> CaseString(value)
      }
    }
  }

  @Serializable
  public enum class Moderation(
    public val `value`: String,
  ) {
    @SerialName("low")
    Low("low"),
    @SerialName("auto")
    Auto("auto"),
    ;
  }

  @Serializable
  public enum class OutputFormat(
    public val `value`: String,
  ) {
    @SerialName("png")
    Png("png"),
    @SerialName("jpeg")
    Jpeg("jpeg"),
    @SerialName("webp")
    Webp("webp"),
    ;
  }

  @Serializable
  public enum class Quality(
    public val `value`: String,
  ) {
    @SerialName("low")
    Low("low"),
    @SerialName("medium")
    Medium("medium"),
    @SerialName("high")
    High("high"),
    @SerialName("auto")
    Auto("auto"),
    ;
  }

  @Serializable
  public enum class Size(
    public val `value`: String,
  ) {
    @SerialName("auto")
    Auto("auto"),
    `1024x1024`("1024x1024"),
    `1536x1024`("1536x1024"),
    `1024x1536`("1024x1536"),
    ;
  }
}

internal fun admitsEditImageBodyJsonParam_Model_GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = admitsEnum(value, json, exact, EditImageBodyJsonParam.Model.GptImage15OrGptImage1OrGptImage1MiniOrChatgptImageLatest.serializer().descriptor)
