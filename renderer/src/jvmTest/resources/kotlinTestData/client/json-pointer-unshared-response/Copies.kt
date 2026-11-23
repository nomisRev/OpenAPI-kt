package io.github.nomisrev.render.test.client.json.pointer.unshared.response

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Copies internal constructor(
  private val __client: HttpClient,
) {
  public val volume: Volume = Volume(__client)

  public val region: Region = Region(__client)

  public val detail: Detail = Detail(__client)

  public val snapshot: Snapshot = Snapshot(__client)

  public class Volume internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("copies/volume")
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable
      public data class Response(
        public val id: String,
        public val region: Region,
      ) {
        @Serializable
        public enum class Region(
          public val `value`: String,
        ) {
          @SerialName("ams")
          Ams("ams"),
          @SerialName("nyc")
          Nyc("nyc"),
          ;
        }
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(id: String, region: Region) {
        val response = __client.post("copies/volume") {
          contentType(ContentType.Application.Json)
          setBody(Body(id = id, region = region))
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable
      public enum class Region(
        public val `value`: String,
      ) {
        @SerialName("ams")
        Ams("ams"),
        @SerialName("nyc")
        Nyc("nyc"),
        ;
      }

      @Serializable
      internal data class Body(
        public val id: String,
        public val region: Region,
      )
    }
  }

  public class Region internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("copies/region")
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable
      public enum class Response(
        public val `value`: String,
      ) {
        @SerialName("ams")
        Ams("ams"),
        @SerialName("nyc")
        Nyc("nyc"),
        ;
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(body: Body) {
        val response = __client.post("copies/region") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable
      public enum class Body(
        public val `value`: String,
      ) {
        @SerialName("ams")
        Ams("ams"),
        @SerialName("nyc")
        Nyc("nyc"),
        ;
      }
    }
  }

  public class Detail internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("copies/detail")
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable
      public data class Response(
        public val detail: String,
      )
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(detail: String) {
        val response = __client.post("copies/detail") {
          contentType(ContentType.Application.Json)
          setBody(Body(detail = detail))
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable
      internal data class Body(
        public val detail: String,
      )
    }
  }

  public class Snapshot internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Snapshots.Get.Response {
        val response = __client.get("copies/snapshot")
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(body: Snapshots.Get.Response) {
        val response = __client.post("copies/snapshot") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
