package io.github.nomisrev.render.test.client.`enum`.list.default.no.member

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlin.collections.List
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Issues internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(states: List<States>? = null) {
      val response = __client.get("issues") {
        states?.forEach { this.url.encodedParameters.append("states", it.value.encodeURLParameter()) }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public enum class States(
      public val `value`: String,
    ) {
      @SerialName("open")
      Open("open"),
      @SerialName("closed")
      Closed("closed"),
      ;
    }
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Filter) {
      val response = __client.post("issues") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
