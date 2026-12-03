package io.openai.api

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
import io.openai.api.multipart.FilePart
import io.openai.model.CreateImageEditRequest
import io.openai.model.CreateImageRequest
import io.openai.model.CreateImageVariationRequest
import io.openai.model.EditImageBodyJsonParam
import io.openai.model.ImageEditStreamEvent
import io.openai.model.ImageGenStreamEvent
import io.openai.model.ImagesResponse
import io.openai.model.InputFidelity
import io.openai.model.PartialImages
import kotlin.Boolean
import kotlin.ByteArray
import kotlin.Long
import kotlin.String
import kotlin.collections.List

public class Images internal constructor(
  private val __client: HttpClient,
) {
  public val edits: Edits = Edits(__client)

  public val generations: Generations = Generations(__client)

  public val variations: Variations = Variations(__client)

  public class Edits internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun multipart(
        image: CreateImageEditRequest.Image,
        prompt: String,
        mask: ByteArray? = null,
        background: CreateImageEditRequest.Background? = null,
        model: CreateImageEditRequest.Model? = null,
        n: Long? = null,
        size: CreateImageEditRequest.Size? = null,
        responseFormat: CreateImageEditRequest.ResponseFormat? = null,
        outputFormat: CreateImageEditRequest.OutputFormat? = null,
        outputCompression: Long? = null,
        user: String? = null,
        inputFidelity: InputFidelity? = null,
        stream: Boolean? = null,
        partialImages: PartialImages? = null,
        quality: CreateImageEditRequest.Quality? = null,
      ): ImagesResponse {
        val response = __client.post("images/edits") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            when (image) {
              is CreateImageEditRequest.Image.CaseBinary -> {
                append("image", image.value)
              }
              is CreateImageEditRequest.Image.CaseBinaries -> {
                image.value.forEach {
                  append("image", it)
                }
              }
            }
            append("prompt", prompt)
            if (mask != null) {
              append("mask", mask)
            }
            if (background != null) {
              append("background", background.value)
            }
            if (model != null) {
              when (model) {
                is CreateImageEditRequest.Model.CaseString -> {
                  append("model", model.value)
                }
                is CreateImageEditRequest.Model.GptImage15OrDallE2OrGptImage1OrGptImage1MiniOrChatgptImageLatest -> {
                  append("model", model.value)
                }
              }
            }
            if (n != null) {
              append("n", n)
            }
            if (size != null) {
              append("size", size.value)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (outputFormat != null) {
              append("output_format", outputFormat.value)
            }
            if (outputCompression != null) {
              append("output_compression", outputCompression)
            }
            if (user != null) {
              append("user", user)
            }
            if (inputFidelity != null) {
              append("input_fidelity", inputFidelity.value)
            }
            if (stream != null) {
              append("stream", stream)
            }
            if (partialImages != null) {
              append("partial_images", partialImages.value)
            }
            if (quality != null) {
              append("quality", quality.value)
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun multipartFiles(
        image: List<FilePart>,
        prompt: String,
        mask: FilePart? = null,
        background: CreateImageEditRequest.Background? = null,
        model: CreateImageEditRequest.Model? = null,
        n: Long? = null,
        size: CreateImageEditRequest.Size? = null,
        responseFormat: CreateImageEditRequest.ResponseFormat? = null,
        outputFormat: CreateImageEditRequest.OutputFormat? = null,
        outputCompression: Long? = null,
        user: String? = null,
        inputFidelity: InputFidelity? = null,
        stream: Boolean? = null,
        partialImages: PartialImages? = null,
        quality: CreateImageEditRequest.Quality? = null,
      ): ImagesResponse {
        val response = __client.post("images/edits") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            image.forEach { it.appendTo(this, "image") }
            append("prompt", prompt)
            if (mask != null) {
              mask.appendTo(this, "mask")
            }
            if (background != null) {
              append("background", background.value)
            }
            if (model != null) {
              when (model) {
                is CreateImageEditRequest.Model.CaseString -> {
                  append("model", model.value)
                }
                is CreateImageEditRequest.Model.GptImage15OrDallE2OrGptImage1OrGptImage1MiniOrChatgptImageLatest -> {
                  append("model", model.value)
                }
              }
            }
            if (n != null) {
              append("n", n)
            }
            if (size != null) {
              append("size", size.value)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (outputFormat != null) {
              append("output_format", outputFormat.value)
            }
            if (outputCompression != null) {
              append("output_compression", outputCompression)
            }
            if (user != null) {
              append("user", user)
            }
            if (inputFidelity != null) {
              append("input_fidelity", inputFidelity.value)
            }
            if (stream != null) {
              append("stream", stream)
            }
            if (partialImages != null) {
              append("partial_images", partialImages.value)
            }
            if (quality != null) {
              append("quality", quality.value)
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun json(body: EditImageBodyJsonParam): ImagesResponse {
        val response = __client.post("images/edits") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun multipartAcceptingTextEventStream(
        image: CreateImageEditRequest.Image,
        prompt: String,
        mask: ByteArray? = null,
        background: CreateImageEditRequest.Background? = null,
        model: CreateImageEditRequest.Model? = null,
        n: Long? = null,
        size: CreateImageEditRequest.Size? = null,
        responseFormat: CreateImageEditRequest.ResponseFormat? = null,
        outputFormat: CreateImageEditRequest.OutputFormat? = null,
        outputCompression: Long? = null,
        user: String? = null,
        inputFidelity: InputFidelity? = null,
        stream: Boolean? = null,
        partialImages: PartialImages? = null,
        quality: CreateImageEditRequest.Quality? = null,
      ): ImageEditStreamEvent {
        val response = __client.post("images/edits") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType("text", "event-stream"))
          setBody(MultiPartFormDataContent(formData {
            when (image) {
              is CreateImageEditRequest.Image.CaseBinary -> {
                append("image", image.value)
              }
              is CreateImageEditRequest.Image.CaseBinaries -> {
                image.value.forEach {
                  append("image", it)
                }
              }
            }
            append("prompt", prompt)
            if (mask != null) {
              append("mask", mask)
            }
            if (background != null) {
              append("background", background.value)
            }
            if (model != null) {
              when (model) {
                is CreateImageEditRequest.Model.CaseString -> {
                  append("model", model.value)
                }
                is CreateImageEditRequest.Model.GptImage15OrDallE2OrGptImage1OrGptImage1MiniOrChatgptImageLatest -> {
                  append("model", model.value)
                }
              }
            }
            if (n != null) {
              append("n", n)
            }
            if (size != null) {
              append("size", size.value)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (outputFormat != null) {
              append("output_format", outputFormat.value)
            }
            if (outputCompression != null) {
              append("output_compression", outputCompression)
            }
            if (user != null) {
              append("user", user)
            }
            if (inputFidelity != null) {
              append("input_fidelity", inputFidelity.value)
            }
            if (stream != null) {
              append("stream", stream)
            }
            if (partialImages != null) {
              append("partial_images", partialImages.value)
            }
            if (quality != null) {
              append("quality", quality.value)
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun multipartAcceptingTextEventStreamFiles(
        image: List<FilePart>,
        prompt: String,
        mask: FilePart? = null,
        background: CreateImageEditRequest.Background? = null,
        model: CreateImageEditRequest.Model? = null,
        n: Long? = null,
        size: CreateImageEditRequest.Size? = null,
        responseFormat: CreateImageEditRequest.ResponseFormat? = null,
        outputFormat: CreateImageEditRequest.OutputFormat? = null,
        outputCompression: Long? = null,
        user: String? = null,
        inputFidelity: InputFidelity? = null,
        stream: Boolean? = null,
        partialImages: PartialImages? = null,
        quality: CreateImageEditRequest.Quality? = null,
      ): ImageEditStreamEvent {
        val response = __client.post("images/edits") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType("text", "event-stream"))
          setBody(MultiPartFormDataContent(formData {
            image.forEach { it.appendTo(this, "image") }
            append("prompt", prompt)
            if (mask != null) {
              mask.appendTo(this, "mask")
            }
            if (background != null) {
              append("background", background.value)
            }
            if (model != null) {
              when (model) {
                is CreateImageEditRequest.Model.CaseString -> {
                  append("model", model.value)
                }
                is CreateImageEditRequest.Model.GptImage15OrDallE2OrGptImage1OrGptImage1MiniOrChatgptImageLatest -> {
                  append("model", model.value)
                }
              }
            }
            if (n != null) {
              append("n", n)
            }
            if (size != null) {
              append("size", size.value)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (outputFormat != null) {
              append("output_format", outputFormat.value)
            }
            if (outputCompression != null) {
              append("output_compression", outputCompression)
            }
            if (user != null) {
              append("user", user)
            }
            if (inputFidelity != null) {
              append("input_fidelity", inputFidelity.value)
            }
            if (stream != null) {
              append("stream", stream)
            }
            if (partialImages != null) {
              append("partial_images", partialImages.value)
            }
            if (quality != null) {
              append("quality", quality.value)
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun jsonAcceptingTextEventStream(body: EditImageBodyJsonParam): ImageEditStreamEvent {
        val response = __client.post("images/edits") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType("text", "event-stream"))
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }

  public class Generations internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend fun json(body: CreateImageRequest): ImagesResponse {
        val response = __client.post("images/generations") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun textEventStream(body: CreateImageRequest): ImageGenStreamEvent {
        val response = __client.post("images/generations") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType("text", "event-stream"))
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }

  public class Variations internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(
        image: ByteArray,
        model: CreateImageVariationRequest.Model? = null,
        n: Long? = null,
        responseFormat: CreateImageVariationRequest.ResponseFormat? = null,
        size: CreateImageVariationRequest.Size? = null,
        user: String? = null,
      ): ImagesResponse {
        val response = __client.post("images/variations") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            append("image", image)
            if (model != null) {
              when (model) {
                is CreateImageVariationRequest.Model.CaseString -> {
                  append("model", model.value)
                }
                is CreateImageVariationRequest.Model.DallE2 -> {
                  append("model", model.value)
                }
              }
            }
            if (n != null) {
              append("n", n)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (size != null) {
              append("size", size.toString())
            }
            if (user != null) {
              append("user", user)
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun multipartFiles(
        image: FilePart,
        model: CreateImageVariationRequest.Model? = null,
        n: Long? = null,
        responseFormat: CreateImageVariationRequest.ResponseFormat? = null,
        size: CreateImageVariationRequest.Size? = null,
        user: String? = null,
      ): ImagesResponse {
        val response = __client.post("images/variations") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          setBody(MultiPartFormDataContent(formData {
            image.appendTo(this, "image")
            if (model != null) {
              when (model) {
                is CreateImageVariationRequest.Model.CaseString -> {
                  append("model", model.value)
                }
                is CreateImageVariationRequest.Model.DallE2 -> {
                  append("model", model.value)
                }
              }
            }
            if (n != null) {
              append("n", n)
            }
            if (responseFormat != null) {
              append("response_format", responseFormat.value)
            }
            if (size != null) {
              append("size", size.toString())
            }
            if (user != null) {
              append("user", user)
            }
          }))
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }
}
