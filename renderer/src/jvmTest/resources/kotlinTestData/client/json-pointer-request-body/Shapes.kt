package io.github.nomisrev.render.test.client.json.pointer.request.body

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.Double
import kotlin.OptIn
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

public class Shapes internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public val again: Again = Again(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Body) {
      val response = __client.post("shapes") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @JsonClassDiscriminator("kind")
    @Serializable
    public sealed interface Body {
      @SerialName("circle")
      @Serializable
      public data class Circle(
        public val radius: Double,
      ) : Body

      @SerialName("square")
      @Serializable
      public data class Square(
        public val side: Double,
      ) : Body
    }
  }

  public class Again internal constructor(
    private val __client: HttpClient,
  ) {
    public val post: Post = Post(__client)

    public class Post internal constructor(
      private val __client: HttpClient,
    ) {
      public suspend operator fun invoke(body: Shapes.Post.Body) {
        val response = __client.post("shapes/again") {
          contentType(ContentType.Application.Json)
          setBody(body)
        }
        if (response.status.value != 204) throw ResponseException(response, "")
      }
    }
  }
}
