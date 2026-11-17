package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.discriminator.without.mapping.Directory
import io.github.nomisrev.render.test.client.discriminator.without.mapping.DirectoryObjectRead
import io.github.nomisrev.render.test.client.discriminator.without.mapping.DirectoryObjectWrite
import io.github.nomisrev.render.test.client.discriminator.without.mapping.Holder
import io.github.nomisrev.render.test.client.discriminator.without.mapping.Object
import io.github.nomisrev.render.test.client.discriminator.without.mapping.Report
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.JsonConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Runtime check for the `client/discriminator-without-mapping` golden, with the default `Json`: a base without a
 * mapping selects a case by a confirmed tag (which the case writes and checks, `Application` by `App`, `ADGroup` by
 * its `x-ms-discriminator-value` `Group`), then by the schema name of a case that confirms none (which keeps the
 * property and checks nothing), and decodes any other tag as `Default`, with its tag and additional keys kept, as the
 * plain base did. An operation typed as an unconfirmed subtype decodes what its flat class decoded, also another tag.
 */
class DiscriminatorWithoutMappingRuntimeTest {
    private fun api(body: String, status: HttpStatusCode = HttpStatusCode.OK, sent: MutableList<String> = mutableListOf()) =
        Directory(HttpClient(MockEngine { request ->
            (request.body as? TextContent)?.let { sent += it.text }
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    @Test
    fun throughTheBaseEachTagSelectsItsCaseAndAnyOtherIsDefault() = runBlocking {
        val objects = """
            [
              {"objectType":"App","objectId":"1","appId":"a"},
              {"objectType":"User","objectId":"2","mail":"m@x"},
              {"objectType":"Group","objectId":"3","displayName":"g","mailEnabled":true},
              {"objectType":"Contact","objectId":"4","extra":{"k":1}}
            ]
        """.trimIndent()
        assertEquals(
            listOf(
                DirectoryObjectRead.Application(objectId = "1", appId = "a"),
                DirectoryObjectRead.User(objectId = "2", objectType = "User", mail = "m@x"),
                // The tag of the extension selects its case, with its own properties.
                DirectoryObjectRead.ADGroup(objectId = "3", displayName = "g", mailEnabled = true),
                // An unknown tag is the base, as before: its declared properties, the rest additional.
                DirectoryObjectRead.Default(
                    objectId = "4",
                    objectType = "Contact",
                    additional = JsonObject(mapOf("extra" to JsonObject(mapOf("k" to JsonPrimitive(1))))),
                ),
            ),
            api(objects).directoryObjects.get(),
        )
    }

    @Test
    fun aConfirmedTagIsNotInTheClassAndIsWrittenBack() {
        val app = DirectoryObjectRead.Application(objectId = "1", appId = "a")
        val json = """{"objectType":"App","objectId":"1","appId":"a"}"""
        assertEquals(app, Json.decodeFromString<DirectoryObjectRead>(json))
        assertEquals(json, Json.encodeToString<DirectoryObjectRead>(app))
        assertEquals(json, Json.encodeToString(app))
        val group = DirectoryObjectRead.ADGroup(objectId = "3", displayName = "g")
        val groupJson = """{"objectType":"Group","objectId":"3","displayName":"g"}"""
        assertEquals(group, Json.decodeFromString<DirectoryObjectRead>(groupJson))
        assertEquals(groupJson, Json.encodeToString<DirectoryObjectRead>(group))
        assertEquals(groupJson, Json.encodeToString(group))
    }

    @Test
    fun anImplicitTagKeepsThePropertyAndDefaultWritesItsTagAndAdditionalKeysBack() {
        val user = """{"objectType":"User","objectId":"2","mail":"m@x"}"""
        assertEquals(Json.parseToJsonElement(user), Json.encodeToJsonElement<DirectoryObjectRead>(Json.decodeFromString<DirectoryObjectRead>(user)))
        val contact = """{"objectType":"Contact","objectId":"4","extra":{"k":1}}"""
        val decoded = Json.decodeFromString<DirectoryObjectRead>(contact)
        assertEquals(DirectoryObjectRead.Default::class, decoded::class)
        assertEquals(Json.parseToJsonElement(contact), Json.encodeToJsonElement<DirectoryObjectRead>(decoded))
    }

    @Test
    fun anOperationTypedAsAnUnconfirmedSubtypeDecodesAnotherTag() = runBlocking {
        val user: DirectoryObjectRead.User =
            api("""{"objectType":"Member","objectId":"2","mail":"m@x"}""", HttpStatusCode.Created)
                .users.post(DirectoryObjectWrite.User(objectType = "User"))
        assertEquals(DirectoryObjectRead.User(objectId = "2", objectType = "Member", mail = "m@x"), user)
    }

    @Test
    fun aConfirmedCaseRejectsAnotherTag() {
        assertFailsWith<SerializationException> {
            Json.decodeFromString<DirectoryObjectRead.Application>("""{"objectType":"User","appId":"a"}""")
        }
        assertEquals(
            DirectoryObjectRead.Application(appId = "a"),
            runBlocking { api("""{"objectType":"App","appId":"a"}""").applications.id("1").get() },
        )
        // Ktor wraps the SerializationException of the case's serializer.
        assertFailsWith<JsonConvertException> {
            runBlocking { api("""{"objectType":"User","objectId":"3","displayName":"g"}""").groups.id("3").get() }
        }
        assertEquals(
            DirectoryObjectRead.ADGroup(objectId = "3", displayName = "g"),
            runBlocking { api("""{"objectType":"Group","objectId":"3","displayName":"g"}""").groups.id("3").get() },
        )
    }

    @Test
    fun aRequestBodyOfASubtypeIsSentAsItIs() = runBlocking {
        val sent = mutableListOf<String>()
        val created = api("""{"objectType":"User","objectId":"9","mail":"m@x"}""", HttpStatusCode.Created, sent)
            .users.post(DirectoryObjectWrite.User(objectType = "User", mail = "m@x"))
        assertEquals(listOf("""{"objectType":"User","mail":"m@x"}"""), sent)
        assertEquals(DirectoryObjectRead.User(objectId = "9", objectType = "User", mail = "m@x"), created)
    }

    @Test
    fun aBaseWhoseEnumListsItsSubtypesConfirmsEach() = runBlocking {
        val reports = """
            [
              {"product":"SmsReport","account_id":"a","direction":"in"},
              {"product":"VoiceReport","account_id":"b","callDuration":3}
            ]
        """.trimIndent()
        val decoded = api(reports).reports.get()
        assertEquals(
            listOf(Report.SmsReport(accountId = "a", direction = "in"), Report.VoiceReport(accountId = "b", callDuration = 3)),
            decoded,
        )
        assertEquals("""{"product":"SmsReport","account_id":"a","direction":"in"}""", Json.encodeToString<Report>(decoded[0]))
    }

    @Test
    fun aBaseNamedObjectSelectsAnIntermediateItsSubtypeAndDefault() = runBlocking {
        val objects = """
            [
              {"type":"account","username":"u"},
              {"type":"team","username":"t","members":2},
              {"type":"repository","full_name":"r"}
            ]
        """.trimIndent()
        assertEquals(
            listOf(
                Object.Account(type = "account", username = "u"),
                Object.Team(type = "team", username = "t", members = 2),
                Object.Default(type = "repository", additional = JsonObject(mapOf("full_name" to JsonPrimitive("r")))),
            ),
            api(objects).objects.get(),
        )
        // Its tag is not the schema name, and its multi-value enum is no set of tags: the subtype decodes as before.
        assertEquals(
            Object.PipelineSelector(type = Object.PipelineSelector.Type.Branches, pattern = "main"),
            api("""{"type":"branches","pattern":"main"}""").selectors.id("1").get(),
        )
    }

    @Test
    fun theBaseAsAPropertyAListItemAndAUnionBranch() = runBlocking {
        val json = """
            {"member":{"objectType":"App","appId":"a"},"members":[{"type":"team","members":1}],"either":{"product":"VoiceReport","account_id":"b"}}
        """.trimIndent()
        val holder = Holder(
            member = DirectoryObjectRead.Application(appId = "a"),
            members = listOf(Object.Team(type = "team", members = 1)),
            either = Holder.Either.CaseReport(Report.VoiceReport(accountId = "b")),
        )
        assertEquals(holder, api(json).holders.id("1").get())
        assertEquals(json, Json.encodeToString(holder))
    }

    @Test
    fun aValueWithoutTheTagIsDefaultAndFailsAsTheBaseDidWhenTheBaseRequiresIt() {
        assertFailsWith<SerializationException> { Json.decodeFromString<DirectoryObjectRead>("""{"objectId":"1"}""") }
    }
}
