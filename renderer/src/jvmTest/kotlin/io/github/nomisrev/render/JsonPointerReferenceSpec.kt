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

/**
 * A `$ref` is a JSON Pointer into the document, not only `#/components/<section>/<name>`, and it is transparent: it is
 * what its target already generates, where the target is declared. The document was not read at all
 * (`Schema User/properties/id not found in [User]`, linode.com, vtex.local, twinehealth.com and 23 more).
 * `JsonPointerReferenceRuntimeTest` calls the operations.
 *
 * - `User.address`, `User.role` and the item of `User.tags` are inline types of `User`: `User.Address`, `User.Role`
 *   and `User.Tags`, declared once. `Order` refers to them by pointer, and so do the request body, the response and
 *   the `role` parameter of `POST /orders`: all of them use the classes of `User`.
 * - `#/components/schemas/User/properties/id` is a primitive: the path parameter of `GET /users/{id}` and `Order.buyer`
 *   are a `Long`.
 * - `POST /orders` reuses the `verbose` parameter and the `401` response of `GET /users/{id}`, by a pointer into
 *   `paths` with a percent-encoded `{id}`: they are used as if they were written in place.
 */
val jsonPointerReferenceSpec by testSuite {
    renderSpec(jsonPointerReferenceDocument, "client/json-pointer-reference") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun generated(): Map<String, String> {
        val tree = OpenAPI.fromJson(jsonPointerReferenceDocument).toApiTree()
        return (tree.generateModels(config) + tree.generateClientWithDiagnostics(config).files)
            .associate { it.name to it.toString() }
    }

    test("the class of the target of a pointer is declared exactly once, in its component") {
        val code = generated()
        val all = code.values.joinToString("\n")
        listOf("""data class Address\(""", """enum class Role\b""", """data class Tags\(""").forEach { declaration ->
            assertEquals(1, Regex(declaration).findAll(all).count(), declaration)
            assertEquals(1, Regex(declaration).findAll(code.getValue("User")).count(), declaration)
        }
    }

    test("a second schema, a request body, a response and a parameter use the class of the target") {
        val code = generated()
        val order = code.getValue("Order")
        assertContains(order, "val shipping: User.Address?")
        assertContains(order, "val role: User.Role?")
        assertContains(order, "val tags: List<User.Tags>?")
        assertContains(order, "val firstTag: User.Tags?")
        val orders = code.getValue("Orders")
        assertContains(orders, "body: User.Address")
        assertContains(orders, "role: User.Role? = null")
        assertContains(orders, "data class Ok(")
        assertContains(orders, "val `value`: User.Address")
    }

    test("a pointer to a primitive is that primitive, and a reused parameter and response are written in place") {
        val code = generated()
        assertContains(code.getValue("Order"), "val buyer: Long?")
        assertContains(code.getValue("Users"), "invoke(verbose: Boolean? = null)")
        assertContains(code.getValue("Users"), "id(id: Long)")
        val orders = code.getValue("Orders")
        assertContains(orders, "verbose: Boolean? = null")
        assertContains(orders, "data class Unauthorized(")
    }
}

private const val Address = "#/components/schemas/User/properties/address"
private const val Role = "#/components/schemas/User/properties/role"
private const val UserOperation = "#/paths/~1users~1%7Bid%7D/get"

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun json(schema: String, description: String = "ok"): String =
    """{ "description": "$description", "content": { "application/json": { "schema": $schema } } }"""

internal val jsonPointerReferenceDocument = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/users/{id}": { "get": {
          "parameters": [
            { "name": "id", "in": "path", "required": true, "schema": ${ref("#/components/schemas/User/properties/id")} },
            { "name": "verbose", "in": "query", "schema": { "type": "boolean" } }
          ],
          "responses": {
            "200": ${json(ref("#/components/schemas/User"))},
            "401": ${json("""{ "type": "object", "required": ["message"], "properties": { "message": { "type": "string" } } }""", "no")}
          }
        } },
        "/orders": { "post": {
          "parameters": [
            ${ref("$UserOperation/parameters/1")},
            { "name": "role", "in": "query", "schema": ${ref(Role)} }
          ],
          "requestBody": { "required": true, "content": { "application/json": { "schema": ${ref(Address)} } } },
          "responses": {
            "200": ${json(ref(Address))},
            "401": ${ref("$UserOperation/responses/401")}
          }
        } },
        "/orders/{id}": { "get": {
          "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } } ],
          "responses": { "200": ${json(ref("#/components/schemas/Order"))} }
        } }
      },
      "components": { "schemas": {
        "User": { "type": "object", "required": ["id"], "properties": {
          "id": { "type": "integer", "format": "int64" },
          "name": { "type": "string" },
          "address": { "type": "object", "required": ["city"], "properties": { "city": { "type": "string" }, "street": { "type": "string" } } },
          "role": { "type": "string", "enum": ["admin", "member"] },
          "tags": { "type": "array", "items": { "type": "object", "required": ["label"], "properties": { "label": { "type": "string" } } } }
        } },
        "Order": { "type": "object", "properties": {
          "buyer": ${ref("#/components/schemas/User/properties/id")},
          "shipping": ${ref(Address)},
          "role": ${ref(Role)},
          "tags": ${ref("#/components/schemas/User/properties/tags")},
          "firstTag": ${ref("#/components/schemas/User/properties/tags/items")}
        } }
      } }
    }
    """.trimIndent()
