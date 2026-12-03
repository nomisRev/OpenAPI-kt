package io.github.nomisrev.render.test.client.operation.servers

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.AttributeKey
import kotlin.AutoCloseable
import kotlin.String
import kotlin.Unit

public class Api internal constructor(
  private val __client: HttpClient,
) : AutoCloseable {
  public val ordinary: Ordinary = Ordinary(__client)

  public val relative: Relative = Relative(__client)

  public val files: Files = Files(__client)

  public constructor(baseUrl: String = "https://api.example.com", block: HttpClientConfig<*>.() -> Unit) : this(HttpClient {
    defaultRequest { url(baseUrl) }
    block()
    // Ktor appends a relative path to the base URL only when its path ends with `/`.
    defaultRequest { url { if (!encodedPath.endsWith("/")) encodedPath += "/" } }
  }
  )

  public constructor(baseUrl: String = "https://api.example.com") : this(HttpClient {
    defaultRequest { url(baseUrl) }
    install(ContentNegotiation) { json() }
    // Ktor appends a relative path to the base URL only when its path ends with `/`.
    defaultRequest { url { if (!encodedPath.endsWith("/")) encodedPath += "/" } }
  }
  )

  public constructor(
    baseUrl: String = "https://api.example.com",
    serverUrl: String? = null,
    filesUrl: String = "https://files.example.com/v1",
    uploadsUrl: String = "https://uploads.example.com:8443/media/?token=abc",
    block: HttpClientConfig<*>.() -> Unit,
  ) : this(baseUrl, block) {
    if (serverUrl != null) {
      __client.attributes.put(AttributeKey<String>("OpenAPI servers: ../relative"), serverUrl)
    }
    __client.attributes.put(AttributeKey<String>("OpenAPI servers: https://files.example.com/v1 | https://files-backup.example.com"), filesUrl)
    __client.attributes.put(AttributeKey<String>("OpenAPI servers: https://uploads.example.com:8443/media/?token=abc"), uploadsUrl)
  }

  public constructor(
    baseUrl: String = "https://api.example.com",
    serverUrl: String? = null,
    filesUrl: String = "https://files.example.com/v1",
    uploadsUrl: String = "https://uploads.example.com:8443/media/?token=abc",
  ) : this(baseUrl) {
    if (serverUrl != null) {
      __client.attributes.put(AttributeKey<String>("OpenAPI servers: ../relative"), serverUrl)
    }
    __client.attributes.put(AttributeKey<String>("OpenAPI servers: https://files.example.com/v1 | https://files-backup.example.com"), filesUrl)
    __client.attributes.put(AttributeKey<String>("OpenAPI servers: https://uploads.example.com:8443/media/?token=abc"), uploadsUrl)
  }

  override fun close() {
    __client.close()
  }
}
