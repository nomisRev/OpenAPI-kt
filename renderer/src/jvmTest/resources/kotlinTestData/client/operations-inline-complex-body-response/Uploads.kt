package io.github.nomisrev.render.test.client.operations.`inline`.complex.body.response

import io.github.nomisrev.render.test.client.operations.`inline`.complex.body.response.multipart.FilePart
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodeURLParameter
import io.ktor.serialization.JsonConvertException
import kotlin.Boolean
import kotlin.ByteArray
import kotlin.Int
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.json.JsonPrimitive

public class Uploads internal constructor(
  private val __client: HttpClient,
) {
  public fun uploadId(uploadId: String): UploadIdPath = UploadIdPath(__client, uploadId)

  public class UploadIdPath internal constructor(
    private val __client: HttpClient,
    private val _uploadId: String,
  ) {
    public val post: Post = Post(__client, _uploadId)

    public class Post internal constructor(
      private val __client: HttpClient,
      private val _uploadId: String,
    ) {
      public suspend operator fun invoke(
        `file`: ByteArray,
        checksum: String,
        retries: Int? = null,
        tags: List<String>,
      ): Response {
        val response = __client.post("uploads/${checkedPathSegment(this._uploadId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            append("file", file)
            append("checksum", checksum)
            if (retries != null) {
              append("retries", retries)
            }
            tags.forEach {
              append("tags", it)
            }
          }))
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") })
          207 -> Response.MultiStatus(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> Response.Default(response.status, response.body())
        }
      }

      public suspend fun multipartFiles(
        `file`: FilePart,
        checksum: String,
        retries: Int? = null,
        tags: List<String>,
      ): Response {
        val response = __client.post("uploads/${checkedPathSegment(this._uploadId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            file.appendTo(this, "file")
            append("checksum", checksum)
            if (retries != null) {
              append("retries", retries)
            }
            tags.forEach {
              append("tags", it)
            }
          }))
        }
        return when (response.status.value) {
          201 -> Response.Created(response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") })
          207 -> Response.MultiStatus(response.body())
          422 -> Response.UnprocessableEntity(response.body())
          else -> Response.Default(response.status, response.body())
        }
      }

      public sealed interface Response {
        public data class Created(
          public val `value`: String,
        ) : Response

        public data class MultiStatus(
          public val `value`: List<String>,
        ) : Response

        public data class UnprocessableEntity(
          public val `value`: Int,
        ) : Response

        public data class Default(
          public val status: HttpStatusCode,
          public val `value`: Boolean,
        ) : Response
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
