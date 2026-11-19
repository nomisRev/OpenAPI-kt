package io.github.nomisrev.render.test.client.mixed.`enum`.parameter

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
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

public class Forms internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.post("forms")
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend operator fun invoke(flag: Body.Flag, label: Body.Label? = null) {
      val response = __client.post("forms") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          append("flag", flag.value.content)
          if (label != null) {
            append("label", label.value.content)
          }
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public object Body {
      @Serializable(with = Flag.Serializer::class)
      public enum class Flag(
        public val `value`: JsonPrimitive,
      ) {
        True(JsonPrimitive(true)),
        False(JsonPrimitive(false)),
        `0`(JsonPrimitive(0)),
        `1`(JsonPrimitive(1)),
        ;

        public object Serializer : KSerializer<Flag> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("Flag", PrimitiveKind.STRING)

          override fun serialize(encoder: Encoder, `value`: Flag) {
            val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
            output.encodeJsonElement(value.value)
          }

          override fun deserialize(decoder: Decoder): Flag {
            val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
            val value = input.decodeJsonElement()
            val member = (value as? JsonPrimitive)?.let { primitive -> Flag.entries.firstOrNull { matches(it.value, primitive) } }
            return member ?: throw SerializationException("Flag has no member with value " + value + "; its members are true, false, 0, 1")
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

      @Serializable(with = Label.Serializer::class)
      public enum class Label(
        public val `value`: JsonPrimitive,
      ) {
        A(JsonPrimitive("a")),
        `1`(JsonPrimitive(1)),
        ;

        public object Serializer : KSerializer<Label> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("Label", PrimitiveKind.STRING)

          override fun serialize(encoder: Encoder, `value`: Label) {
            val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
            output.encodeJsonElement(value.value)
          }

          override fun deserialize(decoder: Decoder): Label {
            val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
            val value = input.decodeJsonElement()
            val member = (value as? JsonPrimitive)?.let { primitive -> Label.entries.firstOrNull { matches(it.value, primitive) } }
            return member ?: throw SerializationException("Label has no member with value " + value + "; its members are \"a\", 1")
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
