package io.github.nomisrev.render.test.client.list.default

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

public class Nullable internal constructor(
  private val __client: HttpClient,
) {
  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(
      active: List<Active?>? = listOf(null, Active.Start),
      strict: List<Strict>? = null,
      labels: List<String?>? = listOf(null, "a"),
    ) {
      val response = __client.get("nullable") {
        active.orEmpty().filterNotNull().forEach { this.url.encodedParameters.append("active", it.value.encodeURLParameter()) }
        strict?.forEach { this.url.encodedParameters.append("strict", it.value.encodeURLParameter()) }
        labels.orEmpty().filterNotNull().forEach { this.url.encodedParameters.append("labels", it.encodeURLParameter()) }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @Serializable
    public enum class Active(
      public val `value`: String,
    ) {
      @SerialName("start")
      Start("start"),
      @SerialName("stop")
      Stop("stop"),
      ;
    }

    @Serializable
    public enum class Strict(
      public val `value`: String,
    ) {
      @SerialName("start")
      Start("start"),
      @SerialName("stop")
      Stop("stop"),
      ;
    }
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(body: Schedule) {
      val response = __client.post("nullable") {
        contentType(ContentType.Application.Json)
        setBody(body)
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
