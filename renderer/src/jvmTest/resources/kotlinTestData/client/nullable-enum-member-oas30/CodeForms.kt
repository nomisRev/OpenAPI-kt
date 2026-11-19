package io.github.nomisrev.render.test.client.nullable.`enum`.member.oas30

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.formUrlEncode
import kotlin.Long
import kotlin.collections.List
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

public class CodeForms internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(codes: List<Code?>? = null, levels: List<Body.Levels?>? = null) {
      val response = __client.post("codeForms") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          if (codes != null) {
            appendAll("codes", codes.filterNotNull().map { it.value.toString() })
          }
          if (levels != null) {
            appendAll("levels", levels.filterNotNull().map { it.value.toString() })
          }
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public object Body {
      @Serializable(with = Levels.Serializer::class)
      public enum class Levels(
        public val `value`: Long,
      ) {
        `1`(1L),
        `2`(2L),
        ;

        internal object Serializer : KSerializer<Levels> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("Levels", PrimitiveKind.LONG)

          override fun serialize(encoder: Encoder, `value`: Levels) {
            encoder.encodeLong(value.value)
          }

          override fun deserialize(decoder: Decoder): Levels {
            val value = decoder.decodeLong()
            val member = Levels.entries.firstOrNull { it.value == value }
            return member ?: throw SerializationException("""Levels has no member with value $value""")
          }
        }
      }
    }
  }
}
