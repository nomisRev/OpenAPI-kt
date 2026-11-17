package io.github.nomisrev.render.test.client.discriminator.without.mapping

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.encodedPath
import io.ktor.serialization.kotlinx.json.json
import kotlin.AutoCloseable
import kotlin.String
import kotlin.Unit

public class Directory internal constructor(
  private val __client: HttpClient,
) : AutoCloseable {
  public val directoryObjects: DirectoryObjects = DirectoryObjects(__client)

  public val users: Users = Users(__client)

  public val groups: Groups = Groups(__client)

  public val applications: Applications = Applications(__client)

  public val reports: Reports = Reports(__client)

  public val objects: Objects = Objects(__client)

  public val selectors: Selectors = Selectors(__client)

  public val holders: Holders = Holders(__client)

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
