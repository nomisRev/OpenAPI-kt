package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.decision.free.form.All
import io.github.nomisrev.render.test.client.union.decision.free.form.Api
import io.github.nomisrev.render.test.client.union.decision.free.form.Bio
import io.github.nomisrev.render.test.client.union.decision.free.form.Circle
import io.github.nomisrev.render.test.client.union.decision.free.form.Figure
import io.github.nomisrev.render.test.client.union.decision.free.form.Holder
import io.github.nomisrev.render.test.client.union.decision.free.form.Names
import io.github.nomisrev.render.test.client.union.decision.free.form.Owner
import io.github.nomisrev.render.test.client.union.decision.free.form.Parcel
import io.github.nomisrev.render.test.client.union.decision.free.form.Profile
import io.github.nomisrev.render.test.client.union.decision.free.form.Shape
import io.github.nomisrev.render.test.client.union.decision.free.form.Square
import io.github.nomisrev.render.test.client.union.decision.free.form.Triangle
import io.github.nomisrev.render.test.client.union.decision.free.form.UnionSerializationException
import io.github.nomisrev.render.test.client.union.decision.free.form.User
import io.github.nomisrev.render.test.client.union.decision.free.form.admitsAll
import io.github.nomisrev.render.test.client.union.decision.free.form.admitsNames
import io.github.nomisrev.render.test.client.union.decision.free.form.admitsOwner
import io.github.nomisrev.render.test.client.union.decision.free.form.admitsParcel
import io.github.nomisrev.render.test.client.union.decision.free.form.admitsProfile
import io.github.nomisrev.render.test.client.union.decision.free.form.admitsShape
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
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/union-decision-free-form` golden (slice 3 of
 * `issues/design-union-admits-predicates.md`), with the default `Json`, one that ignores unknown keys, and Ktor's
 * lenient `json()`: a free-form case is taken exactly when no other case admits the value, and the presence of a key
 * selects the case that is asked first, without being proof of it. And the check of each of these unions accepts
 * exactly what its serializer reads.
 */
class UnionDecisionFreeFormRuntimeTest {
    private val ignoring = Json { ignoreUnknownKeys = true }

    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun any(json: String): JsonObject = Json.parseToJsonElement(json).jsonObject

    private fun elements(json: String): JsonArray = Json.parseToJsonElement(json).jsonArray

    /** [json] decodes as [expected] with [format], and [expected] encodes back to [json]. */
    private inline fun <reified T> assertDecodes(json: String, expected: T, format: Json = Json) {
        val serializer: KSerializer<T> = serializer()
        assertEquals(expected, format.decodeFromString(serializer, json))
        assertEquals(Json.parseToJsonElement(json), Json.parseToJsonElement(Json.encodeToString(serializer, expected)))
    }

    /** R3: an object that is no `User` is any object. It was `User`'s error, for the presence of `id`. */
    @Test
    fun anObjectTheTypedCaseDoesNotAdmitIsTheFreeFormCase(): Unit = runBlocking {
        assertEquals(Owner.CaseJsonObject(any("""{"id":"x"}""")), api("""{"id":"x"}""").owners.get())
        assertDecodes<Owner>("""{"id":"x"}""", Owner.CaseJsonObject(any("""{"id":"x"}""")))
        assertDecodes<Owner>("""{"id":1,"name":"n"}""", Owner.CaseUser(User(1, "n")))
        assertDecodes<Owner>("""{"name":"n"}""", Owner.CaseJsonObject(any("""{"name":"n"}""")))
        // A quoted number is a number to the serializer of `User`, so `User` admits it.
        assertEquals(Owner.CaseUser(User(1)), Json.decodeFromString(Owner.serializer(), """{"id":"1"}"""))
        // A key `User` does not declare: any object, unless the `Json` ignores such keys.
        assertDecodes<Owner>("""{"id":1,"extra":true}""", Owner.CaseJsonObject(any("""{"id":1,"extra":true}""")))
        assertEquals(Owner.CaseUser(User(1)), ignoring.decodeFromString(Owner.serializer(), """{"id":1,"extra":true}"""))
    }

    /** R3: `{}` is the case whose properties are all optional, which admits it. It was any object, for no key of it. */
    @Test
    fun anObjectTheTypedCaseAdmitsIsNotTheFreeFormCase(): Unit = runBlocking {
        assertEquals(Profile.CaseBio(Bio()), api("{}").profiles.get())
        assertDecodes<Profile>("{}", Profile.CaseBio(Bio()))
        assertDecodes<Profile>("""{"about":"a","age":3}""", Profile.CaseBio(Bio("a", 3)))
        assertDecodes<Profile>("""{"other":1}""", Profile.CaseJsonObject(any("""{"other":1}""")))
        assertDecodes<Profile>("""{"about":5}""", Profile.CaseJsonObject(any("""{"about":5}""")))
        // A lenient string reads `5`, so `Bio` admits it with Ktor's `json()`.
        assertEquals(Profile.CaseBio(Bio("5")), api("""{"about":5}""").profiles.get())
        // With a `Json` that ignores unknown keys `Bio` admits every object whose declared properties it reads.
        assertEquals(Profile.CaseBio(Bio()), ignoring.decodeFromString(Profile.serializer(), """{"other":1}"""))
        assertEquals(
            Profile.CaseJsonObject(any("""{"age":"x"}""")),
            ignoring.decodeFromString(Profile.serializer(), """{"age":"x"}"""),
        )
    }

    /** An array of any JSON is a free-form case too: the strings when they admit the array, as their serializer reads it. */
    @Test
    fun anArrayOfAnythingIsTakenWhenTheTypedArrayDoesNotAdmitIt(): Unit = runBlocking {
        assertDecodes<Names>("""["a","b"]""", Names.CaseStrings(listOf("a", "b")))
        assertDecodes<Names>("[]", Names.CaseStrings(emptyList()))
        assertDecodes<Names>("""["a",1]""", Names.CaseJsonElements(elements("""["a",1]""")))
        assertDecodes<Names>("""[{"a":1}]""", Names.CaseJsonElements(elements("""[{"a":1}]""")))
        // A lenient string reads `1`: the strings admit it with Ktor's `json()`.
        assertEquals(Names.CaseStrings(listOf("a", "1")), api("""["a",1]""").namess.get())
        assertEquals(Names.CaseJsonElements(elements("""["a",[]]""")), api("""["a",[]]""").namess.get())
    }

    /** A tag selects its case, which is no proof of it next to any object. */
    @Test
    fun aTaggedObjectItsCaseDoesNotAdmitIsTheFreeFormCase(): Unit = runBlocking {
        assertDecodes<Parcel>("""{"type":"crate","label":"l"}""", Parcel.Crate(Parcel.Crate.Type.Crate, "l"))
        assertDecodes<Parcel>("""{"type":"crate","label":5}""", Parcel.CaseJsonObject(any("""{"type":"crate","label":5}""")))
        assertDecodes<Parcel>("""{"type":"other"}""", Parcel.CaseJsonObject(any("""{"type":"other"}""")))
        assertDecodes<Parcel>("{}", Parcel.CaseJsonObject(any("{}")))
        assertEquals(Parcel.Crate(Parcel.Crate.Type.Crate, "5"), api("""{"type":"crate","label":5}""").parcels.get())
    }

    /** R6: the key of a case selects it, and it is asked first. An object another case admits is that case. */
    @Test
    fun theKeyOfACaseIsNoProofOfIt(): Unit = runBlocking {
        assertEquals(Shape.CaseSquare(Square(2.0)), api("""{"side":2.0}""").shapes.get())
        assertDecodes<Shape>("""{"radius":1.5,"label":"l"}""", Shape.CaseCircle(Circle(1.5, "l")))
        assertDecodes<Shape>("""{"base":3.0}""", Shape.CaseTriangle(Triangle(3.0)))
        val both = """{"radius":"x","side":1.0}"""
        assertEquals(Shape.CaseSquare(Square(1.0)), ignoring.decodeFromString(Shape.serializer(), both))
        assertEquals(Shape.CaseCircle(Circle(1.0)), ignoring.decodeFromString(Shape.serializer(), """{"radius":1.0,"side":"x"}"""))
        // Both admit it: the case of the first key, as before.
        assertEquals(Shape.CaseCircle(Circle(1.0)), ignoring.decodeFromString(Shape.serializer(), """{"side":2.0,"radius":1.0}"""))
        // No case admits it (the default `Json` refuses the key of the other case): the selected case's own error.
        val error = assertFailsWith<SerializationException> { Json.decodeFromString(Shape.serializer(), both) }
        assertFalse(error is UnionSerializationException, error.toString())
        assertTrue("Shape was read as its case CaseCircle" in error.suppressedExceptions.single().message.orEmpty(), error.stackTraceToString())
        val none = assertFailsWith<UnionSerializationException> { Json.decodeFromString(Shape.serializer(), "{}") }
        assertTrue(none.message.orEmpty().endsWith("expected one of the keys [radius, side, base]"), none.message)
    }

    /** R3 and R6 together: next to any JSON, an object neither keyed case admits is any JSON. */
    @Test
    fun theKeyOfACaseNextToAnyJson(): Unit = runBlocking {
        val both = """{"radius":"x","side":1.0}"""
        assertEquals(Figure.CaseJsonElement(any(both)), api(both).figures.get())
        assertDecodes<Figure>(both, Figure.CaseJsonElement(any(both)))
        assertEquals(Figure.CaseSquare(Square(1.0)), ignoring.decodeFromString(Figure.serializer(), both))
        assertDecodes<Figure>("""{"radius":1.5}""", Figure.CaseCircle(Circle(1.5)))
        assertDecodes<Figure>("\"text\"", Figure.CaseJsonElement(JsonPrimitive("text")))
        assertDecodes<Figure>("""{"other":1}""", Figure.CaseJsonElement(any("""{"other":1}""")))
    }

    /** The check of each of these unions accepts exactly what its serializer reads, under every configuration. */
    @Test
    fun theCheckOfAUnionAgreesWithItsSerializer() {
        assertAgree("Owner", Owner.serializer(), """{"id":1,"name":"n"}""", """{"other":1}""", check = ::admitsOwner)
        assertAgree("Profile", Profile.serializer(), """{"about":"a","age":3}""", "{}", check = ::admitsProfile)
        assertAgree("Names", Names.serializer(), """["a","b"]""", """["a",1]""", check = ::admitsNames)
        assertAgree("Parcel", Parcel.serializer(), """{"type":"crate","label":"l"}""", """{"type":"other"}""", check = ::admitsParcel)
        assertAgree(
            "Shape", Shape.serializer(), """{"radius":1.5,"label":"l"}""", """{"side":2.0}""", """{"radius":1.0,"side":2.0}""",
            check = ::admitsShape,
        )
        assertAgree(
            "All", All.serializer(),
            """{"owner":{"id":1},"profile":{"about":"a"},"names":["a"],"parcel":{"type":"crate"},"shape":{"side":2.0},
               "figure":{"radius":1.0,"side":2.0}}""",
            check = ::admitsAll,
        )
        assertEquals(Holder.CaseAll(All()), Json.decodeFromString(Holder.serializer(), "{}"))
    }
}
