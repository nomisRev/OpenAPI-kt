package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.property.name.collisions.Alert
import io.github.nomisrev.render.test.client.property.name.collisions.Api
import io.github.nomisrev.render.test.client.property.name.collisions.AtId
import io.github.nomisrev.render.test.client.property.name.collisions.Axis
import io.github.nomisrev.render.test.client.property.name.collisions.Caller
import io.github.nomisrev.render.test.client.property.name.collisions.CallerName
import io.github.nomisrev.render.test.client.property.name.collisions.Control
import io.github.nomisrev.render.test.client.property.name.collisions.Optional
import io.github.nomisrev.render.test.client.property.name.collisions.Prefs
import io.github.nomisrev.render.test.client.property.name.collisions.Shape
import io.github.nomisrev.render.test.client.property.name.collisions.ThreeWay
import io.github.nomisrev.render.test.client.property.name.collisions.UnderscoreId
import io.github.nomisrev.render.test.client.property.name.collisions.Version
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Runtime check for the `client/property-name-collisions` golden: a JSON object with both properties of a pair, with
 * different values, is decoded into two properties, each with its own value, and encoded as it was.
 */
class PropertyNameCollisionsRuntimeTest {
    private inline fun <reified T> roundTrip(json: String, check: (T) -> Unit) {
        val value = Json.decodeFromString<T>(json)
        check(value)
        assertEquals(json, Json.encodeToString(value))
    }

    @Test
    fun eachPropertyOfAPairHasItsOwnValue() {
        roundTrip<AtId>("""{"@id":"a","id":"b"}""") {
            assertEquals("a", it.atId)
            assertEquals("b", it.id)
        }
        roundTrip<CallerName>("""{"caller-name":"a","caller_name":"b"}""") {
            assertEquals("a", it.callerName)
            assertEquals("b", it.caller_name)
        }
        roundTrip<Version>("""{"_version":"a","version":"b"}""") {
            assertEquals("a", it._version)
            assertEquals("b", it.version)
        }
        roundTrip<Axis>("""{"x-axis":"a","xAxis":"b"}""") {
            assertEquals("a", it.xAxis2)
            assertEquals("b", it.xAxis)
        }
        roundTrip<UnderscoreId>("""{"_id":"a","id":"b"}""") {
            assertEquals("a", it._id)
            assertEquals("b", it.id)
        }
        roundTrip<Prefs>("""{"prefs/background":"a","prefs_background":"b"}""") {
            assertEquals("a", it.prefsBackground)
            assertEquals("b", it.prefs_background)
        }
    }

    @Test
    fun onePropertyOfAPairIsReadAndWrittenWithoutTheOther() {
        roundTrip<CallerName>("""{"caller_name":"b"}""") {
            assertEquals(null, it.callerName)
            assertEquals("b", it.caller_name)
        }
        roundTrip<AtId>("""{"@id":"a"}""") {
            assertEquals("a", it.atId)
            assertEquals(null, it.id)
        }
    }

    @Test
    fun threePropertiesOfOneKotlinNameHaveTheirOwnValues() {
        roundTrip<ThreeWay>("""{"@type":"a","type":"b","${'$'}type":"c","name":"d"}""") {
            assertEquals("a", it.atType)
            assertEquals("b", it.type)
            assertEquals("c", it.dollarType)
            assertEquals("d", it.name)
        }
    }

    @Test
    fun aRequiredPropertyNextToAnOptionalAndNullableOne() {
        roundTrip<Alert>("""{"@id":"a","id":"b"}""") {
            assertEquals("a", it.atId)
            assertEquals(Optional.Value("b"), it.id)
        }
        roundTrip<Alert>("""{"@id":"a","id":null}""") {
            assertEquals("a", it.atId)
            assertEquals(Optional.Null, it.id)
        }
        roundTrip<Alert>("""{"@id":"a"}""") {
            assertEquals("a", it.atId)
            assertEquals(Optional.Absent, it.id)
        }
    }

    @Test
    fun theInlineTypesOfAPairAreDifferentTypes() {
        roundTrip<Caller>(
            """{"caller-type":"business","caller_type":"mobile","caller-info":{"first":"a"},"caller_info":{"second":"b"}}"""
        ) {
            assertEquals(Caller.CallerType.Business, it.callerType)
            assertEquals(Caller.Caller_type.Mobile, it.caller_type)
            assertEquals(Caller.CallerInfo(first = "a"), it.callerInfo)
            assertEquals(Caller.Caller_info(second = "b"), it.caller_info)
        }
    }

    @Test
    fun aDiscriminatedObjectReadsAndWritesBothPropertiesOfAPair() {
        roundTrip<Shape>("""{"kind":"circle","x-axis":1,"xAxis":2,"radius":3}""") {
            assertEquals(1, it.xAxis2)
            assertEquals(2, it.xAxis)
            assertEquals(3, assertIs<Shape.Circle>(it).radius)
        }
        roundTrip<Shape>("""{"kind":"square","x-axis":1,"xAxis":2,"side-length":3,"side_length":4}""") {
            assertEquals(1, it.xAxis2)
            assertEquals(2, it.xAxis)
            val square = assertIs<Shape.Square>(it)
            assertEquals(3, square.sideLength)
            assertEquals(4, square.side_length)
        }
    }

    @Test
    fun aClassWithoutSuchPropertiesIsAsItWas() {
        roundTrip<Control>("""{"first-name":"a","last_name":"b","@id":"c"}""") {
            assertEquals("a", it.firstName)
            assertEquals("b", it.lastName)
            assertEquals("c", it.id)
        }
    }

    @Test
    fun theArgumentsOfAFlattenedBodySetTheirOwnProperties(): Unit = runBlocking {
        val bodies = mutableListOf<String>()
        val api = Api(HttpClient(MockEngine { request ->
            bodies += request.body.toByteArray().decodeToString()
            respond("", HttpStatusCode.NoContent)
        }) {
            install(ContentNegotiation) { json() }
        })

        api.calls.post(callerName = "a", caller_name = "b", to = "c")
        assertEquals("""{"caller-name":"a","caller_name":"b","to":"c"}""", bodies.single())
        bodies.clear()

        api.calls.post(caller_name = "b", to = "c")
        assertEquals("""{"caller_name":"b","to":"c"}""", bodies.single())
    }
}
