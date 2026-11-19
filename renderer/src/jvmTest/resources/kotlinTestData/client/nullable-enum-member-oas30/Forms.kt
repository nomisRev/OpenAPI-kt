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
import kotlin.String
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

public class Forms internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      code: Code?,
      requiredDeclared: DeclaredCode?,
      declared: DeclaredCode? = null,
      name: Name? = null,
      declaredName: DeclaredName? = null,
      plainName: PlainName? = null,
      level: Body.Level? = null,
      kind: Body.Kind? = null,
    ) {
      val response = __client.post("forms") {
        contentType(ContentType.Application.FormUrlEncoded)
        setBody(Parameters.build {
          if (code != null) {
            append("code", code.value.toString())
          }
          if (requiredDeclared != null) {
            append("requiredDeclared", requiredDeclared.value.toString())
          }
          if (declared != null) {
            append("declared", declared.value.toString())
          }
          if (name != null) {
            append("name", name.value)
          }
          if (declaredName != null) {
            append("declaredName", declaredName.value)
          }
          if (plainName != null) {
            append("plainName", plainName.value)
          }
          if (level != null) {
            append("level", level.value.toString())
          }
          if (kind != null) {
            append("kind", kind.value)
          }
        }.formUrlEncode())
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public object Body {
      @Serializable(with = Level.Serializer::class)
      public enum class Level(
        public val `value`: Long,
      ) {
        `1`(1L),
        `2`(2L),
        ;

        internal object Serializer : KSerializer<Level> {
          override val descriptor: SerialDescriptor =
              PrimitiveSerialDescriptor("Level", PrimitiveKind.LONG)

          override fun serialize(encoder: Encoder, `value`: Level) {
            encoder.encodeLong(value.value)
          }

          override fun deserialize(decoder: Decoder): Level {
            val value = decoder.decodeLong()
            val member = Level.entries.firstOrNull { it.value == value }
            return member ?: throw SerializationException("""Level has no member with value $value""")
          }
        }
      }

      @Serializable
      public enum class Kind(
        public val `value`: String,
      ) {
        @SerialName("a")
        A("a"),
        @SerialName("b")
        B("b"),
        ;
      }
    }
  }
}
