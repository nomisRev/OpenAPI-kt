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
 * A `$ref` that is a JSON Pointer to the schema of the request body of an operation
 * (`#/paths/~1orders/post/requestBody/content/application~1json/schema`), or to a schema inside it: the document was
 * not read (`points to a schema inside 'paths' that generates a type, and not inside the body of a response`,
 * digitalocean.com, fulfillment.com, enode.io, opensuse.org:obs). The operation that declares the body is generated as
 * it is without the reference, and the place of the reference is generated as if the schema was written there,
 * unless that operation declares a public class for the target, which the reference then has.
 * `JsonPointerRequestBodyRuntimeTest` calls the operations.
 *
 * - `POST /orders` takes its body, one JSON object, as arguments: its `Body` is internal. `POST /orders/draft`, whose
 *   body is that schema, takes the same arguments and declares its own internal `Body` and its own `Recipient`.
 *   `GET /orders/last`, which returns that schema, declares its own `Response`.
 * - `Parcel.recipient` is `recipient` inside that body: `Orders.Post.Recipient`, which `POST /orders` declares for
 *   its argument. `Parcel.quantity` is a property that generates no type: a `Long`.
 * - `POST /tags` takes a list: `POST /tags/bulk` takes a list of its `Item`, and `POST /tags/one` one `Item`.
 * - `POST /reports` takes its body in JSON or in XML, as a public `Body`: `POST /reports/copy` takes that class.
 * - `POST /shapes` takes a union: `POST /shapes/again` takes that union.
 */
val jsonPointerRequestBodySpec by testSuite {
    renderSpec(jsonPointerRequestBodyDocument, "client/json-pointer-request-body") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun generated(document: String = jsonPointerRequestBodyDocument): Map<String, String> {
        val tree = OpenAPI.fromJson(document).toApiTree()
        return (tree.generateModels(config) + tree.generateClientWithDiagnostics(config).files)
            .associate { it.name to it.toString() }
    }

    // The arguments of a body that is taken as arguments, at any depth of nesting.
    val arguments = Regex(
        """public suspend operator fun invoke\(\s+item: String\? = null,\s+quantity: Long\? = null,\s+recipient: Recipient\? = null,\s+\) \{"""
    )

    test("a body that points to a body that is taken as arguments is taken as the same arguments, with its own Body") {
        val orders = generated().getValue("Orders")
        // `Post` of `/orders` and `Post` of `/orders/draft`.
        assertEquals(2, arguments.findAll(orders).count())
        assertEquals(2, Regex("""internal data class Body\(""").findAll(orders).count())
        assertEquals(2, Regex("""setBody\(Body\(item = item, quantity = quantity, recipient = recipient\)\)""").findAll(orders).count())
        assertFalse("body: " in orders)
        assertFalse("public data class Body(" in orders)
    }

    test("a response that points to a body that is taken as arguments declares its own class") {
        val orders = generated().getValue("Orders")
        assertContains(orders, "public suspend operator fun invoke(): Response")
        assertContains(orders, "public data class Response(")
        // The argument of `/orders`, the argument of `/orders/draft` and the property of the response of `/orders/last`.
        assertEquals(3, Regex("""public data class Recipient\(""").findAll(orders).count())
        assertFalse("Orders.Post" in orders)
    }

    test("a property that points to a property of a body is the class the operation declares for its argument") {
        val code = generated()
        val parcel = code.getValue("Parcel")
        assertContains(parcel, "val recipient: Orders.Post.Recipient?")
        assertContains(parcel, "val quantity: Long?")
        assertFalse("data class Recipient(" in parcel)
    }

    test("a body that points to a body that is a list takes a list of the item that body declares") {
        val code = generated()
        val tags = code.getValue("Tags")
        assertEquals(1, Regex("""data class Item\(""").findAll(code.values.joinToString("\n")).count())
        assertContains(tags, "public suspend operator fun invoke(body: List<Item>)")
        assertContains(tags, "public suspend operator fun invoke(body: List<Tags.Post.Item>)")
        assertContains(tags, "public suspend operator fun invoke(body: Tags.Post.Item)")
    }

    test("a body that points to a body of two media types, and to a union, takes the class that body declares") {
        val code = generated()
        val reports = code.getValue("Reports")
        assertEquals(1, Regex("""data class Body\(""").findAll(reports).count())
        assertContains(reports, "public suspend fun json(body: Body)")
        assertContains(reports, "public suspend fun xml(body: Body)")
        assertContains(reports, "public suspend operator fun invoke(body: Reports.Post.Body)")
        val shapes = code.getValue("Shapes")
        assertEquals(1, Regex("""sealed interface Body""").findAll(shapes).count())
        assertContains(shapes, "public suspend operator fun invoke(body: Shapes.Post.Body)")
    }

    test("the operation whose body a reference points into is generated as it is without the references") {
        val alone = generated(document(Owners)).getValue("Orders")
        val post = alone.substring(alone.indexOf("  public class Post internal constructor("), alone.lastIndexOf("}"))
        assertEquals(1, arguments.findAll(post).count())
        assertContains(post, "internal data class Body(")
        assertContains(generated().getValue("Orders"), post)
        listOf("Tags", "Reports", "Shapes").forEach { name ->
            val operation = generated(document(Owners)).getValue(name)
            val declared = operation.substring(operation.indexOf("  public class Post internal constructor("), operation.lastIndexOf("}"))
            assertContains(generated().getValue(name), declared, message = name)
        }
    }
}

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun body(operation: String): String = "#/paths/$operation/post/requestBody/content/application~1json/schema"

private fun post(path: String, schema: String): String = """
    "$path": { "post": {
      "requestBody": { "required": true, "content": { "application/json": { "schema": $schema } } },
      "responses": { "204": { "description": "ok" } }
    } }
""".trimIndent()

private const val Report = """{ "type": "object", "required": ["title"], "properties": { "title": { "type": "string" } } }"""

private val Owners = listOf(
    post(
        "/orders",
        """{ "type": "object", "properties": {
          "item": { "type": "string" },
          "quantity": { "type": "integer", "format": "int64" },
          "recipient": { "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }
        } }""",
    ),
    post("/tags", """{ "type": "array", "items": { "type": "object", "required": ["label"], "properties": { "label": { "type": "string" } } } }"""),
    """
    "/reports": { "post": {
      "requestBody": { "required": true, "content": { "application/json": { "schema": $Report }, "application/xml": { "schema": $Report } } },
      "responses": { "204": { "description": "ok" } }
    } }
    """.trimIndent(),
    post(
        "/shapes",
        """{ "oneOf": [
          { "type": "object", "required": ["kind", "radius"], "properties": { "kind": { "type": "string", "enum": ["circle"] }, "radius": { "type": "number" } } },
          { "type": "object", "required": ["kind", "side"], "properties": { "kind": { "type": "string", "enum": ["square"] }, "side": { "type": "number" } } }
        ], "discriminator": { "propertyName": "kind" } }""",
    ),
).joinToString(",\n")

private val Uses = listOf(
    post("/orders/draft", ref(body("~1orders"))),
    """"/orders/last": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": ${ref(body("~1orders"))} } } } } } }""",
    """"/parcels": { "get": { "responses": { "200": { "description": "ok", "content": { "application/json": { "schema": ${ref("#/components/schemas/Parcel")} } } } } } }""",
    post("/tags/bulk", ref(body("~1tags"))),
    post("/tags/one", ref(body("~1tags") + "/items")),
    post("/reports/copy", ref(body("~1reports"))),
    post("/shapes/again", ref(body("~1shapes"))),
).joinToString(",\n")

private const val Components = """
    "components": { "schemas": {
      "Parcel": { "type": "object", "properties": {
        "recipient": { "${'$'}ref": "#/paths/~1orders/post/requestBody/content/application~1json/schema/properties/recipient" },
        "quantity": { "${'$'}ref": "#/paths/~1orders/post/requestBody/content/application~1json/schema/properties/quantity" }
      } }
    } }
"""

private fun document(paths: String, components: String = """"components": {}"""): String = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": { $paths },
      $components
    }
""".trimIndent()

internal val jsonPointerRequestBodyDocument = document("$Owners,\n$Uses", Components)
