package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.property.name.without.identifier.Api
import io.github.nomisrev.render.test.client.property.name.without.identifier.DashNames
import io.github.nomisrev.render.test.client.property.name.without.identifier.NestedName
import io.github.nomisrev.render.test.client.property.name.without.identifier.OddNames
import io.github.nomisrev.render.test.client.property.name.without.identifier.TakenName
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

/**
 * Round trip for the `client/property-name-without-identifier` golden: a property whose name has no letter or digit
 * is read from, and written under, exactly the name the document gives, through the generated serializer.
 */
class PropertyNameWithoutIdentifierRoundTripTest {
    private inline fun <reified T> roundTrip(json: String, value: T) {
        assertEquals(value, Json.decodeFromString<T>(json))
        assertEquals(json, Json.encodeToString(value))
    }

    @Test
    fun aPropertyWithoutALetterOrDigitKeepsItsNameOnTheWire() {
        roundTrip("""{"":"empty","...":3,"name":"n"}""", OddNames(property0 = "empty", property1 = 3, name = "n"))
        roundTrip("""{"property0":"real","":"empty"}""", TakenName(property0 = "real", property1 = "empty"))
        roundTrip("""{"--":"dashes","_":"underscore"}""", DashNames(property0 = "dashes", property1 = "underscore"))
        roundTrip("""{"...":{"a":"x"}}""", NestedName(property0 = NestedName.Property0(a = "x")))
    }

    @Test
    fun aFlattenedBodySendsThePropertyUnderTheNameOfTheDocument(): Unit = runBlocking {
        var sent: String? = null
        val client = HttpClient(MockEngine { request ->
            sent = request.body.toByteArray().decodeToString()
            respond("", HttpStatusCode.NoContent)
        }) { install(ContentNegotiation) { json() } }
        Api(client).flat.post(field0 = "empty", name = "n")
        assertEquals("""{"":"empty","name":"n"}""", sent)
    }
}
