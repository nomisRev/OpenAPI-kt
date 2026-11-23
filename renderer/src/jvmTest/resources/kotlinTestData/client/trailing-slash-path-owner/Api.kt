package io.github.nomisrev.render.test.client.trailing.slash.path.owner

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import kotlin.AutoCloseable
import kotlin.OptIn
import kotlin.String
import kotlin.Unit
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

public class Api internal constructor(
  private val __client: HttpClient,
) : AutoCloseable {
  public val post: Post = Post(__client)

  public val company: Company = Company(__client)

  public val creditors: Creditors = Creditors(__client)

  public val orders: Orders = Orders(__client)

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

  public class Post internal constructor(
    private val __client: HttpClient,
  ) {
    public suspend operator fun invoke() {
      val response = __client.post("")
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun json(body: Body? = null) {
      val response = __client.post("") {
        body?.let {
          contentType(ContentType.Application.Json)
          setBody(it)
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    public suspend fun xml(body: Body? = null) {
      val response = __client.post("") {
        body?.let {
          contentType(ContentType.Application.Xml)
          setBody(it)
        }
      }
      if (response.status.value != 204) throw ResponseException(response, "")
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    public data class Body(
      @EncodeDefault(EncodeDefault.Mode.NEVER)
      public val a: String? = null,
    )
  }
}
