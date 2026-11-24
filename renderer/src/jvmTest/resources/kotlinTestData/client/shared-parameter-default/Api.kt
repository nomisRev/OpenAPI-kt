package io.github.nomisrev.render.test.client.shared.parameter.default

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.`get`
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import kotlin.AutoCloseable
import kotlin.String
import kotlin.Unit
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

public class Api internal constructor(
  private val __client: HttpClient,
) : AutoCloseable {
  public val delete: Delete = Delete(__client)

  public val `get`: Get = Get(__client)

  public val post: Post = Post(__client)

  public val put: Put = Put(__client)

  public val p: P = P(__client)

  public val one: One = One(__client)

  public val differ: Differ = Differ(__client)

  public constructor(baseUrl: String, block: HttpClientConfig<*>.() -> Unit) : this(HttpClient {
    defaultRequest { url(baseUrl) }
    block()
    // Ktor appends a relative path to the base URL only when its path ends with `/`.
    defaultRequest { url { if (!encodedPath.endsWith("/")) encodedPath += "/" } }
  }
  )

  public constructor(baseUrl: String) : this(HttpClient {
    defaultRequest { url(baseUrl) }
    install(ContentNegotiation) { json() }
    // Ktor appends a relative path to the base URL only when its path ends with `/`.
    defaultRequest { url { if (!encodedPath.endsWith("/")) encodedPath += "/" } }
  }
  )

  override fun close() {
    __client.close()
  }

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
      val response = __client.delete("") {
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
      val response = __client.get("") {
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
      val response = __client.post("") {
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
      val response = __client.put("") {
        if (mode != null) {
          this.url.encodedParameters.append("mode", mode.value.encodeURLParameter())
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }
  }
}
