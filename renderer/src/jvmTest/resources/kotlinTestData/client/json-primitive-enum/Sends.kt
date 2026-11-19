package io.github.nomisrev.render.test.client.json.primitive.`enum`

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`header`
import io.ktor.client.request.cookie
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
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

public class Sends internal constructor(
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
        body: Mixed,
        q: Mixed? = null,
        d: D? = D.`1`,
        xMixed: Mixed? = null,
        c: Mixed? = null,
      ): Mixed {
        val response = __client.post("sends/fast") {
          if (q != null) {
            this.url.encodedParameters.append("q", q.value.content.encodeURLParameter())
          }
          if (d != null) {
            this.url.encodedParameters.append("d", d.value.content.encodeURLParameter())
          }
          if (xMixed != null) {
            `header`("X-Mixed", xMixed.value.content)
          }
          if (c != null) {
            cookie("c", c.value.content)
          }
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = D.Serializer::class)
      public enum class D(
        public val `value`: JsonPrimitive,
      ) {
        A(JsonPrimitive("a")),
        `1`(JsonPrimitive(1)),
        ;

        public object Serializer : KSerializer<D> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("D", PrimitiveKind.STRING)

          override fun serialize(encoder: Encoder, `value`: D) {
            val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
            output.encodeJsonElement(value.value)
          }

          override fun deserialize(decoder: Decoder): D {
            val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
            val value = input.decodeJsonElement()
            val member = (value as? JsonPrimitive)?.let { primitive -> D.entries.firstOrNull { matches(it.value, primitive) } }
            return member ?: throw SerializationException("D has no member with value " + value + "; its members are \"a\", 1")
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
        body: Mixed,
        q: Mixed? = null,
        d: D? = D.`1`,
        xMixed: Mixed? = null,
        c: Mixed? = null,
      ): Mixed {
        val response = __client.post("sends/1") {
          if (q != null) {
            this.url.encodedParameters.append("q", q.value.content.encodeURLParameter())
          }
          if (d != null) {
            this.url.encodedParameters.append("d", d.value.content.encodeURLParameter())
          }
          if (xMixed != null) {
            `header`("X-Mixed", xMixed.value.content)
          }
          if (c != null) {
            cookie("c", c.value.content)
          }
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable(with = D.Serializer::class)
      public enum class D(
        public val `value`: JsonPrimitive,
      ) {
        A(JsonPrimitive("a")),
        `1`(JsonPrimitive(1)),
        ;

        public object Serializer : KSerializer<D> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("D", PrimitiveKind.STRING)

          override fun serialize(encoder: Encoder, `value`: D) {
            val output = requireNotNull(encoder as? JsonEncoder) { "Enums of JSON values currently only supported for Json" }
            output.encodeJsonElement(value.value)
          }

          override fun deserialize(decoder: Decoder): D {
            val input = requireNotNull(decoder as? JsonDecoder) { "Enums of JSON values currently only supported for Json" }
            val value = input.decodeJsonElement()
            val member = (value as? JsonPrimitive)?.let { primitive -> D.entries.firstOrNull { matches(it.value, primitive) } }
            return member ?: throw SerializationException("D has no member with value " + value + "; its members are \"a\", 1")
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
