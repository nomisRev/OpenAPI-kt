package io.github.nomisrev.render.test.client.json.pointer.parameter

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import kotlin.AutoCloseable
import kotlin.String
import kotlin.Unit

/**
 * Operations of the document that are not generated, with the reason:
 * - GET /hidden: parameter filters (in query, style form, explode true) has no supported serialization for its type, location, `style` and `explode`.
 */
public class Api internal constructor(
  private val __client: HttpClient,
) : AutoCloseable {
  public val volumes: Volumes = Volumes(__client)

  public val hidden: Hidden = Hidden(__client)

  public val shared: Shared = Shared(__client)

  public val owned: Owned = Owned(__client)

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
}
