package io.github.nomisrev.render.test.client.union.decision.maps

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
  public val labelsOrCountss: LabelsOrCountss = LabelsOrCountss(__client)

  public val petsOrTagss: PetsOrTagss = PetsOrTagss(__client)

  public val catsOrDogss: CatsOrDogss = CatsOrDogss(__client)

  public val colorsOrNamess: ColorsOrNamess = ColorsOrNamess(__client)

  public val maybeLabelsOrMaybeCountss: MaybeLabelsOrMaybeCountss =
      MaybeLabelsOrMaybeCountss(__client)

  public val variables: Variables = Variables(__client)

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
