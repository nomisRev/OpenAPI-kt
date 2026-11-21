package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.sibling.properties.Api
import io.github.nomisrev.render.test.client.union.sibling.properties.CheckRun
import io.github.nomisrev.render.test.client.union.sibling.properties.Code
import io.github.nomisrev.render.test.client.union.sibling.properties.Email
import io.github.nomisrev.render.test.client.union.sibling.properties.EntityData
import io.github.nomisrev.render.test.client.union.sibling.properties.Level
import io.github.nomisrev.render.test.client.union.sibling.properties.Notice
import io.github.nomisrev.render.test.client.union.sibling.properties.Rates
import io.github.nomisrev.render.test.client.union.sibling.properties.ReadyToPay
import io.github.nomisrev.render.test.client.union.sibling.properties.Record
import io.github.nomisrev.render.test.client.union.sibling.properties.Result
import io.github.nomisrev.render.test.client.union.sibling.properties.Sms
import io.github.nomisrev.render.test.client.union.sibling.properties.Statement
import io.github.nomisrev.render.test.client.union.sibling.properties.Transaction
import io.github.nomisrev.render.test.client.union.sibling.properties.UnionSerializationException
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
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Runtime check for the `client/union-sibling-properties` golden, with the default `Json` and Ktor's `json()`: the
 * properties declared next to a `oneOf` / `anyOf` are read into, and written from, every case
 * (`issues/union-sibling-properties-dropped.md`). Before, they were refused as unknown keys.
 */
class UnionSiblingPropertiesRuntimeTest {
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

    /** [json] is malformed for the case it selects: that case's own error, mentioning [text], not a union error. */
    private inline fun <reified T> assertCaseError(json: String, text: String) {
        val error = assertFailsWith<SerializationException> { decode<T>(json) }
        assertFalse(error is UnionSerializationException, "Expected the case's own error, but was: ${error.message}")
        assertTrue(text in error.message.orEmpty(), "Expected '$text' in: ${error.message}")
    }

    @Test
    fun everyCaseHasThePropertiesNextToTheUnion(): Unit = runBlocking {
        assertEquals(
            Result.ForProjects(issue = "i", fixed = true, projects = listOf("p")),
            api("{\"issue\":\"i\",\"fixed\":true,\"projects\":[\"p\"]}").results.get(),
        )
        assertDecodes<Result>("{\"issue\":\"i\",\"fixed\":true,\"projects\":[\"p\"]}", Result.ForProjects(issue = "i", fixed = true, projects = listOf("p")))
        assertDecodes<Result>("{\"issue\":\"i\",\"project\":\"p\"}", Result.ForProject(issue = "i", project = "p"))
    }

    /** `issue` is required next to the union, so it is required of every case. */
    @Test
    fun aPropertyRequiredNextToTheUnionIsRequiredOfTheCase(): Unit = runBlocking {
        assertCaseError<Result>("{\"project\":\"p\"}", "issue")
    }

    /** The branches of the `anyOf` can both hold: one object, with the properties next to them and of each. */
    @Test
    fun anyOfBranchesThatCanBothHoldAreTheObject(): Unit = runBlocking {
        assertEquals(
            EntityData(success = true, accounts = listOf("a")),
            api("{\"success\":true,\"accounts\":[\"a\"]}").entityDatas.get(),
        )
        assertDecodes<EntityData>(
            "{\"success\":true,\"portfolios\":[\"p\"],\"accounts\":[\"a\"]}",
            EntityData(true, portfolios = listOf("p"), accounts = listOf("a")),
        )
        assertDecodes<EntityData>("{\"success\":false}", EntityData(success = false))
    }

    /** GitHub's check runs: the branches narrow `status`, and a completed one requires `conclusion`. */
    @Test
    fun aBranchNarrowsAndRequiresAPropertyDeclaredNextToTheUnion(): Unit = runBlocking {
        assertEquals(
            CheckRun.Completed("build", CheckRun.Completed.Status.Completed, "success"),
            api("{\"name\":\"build\",\"status\":\"completed\",\"conclusion\":\"success\"}").checkRuns.get(),
        )
        assertDecodes<CheckRun>(
            "{\"name\":\"build\",\"status\":\"queued\"}",
            CheckRun.QueuedOrInProgress(name = "build", status = CheckRun.QueuedOrInProgress.Status.Queued),
        )
        assertDecodes<CheckRun>("{\"name\":\"build\"}", CheckRun.QueuedOrInProgress(name = "build"))
        assertCaseError<CheckRun>("{\"name\":\"build\",\"status\":\"completed\"}", "conclusion")
        assertCaseError<CheckRun>("{\"status\":\"queued\"}", "name")
    }

    /** A `$ref` branch cannot carry more properties: the case is a class of its own, with those of both. */
    @Test
    fun aReferencedBranchIsACaseOfItsOwnWithBoth(): Unit = runBlocking {
        assertEquals(
            ReadyToPay.Amount(websiteId = "w", amount = 1.5),
            api("{\"websiteId\":\"w\",\"amount\":1.5}").readyToPays.get(),
        )
        assertDecodes<ReadyToPay>("{\"websiteId\":\"w\",\"items\":[\"i\"]}", ReadyToPay.Items("w", listOf("i")))
        assertCaseError<ReadyToPay>("{\"amount\":1.5}", "websiteId")
    }

    /** The branches declare `kind` themselves: nothing changes, they are the cases of a discriminated union. */
    @Test
    fun aBranchThatDeclaresThePropertiesStaysWhatItIs(): Unit = runBlocking {
        assertEquals(Record.A("v"), api("{\"kind\":\"A\",\"value\":\"v\"}").records.get())
        assertDecodes<Record>("{\"kind\":\"MX\",\"priority\":10}", Record.MX(10))
    }

    @Test
    fun branchesThatAddNothingLeaveTheObject(): Unit = runBlocking {
        assertEquals(Transaction("u", isin = "x"), api("{\"uuid\":\"u\",\"isin\":\"x\"}").transactions.get())
        assertDecodes<Transaction>("{\"uuid\":\"u\",\"dgs\":\"d\"}", Transaction("u", dgs = "d"))
    }

    /** The properties declared next to the union are members of the sealed interface: no `when` on the case. */
    @Test
    fun thePropertiesNextToTheUnionAreReadFromTheInterface(): Unit = runBlocking {
        val result: Result = api("{\"issue\":\"i\",\"detail\":{\"url\":\"u\"},\"project\":\"p\"}").results.get()
        assertEquals("i", result.issue)
        assertEquals(null, result.fixed)
        // One type, declared by the union, whatever the case.
        val detail: Result.Detail? = result.detail
        assertEquals(Result.Detail(url = "u"), detail)
        assertDecodes<Result>(
            "{\"issue\":\"i\",\"detail\":{\"url\":\"u\"},\"projects\":[]}",
            Result.ForProjects(issue = "i", detail = Result.Detail("u"), projects = emptyList()),
        )
    }

    /** `conclusion` is optional next to the union and required by one branch; `status` is narrowed by each. */
    @Test
    fun aPropertyOneBranchRequiresIsNullableOnTheInterface(): Unit = runBlocking {
        val completed: CheckRun = decode("{\"name\":\"build\",\"status\":\"completed\",\"conclusion\":\"success\"}")
        val queued: CheckRun = decode("{\"name\":\"build\"}")
        assertEquals(listOf("build", "build"), listOf(completed.name, queued.name))
        assertEquals(listOf<String?>("success", null), listOf(completed.conclusion, queued.conclusion))
        val conclusion: String = (completed as CheckRun.Completed).conclusion
        assertEquals("success", conclusion)
    }

    @Test
    fun theSameMembersForCasesNamedAfterAReference(): Unit = runBlocking {
        val pay: ReadyToPay = decode("{\"websiteId\":\"w\",\"amount\":1.5}")
        assertEquals("w", pay.websiteId)
    }

    /** `required` alone next to the union: `documentId` is optional in each branch, and required of each case. */
    @Test
    fun aPropertyRequiredNextToTheUnionAloneIsRequiredOfEachCase(): Unit = runBlocking {
        assertEquals(
            Statement.Balance(documentId = "d", balance = 1.5),
            api("{\"documentId\":\"d\",\"balance\":1.5}").statements.get(),
        )
        assertDecodes<Statement>("{\"documentId\":\"d\",\"author\":\"a\"}", Statement.Authored(documentId = "d", author = "a"))
        assertCaseError<Statement>("{\"balance\":1.5}", "documentId")
    }

    /** shipengine.com: `allOf` next to the `oneOf`. Before, the schema was its `allOf` alone, without the branches. */
    @Test
    fun everyCaseHasThePropertiesOfTheAllOfNextToTheUnion(): Unit = runBlocking {
        val options = Rates.RateOptions(carrier = "c")
        assertEquals(
            Rates.ShipmentIdRequest(rateOptions = options, shipmentId = "s"),
            api("{\"rate_options\":{\"carrier\":\"c\"},\"shipment_id\":\"s\"}").ratess.get(),
        )
        assertDecodes<Rates>(
            "{\"rate_options\":{\"carrier\":\"c\"},\"shipment\":\"s\"}",
            Rates.ShipmentRequest(rateOptions = options, shipment = "s"),
        )
        assertDecodes<Rates>("{\"shipment\":\"s\"}", Rates.ShipmentRequest(shipment = "s"))
        // A member of the interface, whatever the case.
        val rates: Rates = decode("{\"rate_options\":{\"carrier\":\"c\"},\"shipment_id\":\"s\"}")
        assertEquals(options, rates.rateOptions)
    }

    /** The cases wrap the classes of the `$ref`s, which declare `id` and `sent` themselves: read from the interface. */
    @Test
    fun aCaseThatWrapsAReferencedClassHasTheMembersOfTheInterface(): Unit = runBlocking {
        val email: Notice = api("{\"id\":\"1\",\"address\":\"a@b.c\"}").notices.get()
        assertEquals(Notice.CaseEmail(Email(id = "1", address = "a@b.c")), email)
        assertEquals("1", email.id)
        assertEquals(null, email.sent)
        val sms: Notice = decode("{\"id\":\"2\",\"sent\":true,\"number\":\"n\"}")
        assertEquals(listOf<Any?>("2", true), listOf(sms.id, sms.sent))
        // `Sms` requires `sent`: not nullable in its case.
        val sent: Boolean = (sms as Notice.CaseSms).sent
        assertTrue(sent)
        assertDecodes<Notice>("{\"id\":\"2\",\"sent\":true,\"number\":\"n\"}", Notice.CaseSms(Sms("2", true, "n")))
    }

    /** `type` next to the union is the type of a branch that declares none: no branch is any JSON value. */
    @Test
    fun aBranchWithoutATypeHasTheTypeNextToTheUnion(): Unit = runBlocking {
        assertEquals(Code.AOrB.A, api("\"a\"").codes.get())
        assertTrue(decode<Code>("\"123e4567-e89b-12d3-a456-426614174000\"") is Code.CaseUuid)
        assertEquals(Level.CaseLong(5), api("5").levels.get())
        assertEquals(Level.CaseLong2.`99`, decode<Level>("99"))
        assertFailsWith<SerializationException> { decode<Level>("\"high\"") }
    }
}
