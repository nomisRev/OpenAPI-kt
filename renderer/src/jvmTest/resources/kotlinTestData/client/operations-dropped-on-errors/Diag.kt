package io.github.nomisrev.render.test.client.operations.dropped.on.errors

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
 * - GET /items/{id}/tags: parameter Tags (in query, style form, explode true) has no supported serialization for its type, location, `style` and `explode`.
 * - POST /forms: request body (application/x-www-form-urlencoded) contains form fields \[Parameters\] that have no supported form serialization for their type and encoding (`style`, `explode`), and no alternative supported request body variant exists.
 */
public class Diag internal constructor(
  private val __client: HttpClient,
) : AutoCloseable {
  public val items: Items = Items(__client)

  public val mixed: Mixed = Mixed(__client)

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
