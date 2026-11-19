package io.github.nomisrev.render.test.client.mixed.`enum`.parameter

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`header`
import io.ktor.client.request.cookie
import io.ktor.client.request.post
import io.ktor.http.encodeURLParameter
import kotlin.Boolean
import kotlinx.serialization.KSerializer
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

public class Sms internal constructor(
  private val __client: HttpClient,
) {
  public val fast: Fast = Fast(__client)

  public val _1: `1` = `1`(__client)

  public class Fast internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        delivered: Delivered,
        xDelivered: XDelivered? = null,
        deliveredCookie: DeliveredCookie? = null,
      ) {
        val response = __client.post("sms/fast") {
          this.url.encodedParameters.append("delivered", delivered.value.content.encodeURLParameter())
          if (xDelivered != null) {
            `header`("X-Delivered", xDelivered.value.content)
          }
          if (deliveredCookie != null) {
            cookie("delivered-cookie", deliveredCookie.value.content)
          }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable(with = Delivered.Serializer::class)
      public enum class Delivered(
        public val `value`: JsonPrimitive,
      ) {
        True(JsonPrimitive(true)),
        False(JsonPrimitive(false)),
        `0`(JsonPrimitive(0)),
        `1`(JsonPrimitive(1)),
        ;

        public object Serializer : KSerializer<Delivered> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("Delivered", PrimitiveKind.STRING)

          override fun serialize(encoder: Encoder, `value`: Delivered) {
            val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
            output.encodeJsonElement(value.value)
          }

          override fun deserialize(decoder: Decoder): Delivered {
            val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
            val value = input.decodeJsonElement()
            val member = (value as? JsonPrimitive)?.let { primitive -> Delivered.entries.firstOrNull { matches(it.value, primitive) } }
            return member ?: throw SerializationException("Delivered has no member with value " + value + "; its members are true, false, 0, 1")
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

      @Serializable(with = XDelivered.Serializer::class)
      public enum class XDelivered(
        public val `value`: JsonPrimitive,
      ) {
        True(JsonPrimitive(true)),
        `0`(JsonPrimitive(0)),
        ;

        public object Serializer : KSerializer<XDelivered> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("XDelivered", PrimitiveKind.STRING)

          override fun serialize(encoder: Encoder, `value`: XDelivered) {
            val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
            output.encodeJsonElement(value.value)
          }

          override fun deserialize(decoder: Decoder): XDelivered {
            val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
            val value = input.decodeJsonElement()
            val member = (value as? JsonPrimitive)?.let { primitive -> XDelivered.entries.firstOrNull { matches(it.value, primitive) } }
            return member ?: throw SerializationException("XDelivered has no member with value " + value + "; its members are true, 0")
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

      @Serializable(with = DeliveredCookie.Serializer::class)
      public enum class DeliveredCookie(
        public val `value`: JsonPrimitive,
      ) {
        True(JsonPrimitive(true)),
        `0`(JsonPrimitive(0)),
        ;

        public object Serializer : KSerializer<DeliveredCookie> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("DeliveredCookie", PrimitiveKind.STRING)

          override fun serialize(encoder: Encoder, `value`: DeliveredCookie) {
            val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
            output.encodeJsonElement(value.value)
          }

          override fun deserialize(decoder: Decoder): DeliveredCookie {
            val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
            val value = input.decodeJsonElement()
            val member = (value as? JsonPrimitive)?.let { primitive -> DeliveredCookie.entries.firstOrNull { matches(it.value, primitive) } }
            return member ?: throw SerializationException("DeliveredCookie has no member with value " + value + "; its members are true, 0")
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
  }

  public class `1` internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        delivered: Delivered,
        xDelivered: XDelivered? = null,
        deliveredCookie: DeliveredCookie? = null,
      ) {
        val response = __client.post("sms/1") {
          this.url.encodedParameters.append("delivered", delivered.value.content.encodeURLParameter())
          if (xDelivered != null) {
            `header`("X-Delivered", xDelivered.value.content)
          }
          if (deliveredCookie != null) {
            cookie("delivered-cookie", deliveredCookie.value.content)
          }
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable(with = Delivered.Serializer::class)
      public enum class Delivered(
        public val `value`: JsonPrimitive,
      ) {
        True(JsonPrimitive(true)),
        False(JsonPrimitive(false)),
        `0`(JsonPrimitive(0)),
        `1`(JsonPrimitive(1)),
        ;

        public object Serializer : KSerializer<Delivered> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("Delivered", PrimitiveKind.STRING)

          override fun serialize(encoder: Encoder, `value`: Delivered) {
            val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
            output.encodeJsonElement(value.value)
          }

          override fun deserialize(decoder: Decoder): Delivered {
            val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
            val value = input.decodeJsonElement()
            val member = (value as? JsonPrimitive)?.let { primitive -> Delivered.entries.firstOrNull { matches(it.value, primitive) } }
            return member ?: throw SerializationException("Delivered has no member with value " + value + "; its members are true, false, 0, 1")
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

      @Serializable(with = XDelivered.Serializer::class)
      public enum class XDelivered(
        public val `value`: JsonPrimitive,
      ) {
        True(JsonPrimitive(true)),
        `0`(JsonPrimitive(0)),
        ;

        public object Serializer : KSerializer<XDelivered> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("XDelivered", PrimitiveKind.STRING)

          override fun serialize(encoder: Encoder, `value`: XDelivered) {
            val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
            output.encodeJsonElement(value.value)
          }

          override fun deserialize(decoder: Decoder): XDelivered {
            val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
            val value = input.decodeJsonElement()
            val member = (value as? JsonPrimitive)?.let { primitive -> XDelivered.entries.firstOrNull { matches(it.value, primitive) } }
            return member ?: throw SerializationException("XDelivered has no member with value " + value + "; its members are true, 0")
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

      @Serializable(with = DeliveredCookie.Serializer::class)
      public enum class DeliveredCookie(
        public val `value`: JsonPrimitive,
      ) {
        True(JsonPrimitive(true)),
        `0`(JsonPrimitive(0)),
        ;

        public object Serializer : KSerializer<DeliveredCookie> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("DeliveredCookie", PrimitiveKind.STRING)

          override fun serialize(encoder: Encoder, `value`: DeliveredCookie) {
            val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
            output.encodeJsonElement(value.value)
          }

          override fun deserialize(decoder: Decoder): DeliveredCookie {
            val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
            val value = input.decodeJsonElement()
            val member = (value as? JsonPrimitive)?.let { primitive -> DeliveredCookie.entries.firstOrNull { matches(it.value, primitive) } }
            return member ?: throw SerializationException("DeliveredCookie has no member with value " + value + "; its members are true, 0")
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
  }
}
