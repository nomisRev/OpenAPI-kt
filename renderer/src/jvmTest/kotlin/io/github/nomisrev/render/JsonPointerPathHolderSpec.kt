package io.github.nomisrev.render

import de.infix.testBalloon.framework.core.testSuite
import io.github.nomisrev.openapi.KmpTarget
import io.github.nomisrev.openapi.RenderConfig
import io.github.nomisrev.openapi.parser.OpenAPI
import io.github.nomisrev.openapi.render
import io.github.nomisrev.openapi.toApiTree
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * A `$ref` that is a JSON Pointer into an operation below a path parameter that is a closed enum. The operation is
 * generated once per value, and its types are declared once, in the holder of the parameter
 * (`V1.Service.Post.Body`, `ExpandedPathParameterTypesSpec`): a reference into its request body or to the schema of a
 * parameter was a copy, and one into the body of a response threw (`declared by several operations: there is no one
 * type to share`). The reference is the class the holder declares, by the rules of any other operation.
 * `JsonPointerPathHolderRuntimeTest` calls the operations.
 *
 * `POST /v1/{service}`, with the values `payments` and `bulk`, takes a body in JSON or XML, a query parameter that is
 * an enum, and answers `200` or `404`. The targets, each used as a property of `Desk`:
 * - `body`, `recipient`: its request body, and the object inside it: `V1.Service.Post.Body` and `Body.Recipient`.
 * - `sort`: the schema of its query parameter: `V1.Service.Post.Sort`.
 * - `receipt`, `owner`, `problem`: the bodies of its responses, and the object inside the first:
 *   `V1.Service.Post.Response.OkBody`, `OkBody.Owner` and `Response.NotFoundBody`.
 * - `account`: the body of the one response of `POST /accounts/{id}`, whose parameter is an enum or an integer:
 *   `Accounts.Id.Post.Response`.
 * - `service`: the schema of the path parameter itself, which is a step per value and has no class: a copy.
 *
 * `body`, `sort`, `receipt` and `owner` are also the response of `GET /copies/<name>`, the body of
 * `POST /copies/<name>`, and a case of the union `GET /pick/<name>` returns: the target, an object that holds it in
 * `held`, or `{ "other": ... }`.
 */
val jsonPointerPathHolderSpec by testSuite {
    renderSpec(jsonPointerPathHolderDocument, "client/json-pointer-path-holder") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun generated(document: String = jsonPointerPathHolderDocument): Map<String, String> =
        OpenAPI.fromJson(document).toApiTree().render(config).associate { it.name to it.toString() }

    fun String.count(text: String): Int = split(text).size - 1

    test("a property that points into the request body or to a parameter of such an operation is the class of the holder") {
        // Without the references into the bodies of the responses.
        val desk = generated(pathHolderDocument(setOf("body", "recipient", "sort", "service"))).getValue("Desk")
        assertContains(desk, "val body: V1.Service.Post.Body?")
        assertContains(desk, "val recipient: V1.Service.Post.Body.Recipient?")
        assertContains(desk, "val sort: V1.Service.Post.Sort?")
        listOf("data class Body(", "data class Recipient(", "enum class Sort").forEach { assertFalse(it in desk, it) }
        // The parameter that is a step per value has no class: the property declares its own.
        assertContains(desk, "val service: Service?")
        assertContains(desk, "public enum class Service")
    }

    test("a property that points into the body of a response of such an operation is the class of the holder") {
        val desk = generated().getValue("Desk")
        assertContains(desk, "val receipt: V1.Service.Post.Response.OkBody?")
        assertContains(desk, "val owner: V1.Service.Post.Response.OkBody.Owner?")
        assertContains(desk, "val problem: V1.Service.Post.Response.NotFoundBody?")
        assertContains(desk, "val account: Accounts.Id.Post.Response?")
        listOf("data class Receipt(", "data class Owner(", "data class Problem(", "data class Account(").forEach { assertFalse(it in desk, it) }
    }

    test("the types of the operation are declared once, in the holder, and every value refers to them") {
        val code = generated()
        val all = code.values.joinToString("\n")
        val v1 = code.getValue("V1")
        assertContains(v1, "public object Service {")
        listOf("data class Body(", "data class Recipient(", "enum class Sort(", "data class OkBody(", "data class Owner(", "data class NotFoundBody(")
            .forEach { type -> assertEquals(1, all.count("public $type"), type) }
        // A method per media type, for each of the two values.
        assertEquals(2, v1.count("fun json(body: Service.Post.Body, sort: Service.Post.Sort? = null)"), v1)
        assertEquals(2, v1.count("fun xml(body: Service.Post.Body, sort: Service.Post.Sort? = null)"), v1)
    }

    test("a response and a request body that point into such an operation return and take the class of the holder") {
        val copies = generated().getValue("Copies")
        mapOf(
            "Body" to "V1.Service.Post.Body",
            "Sort" to "V1.Service.Post.Sort",
            "Receipt" to "V1.Service.Post.Response.OkBody",
            "Owner" to "V1.Service.Post.Response.OkBody.Owner",
        ).forEach { [_, type] ->
            assertContains(copies, "public suspend operator fun invoke(): $type")
            assertContains(copies, "public suspend operator fun invoke(body: $type)")
        }
        assertFalse("data class" in copies, copies)
        assertFalse("enum class" in copies, copies)
    }

    test("every check that a union calls for such a case is generated, and no such case is the fallback of its union") {
        val code = generated().values.joinToString("\n")
        assertContains(code, "(value, json, true) ->", message = "Expected a union that asks its cases")
        val declared = Regex("""fun (admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        val called = Regex("""\b(admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        assertEquals(emptySet(), called - declared)
        // A fallback is read without a check, after every other: `else -> Case...(json.decodeCase(`.
        assertEquals(emptySet(), Regex("""else -> (\w+)\(json\.decodeCase""").findAll(code).map { it.groupValues[1] }.toSet())
        listOf("item", "id", "name", "held", "other").forEach { key -> assertContains(code, "\"$key\" in value") }
        listOf("V1.Service.Post.Body", "V1.Service.Post.Sort", "V1.Service.Post.Response.OkBody", "V1.Service.Post.Response.OkBody.Owner")
            .forEach { type -> assertContains(code, "$type.serializer()") }
    }
}

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun json(schema: String, description: String = "ok"): String =
    """{ "description": "$description", "content": { "application/json": { "schema": $schema } } }"""

private fun enum(vararg values: String): String = """{ "type": "string", "enum": [${values.joinToString { "\"$it\"" }}] }"""

private fun named(property: String): String =
    """{ "type": "object", "required": ["$property"], "properties": { "$property": { "type": "string" } } }"""

private const val NoContent = """"responses": { "204": { "description": "ok" } }"""

private val Order = """{ "type": "object", "required": ["item"], "properties": { "item": { "type": "string" }, "recipient": ${named("name")} } }"""

private val Receipt = """{ "type": "object", "required": ["id"], "properties": { "id": { "type": "string" }, "owner": ${named("name")} } }"""

private val Owners = """
    "/v1/{service}": { "post": {
      "parameters": [
        { "name": "service", "in": "path", "required": true, "schema": ${enum("payments", "bulk")} },
        { "name": "sort", "in": "query", "schema": ${enum("name", "age")} }
      ],
      "requestBody": { "required": true, "content": {
        "application/json": { "schema": $Order },
        "application/xml": { "schema": $Order }
      } },
      "responses": { "200": ${json(Receipt)}, "404": ${json(named("message"), "no")} }
    } },
    "/accounts/{id}": { "post": {
      "parameters": [ { "name": "id", "in": "path", "required": true, "schema": { "oneOf": [ ${enum("me", "all")}, { "type": "integer" } ] } } ],
      "responses": { "200": ${json(named("balance"))} }
    } }
""".trimIndent()

private const val V1Post = "#/paths/~1v1~1%7Bservice%7D/post"

/** The targets: the name of each use, the pointer and the schema it leads to. */
private val Targets: Map<String, Pair<String, String>> = mapOf(
    "body" to Pair("$V1Post/requestBody/content/application~1json/schema", Order),
    "recipient" to Pair("$V1Post/requestBody/content/application~1json/schema/properties/recipient", named("name")),
    "sort" to Pair("$V1Post/parameters/1/schema", enum("name", "age")),
    "service" to Pair("$V1Post/parameters/0/schema", enum("payments", "bulk")),
    "receipt" to Pair("$V1Post/responses/200/content/application~1json/schema", Receipt),
    "owner" to Pair("$V1Post/responses/200/content/application~1json/schema/properties/owner", named("name")),
    "problem" to Pair("$V1Post/responses/404/content/application~1json/schema", named("message")),
    "account" to Pair("#/paths/~1accounts~1%7Bid%7D/post/responses/200/content/application~1json/schema", named("balance")),
)

/** The document with the [targets] of these names: `Desk` holds each, and four of them are a response, a body and a union case. */
internal fun pathHolderDocument(targets: Set<String>): String {
    val used = Targets.filterKeys { it in targets }
    val uses = listOf(""""/desks": { "get": { "responses": { "200": ${json(ref("#/components/schemas/Desk"))} } } }""")
        .plus(
            used.filterKeys { it in setOf("body", "sort", "receipt", "owner") }.map { [name, pointed] ->
                val target = ref(pointed.first)
                val holder = """{ "type": "object", "required": ["held"], "properties": { "held": $target } }"""
                """
                "/copies/$name": {
                  "get": { "responses": { "200": ${json(target)} } },
                  "post": { "requestBody": { "required": true, "content": { "application/json": { "schema": $target } } }, $NoContent }
                },
                "/pick/$name": { "get": { "responses": { "200": ${json("""{ "oneOf": [ $target, $holder, ${named("other")} ] }""")} } } }
                """.trimIndent()
            }
        ).joinToString(",\n")
    return """
        {
          "openapi": "3.0.3",
          "info": { "title": "Api", "version": "0.0.1" },
          "paths": { $Owners,
            $uses },
          "components": { "schemas": {
            "Desk": { "type": "object", "properties": {
              ${used.entries.joinToString(",\n") { [name, target] -> """"$name": ${ref(target.first)}""" }}
            } }
          } }
        }
    """.trimIndent()
}

internal val jsonPointerPathHolderDocument = pathHolderDocument(Targets.keys)
