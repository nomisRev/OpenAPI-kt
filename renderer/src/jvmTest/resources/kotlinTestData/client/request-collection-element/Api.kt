package io.github.nomisrev.render.test.client.request.collection.element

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
  public val required: Required = Required(__client)

  public val optional: Optional = Optional(__client)

  public val nested: Nested = Nested(__client)

  public val maps: Maps = Maps(__client)

  public val enums: Enums = Enums(__client)

  public val unions: Unions = Unions(__client)

  public val refs: Refs = Refs(__client)

  public val mediaTypes: MediaTypes = MediaTypes(__client)

  public val jsonTypes: JsonTypes = JsonTypes(__client)

  public val withForm: WithForm = WithForm(__client)

  public val responseDifferent: ResponseDifferent = ResponseDifferent(__client)

  public val responseEqual: ResponseEqual = ResponseEqual(__client)

  public val responseSealed: ResponseSealed = ResponseSealed(__client)

  public val responseSealedEqual: ResponseSealedEqual = ResponseSealedEqual(__client)

  public val taken: Taken = Taken(__client)

  public val flattened: Flattened = Flattened(__client)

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
