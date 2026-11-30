package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.generateModels
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * A `$ref` that is a JSON Pointer to the schema of a response of an operation
 * (`#/paths/~1orders/get/responses/200/content/application~1json/schema`), or to a schema inside it, is the type that
 * operation declares for it: the document was not read (`Sharing the type of an operation is not supported yet`,
 * fulfillment.com, enode.io, exlibrisgroup.com and 8 more). `JsonPointerResponseBodyRuntimeTest` calls the operations.
 *
 * - `GET /users/{id}` has one response: its body is `Users.IdPath.Get.Response`, which `GET /me` returns and
 *   `Summary.user` holds. `GET /companies` returns the class that body declares for `company`.
 * - `GET /orders` has several responses. The bodies of `200` and `404` are the target of a reference, so each is a
 *   class of its own, `Response.OkBody` and `Response.NotFoundBody`, held by its case; `Response.DefaultBody` was one
 *   already. `GET /orders/latest` and `Summary` use them: never a case of the result of `GET /orders`.
 * - `GET /projects` has several responses, and only `owner` inside the body of `200` is the target of a reference:
 *   the case stays the body, and `GET /owners` returns the class it declares, `Response.Ok.Owner`.
 * - `GET /reports` answers in JSON and in XML, with a method and a result for each. The JSON body of `200` is the
 *   target of a reference: `JsonResponse.OkJsonBody`, which `GET /reports/latest` returns. The XML success case holds that same body.
 * - `GET /tags` returns a list of objects: `GET /tags/first` returns the class of its item.
 * - No reference leads into `GET /teams`: it is generated as it would be without any of the above.
 */
val jsonPointerResponseBodySpec by testSuite {
    renderSpec(jsonPointerResponseBodyDocument, "client/json-pointer-response-body") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun generated(document: String = jsonPointerResponseBodyDocument): Map<String, String> {
        val tree = OpenAPI.fromJson(document).toApiTree()
        return (tree.generateModels(config) + tree.generateClientWithDiagnostics(config).files)
            .associate { it.name to it.toString() }
    }

    test("the body of the one response of an operation is its Response, declared once, and what a reference to it is") {
        val code = generated()
        assertEquals(1, Regex("""data class Response\(""").findAll(code.getValue("Users")).count())
        assertContains(code.getValue("Users"), "public suspend operator fun invoke(): Response")
        assertContains(code.getValue("Me"), "public suspend operator fun invoke(): Users.IdPath.Get.Response")
        assertContains(code.getValue("Summary"), "val user: Users.IdPath.Get.Response?")
        assertContains(code.getValue("Companies"), "public suspend operator fun invoke(): Users.IdPath.Get.Response.Company")
    }

    test("equal response schemas keep their media type methods and share the pointer target") {
        val code = generated()
        val pets = code.getValue("Pets")
        assertContains(pets, "fun json(): Response")
        assertContains(pets, "fun vndApiJson(): Response")
        assertEquals(1, Regex("""data class \w+\(""").findAll(pets).count())
        assertContains(code.getValue("Featured"), "fun invoke(): Pets.Get.Response")
    }

    test("a body of several responses that is the target of a reference is a class of its own, declared once") {
        val code = generated()
        val all = code.values.joinToString("\n")
        val orders = code.getValue("Orders")
        listOf("OkBody", "NotFoundBody", "DefaultBody").forEach { body ->
            assertEquals(1, Regex("""data class $body\(""").findAll(all).count(), body)
            assertEquals(1, Regex("""data class $body\(""").findAll(orders).count(), body)
        }
        assertContains(orders, "public val `value`: OkBody,")
        assertContains(orders, "public val `value`: NotFoundBody,")
        assertContains(orders, "public val `value`: DefaultBody,")
        // The cases of `GET /orders/latest` hold the bodies of `GET /orders`, and never a case of its result.
        assertContains(orders, "public val `value`: Orders.Get.Response.OkBody,")
        assertContains(orders, "public val `value`: Orders.Get.Response.NotFoundBody,")
        assertContains(orders, "public val `value`: Orders.Get.Response.DefaultBody,")
        val summary = code.getValue("Summary")
        assertContains(summary, "val order: Orders.Get.Response.OkBody?")
        assertContains(summary, "val problem: Orders.Get.Response.NotFoundBody?")
        assertFalse(Regex("""Orders\.Get\.Response\.(Ok|NotFound|Default)\b[^B]""").containsMatchIn(all - orders))
        assertContains(code.getValue("Lines"), "List<Orders.Get.Response.OkBody.Lines>")
    }

    test("a target inside a body is the class the body declares for it, where it was declared") {
        val code = generated()
        val projects = code.getValue("Projects")
        assertContains(projects, "public data class Ok(")
        assertContains(projects, ") : Response {")
        assertEquals(1, Regex("""data class Owner\(""").findAll(code.values.joinToString("\n")).count())
        assertFalse("OkBody" in projects)
        assertContains(code.getValue("Owners"), "public suspend operator fun invoke(): Projects.Get.Response.Ok.Owner")
        assertEquals(1, Regex("""data class Item\(""").findAll(code.values.joinToString("\n")).count())
        assertContains(code.getValue("Tags"), "public suspend operator fun invoke(): List<Item>")
        assertContains(code.getValue("Tags"), "public suspend operator fun invoke(): Tags.Get.Item")
    }

    test("a body of an operation that answers in two media types is a class of its own in the result of its media type") {
        val code = generated()
        val reports = code.getValue("Reports")
        assertEquals(1, Regex("""data class OkJsonBody\(""").findAll(code.values.joinToString("\n")).count())
        assertContains(reports, "public val `value`: OkJsonBody,")
        assertContains(reports, "public suspend operator fun invoke(): Reports.Get.JsonResponse.OkJsonBody")
    }

    test("a whole-body pointer keeps the payload type when a nested target is declared first") {
        val nested = """{ "type": "object", "properties": { "owner": $Report } }"""
        val pointer = "#/paths/~1reports/get/responses/200/content/application~1xml/schema/properties/owner"
        val document = jsonPointerResponseBodyDocument.replace(
            """"application/json": { "schema": $Report }, "application/xml": { "schema": $Report }""",
            """"application/xml": { "schema": $nested }, "application/json": { "schema": $nested }""",
        ).replace(""""/reports/latest":""", """
            "/reportOwner": { "get": { "responses": { "200": ${json(ref(pointer))} } } },
            "/reports/latest":""")
        val code = generated(document)
        assertContains(code.getValue("Reports"), "fun invoke(): Reports.Get.JsonResponse.OkJsonBody")
        assertContains(code.getValue("ReportOwner"), "fun invoke(): Reports.Get.JsonResponse.OkJsonBody.Owner")
    }

    test("an operation no reference leads into is generated as it is without the references") {
        val alone = """{ "openapi": "3.0.3", "info": { "title": "Api", "version": "0.0.1" }, "paths": { $Teams } }"""
        assertEquals(generated(alone).getValue("Teams"), generated().getValue("Teams"))
        assertContains(generated().getValue("Teams"), "public data class Ok(")
        assertFalse("OkBody" in generated().getValue("Teams"))
    }
}

private operator fun String.minus(other: String): String = replace(other, "")

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun json(schema: String, description: String = "ok"): String =
    """{ "description": "$description", "content": { "application/json": { "schema": $schema } } }"""

private fun body(operation: String, status: String): String =
    "#/paths/$operation/get/responses/$status/content/application~1json/schema"

private const val Problem = """{ "type": "object", "required": ["message"], "properties": { "message": { "type": "string" } } }"""

private const val Report = """{ "type": "object", "required": ["title"], "properties": { "title": { "type": "string" } } }"""

private val Teams = """
    "/teams": { "get": { "responses": {
      "200": ${json("""{ "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }""")},
      "404": ${json(Problem, "no")}
    } } }
""".trimIndent()

internal val jsonPointerResponseBodyDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/pets": { "get": { "responses": { "200": { "description": "ok", "content": {
          "application/json": { "schema": $Report },
          "application/vnd.api+json": { "schema": $Report }
        } } } } },
        "/featured": { "get": { "responses": { "200": ${json(ref(body("~1pets", "200")))} } } },
        "/users/{id}": { "get": {
          "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } } ],
          "responses": { "200": ${json("""{ "type": "object", "required": ["id"], "properties": {
            "id": { "type": "integer", "format": "int64" },
            "name": { "type": "string" },
            "company": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }
          } }""")} }
        } },
        "/me": { "get": { "responses": { "200": ${json(ref(body("~1users~1%7Bid%7D", "200")))} } } },
        "/companies": { "get": { "responses": { "200": ${json(ref(body("~1users~1%7Bid%7D", "200") + "/properties/company"))} } } },
        "/orders": { "get": { "responses": {
          "200": ${json("""{ "type": "object", "required": ["id"], "properties": {
            "id": { "type": "string" },
            "lines": { "type": "array", "items": { "type": "object", "required": ["sku"], "properties": { "sku": { "type": "string" } } } }
          } }""")},
          "404": ${json(Problem, "no")},
          "default": ${json("""{ "type": "object", "required": ["code"], "properties": { "code": { "type": "integer" } } }""", "error")}
        } } },
        "/orders/latest": { "get": { "responses": {
          "200": ${json(ref(body("~1orders", "200")))},
          "404": ${json(ref(body("~1orders", "404")), "no")},
          "default": ${json(ref(body("~1orders", "default")), "error")}
        } } },
        "/lines": { "get": { "responses": {
          "200": ${json("""{ "type": "array", "items": ${ref(body("~1orders", "200") + "/properties/lines/items")} }""")}
        } } },
        "/projects": { "get": { "responses": {
          "200": ${json("""{ "type": "object", "properties": {
            "owner": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }
          } }""")},
          "404": ${json(Problem, "no")}
        } } },
        "/owners": { "get": { "responses": { "200": ${json(ref(body("~1projects", "200") + "/properties/owner"))} } } },
        "/tags": { "get": { "responses": {
          "200": ${json("""{ "type": "array", "items": { "type": "object", "required": ["label"], "properties": { "label": { "type": "string" } } } }""")}
        } } },
        "/reports": { "get": { "responses": {
          "200": { "description": "ok", "content": { "application/json": { "schema": $Report }, "application/xml": { "schema": $Report } } },
          "400": ${json(Problem, "no")}
        } } },
        "/reports/latest": { "get": { "responses": { "200": ${json(ref(body("~1reports", "200")))} } } },
        "/tags/first": { "get": { "responses": { "200": ${json(ref(body("~1tags", "200") + "/items"))} } } },
        $Teams,
        "/overview": { "get": { "responses": { "200": ${json(ref("#/components/schemas/Summary"))} } } }
      },
      "components": { "schemas": {
        "Summary": { "type": "object", "properties": {
          "user": ${ref(body("~1users~1%7Bid%7D", "200"))},
          "order": ${ref(body("~1orders", "200"))},
          "problem": ${ref(body("~1orders", "404"))}
        } }
      } }
    }
    """.trimIndent()
