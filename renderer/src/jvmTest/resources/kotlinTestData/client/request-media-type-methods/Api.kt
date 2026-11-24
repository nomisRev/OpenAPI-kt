package io.github.nomisrev.render.test.client.request.media.type.methods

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
  public val jsonOrXml: JsonOrXml = JsonOrXml(__client)

  public val jsonOrForm: JsonOrForm = JsonOrForm(__client)

  public val formOrMultipart: FormOrMultipart = FormOrMultipart(__client)

  public val textOrForm: TextOrForm = TextOrForm(__client)

  public val bytesOrMultipart: BytesOrMultipart = BytesOrMultipart(__client)

  public val jsonOrFlux: JsonOrFlux = JsonOrFlux(__client)

  public val oneOfOrText: OneOfOrText = OneOfOrText(__client)

  public val optional: Optional = Optional(__client)

  public val optionalJsonOrXml: OptionalJsonOrXml = OptionalJsonOrXml(__client)

  public val optionalSchemaless: OptionalSchemaless = OptionalSchemaless(__client)

  public val optionalOneOf: OptionalOneOf = OptionalOneOf(__client)

  public val negotiated: Negotiated = Negotiated(__client)

  public val formCharsets: FormCharsets = FormCharsets(__client)

  public val imageOrVideo: ImageOrVideo = ImageOrVideo(__client)

  public val anyOrJson: AnyOrJson = AnyOrJson(__client)

  public val applicationOrText: ApplicationOrText = ApplicationOrText(__client)

  public val multipartRange: MultipartRange = MultipartRange(__client)

  public val rangedResponse: RangedResponse = RangedResponse(__client)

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
