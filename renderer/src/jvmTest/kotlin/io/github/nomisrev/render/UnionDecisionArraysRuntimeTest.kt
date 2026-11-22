package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.arrays.Animal
import io.github.nomisrev.render.test.client.union.decision.arrays.Flag
import io.github.nomisrev.render.test.client.union.decision.arrays.Forest
import io.github.nomisrev.render.test.client.union.decision.arrays.FlagsOrBits
import io.github.nomisrev.render.test.client.union.decision.arrays.Kitten
import io.github.nomisrev.render.test.client.union.decision.arrays.MaybeTextRowsOrMaybeCountRows
import io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrMaybeNamesOrMaybeCounts
import io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrPuppiesOrKittens
import io.github.nomisrev.render.test.client.union.decision.arrays.Portion
import io.github.nomisrev.render.test.client.union.decision.arrays.PortionsOrAmounts
import io.github.nomisrev.render.test.client.union.decision.arrays.Share
import io.github.nomisrev.render.test.client.union.decision.arrays.SharesOrAmounts
import io.github.nomisrev.render.test.client.union.decision.arrays.Api
import io.github.nomisrev.render.test.client.union.decision.arrays.Bank
import io.github.nomisrev.render.test.client.union.decision.arrays.BytesOrChunks
import io.github.nomisrev.render.test.client.union.decision.arrays.Card
import io.github.nomisrev.render.test.client.union.decision.arrays.CardsOrBanks
import io.github.nomisrev.render.test.client.union.decision.arrays.Cat
import io.github.nomisrev.render.test.client.union.decision.arrays.CatsOrDogs
import io.github.nomisrev.render.test.client.union.decision.arrays.Code
import io.github.nomisrev.render.test.client.union.decision.arrays.CodesOrCounts
import io.github.nomisrev.render.test.client.union.decision.arrays.Color
import io.github.nomisrev.render.test.client.union.decision.arrays.ColorsOrNames
import io.github.nomisrev.render.test.client.union.decision.arrays.ColorsOrSizes
import io.github.nomisrev.render.test.client.union.decision.arrays.ColorsOrSizesOrNames
import io.github.nomisrev.render.test.client.union.decision.arrays.CountsOrAmounts
import io.github.nomisrev.render.test.client.union.decision.arrays.Dog
import io.github.nomisrev.render.test.client.union.decision.arrays.MaybeColorsOrMaybeNames
import io.github.nomisrev.render.test.client.union.decision.arrays.MaybeNamesOrMaybeCounts
import io.github.nomisrev.render.test.client.union.decision.arrays.MaybeNamesOrPets
import io.github.nomisrev.render.test.client.union.decision.arrays.NameOrNamesOrPets
import io.github.nomisrev.render.test.client.union.decision.arrays.NamesOrAnything
import io.github.nomisrev.render.test.client.union.decision.arrays.NamesOrCounts
import io.github.nomisrev.render.test.client.union.decision.arrays.NamesOrPets
import io.github.nomisrev.render.test.client.union.decision.arrays.NamesOrPetsOrAnything
import io.github.nomisrev.render.test.client.union.decision.arrays.NamesOrValues
import io.github.nomisrev.render.test.client.union.decision.arrays.Pet
import io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrAnimals
import io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrObjects
import io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrPetsAndNames
import io.github.nomisrev.render.test.client.union.decision.arrays.PetsOrPuppies
import io.github.nomisrev.render.test.client.union.decision.arrays.Puppy
import io.github.nomisrev.render.test.client.union.decision.arrays.Size
import io.github.nomisrev.render.test.client.union.decision.arrays.SmallsOrBigsOrAmounts
import io.github.nomisrev.render.test.client.union.decision.arrays.TextRowsOrCountRows
import io.github.nomisrev.render.test.client.union.decision.arrays.Tree
import io.github.nomisrev.render.test.client.union.decision.arrays.UnionSerializationException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/union-decision-arrays` golden, with the default `Json` and Ktor's `json()`: a union
 * of arrays selects its case by the first element of the array, and decodes the whole array once with that case. Every
 * case decodes and round trips; an empty array is the first array case; a malformed later element is the selected
 * case's own error; a first element no case admits fails with a [UnionSerializationException] that says what was
 * expected of it, and carries the whole array. An array case is selected when it admits every element, the most
 * specific of those that do: elements that every case reads alike (`null`, an empty inner array) are skipped, and an
 * enum, an integer range or an optional key is checked on all elements. Only what that does not decide is still tried.
 */
class UnionDecisionArraysRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private inline fun <reified T> decode(json: String): T = Json.decodeFromString(serializer<T>(), json)

    /** [json] decodes as [expected], and [expected] encodes back to [json]. */
    private inline fun <reified T> assertDecodes(json: String, expected: T) {
        val serializer: KSerializer<T> = serializer()
        assertEquals(expected, Json.decodeFromString(serializer, json))
        assertEquals(Json.parseToJsonElement(json), Json.parseToJsonElement(Json.encodeToString(serializer, expected)))
    }

    /** No case admits [json]: the error says so, with the whole value and what was [expected], and tried no case. */
    private inline fun <reified T> assertNoCase(json: String, expected: String) {
        val error = assertFailsWith<UnionSerializationException> { decode<T>(json) }
        val message = error.message.orEmpty()
        assertTrue(message.endsWith(": $expected"), "Expected '$expected' in: $message")
        assertEquals(Json.parseToJsonElement(json), error.payload)
        assertTrue(error.errors.isEmpty(), "Expected no case to be tried, but: ${error.errors}")
    }

    /** [json] is malformed for the case it selects: that case's own error, mentioning [text], not a union error. */
    private inline fun <reified T> assertCaseError(json: String, text: String) {
        val error = assertFailsWith<SerializationException> { decode<T>(json) }
        assertFalse(error is UnionSerializationException, "Expected the case's own error, but was: ${error.message}")
        assertTrue(text in error.message.orEmpty(), "Expected '$text' in: ${error.message}")
    }

    @Test
    fun theKindOfTheFirstElementSelectsTheArrayCase(): Unit = runBlocking {
        assertEquals(NamesOrPets.CaseStrings(listOf("a")), api("[\"a\"]").namesOrPetss.get())
        assertDecodes<NamesOrPets>("[\"a\",\"b\"]", NamesOrPets.CaseStrings(listOf("a", "b")))
        assertDecodes<NamesOrPets>("[{\"name\":\"x\"}]", NamesOrPets.CasePetList(listOf(Pet("x"))))
    }

    @Test
    fun anEmptyArrayIsTheFirstArrayCase(): Unit = runBlocking {
        assertEquals(NamesOrPets.CaseStrings(emptyList()), api("[]").namesOrPetss.get())
        assertDecodes<NamesOrPets>("[]", NamesOrPets.CaseStrings(emptyList()))
        assertDecodes<CatsOrDogs>("[]", CatsOrDogs.CaseCatList(emptyList()))
        assertDecodes<TextRowsOrCountRows>("[]", TextRowsOrCountRows.CaseStringsList(emptyList()))
    }

    @Test
    fun aMalformedLaterElementIsTheSelectedCasesOwnError(): Unit = runBlocking {
        assertCaseError<NamesOrPets>("[\"a\",1]", "1")
        assertCaseError<NamesOrPets>("[{\"name\":\"x\"},\"a\"]", "a")
        assertCaseError<NamesOrCounts>("[1,\"a\"]", "a")
    }

    @Test
    fun aFirstElementNoCaseAdmitsIsNoCase(): Unit = runBlocking {
        assertNoCase<NamesOrPets>("[1]", "expected the first element to be a string or an object")
        assertNoCase<NamesOrPets>("[null,\"a\"]", "expected the first element to be a string or an object")
        assertNoCase<NamesOrPets>("{}", "expected an array")
    }

    @Test
    fun objectItemsAreToldApartByAKeyOfTheFirstElement(): Unit = runBlocking {
        assertEquals(CatsOrDogs.CaseDogList(listOf(Dog("b"))), api("[{\"bark\":\"b\"}]").catsOrDogss.get())
        assertDecodes<CatsOrDogs>("[{\"meow\":\"m\"},{\"meow\":\"n\"}]", CatsOrDogs.CaseCatList(listOf(Cat("m"), Cat("n"))))
        assertDecodes<CatsOrDogs>("[{\"bark\":\"b\"}]", CatsOrDogs.CaseDogList(listOf(Dog("b"))))
        assertCaseError<CatsOrDogs>("[{\"meow\":\"m\"},{\"bark\":\"b\"}]", "bark")
        assertNoCase<CatsOrDogs>("[{\"purr\":1}]", "expected the first element to have one of the keys [meow, bark]")
        assertNoCase<CatsOrDogs>("[\"a\"]", "expected the first element to be an object")
    }

    @Test
    fun objectItemsAreToldApartByTheTagOfTheFirstElement(): Unit = runBlocking {
        val card = Card(Card.Type.Card, "1")
        assertEquals(CardsOrBanks.CaseCardList(listOf(card)), api("[{\"type\":\"card\",\"number\":\"1\"}]").cardsOrBankss.get())
        assertDecodes<CardsOrBanks>("[{\"type\":\"bank\",\"iban\":\"BE1\"}]", CardsOrBanks.CaseBankList(listOf(Bank(Bank.Type.Bank, "BE1"))))
        assertCaseError<CardsOrBanks>("[{\"type\":\"card\",\"number\":\"1\"},{\"type\":\"bank\",\"iban\":\"BE1\"}]", "bank")
        assertNoCase<CardsOrBanks>("[{\"type\":\"cash\"}]", "expected 'type' of the first element to be one of [card, bank]")
    }

    @Test
    fun stringAndIntegerItemsAreToldApartByTheKind(): Unit = runBlocking {
        assertEquals(NamesOrCounts.CaseLongs(listOf(1, 2)), api("[1,2]").namesOrCountss.get())
        assertDecodes<NamesOrCounts>("[\"a\"]", NamesOrCounts.CaseStrings(listOf("a")))
        assertNoCase<NamesOrCounts>("[true]", "expected the first element to be a string or a number")
    }

    @Test
    fun itemsOfTwoEnumsAreToldApartByTheMembershipOfTheFirstElement(): Unit = runBlocking {
        assertEquals(ColorsOrSizes.CaseSizeList(listOf(Size.Small)), api("[\"small\"]").colorsOrSizess.get())
        assertDecodes<ColorsOrSizes>("[\"red\",\"green\"]", ColorsOrSizes.CaseColorList(listOf(Color.Red, Color.Green)))
        assertCaseError<ColorsOrSizes>("[\"red\",\"small\"]", "small")
        assertNoCase<ColorsOrSizes>("[\"blue\"]", "expected the first element to be one of [red, green, small, large]")
        assertNoCase<ColorsOrSizes>("[1]", "expected the first element to be a string")
    }

    /** `"red"` is both a `Color` and a string: the enum items only when every element is a member. */
    @Test
    fun theEnumItemsWhenEveryElementIsAMember(): Unit = runBlocking {
        assertEquals(ColorsOrNames.CaseColorList(listOf(Color.Red)), api("[\"red\"]").colorsOrNamess.get())
        assertDecodes<ColorsOrNames>("[\"red\",\"green\"]", ColorsOrNames.CaseColorList(listOf(Color.Red, Color.Green)))
        assertDecodes<ColorsOrNames>("[\"red\",\"blue\"]", ColorsOrNames.CaseStrings(listOf("red", "blue")))
        assertDecodes<ColorsOrNames>("[\"blue\"]", ColorsOrNames.CaseStrings(listOf("blue")))
        assertDecodes<ColorsOrNames>("[]", ColorsOrNames.CaseColorList(emptyList()))
        assertCaseError<ColorsOrNames>("[\"red\",1]", "1")
        assertNoCase<ColorsOrNames>("[1]", "expected the first element to be a string")
    }

    @Test
    fun theItemsOfOneOfTwoEnumsWhenEveryElementIsItsMember(): Unit = runBlocking {
        assertEquals(ColorsOrSizesOrNames.CaseSizeList(listOf(Size.Small)), api("[\"small\"]").colorsOrSizesOrNamess.get())
        assertDecodes<ColorsOrSizesOrNames>("[\"green\",\"red\"]", ColorsOrSizesOrNames.CaseColorList(listOf(Color.Green, Color.Red)))
        assertDecodes<ColorsOrSizesOrNames>("[\"red\",\"small\"]", ColorsOrSizesOrNames.CaseStrings(listOf("red", "small")))
        assertDecodes<ColorsOrSizesOrNames>("[]", ColorsOrSizesOrNames.CaseColorList(emptyList()))
        // Ktor's lenient `json()` reads a number as a string: the kind of the first element is checked first.
        val error = assertFailsWith<Exception> { api("[1]").colorsOrSizesOrNamess.get() }
        assertTrue(error.message.orEmpty().endsWith(": expected the first element to be a string"), error.message)
    }

    @Test
    fun theIntegerEnumItemsWhenEveryElementIsAMember(): Unit = runBlocking {
        assertEquals(CodesOrCounts.CaseCodeList(listOf(Code.`300`, Code.`600`)), api("[300,600]").codesOrCountss.get())
        assertDecodes<CodesOrCounts>("[300,5]", CodesOrCounts.CaseLongs(listOf(300, 5)))
        assertCaseError<CodesOrCounts>("[300,\"x\"]", "x")
        assertNoCase<CodesOrCounts>("[\"300\"]", "expected the first element to be a number")
    }

    @Test
    fun theNullableEnumItemsWhenEveryElementIsAMemberOrNull(): Unit = runBlocking {
        assertEquals(
            MaybeColorsOrMaybeNames.CaseColorList(listOf(null, Color.Red)),
            api("[null,\"red\"]").maybeColorsOrMaybeNamess.get(),
        )
        assertDecodes<MaybeColorsOrMaybeNames>("[\"red\",null]", MaybeColorsOrMaybeNames.CaseColorList(listOf(Color.Red, null)))
        assertDecodes<MaybeColorsOrMaybeNames>("[null,\"blue\"]", MaybeColorsOrMaybeNames.CaseStrings(listOf(null, "blue")))
        assertDecodes<MaybeColorsOrMaybeNames>("[null]", MaybeColorsOrMaybeNames.CaseColorList(listOf(null)))
        assertNoCase<MaybeColorsOrMaybeNames>("[null,1]", "expected the first element that is not null to be a string")
    }

    /** `1` is both an integer and a number: the integers only when every element is an integer. */
    @Test
    fun theIntegerItemsWhenEveryElementIsAnInteger(): Unit = runBlocking {
        assertEquals(CountsOrAmounts.CaseLongs(listOf(1, 2)), api("[1,2]").countsOrAmountss.get())
        assertEquals(CountsOrAmounts.CaseDoubles(listOf(1.0, 1.5)), decode<CountsOrAmounts>("[1,1.5]"))
        assertDecodes<CountsOrAmounts>("[1.5]", CountsOrAmounts.CaseDoubles(listOf(1.5)))
        assertDecodes<CountsOrAmounts>("[]", CountsOrAmounts.CaseLongs(emptyList()))
        assertCaseError<CountsOrAmounts>("[1,\"a\"]", "a")
        assertNoCase<CountsOrAmounts>("[\"1\"]", "expected the first element to be a number")
    }

    @Test
    fun theNarrowestIntegerItemsEveryElementIsIn(): Unit = runBlocking {
        assertEquals(SmallsOrBigsOrAmounts.CaseInts(listOf(1, 2)), api("[1,2]").smallsOrBigsOrAmountss.get())
        assertDecodes<SmallsOrBigsOrAmounts>("[1,3000000000]", SmallsOrBigsOrAmounts.CaseLongs(listOf(1, 3_000_000_000)))
        assertEquals(SmallsOrBigsOrAmounts.CaseDoubles(listOf(1.0, 1.5)), decode<SmallsOrBigsOrAmounts>("[1,1.5]"))
        assertNoCase<SmallsOrBigsOrAmounts>("[\"1\"]", "expected the first element to be a number")
    }

    @Test
    fun arraysOfArraysAreToldApartByTheFirstElementOfTheFirstElement(): Unit = runBlocking {
        assertEquals(TextRowsOrCountRows.CaseLongsList(listOf(listOf(1))), api("[[1]]").textRowsOrCountRowss.get())
        assertDecodes<TextRowsOrCountRows>("[[\"a\"],[]]", TextRowsOrCountRows.CaseStringsList(listOf(listOf("a"), emptyList())))
        // An empty inner array decides nothing: the first one that is not empty decides.
        assertEquals(
            TextRowsOrCountRows.CaseLongsList(listOf(emptyList(), listOf(1))),
            api("[[],[1]]").textRowsOrCountRowss.get(),
        )
        assertDecodes<TextRowsOrCountRows>("[[],[1]]", TextRowsOrCountRows.CaseLongsList(listOf(emptyList(), listOf(1))))
        assertDecodes<TextRowsOrCountRows>("[[],[\"a\"]]", TextRowsOrCountRows.CaseStringsList(listOf(emptyList(), listOf("a"))))
        assertDecodes<TextRowsOrCountRows>("[[]]", TextRowsOrCountRows.CaseStringsList(listOf(emptyList())))
        assertDecodes<TextRowsOrCountRows>("[[],[]]", TextRowsOrCountRows.CaseStringsList(listOf(emptyList(), emptyList())))
        assertCaseError<TextRowsOrCountRows>("[[1],[\"a\"]]", "a")
        assertNoCase<TextRowsOrCountRows>(
            "[[],[true]]",
            "expected the first element of the first element that is not empty to be a string or a number",
        )
        assertNoCase<TextRowsOrCountRows>("[[],\"a\"]", "expected the first element that is not empty to be an array")
    }

    @Test
    fun arraysNextToAStringAreToldApartByTheirFirstElement(): Unit = runBlocking {
        assertEquals(NameOrNamesOrPets.CaseString("a"), api("\"a\"").nameOrNamesOrPetss.get())
        assertDecodes<NameOrNamesOrPets>("[\"a\"]", NameOrNamesOrPets.CaseStrings(listOf("a")))
        assertDecodes<NameOrNamesOrPets>("[{\"name\":\"x\"}]", NameOrNamesOrPets.CasePetList(listOf(Pet("x"))))
        assertDecodes<NameOrNamesOrPets>("[]", NameOrNamesOrPets.CaseStrings(emptyList()))
        assertNoCase<NameOrNamesOrPets>("[1]", "expected the first element to be a string or an object")
        assertNoCase<NameOrNamesOrPets>("1", "expected a string or an array")
    }

    @Test
    fun anArrayWhoseFirstElementNoArrayCaseAdmitsIsTheFreeFormCase(): Unit = runBlocking {
        assertEquals(NamesOrPetsOrAnything.CaseStrings(listOf("a")), api("[\"a\"]").namesOrPetsOrAnythings.get())
        assertDecodes<NamesOrPetsOrAnything>("[{\"name\":\"x\"}]", NamesOrPetsOrAnything.CasePetList(listOf(Pet("x"))))
        assertDecodes<NamesOrPetsOrAnything>("[1]", NamesOrPetsOrAnything.CaseJsonElement(JsonArray(listOf(JsonPrimitive(1)))))
        assertDecodes<NamesOrPetsOrAnything>("{}", NamesOrPetsOrAnything.CaseJsonElement(JsonObject(emptyMap())))
        assertDecodes<NamesOrPetsOrAnything>("[]", NamesOrPetsOrAnything.CaseStrings(emptyList()))
        // The first element selects the strings, which do not admit the array: no other case does, so it is any JSON.
        assertDecodes<NamesOrPetsOrAnything>(
            "[\"a\",1]", NamesOrPetsOrAnything.CaseJsonElement(JsonArray(listOf(JsonPrimitive("a"), JsonPrimitive(1)))),
        )
        // Ktor's lenient `json()` reads `1` as a string: the strings admit it there.
        assertEquals(NamesOrPetsOrAnything.CaseStrings(listOf("a", "1")), api("[\"a\",1]").namesOrPetsOrAnythings.get())
    }

    /** One array case next to a free-form case: the array case when it admits the array, any JSON otherwise. */
    @Test
    fun oneArrayCaseNextToAFreeFormCaseIsEveryArray(): Unit = runBlocking {
        assertEquals(NamesOrAnything.CaseStrings(listOf("a")), api("[\"a\"]").namesOrAnythings.get())
        assertDecodes<NamesOrAnything>("1", NamesOrAnything.CaseJsonElement(JsonPrimitive(1)))
        assertDecodes<NamesOrAnything>("[1]", NamesOrAnything.CaseJsonElement(JsonArray(listOf(JsonPrimitive(1)))))
        assertDecodes<NamesOrAnything>(
            "[\"a\",1]", NamesOrAnything.CaseJsonElement(JsonArray(listOf(JsonPrimitive("a"), JsonPrimitive(1)))),
        )
        assertEquals(NamesOrAnything.CaseStrings(listOf("1")), api("[1]").namesOrAnythings.get())
    }

    /** Any JSON value is also a string: the strings only when they admit every element, as their serializer reads it. */
    @Test
    fun theStringItemsWhenEveryElementIsAStringElseAnyItems(): Unit = runBlocking {
        assertEquals(NamesOrValues.CaseStrings(listOf("a")), api("[\"a\"]").namesOrValuess.get())
        // Ktor's lenient `json()` reads `1` as a string: the strings admit it there, and are taken before any JSON.
        assertEquals(NamesOrValues.CaseStrings(listOf("1")), api("[1]").namesOrValuess.get())
        assertEquals(
            NamesOrValues.CaseJsonElements(JsonArray(listOf(JsonPrimitive("a"), JsonArray(emptyList())))),
            api("[\"a\",[]]").namesOrValuess.get(),
        )
        assertDecodes<NamesOrValues>("[\"a\",1]", NamesOrValues.CaseJsonElements(JsonArray(listOf(JsonPrimitive("a"), JsonPrimitive(1)))))
        assertDecodes<NamesOrValues>("[1]", NamesOrValues.CaseJsonElements(JsonArray(listOf(JsonPrimitive(1)))))
        assertDecodes<NamesOrValues>("[]", NamesOrValues.CaseStrings(emptyList()))
    }

    @Test
    fun aNullFirstElementSelectsTheNullableItems(): Unit = runBlocking {
        assertEquals(MaybeNamesOrPets.CaseStrings(listOf(null, "a")), api("[null,\"a\"]").maybeNamesOrPetss.get())
        assertDecodes<MaybeNamesOrPets>("[\"a\",null]", MaybeNamesOrPets.CaseStrings(listOf("a", null)))
        assertDecodes<MaybeNamesOrPets>("[{\"name\":\"x\"}]", MaybeNamesOrPets.CasePetList(listOf(Pet("x"))))
        assertCaseError<MaybeNamesOrPets>("[{\"name\":\"x\"},null]", "null")
        assertNoCase<MaybeNamesOrPets>("[1]", "expected the first element to be a string, null or an object")
    }

    /** `null` is an item of both: it decides nothing, the first element that is not `null` decides. */
    @Test
    fun theFirstElementThatIsNotNullDecidesTwoNullableItems(): Unit = runBlocking {
        assertEquals(MaybeNamesOrMaybeCounts.CaseLongs(listOf(null, 5)), api("[null,5]").maybeNamesOrMaybeCountss.get())
        assertDecodes<MaybeNamesOrMaybeCounts>("[null,\"a\"]", MaybeNamesOrMaybeCounts.CaseStrings(listOf(null, "a")))
        assertDecodes<MaybeNamesOrMaybeCounts>("[5,null]", MaybeNamesOrMaybeCounts.CaseLongs(listOf(5, null)))
        assertDecodes<MaybeNamesOrMaybeCounts>("[\"a\"]", MaybeNamesOrMaybeCounts.CaseStrings(listOf("a")))
        assertDecodes<MaybeNamesOrMaybeCounts>("[null,null]", MaybeNamesOrMaybeCounts.CaseStrings(listOf(null, null)))
        assertDecodes<MaybeNamesOrMaybeCounts>("[]", MaybeNamesOrMaybeCounts.CaseStrings(emptyList()))
        assertCaseError<MaybeNamesOrMaybeCounts>("[null,5,\"a\"]", "a")
        assertNoCase<MaybeNamesOrMaybeCounts>("[null,true]", "expected the first element that is not null to be a string or a number")
    }

    /** Items of one shape under two names read every element alike: the first declared, and no case is tried. */
    @Test
    fun itemsOfTheSameShapeAreTheFirstDeclared(): Unit = runBlocking {
        assertEquals(PetsOrAnimals.CasePetList(listOf(Pet("x"))), api("[{\"name\":\"x\"}]").petsOrAnimalss.get())
        assertEquals(PetsOrAnimals.CasePetList(emptyList()), decode<PetsOrAnimals>("[]"))
        // A malformed element is the selected case's own error, not a list of attempts.
        assertCaseError<PetsOrAnimals>("[{\"name\":\"x\"},{\"name\":5}]", "name")
    }

    /**
     * optimade: an array of pets or of any object. The pets when they admit every element; an array with an element
     * that is no pet is an array of any object, which is taken when no other case admits the value.
     */
    @Test
    fun aDeclaredObjectNextToAnyObjectIsDecidedByItsKeyOnEveryElement(): Unit = runBlocking {
        assertEquals(PetsOrObjects.CasePetList(listOf(Pet("x"))), api("[{\"name\":\"x\"}]").petsOrObjectss.get())
        assertTrue(decode<PetsOrObjects>("[{\"name\":\"x\"},{\"name\":5}]") is PetsOrObjects.CaseJsonElements)
        assertEquals(
            PetsOrObjects.CasePetList(listOf(Pet("x"), Pet("5"))),
            api("[{\"name\":\"x\"},{\"name\":5}]").petsOrObjectss.get(),
        )
        assertTrue(decode<PetsOrObjects>("[{\"name\":\"x\"},{\"other\":1}]") is PetsOrObjects.CaseJsonElements)
        assertEquals(PetsOrObjects.CasePetList(emptyList()), decode<PetsOrObjects>("[]"))
    }

    /** Any element with the optional key selects the puppies; an array without it is the pets, which both read alike. */
    @Test
    fun anyElementWithTheOptionalKeySelectsItsItems(): Unit = runBlocking {
        assertCaseError<PetsOrPuppies>("[{\"name\":\"x\"},{\"name\":\"y\",\"tricks\":\"a\"}]", "a")
        assertEquals(
            PetsOrPuppies.CasePuppyList(listOf(Puppy("x"), Puppy("y", 1))),
            api("[{\"name\":\"x\"},{\"name\":\"y\",\"tricks\":1}]").petsOrPuppiess.get(),
        )
        assertDecodes<PetsOrPuppies>("[{\"name\":\"y\",\"tricks\":1}]", PetsOrPuppies.CasePuppyList(listOf(Puppy("y", 1))))
        assertDecodes<PetsOrPuppies>("[{\"name\":\"x\"}]", PetsOrPuppies.CasePetList(listOf(Pet("x"))))
    }

    /** A number enum: `1` and `1.0` are the same member, as its serializer reads them; it writes `1.0`. */
    @Test
    fun theNumberEnumItemsWhenEveryElementIsAMember(): Unit = runBlocking {
        assertEquals(SharesOrAmounts.CaseShareList(listOf(Share.`05`, Share.`1`)), api("[0.5,1]").sharesOrAmountss.get())
        assertDecodes<SharesOrAmounts>("[0.5,1.0]", SharesOrAmounts.CaseShareList(listOf(Share.`05`, Share.`1`)))
        assertEquals(SharesOrAmounts.CaseShareList(listOf(Share.`1`)), decode<SharesOrAmounts>("[1]"))
        assertEquals(SharesOrAmounts.CaseShareList(listOf(Share.`05`)), decode<SharesOrAmounts>("[0.50]"))
        assertDecodes<SharesOrAmounts>("[0.5,2.0]", SharesOrAmounts.CaseDoubles(listOf(0.5, 2.0)))
        assertCaseError<SharesOrAmounts>("[0.5,\"a\"]", "a")
        assertNoCase<SharesOrAmounts>("[\"0.5\"]", "expected the first element to be a number")
    }

    /** A `float` enum: compared as a `Float`, as its serializer reads it. */
    @Test
    fun theFloatEnumItemsWhenEveryElementIsAMember(): Unit = runBlocking {
        assertEquals(PortionsOrAmounts.CasePortionList(listOf(Portion.`025`, Portion.`1`)), api("[0.25,1]").portionsOrAmountss.get())
        assertDecodes<PortionsOrAmounts>("[0.25,1.0]", PortionsOrAmounts.CasePortionList(listOf(Portion.`025`, Portion.`1`)))
        assertEquals(PortionsOrAmounts.CasePortionList(listOf(Portion.`1`)), decode<PortionsOrAmounts>("[1]"))
        assertDecodes<PortionsOrAmounts>("[0.25,0.5]", PortionsOrAmounts.CaseDoubles(listOf(0.25, 0.5)))
        assertCaseError<PortionsOrAmounts>("[0.25,true]", "true")
        assertNoCase<PortionsOrAmounts>("[null]", "expected the first element to be a number")
    }

    @Test
    fun theBooleanEnumItemsWhenEveryElementIsAMember(): Unit = runBlocking {
        assertEquals(FlagsOrBits.CaseFlagList(listOf(Flag.True, Flag.True)), api("[true,true]").flagsOrBitss.get())
        assertDecodes<FlagsOrBits>("[true,false]", FlagsOrBits.CaseBooleans(listOf(true, false)))
        assertDecodes<FlagsOrBits>("[false]", FlagsOrBits.CaseBooleans(listOf(false)))
        assertDecodes<FlagsOrBits>("[]", FlagsOrBits.CaseFlagList(emptyList()))
        assertCaseError<FlagsOrBits>("[true,1]", "1")
        assertNoCase<FlagsOrBits>("[1]", "expected the first element to be a boolean")
    }

    /**
     * A quoted later element is not a member, so the plain array is selected; its serializer is kotlinx's, which reads
     * a quoted boolean or number as a `List<Boolean>` or `List<Double>` property does.
     */
    @Test
    fun aQuotedLaterElementIsReadAsThePlainArrayReadsIt(): Unit = runBlocking {
        assertEquals(FlagsOrBits.CaseBooleans(listOf(true, true)), decode<FlagsOrBits>("[true,\"true\"]"))
        assertEquals(SharesOrAmounts.CaseDoubles(listOf(0.5, 1.0)), decode<SharesOrAmounts>("[0.5,\"1\"]"))
        assertEquals(listOf(true, true), Json.decodeFromString<List<Boolean>>("[true,\"true\"]"))
    }

    /** An inner array of only `null` decides nothing either. */
    @Test
    fun theFirstInnerArrayWithAnElementThatIsNotNullDecides(): Unit = runBlocking {
        assertEquals(
            MaybeTextRowsOrMaybeCountRows.CaseLongsList(listOf(listOf(null), listOf(1))),
            api("[[null],[1]]").maybeTextRowsOrMaybeCountRowss.get(),
        )
        assertDecodes<MaybeTextRowsOrMaybeCountRows>(
            "[[null,null],[\"a\"]]",
            MaybeTextRowsOrMaybeCountRows.CaseStringsList(listOf(listOf(null, null), listOf("a"))),
        )
        assertDecodes<MaybeTextRowsOrMaybeCountRows>("[[null,1]]", MaybeTextRowsOrMaybeCountRows.CaseLongsList(listOf(listOf(null, 1))))
        assertDecodes<MaybeTextRowsOrMaybeCountRows>("[[null],[]]", MaybeTextRowsOrMaybeCountRows.CaseStringsList(listOf(listOf(null), emptyList())))
        assertDecodes<MaybeTextRowsOrMaybeCountRows>("[[null]]", MaybeTextRowsOrMaybeCountRows.CaseStringsList(listOf(listOf(null))))
        assertDecodes<MaybeTextRowsOrMaybeCountRows>("[]", MaybeTextRowsOrMaybeCountRows.CaseStringsList(emptyList()))
        assertCaseError<MaybeTextRowsOrMaybeCountRows>("[[null,1],[\"a\"]]", "a")
        assertNoCase<MaybeTextRowsOrMaybeCountRows>(
            "[[null],true]",
            "expected the first element that is not empty or only null to be an array",
        )
        assertNoCase<MaybeTextRowsOrMaybeCountRows>(
            "[[null],[true]]",
            "expected the first element that is not null of the first element that is not empty or only null " +
                "to be a string or a number",
        )
    }

    /** An array of only `null` is the first nullable items; an empty one the first case, the objects. */
    @Test
    fun anArrayOfOnlyNullIsTheFirstNullableItems(): Unit = runBlocking {
        assertEquals(PetsOrMaybeNamesOrMaybeCounts.CaseLongs(listOf(null, 5)), api("[null,5]").petsOrMaybeNamesOrMaybeCountss.get())
        assertDecodes<PetsOrMaybeNamesOrMaybeCounts>("[]", PetsOrMaybeNamesOrMaybeCounts.CasePetList(emptyList()))
        assertDecodes<PetsOrMaybeNamesOrMaybeCounts>("[null]", PetsOrMaybeNamesOrMaybeCounts.CaseStrings(listOf(null)))
        assertDecodes<PetsOrMaybeNamesOrMaybeCounts>("[null,\"a\"]", PetsOrMaybeNamesOrMaybeCounts.CaseStrings(listOf(null, "a")))
        assertDecodes<PetsOrMaybeNamesOrMaybeCounts>("[{\"name\":\"x\"}]", PetsOrMaybeNamesOrMaybeCounts.CasePetList(listOf(Pet("x"))))
        assertCaseError<PetsOrMaybeNamesOrMaybeCounts>("[null,{\"name\":\"x\"}]", "null")
        assertNoCase<PetsOrMaybeNamesOrMaybeCounts>(
            "[null,true]",
            "expected the first element that is not null to be a string, a number or an object",
        )
    }

    /** Two optional keys of two cases: each selects its case when any element has it. */
    @Test
    fun anyElementWithOneOfTwoOptionalKeysSelectsItsItems(): Unit = runBlocking {
        assertEquals(
            PetsOrPuppiesOrKittens.CaseKittenList(listOf(Kitten("x"), Kitten("y", 2))),
            api("[{\"name\":\"x\"},{\"name\":\"y\",\"naps\":2}]").petsOrPuppiesOrKittenss.get(),
        )
        assertDecodes<PetsOrPuppiesOrKittens>(
            "[{\"name\":\"y\",\"tricks\":1},{\"name\":\"x\"}]",
            PetsOrPuppiesOrKittens.CasePuppyList(listOf(Puppy("y", 1), Puppy("x"))),
        )
        // The first key in the order of the decision wins; the other is the puppies' own error.
        assertCaseError<PetsOrPuppiesOrKittens>("[{\"name\":\"z\",\"naps\":2},{\"name\":\"y\",\"tricks\":1}]", "naps")
        // Without either key the same shape: still tried, the pets first.
        assertEquals(PetsOrPuppiesOrKittens.CasePetList(listOf(Pet("x"))), decode<PetsOrPuppiesOrKittens>("[{\"name\":\"x\"}]"))
    }

    /**
     * A union with an array of itself (`issues/recursive-union-descriptor-crash.md`): its serializer initializes, and
     * nested values decode and encode. `Forest`'s first element selects the strings or the nested forests.
     */
    @Test
    fun aUnionWithAnArrayOfItselfDecodesNestedValues(): Unit = runBlocking {
        assertEquals(Tree.CaseString("a"), decode<Tree>("\"a\""))
        assertDecodes<Tree>(
            "[\"a\",[\"b\",[]]]",
            Tree.CaseTreeList(listOf(Tree.CaseString("a"), Tree.CaseTreeList(listOf(Tree.CaseString("b"), Tree.CaseTreeList(emptyList()))))),
        )
        assertEquals(Tree.CaseTreeList(listOf(Tree.CaseString("x"))), api("[\"x\"]").trees.get())
        assertEquals(listOf("CaseString", "CaseTreeList"), Tree.serializer().descriptor.let { d -> (0 until d.elementsCount).map(d::getElementName) })

        assertDecodes<Forest>("[]", Forest.CaseStrings(emptyList()))
        assertDecodes<Forest>(
            "[[\"a\"],[[]]]",
            Forest.CaseForestList(listOf(Forest.CaseStrings(listOf("a")), Forest.CaseForestList(listOf(Forest.CaseStrings(emptyList()))))),
        )
        assertEquals(Forest.CaseForestList(listOf(Forest.CaseStrings(listOf("x")))), api("[[\"x\"]]").forests.get())
        assertEquals(listOf("CaseStrings", "CaseForestList"), Forest.serializer().descriptor.let { d -> (0 until d.elementsCount).map(d::getElementName) })
    }

    /** A `ByteArray` is an array of numbers in JSON: the first element is a number, or an array of them. */
    @Test
    fun bytesAndArraysOfBytesAreToldApartByTheFirstElement(): Unit = runBlocking {
        val bytes = api("[1,2]").bytesOrChunkss.get()
        assertTrue(bytes is BytesOrChunks.CaseBinary && bytes.value.contentEquals(byteArrayOf(1, 2)), "$bytes")
        val chunks = decode<BytesOrChunks>("[[1,2],[3]]")
        assertTrue(chunks is BytesOrChunks.CaseBinaries, "$chunks")
        assertEquals(listOf(listOf<Byte>(1, 2), listOf<Byte>(3)), chunks.value.map { it.toList() })
        assertTrue(decode<BytesOrChunks>("[]") is BytesOrChunks.CaseBinary)
        // No case is tried: a malformed later element is the selected case's own error.
        assertCaseError<BytesOrChunks>("[1,\"a\"]", "a")
        assertCaseError<BytesOrChunks>("[[1],2]", "2")
        assertNoCase<BytesOrChunks>("[\"a\"]", "expected the first element to be a number or an array")
        assertNoCase<BytesOrChunks>("5", "expected an array")
    }

    /**
     * `Pet[]` next to `(Pet | String)[]`: the first element, a pet, is read by both item types, but the arrays are
     * not alike: a later string is the second case only. An independent review found this selected `Pet[]` and failed.
     */
    @Test
    fun itemsThatAreAUnionAreNotAlikeForTheWholeArray(): Unit = runBlocking {
        val mixed = decode<PetsOrPetsAndNames>("[{\"name\":\"x\"},\"y\"]")
        assertTrue(mixed is PetsOrPetsAndNames.CasePetOrStringList, "$mixed")
        assertEquals(PetsOrPetsAndNames.CasePetList(listOf(Pet("x"))), decode<PetsOrPetsAndNames>("[{\"name\":\"x\"}]"))
    }
}
