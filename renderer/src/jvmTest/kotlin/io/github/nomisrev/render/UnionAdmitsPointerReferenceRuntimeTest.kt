package io.github.nomisrev.render

import io.github.nomisrev.render.test.client.union.admits.pointer.reference.Api
import io.github.nomisrev.render.test.client.union.admits.pointer.reference.Customer
import io.github.nomisrev.render.test.client.union.admits.pointer.reference.Orders
import io.github.nomisrev.render.test.client.union.admits.pointer.reference.Pick
import io.github.nomisrev.render.test.client.union.admits.pointer.reference.Projects
import io.github.nomisrev.render.test.client.union.admits.pointer.reference.Tags
import io.github.nomisrev.render.test.client.union.admits.pointer.reference.User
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
 * Runtime check for the `client/union-admits-pointer-reference` golden: each union reads a value of each of its cases,
 * the target of a reference that is a JSON Pointer, an object that holds it in `held`, whose check asks the check of
 * the class the reference is, and `{ "other": ... }`.
 */
class UnionAdmitsPointerReferenceRuntimeTest {
    private fun api(body: String) =
        Api(HttpClient(MockEngine {
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }) {
            install(ContentNegotiation) { json() }
        })

    private fun held(target: String): String = """{"held":$target}"""

    private val other = """{"other":"x"}"""

    @Test
    fun aTypeInsideAComponentSchema(): Unit = runBlocking {
        val json = """{"street":"Main"}"""
        val address = User.Address("Main")
        assertEquals<Any?>(Pick.Component.Get.Response.CaseAddress(address), api(json).pick.component.get())
        assertEquals<Any?>(Pick.Component.Get.Response.Held(address), api(held(json)).pick.component.get())
        assertEquals<Any?>(Pick.Component.Get.Response.Other("x"), api(other).pick.component.get())
    }

    @Test
    fun aDefinitionOfAComponentSchema(): Unit = runBlocking {
        val json = """{"city":"Ghent"}"""
        val address = Customer.Address("Ghent")
        assertEquals<Any?>(Pick.Definition.Get.Response.CaseAddress(address), api(json).pick.definition.get())
        assertEquals<Any?>(Pick.Definition.Get.Response.Held(address), api(held(json)).pick.definition.get())
        assertEquals<Any?>(Pick.Definition.Get.Response.Other("x"), api(other).pick.definition.get())
    }

    @Test
    fun theBodyOfTheOneResponseOfAnOperation(): Unit = runBlocking {
        val json = """{"title":"t","owner":{"name":"o"},"backup":{"name":"b"}}"""
        val project = Projects.Get.Response("t", Projects.Get.Response.Owner("o"), Projects.Get.Response.Owner("b"))
        assertEquals<Any?>(Pick.Single.Get.Response.CaseResponse(project), api(json).pick.single.get())
        assertEquals<Any?>(Pick.Single.Get.Response.Held(project), api(held(json)).pick.single.get())
        assertEquals<Any?>(Pick.Single.Get.Response.Other("x"), api(other).pick.single.get())
    }

    @Test
    fun theBodyOfOneOfTheResponsesOfAnOperationAndATypeInsideIt(): Unit = runBlocking {
        val json = """{"id":"o1","consignee":{"name":"c"},"validated":{"name":"v"}}"""
        val consignee = Orders.Post.Response.CreatedBody.Consignee("c")
        val created = Orders.Post.Response.CreatedBody("o1", consignee, Orders.Post.Response.CreatedBody.Consignee("v"))
        assertEquals<Any?>(Pick.Response.Get.Response.CaseCreatedBody(created), api(json).pick.response.get())
        assertEquals<Any?>(Pick.Response.Get.Response.Held(created), api(held(json)).pick.response.get())
        assertEquals<Any?>(Pick.Response.Get.Response.Other("x"), api(other).pick.response.get())

        val part = """{"name":"c"}"""
        assertEquals<Any?>(Pick.Part.Get.Response.CaseConsignee(consignee), api(part).pick.part.get())
        assertEquals<Any?>(Pick.Part.Get.Response.Held(consignee), api(held(part)).pick.part.get())
        assertEquals<Any?>(Pick.Part.Get.Response.Other("x"), api(other).pick.part.get())
    }

    @Test
    fun aClassAnOperationDeclaresForItsRequestBody(): Unit = runBlocking {
        val item = """{"label":"a"}"""
        assertEquals<Any?>(Pick.Item.Get.Response.CaseBody(Tags.Post.Item("a")), api(item).pick.item.get())
        assertEquals<Any?>(Pick.Item.Get.Response.Held(Tags.Post.Item("a")), api(held(item)).pick.item.get())
        assertEquals<Any?>(Pick.Item.Get.Response.Other("x"), api(other).pick.item.get())

        val recipient = """{"name":"n"}"""
        assertEquals<Any?>(Pick.Argument.Get.Response.CaseRecipient(Orders.Post.Recipient("n")), api(recipient).pick.argument.get())
        assertEquals<Any?>(Pick.Argument.Get.Response.Held(Orders.Post.Recipient("n")), api(held(recipient)).pick.argument.get())
        assertEquals<Any?>(Pick.Argument.Get.Response.Other("x"), api(other).pick.argument.get())
    }

    @Test
    fun aRequestBodyThatIsTakenAsArgumentsIsAClassOfTheUnion(): Unit = runBlocking {
        val json = """{"item":"i","recipient":{"name":"n"}}"""
        assertEquals<Any?>(
            Pick.Copy.Get.Response.ItemAndRecipient("i", Pick.Copy.Get.Response.ItemAndRecipient.Recipient("n")),
            api(json).pick.copy.get(),
        )
        assertEquals<Any?>(
            Pick.Copy.Get.Response.Held(Pick.Copy.Get.Response.Held.Held("i", Pick.Copy.Get.Response.Held.Held.Recipient("n"))),
            api(held(json)).pick.copy.get(),
        )
        assertEquals<Any?>(Pick.Copy.Get.Response.Other("x"), api(other).pick.copy.get())
    }
}
