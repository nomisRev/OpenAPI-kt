package io.github.nomisrev.render.test.client.scalar.default

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.OptIn
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate

public class Events internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public val last: Last = Last(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    @OptIn(ExperimentalUuidApi::class)
    public suspend operator fun invoke(
      day: LocalDate? = null,
      at: Instant? = null,
      id: Uuid? = null,
      leap: LocalDate? = null,
      trace: Uuid? = Uuid.parse("123e4567-e89b-12d3-a456-426614174000"),
    ) {
      val response = __client.get("events") {
        if (day != null) {
          this.url.encodedParameters.append("day", day.toString().encodeURLParameter())
        }
        if (at != null) {
          this.url.encodedParameters.append("at", at.toString().encodeURLParameter())
        }
        if (id != null) {
          this.url.encodedParameters.append("id", id.toString())
        }
        if (leap != null) {
          this.url.encodedParameters.append("leap", leap.toString().encodeURLParameter())
        }
        if (trace != null) {
          `header`("trace", trace.toString())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Event) {
      val response = __client.post("events") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }

  public class Last internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Event {
        val response = __client.get("events/last") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }
}
