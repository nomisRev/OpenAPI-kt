package io.github.nomisrev.render.test.client.union.decision.properties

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
  public val countedOrLabelleds: CountedOrLabelleds = CountedOrLabelleds(__client)

  public val maybeCountedOrLabelleds: MaybeCountedOrLabelleds = MaybeCountedOrLabelleds(__client)

  public val knownOrCustoms: KnownOrCustoms = KnownOrCustoms(__client)

  public val wholeOrFractions: WholeOrFractions = WholeOrFractions(__client)

  public val detailedOrSimples: DetailedOrSimples = DetailedOrSimples(__client)

  public val byNumberOrByNames: ByNumberOrByNames = ByNumberOrByNames(__client)

  public val boxedOrWrappeds: BoxedOrWrappeds = BoxedOrWrappeds(__client)

  public val countedOrLabelledOrAnythings: CountedOrLabelledOrAnythings =
      CountedOrLabelledOrAnythings(__client)

  public val countedsOrLabelledss: CountedsOrLabelledss = CountedsOrLabelledss(__client)

  public val assignedOrUnassigneds: AssignedOrUnassigneds = AssignedOrUnassigneds(__client)

  public val validOrInvalids: ValidOrInvalids = ValidOrInvalids(__client)

  public val okOrErrs: OkOrErrs = OkOrErrs(__client)

  public val v1OrV2s: V1OrV2s = V1OrV2s(__client)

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
