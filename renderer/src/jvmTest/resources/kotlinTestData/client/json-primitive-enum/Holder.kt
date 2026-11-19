package io.github.nomisrev.render.test.client.json.primitive.`enum`

import kotlin.Boolean
import kotlin.OptIn
import kotlin.String
import kotlin.collections.List
import kotlin.collections.Map
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Required
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class Holder(
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val mixed: Mixed? = null,
  public val required: Mixed,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val list: List<Mixed>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val map: Map<String, Mixed>? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val switch: Optional<Switch> = Optional.Absent,
  @Required
  public val byNumber: ByNumber = ByNumber.`1`,
  @Required
  public val byText: ByText = ByText.`1String`,
  @Required
  public val byFlag: ByFlag = ByFlag.True,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val byInteger: ByInteger? = null,
  @EncodeDefault(EncodeDefault.Mode.NEVER)
  public val byString: ByString? = null,
) {
  @Serializable(with = ByFlag.Serializer::class)
  public enum class ByFlag(
    public val `value`: JsonPrimitive,
  ) {
    `1`(JsonPrimitive(1)),
    True(JsonPrimitive(true)),
    ;

    public object Serializer : KSerializer<ByFlag> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("ByFlag", PrimitiveKind.STRING)

      override fun serialize(encoder: Encoder, `value`: ByFlag) {
        val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
        output.encodeJsonElement(value.value)
      }

      override fun deserialize(decoder: Decoder): ByFlag {
        val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
        val value = input.decodeJsonElement()
        val member = (value as? JsonPrimitive)?.let { primitive -> ByFlag.entries.firstOrNull { matches(it.value, primitive) } }
        return member ?: throw SerializationException("ByFlag has no member with value " + value + "; its members are 1, true")
      }

      private fun matches(member: JsonPrimitive, `value`: JsonPrimitive): Boolean = when {
        member.isString || value.isString -> member.isString == value.isString && member.content == value.content
        value is JsonNull -> false
        member.content == value.content -> true
        else -> {
          val memberLong = member.longOrNull
          val valueLong = value.longOrNull
          if (memberLong != null && valueLong != null) memberLong == valueLong
          else member.doubleOrNull?.let { it == value.doubleOrNull } == true
        }
      }
    }
  }

  @Serializable(with = ByNumber.Serializer::class)
  public enum class ByNumber(
    public val `value`: JsonPrimitive,
  ) {
    A(JsonPrimitive("a")),
    `1`(JsonPrimitive(1)),
    ;

    public object Serializer : KSerializer<ByNumber> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("ByNumber", PrimitiveKind.STRING)

      override fun serialize(encoder: Encoder, `value`: ByNumber) {
        val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
        output.encodeJsonElement(value.value)
      }

      override fun deserialize(decoder: Decoder): ByNumber {
        val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
        val value = input.decodeJsonElement()
        val member = (value as? JsonPrimitive)?.let { primitive -> ByNumber.entries.firstOrNull { matches(it.value, primitive) } }
        return member ?: throw SerializationException("ByNumber has no member with value " + value + "; its members are \"a\", 1")
      }

      private fun matches(member: JsonPrimitive, `value`: JsonPrimitive): Boolean = when {
        member.isString || value.isString -> member.isString == value.isString && member.content == value.content
        value is JsonNull -> false
        member.content == value.content -> true
        else -> {
          val memberLong = member.longOrNull
          val valueLong = value.longOrNull
          if (memberLong != null && valueLong != null) memberLong == valueLong
          else member.doubleOrNull?.let { it == value.doubleOrNull } == true
        }
      }
    }
  }

  @Serializable(with = ByText.Serializer::class)
  public enum class ByText(
    public val `value`: JsonPrimitive,
  ) {
    `1String`(JsonPrimitive("1")),
    `1`(JsonPrimitive(1)),
    ;

    public object Serializer : KSerializer<ByText> {
      override val descriptor: SerialDescriptor =
          PrimitiveSerialDescriptor("ByText", PrimitiveKind.STRING)

      override fun serialize(encoder: Encoder, `value`: ByText) {
        val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
        output.encodeJsonElement(value.value)
      }

      override fun deserialize(decoder: Decoder): ByText {
        val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
        val value = input.decodeJsonElement()
        val member = (value as? JsonPrimitive)?.let { primitive -> ByText.entries.firstOrNull { matches(it.value, primitive) } }
        return member ?: throw SerializationException("ByText has no member with value " + value + "; its members are \"1\", 1")
      }

      private fun matches(member: JsonPrimitive, `value`: JsonPrimitive): Boolean = when {
        member.isString || value.isString -> member.isString == value.isString && member.content == value.content
        value is JsonNull -> false
        member.content == value.content -> true
        else -> {
          val memberLong = member.longOrNull
          val valueLong = value.longOrNull
          if (memberLong != null && valueLong != null) memberLong == valueLong
          else member.doubleOrNull?.let { it == value.doubleOrNull } == true
        }
      }
    }
  }
}
