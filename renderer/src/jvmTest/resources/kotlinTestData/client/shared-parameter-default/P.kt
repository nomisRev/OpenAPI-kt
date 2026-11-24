package io.github.nomisrev.render.test.client.shared.parameter.default

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.`get`
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.encodeURLParameter
import kotlin.String
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class P internal constructor(
  private val __client: HttpClient,
) {
  public val delete: Delete = Delete(__client)

  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public val put: Put = Put(__client)

  @Serializable
  public enum class Mode(
    public val `value`: String,
  ) {
    @SerialName("live")
    Live("live"),
    @SerialName("draft")
    Draft("draft"),
    ;
  }

  public class Delete internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(mode: Mode? = null) {
      val response = __client.delete("p") {
        if (mode != null) {
          this.url.encodedParameters.append("mode", mode.value.encodeURLParameter())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }

  public class Get internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(mode: Mode? = Mode.Live) {
      val response = __client.get("p") {
        if (mode != null) {
          this.url.encodedParameters.append("mode", mode.value.encodeURLParameter())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(mode: Mode? = Mode.Live) {
      val response = __client.post("p") {
        if (mode != null) {
          this.url.encodedParameters.append("mode", mode.value.encodeURLParameter())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }

  public class Put internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke(mode: Mode? = null) {
      val response = __client.put("p") {
        if (mode != null) {
          this.url.encodedParameters.append("mode", mode.value.encodeURLParameter())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
