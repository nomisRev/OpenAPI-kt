package io.github.nomisrev.render.test.client.expanded.path.parameter.types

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
  public val v1: V1 = V1(__client)

  public val verify: Verify = Verify(__client)

  public val json: Json = Json(__client)

  public val xml: Xml = Xml(__client)

  public val shops: Shops = Shops(__client)

  public val taken: Taken = Taken(__client)

  public val modes: Modes = Modes(__client)

  public val reports: Reports = Reports(__client)

  public val v2: V2 = V2(__client)

  public val accounts: Accounts = Accounts(__client)

  public val users: Users = Users(__client)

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
