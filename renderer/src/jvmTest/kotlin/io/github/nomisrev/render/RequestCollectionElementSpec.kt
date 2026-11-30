package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.generateClientWithDiagnostics
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * A request body that is a list or a map of an inline type is sent as that list: the element is a declared type of the
 * operation with a fixed name, `Item` for the item of a list and `Value` for the value of a map, as the element of a
 * response is (`ResponseCollectionElementSpec`). The body was flattened into the properties of one item, which is not
 * the array the document describes (tvmaze.com, meilisearch.com), and with several media types it was a `List<Body>`
 * of a `Body` nobody declares (docker.com:engine). `RequestCollectionElementRuntimeTest` sends the bodies.
 *
 * - `/required`, `/optional`: an array of an inline object, required and not.
 * - `/nested`, `/maps`: an array of arrays of an inline object, and an array of maps of one.
 * - `/enums`, `/unions`: an array of an inline enum, and of an inline `oneOf` of two inline objects.
 * - `/refs`: an array of a component, which declares no element.
 * - `/mediaTypes`, `/jsonTypes`: the same array under JSON and XML, and under JSON and a second JSON media type,
 *   a method per media type: one element.
 * - `/withForm`: the array under JSON next to a form, a method each.
 * - `/responseDifferent`: an array body next to a response that is a list of a different inline object: numbered.
 * - `/responseEqual`: an array body next to a response that is a list of an equal inline object.
 * - `/responseSealed`: an array body next to two responses, whose elements the sealed response declares.
 * - `/responseSealedEqual`: the same with an equal inline object: the sealed response refers to the element of the body.
 * - `/taken`: an array body in an operation that declares an `Item` already, for a parameter.
 * - `/flattened`: the control, a body that is an inline object: its properties are the arguments, as before.
 */
val requestCollectionElementSpec by testSuite {
    renderSpec(requestCollectionElementDocument, "client/request-collection-element") { apiTree, config ->
        apiTree.render(config)
    }

    suspend fun generated() = OpenAPI.fromJson(requestCollectionElementDocument).toApiTree().generateClientWithDiagnostics(
        RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
    )

    test("an array body is not flattened: its inline element has a fixed name, and the type keeps every level") {
        val code = generated().files.associate { it.name to it.toString() }
        fun assertIn(file: String, expected: String) = assertContains(code.getValue(file), expected)
        assertIn("Required", "invoke(body: List<Item>)")
        assertIn("Required", "data class Item(")
        assertIn("Optional", "invoke(body: List<Item>? = null)")
        assertIn("Optional", "data class Item(")
        assertEquals(1, Regex("""fun invoke\(""").findAll(code.getValue("Optional")).count())
        assertIn("Nested", "invoke(body: List<List<Item>>)")
        assertIn("Nested", "data class Item(")
        assertIn("Maps", "invoke(body: List<Map<String, Value>>)")
        assertIn("Maps", "data class Value(")
        assertIn("Enums", "invoke(body: List<Item>)")
        assertIn("Enums", "enum class Item(")
        assertIn("Unions", "invoke(body: List<Item>)")
        assertIn("Unions", "sealed interface Item")
        assertIn("Refs", "invoke(body: List<A>)")
        assertIn("Taken", "invoke(body: List<Item2>, item: Item? = null)")
        (code - "Flattened").forEach { [name, file] -> assertFalse(Regex("""\bBody\b""").containsMatchIn(file), "$name names a Body") }
    }

    test("the element of an array body under several media types is declared once") {
        val code = generated().files.associate { it.name to it.toString() }
        val mediaTypes = code.getValue("MediaTypes")
        assertEquals(1, Regex("""data class Item\d*\(""").findAll(mediaTypes).count())
        assertContains(mediaTypes, "fun json(body: List<Item>)")
        assertContains(mediaTypes, "fun xml(body: List<Item>)")
        val jsonTypes = code.getValue("JsonTypes")
        assertEquals(1, Regex("""data class Item\d*\(""").findAll(jsonTypes).count())
        assertContains(jsonTypes, "fun json(body: List<Item>)")
        assertContains(jsonTypes, "fun vndApiJson(body: List<Item>)")
        val withForm = code.getValue("WithForm")
        assertEquals(1, Regex("""data class Item\d*\(""").findAll(withForm).count())
        assertContains(withForm, "fun json(body: List<Item>)")
        assertContains(withForm, "fun form(a: String)")
    }

    test("array item sharing preserves the target of an owner reference") {
        fun items(owner: String) = listOf("""{ "type": "object", "required": ["owner"], "properties": {
            "owner": { "${'$'}ref": "#/components/schemas/$owner" }
        } }""")
        val document = """{
          "openapi": "3.1.0", "info": { "title": "Api", "version": "1" },
          "paths": { "/imports": { "post": {
            "requestBody": { "required": true, "content": {
              "application/json": { "schema": ${items("Person")} },
              "application/xml": { "schema": ${items("Team")} },
              "application/vnd.api+json": { "schema": ${items("Person")} }
            } }, "responses": { $NoContent }
          } } }, "components": { "schemas": { "Person": $RequiredA, "Team": $RequiredA } }
        }"""
        val files = OpenAPI.fromJson(document).toApiTree().generateClientWithDiagnostics(
            RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM)),
        ).files
        val imports = files.single { it.name == "Imports" }.toString()
        assertContains(imports, "fun json(body: List<Item>)")
        assertContains(imports, "fun xml(body: List<Item2>)")
        assertContains(imports, "fun vndApiJson(body: List<Item>)")
        assertContains(imports, Regex("""data class Item\(\s+public val owner: Person"""))
        assertContains(imports, Regex("""data class Item2\(\s+public val owner: Team"""))
    }

    test("the element of the body and the element of a response never have one name for two types") {
        val code = generated().files.associate { it.name to it.toString() }
        val different = code.getValue("ResponseDifferent")
        assertContains(different, "invoke(body: List<Item>): List<Item2>")
        assertContains(different, Regex("""data class Item\(\s+@EncodeDefault\(EncodeDefault.Mode.NEVER\)\s+public val a: String"""))
        assertContains(different, Regex("""data class Item2\(\s+@EncodeDefault\(EncodeDefault.Mode.NEVER\)\s+public val b: Long"""))
        val equal = code.getValue("ResponseEqual")
        assertContains(equal, "invoke(body: List<Item>): List<Item>")
        assertEquals(1, Regex("""data class Item\d*\(""").findAll(equal).count())
        val sealed = code.getValue("ResponseSealed")
        assertContains(sealed, "invoke(body: List<Item>): Response")
        assertContains(sealed, Regex("""data class Ok\(\s+public val `value`: List<Item>,"""))
        assertEquals(2, Regex("""data class Item\(""").findAll(sealed).count())
        val sealedEqual = code.getValue("ResponseSealedEqual")
        assertContains(sealedEqual, "invoke(body: List<Item>): Response")
        assertContains(sealedEqual, Regex("""data class Ok\(\s+public val `value`: List<Item>,"""))
        assertEquals(1, Regex("""data class Item\d*\(""").findAll(sealedEqual).count())
    }

    test("a body that is an inline object is flattened") {
        val flattened = generated().files.associate { it.name to it.toString() }.getValue("Flattened")
        assertContains(flattened, "invoke(a: String? = null)")
        assertContains(flattened, "setBody(Body(a = a))")
        assertContains(flattened, "internal data class Body(")
    }
}

private const val ObjectA = """{ "type": "object", "properties": { "a": { "type": "string" } } }"""
private const val ObjectB = """{ "type": "object", "properties": { "b": { "type": "integer" } } }"""
private const val RequiredA = """{ "type": "object", "required": ["a"], "properties": { "a": { "type": "string" } } }"""
private const val RequiredB = """{ "type": "object", "required": ["b"], "properties": { "b": { "type": "integer" } } }"""
private const val InlineOneOf = """{ "oneOf": [ $RequiredA, $RequiredB ] }"""
private const val NoContent = """"204": { "description": "ok" }"""

private fun listOf(items: String): String = """{ "type": "array", "items": $items }"""

private fun mapOf(values: String): String = """{ "type": "object", "additionalProperties": $values }"""

private fun json(schema: String): String =
    """{ "description": "ok", "content": { "application/json": { "schema": $schema } } }"""

private fun body(schema: String, required: Boolean = true, vararg mediaTypes: String = arrayOf("application/json")): String =
    """{ "required": $required, "content": { ${mediaTypes.joinToString { """"$it": { "schema": $schema }""" }} } }"""

private fun post(requestBody: String, responses: String = NoContent, parameters: String = ""): String =
    """{ "post": { $parameters"requestBody": $requestBody, "responses": { $responses } } }"""

private val requestCollectionElementDocument = """
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": {
        "/required": ${post(body(listOf(ObjectA)))},
        "/optional": ${post(body(listOf(ObjectA), required = false))},
        "/nested": ${post(body(listOf(listOf(ObjectA))))},
        "/maps": ${post(body(listOf(mapOf(ObjectA))))},
        "/enums": ${post(body(listOf("""{ "type": "string", "enum": ["x", "y"] }""")))},
        "/unions": ${post(body(listOf(InlineOneOf)))},
        "/refs": ${post(body(listOf("""{ "${'$'}ref": "#/components/schemas/A" }""")))},
        "/mediaTypes": ${post(body(listOf(ObjectA), true, "application/json", "application/xml"))},
        "/jsonTypes": ${post(body(listOf(ObjectA), true, "application/json", "application/vnd.api+json"))},
        "/withForm": { "post": { "requestBody": { "required": true, "content": {
          "application/json": { "schema": ${listOf(ObjectA)} },
          "application/x-www-form-urlencoded": { "schema": $RequiredA }
        } }, "responses": { $NoContent } } },
        "/responseDifferent": ${post(body(listOf(ObjectA)), """"200": ${json(listOf(ObjectB))}""")},
        "/responseEqual": ${post(body(listOf(ObjectA)), """"200": ${json(listOf(ObjectA))}""")},
        "/responseSealed": ${post(body(listOf(ObjectA)), """"200": ${json(listOf(ObjectB))}, "404": { "description": "none" }""")},
        "/responseSealedEqual": ${post(body(listOf(ObjectA)), """"200": ${json(listOf(ObjectA))}, "404": { "description": "none" }""")},
        "/taken": ${post(body(listOf(ObjectA)), NoContent, """"parameters": [ { "name": "item", "in": "query", "schema": { "type": "string", "enum": ["p", "q"] } } ], """)},
        "/flattened": ${post(body(ObjectA))}
      },
      "components": { "schemas": {
        "A": { "type": "object", "required": ["a"], "properties": { "a": { "type": "string" } } }
      } }
    }
    """.trimIndent()
