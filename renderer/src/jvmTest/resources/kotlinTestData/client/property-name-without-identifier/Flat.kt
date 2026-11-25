package io.github.nomisrev.render.test.client.`property`.name.without.identifier

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Flat internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(field0: String, name: String) {
      val response = __client.post("flat") {
        contentType(ContentType.Application.Json)
        setBody(Body(property0 = field0, name = name))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    internal data class Body(
      @SerialName("")
      public val property0: String,
      public val name: String,
    )
  }
}
