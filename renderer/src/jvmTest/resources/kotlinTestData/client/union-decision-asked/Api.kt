package io.github.nomisrev.render.test.client.union.decision.asked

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
  public val stages: Stages = Stages(__client)

  public val problems: Problems = Problems(__client)

  public val troubles: Troubles = Troubles(__client)

  public val readings: Readings = Readings(__client)

  public val rowss: Rowss = Rowss(__client)

  public val listss: Listss = Listss(__client)

  public val events: Events = Events(__client)

  public val chains: Chains = Chains(__client)

  public val deeps: Deeps = Deeps(__client)

  public val bags: Bags = Bags(__client)

  public val precisions: Precisions = Precisions(__client)

  public val stamps: Stamps = Stamps(__client)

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
