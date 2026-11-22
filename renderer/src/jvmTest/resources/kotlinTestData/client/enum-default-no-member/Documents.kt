package io.github.nomisrev.render.test.client.`enum`.default.no.member

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Documents internal constructor(
  private val __client: HttpClient,
) {
  public val delete: Delete = Delete(__client)

  public val post: Post = Post(__client)

  public class Delete internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      how: How? = null,
      source: Source? = null,
      tba: Tba? = null,
      test: Test? = null,
      mode: Mode? = null,
      kept: Kept? = Kept.B,
    ) {
      val response = __client.delete("documents") {
        if (how != null) {
          this.url.encodedParameters.append("how", how.value.encodeURLParameter())
        }
        if (source != null) {
          this.url.encodedParameters.append("source", source.value.encodeURLParameter())
        }
        if (tba != null) {
          this.url.encodedParameters.append("tba", tba.value.encodeURLParameter())
        }
        if (test != null) {
          this.url.encodedParameters.append("test", test.value.encodeURLParameter())
        }
        if (mode != null) {
          this.url.encodedParameters.append("mode", mode.value.encodeURLParameter())
        }
        if (kept != null) {
          this.url.encodedParameters.append("kept", kept.value.encodeURLParameter())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public enum class How(
      public val `value`: String,
    ) {
      FULL("FULL"),
      @SerialName("SOURCE_FILES")
      SOURCEFILES("SOURCE_FILES"),
      ;
    }

    @Serializable
    public enum class Source(
      public val `value`: String,
    ) {
      @SerialName("a")
      A("a"),
      @SerialName(" b")
      B(" b"),
      ;
    }

    @Serializable
    public enum class Tba(
      public val `value`: String,
    ) {
      @SerialName("yes")
      Yes("yes"),
      @SerialName(" no")
      No(" no"),
      ;
    }

    @Serializable
    public enum class Test(
      public val `value`: String,
    ) {
      @SerialName("yes")
      Yes("yes"),
      @SerialName(" no")
      No(" no"),
      ;
    }

    @Serializable
    public enum class Kept(
      public val `value`: String,
    ) {
      @SerialName("a")
      A("a"),
      @SerialName("b")
      B("b"),
      ;
    }
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Record) {
      val response = __client.post("documents") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
