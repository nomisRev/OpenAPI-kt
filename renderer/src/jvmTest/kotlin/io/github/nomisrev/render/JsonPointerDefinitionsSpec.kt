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
import kotlin.test.assertTrue

/**
 * A `$ref` that is a JSON Pointer to a schema under `definitions` or `$defs`
 * (`#/components/schemas/Customer/definitions/address`) is a class nested in the schema that holds the definition,
 * named after its key. Both keywords were dropped when the document was read, so the reference had no target
 * (`... is a Schema Object without 'definitions'`, every codat.io document). `JsonPointerDefinitionsRuntimeTest` calls
 * the operations.
 *
 * - `Customer.home` is `definitions.address`: `Customer.Address`, declared once. `Order`, and the request body and
 *   the response of `POST /addresses`, use it; `Order.geo` is the class it declares for its `geo`.
 * - `$defs.role` is an enum: `Customer.Role`. `$defs.id` is a primitive: a `Long` wherever it is referred to.
 * - Nothing refers to `definitions.unused`: it generates nothing.
 * - `Country` is only used by `definitions.address`: it is generated.
 * - `Shop` has a property `address` with an inline object, which is `Shop.Address`: its definition `address` is
 *   `Shop.Address2`.
 */
val jsonPointerDefinitionsSpec by testSuite {
    renderSpec(jsonPointerDefinitionsDocument, "client/json-pointer-definitions") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun generated(): Map<String, String> {
        val tree = OpenAPI.fromJson(jsonPointerDefinitionsDocument).toApiTree()
        return (tree.generateModels(config) + tree.generateClientWithDiagnostics(config).files)
            .associate { it.name to it.toString() }
    }

    test("a definition is a class nested in the schema that holds it, declared once") {
        val code = generated()
        val all = code.values.joinToString("\n")
        val customer = code.getValue("Customer")
        listOf("""data class Address\(""", """enum class Role\b""", """data class Geo\(""").forEach { declaration ->
            assertEquals(1, Regex(declaration).findAll(customer).count(), declaration)
        }
        assertEquals(1, Regex("""enum class Role\b""").findAll(all).count())
        assertEquals(1, Regex("""data class Geo\(""").findAll(all).count())
        assertContains(customer, "val home: Address?")
        assertContains(customer, "val role: Role?")
    }

    test("another schema, a request body and a response use the class of the definition") {
        val code = generated()
        val order = code.getValue("Order")
        assertContains(order, "val shipTo: Customer.Address?")
        assertContains(order, "val geo: Customer.Address.Geo?")
        assertContains(order, "val role: Customer.Role?")
        val addresses = code.getValue("Addresses")
        assertContains(addresses, "body: Customer.Address")
        assertContains(addresses, "): Customer.Address {")
    }

    test("a definition that is a primitive is that primitive, and one nothing refers to generates nothing") {
        val code = generated()
        assertContains(code.getValue("Customer"), "val id: Long")
        assertContains(code.getValue("Order"), "val buyer: Long?")
        assertFalse("Unused" in code.values.joinToString("\n"))
    }

    test("a schema that only a definition uses is generated") {
        val code = generated()
        assertTrue("Country" in code.keys)
        assertContains(code.getValue("Customer"), "val country: Country?")
    }

    test("a definition is numbered when a property of its schema already declares a class of that name") {
        val shop = generated().getValue("Shop")
        assertContains(shop, "val address: Address?")
        assertContains(shop, "val billing: Address2?")
        assertEquals(1, Regex("""data class Address\(""").findAll(shop).count())
        assertEquals(1, Regex("""data class Address2\(""").findAll(shop).count())
    }
}

private const val Address = "#/components/schemas/Customer/definitions/address"

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun json(schema: String): String =
    """{ "description": "ok", "content": { "application/json": { "schema": $schema } } }"""

private fun get(schema: String): String =
    """{ "get": {
          "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } } ],
          "responses": { "200": ${json(ref("#/components/schemas/$schema"))} }
        } }"""

internal val jsonPointerDefinitionsDocument = """
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/customers/{id}": ${get("Customer")},
        "/orders/{id}": ${get("Order")},
        "/shops/{id}": ${get("Shop")},
        "/addresses": { "post": {
          "requestBody": { "required": true, "content": { "application/json": { "schema": ${ref(Address)} } } },
          "responses": { "200": ${json(ref(Address))} }
        } }
      },
      "components": { "schemas": {
        "Customer": { "type": "object", "required": ["id"],
          "properties": {
            "id": ${ref("#/components/schemas/Customer/${'$'}defs/id")},
            "home": ${ref(Address)},
            "role": ${ref("#/components/schemas/Customer/${'$'}defs/role")}
          },
          "definitions": {
            "address": { "type": "object", "required": ["city"], "properties": {
              "city": { "type": "string" },
              "geo": { "type": "object", "required": ["lat"], "properties": { "lat": { "type": "number" } } },
              "country": ${ref("#/components/schemas/Country")}
            } },
            "unused": { "type": "object", "properties": { "x": { "type": "string" } } }
          },
          "${'$'}defs": {
            "id": { "type": "integer", "format": "int64" },
            "role": { "type": "string", "enum": ["admin", "member"] }
          }
        },
        "Country": { "type": "object", "required": ["code"], "properties": { "code": { "type": "string" } } },
        "Order": { "type": "object", "properties": {
          "buyer": ${ref("#/components/schemas/Customer/${'$'}defs/id")},
          "shipTo": ${ref(Address)},
          "geo": ${ref("$Address/properties/geo")},
          "role": ${ref("#/components/schemas/Customer/${'$'}defs/role")}
        } },
        "Shop": { "type": "object",
          "properties": {
            "address": { "type": "object", "properties": { "street": { "type": "string" } } },
            "billing": ${ref("#/components/schemas/Shop/definitions/address")}
          },
          "definitions": { "address": { "type": "object", "required": ["city"], "properties": { "city": { "type": "string" } } } }
        }
      } }
    }
    """.trimIndent()
