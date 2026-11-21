package io.github.nomisrev.render.test.client.union.sibling.properties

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
  public val results: Results = Results(__client)

  public val entityDatas: EntityDatas = EntityDatas(__client)

  public val checkRuns: CheckRuns = CheckRuns(__client)

  public val readyToPays: ReadyToPays = ReadyToPays(__client)

  public val records: Records = Records(__client)

  public val transactions: Transactions = Transactions(__client)

  public val statements: Statements = Statements(__client)

  public val ratess: Ratess = Ratess(__client)

  public val notices: Notices = Notices(__client)

  public val codes: Codes = Codes(__client)

  public val levels: Levels = Levels(__client)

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
