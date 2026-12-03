package io.github.nomisrev.render.test.client.json.pointer.path.holder

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.exclude
import io.ktor.client.request.`header`
import io.ktor.client.request.post
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlin.Long
import kotlin.String
import kotlinx.serialization.Serializable

public class Accounts internal constructor(
  private val __client: HttpClient,
) {
  public val me: Me = Me(__client)

  public val all: All = All(__client)

  public fun id(id: Long): IdPath = IdPath(__client, id)

  public class Me internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Id.Post.Response {
        val response = __client.post("accounts/me") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }

  public class All internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(): Id.Post.Response {
        val response = __client.post("accounts/all") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }

  public class IdPath internal constructor(
    private val __client: HttpClient,
    private val _id: Long,
  ) {
    public val post: Post = Post(__client, _id)

    public class Post internal constructor(
      private val __client: HttpClient,
      private val _id: Long,
    ) {
      public suspend operator fun invoke(): Id.Post.Response {
        val response = __client.post("accounts/${this._id}") {
          this.exclude(ContentType.Any)
          `header`(HttpHeaders.Accept, ContentType.Application.Json)
        }
        if (response.status.value != 200) throw ResponseException(response, "")
        return response.body()
      }
    }
  }

  public object Id {
    public object Post {
      @Serializable
      public data class Response(
        public val balance: String,
      )
    }
  }
}
