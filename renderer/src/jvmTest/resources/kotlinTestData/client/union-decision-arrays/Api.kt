package io.github.nomisrev.render.test.client.union.decision.arrays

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
  public val namesOrPetss: NamesOrPetss = NamesOrPetss(__client)

  public val catsOrDogss: CatsOrDogss = CatsOrDogss(__client)

  public val cardsOrBankss: CardsOrBankss = CardsOrBankss(__client)

  public val namesOrCountss: NamesOrCountss = NamesOrCountss(__client)

  public val colorsOrSizess: ColorsOrSizess = ColorsOrSizess(__client)

  public val colorsOrNamess: ColorsOrNamess = ColorsOrNamess(__client)

  public val countsOrAmountss: CountsOrAmountss = CountsOrAmountss(__client)

  public val colorsOrSizesOrNamess: ColorsOrSizesOrNamess = ColorsOrSizesOrNamess(__client)

  public val codesOrCountss: CodesOrCountss = CodesOrCountss(__client)

  public val maybeColorsOrMaybeNamess: MaybeColorsOrMaybeNamess = MaybeColorsOrMaybeNamess(__client)

  public val smallsOrBigsOrAmountss: SmallsOrBigsOrAmountss = SmallsOrBigsOrAmountss(__client)

  public val sharesOrAmountss: SharesOrAmountss = SharesOrAmountss(__client)

  public val portionsOrAmountss: PortionsOrAmountss = PortionsOrAmountss(__client)

  public val flagsOrBitss: FlagsOrBitss = FlagsOrBitss(__client)

  public val maybeTextRowsOrMaybeCountRowss: MaybeTextRowsOrMaybeCountRowss =
      MaybeTextRowsOrMaybeCountRowss(__client)

  public val petsOrMaybeNamesOrMaybeCountss: PetsOrMaybeNamesOrMaybeCountss =
      PetsOrMaybeNamesOrMaybeCountss(__client)

  public val petsOrPuppiesOrKittenss: PetsOrPuppiesOrKittenss = PetsOrPuppiesOrKittenss(__client)

  public val textRowsOrCountRowss: TextRowsOrCountRowss = TextRowsOrCountRowss(__client)

  public val nameOrNamesOrPetss: NameOrNamesOrPetss = NameOrNamesOrPetss(__client)

  public val namesOrPetsOrAnythings: NamesOrPetsOrAnythings = NamesOrPetsOrAnythings(__client)

  public val namesOrAnythings: NamesOrAnythings = NamesOrAnythings(__client)

  public val namesOrValuess: NamesOrValuess = NamesOrValuess(__client)

  public val maybeNamesOrPetss: MaybeNamesOrPetss = MaybeNamesOrPetss(__client)

  public val maybeNamesOrMaybeCountss: MaybeNamesOrMaybeCountss = MaybeNamesOrMaybeCountss(__client)

  public val petsOrAnimalss: PetsOrAnimalss = PetsOrAnimalss(__client)

  public val petsOrPuppiess: PetsOrPuppiess = PetsOrPuppiess(__client)

  public val trees: Trees = Trees(__client)

  public val forests: Forests = Forests(__client)

  public val bytesOrChunkss: BytesOrChunkss = BytesOrChunkss(__client)

  public val petsOrObjectss: PetsOrObjectss = PetsOrObjectss(__client)

  public val petsOrPetsAndNamess: PetsOrPetsAndNamess = PetsOrPetsAndNamess(__client)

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
