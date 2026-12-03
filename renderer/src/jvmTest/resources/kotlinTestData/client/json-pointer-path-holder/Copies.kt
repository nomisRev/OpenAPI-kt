package io.github.nomisrev.render.test.client.json.pointer.path.holder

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

public class Copies internal constructor(
  private val __client: HttpClient,
) {
  public val body: Body = Body(__client)

  public val sort: Sort = Sort(__client)

  public val receipt: Receipt = Receipt(__client)

  public val owner: Owner = Owner(__client)

  public class Body internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): V1.Service.Post.Body {
        val response = __client.get("copies/body") {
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
      public suspend operator fun invoke(body: V1.Service.Post.Body) {
        val response = __client.post("copies/body") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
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
      public suspend operator fun invoke(): V1.Service.Post.Sort {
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
      public suspend operator fun invoke(body: V1.Service.Post.Sort) {
        val response = __client.post("copies/sort") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class Receipt internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): V1.Service.Post.Response.OkBody {
        val response = __client.get("copies/receipt") {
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
      public suspend operator fun invoke(body: V1.Service.Post.Response.OkBody) {
        val response = __client.post("copies/receipt") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }

  public class Owner internal constructor(
    private val __client: HttpClient,
  ) {
    public val `get`: Get = Get(__client)

    public val post: Post = Post(__client)

    public class Get internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): V1.Service.Post.Response.OkBody.Owner {
        val response = __client.get("copies/owner") {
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
      public suspend operator fun invoke(body: V1.Service.Post.Response.OkBody.Owner) {
        val response = __client.post("copies/owner") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
