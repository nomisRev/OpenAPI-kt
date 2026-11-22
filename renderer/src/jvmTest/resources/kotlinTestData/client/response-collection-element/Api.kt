package io.github.nomisrev.render.test.client.response.collection.element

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
  public val oneOfDefault: OneOfDefault = OneOfDefault(__client)

  public val anyOfDefault: AnyOfDefault = AnyOfDefault(__client)

  public val mapSecond: MapSecond = MapSecond(__client)

  public val oneOfOnly: OneOfOnly = OneOfOnly(__client)

  public val anyOfOnly: AnyOfOnly = AnyOfOnly(__client)

  public val mapOnly: MapOnly = MapOnly(__client)

  public val objects: Objects = Objects(__client)

  public val enums: Enums = Enums(__client)

  public val nullable: Nullable = Nullable(__client)

  public val refUnion: RefUnion = RefUnion(__client)

  public val nestedUnion: NestedUnion = NestedUnion(__client)

  public val nestedMapUnion: NestedMapUnion = NestedMapUnion(__client)

  public val different: Different = Different(__client)

  public val unions: Unions = Unions(__client)

  public val equal: Equal = Equal(__client)

  public val range: Range = Range(__client)

  public val mediaTypes: MediaTypes = MediaTypes(__client)

  public val taken: Taken = Taken(__client)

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
