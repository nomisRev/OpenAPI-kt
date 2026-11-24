package io.github.nomisrev.render.test.client.media.type.body.names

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
  public val equal: Equal = Equal(__client)

  public val different: Different = Different(__client)

  public val removeBg: RemoveBg = RemoveBg(__client)

  public val clickMeter: ClickMeter = ClickMeter(__client)

  public val shutterstock: Shutterstock = Shutterstock(__client)

  public val token: Token = Token(__client)

  public val oneOfOrText: OneOfOrText = OneOfOrText(__client)

  public val oneOfOrMultipart: OneOfOrMultipart = OneOfOrMultipart(__client)

  public val refOrXml: RefOrXml = RefOrXml(__client)

  public val three: Three = Three(__client)

  public val sharedEnum: SharedEnum = SharedEnum(__client)

  public val sharedOutside: SharedOutside = SharedOutside(__client)

  public val twoShared: TwoShared = TwoShared(__client)

  public val everyMediaType: EveryMediaType = EveryMediaType(__client)

  public val lists: Lists = Lists(__client)

  public val oneOfTwice: OneOfTwice = OneOfTwice(__client)

  public val shops: Shops = Shops(__client)

  public val last: Last = Last(__client)

  public val single: Single = Single(__client)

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
