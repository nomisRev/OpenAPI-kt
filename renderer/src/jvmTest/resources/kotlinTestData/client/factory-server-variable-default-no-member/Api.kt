package io.github.nomisrev.render.test.client.factory.server.variable.default.no.member

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import kotlin.AutoCloseable
import kotlin.String
import kotlin.Unit

public class Api internal constructor(
  private val __client: HttpClient,
) : AutoCloseable {
  public val ping: Ping = Ping(__client)

  public constructor(server: ApiServer = ApiServer.ApiExample, block: HttpClientConfig<*>.() -> Unit) : this(HttpClient {
    defaultRequest { url(server.url) }
    block()
    // Ktor appends a relative path to the base URL only when its path ends with `/`.
    defaultRequest { url { if (!encodedPath.endsWith("/")) encodedPath += "/" } }
  }
  )

  public constructor(server: ApiServer = ApiServer.ApiExample) : this(HttpClient {
    defaultRequest { url(server.url) }
    install(ContentNegotiation) { json() }
    // Ktor appends a relative path to the base URL only when its path ends with `/`.
    defaultRequest { url { if (!encodedPath.endsWith("/")) encodedPath += "/" } }
  }
  )

  override fun close() {
    __client.close()
  }
}

public sealed interface ApiServer {
  public val url: String

  public data object ApiExample : ApiServer {
    override val url: String = "https://api.example.com"
  }

  public data class Account(
    public val account: String = "acme",
    public val environment: Environment,
    public val region: Region = Region.Eu,
  ) : ApiServer {
    override val url: String
      get() = "https://${account}.${environment.value}.${region.value}.example.com"

    public enum class Environment(
      public val `value`: String,
    ) {
      Stable("stable"),
      Beta("beta"),
      ;
    }

    public enum class Region(
      public val `value`: String,
    ) {
      Eu("eu"),
      Us("us"),
      ;
    }
  }

  public data class Custom(
    override val url: String,
  ) : ApiServer
}
