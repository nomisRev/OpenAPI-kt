package io.github.nomisrev.render.test.client.union.decision.primitives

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
  public val colorOrTexts: ColorOrTexts = ColorOrTexts(__client)

  public val colorOrTextOrCounts: ColorOrTextOrCounts = ColorOrTextOrCounts(__client)

  public val colorOrSizes: ColorOrSizes = ColorOrSizes(__client)

  public val colorOrLights: ColorOrLights = ColorOrLights(__client)

  public val codeOrCounts: CodeOrCounts = CodeOrCounts(__client)

  public val codeOrColors: CodeOrColors = CodeOrColors(__client)

  public val flagOrBits: FlagOrBits = FlagOrBits(__client)

  public val ratioOrAmounts: RatioOrAmounts = RatioOrAmounts(__client)

  public val quarterOrAmounts: QuarterOrAmounts = QuarterOrAmounts(__client)

  public val maybeCodeOrCounts: MaybeCodeOrCounts = MaybeCodeOrCounts(__client)

  public val smallOrAmounts: SmallOrAmounts = SmallOrAmounts(__client)

  public val smallOrBigOrAmounts: SmallOrBigOrAmounts = SmallOrBigOrAmounts(__client)

  public val smallOrBigs: SmallOrBigs = SmallOrBigs(__client)

  public val whenOrTexts: WhenOrTexts = WhenOrTexts(__client)

  public val dayOrIdOrTexts: DayOrIdOrTexts = DayOrIdOrTexts(__client)

  public val whenOrIds: WhenOrIds = WhenOrIds(__client)

  public val colorOrSizeOrAnythings: ColorOrSizeOrAnythings = ColorOrSizeOrAnythings(__client)

  public val whenOrIdOrAnythings: WhenOrIdOrAnythings = WhenOrIdOrAnythings(__client)

  public val colorOrAnythings: ColorOrAnythings = ColorOrAnythings(__client)

  public val idOrAnythings: IdOrAnythings = IdOrAnythings(__client)

  public val smallOrAnythings: SmallOrAnythings = SmallOrAnythings(__client)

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
