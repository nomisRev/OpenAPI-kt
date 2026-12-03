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
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.ktor.http.formUrlEncode
import io.ktor.serialization.JsonConvertException
import io.openai.api.multipart.FilePart
import io.openai.model.CreateSkillBody
import io.openai.model.CreateSkillBodyJson
import io.openai.model.CreateSkillVersionBody
import io.openai.model.CreateSkillVersionBodyJson
import io.openai.model.DeletedSkillResource
import io.openai.model.DeletedSkillVersionResource
import io.openai.model.OrderEnum
import io.openai.model.SetDefaultSkillVersionBody
import io.openai.model.SkillListResource
import io.openai.model.SkillResource
import io.openai.model.SkillVersionListResource
import io.openai.model.SkillVersionResource
import kotlin.Boolean
import kotlin.ByteArray
import kotlin.Long
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.json.JsonPrimitive

public class Skills internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public fun skillId(skillId: String): SkillIdPath = SkillIdPath(__client, skillId)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      limit: Long? = null,
      order: OrderEnum? = null,
      after: String? = null,
    ): SkillListResource {
      val response = __client.get("skills") {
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
    public suspend operator fun invoke(): SkillResource {
      val response = __client.post("skills") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun multipart(files: CreateSkillBody.Files): SkillResource {
      val response = __client.post("skills") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        setBody(MultiPartFormDataContent(formData {
          when (files) {
            is CreateSkillBody.Files.CaseBinaries -> {
              files.value.forEach {
                append("files", it)
              }
            }
            is CreateSkillBody.Files.CaseBinary -> {
              append("files", files.value)
            }
          }
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun multipartFiles(files: List<FilePart>): SkillResource {
      val response = __client.post("skills") {
        this.exclude(ContentType.Any)
        `header`(HttpHeaders.Accept, ContentType.Application.Json)
        setBody(MultiPartFormDataContent(formData {
          files.forEach { it.appendTo(this, "files") }
        }))
      }
      if (response.status.value != 200) throw ResponseException(response, "")
      return response.body()
    }

    public suspend fun json(body: CreateSkillBodyJson? = null): SkillResource {
      val response = __client.post("skills") {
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

  public class SkillIdPath internal constructor(
    private val __client: HttpClient,
    private val _skillId: String,
  ) {
    public val delete: Delete = Delete(__client, _skillId)

    public val `get`: Get = Get(__client, _skillId)

    public val post: Post = Post(__client, _skillId)

    public val content: Content = Content(__client, _skillId)

    public val versions: Versions = Versions(__client, _skillId)

    public class Delete internal constructor(
      private val __client: HttpClient,
      private val _skillId: String,
    ) {
      public suspend operator fun invoke(): DeletedSkillResource {
        val response = __client.delete("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Get internal constructor(
      private val __client: HttpClient,
      private val _skillId: String,
    ) {
      public suspend operator fun invoke(): SkillResource {
        val response = __client.get("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
      private val _skillId: String,
    ) {
      public suspend operator fun invoke(): SkillResource {
        val response = __client.post("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      public suspend fun json(body: SetDefaultSkillVersionBody? = null): SkillResource {
        val response = __client.post("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}") {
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

      public suspend fun form(defaultVersion: String): SkillResource {
        val response = __client.post("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
          contentType(ContentType.Application.FormUrlEncoded)
          setBody(Parameters.build {
            append("default_version", defaultVersion)
          }.formUrlEncode())
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Content internal constructor(
      private val __client: HttpClient,
      private val _skillId: String,
    ) {
      public val `get`: Get = Get(__client, _skillId)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _skillId: String,
      ) {
        public suspend fun zip(): ByteArray {
          val response = __client.get("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/content") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Zip)
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }

        public suspend fun json(): String {
          val response = __client.get("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/content") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body<JsonPrimitive>().let { if (it.isString) it.content else throw JsonConvertException("Illegal input: expected a JSON string but was $it") }
        }
      }
    }

    public class Versions internal constructor(
      private val __client: HttpClient,
      private val _skillId: String,
    ) {
      public val `get`: Get = Get(__client, _skillId)

      public val post: Post = Post(__client, _skillId)

      public fun version(version: String): VersionPath = VersionPath(__client, _skillId, version)

      public class Get internal constructor(
        private val __client: HttpClient,
        private val _skillId: String,
      ) {
        public suspend operator fun invoke(
          limit: Long? = null,
          order: OrderEnum? = null,
          after: String? = null,
        ): SkillVersionListResource {
          val response = __client.get("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/versions") {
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
        private val _skillId: String,
      ) {
        public suspend operator fun invoke(): SkillVersionResource {
          val response = __client.post("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/versions") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }

        public suspend fun multipart(files: CreateSkillVersionBody.Files, default: Boolean? = null): SkillVersionResource {
          val response = __client.post("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/versions") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            setBody(MultiPartFormDataContent(formData {
              when (files) {
                is CreateSkillVersionBody.Files.CaseBinaries -> {
                  files.value.forEach {
                    append("files", it)
                  }
                }
                is CreateSkillVersionBody.Files.CaseBinary -> {
                  append("files", files.value)
                }
              }
              if (default != null) {
                append("default", default)
              }
            }))
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }

        public suspend fun multipartFiles(files: List<FilePart>, default: Boolean? = null): SkillVersionResource {
          val response = __client.post("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/versions") {
            this.exclude(ContentType.Any)
            `header`(HttpHeaders.Accept, ContentType.Application.Json)
            setBody(MultiPartFormDataContent(formData {
              files.forEach { it.appendTo(this, "files") }
              if (default != null) {
                append("default", default)
              }
            }))
          }
          if (response.status.value != 200) throw ResponseException(response, "")
          return response.body()
        }

        public suspend fun json(body: CreateSkillVersionBodyJson? = null): SkillVersionResource {
          val response = __client.post("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/versions") {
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

      public class VersionPath internal constructor(
        private val __client: HttpClient,
        private val _skillId: String,
        private val _version: String,
      ) {
        public val delete: Delete = Delete(__client, _skillId, _version)

        public val `get`: Get = Get(__client, _skillId, _version)

        public val content: Content = Content(__client, _skillId, _version)

        public class Delete internal constructor(
          private val __client: HttpClient,
          private val _skillId: String,
          private val _version: String,
        ) {
          public suspend operator fun invoke(): DeletedSkillVersionResource {
            val response = __client.delete("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/versions/${checkedPathSegment(this._version.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Get internal constructor(
          private val __client: HttpClient,
          private val _skillId: String,
          private val _version: String,
        ) {
          public suspend operator fun invoke(): SkillVersionResource {
            val response = __client.get("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/versions/${checkedPathSegment(this._version.encodeURLParameter())}") {
              this.exclude(ContentType.Any)
              `header`(HttpHeaders.Accept, ContentType.Application.Json)
            }
            if (response.status.value != 200) throw ResponseException(response, "")
            return response.body()
          }
        }

        public class Content internal constructor(
          private val __client: HttpClient,
          private val _skillId: String,
          private val _version: String,
        ) {
          public val `get`: Get = Get(__client, _skillId, _version)

          public class Get internal constructor(
            private val __client: HttpClient,
            private val _skillId: String,
            private val _version: String,
          ) {
            public suspend fun zip(): ByteArray {
              val response = __client.get("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/versions/${checkedPathSegment(this._version.encodeURLParameter())}/content") {
                this.exclude(ContentType.Any)
                `header`(HttpHeaders.Accept, ContentType.Application.Zip)
              }
              if (response.status.value != 200) throw ResponseException(response, "")
              return response.body()
            }

            public suspend fun json(): String {
              val response = __client.get("skills/${checkedPathSegment(this._skillId.encodeURLParameter())}/versions/${checkedPathSegment(this._version.encodeURLParameter())}/content") {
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
  }
}

private fun checkedPathSegment(segment: String): String {
  require(segment.isNotEmpty() && segment != "." && segment != "..") { "Path parameter expands to an empty or dot segment" }
  return segment
}
