package io.github.nomisrev.render.test.client.response.media.type.methods

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.serialization.JsonConvertException
import kotlin.String
import kotlinx.serialization.json.JsonPrimitive

public class GroupedStatuses internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend fun jsonOrXml(): Response {
      val response = __client.get("grouped-statuses") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
      }
      return when (response.status.value) {
        200 -> Response.Ok(response.body())
        404 -> NotFound(response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") })
        else -> throw ResponseException(response, "")
      }
    }

    public suspend fun textCsv(): TextCsvResponse {
      val response = __client.get("grouped-statuses") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType("text", "csv"))
        `header`(HttpHeaders.Accept, ContentType.Application.Json.withParameter("q", "0.9"))
      }
      return when (response.status.value) {
        200 -> TextCsvResponse.Ok(response.body())
        404 -> NotFound(response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") })
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data class Ok(
        public val `value`: Pet,
      ) : Response
    }

    public sealed interface TextCsvResponse {
      public data class Ok(
        public val `value`: String,
      ) : TextCsvResponse
    }

    public data class NotFound(
      public val `value`: String,
    ) : Response,
        TextCsvResponse
  }
}
