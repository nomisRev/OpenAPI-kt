package io.github.nomisrev.render.test.client.response.media.type.methods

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
  public val same: Same = Same(__client)

  public val sameInline: SameInline = SameInline(__client)

  public val sameStatuses: SameStatuses = SameStatuses(__client)

  public val sameWithBody: SameWithBody = SameWithBody(__client)

  public val strings: Strings = Strings(__client)

  public val different: Different = Different(__client)

  public val differentOneRequest: DifferentOneRequest = DifferentOneRequest(__client)

  public val crossed: Crossed = Crossed(__client)

  public val crossedFirst: CrossedFirst = CrossedFirst(__client)

  public val crossedOptional: CrossedOptional = CrossedOptional(__client)

  public val grouped: Grouped = Grouped(__client)

  public val groupedInline: GroupedInline = GroupedInline(__client)

  public val twoGroups: TwoGroups = TwoGroups(__client)

  public val groupedStatuses: GroupedStatuses = GroupedStatuses(__client)

  public val groupedStrings: GroupedStrings = GroupedStrings(__client)

  public val groupedCrossed: GroupedCrossed = GroupedCrossed(__client)

  public val coverage: Coverage = Coverage(__client)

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
