package io.github.nomisrev.render.test.client.union.decision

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
  public val shapes: Shapes = Shapes(__client)

  public val pets: Pets = Pets(__client)

  public val events: Events = Events(__client)

  public val coords: Coords = Coords(__client)

  public val payments: Payments = Payments(__client)

  public val fits: Fits = Fits(__client)

  public val owners: Owners = Owners(__client)

  public val profiles: Profiles = Profiles(__client)

  public val mixeds: Mixeds = Mixeds(__client)

  public val twins: Twins = Twins(__client)

  public val maybes: Maybes = Maybes(__client)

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
