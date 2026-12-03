package io.github.nomisrev.render.test.client.json.pointer.copied.schema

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
import kotlin.Long
import kotlin.String
import kotlinx.serialization.Serializable

public class Copies internal constructor(
  private val __client: HttpClient,
) {
  public val member: Member = Member(__client)

  public val problem: Problem = Problem(__client)

  public val vendor: Vendor = Vendor(__client)

  public val sort: Sort = Sort(__client)

  public class Member internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("copies/member") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable
      public data class Response(
        public val office: Office,
      ) {
        @Serializable
        public data class Office(
          public val floor: Long,
        )
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(office: Office) {
        val response = __client.post("copies/member") {
          contentType(ContentType.Application.Json)
          setBody(Body(office = office))
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable
      public data class Office(
        public val floor: Long,
      )

      @Serializable
      internal data class Body(
        public val office: Office,
      )
    }
  }

  public class Problem internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("copies/problem") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable
      public data class Response(
        public val message: String,
      )
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(message: String) {
        val response = __client.post("copies/problem") {
          contentType(ContentType.Application.Json)
          setBody(Body(message = message))
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable
      internal data class Body(
        public val message: String,
      )
    }
  }

  public class Vendor internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Response {
        val response = __client.get("copies/vendor") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }

      @Serializable
      public enum class Response {
        TESLA,
        BMW,
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(body: Body) {
        val response = __client.post("copies/vendor") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }

      @Serializable
      public enum class Body {
        TESLA,
        BMW,
      }
    }
  }

  public class Sort internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Users.Get.Sort {
        val response = __client.get("copies/sort") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(body: Users.Get.Sort) {
        val response = __client.post("copies/sort") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
