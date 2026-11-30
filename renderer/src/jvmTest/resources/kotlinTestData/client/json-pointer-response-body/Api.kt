package io.github.nomisrev.render.test.client.json.pointer.response.body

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
  public val pets: Pets = Pets(__client)

  public val featured: Featured = Featured(__client)

  public val users: Users = Users(__client)

  public val me: Me = Me(__client)

  public val companies: Companies = Companies(__client)

  public val orders: Orders = Orders(__client)

  public val lines: Lines = Lines(__client)

  public val projects: Projects = Projects(__client)

  public val owners: Owners = Owners(__client)

  public val tags: Tags = Tags(__client)

  public val reports: Reports = Reports(__client)

  public val teams: Teams = Teams(__client)

  public val overview: Overview = Overview(__client)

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
