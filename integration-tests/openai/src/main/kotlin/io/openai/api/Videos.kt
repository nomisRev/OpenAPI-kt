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
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.ktor.serialization.JsonConvertException
import io.openai.api.multipart.FilePart
import io.openai.model.CreateVideoBody
import io.openai.model.CreateVideoRemixBody
import io.openai.model.DeletedVideoResource
import io.openai.model.ImageRefParam2
import io.openai.model.OrderEnum
import io.openai.model.VideoContentVariant
import io.openai.model.VideoListResource
import io.openai.model.VideoModel
import io.openai.model.VideoResource
import io.openai.model.VideoSeconds
import io.openai.model.VideoSize
import kotlin.ByteArray
import kotlin.Long
import kotlin.String
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive

public class Videos internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public fun videoId(videoId: String): VideoIdPath = VideoIdPath(__client, videoId)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      limit: Long? = null,
      order: OrderEnum? = null,
      after: String? = null,
    ): VideoListResource {
      val response = __client.get("videos") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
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
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(): VideoResource {
      val response = __client.post("videos") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun multipart(
      model: VideoModel? = null,
      prompt: String,
      inputReference: ByteArray? = null,
      imageReference: ImageRefParam2? = null,
      seconds: VideoSeconds? = null,
      size: VideoSize? = null,
    ): VideoResource {
      val response = __client.post("videos") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        setBody(MultiPartFormDataContent(formData {
          if (model != null) {
            when (model) {
              is VideoModel.CaseString -> {
                append("model", model.value)
              }
              is VideoModel.Sora2OrSora2ProOrSora220251006OrSora2Pro20251006OrSora220251208 -> {
                append("model", model.value)
              }
            }
          }
          append("prompt", prompt)
          if (inputReference != null) {
            append("input_reference", inputReference)
          }
          if (imageReference != null) {
            append("image_reference", Json.encodeToString(imageReference))
          }
          if (seconds != null) {
            append("seconds", seconds.toString())
          }
          if (size != null) {
            append("size", size.toString())
          }
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun multipartFiles(
      model: VideoModel? = null,
      prompt: String,
      inputReference: FilePart? = null,
      imageReference: ImageRefParam2? = null,
      seconds: VideoSeconds? = null,
      size: VideoSize? = null,
    ): VideoResource {
      val response = __client.post("videos") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        setBody(MultiPartFormDataContent(formData {
          if (model != null) {
            when (model) {
              is VideoModel.CaseString -> {
                append("model", model.value)
              }
              is VideoModel.Sora2OrSora2ProOrSora220251006OrSora2Pro20251006OrSora220251208 -> {
                append("model", model.value)
              }
            }
          }
          append("prompt", prompt)
          if (inputReference != null) {
            inputReference.appendTo(this, "input_reference")
          }
          if (imageReference != null) {
            append("image_reference", Json.encodeToString(imageReference))
          }
          if (seconds != null) {
            append("seconds", seconds.toString())
          }
          if (size != null) {
            append("size", size.toString())
          }
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun json(body: CreateVideoBody? = null): VideoResource {
      val response = __client.post("videos") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        body?.let {
          contentType(ContentType.Application.Json)
          setBody(it)
        }
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }
  }

  public class VideoIdPath internal constructor(
    private val __client: HttpClient,
    private val _videoId: String,
  ) {
    public val delete: Delete = Delete(__client, _videoId)

    public val `get`: Get = Get(__client, _videoId)

    public val content: Content = Content(__client, _videoId)

    public val remix: Remix = Remix(__client, _videoId)

    public class Delete internal constructor(
      private val __client: HttpClient,
      private val _videoId: String,
    ) {
      public suspend operator fun invoke(): DeletedVideoResource {
        val response = __client.delete("videos/${checkedPathSegment(this._videoId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _videoId: String,
    ) {
      public suspend operator fun invoke(): VideoResource {
        val response = __client.get("videos/${checkedPathSegment(this._videoId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Content internal constructor(
      private val __client: HttpClient,
      private val _videoId: String,
    ) {
      public val `get`: Get = Get(__client, _videoId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _videoId: String,
      ) {
        public suspend fun videoMp4OrImageWebp(variant: VideoContentVariant? = null): ByteArray {
          val response = __client.get("videos/${checkedPathSegment(this._videoId.encodeURLParameter())}/content") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType("video", "mp4"))
            `header`(HttpHeaders.Accept, ContentType("image", "webp"))
            if (variant != null) {
              this.url.encodedParameters.append("variant", variant.value.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }

        public suspend fun json(variant: VideoContentVariant? = null): String {
          val response = __client.get("videos/${checkedPathSegment(this._videoId.encodeURLParameter())}/content") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            if (variant != null) {
              this.url.encodedParameters.append("variant", variant.value.encodeURLParameter())
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") }
        }
      }
    }

    public class Remix internal constructor(
      private val __client: HttpClient,
      private val _videoId: String,
    ) {
      public val post: Post = Post(__client, _videoId)

      public class Post internal constructor(
        private val __client: HttpClient,
        private val _videoId: String,
      ) {
        public suspend operator fun invoke(): VideoResource {
          val response = __client.post("videos/${checkedPathSegment(this._videoId.encodeURLParameter())}/remix") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }

        public suspend fun multipart(prompt: String): VideoResource {
          val response = __client.post("videos/${checkedPathSegment(this._videoId.encodeURLParameter())}/remix") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            setBody(MultiPartFormDataContent(formData {
              append("prompt", prompt)
            }))
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }

        public suspend fun json(body: CreateVideoRemixBody? = null): VideoResource {
          val response = __client.post("videos/${checkedPathSegment(this._videoId.encodeURLParameter())}/remix") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            body?.let {
              contentType(ContentType.Application.Json)
              setBody(it)
            }
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }
      }
    }
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
