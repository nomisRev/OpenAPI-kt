package io.openai.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`get`
import io.ktor.client.request.`header`
import io.ktor.client.request.delete
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
import io.ktor.serialization.JsonConvertException
import io.openai.api.multipart.FilePart
import io.openai.model.CreateFileRequest
import io.openai.model.DeleteFileResponse
import io.openai.model.FileExpirationAfter
import io.openai.model.ListFilesResponse
import io.openai.model.OpenAIFile
import kotlin.ByteArray
import kotlin.Long
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive

public class Files internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public fun fileId(fileId: String): FileIdPath = FileIdPath(__client, fileId)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      purpose: String? = null,
      limit: Long? = null,
      order: Order? = null,
      after: String? = null,
    ): ListFilesResponse {
      val response = __client.get("files") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        if (purpose != null) {
          this.url.encodedParameters.append("purpose", purpose.encodeURLParameter())
        }
        if (limit != null) {
          this.url.encodedParameters.append("limit", limit.toString())
        }
        if (order != null) {
          this.url.encodedParameters.append("order", order.value.encodeURLParameter())
        }
        if (after != null) {
          this.url.encodedParameters.append("after", after.encodeURLParameter())
        }
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    @Serializable
    public enum class Order(
      public val `value`: String,
    ) {
      @SerialName("asc")
      Asc("asc"),
      @SerialName("desc")
      Desc("desc"),
      ;
    }
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      `file`: ByteArray,
      purpose: CreateFileRequest.Purpose,
      expiresAfter: FileExpirationAfter? = null,
    ): OpenAIFile {
      val response = __client.post("files") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        setBody(MultiPartFormDataContent(formData {
          append("file", file)
          append("purpose", purpose.value)
          if (expiresAfter != null) {
            append("expires_after", Json.encodeToString(expiresAfter))
          }
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun multipartFiles(
      `file`: FilePart,
      purpose: CreateFileRequest.Purpose,
      expiresAfter: FileExpirationAfter? = null,
    ): OpenAIFile {
      val response = __client.post("files") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        setBody(MultiPartFormDataContent(formData {
          file.appendTo(this, "file")
          append("purpose", purpose.value)
          if (expiresAfter != null) {
            append("expires_after", Json.encodeToString(expiresAfter))
          }
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }

  public class FileIdPath internal constructor(
    private val __client: HttpClient,
    private val _fileId: String,
  ) {
    public val delete: Delete = Delete(__client, _fileId)

    public val `get`: Get = Get(__client, _fileId)

    public val content: Content = Content(__client, _fileId)

    public class Delete internal constructor(
      private val __client: HttpClient,
      private val _fileId: String,
    ) {
      public suspend operator fun invoke(): DeleteFileResponse {
        val response = __client.delete("files/${checkedPathSegment(this._fileId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _fileId: String,
    ) {
      public suspend operator fun invoke(): OpenAIFile {
        val response = __client.get("files/${checkedPathSegment(this._fileId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Content internal constructor(
      private val __client: HttpClient,
      private val _fileId: String,
    ) {
      public val `get`: Get = Get(__client, _fileId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _fileId: String,
      ) {
        public suspend operator fun invoke(): String {
          val response = __client.get("files/${checkedPathSegment(this._fileId.encodeURLParameter())}/content") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") }
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
