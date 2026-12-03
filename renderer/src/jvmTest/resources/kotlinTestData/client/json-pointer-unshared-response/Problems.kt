package io.github.nomisrev.render.test.client.json.pointer.unshared.response

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlin.Boolean
import kotlin.String
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

public class Problems internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): Response {
      val response = __client.get("problems") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        `header`(HttpHeaders.Accept, ContentType.Application.Xml)
      }
      return when (response.status.value) {
        204 -> Response.NoContent
        404 -> run {
          val ct = response.contentType()
          when {
            ct?.match(ContentType.Application.Json) == true -> response.body<Response.JsonNotFound>()
            ct?.match(ContentType.Application.Xml) == true -> Response.XmlNotFound(response.body())
            else -> response.body<Response.JsonNotFound>()
          }
        }
        else -> throw ResponseException(response, "")
      }
    }

    public sealed interface Response {
      public data object NoContent : Response

      @Serializable
      public data class JsonNotFound(
        public val message: String,
      ) : Response

      public data class XmlNotFound(
        public val `value`: NotFoundXmlBody,
      ) : Response {
        @Serializable
        public data class NotFoundXmlBody(
          public val detail: String,
        )
      }
    }
  }
}

internal fun admitsProblems_Get_Response_XmlNotFound_NotFoundXmlBody(
  `value`: JsonElement,
  json: Json,
  exact: Boolean,
): Boolean = value is JsonObject
  && admitsRequired(value["detail"]) { property -> admitsString(property, json, exact) }
  && admitsKeys(value, json) { key -> key == "detail" }
