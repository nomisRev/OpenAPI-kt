package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.json.pointer.through.reference.Api
import io.github.nomisrev.render.test.client.json.pointer.through.reference.Branding
import io.github.nomisrev.render.test.client.json.pointer.through.reference.Monster
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runtime check for the `client/json-pointer-through-reference` golden (`JsonPointerThroughReferenceSpec`): a value
 * that a pointer with a `$ref` on its way leads to is read as the type the document defines at the end of the walk.
 */
class JsonPointerThroughReferenceRuntimeTest {
    private fun api(response: String) =
        Api(HttpClient(MockEngine { respond(response, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }) {
            install(ContentNegotiation) { json() }
        })

    private val full = Branding.Logo.Full(Branding.Logo.Full.Image("a.png"))

    @Test
    fun aPropertyThatPointsThroughTheBodyOfAResponseIsTheClassOfItsTarget(): Unit = runBlocking {
        val branding = api("""{"logo":{"full":{"image":{"src":"a.png"}},"square":{"image":{"src":"a.png"}}}}""").brandings.get()
        assertEquals(Branding(Branding.Logo(full = full, square = full)), branding)
    }

    @Test
    fun aResponseThatPointsThroughAPropertyIsTheClassOfItsTarget(): Unit = runBlocking {
        val logo: Branding.Logo = api("""{"full":{"image":{"src":"a.png"}}}""").logos.get()
        assertEquals(Branding.Logo(full = full), logo)
        // The target of the pointer is itself reached by a pointer with a reference on its way.
        val far: Branding.Logo = api("""{"full":{"image":{"src":"a.png"}}}""").far.get()
        assertEquals(logo, far)
    }

    @Test
    fun aPointerThroughAResponseBodyIntoAMemberOfAnAllOfIsTheClassOfTheMergedSchema(): Unit = runBlocking {
        val monster = api(
            """{"name":"Orc","actions":[{"damage":[{"dice":"1d6"}]}],"special":[{"damage":[{"dice":"2d4"}]}]}"""
        ).monsters.get()
        assertEquals(
            Monster(
                name = "Orc",
                actions = listOf(Monster.Actions(listOf(Monster.Actions.Damage("1d6")))),
                special = listOf(Monster.Special(listOf(Monster.Actions.Damage("2d4")))),
            ),
            monster,
        )
    }
}
