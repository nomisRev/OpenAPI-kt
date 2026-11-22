package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.Api
import io.github.nomisrev.render.test.client.union.decision.Assigned
import io.github.nomisrev.render.test.client.union.decision.Bank
import io.github.nomisrev.render.test.client.union.decision.Bio
import io.github.nomisrev.render.test.client.union.decision.Both
import io.github.nomisrev.render.test.client.union.decision.Card
import io.github.nomisrev.render.test.client.union.decision.Cat
import io.github.nomisrev.render.test.client.union.decision.Circle
import io.github.nomisrev.render.test.client.union.decision.Coord
import io.github.nomisrev.render.test.client.union.decision.Dog
import io.github.nomisrev.render.test.client.union.decision.Event
import io.github.nomisrev.render.test.client.union.decision.Fit
import io.github.nomisrev.render.test.client.union.decision.Full
import io.github.nomisrev.render.test.client.union.decision.Half
import io.github.nomisrev.render.test.client.union.decision.Icon
import io.github.nomisrev.render.test.client.union.decision.Labeled
import io.github.nomisrev.render.test.client.union.decision.Left
import io.github.nomisrev.render.test.client.union.decision.Maybe
import io.github.nomisrev.render.test.client.union.decision.Mixed
import io.github.nomisrev.render.test.client.union.decision.One
import io.github.nomisrev.render.test.client.union.decision.Owner
import io.github.nomisrev.render.test.client.union.decision.Payment
import io.github.nomisrev.render.test.client.union.decision.Pet
import io.github.nomisrev.render.test.client.union.decision.Profile
import io.github.nomisrev.render.test.client.union.decision.Shape
import io.github.nomisrev.render.test.client.union.decision.Square
import io.github.nomisrev.render.test.client.union.decision.Twin
import io.github.nomisrev.render.test.client.union.decision.UnionSerializationException
import io.github.nomisrev.render.test.client.union.decision.Unlabeled
import io.github.nomisrev.render.test.client.union.decision.User
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.JsonConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/union-decision` golden, with the default `Json` and Ktor's `json()`: each union's
 * deserializer selects its case from the JSON value and decodes it once. Every case decodes and round trips; a
 * malformed value for the selected case fails with that case's own error; a value no case admits fails with a
 * [UnionSerializationException] that says what was expected.
 */
class UnionDecisionDeserializerRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private inline fun <reified T> decode(json: String): T = Json.decodeFromString(serializer<T>(), json)

    private inline fun <reified T> assertRoundTrips(value: T) {
        val serializer: KSerializer<T> = serializer()
        assertEquals(value, Json.decodeFromString(serializer, Json.encodeToString(serializer, value)))
    }

    /** No case admits [json]: the error says so, with the value and what was [expected]. */
    private inline fun <reified T> assertNoCase(json: String, expected: String) {
        val error = assertFailsWith<UnionSerializationException> { decode<T>(json) }
        val message = error.message.orEmpty()
        assertTrue(expected in message, "Expected '$expected' in: $message")
        assertTrue(Json.parseToJsonElement(json).toString() in message, "Expected the payload in: $message")
    }

    /** [json] is malformed for the case it selects: that case's own error, mentioning [field], not a union error. */
    private inline fun <reified T> assertCaseError(json: String, field: String) {
        val error = assertFailsWith<SerializationException> { decode<T>(json) }
        assertFalse(error is UnionSerializationException, "Expected the case's own error, but was: ${error.message}")
        assertTrue(field in error.message.orEmpty(), "Expected '$field' in: ${error.message}")
    }

    @Test
    fun aRequiredKeySelectsItsCase(): Unit = runBlocking {
        assertEquals(Shape.CaseCircle(Circle(radius = 1.0)), api("""{"radius":1}""").shapes.get())
        assertEquals(Shape.CaseSquare(Square(side = 2.0, color = "red")), decode<Shape>("""{"side":2,"color":"red"}"""))
        assertCaseError<Shape>("""{"radius":"x"}""", "radius")
        assertCaseError<Shape>("""{"side":2,"extra":true}""", "extra")
        assertNoCase<Shape>("""{"color":"red"}""", "expected one of the keys [radius, side]")
        assertNoCase<Shape>("42", "expected an object")
        assertFailsWith<JsonConvertException> { api("""{"color":"red"}""").shapes.get() }
        assertRoundTrips<Shape>(Shape.CaseCircle(Circle(radius = 1.5, color = "c")))
        assertRoundTrips<Shape>(Shape.CaseSquare(Square(side = 2.0)))
    }

    @Test
    fun anOptionalKeyOnlyOneCaseDeclaresSelectsItAndAnObjectWithNeitherIsTheFirstCase(): Unit = runBlocking {
        assertEquals(Pet.CaseCat(Cat(meow = "m")), api("""{"meow":"m"}""").pets.get())
        assertEquals(Pet.CaseDog(Dog(bark = "b", name = "n")), decode<Pet>("""{"bark":"b","name":"n"}"""))
        assertEquals(Pet.CaseCat(Cat(name = "n")), decode<Pet>("""{"name":"n"}"""))
        assertEquals(Pet.CaseCat(Cat()), decode<Pet>("{}"))
        assertCaseError<Pet>("""{"bark":["b"]}""", "bark")
        // `meow` selects `Cat`, which (under the default `Json`) rejects the unknown key; `Dog` is not tried.
        assertCaseError<Pet>("""{"meow":"m","bark":"b"}""", "bark")
        assertNoCase<Pet>("\"cat\"", "expected an object")
        assertRoundTrips<Pet>(Pet.CaseCat(Cat(meow = "m", name = "n")))
        assertRoundTrips<Pet>(Pet.CaseDog(Dog(bark = "b")))
    }

    @Test
    fun aKeyAGroupOfCasesRequiresSelectsTheGroupWhichAKeyOfEachDecides(): Unit = runBlocking {
        assertEquals(
            Event.CaseLabeled(Labeled(event = "e", label = "l", color = "c")),
            api("""{"event":"e","label":"l","color":"c"}""").events.get(),
        )
        assertEquals(Event.CaseUnlabeled(Unlabeled(event = "e", label = "l", by = "b")), decode<Event>("""{"event":"e","label":"l","by":"b"}"""))
        assertEquals(Event.CaseAssigned(Assigned(event = "e", assignee = "a")), decode<Event>("""{"event":"e","assignee":"a"}"""))
        assertCaseError<Event>("""{"label":"l","color":"c"}""", "event")
        assertCaseError<Event>("""{"event":"e","assignee":1}""", "assignee")
        assertNoCase<Event>("""{"event":"e"}""", "expected one of the keys [label, assignee]")
        assertNoCase<Event>("""{"event":"e","label":"l"}""", "expected one of the keys [color, by]")
        assertNoCase<Event>("[]", "expected an object")
        assertRoundTrips<Event>(Event.CaseLabeled(Labeled(event = "e", label = "l", color = "c")))
        assertRoundTrips<Event>(Event.CaseUnlabeled(Unlabeled(event = "e", label = "l", by = "b")))
        assertRoundTrips<Event>(Event.CaseAssigned(Assigned(event = "e", assignee = "a")))
    }

    @Test
    fun aKeyOnlySomeCasesRequireSelectsTheFirstWhenPresentAndTheOthersWhenAbsent(): Unit = runBlocking {
        assertEquals(Coord.CaseFull(Full(x = "1", y = "2")), api("""{"x":"1","y":"2"}""").coords.get())
        assertEquals(Coord.CaseHalf(Half(y = "2")), decode<Coord>("""{"y":"2"}"""))
        // Without `x` only `Half` admits the object: its own error.
        assertCaseError<Coord>("""{"y":[2]}""", "y")
        // With `x` both admit it: the first declared one, whose error is its own.
        assertCaseError<Coord>("""{"x":"1"}""", "y")
        assertNoCase<Coord>("true", "expected an object")
        assertRoundTrips<Coord>(Coord.CaseFull(Full(x = "1", y = "2")))
        assertRoundTrips<Coord>(Coord.CaseHalf(Half(y = "2")))
    }

    @Test
    fun aTagEveryCaseRequiresSelectsItsCase(): Unit = runBlocking {
        val card = Payment.CaseCard(Card(method = Card.Method.Card, channel = Card.Channel.Web, number = "4111"))
        assertEquals(card, api("""{"method":"card","channel":"web","number":"4111"}""").payments.get())
        assertEquals(
            Payment.CaseBank(Bank(method = Bank.Method.Bank, channel = Bank.Channel.Branch, iban = "NL00")),
            decode<Payment>("""{"method":"bank","channel":"branch","iban":"NL00"}"""),
        )
        assertCaseError<Payment>("""{"method":"card","channel":"web"}""", "number")
        assertCaseError<Payment>("""{"method":"bank","channel":"web","iban":"NL00"}""", "web")
        assertNoCase<Payment>("""{"method":"cash","channel":"web","number":"4111"}""", "expected 'method' to be one of [card, bank]")
        assertNoCase<Payment>("""{"method":1}""", "expected 'method' to be one of [card, bank]")
        assertNoCase<Payment>("{}", "expected 'method' to be one of [card, bank]")
        assertNoCase<Payment>("\"card\"", "expected an object")
        assertRoundTrips<Payment>(card)
        assertRoundTrips<Payment>(Payment.CaseBank(Bank(method = Bank.Method.Bank, channel = Bank.Channel.Branch, iban = "NL00")))
    }

    @Test
    fun aKeyOneCaseRequiresAndTheOtherDoesNotDeclareSelectsIt(): Unit = runBlocking {
        assertEquals(Fit.CaseBoth(Both(a = 1, b = 2)), api("""{"a":1,"b":2}""").fits.get())
        assertEquals(Fit.CaseOne(One(a = 1)), decode<Fit>("""{"a":1}"""))
        assertCaseError<Fit>("""{"a":1,"b":"x"}""", "b")
        assertCaseError<Fit>("""{"a":"x"}""", "a")
        // Under the default `Json` `One` rejects the unknown key: its error, `Both` is not tried.
        assertCaseError<Fit>("""{"a":1,"c":3}""", "'c'")
        assertNoCase<Fit>("1", "expected an object")
        assertRoundTrips<Fit>(Fit.CaseBoth(Both(a = 1, b = 2)))
        assertRoundTrips<Fit>(Fit.CaseOne(One(a = 1)))
    }

    @Test
    fun aTypedObjectNextToAnyObjectIsSelectedByItsRequiredKey(): Unit = runBlocking {
        assertEquals(Owner.CaseUser(User(id = 1, name = "n")), api("""{"id":1,"name":"n"}""").owners.get())
        assertEquals(Owner.CaseJsonObject(JsonObject(emptyMap())), decode<Owner>("{}"))
        assertEquals(Owner.CaseJsonObject(JsonObject(mapOf("name" to JsonPrimitive("n")))), decode<Owner>("""{"name":"n"}"""))
        // `User` does not admit a wrong `id`: any object, which is taken when no other case admits the value.
        assertEquals(Owner.CaseJsonObject(JsonObject(mapOf("id" to JsonPrimitive("x")))), decode<Owner>("""{"id":"x"}"""))
        assertNoCase<Owner>("42", "expected an object")
        assertRoundTrips<Owner>(Owner.CaseUser(User(id = 1)))
        assertRoundTrips<Owner>(Owner.CaseJsonObject(JsonObject(mapOf("other" to JsonPrimitive(true)))))
    }

    @Test
    fun aTypedObjectWithoutRequiredKeysNextToAnyObjectIsSelectedByAnyKeyItDeclares(): Unit = runBlocking {
        assertEquals(Profile.CaseBio(Bio(nick = "n")), api("""{"nick":"n"}""").profiles.get())
        assertEquals(Profile.CaseBio(Bio(about = "a")), decode<Profile>("""{"about":"a"}"""))
        // `Bio` admits an object without any of its optional properties: any object only when `Bio` does not admit it.
        assertEquals(Profile.CaseBio(Bio()), decode<Profile>("{}"))
        assertEquals(Profile.CaseJsonObject(JsonObject(mapOf("other" to JsonPrimitive(1)))), decode<Profile>("""{"other":1}"""))
        assertTrue(decode<Profile>("""{"nick":["n"]}""") is Profile.CaseJsonObject)
        assertNoCase<Profile>("[1]", "expected an object")
        assertRoundTrips<Profile>(Profile.CaseBio(Bio(nick = "n", about = "a")))
        assertRoundTrips<Profile>(Profile.CaseJsonObject(JsonObject(mapOf("other" to JsonPrimitive(1)))))
    }

    @Test
    fun stringsAreTriedAsTodayAndObjectsAreSelectedByKey(): Unit = runBlocking {
        assertEquals(Mixed.CaseIcon(Icon.IconAppstore), api("\"icon://appstore\"").mixeds.get())
        assertEquals(Mixed.CaseString("hello"), decode<Mixed>("\"hello\""))
        assertEquals(Mixed.CaseCircle(Circle(radius = 1.0)), decode<Mixed>("""{"radius":1}"""))
        assertEquals(Mixed.CaseSquare(Square(side = 2.0)), decode<Mixed>("""{"side":2}"""))
        assertCaseError<Mixed>("""{"radius":"x"}""", "radius")
        assertNoCase<Mixed>("{}", "expected one of the keys [radius, side]")
        assertNoCase<Mixed>("42", "expected a string or an object")
        assertRoundTrips<Mixed>(Mixed.CaseIcon(Icon.IconBitcoin))
        assertRoundTrips<Mixed>(Mixed.CaseString("hello"))
        assertRoundTrips<Mixed>(Mixed.CaseCircle(Circle(radius = 1.0)))
        assertRoundTrips<Mixed>(Mixed.CaseSquare(Square(side = 2.0)))
    }

    @Test
    fun objectsOfIdenticalShapeAreTheFirstDeclared(): Unit = runBlocking {
        assertEquals(Twin.CaseLeft(Left(x = "a")), api("""{"x":"a"}""").twins.get())
        assertEquals(Twin.CaseLong(5), decode<Twin>("5"))
        assertCaseError<Twin>("5.5", "5.5")
        assertCaseError<Twin>("""{"y":1}""", "y")
        assertNoCase<Twin>("\"s\"", "expected a number or an object")
        assertRoundTrips<Twin>(Twin.CaseLeft(Left(x = "a")))
        assertRoundTrips<Twin>(Twin.CaseLong(5))
    }

    @Test
    fun aNullableUnionsNullIsNull(): Unit = runBlocking {
        assertNull(api("null").maybes.get())
        assertNull(decode<Maybe?>("null"))
        assertEquals(Maybe.CaseString("s"), api("\"s\"").maybes.get())
        assertEquals(Maybe.CaseCircle(Circle(radius = 1.0)), decode<Maybe?>("""{"radius":1}"""))
        assertCaseError<Maybe?>("""{"radius":"x"}""", "radius")
        assertNoCase<Maybe?>("true", "expected a string or an object")
        assertNoCase<Maybe>("null", "expected a string or an object")
        assertRoundTrips<Maybe?>(null)
        assertRoundTrips<Maybe?>(Maybe.CaseString("s"))
        assertRoundTrips<Maybe?>(Maybe.CaseCircle(Circle(radius = 1.0)))
    }
}
