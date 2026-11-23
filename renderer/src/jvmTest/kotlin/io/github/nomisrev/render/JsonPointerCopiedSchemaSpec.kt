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
 * A `$ref` that is a JSON Pointer to a schema that generates a type, where the place of that schema declares no public
 * class of its own for it: the document was not read (`not supported yet`, digitalocean.com, enode.io,
 * nexmo.com:subaccounts). The reference is read as if the schema was written where the `$ref` stands: it declares its
 * own class, under the name of that place. What holds the target is generated as it is without the reference.
 * `JsonPointerCopiedSchemaRuntimeTest` calls the operations.
 *
 * The targets, each used as a property of `Desk`:
 * - `member`: the inline member of the `allOf` of `Admin`, which is merged into `Admin`.
 * - `item`: the item of `Tags`, a component that is a list.
 * - `problem`, `order`, `created`: the schema of the response component `NotFound`, of the parameter component
 *   `Order` and of the request body component `Create`, which every operation that uses the component declares.
 * - `vendor`: the schema of the path parameter of `DELETE /vendors/{vendor}`, an enum: the operation is a step per
 *   value and declares no class.
 * - `sort`, `field`, `pkg`: the schema of a query parameter of `GET /users`, the item of another, and the item of
 *   the path parameter of `GET /packages/{pkg}/files`. The operation declares one public class for each, and the
 *   reference is that class: `Users.Get.Sort`, `Users.Get.Fields`, `Packages.PkgPath.Pkg`.
 * - `rank`: the schema of a query parameter of `GET /teams`, which `POST /teams` has too: the class of the path
 *   declares the one class of both, `Teams.Rank`.
 *
 * `member`, `problem`, `vendor` and `sort` are also the response of `GET /copies/<name>`, the body of
 * `POST /copies/<name>`, and a case of the union `GET /pick/<name>` returns: the target, an object that holds it in
 * `held`, or `{ "other": ... }`.
 */
val jsonPointerCopiedSchemaSpec by testSuite {
    renderSpec(jsonPointerCopiedSchemaDocument, "client/json-pointer-copied-schema") { apiTree, config ->
        apiTree.render(config)
    }

    val config = RenderConfig(modelPackage = "test.model", apiPackage = "test.api", targets = setOf(KmpTarget.JVM))

    suspend fun generated(document: String = jsonPointerCopiedSchemaDocument): Map<String, String> =
        OpenAPI.fromJson(document).toApiTree().render(config).associate { it.name to it.toString() }

    test("a property that points to a schema with no class of its own declares its class, as a schema written there") {
        val desk = generated().getValue("Desk")
        mapOf("member" to "Member", "item" to "Item", "problem" to "Problem", "created" to "Created").forEach { [property, type] ->
            assertContains(desk, "val $property: $type?")
            assertContains(desk, "public data class $type(")
        }
        mapOf("order" to "Order", "vendor" to "Vendor").forEach { [property, type] ->
            assertContains(desk, "val $property: $type?")
            assertContains(desk, "public enum class $type")
        }
        // A type inside the copy is declared again too.
        assertContains(desk, "public data class Office(")
    }

    test("a property that points to the schema of a parameter is the class the operation declares for that parameter") {
        val desk = generated().getValue("Desk")
        assertContains(desk, "val sort: Users.Get.Sort?")
        assertContains(desk, "val `field`: Users.Get.Fields?")
        assertContains(desk, "val pkg: Packages.PkgPath.Pkg?")
        assertContains(desk, "val rank: Teams.Rank?")
        listOf("Sort", "Fields", "Field", "Pkg", "Rank").forEach { assertFalse("enum class $it" in desk, it) }
    }

    test("a response and a request body that point to such a schema are generated as for the schema written there") {
        val copies = generated().getValue("Copies")
        val inPlace = generated(document("$Owners,\n${uses { _, schema -> schema }}", desk { _, schema -> schema })).getValue("Copies")
        listOf("Member", "Problem", "Vendor").forEach { name ->
            val from = "  public class $name internal constructor("
            assertTrue(from in copies, name)
            fun String.step() = substring(indexOf(from)).let { it.substring(0, it.indexOf("\n  }\n") + 1) }
            assertEquals(inPlace.step(), copies.step(), name)
        }
        // The class of the parameter of `GET /users` is returned and taken.
        assertContains(copies, "public suspend operator fun invoke(): Users.Get.Sort")
        assertContains(copies, "public suspend operator fun invoke(body: Users.Get.Sort)")
    }

    test("what holds the target is generated as it is without the references") {
        val alone = generated(document(Owners, """"schemas": { $Schemas }"""))
        val full = generated()
        assertEquals(setOf("Admin", "Admins", "Items", "Packages", "Tags", "Teams", "Users", "Vendors", "Api"), alone.keys)
        (alone.keys - "Api" - "Users").forEach { name -> assertEquals(alone.getValue(name), full.getValue(name), name) }
        // The file of `GET /users` has one more function: the check of `Users.Get.Sort`, which the union calls.
        fun String.declaration() = substring(indexOf("\npublic class Users")).substringBefore("\ninternal fun admits")
        assertEquals(alone.getValue("Users").declaration(), full.getValue("Users").declaration())
        assertFalse("fun admits" in alone.getValue("Users"))
    }

    test("every check that a union calls for such a case is generated, and no such case is the fallback of its union") {
        val code = generated().values.joinToString("\n")
        assertContains(code, "(value, json, true) ->", message = "Expected a union that asks its cases")
        val declared = Regex("""fun (admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        val called = Regex("""\b(admits\w+)\(""").findAll(code).map { it.groupValues[1] }.toSet()
        assertEquals(emptySet(), called - declared)
        // A fallback is read without a check, after every other: `else -> Case...(json.decodeCase(`.
        assertEquals(emptySet(), Regex("""else -> (\w+)\(json\.decodeCase""").findAll(code).map { it.groupValues[1] }.toSet())
        // The keys of the copies decide, and the kind of the enums: of the copy and of the class of the parameter.
        listOf("office", "message", "held", "other").forEach { key -> assertContains(code, "\"$key\" in value") }
        assertContains(code, "value is JsonPrimitive && value.isString -> json.decodeCase(\"Pick.Vendor.Get.Response\"")
        assertContains(code, "value is JsonPrimitive && value.isString -> CaseSort(json.decodeCase(")
        assertContains(code, "Users.Get.Sort.serializer()")
    }
}

private fun ref(pointer: String): String = """{ "${'$'}ref": "$pointer" }"""

private fun json(schema: String, description: String = "ok"): String =
    """{ "description": "$description", "content": { "application/json": { "schema": $schema } } }"""

private fun enum(vararg values: String): String = """{ "type": "string", "enum": [${values.joinToString { "\"$it\"" }}] }"""

private fun named(property: String): String =
    """{ "type": "object", "required": ["$property"], "properties": { "$property": { "type": "string" } } }"""

private const val NoContent = """"responses": { "204": { "description": "ok" } }"""

private val Office = """{ "type": "object", "required": ["office"], "properties": {
    "office": { "type": "object", "required": ["floor"], "properties": { "floor": { "type": "integer" } } } } }"""

private val Rank = """{ "name": "rank", "in": "query", "schema": ${enum("high", "low")} }"""

private val Schemas = """
    "User": { "type": "object", "required": ["id"], "properties": { "id": { "type": "string" } } },
    "Admin": { "allOf": [ ${ref("#/components/schemas/User")}, $Office ] },
    "Tags": { "type": "array", "items": ${named("label")} }
""".trimIndent()

private val Owners = """
    "/admins": { "get": { "responses": { "200": ${json(ref("#/components/schemas/Admin"))}, "404": ${ref("#/components/responses/NotFound")} } } },
    "/items": {
      "get": { "parameters": [ ${ref("#/components/parameters/Order")} ],
        "responses": { "200": ${json(ref("#/components/schemas/Tags"))}, "404": ${ref("#/components/responses/NotFound")} } },
      "post": { "requestBody": ${ref("#/components/requestBodies/Create")}, $NoContent }
    },
    "/users": { "get": { "parameters": [
      { "name": "sort", "in": "query", "schema": ${enum("name", "age")} },
      { "name": "fields", "in": "query", "schema": { "type": "array", "items": ${enum("id", "name")} } }
    ], $NoContent } },
    "/vendors/{vendor}": { "delete": { "parameters": [
      { "name": "vendor", "in": "path", "required": true, "schema": ${enum("TESLA", "BMW")} }
    ], $NoContent } },
    "/packages/{pkg}/files": { "get": { "parameters": [
      { "name": "pkg", "in": "path", "required": true, "schema": { "type": "array", "items": ${enum("x", "y")} } }
    ], $NoContent } },
    "/teams": {
      "get": { "parameters": [ $Rank ], $NoContent },
      "post": { "parameters": [ $Rank ], $NoContent }
    }
""".trimIndent()

/** The targets: the name of each use, the pointer and the schema it leads to. */
private val Targets: Map<String, Pair<String, String>> = mapOf(
    "member" to Pair("#/components/schemas/Admin/allOf/1", Office),
    "item" to Pair("#/components/schemas/Tags/items", named("label")),
    "problem" to Pair("#/components/responses/NotFound/content/application~1json/schema", named("message")),
    "order" to Pair("#/components/parameters/Order/schema", enum("asc", "desc")),
    "created" to Pair("#/components/requestBodies/Create/content/application~1json/schema", named("title")),
    "vendor" to Pair("#/paths/~1vendors~1%7Bvendor%7D/delete/parameters/0/schema", enum("TESLA", "BMW")),
    "sort" to Pair("#/paths/~1users/get/parameters/0/schema", enum("name", "age")),
    "field" to Pair("#/paths/~1users/get/parameters/1/schema/items", enum("id", "name")),
    "pkg" to Pair("#/paths/~1packages~1%7Bpkg%7D~1files/get/parameters/0/schema/items", enum("x", "y")),
    "rank" to Pair("#/paths/~1teams/get/parameters/0/schema", enum("high", "low")),
)

/** The schemas of the document, with `Desk`, which holds every target as [use] writes it: by its pointer and its schema. */
private fun desk(use: (pointer: String, schema: String) -> String): String = """
    "schemas": {
      $Schemas,
      "Desk": { "type": "object", "properties": {
        ${Targets.entries.joinToString(",\n") { [name, target] -> """"$name": ${use(target.first, target.second)}""" }}
      } }
    }
""".trimIndent()

/** `GET /desks`, and for four of the targets a response, a request body and a union, as [use] writes the target. */
private fun uses(use: (pointer: String, schema: String) -> String): String =
    listOf(""""/desks": { "get": { "responses": { "200": ${json(ref("#/components/schemas/Desk"))} } } }""")
        .plus(
            listOf("member", "problem", "vendor", "sort").map { name ->
                val target = Targets.getValue(name).let { use(it.first, it.second) }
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

private fun document(paths: String, schemas: String): String = """
    {
      "openapi": "3.0.3",
      "info": { "title": "Api", "version": "0.0.1" },
      "paths": { $paths },
      "components": {
        $schemas,
        "responses": { "NotFound": ${json(named("message"), "no")} },
        "parameters": { "Order": { "name": "order", "in": "query", "schema": ${enum("asc", "desc")} } },
        "requestBodies": { "Create": { "required": true, "content": { "application/json": { "schema": ${named("title")} } } } }
      }
    }
""".trimIndent()

internal val jsonPointerCopiedSchemaDocument = document("$Owners,\n${uses { pointer, _ -> ref(pointer) }}", desk { pointer, _ -> ref(pointer) })
