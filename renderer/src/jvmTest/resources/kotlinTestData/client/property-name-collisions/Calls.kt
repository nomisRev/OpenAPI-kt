package io.github.nomisrev.render.test.client.`property`.name.collisions

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.OptIn
import kotlin.String
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Calls internal constructor(
  private val __client: HttpClient,
) {
  public val post: Post = Post(__client)

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      callerName: String? = null,
      caller_name: String? = null,
      to: String,
    ) {
      val response = __client.post("calls") {
        contentType(ContentType.Application.Json)
        setBody(Body(callerName = callerName, caller_name = caller_name, to = to))
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    internal data class Body(
      @SerialName("caller-name")
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val callerName: String? = null,
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val caller_name: String? = null,
      public val to: String,
    )
  }
}
