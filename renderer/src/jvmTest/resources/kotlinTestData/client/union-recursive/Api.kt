package io.github.nomisrev.render.test.client.union.recursive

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
  public val trees: Trees = Trees(__client)

  public val maybeTrees: MaybeTrees = MaybeTrees(__client)

  public val anyTrees: AnyTrees = AnyTrees(__client)

  public val dicts: Dicts = Dicts(__client)

  public val pings: Pings = Pings(__client)

  public val pongs: Pongs = Pongs(__client)

  public val outers: Outers = Outers(__client)

  public val inners: Inners = Inners(__client)

  public val nesteds: Nesteds = Nesteds(__client)

  public val holders: Holders = Holders(__client)

  public val nodeOrTexts: NodeOrTexts = NodeOrTexts(__client)

  public val exprs: Exprs = Exprs(__client)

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
