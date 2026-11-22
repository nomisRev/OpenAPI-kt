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
import kotlin.test.assertTrue

/**
 * A union that asks its cases whether they admit a value, and a `$ref` that is a JSON Pointer to a type another place
 * declares: the check of that type was called and not generated, so the client did not compile (fulfillment.com:
 * `unresolved reference 'admitsOrders_Post_Response_CreatedBody_OriginalConsignee'`). The models that need a check
 * did not include what such a reference points to. Each `GET /pick/...` returns such a union: of the target, of an
 * object that holds the target in `held` (the shape of fulfillment.com), and of `{ "other": ... }`.
 *
 * - `component`: a type a component schema declares inside, `User.Address`.
 * - `definition`: a definition of a component schema, `Customer.Address`.
 * - `single`: the body of the one response of `GET /projects`, `Projects.Get.Response`, whose `backup` is its `owner`.
 * - `response`: the body of one of the responses of `POST /orders`, `Orders.Post.Response.CreatedBody`, whose
 *   `validated` is its `consignee`.
 * - `part`: `consignee` inside that body.
 * - `item`: the item of the request body of `POST /tags`, a class that operation declares, `Tags.Post.Item`.
 * - `argument`: `recipient` inside the request body of `POST /orders`, the class of its argument.
 * - `copy`: the request body of `POST /orders`, which is taken as arguments: the case is a class of its own.
 *
 * `UnionAdmitsPointerReferenceRuntimeTest` decodes a value of each case.
 */
val unionAdmitsPointerReferenceSpec by testSuite {
    renderSpec(unionAdmitsPointerReferenceDocument, "client/union-admits-pointer-reference") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun generated(paths: String): String =
        OpenAPI.fromJson(document(paths)).toApiTree().render(config).joinToString("\n") { it.toString() }

    /** The checks that [code] calls and does not declare. */
    fun missingChecks(code: String): Set<String> {
        assertTrue("fun admits" in code, "Expected checks in the generated code")
        val declared = Regex("""fun (admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        val called = Regex("""\b(admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        return called - declared
    }

    Picks.forEach { [name, pick] ->
        test("every check that is called is generated: $name") {
            val code = generated("$Owners,\n$pick")
            assertContains(code, "(value, json, true) ->", message = "Expected a union that asks its cases")
            assertEquals(emptySet(), missingChecks(code))
        }
    }

    test("a case that is a class of a request body is read by the serializer of that class") {
        val code = generated("$Owners,\n${Picks.getValue("item")},\n${Picks.getValue("argument")}")
        assertContains(code, "Tags.Post.Item.serializer()")
        assertContains(code, "Orders.Post.Recipient.serializer()")
        assertFalse("Post.Body" in code, "A case is read by the serializer of a class that is not declared, or not public")
    }

    test("no case that is a pointer reference is the fallback of its union: it is asked like the others") {
        val code = generated("$Owners,\n${Picks.values.joinToString(",\n")}")
        // A fallback is read without a check, after every other: `else -> Case...(json.decodeCase(`.
        val fallbacks = Regex("""else -> (\w+)\(json\.decodeCase""").findAll(code).map { it.groupValues[1] }.toSet()
        assertEquals(emptySet(), fallbacks)
        listOf("street", "city", "title", "id", "name", "label").forEach { key ->
            assertContains(code, "\"$key\" in value", message = "Expected the key of the target to decide")
        }
    }

    test("every check that is called is generated: all of them in one document") {
        assertEquals(emptySet(), missingChecks(generated("$Owners,\n${Picks.values.joinToString(",\n")}")))
    }
}

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun json(schema: String, description: String = "ok"): String =
    """{ "description": "$description", "content": { "application/json": { "schema": $schema } } }"""

private const val Named = """{ "type": "object", "required": ["name"], "properties": { "name": { "type": "string" } } }"""

private const val Other = """{ "type": "object", "required": ["other"], "properties": { "other": { "type": "string" } } }"""

private const val Created = "#/paths/~1orders/post/responses/201/content/application~1json/schema"

private const val OrderBody = "#/paths/~1orders/post/requestBody/content/application~1json/schema"

/** `GET /pick/<name>` returns the target of [pointer], an object that holds it, or [Other]. */
private fun pick(name: String, pointer: String): Pair<String, String> {
    val holder = """{ "type": "object", "required": ["held"], "properties": { "held": ${ref(pointer)} } }"""
    return name to """"/pick/$name": { "get": { "responses": { "200": ${json("""{ "oneOf": [ ${ref(pointer)}, $holder, $Other ] }""")} } } }"""
}

private val Owners = """
    "/users": { "get": { "responses": { "200": ${json(ref("#/components/schemas/User"))} } } },
    "/customers": { "get": { "responses": { "200": ${json(ref("#/components/schemas/Customer"))} } } },
    "/projects": { "get": { "responses": { "200": ${json("""{ "type": "object", "required": ["title"], "properties": {
      "title": { "type": "string" },
      "owner": $Named,
      "backup": ${ref("#/paths/~1projects/get/responses/200/content/application~1json/schema/properties/owner")}
    } }""")} } } },
    "/orders": { "post": {
      "requestBody": { "required": true, "content": { "application/json": { "schema": { "type": "object", "properties": {
        "item": { "type": "string" },
        "recipient": $Named
      } } } } },
      "responses": {
        "201": ${json("""{ "type": "object", "required": ["id"], "properties": {
          "id": { "type": "string" },
          "consignee": $Named,
          "validated": ${ref("$Created/properties/consignee")}
        } }""")},
        "400": ${json("""{ "type": "object", "required": ["message"], "properties": { "message": { "type": "string" } } }""", "no")}
      }
    } },
    "/tags": { "post": {
      "requestBody": { "required": true, "content": { "application/json": { "schema": {
        "type": "array", "items": { "type": "object", "required": ["label"], "properties": { "label": { "type": "string" } } }
      } } } },
      "responses": { "204": { "description": "ok" } }
    } }
""".trimIndent()

private val Picks: Map<String, String> = mapOf(
    pick("component", "#/components/schemas/User/properties/address"),
    pick("definition", "#/components/schemas/Customer/definitions/address"),
    pick("single", "#/paths/~1projects/get/responses/200/content/application~1json/schema"),
    pick("response", Created),
    pick("part", "$Created/properties/consignee"),
    pick("item", "#/paths/~1tags/post/requestBody/content/application~1json/schema/items"),
    pick("argument", "$OrderBody/properties/recipient"),
    pick("copy", OrderBody),
)

private fun document(paths: String): String = """
    {
      "openapi": "3.1.0",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": { $paths },
      "components": { "schemas": {
        "User": { "type": "object", "required": ["id"], "properties": {
          "id": { "type": "string" },
          "address": { "type": "object", "required": ["street"], "properties": { "street": { "type": "string" } } }
        } },
        "Customer": { "type": "object", "required": ["id"],
          "properties": { "id": { "type": "string" }, "home": ${ref("#/components/schemas/Customer/definitions/address")} },
          "definitions": { "address": { "type": "object", "required": ["city"], "properties": { "city": { "type": "string" } } } }
        }
      } }
    }
""".trimIndent()

internal val unionAdmitsPointerReferenceDocument = document("$Owners,\n${Picks.values.joinToString(",\n")}")
