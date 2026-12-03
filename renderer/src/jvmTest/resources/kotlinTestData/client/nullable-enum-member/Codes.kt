package io.github.nomisrev.render.test.client.nullable.`enum`.member

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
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

public class Codes internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(code: MaybeCode?, level: Level? = null): List<MaybeCode?> {
      val response = __client.get("codes") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        if (code != null) {
          this.url.encodedParameters.append("code", code.value.toString().encodeURLParameter())
        }
        if (level != null) {
          this.url.encodedParameters.append("level", level.value.toString().encodeURLParameter())
        }
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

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
  }
}
