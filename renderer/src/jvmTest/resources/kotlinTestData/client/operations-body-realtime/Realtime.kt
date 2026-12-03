package io.github.nomisrev.render.test.client.operations.body.realtime

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.headersOf
import kotlin.String
import kotlinx.serialization.json.Json

public class Realtime internal constructor(
  private val __client: HttpClient,
) {
  public val calls: Calls = Calls(__client)

  public class Calls internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun multipart(sdp: String, session: RealtimeCallCreateRequest.Session? = null): String {
        val response = __client.post("realtime/calls") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType("application", "sdp"))
          setBody(MultiPartFormDataContent(formData {
            append("sdp", sdp, headersOf(HttpHeaders.ContentType, "application/sdp"))
            if (session != null) {
              append("session", Json.encodeToString(RealtimeCallCreateRequest.Session.serializer(), session), headersOf(HttpHeaders.ContentType, "application/json"))
            }
          }))
        }
        if (response.status.value != 201) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun sdp(body: String): String {
        val response = __client.post("realtime/calls") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType("application", "sdp"))
          contentType(ContentType("application", "sdp"))
          setBody(body)
        }
        if (response.status.value != 201) throw ResponseException(response, "")
        return response.body()
      }
    }
  }
}
